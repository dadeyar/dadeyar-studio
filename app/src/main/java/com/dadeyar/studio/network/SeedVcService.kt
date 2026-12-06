package com.dadeyar.studio.network

import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

data class SeedVcResult(
    val durationSec: Float,
    val usedSpaceUrl: String
)

/**
 * Zero-shot lip-sync preserving voice conversion via HuggingFace Seed-VC Gradio Spaces
 * with automatic live Space discovery & endpoint detection.
 */
class SeedVcService(
    private val resolver: HuggingFaceSpaceResolver = HuggingFaceSpaceResolver()
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun convertVoicePreservingTiming(
        preferredSpaceUrl: String,
        sourceSpeechWav: File,
        targetVoiceSampleWav: File,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null
    ): Result<SeedVcResult> = withContext(Dispatchers.IO) {
        if (!sourceSpeechWav.exists() || sourceSpeechWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی کلیپ Flow یافت نشد."))
        }
        if (!targetVoiceSampleWav.exists() || targetVoiceSampleWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("نمونه صدای کلون‌شده انتخاب نشده است."))
        }

        val resolvedRes = resolver.resolveWorkingSpace(
            searchQuery = "seed-vc",
            preferredUrl = preferredSpaceUrl,
            fallbackUrls = listOf(
                "https://plachta-seed-vc.hf.space",
                "https://plachta-seed-vc-v2.hf.space"
            ),
            preferredEndpoints = listOf("/predict_1", "/predict", "/predict_v1", "/convert_voice"),
            relayConfig = relayConfig
        )
        val space = resolvedRes.getOrElse { err ->
            com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                component = "SeedVcService",
                title = "یافت نشدن Space فعال برای Seed-VC",
                throwable = err
            )
            return@withContext Result.failure(err)
        }

        try {
            val srcPath = uploadAudio(space.baseUrl, sourceSpeechWav, relayConfig)
            val refPath = uploadAudio(space.baseUrl, targetVoiceSampleWav, relayConfig)
            val cleanEndpoint = space.apiName.trimStart('/')

            val payload = buildSeedVcPayload(srcPath, refPath, space.parameterCount)
            val callUrl = "${space.baseUrl}/gradio_api/call/$cleanEndpoint"
            val callReqBuilder = Request.Builder()
                .url(callUrl)
                .post(payload.toRequestBody(jsonMediaType))
            relayConfig?.applyAuthIfNeeded(callReqBuilder, callUrl)

            val eventId = client.newCall(callReqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای شروع Seed-VC (${resp.code}): ${body.take(120)}")
                }
                json.parseToJsonElement(body).jsonObject["event_id"]?.jsonPrimitive?.content
                    ?: throw IllegalStateException("شناسه پردازش Seed-VC دریافت نشد.")
            }

            val sseUrl = "${space.baseUrl}/gradio_api/call/$cleanEndpoint/$eventId"
            val sseReqBuilder = Request.Builder().url(sseUrl).get()
            relayConfig?.applyAuthIfNeeded(sseReqBuilder, sseUrl)

            val sseBody = client.newCall(sseReqBuilder.build()).execute().use { resp ->
                val txt = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw RuntimeException("خطای دریافت خروجی Seed-VC (${resp.code})")
                txt
            }

            val parsed = GradioSseParser.parseGradioSse(sseBody, space.baseUrl)
            if (parsed.errorMessage != null) throw IllegalStateException(parsed.errorMessage)
            val rawAudioUrl = parsed.mediaUrl
                ?: throw IllegalStateException("فایل صوتی تبدیل‌شده از Seed-VC دریافت نشد.")
            val audioUrl = relayConfig?.rewriteHfSpaceUrl(rawAudioUrl) ?: rawAudioUrl

            val dlReqBuilder = Request.Builder().url(audioUrl).get()
            relayConfig?.applyAuthIfNeeded(dlReqBuilder, audioUrl)

            val tempDl = File(outWavFile.parentFile, "seedvc_dl_${System.currentTimeMillis()}.tmp")
            try {
                client.newCall(dlReqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw RuntimeException("دانلود خروجی Seed-VC ناموفق بود (${resp.code})")
                    val bytes = resp.body?.bytes() ?: throw IllegalStateException("خروجی صوتی خالی بود.")
                    tempDl.writeBytes(bytes)
                }
                outWavFile.parentFile?.mkdirs()
                val decRes = AudioDecoder.decodeFileToMono44100Wav(tempDl, outWavFile)
                val dur = if (decRes.isSuccess) {
                    decRes.getOrThrow().coerceAtLeast(0.8f)
                } else {
                    tempDl.copyTo(outWavFile, overwrite = true)
                    WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(0.8f)
                }
                Result.success(SeedVcResult(durationSec = dur, usedSpaceUrl = space.baseUrl))
            } finally {
                tempDl.delete()
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "SeedVcService(${space.baseUrl})",
                    title = "خطای تبدیل صدای همگام لب (Seed-VC)",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("عدم موفقیت Seed-VC (${space.baseUrl}): ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun uploadAudio(baseUrl: String, wavFile: File, relayConfig: GatewayRelayConfig?): String {
        val uploadUrl = "$baseUrl/gradio_api/upload"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", wavFile.name, wavFile.asRequestBody("audio/wav".toMediaType()))
            .build()
        val reqBuilder = Request.Builder().url(uploadUrl).post(body)
        relayConfig?.applyAuthIfNeeded(reqBuilder, uploadUrl)
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val str = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw RuntimeException("آپلود صدا به Seed-VC ناموفق بود (${resp.code})")
            return json.parseToJsonElement(str).jsonArray[0].jsonPrimitive.content
        }
    }

    private fun buildSeedVcPayload(srcPath: String, refPath: String, paramCount: Int): String {
        val srcObj = """{"path": ${jsonEscape(srcPath)}, "meta": {"_type": "gradio.FileData"}}"""
        val refObj = """{"path": ${jsonEscape(refPath)}, "meta": {"_type": "gradio.FileData"}}"""
        // Matches live plachta-seed-vc schemas: /predict (11 params) and /predict_1 (8 params)
        val args11 = listOf(
            srcObj,
            refObj,
            "25",    // diffusion_steps
            "1.0",   // length_adjust
            "0.0",   // intelligibility_cfg_rate
            "0.7",   // similarity_cfg_rate
            "0.9",   // top_p
            "1.0",   // temperature
            "1.0",   // repetition_penalty
            "false", // convert_style
            "false"  // anonymization_only
        )
        val args8 = listOf(
            srcObj,
            refObj,
            "10",    // diffusion_steps
            "1.0",   // length_adjust
            "0.7",   // inference_cfg_rate
            "false", // f0_condition (speech stays natural)
            "true",  // auto_f0_adjust
            "0"      // pitch_shift
        )
        val chosen = if (paramCount >= 10) args11 else args8
        val count = if (paramCount in 2..chosen.size) paramCount else chosen.size
        return """{"data": [${chosen.take(count).joinToString(", ")}]}"""
    }

    private fun jsonEscape(value: String): String =
        "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
