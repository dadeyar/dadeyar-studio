package com.dadeyar.studio.network

import android.content.Context
import android.util.Base64
import android.util.Log
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.KenBurnsStyle
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.engine.OfflineShotGenerator
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

data class VideoGenResult(
    val mp4File: File,
    val source: VideoGenSource,
    val methodBadgeFa: String
)

/**
 * Multi-engine reliable video shot generator:
 * 1) Offline Ken Burns / Camera Push from any photo (100% offline, instant, zero server bandwidth)
 * 2) Offline 56-Template Motion Graphics clip (MediaCodec hardware MP4)
 * 3) Commercial / Gateway Video API (`/v1/videos/generations` with async task polling)
 */
class MultiSourceVideoGenerator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testVideoApiChannel(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveVideoChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API ویدئو (یا اصلی) وارد نشده است."))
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
                    Result.success("کانال Video API متصل است ✅ (مدل: ${channel.model})")
                } else {
                    Result.failure(RuntimeException("خطای تست کانال ویدئو (HTTP ${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای اتصال به Video API: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun generateCommercialShot(
        context: Context,
        settings: AppSettings,
        source: VideoGenSource,
        promptEn: String,
        ratio: AspectRatio,
        durationSec: Float,
        referenceImageFile: File?,
        kenBurnsStyle: KenBurnsStyle = KenBurnsStyle.ZOOM_IN,
        motionTemplate: SceneTemplate = SceneTemplate.PRODUCT_SHOWCASE_TAG,
        motionHeadlineFa: String = "",
        motionSubheadlineFa: String = "",
        motionTheme: ColorTheme = ColorTheme.CYBER_NEON,
        workDir: File,
        outMp4File: File,
        onProgress: (Float, String) -> Unit
    ): Result<VideoGenResult> = when (source) {
        VideoGenSource.OFFLINE_KEN_BURNS -> {
            val img = referenceImageFile
            if (img == null || !img.exists()) {
                Result.failure(IllegalArgumentException("برای ساخت ویدئو از عکس، یک تصویر محصول، محیط یا کاراکتر انتخاب کنید."))
            } else {
                OfflineShotGenerator.renderKenBurnsShotMp4(
                    context = context,
                    sourceImageFile = img,
                    ratio = ratio,
                    durationSec = durationSec,
                    style = kenBurnsStyle,
                    outMp4File = outMp4File,
                    workDir = workDir,
                    onProgress = onProgress
                ).map { mp4 ->
                    VideoGenResult(
                        mp4File = mp4,
                        source = source,
                        methodBadgeFa = "آفلاین از عکس (${kenBurnsStyle.titleFa})"
                    )
                }
            }
        }

        VideoGenSource.OFFLINE_MOTION_TEMPLATE -> {
            OfflineShotGenerator.renderMotionTemplateShotMp4(
                context = context,
                template = motionTemplate,
                headline = motionHeadlineFa.ifBlank { "نمایش ویژه" },
                subheadline = motionSubheadlineFa,
                theme = motionTheme,
                ratio = ratio,
                durationSec = durationSec,
                outMp4File = outMp4File,
                onProgress = onProgress
            ).map { mp4 ->
                VideoGenResult(
                    mp4File = mp4,
                    source = source,
                    methodBadgeFa = "آفلاین موشن‌گرافیک (${motionTemplate.titleFa})"
                )
            }
        }

        VideoGenSource.VIDEO_API -> generateViaVideoApi(
            settings = settings,
            promptEn = promptEn,
            ratio = ratio,
            durationSec = durationSec,
            referenceImageFile = referenceImageFile,
            workDir = workDir,
            outMp4File = outMp4File,
            onProgress = onProgress
        )
    }

    private suspend fun generateViaVideoApi(
        settings: AppSettings,
        promptEn: String,
        ratio: AspectRatio,
        durationSec: Float,
        referenceImageFile: File?,
        workDir: File,
        outMp4File: File,
        onProgress: (Float, String) -> Unit
    ): Result<VideoGenResult> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveVideoChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید Video API (یا کلید اصلی) وارد نشده است."))
        }
        var tempImg: File? = null
        try {
            onProgress(0.15f, "ارسال درخواست ساخت ویدئو به ${channel.model}...")
            val imgDataUri = if (referenceImageFile != null && referenceImageFile.exists()) {
                tempImg = File(workDir, "vapi_ref_${System.currentTimeMillis()}.jpg")
                OfflineShotGenerator.prepareCompressedReferenceJpeg(referenceImageFile, tempImg, maxEdgePx = 1024)
                "data:image/jpeg;base64," + Base64.encodeToString(tempImg.readBytes(), Base64.NO_WRAP)
            } else {
                ""
            }
            val endpoint = buildVideoGenerationsEndpoint(channel.baseUrl)
            val aspectStr = if (ratio == AspectRatio.PORTRAIT_9_16) "9:16" else "16:9"
            val imgField = if (imgDataUri.isNotBlank()) """"image_url": ${jsonEscape(imgDataUri)},""" else ""
            val payload = """
                {
                  "model": ${jsonEscape(channel.model)},
                  "prompt": ${jsonEscape(sanitizeVideoPromptEn(promptEn))},
                  $imgField
                  "aspect_ratio": "$aspectStr",
                  "duration": ${durationSec.toInt().coerceIn(4, 10)}
                }
            """.trimIndent()
            Log.d("VideoGenDiag", "VideoAPI POST url=$endpoint model=${channel.model}")
            val firstSnapshot = GatewayRateLimitSupport.executeWithRetry(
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
            if (!firstSnapshot.isSuccessful) {
                if (firstSnapshot.code == 404) {
                    error("گیت‌وی یا سرویس فعلی مسیر ساخت ویدئوی تجاری (/v1/videos/generations) را ارائه نمی‌دهد (404). لطفاً در تنظیمات «API مجزای ویدئو» بدهید یا از ساخت آفلاین / Google Flow استفاده کنید.")
                }
                error("خطای سرویس Video API (${firstSnapshot.code}): ${AiProviderService.friendlyHttpError(firstSnapshot.code, firstSnapshot.bodyText)}")
            }
            var parsed = parseVideoApiResponse(firstSnapshot.bodyText)

            var pollCount = 0
            while (parsed.videoUrl == null && parsed.base64Video == null && parsed.taskId != null && pollCount < 75) {
                pollCount++
                delay(4000L)
                onProgress((0.30f + pollCount * 0.008f).coerceAtMost(0.90f), "ساخت ویدئو در صف ${channel.model}...")
                val statusUrl = buildVideoStatusEndpoint(channel.baseUrl, parsed.taskId!!)
                val statusSnapshot = GatewayRateLimitSupport.executeWithRetry(
                    client = client,
                    buildRequest = {
                        Request.Builder()
                            .url(statusUrl)
                            .header("Authorization", "Bearer ${channel.apiKey}")
                            .get()
                            .build()
                    },
                    max429Retries = 3,
                    maxTransientRetries = 2
                )
                if (!statusSnapshot.isSuccessful) {
                    error("خطای پیگیری وضعیت ویدئو (${statusSnapshot.code}): ${AiProviderService.friendlyHttpError(statusSnapshot.code, statusSnapshot.bodyText)}")
                }
                parsed = parseVideoApiResponse(statusSnapshot.bodyText)
                if (parsed.failedError != null) error("تولید ویدئو در سرور ناموفق بود: ${parsed.failedError}")
            }

            outMp4File.parentFile?.mkdirs()
            if (!parsed.base64Video.isNullOrBlank()) {
                outMp4File.writeBytes(Base64.decode(parsed.base64Video, Base64.DEFAULT))
            } else if (!parsed.videoUrl.isNullOrBlank()) {
                val dlUrl = resolveMediaDownloadUrl(parsed.videoUrl!!, channel.baseUrl)
                onProgress(0.92f, "دانلود فایل ویدئوی نهایی...")
                client.newCall(Request.Builder().url(dlUrl).get().build()).execute().use { dl ->
                    if (!dl.isSuccessful) error("دانلود ویدئو ناموفق بود (${dl.code})")
                    outMp4File.writeBytes(dl.body?.bytes() ?: error("فایل ویدئو خالی بود"))
                }
            } else {
                error("ویدئوی نهایی از سرویس دریافت نشد.")
            }

            onProgress(1.0f, "ساخت ویدئو تکمیل شد ✅")
            Result.success(VideoGenResult(outMp4File, VideoGenSource.VIDEO_API, "Video API (${channel.model})"))
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "MultiSourceVideoGenerator(API:${channel.model})",
                    title = "خطای سرویس Video API",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای Video API: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            tempImg?.delete()
        }
    }

    data class ParsedVideoResponse(
        val taskId: String? = null,
        val videoUrl: String? = null,
        val base64Video: String? = null,
        val failedError: String? = null
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun buildVideoGenerationsEndpoint(customBaseUrl: String): String =
            "${AiProviderService.normalizeOpenAiApiBase(customBaseUrl)}/videos/generations"

        fun buildVideoStatusEndpoint(customBaseUrl: String, taskId: String): String =
            "${AiProviderService.normalizeOpenAiApiBase(customBaseUrl)}/videos/generations/${taskId.trim()}"

        fun resolveMediaDownloadUrl(rawUrl: String, channelBaseUrl: String): String {
            val trimmed = rawUrl.trim()
            if (!trimmed.startsWith("/")) return trimmed
            val root = GatewayRelayConfig.extractGatewayRoot(channelBaseUrl)
            return if (root.isNotBlank()) "$root$trimmed" else trimmed
        }

        fun parseVideoApiResponse(rawJson: String): ParsedVideoResponse {
            val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
                ?: return ParsedVideoResponse()
            val status = (root["status"] as? JsonPrimitive)?.contentOrNull.orEmpty().lowercase()
            if (status == "failed" || status == "error") {
                val msg = (root["error"] as? JsonPrimitive)?.contentOrNull
                    ?: (root["message"] as? JsonPrimitive)?.contentOrNull
                    ?: "خطای سرور"
                return ParsedVideoResponse(failedError = msg)
            }
            val dataArr = root["data"] as? JsonArray
            val firstData = dataArr?.firstOrNull() as? JsonObject
            val vidUrl = (root["video_url"] as? JsonPrimitive)?.contentOrNull
                ?: (root["url"] as? JsonPrimitive)?.contentOrNull
                ?: (firstData?.get("url") as? JsonPrimitive)?.contentOrNull
                ?: (root["output"] as? JsonObject)?.get("video_url")?.let { (it as? JsonPrimitive)?.contentOrNull }
            val b64 = (firstData?.get("b64_json") as? JsonPrimitive)?.contentOrNull
                ?: (root["b64_video"] as? JsonPrimitive)?.contentOrNull
            val tid = (root["task_id"] as? JsonPrimitive)?.contentOrNull
                ?: (root["id"] as? JsonPrimitive)?.contentOrNull
                ?: (root["job_id"] as? JsonPrimitive)?.contentOrNull
            return ParsedVideoResponse(taskId = tid, videoUrl = vidUrl, base64Video = b64)
        }

        fun sanitizeVideoPromptEn(rawPrompt: String): String {
            val ascii = rawPrompt
                .replace(Regex("[^\\x20-\\x7E]"), " ")
                .replace(Regex("\\s+"), " ")
                .replace(Regex("\\s+,"), ",")
                .trim()
                .trim(',', ';', ':')
            return if (ascii.count { it.isLetter() } >= 8) {
                ascii
            } else {
                "Photorealistic luxury commercial shot of the featured product, warm studio lighting, smooth camera push-in"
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
