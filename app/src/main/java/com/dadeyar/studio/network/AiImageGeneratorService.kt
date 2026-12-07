package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Direct AI Image Generation supporting:
 * 1) Zero-key free HuggingFace FLUX Spaces (routed via Gateway Relay in Iran)
 * 2) Separate or inherited OpenAI-compatible `/v1/images/generations` (DALL-E / Flux / Imagen via gateway)
 */
class AiImageGeneratorService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(310, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testImageApiChannel(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        if (settings.preferFreeHfImageGen && !settings.useSeparateImageApi) {
            val resolver = HuggingFaceSpaceResolver()
            val res = resolver.resolveWorkingSpace(
                searchQuery = "flux-1-schnell",
                preferredUrl = settings.hfImageSpaceUrl,
                fallbackUrls = listOf(ApiChannelResolver.DEFAULT_HF_IMAGE_SPACE),
                preferredEndpoints = listOf("/infer", "/predict", "/generate"),
                relayConfig = GatewayRelayConfig.fromSettings(settings),
                strictEndpointMatch = true
            )
            return@withContext res.fold(
                onSuccess = { Result.success("سرویس تصویرسازی رایگان HuggingFace آماده است ✅ (${it.baseUrl})") },
                onFailure = { Result.failure(it) }
            )
        }
        val channel = ApiChannelResolver.resolveImageChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API تصویر (یا اصلی) وارد نشده است."))
        }
        val endpoint = AiProviderService.buildOpenAiModelsEndpoint(channel.baseUrl)
        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer ${channel.apiKey}")
            .get()
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success("کانال تصویرسازی متصل است ✅ (${channel.model})")
                } else {
                    Result.failure(RuntimeException("خطای تست کانال تصویرسازی (${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای اتصال به کانال تصویر: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun generateImage(
        settings: AppSettings,
        promptEn: String,
        aspectRatio: AspectRatio,
        outImageFile: File
    ): Result<File> = withContext(Dispatchers.IO) {
        if (promptEn.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("پرامپت تولید تصویر خالی است."))
        }
        val channel = ApiChannelResolver.resolveImageChannel(settings)
        val useFreeHf = (!settings.useSeparateImageApi && settings.preferFreeHfImageGen) || channel.apiKey.isBlank()

        if (useFreeHf) {
            return@withContext generateViaFreeHfFlux(settings, promptEn, aspectRatio, outImageFile)
        }
        generateViaImageApi(channel, promptEn, aspectRatio, outImageFile)
    }

    private suspend fun generateViaFreeHfFlux(
        settings: AppSettings,
        promptEn: String,
        aspectRatio: AspectRatio,
        outImageFile: File
    ): Result<File> {
        val relay = GatewayRelayConfig.fromSettings(settings)
        val resolver = HuggingFaceSpaceResolver()
        val spaceRes = resolver.resolveWorkingSpace(
            searchQuery = "flux",
            preferredUrl = settings.hfImageSpaceUrl,
            fallbackUrls = listOf(
                ApiChannelResolver.DEFAULT_HF_IMAGE_SPACE,
                "https://black-forest-labs-flux-1-dev.hf.space"
            ),
            preferredEndpoints = listOf("/infer", "/predict", "/generate"),
            relayConfig = relay,
            strictEndpointMatch = true
        )
        val space = spaceRes.getOrElse { return Result.failure(it) }

        return try {
            val (w, h) = if (aspectRatio == AspectRatio.PORTRAIT_9_16) 768 to 1344 else 1344 to 768
            val ep = space.apiName.trimStart('/')
            val payload = buildFluxInferPayload(promptEn, w, h, space.parameterCount)
            val callUrl = "${space.baseUrl}/gradio_api/call/$ep"
            val callReq = Request.Builder().url(callUrl).post(payload.toRequestBody(jsonMediaType))
            relay.applyAuthIfNeeded(callReq, callUrl)
            val eventId = client.newCall(callReq.build()).execute().use { resp ->
                val b = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطای شروع تولید تصویر رایگان (${resp.code})")
                json.parseToJsonElement(b).jsonObject["event_id"]?.jsonPrimitive?.contentOrNull
                    ?: error("شناسه تولید تصویر دریافت نشد.")
            }

            val sseUrl = "${space.baseUrl}/gradio_api/call/$ep/$eventId"
            val sseReq = Request.Builder().url(sseUrl).get()
            relay.applyAuthIfNeeded(sseReq, sseUrl)
            val sseBody = client.newCall(sseReq.build()).execute().use { resp ->
                val t = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطای دریافت تصویر خروجی (${resp.code})")
                t
            }
            val parsedSse = GradioSseParser.parseGradioSse(sseBody, space.baseUrl)
            if (parsedSse.errorMessage != null) error(parsedSse.errorMessage)
            val parsedUrl = parsedSse.mediaUrl
                ?: error("تصویر خروجی در پاسخ یافت نشد.")
            val finalUrl = relay.rewriteHfSpaceUrl(parsedUrl)
            val dlReq = Request.Builder().url(finalUrl).get()
            relay.applyAuthIfNeeded(dlReq, finalUrl)
            client.newCall(dlReq.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("دانلود تصویر تولیدشده ناموفق بود (${resp.code})")
                val bytes = resp.body?.bytes() ?: error("فایل تصویر خالی بود.")
                outImageFile.parentFile?.mkdirs()
                outImageFile.writeBytes(bytes)
            }
            Result.success(outImageFile)
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiImageGeneratorService(HF-FLUX)",
                    title = "خطای تصویرسازی رایگان HuggingFace",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای تصویرسازی رایگان HuggingFace: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun generateViaImageApi(
        channel: ResolvedApiChannel,
        promptEn: String,
        aspectRatio: AspectRatio,
        outImageFile: File
    ): Result<File> {
        val cleanKey = channel.apiKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalArgumentException("کلید API تصویرسازی وارد نشده است."))
        }
        val endpoint = buildImageGenerationsEndpoint(channel.baseUrl)
        val size = if (aspectRatio == AspectRatio.PORTRAIT_9_16) "1024x1792" else "1792x1024"
        val payload = """
            {
              "model": ${jsonEscape(channel.model)},
              "prompt": ${jsonEscape(promptEn)},
              "n": 1,
              "size": "$size",
              "response_format": "b64_json"
            }
        """.trimIndent()
        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $cleanKey")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    if (resp.code == 404) {
                        error("گیت‌وی یا سرویس فعلی فاقد مسیر تصویرسازی (/v1/images/generations) است (404). لطفاً در تنظیمات بخش ۱-ج گزینه «اولویت با FLUX رایگان HuggingFace» را روشن کنید یا API مجزای تصویر (مثل DALL-E / Flux) بدهید.")
                    }
                    error("خطای سرویس تصویرسازی (${resp.code}): ${AiProviderService.friendlyHttpError(resp.code, bodyStr)}")
                }
                val (b64, url) = extractImageResultFromJson(bodyStr)
                outImageFile.parentFile?.mkdirs()
                if (!b64.isNullOrBlank()) {
                    outImageFile.writeBytes(Base64.decode(b64, Base64.DEFAULT))
                } else if (!url.isNullOrBlank()) {
                    val resolvedUrl = MultiSourceVideoGenerator.resolveMediaDownloadUrl(url, channel.baseUrl)
                    val dl = Request.Builder().url(resolvedUrl).get().build()
                    client.newCall(dl).execute().use { dResp ->
                        if (!dResp.isSuccessful) error("دانلود تصویر خروجی ناموفق (${dResp.code})")
                        outImageFile.writeBytes(dResp.body?.bytes() ?: error("تصویر خالی بود"))
                    }
                } else {
                    error("تصویر یا لینک معتبری در پاسخ یافت نشد.")
                }
            }
            Result.success(outImageFile)
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiImageGeneratorService(API:${channel.model})",
                    title = "خطای تصویرسازی AI",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای تولید تصویر AI: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun buildFluxInferPayload(
            promptEn: String,
            width: Int,
            height: Int,
            paramCount: Int
        ): String {
            // flux-1-dev /infer has 7 params (includes guidance_scale=3.5, num_inference_steps=28);
            // flux-1-schnell /infer has 6 params (steps=4).
            val args = if (paramCount >= 7) {
                listOf(jsonEscape(promptEn), "0", "true", width.toString(), height.toString(), "3.5", "28")
            } else {
                listOf(jsonEscape(promptEn), "0", "true", width.toString(), height.toString(), "4")
            }
            val count = paramCount.coerceIn(1, args.size)
            return """{"data": [${args.take(count).joinToString(", ")}]}"""
        }

        fun buildImageGenerationsEndpoint(customBaseUrl: String): String =
            "${AiProviderService.normalizeOpenAiApiBase(customBaseUrl)}/images/generations"

        fun extractImageResultFromJson(rawJson: String): Pair<String?, String?> {
            val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null to null
            val dataArr = root["data"] as? JsonArray ?: return null to null
            val first = dataArr.firstOrNull() as? JsonObject ?: return null to null
            val b64 = (first["b64_json"] as? JsonPrimitive)?.contentOrNull
            val url = (first["url"] as? JsonPrimitive)?.contentOrNull
            return b64 to url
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
