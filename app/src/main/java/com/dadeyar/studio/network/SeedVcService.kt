package com.dadeyar.studio.network

import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.min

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
        .readTimeout(310, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun convertVoicePreservingTiming(
        preferredSpaceUrl: String,
        sourceSpeechWav: File,
        targetVoiceSampleWav: File,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null,
        singingMode: Boolean = false,
        autoF0Adjust: Boolean = true,
        pitchShift: Int = 0,
        diffusionSteps: Int = 15
    ): Result<SeedVcResult> = withContext(Dispatchers.IO) {
        if (!sourceSpeechWav.exists() || sourceSpeechWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی ورودی یافت نشد."))
        }
        if (!targetVoiceSampleWav.exists() || targetVoiceSampleWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("نمونه صدای مرجع انتخاب نشده است."))
        }

        val resolvedRes = resolver.resolveWorkingSpace(
            searchQuery = "seed-vc",
            preferredUrl = preferredSpaceUrl,
            fallbackUrls = listOf("https://plachta-seed-vc.hf.space"),
            preferredEndpoints = listOf("/predict_1", "/predict", "/predict_v1", "/convert_voice"),
            relayConfig = relayConfig,
            strictEndpointMatch = true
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
            val dataArrayJson = buildSeedVcDataArrayJson(
                srcPath = srcPath,
                refPath = refPath,
                paramCount = space.parameterCount,
                singingMode = singingMode,
                autoF0Adjust = autoF0Adjust,
                pitchShift = pitchShift,
                diffusionSteps = diffusionSteps
            )
            val parsed = resolver.invokeGradioEndpoint(
                httpClient = client,
                baseUrl = space.baseUrl,
                apiName = space.apiName,
                dataJsonArray = dataArrayJson,
                relayConfig = relayConfig
            )
            if (parsed.errorMessage != null) throw IllegalStateException(parsed.errorMessage)
            val rawAudioUrl = parsed.mediaUrl
                ?: throw IllegalStateException("فایل صوتی تبدیل‌شده از Seed-VC دریافت نشد.")
            val audioUrl = relayConfig?.rewriteHfSpaceUrl(rawAudioUrl) ?: rawAudioUrl

            val dlReqBuilder = Request.Builder().url(audioUrl).get()
            relayConfig?.applyAuthIfNeeded(dlReqBuilder, audioUrl)

            val tempDl = File(outWavFile.parentFile ?: sourceSpeechWav.parentFile, "seedvc_dl_${System.currentTimeMillis()}.tmp")
            try {
                client.newCall(dlReqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) throw RuntimeException("دانلود خروجی Seed-VC ناموفق بود (${resp.code})")
                    val bodyStream = resp.body?.byteStream() ?: throw IllegalStateException("خروجی صوتی خالی بود.")
                    bodyStream.use { inp -> tempDl.outputStream().use { inp.copyTo(it) } }
                }
                if (tempDl.length() < 100L) throw IllegalStateException("خروجی صوتی خالی بود.")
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
            if (e !is kotlinx.coroutines.CancellationException &&
                !OmniVoiceSpaceService.isZeroGpuQuotaError(e.localizedMessage)
            ) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "SeedVcService(${space.baseUrl})",
                    title = "خطای تبدیل صدای مستقیم / همگام (Seed-VC)",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("عدم موفقیت Seed-VC (${space.baseUrl}): ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    /**
     * Converts either a selected subrange or an entire long song/recording via automatic
     * chunking (22s segments with 0.25s crossfade overlap) or via Colab/Kaggle T4 GPU server.
     */
    suspend fun convertVoiceLongAudio(
        preferredSpaceUrl: String,
        sourceSpeechWav: File,
        targetVoiceSampleWav: File,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null,
        singingMode: Boolean = true,
        autoF0Adjust: Boolean = true,
        pitchShift: Int = 0,
        startSec: Float = 0f,
        endSec: Float = -1f,
        chunkSec: Float = 22f,
        colabServerUrl: String = "",
        colabUseRelay: Boolean = false,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Result<SeedVcResult> = withContext(Dispatchers.IO) {
        if (!sourceSpeechWav.exists() || sourceSpeechWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی ورودی یافت نشد."))
        }
        if (!targetVoiceSampleWav.exists() || targetVoiceSampleWav.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("نمونه صدای مرجع انتخاب نشده است."))
        }

        val totalDur = WavUtils.getWavDurationSec(sourceSpeechWav).coerceAtLeast(0.5f)
        val effStart = startSec.coerceIn(0f, (totalDur - 0.8f).coerceAtLeast(0f))
        val effEnd = if (endSec <= effStart + 0.5f) totalDur else min(endSec, totalDur)
        val rangeDur = (effEnd - effStart).coerceAtLeast(0.8f)

        val workDir = outWavFile.parentFile ?: sourceSpeechWav.parentFile ?: File(".")
        workDir.mkdirs()
        val tempFiles = mutableListOf<File>()

        try {
            val subRangeNeeded = effStart > 0.2f || effEnd < totalDur - 0.3f
            val effectiveSrc: File = if (subRangeNeeded) {
                onProgress(0.05f, "در حال برش بازه انتخابی (${"%.1f".format(effStart)} تا ${"%.1f".format(effEnd)} ثانیه)...")
                val sliced = File(workDir, "vc_slice_${System.currentTimeMillis()}.wav")
                tempFiles.add(sliced)
                VideoAnalyzer.trimWavFile(sourceSpeechWav, sliced, effStart, rangeDur).getOrThrow()
                sliced
            } else {
                sourceSpeechWav
            }

            val cleanColab = colabServerUrl.trim().trimEnd('/')
            if (cleanColab.isNotBlank()) {
                onProgress(0.25f, "در حال تبدیل مستقیم صدا روی سرور GPU Colab/Kaggle...")
                return@withContext convertVoiceViaColabServer(
                    colabBaseUrl = cleanColab,
                    sourceWav = effectiveSrc,
                    refWav = targetVoiceSampleWav,
                    outWavFile = outWavFile,
                    singingMode = singingMode,
                    autoF0Adjust = autoF0Adjust,
                    pitchShift = pitchShift,
                    relayConfig = if (colabUseRelay) relayConfig else null
                )
            }

            if (rangeDur <= chunkSec + 3f) {
                onProgress(0.20f, "در حال تبدیل مستقیم صدا/ترانه با موتور Seed-VC...")
                return@withContext convertVoicePreservingTiming(
                    preferredSpaceUrl = preferredSpaceUrl,
                    sourceSpeechWav = effectiveSrc,
                    targetVoiceSampleWav = targetVoiceSampleWav,
                    outWavFile = outWavFile,
                    relayConfig = relayConfig,
                    singingMode = singingMode,
                    autoF0Adjust = autoF0Adjust,
                    pitchShift = pitchShift,
                    diffusionSteps = if (singingMode) 18 else 14
                )
            }

            // Long audio: chunk into overlapping 22s pieces
            val overlap = 0.25f
            val step = (chunkSec - overlap).coerceAtLeast(10f)
            val windows = mutableListOf<Pair<Float, Float>>()
            var cursor = effStart
            while (cursor < effEnd - 0.4f) {
                val dur = min(chunkSec, effEnd - cursor)
                windows.add(cursor to dur)
                if (cursor + dur >= effEnd - 0.1f) break
                cursor += step
            }

            val convertedChunks = mutableListOf<File>()
            var lastSpaceUrl = preferredSpaceUrl
            for ((idx, win) in windows.withIndex()) {
                onProgress(
                    (idx.toFloat() / windows.size.toFloat()).coerceIn(0.05f, 0.92f),
                    "در حال تبدیل بخش ${idx + 1} از ${windows.size} (${"%.0f".format(win.first)}s تا ${"%.0f".format(win.first + win.second)}s)..."
                )
                val chunkSrc = File(workDir, "vc_chunk_in_${idx}_${System.currentTimeMillis()}.wav")
                val chunkOut = File(workDir, "vc_chunk_out_${idx}_${System.currentTimeMillis()}.wav")
                tempFiles.add(chunkSrc)
                tempFiles.add(chunkOut)
                VideoAnalyzer.trimWavFile(sourceSpeechWav, chunkSrc, win.first, win.second).getOrThrow()
                val res = convertVoicePreservingTiming(
                    preferredSpaceUrl = preferredSpaceUrl,
                    sourceSpeechWav = chunkSrc,
                    targetVoiceSampleWav = targetVoiceSampleWav,
                    outWavFile = chunkOut,
                    relayConfig = relayConfig,
                    singingMode = singingMode,
                    autoF0Adjust = autoF0Adjust,
                    pitchShift = pitchShift,
                    diffusionSteps = if (singingMode) 16 else 12
                )
                if (res.isFailure) {
                    return@withContext Result.failure(
                        res.exceptionOrNull() ?: RuntimeException("خطا در تبدیل بخش ${idx + 1}")
                    )
                }
                lastSpaceUrl = res.getOrThrow().usedSpaceUrl
                convertedChunks.add(chunkOut)
            }

            onProgress(0.95f, "در حال چسباندن نرم بخش‌های تبدیل‌شده...")
            val finalDur = WavUtils.concatWavFilesWithCrossfade(convertedChunks, outWavFile, crossfadeSec = overlap)
            Result.success(SeedVcResult(durationSec = finalDur.coerceAtLeast(0.8f), usedSpaceUrl = lastSpaceUrl))
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException &&
                !OmniVoiceSpaceService.isZeroGpuQuotaError(e.localizedMessage)
            ) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "SeedVcService(LongAudio)",
                    title = "خطای تبدیل صدای طولانی (Seed-VC)",
                    throwable = e
                )
            }
            Result.failure(e)
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    private fun convertVoiceViaColabServer(
        colabBaseUrl: String,
        sourceWav: File,
        refWav: File,
        outWavFile: File,
        singingMode: Boolean,
        autoF0Adjust: Boolean,
        pitchShift: Int,
        relayConfig: GatewayRelayConfig?
    ): Result<SeedVcResult> {
        val url = "$colabBaseUrl/api/voice-convert"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("source_audio", sourceWav.name, sourceWav.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("target_audio", refWav.name, refWav.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("singing_mode", singingMode.toString())
            .addFormDataPart("auto_f0_adjust", autoF0Adjust.toString())
            .addFormDataPart("pitch_shift", pitchShift.coerceIn(-12, 12).toString())
            .build()
        val reqBuilder = Request.Builder().url(url).post(body)
        relayConfig?.applyAuthIfNeeded(reqBuilder, url)
        val tempDl = File(outWavFile.parentFile ?: sourceWav.parentFile, "colab_vc_${System.currentTimeMillis()}.tmp")
        return try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty().take(180)
                    error("خطای سرور Colab/Kaggle در تبدیل صدا (${resp.code}): $err")
                }
                val stream = resp.body?.byteStream() ?: error("خروجی صوتی از Colab خالی بود.")
                stream.use { inp -> tempDl.outputStream().use { inp.copyTo(it) } }
            }
            outWavFile.parentFile?.mkdirs()
            val dec = AudioDecoder.decodeFileToMono44100Wav(tempDl, outWavFile)
            val dur = if (dec.isSuccess) dec.getOrThrow().coerceAtLeast(0.8f) else {
                tempDl.copyTo(outWavFile, overwrite = true)
                WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(0.8f)
            }
            Result.success(SeedVcResult(durationSec = dur, usedSpaceUrl = colabBaseUrl))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            tempDl.delete()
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

    companion object {
        fun buildSeedVcDataArrayJson(
            srcPath: String,
            refPath: String,
            paramCount: Int,
            singingMode: Boolean = false,
            autoF0Adjust: Boolean = true,
            pitchShift: Int = 0,
            diffusionSteps: Int = 15
        ): String {
            val srcObj = """{"path": ${jsonEscape(srcPath)}, "orig_name": "source.wav", "meta": {"_type": "gradio.FileData"}}"""
            val refObj = """{"path": ${jsonEscape(refPath)}, "orig_name": "ref.wav", "meta": {"_type": "gradio.FileData"}}"""
            val steps = diffusionSteps.coerceIn(5, 40).toString()
            // Matches live plachta-seed-vc schemas: /predict (11 params) and /predict_1 (8 params)
            val args11 = listOf(
                srcObj,
                refObj,
                diffusionSteps.coerceIn(10, 50).toString(), // diffusion_steps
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
                steps,   // diffusion_steps
                "1.0",   // length_adjust
                "0.7",   // inference_cfg_rate
                singingMode.toString(),  // f0_condition (true preserves melody/singing pitch)
                autoF0Adjust.toString(), // auto_f0_adjust
                pitchShift.coerceIn(-12, 12).toString() // pitch_shift
            )
            val chosen = if (paramCount >= 10) args11 else args8
            val count = if (paramCount in 2..chosen.size) paramCount else chosen.size
            return "[${chosen.take(count).joinToString(", ")}]"
        }

        fun buildSeedVcPayload(
            srcPath: String,
            refPath: String,
            paramCount: Int,
            singingMode: Boolean = false,
            autoF0Adjust: Boolean = true,
            pitchShift: Int = 0,
            diffusionSteps: Int = 15
        ): String = """{"data": ${buildSeedVcDataArrayJson(srcPath, refPath, paramCount, singingMode, autoF0Adjust, pitchShift, diffusionSteps)}}"""

        private fun jsonEscape(value: String): String =
            "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
