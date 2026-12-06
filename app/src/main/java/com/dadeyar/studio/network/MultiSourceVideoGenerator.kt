package com.dadeyar.studio.network

import android.content.Context
import android.util.Base64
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

data class VideoGenResult(
    val mp4File: File,
    val source: VideoGenSource,
    val methodBadgeFa: String,
    val discoveredHfUrl: String? = null
)

/**
 * Multi-engine Flow-free video shot generator:
 * 1) Offline Ken Burns / Camera Push from any photo (zero internet, zero server bandwidth)
 * 2) Offline 56-Template Motion Graphics clip
 * 3) Free HuggingFace Video Spaces (LTX-Video / Wan2.1) with Gateway Relay
 * 4) Google Colab / Kaggle Free T4 GPU Server (optional Gateway Relay)
 * 5) Separate or inherited Video API (/v1/videos/generations with async task polling)
 */
class MultiSourceVideoGenerator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testColabServer(colabUrl: String): Result<String> = withContext(Dispatchers.IO) {
        val healthUrl = buildColabHealthUrl(colabUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("آدرس سرور Colab/Kaggle معتبر نیست."))
        val req = Request.Builder().url(healthUrl).get().build()
        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success("سرور GPU رایگان فعال است ✅ (${body.take(80)})")
                } else {
                    Result.failure(RuntimeException("سرور Colab پاسخ نداد (HTTP ${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("عدم دسترسی به لینک Colab: ${e.localizedMessage ?: "خاموش است"}", e))
        }
    }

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

        VideoGenSource.HF_FREE_VIDEO_SPACE -> generateViaHuggingFaceSpace(
            settings = settings,
            promptEn = promptEn,
            ratio = ratio,
            referenceImageFile = referenceImageFile,
            workDir = workDir,
            outMp4File = outMp4File,
            onProgress = onProgress
        )

        VideoGenSource.COLAB_KAGGLE_GPU -> generateViaColabServer(
            settings = settings,
            promptEn = promptEn,
            ratio = ratio,
            durationSec = durationSec,
            referenceImageFile = referenceImageFile,
            workDir = workDir,
            outMp4File = outMp4File,
            onProgress = onProgress
        )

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

    private suspend fun generateViaHuggingFaceSpace(
        settings: AppSettings,
        promptEn: String,
        ratio: AspectRatio,
        referenceImageFile: File?,
        workDir: File,
        outMp4File: File,
        onProgress: (Float, String) -> Unit
    ): Result<VideoGenResult> = withContext(Dispatchers.IO) {
        if (promptEn.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("پرامپت شات خالی است."))
        }
        onProgress(0.08f, "جست‌وجوی فضای آنلاین رایگان ویدئو در HuggingFace...")
        val relay = GatewayRelayConfig.fromSettings(settings)
        val resolver = HuggingFaceSpaceResolver()
        val isImgToVideo = referenceImageFile != null && referenceImageFile.exists()
        val resolved = resolver.resolveWorkingSpace(
            searchQuery = "ltx-video",
            preferredUrl = settings.hfVideoSpaceUrl,
            fallbackUrls = listOf(
                ApiChannelResolver.DEFAULT_HF_VIDEO_SPACE,
                "https://wan-ai-wan2-1.hf.space",
                "https://wan-ai-wan-2-2.hf.space"
            ),
            preferredEndpoints = if (isImgToVideo) {
                listOf("/image_to_video", "/text_to_video", "/generate", "/predict")
            } else {
                listOf("/text_to_video", "/image_to_video", "/generate", "/predict")
            },
            relayConfig = relay
        ).getOrElse { return@withContext Result.failure(it) }

        var tempImg: File? = null
        try {
            var uploadedRefPath: String? = null
            if (referenceImageFile != null && referenceImageFile.exists()) {
                onProgress(0.20f, "فشرده‌سازی و آپلود تصویر مرجع...")
                tempImg = File(workDir, "hf_vid_ref_${System.currentTimeMillis()}.jpg")
                OfflineShotGenerator.prepareCompressedReferenceJpeg(referenceImageFile, tempImg, maxEdgePx = 1024)
                val upUrl = "${resolved.baseUrl}/gradio_api/upload"
                val upBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("files", tempImg.name, tempImg.asRequestBody("image/jpeg".toMediaType()))
                    .build()
                val upReq = Request.Builder().url(upUrl).post(upBody)
                relay.applyAuthIfNeeded(upReq, upUrl)
                uploadedRefPath = client.newCall(upReq.build()).execute().use { resp ->
                    val str = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) json.parseToJsonElement(str).jsonArray[0].jsonPrimitive.content else null
                }
            }

            onProgress(0.35f, "ارسال دستور ساخت ویدئو به GPU رایگان...")
            val (w, h) = if (ratio == AspectRatio.PORTRAIT_9_16) 512 to 704 else 704 to 512
            val ep = resolved.apiName.trimStart('/')
            val imgArg = uploadedRefPath?.let { """{"path": ${jsonEscape(it)}, "meta": {"_type": "gradio.FileData"}}""" } ?: "null"
            val payload = if (resolved.parameterCount >= 12) {
                // Exact 13-parameter LTX-Video-Distilled signature:
                // [prompt, negative_prompt, input_image_filepath, input_video_filepath, height_ui, width_ui, mode, duration_ui, ui_frames_to_use, seed_ui, randomize_seed, ui_guidance_scale, improve_texture_flag]
                val modeStr = if (uploadedRefPath != null) "image-to-video" else "text-to-video"
                val ltxArgs = listOf(
                    jsonEscape(promptEn),
                    jsonEscape("worst quality, inconsistent motion, blurry, jittery, distorted"),
                    imgArg,
                    "null",
                    h.toString(),
                    w.toString(),
                    jsonEscape(modeStr),
                    "3",
                    "9",
                    "42",
                    "true",
                    "1",
                    "true"
                )
                """{"data": [${ltxArgs.take(resolved.parameterCount.coerceAtMost(ltxArgs.size)).joinToString(", ")}]}"""
            } else {
                val args = if (uploadedRefPath != null) {
                    listOf(jsonEscape(promptEn), imgArg, h.toString(), w.toString(), "5", "42")
                } else {
                    listOf(jsonEscape(promptEn), h.toString(), w.toString(), "5", "42")
                }
                val count = resolved.parameterCount.coerceIn(1, args.size)
                """{"data": [${args.take(count).joinToString(", ")}]}"""
            }

            val callUrl = "${resolved.baseUrl}/gradio_api/call/$ep"
            val callReq = Request.Builder().url(callUrl).post(payload.toRequestBody(jsonMediaType))
            relay.applyAuthIfNeeded(callReq, callUrl)
            val eventId = client.newCall(callReq.build()).execute().use { resp ->
                val b = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطای شروع ساخت ویدئو HuggingFace (${resp.code}): ${b.take(120)}")
                json.parseToJsonElement(b).jsonObject["event_id"]?.jsonPrimitive?.contentOrNull
                    ?: error("شناسه پردازش دریافت نشد.")
            }

            onProgress(0.55f, "در انتظار رندر ویدئو روی سرور رایگان HuggingFace...")
            val sseUrl = "${resolved.baseUrl}/gradio_api/call/$ep/$eventId"
            val sseReq = Request.Builder().url(sseUrl).get()
            relay.applyAuthIfNeeded(sseReq, sseUrl)
            val sseBody = client.newCall(sseReq.build()).execute().use { resp ->
                val txt = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطای دریافت خروجی ویدئو (${resp.code})")
                txt
            }
            val parsedSse = GradioSseParser.parseGradioSse(sseBody, resolved.baseUrl)
            if (parsedSse.errorMessage != null) error(parsedSse.errorMessage)
            val rawVideoUrl = parsedSse.mediaUrl
                ?: error("فایل ویدئوی خروجی در پاسخ HuggingFace یافت نشد.")
            val videoUrl = relay.rewriteHfSpaceUrl(rawVideoUrl)

            onProgress(0.85f, "دانلود کلیپ ساخته‌شده...")
            val dlReq = Request.Builder().url(videoUrl).get()
            relay.applyAuthIfNeeded(dlReq, videoUrl)
            client.newCall(dlReq.build()).execute().use { resp ->
                if (!resp.isSuccessful) error("دانلود ویدئو ناموفق بود (${resp.code})")
                val bytes = resp.body?.bytes() ?: error("فایل ویدئو خالی بود.")
                outMp4File.parentFile?.mkdirs()
                outMp4File.writeBytes(bytes)
            }
            onProgress(1.0f, "ساخت ویدئو کامل شد ✅")
            Result.success(
                VideoGenResult(
                    mp4File = outMp4File,
                    source = VideoGenSource.HF_FREE_VIDEO_SPACE,
                    methodBadgeFa = "HuggingFace رایگان",
                    discoveredHfUrl = GatewayRelayConfig.extractOriginalHfSubdomainUrl(resolved.baseUrl)
                )
            )
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "MultiSourceVideoGenerator(HF)",
                    title = "خطای ساخت ویدئو با HuggingFace",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("عدم موفقیت ساخت ویدئو در HuggingFace (صف شلوغ یا آفلاین): ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            tempImg?.delete()
        }
    }

    private suspend fun generateViaColabServer(
        settings: AppSettings,
        promptEn: String,
        ratio: AspectRatio,
        durationSec: Float,
        referenceImageFile: File?,
        workDir: File,
        outMp4File: File,
        onProgress: (Float, String) -> Unit
    ): Result<VideoGenResult> = withContext(Dispatchers.IO) {
        val cleanBase = settings.colabVideoServerUrl.trim().trimEnd('/')
        if (cleanBase.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("ابتدا لینک سرور رایگان Google Colab / Kaggle را در تنظیمات (یا همین پنجره) وارد کنید.")
            )
        }
        var tempImg: File? = null
        try {
            onProgress(0.15f, "ارسال پرامپت و تصویر فشرده به GPU رایگان Colab/Kaggle...")
            var b64Img = ""
            if (referenceImageFile != null && referenceImageFile.exists()) {
                tempImg = File(workDir, "colab_ref_${System.currentTimeMillis()}.jpg")
                OfflineShotGenerator.prepareCompressedReferenceJpeg(referenceImageFile, tempImg, maxEdgePx = 1024)
                b64Img = Base64.encodeToString(tempImg.readBytes(), Base64.NO_WRAP)
            }
            val (w, h) = if (ratio == AspectRatio.PORTRAIT_9_16) 512 to 768 else 768 to 512
            val payload = """
                {
                  "prompt": ${jsonEscape(promptEn)},
                  "width": $w,
                  "height": $h,
                  "duration_sec": ${durationSec.coerceIn(3f, 10f)},
                  "image_base64": ${jsonEscape(b64Img)}
                }
            """.trimIndent()
            val postReq = Request.Builder()
                .url("$cleanBase/generate_video")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            val (jobId, directVideoB64) = client.newCall(postReq).execute().use { resp ->
                val str = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("خطای سرور Colab/Kaggle (${resp.code}): ${str.take(120)}")
                val obj = json.parseToJsonElement(str).jsonObject
                val jid = obj["job_id"]?.jsonPrimitive?.contentOrNull
                val b64 = obj["video_base64"]?.jsonPrimitive?.contentOrNull
                jid to b64
            }

            if (!directVideoB64.isNullOrBlank()) {
                outMp4File.parentFile?.mkdirs()
                outMp4File.writeBytes(Base64.decode(directVideoB64, Base64.DEFAULT))
                onProgress(1.0f, "ویدئوی Colab آماده شد ✅")
                return@withContext Result.success(
                    VideoGenResult(outMp4File, VideoGenSource.COLAB_KAGGLE_GPU, "GPU رایگان Colab/Kaggle")
                )
            }

            require(!jobId.isNullOrBlank()) { "شناسه کار از سرور Colab دریافت نشد." }
            for (attempt in 1..70) {
                delay(4000L)
                onProgress((0.25f + attempt * 0.01f).coerceAtMost(0.90f), "در حال رندر روی GPU رایگان Colab/Kaggle...")
                val stReq = Request.Builder().url("$cleanBase/status/$jobId").get().build()
                val statusObj = client.newCall(stReq).execute().use { resp ->
                    val b = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("خطا در وضعیت رندر Colab (${resp.code})")
                    json.parseToJsonElement(b).jsonObject
                }
                val st = statusObj["status"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (st.equals("completed", ignoreCase = true) || st.equals("succeeded", ignoreCase = true)) {
                    val dlUrl = "$cleanBase/download/$jobId"
                    client.newCall(Request.Builder().url(dlUrl).get().build()).execute().use { dlResp ->
                        if (!dlResp.isSuccessful) error("خطا در دانلود خروجی Colab (${dlResp.code})")
                        outMp4File.parentFile?.mkdirs()
                        outMp4File.writeBytes(dlResp.body?.bytes() ?: error("فایل ویدئو خالی بود"))
                    }
                    onProgress(1.0f, "ویدئوی Colab آماده شد ✅")
                    return@withContext Result.success(
                        VideoGenResult(outMp4File, VideoGenSource.COLAB_KAGGLE_GPU, "GPU رایگان Colab/Kaggle")
                    )
                } else if (st.equals("failed", ignoreCase = true) || st.equals("error", ignoreCase = true)) {
                    error("ساخت ویدئو در Colab متوقف شد: ${statusObj["error"]?.jsonPrimitive?.contentOrNull.orEmpty()}")
                }
            }
            error("زمان انتظار رندر Colab به پایان رسید.")
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "MultiSourceVideoGenerator(Colab)",
                    title = "خطای سرور Colab/Kaggle",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطای ارتباط با Google Colab/Kaggle: ${e.localizedMessage ?: "خاموش است یا سهمیه تمام شده"}", e))
        } finally {
            tempImg?.delete()
        }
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
                  "prompt": ${jsonEscape(promptEn)},
                  $imgField
                  "aspect_ratio": "$aspectStr",
                  "duration": ${durationSec.toInt().coerceIn(4, 10)}
                }
            """.trimIndent()
            val req = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer ${channel.apiKey}")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            val firstBody = client.newCall(req).execute().use { resp ->
                val str = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    if (resp.code == 404) {
                        error("گیت‌وی یا سرور فعلی مسیر ساخت ویدئوی پولی (/v1/videos/generations) را ارائه نمی‌دهد (404). برای این روش باید در تنظیمات بخش ۱-ج «API مجزای ویدئو» (مثلاً Fal / Kling / Veo) را تنظیم کنید، یا از ۳ روش رایگان آفلاین / Colab / HuggingFace استفاده کنید.")
                    }
                    error("خطای سرویس Video API (${resp.code}): ${str.take(150)}")
                }
                str
            }
            var parsed = parseVideoApiResponse(firstBody)

            // Poll async task if task_id returned without final video url
            var pollCount = 0
            while (parsed.videoUrl == null && parsed.base64Video == null && parsed.taskId != null && pollCount < 60) {
                pollCount++
                delay(4000L)
                onProgress((0.30f + pollCount * 0.01f).coerceAtMost(0.90f), "ساخت ویدئو در صف ${channel.model}...")
                val statusUrl = buildVideoStatusEndpoint(channel.baseUrl, parsed.taskId!!)
                val sReq = Request.Builder()
                    .url(statusUrl)
                    .header("Authorization", "Bearer ${channel.apiKey}")
                    .get()
                    .build()
                val sBody = client.newCall(sReq).execute().use { sResp ->
                    if (!sResp.isSuccessful) error("خطای پیگیری وضعیت ویدئو (${sResp.code})")
                    sResp.body?.string().orEmpty()
                }
                parsed = parseVideoApiResponse(sBody)
                if (parsed.failedError != null) error("تولید ویدئو در سرور ناموفق بود: ${parsed.failedError}")
            }

            outMp4File.parentFile?.mkdirs()
            if (!parsed.base64Video.isNullOrBlank()) {
                outMp4File.writeBytes(Base64.decode(parsed.base64Video, Base64.DEFAULT))
            } else if (!parsed.videoUrl.isNullOrBlank()) {
                onProgress(0.92f, "دانلود فایل ویدئوی نهایی...")
                client.newCall(Request.Builder().url(parsed.videoUrl!!).get().build()).execute().use { dl ->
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

        fun buildColabHealthUrl(rawUrl: String): String? {
            val base = HuggingFaceSpaceResolver.normalizeBaseUrl(rawUrl) ?: return null
            return "$base/health"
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
                ?: (root["output"] as? JsonObject)?.get("video_url")?.jsonPrimitive?.contentOrNull
            val b64 = (firstData?.get("b64_json") as? JsonPrimitive)?.contentOrNull
                ?: (root["b64_video"] as? JsonPrimitive)?.contentOrNull
            val tid = (root["task_id"] as? JsonPrimitive)?.contentOrNull
                ?: (root["id"] as? JsonPrimitive)?.contentOrNull
                ?: (root["job_id"] as? JsonPrimitive)?.contentOrNull
            return ParsedVideoResponse(taskId = tid, videoUrl = vidUrl, base64Video = b64)
        }

        fun parseGradioVideoUrl(sseBody: String, baseUrl: String): String? =
            GradioSseParser.parseGradioSse(sseBody, baseUrl).mediaUrl

        private fun jsonEscape(value: String): String =
            "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t") + "\""
    }
}
