package com.dadeyar.studio.network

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
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * AI Image Generation using OpenAI-compatible `/v1/images/generations`
 * (Gateway DALL-E / Imagen / Flux Pro channel or dedicated Image API channel).
 */
class AiImageGeneratorService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testImageApiChannel(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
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
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("برای ساخت تصویر مستقیم، کلید API تصویر یا کلید گیت‌وی بخش ۱ را وارد کنید.")
            )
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
        return@withContext try {
            val snapshot = GatewayRateLimitSupport.executeWithRetry(
                client = client,
                buildRequest = {
                    Request.Builder()
                        .url(endpoint)
                        .header("Authorization", "Bearer ${channel.apiKey}")
                        .post(payload.toRequestBody(jsonMediaType))
                        .build()
                },
                max429Retries = 3,
                maxTransientRetries = 2
            )
            val bodyStr = snapshot.bodyText
            if (!snapshot.isSuccessful) {
                if (snapshot.code == 404) {
                    error("سرویس فعلی فاقد مسیر تصویرسازی (/v1/images/generations) است (404). لطفاً در تنظیمات بخش ۱-ج یک سرویس یا کلید مجزای تصویر بدهید.")
                }
                error("خطای سرویس تصویرسازی (${snapshot.code}): ${AiProviderService.friendlyHttpError(snapshot.code, bodyStr)}")
            }
            val (b64, url) = extractImageResultFromJson(bodyStr)
            outImageFile.parentFile?.mkdirs()
            if (!b64.isNullOrBlank()) {
                outImageFile.writeBytes(android.util.Base64.decode(b64, android.util.Base64.DEFAULT))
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
            Result.success(outImageFile)
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "AiImageGeneratorService(${channel.model})",
                    title = "خطای تصویرسازی AI",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای تولید تصویر AI: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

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
