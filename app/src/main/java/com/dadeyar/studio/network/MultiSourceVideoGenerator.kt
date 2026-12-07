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
        .readTimeout(310, TimeUnit.SECONDS)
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
        val cleanPrompt = sanitizeVideoPromptEn(promptEn)
        val preferredEndpoints = if (isImgToVideo) {
            listOf("/image_to_video", "/generate_video", "/text_to_video", "/generate", "/predict")
        } else {
            listOf("/text_to_video", "/image_to_video", "/generate", "/predict")
        }
        val candidates = resolver.resolveCandidateSpaces(
            searchQuery = "ltx-video",
            preferredUrl = settings.hfVideoSpaceUrl,
            fallbackUrls = listOf(
                ApiChannelResolver.DEFAULT_HF_VIDEO_SPACE,
                "https://deeprat-ltx-video-zerogpu-optimized.hf.space",
                "https://upsampler-ltx-video.hf.space"
            ),
            preferredEndpoints = preferredEndpoints,
            relayConfig = relay,
            maxCandidates = 4,
            strictEndpointMatch = true
        ).getOrElse { return@withContext Result.failure(it) }

        var tempImg: File? = null
        try {
            if (referenceImageFile != null && referenceImageFile.exists()) {
                onProgress(0.20f, "فشرده‌سازی تصویر مرجع...")
                tempImg = File(workDir, "hf_vid_ref_${System.currentTimeMillis()}.jpg")
                OfflineShotGenerator.prepareCompressedReferenceJpeg(referenceImageFile, tempImg, maxEdgePx = 1024)
            }

            var lastError: Exception? = null
            for ((idx, resolved) in candidates.withIndex()) {
                val ep = resolved.apiName.trimStart('/')
                if (tempImg == null && ep.equals("generate_video", ignoreCase = true)) {
                    // upsampler-ltx-video /generate_video requires input_image
                    continue
                }
                try {
                    val result = executeHfSpaceCandidate(
                        resolved = resolved,
                        relayConfig = relay,
                        cleanPrompt = cleanPrompt,
                        ratio = ratio,
                        tempImg = tempImg,
                        outMp4File = outMp4File,
                        label = "سرور ${idx + 1} از ${candidates.size}",
                        onProgress = onProgress
                    )
                    return@withContext Result.success(result)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    Log.w("VideoGenDiag", "Candidate ${idx + 1} (${resolved.baseUrl}) failed: ${e.message}")
                    lastError = e
                }
            }

            // If Gateway Relay failed across all ZeroGPU Spaces (often ZeroGPU blocks/limits shared datacenter IPs without HF_TOKEN),
            // attempt one direct connection in case VPN is active on the user's device.
            if (relay.isActive) {
                onProgress(0.30f, "رله با محدودیت ZeroGPU روبه‌رو شد؛ تلاش مستقیم (در صورت فعال بودن VPN)...")
                val directConfig = GatewayRelayConfig(enabled = false, gatewayRoot = "", apiKey = "")
                val directResolved = resolver.resolveWorkingSpace(
                    searchQuery = "ltx-video",
                    preferredUrl = ApiChannelResolver.DEFAULT_HF_VIDEO_SPACE,
                    fallbackUrls = emptyList(),
                    preferredEndpoints = preferredEndpoints,
                    relayConfig = null,
                    strictEndpointMatch = true
                ).getOrNull()
                if (directResolved != null) {
                    try {
                        val directResult = executeHfSpaceCandidate(
                            resolved = directResolved,
                            relayConfig = directConfig,
                            cleanPrompt = cleanPrompt,
                            ratio = ratio,
                            tempImg = tempImg,
                            outMp4File = outMp4File,
                            label = "اتصال مستقیم HuggingFace",
                            onProgress = onProgress
                        )
                        return@withContext Result.success(directResult)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        Log.w("VideoGenDiag", "Direct fallback (${directResolved.baseUrl}) failed: ${e.message}")
                    }
                }
                throw RuntimeException(
                    "سرویس رایگان ZeroGPU هاگینگ‌فیس درخواست‌های IP سرور رله بدون HF_TOKEN را مسدود/ناموفق کرد (${lastError?.message ?: "صف شلوغ"}). راه‌حل: اتصال مستقیم با VPN، تعریف HF_TOKEN روی سرور رله، یا استفاده از Colab GPU / الگوی موشن آفلاین."
                )
            }

            throw (lastError ?: RuntimeException("تمام سرورهای رایگان HuggingFace در حال حاضر مشغول هستند."))
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "MultiSourceVideoGenerator(HF)",
                    title = "خطای ساخت ویدئو با HuggingFace",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("عدم موفقیت ساخت ویدئو در HuggingFace: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            tempImg?.delete()
        }
    }

    private fun executeHfSpaceCandidate(
        resolved: ResolvedSpace,
        relayConfig: GatewayRelayConfig,
        cleanPrompt: String,
        ratio: AspectRatio,
        tempImg: File?,
        outMp4File: File,
        label: String,
        onProgress: (Float, String) -> Unit
    ): VideoGenResult {
        val ep = resolved.apiName.trimStart('/')
        var uploadedRefPath: String? = null
        if (tempImg != null) {
            onProgress(0.25f, "آپلود تصویر مرجع ($label)...")
            val upUrl = "${resolved.baseUrl}/gradio_api/upload"
            val upBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("files", tempImg.name, tempImg.asRequestBody("image/jpeg".toMediaType()))
                .build()
            val upReq = Request.Builder().url(upUrl).post(upBody)
            relayConfig.applyAuthIfNeeded(upReq, upUrl)
            uploadedRefPath = client.newCall(upReq.build()).execute().use { resp ->
                val str = resp.body?.string().orEmpty()
                if (resp.isSuccessful) json.parseToJsonElement(str).jsonArray[0].jsonPrimitive.content else null
            }
        }

        onProgress(0.42f, "ارسال دستور ساخت ویدئو به GPU رایگان ($label)...")
        val (w, h) = if (ratio == AspectRatio.PORTRAIT_9_16) 512 to 704 else 704 to 512
        val payload = when {
            resolved.parameterCount >= 12 -> buildLtxVideoPayload(
                promptEn = cleanPrompt,
                uploadedRefPath = uploadedRefPath,
                width = w,
                height = h,
                durationSec = 3,
                paramCount = resolved.parameterCount
            )
            ep.equals("generate_video", ignoreCase = true) && uploadedRefPath != null -> {
                val imgObj = """{"path": ${jsonEscape(uploadedRefPath)}, "meta": {"_type": "gradio.FileData"}}"""
                """{"data": [$imgObj, ${jsonEscape(cleanPrompt)}, 3.0, false, 10, true, $h, $w]}"""
            }
            else -> {
                val imgArg = uploadedRefPath?.let { """{"path": ${jsonEscape(it)}, "meta": {"_type": "gradio.FileData"}}""" }
                val args = if (imgArg != null) {
                    listOf(jsonEscape(cleanPrompt), imgArg, h.toString(), w.toString(), "5", "42")
                } else {
                    listOf(jsonEscape(cleanPrompt), h.toString(), w.toString(), "5", "42")
                }
                val count = resolved.parameterCount.coerceIn(1, args.size)
                """{"data": [${args.take(count).joinToString(", ")}]}"""
            }
        }

        val callUrl = "${resolved.baseUrl}/gradio_api/call/$ep"
        Log.d("VideoGenDiag", "HF [$label] callUrl=$callUrl params=${resolved.parameterCount} payload=${payload.take(260)}")
        val callReq = Request.Builder().url(callUrl).post(payload.toRequestBody(jsonMediaType))
        relayConfig.applyAuthIfNeeded(callReq, callUrl)
        val eventId = client.newCall(callReq.build()).execute().use { resp ->
            val b = resp.body?.string().orEmpty()
            Log.d("VideoGenDiag", "HF POST status=${resp.code} body=${b.take(200)}")
            if (!resp.isSuccessful) error("خطای شروع ساخت ویدئو HuggingFace (${resp.code}): ${b.take(120)}")
            json.parseToJsonElement(b).jsonObject["event_id"]?.jsonPrimitive?.contentOrNull
                ?: error("شناسه پردازش دریافت نشد.")
        }

        onProgress(0.60f, "در انتظار رندر ویدئو روی سرور رایگان ($label)...")
        val sseUrl = "${resolved.baseUrl}/gradio_api/call/$ep/$eventId"
        val sseReq = Request.Builder().url(sseUrl).get()
        relayConfig.applyAuthIfNeeded(sseReq, sseUrl)
        val sseBody = client.newCall(sseReq.build()).execute().use { resp ->
            val txt = resp.body?.string().orEmpty()
            Log.d("VideoGenDiag", "HF SSE status=${resp.code} body=${txt.take(400)}")
            if (!resp.isSuccessful) error("خطای دریافت خروجی ویدئو (${resp.code})")
            txt
        }
        val parsedSse = GradioSseParser.parseGradioSse(sseBody, resolved.baseUrl)
        if (parsedSse.errorMessage != null) error(parsedSse.errorMessage)
        val rawVideoUrl = parsedSse.mediaUrl
            ?: error("فایل ویدئوی خروجی در پاسخ HuggingFace یافت نشد.")
        val videoUrl = relayConfig.rewriteHfSpaceUrl(rawVideoUrl)

        onProgress(0.85f, "دانلود کلیپ ساخته‌شده...")
        val dlReq = Request.Builder().url(videoUrl).get()
        relayConfig.applyAuthIfNeeded(dlReq, videoUrl)
        client.newCall(dlReq.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("دانلود ویدئو ناموفق بود (${resp.code})")
            val bytes = resp.body?.bytes() ?: error("فایل ویدئو خالی بود.")
            outMp4File.parentFile?.mkdirs()
            outMp4File.writeBytes(bytes)
        }
        onProgress(1.0f, "ساخت ویدئو کامل شد ✅")
        return VideoGenResult(
            mp4File = outMp4File,
            source = VideoGenSource.HF_FREE_VIDEO_SPACE,
            methodBadgeFa = "HuggingFace رایگان",
            discoveredHfUrl = GatewayRelayConfig.extractOriginalHfSubdomainUrl(resolved.baseUrl)
        )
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
                if (st.equals("completed", ignoreCase = true) || st.equals("succeeded", ignoreCase = true) || st.equals("done", ignoreCase = true)) {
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

            Log.d("VideoGenDiag", "VideoAPI POST url=$endpoint model=${channel.model}")
            val firstBody = client.newCall(req).execute().use { resp ->
                val str = resp.body?.string().orEmpty()
                Log.d("VideoGenDiag", "VideoAPI POST status=${resp.code} body=${str.take(240)}")
                if (!resp.isSuccessful) {
                    if (resp.code == 404) {
                        error("گیت‌وی یا سرور فعلی مسیر ساخت ویدئوی پولی (/v1/videos/generations) را ارائه نمی‌دهد (404). برای این روش باید در تنظیمات بخش ۱-ج «API مجزای ویدئو» (مثلاً Fal / Kling / Veo) را تنظیم کنید، یا از ۳ روش رایگان آفلاین / Colab / HuggingFace استفاده کنید.")
                    }
                    error("خطای سرویس Video API (${resp.code}): ${AiProviderService.friendlyHttpError(resp.code, str)}")
                }
                str
            }
            var parsed = parseVideoApiResponse(firstBody)

            // Poll async task if task_id returned without final video url
            var pollCount = 0
            while (parsed.videoUrl == null && parsed.base64Video == null && parsed.taskId != null && pollCount < 75) {
                pollCount++
                delay(4000L)
                onProgress((0.30f + pollCount * 0.008f).coerceAtMost(0.90f), "ساخت ویدئو در صف ${channel.model}...")
                val statusUrl = buildVideoStatusEndpoint(channel.baseUrl, parsed.taskId!!)
                val sReq = Request.Builder()
                    .url(statusUrl)
                    .header("Authorization", "Bearer ${channel.apiKey}")
                    .get()
                    .build()
                val sBody = client.newCall(sReq).execute().use { sResp ->
                    val b = sResp.body?.string().orEmpty()
                    Log.d("VideoGenDiag", "VideoAPI POLL #$pollCount status=${sResp.code} body=${b.take(240)}")
                    if (!sResp.isSuccessful) error("خطای پیگیری وضعیت ویدئو (${sResp.code}): ${AiProviderService.friendlyHttpError(sResp.code, b)}")
                    b
                }
                parsed = parseVideoApiResponse(sBody)
                if (parsed.failedError != null) error("تولید ویدئو در سرور ناموفق بود: ${parsed.failedError}")
            }

            outMp4File.parentFile?.mkdirs()
            if (!parsed.base64Video.isNullOrBlank()) {
                outMp4File.writeBytes(Base64.decode(parsed.base64Video, Base64.DEFAULT))
            } else if (!parsed.videoUrl.isNullOrBlank()) {
                val dlUrl = resolveMediaDownloadUrl(parsed.videoUrl!!, channel.baseUrl)
                Log.d("VideoGenDiag", "VideoAPI GET dlUrl=$dlUrl")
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

        /**
         * Builds the exact 13-parameter Gradio payload for `lightricks/ltx-video-distilled`.
         * Note: Gradio's `/text_to_video` schema defines `input_image_filepath` and `input_video_filepath`
         * as `string (default "")`; passing JSON `null` causes Gradio to reject with `event: error / data: null`.
         */
        fun buildLtxVideoPayload(
            promptEn: String,
            uploadedRefPath: String?,
            width: Int,
            height: Int,
            durationSec: Int = 3,
            paramCount: Int = 13
        ): String {
            val hasRef = !uploadedRefPath.isNullOrBlank()
            val imgArg = if (hasRef) {
                """{"path": ${jsonEscape(uploadedRefPath!!)}, "meta": {"_type": "gradio.FileData"}}"""
            } else {
                "\"\""
            }
            val modeStr = if (hasRef) "image-to-video" else "text-to-video"
            val ltxArgs = listOf(
                jsonEscape(sanitizeVideoPromptEn(promptEn)),
                jsonEscape("worst quality, inconsistent motion, blurry, jittery, distorted"),
                imgArg,
                "\"\"",
                height.toString(),
                width.toString(),
                jsonEscape(modeStr),
                durationSec.coerceIn(2, 5).toString(),
                "9",
                "42",
                "true",
                "1",
                "true",
                "false"
            )
            return """{"data": [${ltxArgs.take(paramCount.coerceIn(1, ltxArgs.size)).joinToString(", ")}]}"""
        }

        /**
         * Strips non-ASCII (e.g., Persian project/product titles) that cause LTX-Video Gradio tokenizers
         * or server validators to reject the prompt with `event: error / data: null`.
         */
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
