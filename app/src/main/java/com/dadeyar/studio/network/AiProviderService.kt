package com.dadeyar.studio.network

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AppSettings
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
import java.util.concurrent.TimeUnit

class AiProviderService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API وارد نشده است."))
        }
        val model = settings.aiModelName.trim().ifBlank { "gemini-4-hydrogen" }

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

    suspend fun generateText(
        settings: AppSettings,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API هوش مصنوعی در تنظیمات وارد نشده است."))
        }
        val model = settings.aiModelName.trim().ifBlank { "gemini-4-hydrogen" }

        return@withContext when (settings.aiProviderType) {
            AiProviderType.GEMINI -> callGeminiRest(
                apiKey = cleanKey,
                model = model,
                customBaseUrl = settings.aiCustomBaseUrl,
                payload = buildGeminiTextPayload(systemPrompt, userPrompt)
            )
            AiProviderType.OPENAI_COMPATIBLE -> callOpenAiCompatible(
                apiKey = cleanKey,
                model = model,
                customBaseUrl = settings.aiCustomBaseUrl,
                payload = buildOpenAiPayload(model, systemPrompt, userPrompt)
            )
        }
    }

    suspend fun generateMultimodal(
        settings: AppSettings,
        prompt: String,
        mimeType: String,
        base64Data: String
    ): Result<String> = generateMultimodalParts(
        settings = settings,
        prompt = prompt,
        mediaParts = listOf(mimeType to base64Data)
    )

    suspend fun generateMultimodalParts(
        settings: AppSettings,
        prompt: String,
        mediaParts: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = settings.aiApiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API هوش مصنوعی در تنظیمات وارد نشده است."))
        }
        val model = settings.aiModelName.trim().ifBlank { "gemini-4-hydrogen" }

        return@withContext when (settings.aiProviderType) {
            AiProviderType.GEMINI -> callGeminiRest(
                apiKey = cleanKey,
                model = model,
                customBaseUrl = settings.aiCustomBaseUrl,
                payload = buildGeminiMultiPartsPayload(prompt, mediaParts)
            )
            AiProviderType.OPENAI_COMPATIBLE -> {
                if (mediaParts.all { it.first.startsWith("image/") }) {
                    callOpenAiCompatible(
                        apiKey = cleanKey,
                        model = model,
                        customBaseUrl = settings.aiCustomBaseUrl,
                        payload = buildOpenAiMultiImagesPayload(model, prompt, mediaParts)
                    )
                } else {
                    Result.failure(
                        IllegalArgumentException("تحلیل مستقیم فایل ویدئو/صوت فقط در حالت Gemini REST پشتیبانی می‌شود.")
                    )
                }
            }
        }
    }

    private fun callGeminiRest(
        apiKey: String,
        model: String,
        customBaseUrl: String,
        payload: String
    ): Result<String> {
        val url = buildGeminiEndpoint(model, apiKey, customBaseUrl)
        val req = Request.Builder().url(url).post(payload.toRequestBody(jsonMediaType)).build()
        return try {
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success(extractGeminiCandidateText(bodyStr))
                } else {
                    val friendly = friendlyHttpError(resp.code, bodyStr)
                    com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                        category = if (resp.code in listOf(400, 401, 403)) {
                            com.dadeyar.studio.quality.QualityReportCategory.SETTINGS_OR_API
                        } else {
                            com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE
                        },
                        component = "AiProviderService(Gemini:$model)",
                        title = "خطای سرویس هوش مصنوعی Gemini (HTTP ${resp.code})",
                        causeSummary = friendly
                    )
                    Result.failure(RuntimeException(friendly))
                }
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiProviderService(Gemini:$model)",
                    title = "اختلال اتصال به سرور Gemini",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای ارتباط با سرور Gemini: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun callOpenAiCompatible(
        apiKey: String,
        model: String,
        customBaseUrl: String,
        payload: String
    ): Result<String> {
        val url = buildOpenAiEndpoint(customBaseUrl)
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toRequestBody(jsonMediaType))
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success(extractOpenAiMessageText(bodyStr))
                } else {
                    val friendly = friendlyHttpError(resp.code, bodyStr)
                    com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                        category = if (resp.code in listOf(400, 401, 403)) {
                            com.dadeyar.studio.quality.QualityReportCategory.SETTINGS_OR_API
                        } else {
                            com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE
                        },
                        component = "AiProviderService(OpenAI:$model)",
                        title = "خطای سرویس هوش مصنوعی (${resp.code})",
                        causeSummary = friendly
                    )
                    Result.failure(RuntimeException(friendly))
                }
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiProviderService(OpenAI:$model)",
                    title = "اختلال اتصال به سرویس هوش مصنوعی",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای ارتباط با سرویس هوش مصنوعی: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun buildGeminiEndpoint(model: String, apiKey: String, customBaseUrl: String): String {
            val base = customBaseUrl.trim().trimEnd('/').ifBlank {
                "https://generativelanguage.googleapis.com/v1beta"
            }
            val cleanModel = model.trim().removePrefix("models/")
            return "$base/models/$cleanModel:generateContent?key=${apiKey.trim()}"
        }

        fun buildOpenAiEndpoint(customBaseUrl: String): String {
            val base = customBaseUrl.trim().trimEnd('/').ifBlank { "https://api.openai.com/v1" }
            return if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        }

        fun buildGeminiTextPayload(systemPrompt: String, userPrompt: String): String {
            val sysBlock = if (systemPrompt.isNotBlank()) {
                """"systemInstruction": {"parts": [{"text": ${jsonEscape(systemPrompt)}}]},"""
            } else {
                ""
            }
            return """
                {
                  $sysBlock
                  "contents": [{"role": "user", "parts": [{"text": ${jsonEscape(userPrompt)}}]}]
                }
            """.trimIndent()
        }

        fun buildGeminiMultimodalPayload(prompt: String, mimeType: String, base64Data: String): String =
            buildGeminiMultiPartsPayload(prompt, listOf(mimeType to base64Data))

        fun buildGeminiMultiPartsPayload(prompt: String, mediaParts: List<Pair<String, String>>): String {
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
                  "contents": [{
                    "role": "user",
                    "parts": [$partsJoined]
                  }]
                }
            """.trimIndent()
        }

        fun buildOpenAiMultiImagesPayload(model: String, prompt: String, imageParts: List<Pair<String, String>>): String {
            val imgs = imageParts.joinToString(", ") { (mime, b64) ->
                """{"type": "image_url", "image_url": {"url": "data:$mime;base64,$b64"}}"""
            }
            val content = if (imgs.isNotBlank()) {
                """{"type": "text", "text": ${jsonEscape(prompt)}}, $imgs"""
            } else {
                """{"type": "text", "text": ${jsonEscape(prompt)}}"""
            }
            return """
                {
                  "model": ${jsonEscape(model)},
                  "messages": [{"role": "user", "content": [$content]}]
                }
            """.trimIndent()
        }

        fun buildOpenAiPayload(model: String, systemPrompt: String, userPrompt: String): String {
            val sysMsg = if (systemPrompt.isNotBlank()) {
                """{"role": "system", "content": ${jsonEscape(systemPrompt)}},"""
            } else {
                ""
            }
            return """
                {
                  "model": ${jsonEscape(model)},
                  "messages": [
                    $sysMsg
                    {"role": "user", "content": ${jsonEscape(userPrompt)}}
                  ]
                }
            """.trimIndent()
        }

        fun buildOpenAiImagePayload(model: String, prompt: String, mimeType: String, base64Data: String): String =
            """
                {
                  "model": ${jsonEscape(model)},
                  "messages": [{
                    "role": "user",
                    "content": [
                      {"type": "text", "text": ${jsonEscape(prompt)}},
                      {"type": "image_url", "image_url": {"url": "data:$mimeType;base64,$base64Data"}}
                    ]
                  }]
                }
            """.trimIndent()

        fun extractGeminiCandidateText(rawResponse: String): String {
            val root = json.parseToJsonElement(rawResponse).jsonObject
            val candidates = root["candidates"]?.jsonArray
                ?: throw IllegalStateException("پاسخی از مدل دریافت نشد.")
            val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: throw IllegalStateException("محتوای پاسخ خالی است.")
            return parts.firstNotNullOfOrNull { it.jsonObject["text"]?.jsonPrimitive?.content }
                ?: throw IllegalStateException("متنی در پاسخ مدل وجود نداشت.")
        }

        fun extractOpenAiMessageText(rawResponse: String): String {
            val root = json.parseToJsonElement(rawResponse).jsonObject
            val choices = root["choices"]?.jsonArray
                ?: throw IllegalStateException("پاسخی از سرویس دریافت نشد.")
            return choices[0].jsonObject["message"]?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: throw IllegalStateException("متن پیام در پاسخ خالی است.")
        }

        private fun friendlyHttpError(code: Int, body: String): String = when (code) {
            400 -> "درخواست نامعتبر بود یا مدل انتخابی از این ورودی پشتیبانی نمی‌کند."
            401, 403 -> "کلید API نامعتبر است یا دسترسی به این مدل وجود ندارد."
            404 -> "نام مدل یا آدرس سرور یافت نشد (404)."
            429 -> "سهمیه API پر شده؛ لطفاً چند لحظه بعد دوباره تلاش کنید."
            500, 503 -> "سرور هوش مصنوعی موقتاً در دسترس نیست ($code)."
            else -> "خطای سرور ($code): ${body.take(140)}"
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
