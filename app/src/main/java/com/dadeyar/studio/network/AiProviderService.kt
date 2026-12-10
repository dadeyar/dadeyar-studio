package com.dadeyar.studio.network

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiThinkingEffort
import com.dadeyar.studio.data.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class AiProviderService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(310, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API وارد نشده است."))
        }
        val model = settings.aiModelName.trim()
            .takeUnless { looksLikeApiKey(it) }
            .orEmpty()
            .ifBlank { "gemini-4-hydrogen" }

        val res = generateText(
            settings = settings,
            systemPrompt = "Reply with only one word: OK",
            userPrompt = "Ping"
        )
        res.fold(
            onSuccess = {
                Result.success("اتصال به مدل $model برقرار شد ✅ (${it.trim().take(40)})")
            },
            onFailure = { err ->
                Result.failure(err)
            }
        )
    }

    suspend fun fetchAvailableModels(settings: AppSettings): Result<List<String>> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا کلید API را وارد کنید."))
        }
        try {
            val req = when (settings.aiProviderType) {
                AiProviderType.GEMINI -> Request.Builder()
                    .url(buildGeminiModelsEndpoint(cleanKey, settings.aiCustomBaseUrl))
                    .header("x-goog-api-key", cleanKey)
                    .get()
                    .build()
                AiProviderType.OPENAI_COMPATIBLE -> Request.Builder()
                    .url(buildOpenAiModelsEndpoint(settings.aiCustomBaseUrl))
                    .header("Authorization", "Bearer $cleanKey")
                    .get()
                    .build()
            }
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        RuntimeException("خطا در دریافت لیست مدل‌ها (HTTP ${resp.code}): ${friendlyHttpError(resp.code, bodyStr)}")
                    )
                }
                val parsed = when (settings.aiProviderType) {
                    AiProviderType.GEMINI -> parseGeminiModelsJson(bodyStr)
                    AiProviderType.OPENAI_COMPATIBLE -> parseOpenAiModelsJson(bodyStr)
                }
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("مدل فعالی در پاسخ سرور یافت نشد."))
                } else {
                    Result.success(parsed)
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("عدم موفقیت دریافت لیست مدل‌ها: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun generateText(
        settings: AppSettings,
        systemPrompt: String,
        userPrompt: String,
        temperature: Float? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API هوش مصنوعی در تنظیمات وارد نشده است."))
        }
        val model = settings.aiModelName.trim()
            .takeUnless { looksLikeApiKey(it) }
            .orEmpty()
            .ifBlank { "gemini-4-hydrogen" }
        val effort = settings.aiThinkingEffort

        return@withContext when (settings.aiProviderType) {
            AiProviderType.GEMINI -> {
                val primaryPayload = buildGeminiTextPayload(systemPrompt, userPrompt, effort = effort, model = model, temperature = temperature)
                val fallbackPayload = if (effort != AiThinkingEffort.AUTO) {
                    buildGeminiTextPayload(systemPrompt, userPrompt, effort = AiThinkingEffort.AUTO, model = model, temperature = temperature)
                } else null
                callGeminiRest(
                    apiKey = cleanKey,
                    model = model,
                    customBaseUrl = settings.aiCustomBaseUrl,
                    payload = primaryPayload,
                    fallbackPayloadWithoutEffort = fallbackPayload
                )
            }
            AiProviderType.OPENAI_COMPATIBLE -> {
                val primaryPayload = buildOpenAiPayload(model, systemPrompt, userPrompt, effort = effort, temperature = temperature)
                val fallbackPayload = if (effort != AiThinkingEffort.AUTO) {
                    buildOpenAiPayload(model, systemPrompt, userPrompt, effort = AiThinkingEffort.AUTO, temperature = temperature)
                } else null
                callOpenAiCompatible(
                    apiKey = cleanKey,
                    model = model,
                    customBaseUrl = settings.aiCustomBaseUrl,
                    payload = primaryPayload,
                    fallbackPayloadWithoutEffort = fallbackPayload
                )
            }
        }
    }

    suspend fun generateMultimodal(
        settings: AppSettings,
        prompt: String,
        mimeType: String,
        base64Data: String,
        suppressQualityReport: Boolean = false,
        temperature: Float? = null
    ): Result<String> = generateMultimodalParts(
        settings = settings,
        prompt = prompt,
        mediaParts = listOf(mimeType to base64Data),
        suppressQualityReport = suppressQualityReport,
        temperature = temperature
    )

    suspend fun generateMultimodalParts(
        settings: AppSettings,
        prompt: String,
        mediaParts: List<Pair<String, String>>,
        suppressQualityReport: Boolean = false,
        temperature: Float? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API هوش مصنوعی در تنظیمات وارد نشده است."))
        }

        val hasAudio = mediaParts.any { it.first.startsWith("audio/", ignoreCase = true) }
        val hasImage = mediaParts.any { it.first.startsWith("image/", ignoreCase = true) }
        val hasVideo = mediaParts.any { it.first.startsWith("video/", ignoreCase = true) }
        if (hasVideo) {
            return@withContext Result.failure(
                IllegalArgumentException("ارسال مستقیم فایل ویدئوی باینری پشتیبانی نمی‌شود (استودیو فریم‌های کلیدی را به‌صورت خودکار به‌عنوان تصویر تحلیل می‌کند).")
            )
        }
        validateMultimodalParts(mediaParts).onFailure { return@withContext Result.failure(it) }

        val sttCandidate = settings.aiSttModelName.trim().takeUnless { looksLikeApiKey(it) }.orEmpty()
        val visionCandidate = settings.aiVisionModelName.trim().takeUnless { looksLikeApiKey(it) }.orEmpty()
        val defaultModel = settings.aiModelName.trim().takeUnless { looksLikeApiKey(it) }.orEmpty().ifBlank { "gemini-4-hydrogen" }
        val model = when {
            hasAudio && !hasImage && sttCandidate.isNotBlank() && !sttCandidate.contains("whisper", ignoreCase = true) -> sttCandidate
            hasImage && visionCandidate.isNotBlank() -> visionCandidate
            else -> defaultModel
        }
        val effort = settings.aiThinkingEffort

        return@withContext when (settings.aiProviderType) {
            AiProviderType.GEMINI -> {
                val primaryPayload = buildGeminiMultiPartsPayload(prompt, mediaParts, effort = effort, model = model, temperature = temperature)
                val fallbackPayload = if (effort != AiThinkingEffort.AUTO) {
                    buildGeminiMultiPartsPayload(prompt, mediaParts, effort = AiThinkingEffort.AUTO, model = model, temperature = temperature)
                } else null
                callGeminiRest(
                    apiKey = cleanKey,
                    model = model,
                    customBaseUrl = settings.aiCustomBaseUrl,
                    payload = primaryPayload,
                    fallbackPayloadWithoutEffort = fallbackPayload,
                    suppressQualityReport = suppressQualityReport
                )
            }
            AiProviderType.OPENAI_COMPATIBLE -> {
                val supported = mediaParts.all {
                    it.first.startsWith("image/", ignoreCase = true) ||
                        it.first.startsWith("audio/", ignoreCase = true)
                }
                if (!supported) {
                    return@withContext Result.failure(
                        IllegalArgumentException("فرمت رسانه انتخاب‌شده در حالت OpenAI-Compatible پشتیبانی نمی‌شود.")
                    )
                }
                val primaryPayload = buildOpenAiMultiPartsPayload(model, prompt, mediaParts, effort = effort, temperature = temperature)
                val fallbackPayload = if (effort != AiThinkingEffort.AUTO) {
                    buildOpenAiMultiPartsPayload(model, prompt, mediaParts, effort = AiThinkingEffort.AUTO, temperature = temperature)
                } else null
                val upstreamGoogleKey = if (hasAudio && !settings.aiCustomBaseUrl.contains("googleapis.com", ignoreCase = true)) {
                    resolveHealthyPersonalGoogleKey(settings, excludeKey = cleanKey)
                } else null
                callOpenAiCompatible(
                    apiKey = cleanKey,
                    model = model,
                    customBaseUrl = settings.aiCustomBaseUrl,
                    payload = primaryPayload,
                    fallbackPayloadWithoutEffort = fallbackPayload,
                    suppressQualityReport = suppressQualityReport,
                    upstreamGoogApiKey = upstreamGoogleKey
                )
            }
        }
    }

    /**
     * Zero-HuggingFace-dependency STT & audio understanding via user's Google AI Studio key pool
     * (`/v1/relay/gemini/...` or direct Gemini REST) with silent `GeminiKeyPoolTracker` failover.
     */
    suspend fun generateAudioViaGeminiKeyPool(
        settings: AppSettings,
        prompt: String,
        wavBytesBase64: String,
        temperature: Float? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val explicitPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
        if (explicitPool.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("کلید Google AI Studio در استخر موتور ۲ ثبت نشده است."))
        }
        val mediaParts = listOf("audio/wav" to wavBytesBase64)
        validateMultimodalParts(mediaParts).onFailure { return@withContext Result.failure(it) }

        val orderedKeys = GeminiKeyPoolTracker.orderKeys(explicitPool)
        val modelCandidates = listOf("gemini-3.5-flash-lite", "gemini-2.5-flash")
        val hasMultipleKeys = orderedKeys.size > 1
        val max429Retries = if (hasMultipleKeys) 0 else 1
        var lastError = "سرویس رونویس Gemini Audio در دسترس نبود."

        keyLoop@ for (keyOverride in orderedKeys) {
            for (model in modelCandidates) {
                val resolved = ApiChannelResolver.resolveGeminiAudioRequest(settings, model, explicitKeyOverride = keyOverride)
                if (resolved.headers.isEmpty()) continue@keyLoop
                val payload = buildGeminiMultiPartsPayload(
                    prompt = prompt,
                    mediaParts = mediaParts,
                    effort = AiThinkingEffort.AUTO,
                    model = model,
                    temperature = temperature
                )
                try {
                    val snapshot = GatewayRateLimitSupport.executeWithRetry(
                        client = client,
                        buildRequest = {
                            val builder = Request.Builder().url(resolved.url)
                            resolved.headers.forEach { (k, v) -> builder.header(k, v) }
                            builder.post(payload.toRequestBody(jsonMediaType)).build()
                        },
                        max429Retries = max429Retries,
                        maxTransientRetries = 1
                    )
                    if (snapshot.isSuccessful) {
                        val txt = extractGeminiCandidateText(snapshot.bodyText).trim()
                        if (txt.isNotBlank()) {
                            GeminiKeyPoolTracker.markSuccess(keyOverride)
                            return@withContext Result.success(txt)
                        }
                    } else {
                        val detail = friendlyHttpError(snapshot.code, snapshot.bodyText)
                        lastError = "خطای سرویس رونویس Gemini ($model • ${snapshot.code}): $detail"
                        if (GeminiKeyPoolTracker.isKeyOrQuotaFailure(snapshot.code, snapshot.bodyText)) {
                            GeminiKeyPoolTracker.markFailure(keyOverride, snapshot.code, snapshot.bodyText)
                            continue@keyLoop
                        }
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    lastError = "خطای ارتباط با سرویس رونویس Gemini: ${e.localizedMessage ?: "نامشخص"}"
                }
            }
            GeminiKeyPoolTracker.markFailure(keyOverride, 503, lastError)
        }
        Result.failure(RuntimeException(lastError))
    }

    suspend fun transcribeAudioFile(
        settings: AppSettings,
        audioFile: File,
        language: String = "fa",
        promptHint: String = "",
        suppressQualityReport: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveAudioChannel(settings)
        val cleanKey = channel.apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API صوت/اصلی وارد نشده است."))
        }
        if (!audioFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی یافت نشد."))
        }

        val sttModel = channel.model.ifBlank { "whisper-1" }
        val endpoint = buildOpenAiTranscriptionsEndpoint(channel.baseUrl)
        val mime = when {
            audioFile.name.endsWith(".mp3", ignoreCase = true) -> "audio/mpeg"
            audioFile.name.endsWith(".m4a", ignoreCase = true) -> "audio/mp4"
            audioFile.name.endsWith(".ogg", ignoreCase = true) -> "audio/ogg"
            else -> "audio/wav"
        }

        // Fast path per dadeyar-api (commit 559cac8): if pointing at Dadeyar Gateway and user has
        // healthy Google AI Studio keys, try X-Upstream-Goog-Api-Key first, then automatically
        // fall back without upstream key to server-side faster-whisper CPU.
        val isGatewayStt = !endpoint.contains("googleapis.com", ignoreCase = true) &&
            !endpoint.contains("api.openai.com", ignoreCase = true)
        val upstreamKeyCandidate = if (isGatewayStt) {
            resolveHealthyPersonalGoogleKey(settings, excludeKey = cleanKey)
        } else null
        val upstreamAttempts: List<String?> = if (upstreamKeyCandidate != null) {
            listOf(upstreamKeyCandidate, null)
        } else {
            listOf(null)
        }

        var lastError: String? = null
        var lastException: Exception? = null
        try {
            for (upstreamKey in upstreamAttempts) {
                val reqBuilder = {
                    val multipart = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("file", audioFile.name, audioFile.asRequestBody(mime.toMediaType()))
                        .addFormDataPart("model", sttModel)
                        .apply {
                            if (language.isNotBlank()) addFormDataPart("language", language.trim())
                            if (promptHint.isNotBlank()) addFormDataPart("prompt", promptHint.trim())
                        }
                        .build()
                    Request.Builder()
                        .url(endpoint)
                        .header("Authorization", "Bearer $cleanKey")
                        .apply {
                            if (!upstreamKey.isNullOrBlank()) {
                                header("X-Upstream-Goog-Api-Key", upstreamKey)
                            }
                        }
                        .post(multipart)
                        .build()
                }

                val snapshot = GatewayRateLimitSupport.executeWithRetry(
                    client = client,
                    buildRequest = reqBuilder,
                    max429Retries = if (upstreamKey != null) 1 else 3,
                    maxTransientRetries = if (upstreamKey != null) 0 else 2
                )
                if (!snapshot.isSuccessful) {
                    if (upstreamKey != null &&
                        (GeminiKeyPoolTracker.isKeyOrQuotaFailure(snapshot.code, snapshot.bodyText) || snapshot.code >= 500)
                    ) {
                        GeminiKeyPoolTracker.markFailure(upstreamKey, snapshot.code, snapshot.bodyText)
                        lastError = friendlyHttpError(snapshot.code, snapshot.bodyText)
                        continue
                    }
                    return@withContext Result.failure(
                        RuntimeException(friendlyHttpError(snapshot.code, snapshot.bodyText))
                    )
                }
                val parsed = runCatching {
                    json.parseToJsonElement(snapshot.bodyText).jsonObject["text"]?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                val finalTxt = (parsed ?: snapshot.bodyText).trim()
                if (finalTxt.isNotBlank()) {
                    if (upstreamKey != null) GeminiKeyPoolTracker.markSuccess(upstreamKey)
                    return@withContext Result.success(finalTxt)
                }
                lastError = "متنی از فایل صوتی استخراج نشد."
            }
            Result.failure(IllegalStateException(lastError ?: "متنی از فایل صوتی استخراج نشد."))
        } catch (e: Exception) {
            lastException = e
            if (!suppressQualityReport && e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiProviderService(STT:$sttModel)",
                    title = "خطای تبدیل صوت به متن (/v1/audio/transcriptions)",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای ارتباط با سرویس STT: ${lastException.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private suspend fun callGeminiRest(
        apiKey: String,
        model: String,
        customBaseUrl: String,
        payload: String,
        fallbackPayloadWithoutEffort: String? = null,
        suppressQualityReport: Boolean = false
    ): Result<String> = executeJsonChatRequest(
        componentLabel = "AiProviderService(Gemini:$model)",
        serverDisplayName = "Gemini",
        endpointUrl = buildGeminiEndpoint(model, apiKey, customBaseUrl),
        authHeaderName = "x-goog-api-key",
        authHeaderValue = apiKey.trim(),
        payload = payload,
        fallbackPayloadWithoutEffort = fallbackPayloadWithoutEffort,
        suppressQualityReport = suppressQualityReport,
        extractText = { body -> extractGeminiCandidateText(body) }
    )

    private fun resolveHealthyPersonalGoogleKey(settings: AppSettings, excludeKey: String): String? {
        val pool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
            .filter { it.isNotBlank() && it != excludeKey && (it.startsWith("AIza") || it.startsWith("AQ.")) }
        if (pool.isEmpty()) return null
        return GeminiKeyPoolTracker.orderKeys(pool).firstOrNull { !GeminiKeyPoolTracker.isKeyInCooldown(it) }
    }

    private suspend fun callOpenAiCompatible(
        apiKey: String,
        model: String,
        customBaseUrl: String,
        payload: String,
        fallbackPayloadWithoutEffort: String? = null,
        suppressQualityReport: Boolean = false,
        upstreamGoogApiKey: String? = null
    ): Result<String> {
        if (!upstreamGoogApiKey.isNullOrBlank()) {
            val primaryRes = executeJsonChatRequest(
                componentLabel = "AiProviderService(OpenAI:$model)",
                serverDisplayName = "سرویس هوش مصنوعی",
                endpointUrl = buildOpenAiEndpoint(customBaseUrl),
                authHeaderName = "Authorization",
                authHeaderValue = "Bearer ${apiKey.trim()}",
                extraHeaders = mapOf("X-Upstream-Goog-Api-Key" to upstreamGoogApiKey),
                payload = payload,
                fallbackPayloadWithoutEffort = fallbackPayloadWithoutEffort,
                suppressQualityReport = true,
                extractText = { body -> extractOpenAiMessageText(body) }
            )
            if (primaryRes.isSuccess) {
                GeminiKeyPoolTracker.markSuccess(upstreamGoogApiKey)
                return primaryRes
            }
            GeminiKeyPoolTracker.markFailure(upstreamGoogApiKey, 429, primaryRes.exceptionOrNull()?.message.orEmpty())
        }
        return executeJsonChatRequest(
            componentLabel = "AiProviderService(OpenAI:$model)",
            serverDisplayName = "سرویس هوش مصنوعی",
            endpointUrl = buildOpenAiEndpoint(customBaseUrl),
            authHeaderName = "Authorization",
            authHeaderValue = "Bearer ${apiKey.trim()}",
            payload = payload,
            fallbackPayloadWithoutEffort = fallbackPayloadWithoutEffort,
            suppressQualityReport = suppressQualityReport,
            extractText = { body -> extractOpenAiMessageText(body) }
        )
    }

    private suspend fun executeJsonChatRequest(
        componentLabel: String,
        serverDisplayName: String,
        endpointUrl: String,
        authHeaderName: String,
        authHeaderValue: String,
        payload: String,
        fallbackPayloadWithoutEffort: String?,
        suppressQualityReport: Boolean = false,
        extraHeaders: Map<String, String> = emptyMap(),
        extractText: (String) -> String
    ): Result<String> {
        var activePayload = payload
        var remainingEffortFallback = fallbackPayloadWithoutEffort
        try {
            while (true) {
                val bodyToSend = activePayload
                val snapshot = GatewayRateLimitSupport.executeWithRetry(
                    client = client,
                    buildRequest = {
                        Request.Builder()
                            .url(endpointUrl)
                            .header(authHeaderName, authHeaderValue)
                            .apply {
                                extraHeaders.forEach { (k, v) -> header(k, v) }
                            }
                            .post(bodyToSend.toRequestBody(jsonMediaType))
                            .build()
                    },
                    max429Retries = 3,
                    maxTransientRetries = 2
                )
                if (snapshot.isSuccessful) {
                    return Result.success(extractText(snapshot.bodyText))
                }
                if (snapshot.code == 400 && remainingEffortFallback != null) {
                    activePayload = remainingEffortFallback
                    remainingEffortFallback = null
                    continue
                }
                val friendly = friendlyHttpError(snapshot.code, snapshot.bodyText)
                if (!suppressQualityReport) {
                    com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                        category = if (snapshot.code in listOf(400, 401, 403)) {
                            com.dadeyar.studio.quality.QualityReportCategory.SETTINGS_OR_API
                        } else {
                            com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE
                        },
                        component = componentLabel,
                        title = if (serverDisplayName == "Gemini") {
                            "خطای سرویس هوش مصنوعی Gemini (HTTP ${snapshot.code})"
                        } else {
                            "خطای سرویس هوش مصنوعی (${snapshot.code})"
                        },
                        causeSummary = friendly
                    )
                }
                return Result.failure(RuntimeException(friendly))
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            if (!suppressQualityReport) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = componentLabel,
                    title = if (serverDisplayName == "Gemini") "اختلال اتصال به سرور Gemini" else "اختلال اتصال به سرویس هوش مصنوعی",
                    throwable = e
                )
            }
            return Result.failure(RuntimeException("خطای ارتباط با $serverDisplayName: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    companion object {
        fun looksLikeApiKey(raw: String): Boolean {
            val t = raw.trim()
            if (t.isBlank()) return false
            if (t.startsWith("AIza") || t.startsWith("AQ.") || t.startsWith("sk-") ||
                t.startsWith("dd_") || t.startsWith("hf_") || t.startsWith("gsk_")
            ) return true
            return t.length >= 44 && !t.contains(" ") && !t.contains('/') &&
                !t.contains("gemini", true) && !t.contains("whisper", true) &&
                !t.contains("gpt", true) && !t.contains("claude", true)
        }

        const val MAX_MULTIMODAL_IMAGES = 10
        const val MAX_SINGLE_IMAGE_BYTES = 10_000_000L
        const val MAX_TOTAL_IMAGE_BYTES = 25_000_000L
        const val MAX_AUDIO_DECODED_BYTES = 25_000_000L
        private val SUPPORTED_IMAGE_MIMES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif")

        fun estimateDecodedBase64Bytes(base64Data: String): Long {
            val len = base64Data.length
            if (len == 0) return 0L
            return (len.toLong() * 3L) / 4L
        }

        fun validateMultimodalParts(mediaParts: List<Pair<String, String>>): Result<Unit> {
            val images = mediaParts.filter { it.first.startsWith("image/", ignoreCase = true) }
            if (images.size > MAX_MULTIMODAL_IMAGES) {
                return Result.failure(
                    IllegalArgumentException("حداکثر $MAX_MULTIMODAL_IMAGES تصویر هم‌زمان در هر درخواست قابل ارسال است.")
                )
            }
            var totalImageBytes = 0L
            for ((mime, b64) in images) {
                val cleanMime = mime.lowercase().substringBefore(';').trim()
                if (cleanMime !in SUPPORTED_IMAGE_MIMES) {
                    return Result.failure(
                        IllegalArgumentException("فرمت تصویر $cleanMime پشتیبانی نمی‌شود (مجاز: JPEG, PNG, WEBP, GIF).")
                    )
                }
                val bytes = estimateDecodedBase64Bytes(b64)
                if (bytes > MAX_SINGLE_IMAGE_BYTES) {
                    return Result.failure(IllegalArgumentException("حجم یکی از تصاویر بیش از سقف ۱۰ مگابایت است."))
                }
                totalImageBytes += bytes
            }
            if (totalImageBytes > MAX_TOTAL_IMAGE_BYTES) {
                return Result.failure(IllegalArgumentException("مجموع حجم تصاویر بیش از سقف ۲۵ مگابایت است."))
            }
            for ((mime, b64) in mediaParts.filter { it.first.startsWith("audio/", ignoreCase = true) }) {
                val bytes = estimateDecodedBase64Bytes(b64)
                if (bytes > MAX_AUDIO_DECODED_BYTES) {
                    return Result.failure(
                        IllegalArgumentException("حجم صوت ($mime) بیش از سقف ۲۵ مگابایت است؛ لطفاً از STT تکه‌ای استفاده کنید.")
                    )
                }
            }
            return Result.success(Unit)
        }

        fun isBinaryUnsupportedError(message: String?): Boolean {
            val m = message.orEmpty()
            return m.contains("422") ||
                m.contains("باینری") ||
                m.contains("Antigravity CLI", ignoreCase = true) ||
                m.contains("پشتیبانی نمی‌کند")
        }

        private val json = Json { ignoreUnknownKeys = true; isLenient = true }
        private val VERSIONED_TAIL_REGEX = Regex(""".*/v\d+$""", RegexOption.IGNORE_CASE)
        private val GEMINI_VERSION_TAIL_REGEX = Regex(""".*/v1(beta)?$""", RegexOption.IGNORE_CASE)
        private val OPENAI_STRIP_TAILS = listOf(
            "/chat/completions",
            "/audio/transcriptions",
            "/audio/speech",
            "/embeddings",
            "/models"
        )

        fun normalizeOpenAiApiBase(customBaseUrl: String): String {
            var base = customBaseUrl.trim().trimEnd('/')
            if (base.isBlank()) return "https://api.openai.com/v1"
            if (!base.startsWith("http://", ignoreCase = true) && !base.startsWith("https://", ignoreCase = true)) {
                base = "https://$base"
            }
            for (tail in OPENAI_STRIP_TAILS) {
                if (base.endsWith(tail, ignoreCase = true)) {
                    base = base.dropLast(tail.length).trimEnd('/')
                    break
                }
            }
            return if (VERSIONED_TAIL_REGEX.matches(base)) base else "$base/v1"
        }

        fun normalizeGeminiApiBase(customBaseUrl: String): String {
            var base = customBaseUrl.trim().trimEnd('/')
            if (base.isBlank()) return "https://generativelanguage.googleapis.com/v1beta"
            if (!base.startsWith("http://", ignoreCase = true) && !base.startsWith("https://", ignoreCase = true)) {
                base = "https://$base"
            }
            if (base.endsWith("/models", ignoreCase = true)) {
                base = base.dropLast("/models".length).trimEnd('/')
            }
            if (base.endsWith("/v1", ignoreCase = true) && !base.contains("googleapis.com", ignoreCase = true)) {
                base = "${base.dropLast(3)}/v1beta"
            }
            return if (GEMINI_VERSION_TAIL_REGEX.matches(base)) base else "$base/v1beta"
        }

        fun buildGeminiEndpoint(model: String, apiKey: String, customBaseUrl: String): String {
            val base = normalizeGeminiApiBase(customBaseUrl)
            val cleanModel = model.trim().removePrefix("models/")
            return "$base/models/$cleanModel:generateContent?key=${apiKey.trim()}"
        }

        fun buildGeminiModelsEndpoint(apiKey: String, customBaseUrl: String): String {
            val base = normalizeGeminiApiBase(customBaseUrl)
            return "$base/models?key=${apiKey.trim()}"
        }

        fun buildOpenAiEndpoint(customBaseUrl: String): String =
            "${normalizeOpenAiApiBase(customBaseUrl)}/chat/completions"

        fun buildOpenAiModelsEndpoint(customBaseUrl: String): String =
            "${normalizeOpenAiApiBase(customBaseUrl)}/models"

        fun buildOpenAiTranscriptionsEndpoint(customBaseUrl: String): String =
            "${normalizeOpenAiApiBase(customBaseUrl)}/audio/transcriptions"

        fun buildOpenAiSpeechEndpoint(customBaseUrl: String): String =
            "${normalizeOpenAiApiBase(customBaseUrl)}/audio/speech"

        private fun buildGeminiGenerationConfigBlock(
            model: String,
            effort: AiThinkingEffort,
            temperature: Float? = null
        ): String {
            val fields = mutableListOf<String>()
            if (temperature != null) {
                fields.add(""""temperature": ${temperature.coerceIn(0f, 2f)}""")
            }
            if (effort != AiThinkingEffort.AUTO) {
                val thinkingJson = if (model.contains("2.5", ignoreCase = true)) {
                    """"thinkingBudget": ${effort.geminiBudgetTokens}"""
                } else {
                    """"thinkingLevel": ${jsonEscape(effort.geminiLevel ?: "MEDIUM")}"""
                }
                fields.add(""""thinkingConfig": {$thinkingJson}""")
            }
            return if (fields.isEmpty()) "" else """"generationConfig": {${fields.joinToString(", ")}},"""
        }

        fun buildGeminiTextPayload(
            systemPrompt: String,
            userPrompt: String,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO,
            model: String = "",
            temperature: Float? = null
        ): String {
            val sysBlock = if (systemPrompt.isNotBlank()) {
                """"systemInstruction": {"parts": [{"text": ${jsonEscape(systemPrompt)}}]},"""
            } else {
                ""
            }
            val genCfg = buildGeminiGenerationConfigBlock(model, effort, temperature)
            return """
                {
                  $sysBlock
                  $genCfg
                  "contents": [{"role": "user", "parts": [{"text": ${jsonEscape(userPrompt)}}]}]
                }
            """.trimIndent()
        }

        fun buildGeminiMultimodalPayload(
            prompt: String,
            mimeType: String,
            base64Data: String,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO,
            model: String = "",
            temperature: Float? = null
        ): String = buildGeminiMultiPartsPayload(
            prompt,
            listOf(mimeType to base64Data),
            effort = effort,
            model = model,
            temperature = temperature
        )

        fun buildGeminiMultiPartsPayload(
            prompt: String,
            mediaParts: List<Pair<String, String>>,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO,
            model: String = "",
            temperature: Float? = null
        ): String {
            val genCfg = buildGeminiGenerationConfigBlock(model, effort, temperature)
            val inlineJson = mediaParts.joinToString(",\n") { (mime, b64) ->
                """{"inlineData": {"mimeType": ${jsonEscape(mime)}, "data": ${jsonEscape(b64)}}}"""
            }
            val partsJoined = if (inlineJson.isNotBlank()) {
                """{"text": ${jsonEscape(prompt)}}, $inlineJson"""
            } else {
                """{"text": ${jsonEscape(prompt)}}"""
            }
            return """
                {
                  $genCfg
                  "contents": [{
                    "role": "user",
                    "parts": [$partsJoined]
                  }]
                }
            """.trimIndent()
        }

        fun audioMimeToFormat(mimeType: String): String {
            val lower = mimeType.lowercase()
            return when {
                lower.contains("mp3") || lower.contains("mpeg") -> "mp3"
                lower.contains("ogg") || lower.contains("opus") -> "ogg"
                lower.contains("flac") -> "flac"
                lower.contains("m4a") || lower.contains("mp4") || lower.contains("aac") -> "m4a"
                else -> "wav"
            }
        }

        fun buildOpenAiMultiPartsPayload(
            model: String,
            prompt: String,
            mediaParts: List<Pair<String, String>>,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO,
            temperature: Float? = null
        ): String {
            val effortLine = effort.openAiValue?.let { """"reasoning_effort": ${jsonEscape(it)},""" }.orEmpty()
            val tempLine = temperature?.let { """"temperature": ${it.coerceIn(0f, 2f)},""" }.orEmpty()
            val encodedMedia = mediaParts.joinToString(", ") { (mime, b64) ->
                if (mime.startsWith("audio/", ignoreCase = true)) {
                    val fmt = audioMimeToFormat(mime)
                    """{"type": "input_audio", "input_audio": {"data": ${jsonEscape(b64)}, "format": ${jsonEscape(fmt)}}}"""
                } else {
                    """{"type": "image_url", "image_url": {"url": "data:$mime;base64,$b64"}}"""
                }
            }
            val content = if (encodedMedia.isNotBlank()) {
                """{"type": "text", "text": ${jsonEscape(prompt)}}, $encodedMedia"""
            } else {
                """{"type": "text", "text": ${jsonEscape(prompt)}}"""
            }
            return """
                {
                  "model": ${jsonEscape(model)},
                  $tempLine
                  $effortLine
                  "messages": [{"role": "user", "content": [$content]}]
                }
            """.trimIndent()
        }

        fun buildOpenAiMultiImagesPayload(
            model: String,
            prompt: String,
            imageParts: List<Pair<String, String>>,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO
        ): String = buildOpenAiMultiPartsPayload(model, prompt, imageParts, effort = effort)

        fun buildOpenAiPayload(
            model: String,
            systemPrompt: String,
            userPrompt: String,
            effort: AiThinkingEffort = AiThinkingEffort.AUTO,
            temperature: Float? = null
        ): String {
            val effortLine = effort.openAiValue?.let { """"reasoning_effort": ${jsonEscape(it)},""" }.orEmpty()
            val tempLine = temperature?.let { """"temperature": ${it.coerceIn(0f, 2f)},""" }.orEmpty()
            val sysMsg = if (systemPrompt.isNotBlank()) {
                """{"role": "system", "content": ${jsonEscape(systemPrompt)}},"""
            } else {
                ""
            }
            return """
                {
                  "model": ${jsonEscape(model)},
                  $tempLine
                  $effortLine
                  "messages": [
                    $sysMsg
                    {"role": "user", "content": ${jsonEscape(userPrompt)}}
                  ]
                }
            """.trimIndent()
        }

        fun buildOpenAiImagePayload(model: String, prompt: String, mimeType: String, base64Data: String): String =
            buildOpenAiMultiPartsPayload(model, prompt, listOf(mimeType to base64Data))

        fun parseOpenAiModelsJson(rawResponse: String): List<String> {
            val root = runCatching { json.parseToJsonElement(rawResponse).jsonObject }.getOrNull() ?: return emptyList()
            val arr = root["data"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { elem ->
                (elem as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }.distinct().sorted()
        }

        fun parseGeminiModelsJson(rawResponse: String): List<String> {
            val root = runCatching { json.parseToJsonElement(rawResponse).jsonObject }.getOrNull() ?: return emptyList()
            val arr = root["models"] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { elem ->
                (elem as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull
                    ?.removePrefix("models/")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }.distinct().sorted()
        }

        fun extractGeminiCandidateText(rawResponse: String): String {
            val root = json.parseToJsonElement(rawResponse).jsonObject
            val candidates = root["candidates"]?.jsonArray
                ?: throw IllegalStateException("پاسخی از مدل دریافت نشد.")
            val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw IllegalStateException("محتوای پاسخ خالی است.")
            val regular = parts.filter { part ->
                val obj = part as? JsonObject ?: return@filter false
                val isThought = obj["thought"]?.jsonPrimitive?.booleanOrNull == true
                !isThought && !obj["text"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            }.joinToString("") { it.jsonObject["text"]!!.jsonPrimitive.content }
            if (regular.isNotBlank()) return regular

            return parts.firstNotNullOfOrNull { (it as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull }
                ?: throw IllegalStateException("متنی در پاسخ مدل وجود نداشت.")
        }

        fun extractOpenAiMessageText(rawResponse: String): String {
            val root = json.parseToJsonElement(rawResponse).jsonObject
            val choices = root["choices"]?.jsonArray
                ?: throw IllegalStateException("پاسخی از سرویس دریافت نشد.")
            val firstChoice = choices.firstOrNull()?.jsonObject
                ?: throw IllegalStateException("پاسخی در choices یافت نشد.")
            val messageObj = firstChoice["message"] as? JsonObject
            val contentElem = messageObj?.get("content")
            val fromContent = when (contentElem) {
                is JsonPrimitive -> contentElem.contentOrNull
                is JsonArray -> contentElem.mapNotNull { part ->
                    when (part) {
                        is JsonPrimitive -> part.contentOrNull
                        is JsonObject -> {
                            val type = part["type"]?.jsonPrimitive?.contentOrNull
                            if (type == null || type == "text" || type == "output_text") {
                                part["text"]?.jsonPrimitive?.contentOrNull
                                    ?: part["content"]?.jsonPrimitive?.contentOrNull
                            } else {
                                null
                            }
                        }
                        else -> null
                    }
                }.joinToString("").takeIf { it.isNotBlank() }
                else -> null
            }
            val fallback = fromContent?.takeIf { it.isNotBlank() }
                ?: firstChoice["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: messageObj?.get("reasoning_content")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

            return fallback ?: throw IllegalStateException("متن پیام در پاسخ خالی است.")
        }

        fun extractServerErrorDetail(body: String): String? {
            val raw = body.trim()
            if (raw.isBlank()) return null
            val obj = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
            val detailElem = obj["detail"]
            val detailStr = when (detailElem) {
                is JsonPrimitive -> detailElem.contentOrNull
                is JsonObject -> (detailElem["message"] as? JsonPrimitive)?.contentOrNull
                else -> null
            }
            val errElem = obj["error"]
            val errStr = when (errElem) {
                is JsonObject -> (errElem["message"] as? JsonPrimitive)?.contentOrNull
                    ?: (errElem["detail"] as? JsonPrimitive)?.contentOrNull
                is JsonPrimitive -> errElem.contentOrNull
                else -> null
            }
            val topMsg = (obj["message"] as? JsonPrimitive)?.contentOrNull
            return (detailStr ?: errStr ?: topMsg)?.trim()?.takeIf { it.isNotBlank() }?.take(160)
        }

        fun friendlyHttpError(code: Int, body: String): String {
            val trimmed = body.trim()
            val isHtml = trimmed.startsWith("<", ignoreCase = true) || trimmed.contains("<html", ignoreCase = true)
            val detail = if (isHtml) null else extractServerErrorDetail(body)
            return when (code) {
                400 -> if (detail != null) {
                    "درخواست نامعتبر بود یا مدل انتخابی از این ورودی پشتیبانی نمی‌کند: $detail"
                } else {
                    "درخواست نامعتبر بود یا مدل انتخابی از این ورودی پشتیبانی نمی‌کند."
                }
                401, 403 -> if (detail != null) {
                    "کلید API نامعتبر است یا دسترسی به این مدل وجود ندارد: $detail"
                } else {
                    "کلید API نامعتبر است یا دسترسی به این مدل وجود ندارد."
                }
                404 -> if (detail != null) {
                    "نام مدل یا آدرس سرور یافت نشد (404): $detail"
                } else {
                    "نام مدل یا آدرس سرور یافت نشد (404)."
                }
                429 -> {
                    val advice = if (isHtml) null else GatewayRateLimitSupport.parseRateLimitAdvice(null, null, body)
                    val waitHint = advice?.retryAfterSeconds?.takeIf { it > 0L }?.let { " (لطفاً $it ثانیه صبر کنید)" }.orEmpty()
                    if (detail != null) {
                        "سهمیه یا محدودیت موقت API (429): $detail$waitHint"
                    } else {
                        "سهمیه API موقتاً پر شده است$waitHint؛ چند لحظه بعد دوباره تلاش کنید."
                    }
                }
                500, 502, 503, 504, 520, 522, 524 -> if (detail != null) {
                    "سرور موقتاً شلوغ یا در دسترس نیست ($code): $detail"
                } else {
                    "سرور موقتاً شلوغ یا با تایم‌اوت دروازه مواجه شد ($code)؛ چند لحظه بعد دوباره تلاش کنید."
                }
                else -> {
                    val safeTail = if (isHtml) "پاسخ موقت دروازه (HTML)" else (detail ?: body.take(140))
                    "خطای سرور ($code): $safeTail"
                }
            }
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
