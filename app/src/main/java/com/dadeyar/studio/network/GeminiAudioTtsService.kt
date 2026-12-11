package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

data class GeminiModelQuotaState(
    val model: String,
    val status: QuotaHealth,
    val retryRemainingSec: Long = 0L
) {
    enum class QuotaHealth { READY, SHORT_COOLDOWN, DAILY_EXHAUSTED, ZERO_LIMIT }
}

data class GeminiKeyHealthSummary(
    val key: String,
    val keyInCooldown: Boolean,
    val cooldownRemainingSec: Long,
    val readyModels: Int,
    val totalModels: Int,
    val modelStates: List<GeminiModelQuotaState>
)

data class GeminiPoolHealthSummary(
    val keys: List<GeminiKeyHealthSummary>,
    val totalReadyPairs: Int,
    val totalPairs: Int,
    val soonestRecoverySec: Long,
    val activeModels: List<String>
)

/**
 * Thread-safe key pool rotator, persistent cooldown/quota tracker, and ListModels cache
 * for unlimited user-registered Gemini Audio API keys (`AIza...`).
 * Distinguishes:
 *  - `limit: 0` Free Tier restrictions (e.g. `gemini-2.5-pro-preview-tts`, 12h quarantine)
 *  - Daily per-project/per-model Free Tier RPD exhaustion (`PerDay`, 4h / retryDelay quarantine)
 *  - Short RPM throttling (honors exact Google `retryDelay` seconds instead of long quarantine)
 */
object GeminiKeyPoolTracker {
    private val lock = Any()
    private var lastHealthyKey: String? = null
    private val cooldownUntilMs = mutableMapOf<String, Long>()
    private val modelKeyCooldownUntilMs = mutableMapOf<String, Long>()
    private val modelKeyDailyExhausted = mutableSetOf<String>()
    private val modelKeyZeroLimit = mutableSetOf<String>()
    private val discoveredModels = mutableListOf<String>()
    @Volatile
    private var cacheFile: File? = null

    private fun pairId(key: String, model: String): String = "${key.trim()}||${model.trim().lowercase()}"

    fun attachQuotaCacheFile(file: File) {
        cacheFile = file
        loadFromDisk()
    }

    fun isDailyQuotaExhausted(responseBody: String): Boolean {
        if (GatewayRateLimitSupport.isZeroLimitQuota(responseBody)) return false
        val lower = responseBody.lowercase()
        val retrySec = GatewayRateLimitSupport.parseGoogleRetryDelaySec(responseBody)
        return lower.contains("per_day") ||
            lower.contains("per day") ||
            lower.contains("perprojectpermodel") ||
            lower.contains("free_tier_requests") ||
            lower.contains("rpd") ||
            (retrySec != null && retrySec > 120L)
    }

    fun setDiscoveredModels(models: List<String>) {
        val clean = models.map { it.trim().removePrefix("models/") }
            .filter { it.isNotBlank() }
            .distinct()
        if (clean.isEmpty()) return
        synchronized(lock) {
            discoveredModels.clear()
            discoveredModels.addAll(clean)
        }
    }

    fun getDiscoveredModels(): List<String> = synchronized(lock) { discoveredModels.toList() }

    fun orderKeys(keys: List<String>, nowMs: Long = System.currentTimeMillis()): List<String> {
        val clean = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return emptyList()
        synchronized(lock) {
            pruneExpiredLocked(nowMs)
            val ready = clean.filter { !cooldownUntilMs.containsKey(it) }
            val cooling = clean.filter { cooldownUntilMs.containsKey(it) }
                .sortedBy { cooldownUntilMs[it] ?: Long.MAX_VALUE }

            val orderedReady = if (ready.size > 1 && lastHealthyKey != null && lastHealthyKey in ready) {
                val idx = ready.indexOf(lastHealthyKey)
                ready.drop(idx) + ready.take(idx)
            } else {
                ready
            }
            return orderedReady + cooling
        }
    }

    fun orderModelsForKey(
        key: String?,
        models: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<String> {
        val k = key?.trim().orEmpty().ifBlank { "__pool__" }
        if (models.isEmpty()) return emptyList()
        synchronized(lock) {
            pruneExpiredLocked(nowMs)
            val ready = models.filter { m ->
                val pid = pairId(k, m)
                !modelKeyCooldownUntilMs.containsKey(pid) &&
                    !modelKeyDailyExhausted.contains(pid) &&
                    !modelKeyZeroLimit.contains(pid)
            }
            val shortCooling = models.filter { m ->
                val pid = pairId(k, m)
                m !in ready &&
                    !modelKeyDailyExhausted.contains(pid) &&
                    !modelKeyZeroLimit.contains(pid)
            }.sortedBy { m -> modelKeyCooldownUntilMs[pairId(k, m)] ?: Long.MAX_VALUE }
            // Never return zero-limit or active daily-exhausted models while locked out
            return ready + shortCooling
        }
    }

    fun hasAnyViableModel(
        key: String?,
        models: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean = orderModelsForKey(key, models, nowMs).isNotEmpty()

    fun getSoonestRecoverySec(
        keys: List<String?>,
        models: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Long = synchronized(lock) {
        pruneExpiredLocked(nowMs)
        getSoonestRecoverySecLocked(keys, models, nowMs)
    }

    fun getSoonestRecoverySecLocked(
        keys: List<String?>,
        models: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        var earliest = Long.MAX_VALUE
        for (rawKey in keys) {
            val k = rawKey?.trim().orEmpty().ifBlank { "__pool__" }
            val keyCd = cooldownUntilMs[k]
            if (keyCd != null && keyCd > nowMs && keyCd < earliest) earliest = keyCd
            for (m in models) {
                val pid = pairId(k, m)
                val cd = modelKeyCooldownUntilMs[pid]
                if (cd != null && cd > nowMs && cd < earliest) earliest = cd
            }
        }
        return if (earliest == Long.MAX_VALUE) 0L else ((earliest - nowMs) / 1000L).coerceAtLeast(1L)
    }

    fun inspectPoolHealth(
        keys: List<String>,
        models: List<String>,
        nowMs: Long = System.currentTimeMillis()
    ): GeminiPoolHealthSummary {
        val cleanKeys = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val effectiveKeys = cleanKeys.ifEmpty { listOf("__pool__") }
        val cleanModels = models.ifEmpty { GeminiAudioTtsService.DEFAULT_AUDIO_MODELS }
        synchronized(lock) {
            pruneExpiredLocked(nowMs)
            val keySummaries = effectiveKeys.map { k ->
                val keyCdUntil = cooldownUntilMs[k] ?: 0L
                val keyCooling = keyCdUntil > nowMs
                val mStates = cleanModels.map { m ->
                    val pid = pairId(k, m)
                    val until = modelKeyCooldownUntilMs[pid] ?: 0L
                    val remSec = if (until > nowMs) ((until - nowMs) / 1000L).coerceAtLeast(1L) else 0L
                    val health = when {
                        modelKeyZeroLimit.contains(pid) && until > nowMs -> GeminiModelQuotaState.QuotaHealth.ZERO_LIMIT
                        modelKeyDailyExhausted.contains(pid) && until > nowMs -> GeminiModelQuotaState.QuotaHealth.DAILY_EXHAUSTED
                        until > nowMs -> GeminiModelQuotaState.QuotaHealth.SHORT_COOLDOWN
                        else -> GeminiModelQuotaState.QuotaHealth.READY
                    }
                    GeminiModelQuotaState(model = m, status = health, retryRemainingSec = remSec)
                }
                GeminiKeyHealthSummary(
                    key = k,
                    keyInCooldown = keyCooling,
                    cooldownRemainingSec = if (keyCooling) ((keyCdUntil - nowMs) / 1000L).coerceAtLeast(1L) else 0L,
                    readyModels = if (keyCooling) 0 else mStates.count { it.status == GeminiModelQuotaState.QuotaHealth.READY },
                    totalModels = mStates.size,
                    modelStates = mStates
                )
            }
            val totalReady = keySummaries.sumOf { it.readyModels }
            val totalPairs = keySummaries.sumOf { it.totalModels }
            val soonest = getSoonestRecoverySecLocked(effectiveKeys, cleanModels, nowMs)
            return GeminiPoolHealthSummary(
                keys = keySummaries,
                totalReadyPairs = totalReady,
                totalPairs = totalPairs,
                soonestRecoverySec = soonest,
                activeModels = cleanModels
            )
        }
    }

    fun formatDurationFa(seconds: Long): String {
        val s = seconds.coerceAtLeast(0L)
        val hours = s / 3600L
        val mins = (s % 3600L) / 60L
        val remSec = s % 60L
        return when {
            hours > 0 && mins > 0 -> "$hours ساعت و $mins دقیقه"
            hours > 0 -> "$hours ساعت"
            mins > 0 -> "$mins دقیقه"
            else -> "$remSec ثانیه"
        }
    }

    fun markSuccess(key: String) {
        val k = key.trim()
        if (k.isBlank()) return
        synchronized(lock) {
            cooldownUntilMs.remove(k)
            lastHealthyKey = k
            saveToDiskLocked()
        }
    }

    fun markModelKeySuccess(key: String?, model: String) {
        val k = key?.trim().orEmpty().ifBlank { "__pool__" }
        val pid = pairId(k, model)
        synchronized(lock) {
            modelKeyCooldownUntilMs.remove(pid)
            modelKeyDailyExhausted.remove(pid)
            modelKeyZeroLimit.remove(pid)
            if (key != null && key.isNotBlank()) {
                cooldownUntilMs.remove(key.trim())
                lastHealthyKey = key.trim()
            }
            saveToDiskLocked()
        }
    }

    fun markModelKeyFailure(
        key: String?,
        model: String,
        httpCode: Int,
        responseBody: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val k = key?.trim().orEmpty().ifBlank { "__pool__" }
        val pid = pairId(k, model)
        val zeroLimit = (httpCode == 429 || responseBody.contains("RESOURCE_EXHAUSTED", ignoreCase = true)) &&
            GatewayRateLimitSupport.isZeroLimitQuota(responseBody)
        val daily = !zeroLimit &&
            (httpCode == 429 || responseBody.contains("RESOURCE_EXHAUSTED", ignoreCase = true)) &&
            isDailyQuotaExhausted(responseBody)
        val parsedDelaySec = GatewayRateLimitSupport.parseGoogleRetryDelaySec(responseBody)

        val cooldownMs = when {
            zeroLimit -> 12 * 3600_000L
            daily -> if (parsedDelaySec != null && parsedDelaySec > 120L) parsedDelaySec * 1000L else 4 * 3600_000L
            httpCode == 429 || responseBody.contains("RESOURCE_EXHAUSTED", ignoreCase = true) -> {
                ((parsedDelaySec ?: 15L) + 2L).coerceIn(8L, 65L) * 1000L
            }
            httpCode == 404 -> 2 * 3600_000L
            else -> 10_000L
        }
        synchronized(lock) {
            modelKeyCooldownUntilMs[pid] = nowMs + cooldownMs
            if (zeroLimit) modelKeyZeroLimit.add(pid)
            if (daily) modelKeyDailyExhausted.add(pid)
            saveToDiskLocked()
        }
    }

    fun markFailure(
        key: String,
        httpCode: Int,
        responseBody: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val k = key.trim()
        if (k.isBlank()) return
        val lower = responseBody.lowercase()
        val parsedDelaySec = GatewayRateLimitSupport.parseGoogleRetryDelaySec(responseBody)
        val cooldownMs = when {
            httpCode == 429 || lower.contains("resource_exhausted") -> {
                if (isDailyQuotaExhausted(responseBody)) {
                    if (parsedDelaySec != null && parsedDelaySec > 120L) parsedDelaySec * 1000L else 4 * 3600_000L
                } else {
                    ((parsedDelaySec ?: 15L) + 2L).coerceIn(8L, 65L) * 1000L
                }
            }
            httpCode == 401 || httpCode == 403 || lower.contains("api_key_invalid") || lower.contains("api key not valid") -> {
                30 * 60_000L
            }
            else -> 15_000L
        }
        synchronized(lock) {
            cooldownUntilMs[k] = nowMs + cooldownMs
            if (lastHealthyKey == k) {
                lastHealthyKey = null
            }
            saveToDiskLocked()
        }
    }

    fun isKeyInCooldown(key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val k = key.trim()
        if (k.isBlank()) return false
        synchronized(lock) {
            val until = cooldownUntilMs[k] ?: return false
            if (until <= nowMs) {
                cooldownUntilMs.remove(k)
                return false
            }
            return true
        }
    }

    fun isKeyOrQuotaFailure(httpCode: Int, responseBody: String): Boolean {
        if (httpCode in setOf(401, 403, 429)) return true
        val lower = responseBody.lowercase()
        return lower.contains("resource_exhausted") ||
            lower.contains("quota") ||
            lower.contains("rate limit") ||
            lower.contains("api_key_invalid") ||
            lower.contains("api key not valid") ||
            lower.contains("api key expired")
    }

    fun isInvalidAuthFailure(httpCode: Int, responseBody: String): Boolean {
        if (httpCode in setOf(401, 403)) return true
        val lower = responseBody.lowercase()
        return lower.contains("api_key_invalid") ||
            lower.contains("api key not valid") ||
            lower.contains("api key expired")
    }

    fun reset() {
        synchronized(lock) {
            lastHealthyKey = null
            cooldownUntilMs.clear()
            modelKeyCooldownUntilMs.clear()
            modelKeyDailyExhausted.clear()
            modelKeyZeroLimit.clear()
            runCatching { cacheFile?.delete() }
        }
    }

    private fun pruneExpiredLocked(nowMs: Long) {
        val expiredKeys = cooldownUntilMs.entries.filter { it.value <= nowMs }.map { it.key }
        expiredKeys.forEach { cooldownUntilMs.remove(it) }
        val expiredPairs = modelKeyCooldownUntilMs.entries.filter { it.value <= nowMs }.map { it.key }
        expiredPairs.forEach { pid ->
            modelKeyCooldownUntilMs.remove(pid)
            modelKeyDailyExhausted.remove(pid)
            modelKeyZeroLimit.remove(pid)
        }
    }

    private fun saveToDiskLocked() {
        val file = cacheFile ?: return
        runCatching {
            file.parentFile?.mkdirs()
            val lines = buildList {
                cooldownUntilMs.forEach { (k, u) -> add("K\t$u\t$k") }
                modelKeyCooldownUntilMs.forEach { (pid, u) ->
                    val flags = buildString {
                        if (pid in modelKeyDailyExhausted) append("D")
                        if (pid in modelKeyZeroLimit) append("Z")
                    }
                    add("M\t$u\t$flags\t$pid")
                }
            }
            file.writeText(lines.joinToString("\n"))
        }
    }

    private fun loadFromDisk() {
        val file = cacheFile ?: return
        if (!file.exists()) return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            cooldownUntilMs.clear()
            modelKeyCooldownUntilMs.clear()
            modelKeyDailyExhausted.clear()
            modelKeyZeroLimit.clear()
            runCatching {
                file.readLines().forEach { line ->
                    val parts = line.split('\t')
                    val kind = parts.firstOrNull()
                    if (kind == "K" && parts.size >= 3) {
                        val until = parts[1].toLongOrNull() ?: return@forEach
                        if (until > now) cooldownUntilMs[parts[2]] = until
                    } else if (kind == "M" && parts.size >= 4) {
                        val until = parts[1].toLongOrNull() ?: return@forEach
                        if (until > now) {
                            val flags = parts[2]
                            val pid = parts[3]
                            modelKeyCooldownUntilMs[pid] = until
                            if ('D' in flags) modelKeyDailyExhausted.add(pid)
                            if ('Z' in flags) modelKeyZeroLimit.add(pid)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Engine 2: Native Google Gemini Audio TTS (`responseModalities: ["AUDIO"]`), supporting
 * `gemini-2.5-flash-preview-tts`, `gemini-2.5-pro-preview-tts`, unlimited personal Google AI Studio
 * keys with automatic silent failover (`GeminiKeyPoolTracker` + `X-Upstream-Goog-Api-Key` via `/v1/relay/gemini`),
 * and custom Gemini REST endpoints completely independent from Microsoft `edge-tts`.
 */
class GeminiAudioTtsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveGeminiAudioChannel(settings)
        if (!canUse(settings)) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور ۲ (Gemini Audio) وارد نشده است."))
        }
        val tmpWav = File.createTempFile("gemini_tts_test_", ".wav")
        try {
            val res = synthesizeSpeech(
                settings = settings,
                text = "محصولات جدید استودیو داده‌یار با کیفیت حرفه‌ای و صدای طبیعی ایرانی آماده تولید هستند.",
                voiceConfig = VoiceConfig(
                    geminiVoice = settings.defaultGeminiVoice,
                    mood = settings.defaultGeminiMood
                ),
                outWavFile = tmpWav
            )
            val resolvedSample = ApiChannelResolver.resolveGeminiAudioRequest(settings, channel.model)
            val poolCount = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings).size
            val modeTag = buildString {
                if (resolvedSample.usesGatewayRelay) append(" • رله گیت‌وی")
                if (poolCount > 1) append(" • استخر $poolCount کلید")
            }
            res.map { dur -> "موتور ۲ (Gemini Audio • ${settings.defaultGeminiVoice.titleFa}$modeTag) فعال است ✅ (${channel.model} • ${"%.1f".format(dur)}s)" }
        } finally {
            tmpWav.delete()
        }
    }

    suspend fun synthesizeSpeech(
        settings: AppSettings,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveGeminiAudioChannel(settings)
        if (!canUse(settings)) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور Gemini Audio وارد نشده است."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val modelCandidates = buildModelCandidates(channel.model, GeminiKeyPoolTracker.getDiscoveredModels())
        val payload = buildGeminiAudioPayload(text, voiceConfig)
        val explicitPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
        val effectivePool: List<String?> = if (explicitPool.isNotEmpty()) {
            GeminiKeyPoolTracker.orderKeys(explicitPool)
        } else {
            listOf(null)
        }
        val hasMultipleKeys = explicitPool.size > 1
        val max429Retries = 1
        val maxTransientRetries = 1

        var lastError = "خطا در تولید صدای Gemini Audio."
        var attemptedAnyRequest = false
        keyLoop@ for (keyOverride in effectivePool) {
            if (keyOverride != null && GeminiKeyPoolTracker.isKeyInCooldown(keyOverride)) {
                val quickModels = GeminiKeyPoolTracker.orderModelsForKey(keyOverride, modelCandidates)
                if (quickModels.isEmpty()) continue@keyLoop
            }
            val orderedModels = GeminiKeyPoolTracker.orderModelsForKey(keyOverride, modelCandidates)
            if (orderedModels.isEmpty()) continue@keyLoop

            for (model in orderedModels) {
                val resolved = ApiChannelResolver.resolveGeminiAudioRequest(settings, model, explicitKeyOverride = keyOverride)
                if (resolved.headers.isEmpty()) {
                    lastError = "کلید API برای موتور Gemini Audio وارد نشده است."
                    continue@keyLoop
                }
                attemptedAnyRequest = true
                try {
                    val snapshot = GatewayRateLimitSupport.executeWithRetry(
                        client = client,
                        buildRequest = {
                            val builder = Request.Builder().url(resolved.url)
                            resolved.headers.forEach { (k, v) -> builder.header(k, v) }
                            builder.post(payload.toRequestBody(jsonMediaType)).build()
                        },
                        max429Retries = max429Retries,
                        maxTransientRetries = maxTransientRetries
                    )
                    val bodyStr = snapshot.bodyText
                    if (snapshot.isSuccessful) {
                        val (mime, b64) = extractAudioInlineData(bodyStr)
                        val rawBytes = Base64.decode(b64, Base64.DEFAULT)
                        outWavFile.parentFile?.mkdirs()
                        if (mime.contains("wav", ignoreCase = true) && rawBytes.size > 44 &&
                            String(rawBytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                            String(rawBytes, 8, 4, Charsets.US_ASCII) == "WAVE"
                        ) {
                            val tmpWav = File(outWavFile.parentFile, "gem_raw_${System.currentTimeMillis()}.wav")
                            try {
                                tmpWav.writeBytes(rawBytes)
                                val decRes = AudioDecoder.decodeFileToMono44100Wav(tmpWav, outWavFile)
                                if (decRes.isFailure) tmpWav.copyTo(outWavFile, overwrite = true)
                            } finally {
                                tmpWav.delete()
                            }
                        } else if (!WavUtils.isLikelyJsonOrTextError(rawBytes) && rawBytes.size >= 128) {
                            val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
                            val tmpPcmWav = File(outWavFile.parentFile, "gem_pcm_${System.currentTimeMillis()}.wav")
                            try {
                                WavUtils.wrapPcmToWav(rawBytes, tmpPcmWav, sampleRate = rate, channels = 1)
                                val decRes = AudioDecoder.decodeFileToMono44100Wav(tmpPcmWav, outWavFile)
                                if (decRes.isFailure) tmpPcmWav.copyTo(outWavFile, overwrite = true)
                            } finally {
                                tmpPcmWav.delete()
                            }
                        } else {
                            throw IllegalStateException("پاسخ صوتی دریافتی از Gemini Audio معتبر نبود.")
                        }
                        val stats = WavUtils.analyzeWavAudio(outWavFile)
                        if (stats == null || !stats.isAudible) {
                            outWavFile.delete()
                            throw IllegalStateException("فایل صوتی تولیدشده توسط Gemini Audio خالی یا بی‌صدا بود.")
                        }
                        val trimmedDur = WavUtils.trimExcessSilence(outWavFile, keepLeadSec = 0.045f, keepTailSec = 0.06f)
                        GeminiKeyPoolTracker.markModelKeySuccess(keyOverride, model)
                        return@withContext Result.success(trimmedDur.coerceAtLeast(stats.durationSec.coerceAtMost(0.8f)).coerceAtLeast(0.8f))
                    } else {
                        val detail = AiProviderService.friendlyHttpError(snapshot.code, bodyStr)
                        val poolHint = if (snapshot.code == 503 && !resolved.usesPersonalUpstreamKey) {
                            " (راهنما: در تنظیمات ← موتور ۲ کلید شخصی AIza... یا AQ.... وارد کنید یا در پنل ادمین یک اکانت gemini بسازید)"
                        } else {
                            ""
                        }
                        lastError = when {
                            GatewayRateLimitSupport.isZeroLimitQuota(bodyStr) ->
                                "مدل $model در طرح رایگان فعلی سهمیه ۰ (غیرفعال برای رایگان) دارد؛ سوییچ خودکار به مدل‌های Flash انجام می‌شود."
                            GeminiKeyPoolTracker.isDailyQuotaExhausted(bodyStr) ->
                                "سهمیه روزانه مدل $model روی این پروژه پر شده است."
                            else -> "خطای سرویس Gemini Audio ($model • ${snapshot.code}): $detail$poolHint"
                        }
                        if (GeminiKeyPoolTracker.isInvalidAuthFailure(snapshot.code, bodyStr)) {
                            if (keyOverride != null) {
                                GeminiKeyPoolTracker.markFailure(keyOverride, snapshot.code, bodyStr)
                            }
                            continue@keyLoop
                        }
                        GeminiKeyPoolTracker.markModelKeyFailure(keyOverride, model, snapshot.code, bodyStr)
                        if (snapshot.code in listOf(400, 404, 429, 500, 502, 503, 504, 524)) {
                            continue
                        }
                        if (hasMultipleKeys) {
                            if (keyOverride != null) {
                                GeminiKeyPoolTracker.markFailure(keyOverride, snapshot.code, bodyStr)
                            }
                            continue@keyLoop
                        }
                        reportTtsFailureThrottled(
                            model = model,
                            title = "خطای تولید صدای Gemini Audio (${snapshot.code})",
                            cause = lastError,
                            isQuotaError = snapshot.code == 429
                        )
                        return@withContext Result.failure(RuntimeException(lastError))
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    lastError = "خطای Gemini Audio ($model): ${e.localizedMessage ?: "نامشخص"}"
                    GeminiKeyPoolTracker.markModelKeyFailure(keyOverride, model, 503, lastError)
                }
            }
        }
        val finalError = if (!attemptedAnyRequest) {
            val recoverySec = GeminiKeyPoolTracker.getSoonestRecoverySec(effectivePool, modelCandidates)
            val recoveryLabel = if (recoverySec > 0L) {
                " آزادسازی تقریبی تا ${GeminiKeyPoolTracker.formatDurationFa(recoverySec)} دیگر."
            } else {
                ""
            }
            "سهمیه روزانه رایگان مدل‌های Gemini TTS روی کلید(های) فعلی پر شده است (محدودیت گوگل ۱۰ درخواست در روز برای هر مدل در هر پروژه Google Cloud).$recoveryLabel راه‌حل: از یک پروژه جدید Google Cloud کلید اضافه کنید، حافظه سهمیه را بازنشانی کنید یا موقتاً موتور ۱ (Edge-TTS) را انتخاب نمایید."
        } else {
            lastError
        }
        reportTtsFailureThrottled(
            model = null,
            title = "عدم موفقیت تولید صدای Gemini Audio",
            cause = finalError,
            isQuotaError = finalError.contains("سهمیه") || finalError.contains("429")
        )
        Result.failure(RuntimeException(finalError))
    }

    /**
     * Queries `GET /v1beta/models?pageSize=100` (via `/v1/relay/gemini` or direct Google REST)
     * to discover all live `*-tts` models supporting `generateContent`, automatically excluding
     * `bidiGenerateContent`-only live models and caching verified IDs into [GeminiKeyPoolTracker].
     */
    suspend fun discoverAvailableTtsModels(settings: AppSettings): Result<List<String>> = withContext(Dispatchers.IO) {
        val explicitPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
        val keysToTry: List<String?> = if (explicitPool.isNotEmpty()) GeminiKeyPoolTracker.orderKeys(explicitPool) else listOf(null)
        var lastErr = "امکان دریافت فهرست مدل‌های صوتی جمنای نبود."

        for (keyOverride in keysToTry) {
            val resolved = ApiChannelResolver.resolveGeminiListModelsRequest(settings, explicitKeyOverride = keyOverride)
            if (resolved.headers.isEmpty()) continue
            try {
                val reqBuilder = Request.Builder().url(resolved.url).get()
                resolved.headers.forEach { (k, v) -> reqBuilder.header(k, v) }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        lastErr = AiProviderService.friendlyHttpError(resp.code, bodyStr)
                        if (GeminiKeyPoolTracker.isInvalidAuthFailure(resp.code, bodyStr) && keyOverride != null) {
                            GeminiKeyPoolTracker.markFailure(keyOverride, resp.code, bodyStr)
                        }
                        return@use
                    }
                    val root = json.parseToJsonElement(bodyStr).jsonObject
                    val arr = root["models"]?.jsonArray ?: return@use
                    val discovered = arr.mapNotNull { elem ->
                        val obj = elem.jsonObject
                        val rawName = obj["name"]?.jsonPrimitive?.content.orEmpty().removePrefix("models/")
                        val methods = obj["supportedGenerationMethods"]?.jsonArray
                            ?.mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }
                            .orEmpty()
                        val supportsGenContent = methods.any { it.equals("generateContent", ignoreCase = true) }
                        val isTts = rawName.endsWith("-tts", ignoreCase = true) ||
                            rawName.contains("-tts-", ignoreCase = true)
                        if (supportsGenContent && isTts && rawName.isNotBlank()) rawName else null
                    }.sortedBy { name ->
                        when {
                            name.contains("lite", ignoreCase = true) -> 0
                            name.contains("3.8-flash", ignoreCase = true) -> 1
                            name.contains("3.1-flash", ignoreCase = true) -> 2
                            name.contains("flash", ignoreCase = true) -> 3
                            name.contains("pro", ignoreCase = true) -> 9
                            else -> 5
                        }
                    }.distinct()
                    if (discovered.isNotEmpty()) {
                        GeminiKeyPoolTracker.setDiscoveredModels(discovered)
                        return@withContext Result.success(discovered)
                    } else {
                        lastErr = "هیچ مدل generateContent *-tts در پاسخ سرور یافت نشد."
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                lastErr = e.localizedMessage ?: "خطای ارتباط در کشف مدل‌های Gemini TTS"
            }
        }
        Result.failure(RuntimeException(lastErr))
    }

    private fun reportTtsFailureThrottled(
        model: String?,
        title: String,
        cause: String,
        isQuotaError: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (isQuotaError) {
            synchronized(reportThrottleLock) {
                if (now - lastQuotaReportAtMs < 10 * 60_000L) return
                lastQuotaReportAtMs = now
            }
        }
        val comp = if (model.isNullOrBlank()) "GeminiAudioTtsService" else "GeminiAudioTtsService($model)"
        StudioQualityMonitor.reportError(
            category = QualityReportCategory.SERVICE_UNAVAILABLE,
            component = comp,
            title = title,
            causeSummary = cause
        )
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }
        private val reportThrottleLock = Any()
        @Volatile
        private var lastQuotaReportAtMs: Long = 0L

        val DEFAULT_AUDIO_MODELS = listOf(
            "gemini-3.8-flash-tts",
            "gemini-3.8-flash-lite-tts",
            "gemini-3.1-flash-tts-preview",
            "gemini-2.5-flash-preview-tts",
            "gemini-2.5-pro-preview-tts"
        )

        fun canUse(settings: AppSettings): Boolean =
            ApiChannelResolver.resolveGeminiAudioRequest(settings, settings.geminiTtsModelName).headers.isNotEmpty() ||
                ApiChannelResolver.resolveGeminiAudioChannel(settings).apiKey.isNotBlank()

        fun buildModelCandidates(
            preferredModel: String,
            discoveredModels: List<String> = emptyList()
        ): List<String> {
            val clean = preferredModel.trim().removePrefix("models/")
            return buildList {
                if (clean.isNotBlank() &&
                    !clean.equals("edge-tts", ignoreCase = true) &&
                    !clean.startsWith("tts-", ignoreCase = true) &&
                    !clean.equals("gemini-2.5-flash-preview-tts", ignoreCase = true)
                ) {
                    add(clean)
                }
                addAll(discoveredModels)
                addAll(DEFAULT_AUDIO_MODELS)
            }.distinct()
        }

        fun buildGeminiAudioPayload(text: String, voiceConfig: VoiceConfig): String {
            val directedPrompt = PersianSpeechNormalizer.prepareForGeminiAudio(text, voiceConfig)
            return """
                {
                  "contents": [{"role": "user", "parts": [{"text": ${jsonEscape(directedPrompt)}}]}],
                  "generationConfig": {
                    "responseModalities": ["AUDIO"],
                    "speechConfig": {
                      "voiceConfig": {
                        "prebuiltVoiceConfig": {
                          "voiceName": "${voiceConfig.geminiVoice.apiName}"
                        }
                      }
                    }
                  }
                }
            """.trimIndent()
        }

        fun extractAudioInlineData(rawResponse: String): Pair<String, String> {
            val root = json.parseToJsonElement(rawResponse).jsonObject
            val candidates = root["candidates"]?.jsonArray ?: throw IllegalStateException("پاسخ صوتی دریافت نشد.")
            val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw IllegalStateException("داده صوتی خالی است.")
            for (p in parts) {
                val inline = p.jsonObject["inlineData"]?.jsonObject ?: continue
                val mime = inline["mimeType"]?.jsonPrimitive?.content ?: "audio/L16;rate=24000"
                val data = inline["data"]?.jsonPrimitive?.content ?: continue
                return mime to data
            }
            throw IllegalStateException("فایل صوتی در پاسخ Gemini Audio وجود نداشت.")
        }

        private fun jsonEscape(value: String): String =
            "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t") + "\""
    }
}
