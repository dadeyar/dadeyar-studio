package com.dadeyar.studio.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.math.ceil

data class GatewayResponseSnapshot(
    val code: Int,
    val bodyBytes: ByteArray,
    val contentType: String,
    val retryAfterHeader: String?,
    val rateLimitReasonHeader: String?
) {
    val isSuccessful: Boolean get() = code in 200..299
    val bodyText: String by lazy { String(bodyBytes, Charsets.UTF_8) }
}

data class RateLimitAdvice(
    val reason: String?,
    val retryAfterSeconds: Long?,
    val queueTimeoutSeconds: Double?
)

/**
 * Coordinates patient client-side retries and concurrency pacing against
 * Dadeyar API Gateway (`commit 3a44b8e` — 20s fair async queue, `Retry-After`, `X-RateLimit-Reason`).
 */
object GatewayRateLimitSupport {

    private const val MAX_CLIENT_CONCURRENT_REQUESTS = 3
    private val TRANSIENT_GATEWAY_CODES = setOf(502, 503, 504, 524)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Soft device-level cap so bursty UI/background actions never flood the gateway,
     * while releasing the permit cleanly BEFORE waiting on `Retry-After` delays.
     */
    private val concurrencySemaphore = Semaphore(permits = MAX_CLIENT_CONCURRENT_REQUESTS)

    fun parseRateLimitAdvice(
        retryAfterHeader: String?,
        rateLimitReasonHeader: String?,
        bodyStr: String
    ): RateLimitAdvice {
        val headerSeconds = retryAfterHeader?.trim()?.toDoubleOrNull()?.let { secs ->
            ceil(secs).toLong().takeIf { it > 0L }
        }
        val headerReason = rateLimitReasonHeader?.trim()?.takeIf { it.isNotBlank() }

        val obj = runCatching {
            val trimmed = bodyStr.trim()
            if (trimmed.startsWith("{")) json.parseToJsonElement(trimmed) as? JsonObject else null
        }.getOrNull()

        val bodySeconds = (obj?.get("retry_after") as? JsonPrimitive)?.let { prim ->
            prim.longOrNull ?: prim.doubleOrNull?.let { ceil(it).toLong() }
        }?.takeIf { it > 0L }

        val bodyReason = (obj?.get("reason") as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val queueTimeout = (obj?.get("queue_timeout_seconds") as? JsonPrimitive)?.doubleOrNull

        return RateLimitAdvice(
            reason = headerReason ?: bodyReason,
            retryAfterSeconds = headerSeconds ?: bodySeconds,
            queueTimeoutSeconds = queueTimeout
        )
    }

    fun isRetryableStatus(code: Int): Boolean = code == 429 || code in TRANSIENT_GATEWAY_CODES

    fun parseGoogleRetryDelaySec(bodyStr: String): Long? {
        val mJson = Regex(""""retryDelay"\s*:\s*"(\d+(?:\.\d+)?)s"""", RegexOption.IGNORE_CASE).find(bodyStr)
        mJson?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let { return ceil(it).toLong().coerceAtLeast(1L) }

        val mMinSec = Regex("""retry\s+in\s+(?:(\d+)h)?\s*(?:(\d+)m)?\s*(\d+(?:\.\d+)?)s""", RegexOption.IGNORE_CASE).find(bodyStr)
        if (mMinSec != null) {
            val h = mMinSec.groupValues[1].toLongOrNull() ?: 0L
            val m = mMinSec.groupValues[2].toLongOrNull() ?: 0L
            val s = ceil(mMinSec.groupValues[3].toDoubleOrNull() ?: 0.0).toLong()
            val tot = h * 3600L + m * 60L + s
            if (tot > 0L) return tot
        }
        return null
    }

    fun isZeroLimitQuota(bodyStr: String): Boolean {
        val lower = bodyStr.lowercase()
        return lower.contains("limit: 0") ||
            Regex(""""quotavalue"\s*:\s*"0"""").containsMatchIn(lower)
    }

    /**
     * Detects multi-hour / daily upstream quota lockouts (ZeroGPU, Free-Tier PerDay, or limit: 0)
     * where short 5-20s retries cannot help and immediate switch/failover is better.
     * Short RPM rate-limits (even if Google sets status RESOURCE_EXHAUSTED) remain retryable!
     */
    fun isLongQuotaLockout(bodyStr: String): Boolean {
        val lower = bodyStr.lowercase()
        if (lower.contains("zerogpu") || (lower.contains("huggingface") && lower.contains("quota"))) return true
        if (isZeroLimitQuota(bodyStr)) return true
        if (lower.contains("requests per day") ||
            lower.contains("perday") ||
            lower.contains("per_day") ||
            lower.contains("generaterequestsperday")
        ) return true
        val googleDelaySec = parseGoogleRetryDelaySec(bodyStr)
        if (googleDelaySec != null && googleDelaySec > 90L) return true
        return false
    }

    /**
     * Computes patient wait duration in milliseconds:
     * - For `rpm_limit` (429): respects server `Retry-After` + 600ms cushion up to 65s so window resets cleanly.
     * - For `concurrency_limit` / generic 429: respects `Retry-After` (or progressive 5s/8s/11s fallback) + jitter backoff.
     * - For 502/503/504/524: progressive 2s/4s backoff (or `Retry-After` if present).
     */
    fun computeRetryDelayMs(
        code: Int,
        retryAfterHeader: String?,
        rateLimitReasonHeader: String?,
        bodyStr: String,
        attemptIndex: Int
    ): Long {
        val advice = parseRateLimitAdvice(retryAfterHeader, rateLimitReasonHeader, bodyStr)
        val idx = attemptIndex.coerceAtLeast(0)
        if (code == 429) {
            val googleRetry = parseGoogleRetryDelaySec(bodyStr)
            return if (advice.reason.equals("rpm_limit", ignoreCase = true) || googleRetry != null) {
                val baseSec = advice.retryAfterSeconds ?: googleRetry ?: (10L * (idx + 1))
                ((baseSec * 1000L) + 600L).coerceIn(1_500L, 65_000L)
            } else {
                val baseSec = advice.retryAfterSeconds ?: (5L + idx * 3L)
                ((baseSec * 1000L) + (idx * 2_000L)).coerceIn(2_000L, 22_000L)
            }
        }
        if (code in TRANSIENT_GATEWAY_CODES) {
            val fromHeader = advice.retryAfterSeconds?.let { (it * 1000L).coerceIn(1_500L, 20_000L) }
            return fromHeader ?: (2_000L * (idx + 1)).coerceIn(1_500L, 10_000L)
        }
        return 1_500L
    }

    /**
     * Executes an OkHttp request with optional client concurrency gating and automatic patient retry
     * on `429` (`Retry-After` + `X-RateLimit-Reason`) and transient gateway errors (`502/503/504/524`).
     * `buildRequest` is invoked fresh per attempt so streaming/multipart bodies remain valid on retries.
     */
    suspend fun executeWithRetry(
        client: OkHttpClient,
        buildRequest: () -> Request,
        max429Retries: Int = 3,
        maxTransientRetries: Int = 2,
        useConcurrencyGuard: Boolean = true
    ): GatewayResponseSnapshot {
        var retries429 = 0
        var retriesTransient = 0
        while (true) {
            val snapshot = if (useConcurrencyGuard) {
                concurrencySemaphore.withPermit { executeOnce(client, buildRequest) }
            } else {
                executeOnce(client, buildRequest)
            }

            if (snapshot.code == 429 && retries429 < max429Retries) {
                if (isLongQuotaLockout(snapshot.bodyText)) {
                    return snapshot
                }
                val waitMs = computeRetryDelayMs(
                    code = snapshot.code,
                    retryAfterHeader = snapshot.retryAfterHeader,
                    rateLimitReasonHeader = snapshot.rateLimitReasonHeader,
                    bodyStr = snapshot.bodyText,
                    attemptIndex = retries429
                )
                retries429++
                delay(waitMs)
                continue
            }

            if (snapshot.code in TRANSIENT_GATEWAY_CODES && retriesTransient < maxTransientRetries) {
                val waitMs = computeRetryDelayMs(
                    code = snapshot.code,
                    retryAfterHeader = snapshot.retryAfterHeader,
                    rateLimitReasonHeader = snapshot.rateLimitReasonHeader,
                    bodyStr = snapshot.bodyText,
                    attemptIndex = retriesTransient
                )
                retriesTransient++
                delay(waitMs)
                continue
            }

            return snapshot
        }
    }

    private suspend fun executeOnce(
        client: OkHttpClient,
        buildRequest: () -> Request
    ): GatewayResponseSnapshot = withContext(Dispatchers.IO) {
        try {
            val req = buildRequest()
            client.newCall(req).execute().use { resp ->
                GatewayResponseSnapshot(
                    code = resp.code,
                    bodyBytes = resp.body?.bytes() ?: ByteArray(0),
                    contentType = resp.header("Content-Type").orEmpty(),
                    retryAfterHeader = resp.header("Retry-After"),
                    rateLimitReasonHeader = resp.header("X-RateLimit-Reason")
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        }
    }
}
