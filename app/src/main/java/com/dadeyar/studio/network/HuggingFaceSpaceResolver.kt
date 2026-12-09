package com.dadeyar.studio.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ResolvedSpace(
    val baseUrl: String,
    val apiName: String,
    val parameterCount: Int
)

/**
 * Automatically discovers and verifies live HuggingFace Gradio Spaces so the user never has
 * to manually hunt for or update Space URLs when a public Space sleeps or moves.
 * Supports transparent routing through [GatewayRelayConfig] when VPN is unavailable.
 */
class HuggingFaceSpaceResolver {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    suspend fun resolveWorkingSpace(
        searchQuery: String,
        preferredUrl: String,
        fallbackUrls: List<String>,
        preferredEndpoints: List<String>,
        relayConfig: GatewayRelayConfig? = null,
        strictEndpointMatch: Boolean = false
    ): Result<ResolvedSpace> {
        return resolveCandidateSpaces(
            searchQuery = searchQuery,
            preferredUrl = preferredUrl,
            fallbackUrls = fallbackUrls,
            preferredEndpoints = preferredEndpoints,
            relayConfig = relayConfig,
            maxCandidates = 1,
            strictEndpointMatch = strictEndpointMatch
        ).map { it.first() }
    }

    suspend fun resolveCandidateSpaces(
        searchQuery: String,
        preferredUrl: String,
        fallbackUrls: List<String>,
        preferredEndpoints: List<String>,
        relayConfig: GatewayRelayConfig? = null,
        maxCandidates: Int = 4,
        strictEndpointMatch: Boolean = false
    ): Result<List<ResolvedSpace>> = withContext(Dispatchers.IO) {
        val checked = LinkedHashSet<String>()
        val results = mutableListOf<ResolvedSpace>()
        val staticCandidates = (listOf(preferredUrl) + fallbackUrls)
            .mapNotNull { normalizeBaseUrl(it) }
            .map { relayConfig?.rewriteHfSpaceUrl(it) ?: it }
            .distinct()

        for (candidate in staticCandidates) {
            if (!checked.add(candidate)) continue
            probeSpace(candidate, preferredEndpoints, relayConfig, strictEndpointMatch)?.let {
                results.add(it)
                if (results.size >= maxCandidates) return@withContext Result.success(results)
            }
        }

        // Dynamic auto-discovery via HuggingFace Spaces search API (or Gateway Relay)
        val discovered = runCatching { fetchRunningSpacesFromHub(searchQuery, relayConfig) }
            .getOrDefault(emptyList())
            .map { relayConfig?.rewriteHfSpaceUrl(it) ?: it }
        for (candidate in discovered) {
            if (!checked.add(candidate)) continue
            probeSpace(candidate, preferredEndpoints, relayConfig, strictEndpointMatch)?.let {
                results.add(it)
                if (results.size >= maxCandidates) return@withContext Result.success(results)
            }
        }

        if (results.isNotEmpty()) {
            return@withContext Result.success(results)
        }

        val hint = if (relayConfig?.isActive == true) {
            "سرور رله بررسی شد اما فضای فعالی برای «$searchQuery» در دسترس نیست."
        } else {
            "در حال حاضر هیچ سرور آنلاین فعالی برای «$searchQuery» در HuggingFace در دسترس نیست (در ایران بدون VPN گزینه «رله بدون فیلترشکن» را در تنظیمات فعال کنید)."
        }
        Result.failure(RuntimeException(hint))
    }

    private fun fetchRunningSpacesFromHub(query: String, relayConfig: GatewayRelayConfig?): List<String> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val targetUrl = relayConfig?.hfSpacesSearchUrl(encoded, limit = 12)
            ?: "https://huggingface.co/api/spaces?search=$encoded&sort=likes&direction=-1&limit=12"
        val reqBuilder = Request.Builder().url(targetUrl).get()
        relayConfig?.applyAuthIfNeeded(reqBuilder, targetUrl)
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            return parseRunningGradioSpaceUrls(body)
        }
    }

    private fun probeSpace(
        baseUrl: String,
        preferredEndpoints: List<String>,
        relayConfig: GatewayRelayConfig?,
        strictEndpointMatch: Boolean = false
    ): ResolvedSpace? {
        val infoUrls = listOf("$baseUrl/gradio_api/info", "$baseUrl/info")
        for (url in infoUrls) {
            val reqBuilder = Request.Builder().url(url).get()
            relayConfig?.applyAuthIfNeeded(reqBuilder, url)
            val body = runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val s = if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                    if (!resp.isSuccessful) Log.d("HFResolver", "Probe $url -> HTTP ${resp.code}")
                    s
                }
            }.getOrDefault("")
            if (body.isBlank()) continue

            val endpoints = parseGradioNamedEndpoints(body)
            if (endpoints.isEmpty()) continue
            val matched = preferredEndpoints.firstOrNull { pref -> endpoints.any { it.equals(pref, ignoreCase = true) } }
            val chosen = when {
                matched != null -> matched
                strictEndpointMatch && preferredEndpoints.isNotEmpty() -> {
                    Log.d("HFResolver", "Skipping $baseUrl (no matching endpoint in $endpoints)")
                    return null
                }
                else -> endpoints.first()
            }
            val paramCount = countEndpointParameters(body, chosen)
            Log.d("HFResolver", "Probed $url -> endpoints=$endpoints chosen=$chosen params=$paramCount")
            return ResolvedSpace(baseUrl = baseUrl, apiName = chosen, parameterCount = paramCount)
        }
        return null
    }

    /**
     * Invokes a Gradio v4/v5 named endpoint using unmasked `/gradio_api/queue/join` + `/queue/data`
     * (so real errors like ZeroGPU daily quota exceeded are never masked as `data: null`),
     * automatically falling back to `/gradio_api/call/<ep>` when `/config` lacks the dependency ID.
     */
    fun invokeGradioEndpoint(
        httpClient: OkHttpClient,
        baseUrl: String,
        apiName: String,
        dataJsonArray: String,
        relayConfig: GatewayRelayConfig? = null
    ): GradioSseResult {
        val cleanBase = baseUrl.trimEnd('/')
        val cleanEndpoint = apiName.trimStart('/')
        val jsonMediaType = "application/json; charset=utf-8".toMediaType()
        val controlClient = httpClient.newBuilder()
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

        val fnIndex = lookupDependencyId(controlClient, cleanBase, cleanEndpoint, relayConfig)
        if (fnIndex != null) {
            val sessionHash = UUID.randomUUID().toString().replace("-", "").take(12)
            val joinPayload = """{"data":$dataJsonArray,"fn_index":$fnIndex,"session_hash":"$sessionHash"}"""
            val joinUrl = "$cleanBase/gradio_api/queue/join"
            val joinBuilder = Request.Builder().url(joinUrl).post(joinPayload.toRequestBody(jsonMediaType))
            relayConfig?.applyAuthIfNeeded(joinBuilder, joinUrl)
            val joined = runCatching {
                controlClient.newCall(joinBuilder.build()).execute().use { resp -> resp.isSuccessful }
            }.getOrDefault(false)
            if (joined) {
                val dataUrl = "$cleanBase/gradio_api/queue/data?session_hash=$sessionHash"
                val dataBuilder = Request.Builder().url(dataUrl).get()
                relayConfig?.applyAuthIfNeeded(dataBuilder, dataUrl)
                httpClient.newCall(dataBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = resp.body?.string().orEmpty()
                        throw RuntimeException(
                            sanitizeHttpErrorBody(resp.code, errBody, "خطای صف پردازش HuggingFace")
                        )
                    }
                    val collected = StringBuilder()
                    val reader = resp.body?.charStream()?.buffered()
                        ?: throw IllegalStateException("پاسخی از صف پردازش HuggingFace دریافت نشد.")
                    reader.use { br ->
                        while (true) {
                            val line = br.readLine() ?: break
                            val t = line.trim()
                            if (t.isNotEmpty()) {
                                collected.append(t).append('\n')
                                if (t.contains("\"process_completed\"") || t.contains("\"unexpected_error\"")) {
                                    break
                                }
                            }
                        }
                    }
                    return GradioSseParser.parseGradioQueueData(collected.toString(), cleanBase)
                }
            }
        }

        // Fallback to Gradio v4/v5 `/call/<ep>` SSE flow
        val callUrl = "$cleanBase/gradio_api/call/$cleanEndpoint"
        var eventId: String? = null
        var lastCallError: RuntimeException? = null
        for (attempt in 0..1) {
            val callReqBuilder = Request.Builder()
                .url(callUrl)
                .post("""{"data":$dataJsonArray}""".toRequestBody(jsonMediaType))
            relayConfig?.applyAuthIfNeeded(callReqBuilder, callUrl)
            val attemptResult = controlClient.newCall(callReqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val isTransient = resp.code in listOf(502, 503, 504, 524)
                    lastCallError = RuntimeException(
                        sanitizeHttpErrorBody(resp.code, body, "خطای شروع سرویس HuggingFace")
                    )
                    null to isTransient
                } else {
                    val eid = json.parseToJsonElement(body).jsonObject["event_id"]?.jsonPrimitive?.contentOrNull
                        ?: throw IllegalStateException("شناسه پردازش از HuggingFace دریافت نشد.")
                    eid to false
                }
            }
            if (attemptResult.first != null) {
                eventId = attemptResult.first
                break
            }
            if (attempt == 0 && attemptResult.second) {
                Thread.sleep(1500L)
                continue
            }
            throw (lastCallError ?: RuntimeException("خطای شروع سرویس HuggingFace"))
        }
        val resolvedEventId = eventId ?: throw (lastCallError ?: RuntimeException("شناسه پردازش از HuggingFace دریافت نشد."))

        val sseUrl = "$cleanBase/gradio_api/call/$cleanEndpoint/$resolvedEventId"
        val sseReqBuilder = Request.Builder().url(sseUrl).get()
        relayConfig?.applyAuthIfNeeded(sseReqBuilder, sseUrl)
        val sseBody = httpClient.newCall(sseReqBuilder.build()).execute().use { resp ->
            val txt = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw RuntimeException(
                    sanitizeHttpErrorBody(resp.code, txt, "خطای دریافت خروجی HuggingFace")
                )
            }
            txt
        }
        return GradioSseParser.parseGradioSse(sseBody, cleanBase)
    }

    private fun lookupDependencyId(
        httpClient: OkHttpClient,
        cleanBase: String,
        cleanEndpoint: String,
        relayConfig: GatewayRelayConfig?
    ): Int? {
        for (cfgUrl in listOf("$cleanBase/config", "$cleanBase/gradio_api/config")) {
            val reqBuilder = Request.Builder().url(cfgUrl).get()
            relayConfig?.applyAuthIfNeeded(reqBuilder, cfgUrl)
            val body = runCatching {
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
            if (body.isBlank()) continue
            val parsed = parseDependencyIdForEndpoint(body, cleanEndpoint)
            if (parsed != null) return parsed
        }
        return null
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun sanitizeHttpErrorBody(code: Int, rawBody: String, contextFa: String): String {
            val trimmed = rawBody.trim()
            val lower = trimmed.lowercase()
            val isHtmlOrCloudflare = lower.contains("<!doctype html") ||
                lower.contains("<html") ||
                lower.contains("/cdn-cgi/")
            val isGatewayTimeout = code in listOf(502, 503, 504, 520, 522, 524)
            return when {
                isHtmlOrCloudflare || isGatewayTimeout ->
                    "$contextFa ($code): سرور واسط یا HuggingFace به‌دلیل شلوغی/تایم‌اوت پاسخ نداد."
                trimmed.isBlank() ->
                    "$contextFa ($code)"
                else ->
                    "$contextFa ($code): ${trimmed.take(140)}"
            }
        }

        fun normalizeBaseUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        }

        fun parseRunningGradioSpaceUrls(apiJson: String): List<String> {
            val arr = runCatching { json.parseToJsonElement(apiJson).jsonArray }.getOrNull() ?: return emptyList()
            val out = mutableListOf<String>()
            for (elem in arr) {
                val obj = elem as? JsonObject ?: continue
                val sdk = obj["sdk"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (sdk.isNotBlank() && !sdk.equals("gradio", ignoreCase = true)) continue
                val stage = obj["runtime"]?.jsonObject?.get("stage")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (stage.isNotBlank() && !stage.equals("RUNNING", ignoreCase = true)) continue

                val host = obj["host"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (host.startsWith("http://") || host.startsWith("https://")) {
                    out.add(host.trimEnd('/'))
                    continue
                }
                val directSubdomain = obj["subdomain"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                if (directSubdomain.isNotBlank()) {
                    out.add("https://$directSubdomain.hf.space")
                    continue
                }
                val id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val subdomain = spaceIdToHfSubdomain(id)
                if (subdomain.isNotBlank()) {
                    out.add("https://$subdomain.hf.space")
                }
            }
            return out.distinct()
        }

        fun spaceIdToHfSubdomain(spaceId: String): String {
            val parts = spaceId.trim().split("/")
            if (parts.size != 2) return ""
            val cleanOwner = parts[0].lowercase().replace(Regex("[^a-z0-9-]"), "-")
            val cleanName = parts[1].lowercase().replace(Regex("[^a-z0-9-]"), "-")
            return "$cleanOwner-$cleanName".replace(Regex("-+"), "-").trim('-')
        }

        fun parseGradioNamedEndpoints(infoJson: String): List<String> {
            val root = runCatching { json.parseToJsonElement(infoJson).jsonObject }.getOrNull() ?: return emptyList()
            val named = root["named_endpoints"] as? JsonObject ?: return emptyList()
            return named.keys.toList()
        }

        fun countEndpointParameters(infoJson: String, endpointName: String): Int {
            val root = runCatching { json.parseToJsonElement(infoJson).jsonObject }.getOrNull() ?: return 0
            val named = root["named_endpoints"] as? JsonObject ?: return 0
            val epObj = named[endpointName] as? JsonObject ?: return 0
            val params = epObj["parameters"] as? JsonArray ?: return 0
            return params.size
        }

        fun parseDependencyIdForEndpoint(configJson: String, endpointName: String): Int? {
            val clean = endpointName.trimStart('/')
            val root = runCatching { json.parseToJsonElement(configJson).jsonObject }.getOrNull() ?: return null
            val deps = root["dependencies"] as? JsonArray ?: return null
            for (elem in deps) {
                val obj = elem as? JsonObject ?: continue
                val api = (obj["api_name"] as? JsonPrimitive)?.contentOrNull?.trimStart('/') ?: continue
                if (api.equals(clean, ignoreCase = true)) {
                    val id = (obj["id"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
                    if (id != null) return id
                }
            }
            return null
        }
    }
}

data class GradioSseResult(
    val mediaUrl: String? = null,
    val textValue: String? = null,
    val errorMessage: String? = null
)

/**
 * Shared parser for Gradio v4/v5 SSE event streams (`/gradio_api/call/<ep>/<event_id>`).
 * Handles `event: error`, multi-output arrays (such as Seed-VC `[stream_audio, full_audio]`),
 * nested `{"video": ...}` objects, and text outputs cleanly.
 */
object GradioSseParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseGradioSse(sseBody: String, baseUrl: String): GradioSseResult {
        val cleanBase = baseUrl.trimEnd('/')
        var lastEvent = ""
        val foundMediaUrls = mutableListOf<String>()
        var foundText: String? = null
        var errorMessage: String? = null

        for (line in sseBody.lines()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("event:")) {
                lastEvent = trimmed.removePrefix("event:").trim().lowercase()
            } else if (trimmed.startsWith("data:")) {
                val dataStr = trimmed.removePrefix("data:").trim()
                if (lastEvent == "error") {
                    errorMessage = formatGradioErrorMessage(dataStr)
                    continue
                }
                if (lastEvent != "complete" && lastEvent.isNotEmpty() && lastEvent != "generating") continue
                if (dataStr.isBlank() || dataStr == "null" || !dataStr.startsWith("[")) continue
                val arr = runCatching { json.parseToJsonElement(dataStr).jsonArray }.getOrNull() ?: continue
                for (elem in arr) {
                    extractMediaUrlsRecursive(elem, cleanBase, foundMediaUrls)
                    if (foundText == null) {
                        val txt = when (elem) {
                            is JsonPrimitive -> elem.contentOrNull?.takeIf { it.isNotBlank() && !it.startsWith("http") }
                            is JsonObject -> (elem["text"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                            else -> null
                        }
                        if (txt != null) foundText = txt.trim()
                    }
                }
            }
        }

        val resolvedError = if (foundMediaUrls.isEmpty() && foundText == null) {
            errorMessage
        } else {
            null
        }
        return GradioSseResult(
            mediaUrl = foundMediaUrls.lastOrNull(),
            textValue = foundText,
            errorMessage = resolvedError
        )
    }

    /**
     * Parses Gradio `/gradio_api/queue/data` stream lines so `process_completed` failures
     * (including `ZeroGPU quota exceeded`) and output payloads are extracted verbatim.
     */
    fun parseGradioQueueData(sseBody: String, baseUrl: String): GradioSseResult {
        val cleanBase = baseUrl.trimEnd('/')
        val foundMediaUrls = mutableListOf<String>()
        var foundText: String? = null
        var errorMessage: String? = null

        for (line in sseBody.lines()) {
            val trimmed = line.trim()
            if (!trimmed.startsWith("data:")) continue
            val dataStr = trimmed.removePrefix("data:").trim()
            if (dataStr.isBlank() || dataStr == "null" || !dataStr.startsWith("{")) continue
            val obj = runCatching { json.parseToJsonElement(dataStr).jsonObject }.getOrNull() ?: continue
            val msg = (obj["msg"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (msg == "unexpected_error") {
                val rawErr = (obj["message"] as? JsonPrimitive)?.contentOrNull
                    ?: (obj["error"] as? JsonPrimitive)?.contentOrNull
                    ?: dataStr
                errorMessage = formatGradioErrorMessage(rawErr)
                continue
            }
            if (msg != "process_completed") continue

            val success = (obj["success"] as? JsonPrimitive)?.contentOrNull?.toBooleanStrictOrNull() ?: false
            val outObj = obj["output"] as? JsonObject
            if (!success) {
                val errTxt = (outObj?.get("error") as? JsonPrimitive)?.contentOrNull
                    ?: (obj["title"] as? JsonPrimitive)?.contentOrNull
                    ?: (outObj?.get("title") as? JsonPrimitive)?.contentOrNull
                    ?: ""
                errorMessage = formatGradioErrorMessage(errTxt.ifBlank { dataStr })
                continue
            }
            val arr = outObj?.get("data") as? JsonArray ?: continue
            for (elem in arr) {
                extractMediaUrlsRecursive(elem, cleanBase, foundMediaUrls)
                if (foundText == null) {
                    val txt = when (elem) {
                        is JsonPrimitive -> elem.contentOrNull?.takeIf { it.isNotBlank() && !it.startsWith("http") }
                        is JsonObject -> (elem["text"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                        else -> null
                    }
                    if (txt != null) foundText = txt.trim()
                }
            }
        }

        val resolvedError = if (foundMediaUrls.isEmpty() && foundText == null) errorMessage else null
        return GradioSseResult(
            mediaUrl = foundMediaUrls.lastOrNull(),
            textValue = foundText,
            errorMessage = resolvedError
        )
    }

    private fun extractMediaUrlsRecursive(elem: kotlinx.serialization.json.JsonElement, cleanBase: String, out: MutableList<String>) {
        when (elem) {
            is JsonObject -> {
                val url = (elem["url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                if (url != null) {
                    out.add(normalizeUrlOrFile(url, cleanBase))
                    return
                }
                val path = (elem["path"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                if (path != null) {
                    out.add(normalizeUrlOrFile(path, cleanBase))
                    return
                }
                (elem["video"] as? JsonObject)?.let { extractMediaUrlsRecursive(it, cleanBase, out) }
                (elem["audio"] as? JsonObject)?.let { extractMediaUrlsRecursive(it, cleanBase, out) }
                (elem["image"] as? JsonObject)?.let { extractMediaUrlsRecursive(it, cleanBase, out) }
            }
            is JsonArray -> elem.forEach { extractMediaUrlsRecursive(it, cleanBase, out) }
            else -> Unit
        }
    }

    private fun normalizeUrlOrFile(raw: String, cleanBase: String): String {
        val t = raw.trim()
        return if (t.startsWith("http://", ignoreCase = true) || t.startsWith("https://", ignoreCase = true)) {
            t
        } else {
            "$cleanBase/gradio_api/file=$t"
        }
    }

    private fun formatGradioErrorMessage(rawData: String): String {
        val raw = rawData.trim()
        val parsedElem = runCatching { json.parseToJsonElement(raw) }.getOrNull()
        val parsedMsg = when (parsedElem) {
            is JsonPrimitive -> if (parsedElem.isString) parsedElem.contentOrNull else null
            is JsonObject -> (parsedElem["message"] as? JsonPrimitive)?.contentOrNull
                ?: (parsedElem["error"] as? JsonPrimitive)?.contentOrNull
                ?: (parsedElem["detail"] as? JsonPrimitive)?.contentOrNull
            else -> null
        }
        val isJsonNullErrorObject = parsedElem is JsonObject && parsedMsg.isNullOrBlank() && (
            parsedElem.containsKey("error") || parsedElem.containsKey("message") || parsedElem.containsKey("detail")
        )
        val msg = parsedMsg?.trim().orEmpty().ifBlank {
            if (raw.equals("null", ignoreCase = true) || raw.isBlank() || parsedElem is JsonNull || isJsonNullErrorObject) {
                ""
            } else {
                raw
            }
        }
        return when {
            msg.isBlank() ->
                "سرور رایگان HuggingFace درخواست را رد کرد یا موقتاً شلوغ است؛ چند لحظه بعد دوباره تلاش کنید یا از روش آفلاین / Colab استفاده کنید."
            (msg.contains("ZeroGPU", ignoreCase = true) || msg.contains("GPU", ignoreCase = true)) &&
                (msg.contains("quota", ignoreCase = true) ||
                    msg.contains("exceed", ignoreCase = true) ||
                    msg.contains("limit", ignoreCase = true) ||
                    msg.contains("runs", ignoreCase = true)) ->
                "سهمیه موقت GPU رایگان HuggingFace (ZeroGPU) پر شده است. می‌توانید توکن رایگان شخصی HuggingFace خود را در تنظیمات (بخش ۲) وارد کنید، چند ساعت بعد دوباره تلاش کنید، یا از سرور GPU رایگان Colab/Kaggle استفاده کنید."
            else ->
                "پاسخ خطا از سرور HuggingFace: ${msg.take(180)}"
        }
    }
}
