package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Engine 1: Fast, Free, GPU-less Iranian Microsoft Neural TTS (`edge-tts`)
 * routed through Dadeyar Gateway `/v1/audio/speech` using `fa-IR-DilaraNeural` and `fa-IR-FaridNeural`.
 */
class EdgeTtsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveEdgeTtsChannel(settings)
        val cleanKey = channel.apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور ۱ (edge-tts) وارد نشده است."))
        }
        val tmpWav = File.createTempFile("edge_test_", ".wav")
        try {
            val res = synthesizeSpeech(
                settings = settings,
                text = "سلام، صدای ایرانی تهرانی روی موتور ادج تی‌تی‌اس آماده است.",
                voiceConfig = VoiceConfig(edgeVoice = settings.defaultEdgeVoice),
                outWavFile = tmpWav
            )
            res.map { dur -> "موتور ۱ (edge-tts • ${settings.defaultEdgeVoice.titleFa}) فعال است ✅ (${"%.1f".format(dur)}s)" }
        } finally {
            tmpWav.delete()
        }
    }

    suspend fun synthesizeSpeech(
        settings: AppSettings,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveEdgeTtsChannel(settings)
        val cleanKey = channel.apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور صوتی edge-tts در تنظیمات وارد نشده است."))
        }
        val preparedText = PersianSpeechNormalizer.prepareForEdgeTts(text)
        if (preparedText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val candidates = buildEdgeTtsCandidates(
            customModel = channel.model,
            text = preparedText,
            edgeVoice = voiceConfig.edgeVoice
        )
        val endpoint = AiProviderService.buildOpenAiSpeechEndpoint(channel.baseUrl)
        val rawSpeed = voiceConfig.resolvedSpeedMultiplier()
        // Slightly lift default 1.0x Microsoft fa-IR voices to 1.05x so Dilara/Farid sound lively instead of sluggish
        val targetSpeed = if (rawSpeed in 0.98f..1.02f) 1.05f else rawSpeed.coerceIn(0.85f, 1.32f)

        var lastErrorMsg = "خطای سرویس گوینده edge-tts (/v1/audio/speech)"
        var lastErrorCode = 0
        for ((ttsModel, targetVoice) in candidates) {
            val payload = buildSpeechPayload(
                model = ttsModel,
                inputText = preparedText,
                voice = targetVoice,
                speed = targetSpeed
            )
            try {
                val snapshot = GatewayRateLimitSupport.executeWithRetry(
                    client = client,
                    buildRequest = {
                        Request.Builder()
                            .url(endpoint)
                            .header("Authorization", "Bearer $cleanKey")
                            .post(payload.toRequestBody(jsonMediaType))
                            .build()
                    },
                    max429Retries = 3,
                    maxTransientRetries = 2
                )
                if (!snapshot.isSuccessful) {
                    lastErrorCode = snapshot.code
                    val friendly = AiProviderService.friendlyHttpError(snapshot.code, snapshot.bodyText)
                    lastErrorMsg = "خطای موتور edge-tts (${snapshot.code}): $friendly"
                    // If rate/concurrency limit remains after 3 patient retries, stop immediately rather than burning more candidates.
                    if (snapshot.code == 429) break
                    if (snapshot.code in listOf(400, 404, 422, 500, 502, 503, 504)) continue
                    StudioQualityMonitor.reportError(
                        category = QualityReportCategory.SERVICE_UNAVAILABLE,
                        component = "EdgeTtsService($ttsModel/$targetVoice)",
                        title = "خطای تولید صوت /v1/audio/speech (${snapshot.code})",
                        causeSummary = lastErrorMsg
                    )
                    return@withContext Result.failure(RuntimeException(lastErrorMsg))
                }

                val bytes = snapshot.bodyBytes
                if (bytes.size < 128) {
                    lastErrorMsg = "فایل صوتی خروجی edge-tts خالی بود."
                    continue
                }
                if (WavUtils.isLikelyJsonOrTextError(bytes)) {
                    val errText = snapshot.bodyText.take(400)
                    lastErrorMsg = "پاسخ متنی/خطا از edge-tts: ${AiProviderService.friendlyHttpError(snapshot.code, errText)}"
                    continue
                }

                return@withContext decodeAudioBytesToWav(bytes, snapshot.contentType, outWavFile)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "EdgeTtsService($ttsModel)",
                    title = "اختلال اتصال به موتور edge-tts",
                    throwable = e
                )
                return@withContext Result.failure(
                    RuntimeException("اختلال اتصال به سرویس گوینده ایرانی: ${e.localizedMessage ?: "نامشخص"}", e)
                )
            }
        }

        StudioQualityMonitor.reportError(
            category = QualityReportCategory.SERVICE_UNAVAILABLE,
            component = "EdgeTtsService",
            title = "خطای تولید صوت edge-tts (${if (lastErrorCode > 0) lastErrorCode else "ERR"})",
            causeSummary = lastErrorMsg
        )
        Result.failure(RuntimeException(lastErrorMsg))
    }

    companion object {
        fun canUse(settings: AppSettings): Boolean =
            ApiChannelResolver.resolveEdgeTtsChannel(settings).apiKey.isNotBlank()

        fun mapToIranianEdgeVoice(edgeVoice: EdgePersianVoice): String = edgeVoice.neuralName

        fun mapToIranianEdgeVoice(geminiVoice: GeminiVoice): String = when (geminiVoice.gender) {
            VoiceGender.FEMALE -> "fa-IR-DilaraNeural"
            VoiceGender.MALE -> "fa-IR-FaridNeural"
        }

        fun mapToEnglishEdgeVoice(gender: VoiceGender): String = when (gender) {
            VoiceGender.FEMALE -> "en-US-JennyNeural"
            VoiceGender.MALE -> "en-US-GuyNeural"
        }

        fun mapToEnglishEdgeVoice(geminiVoice: GeminiVoice): String =
            mapToEnglishEdgeVoice(geminiVoice.gender)

        fun mapToOpenAiFallbackVoice(geminiVoice: GeminiVoice): String = when (geminiVoice) {
            GeminiVoice.DESPINA -> "nova"
            GeminiVoice.AOEDE, GeminiVoice.ZEPHYR, GeminiVoice.LEDA -> "shimmer"
            GeminiVoice.KORE -> "alloy"
            GeminiVoice.PUCK, GeminiVoice.ORUS -> "echo"
            GeminiVoice.CHARON, GeminiVoice.FENRIR -> "onyx"
            GeminiVoice.ORION -> "fable"
        }

        fun buildEdgeTtsCandidates(
            customModel: String,
            text: String,
            edgeVoice: EdgePersianVoice
        ): List<Pair<String, String>> {
            val cleanModel = customModel.trim().ifBlank { "edge-tts" }
            val isPersian = WavUtils.containsPersianOrArabic(text)
            val faIrVoice = mapToIranianEdgeVoice(edgeVoice)
            val enVoice = mapToEnglishEdgeVoice(edgeVoice.gender)
            val openAiVoice = if (edgeVoice.gender == VoiceGender.FEMALE) "nova" else "onyx"
            return if (isPersian) {
                buildList {
                    add(cleanModel to faIrVoice)
                    add("edge-tts" to faIrVoice)
                    add("tts-1" to openAiVoice)
                }.distinct()
            } else {
                buildList {
                    add(cleanModel to enVoice)
                    add("edge-tts" to enVoice)
                    add("tts-1" to openAiVoice)
                }.distinct()
            }
        }

        fun buildEdgeTtsCandidates(
            customModel: String,
            text: String,
            geminiVoice: GeminiVoice
        ): List<Pair<String, String>> {
            val cleanModel = customModel.trim().ifBlank { "edge-tts" }
            val isPersian = WavUtils.containsPersianOrArabic(text)
            val faIrVoice = mapToIranianEdgeVoice(geminiVoice)
            val enVoice = mapToEnglishEdgeVoice(geminiVoice)
            val openAiVoice = mapToOpenAiFallbackVoice(geminiVoice)
            return if (isPersian) {
                buildList {
                    add(cleanModel to faIrVoice)
                    add("edge-tts" to faIrVoice)
                    add("tts-1" to openAiVoice)
                }.distinct()
            } else {
                buildList {
                    add(cleanModel to enVoice)
                    add("edge-tts" to enVoice)
                    add("tts-1" to openAiVoice)
                }.distinct()
            }
        }

        fun buildSpeechPayload(
            model: String,
            inputText: String,
            voice: String,
            speed: Float = 1.0f
        ): String {
            val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
            return """
                {
                  "model": ${jsonEscape(model)},
                  "input": ${jsonEscape(inputText)},
                  "voice": ${jsonEscape(voice)},
                  "response_format": "wav",
                  "speed": $clampedSpeed
                }
            """.trimIndent()
        }

        internal fun decodeAudioBytesToWav(bytes: ByteArray, contentType: String, outWavFile: File): Result<Float> {
            outWavFile.parentFile?.mkdirs()
            val ext = WavUtils.detectAudioExtension(bytes, contentType)
            val tempFile = File(outWavFile.parentFile, "edge_raw_${System.currentTimeMillis()}.$ext")
            return try {
                tempFile.writeBytes(bytes)
                val decRes = AudioDecoder.decodeFileToMono44100Wav(tempFile, outWavFile)
                if (decRes.isFailure) {
                    if (ext == "wav" && WavUtils.readWavHeader(tempFile) != null) {
                        tempFile.copyTo(outWavFile, overwrite = true)
                    } else {
                        outWavFile.delete()
                        val decMsg = decRes.exceptionOrNull()?.localizedMessage ?: "خطای رمزگشایی"
                        return Result.failure(RuntimeException("خطا در تبدیل فایل صوتی ($ext) به WAV: $decMsg"))
                    }
                }
                val stats = WavUtils.analyzeWavAudio(outWavFile)
                if (stats == null || !stats.isAudible) {
                    outWavFile.delete()
                    return Result.failure(IllegalStateException("فایل صوتی تولیدشده معتبر یا قابل‌شنیدن نبود."))
                }
                val trimmedDur = WavUtils.trimExcessSilence(outWavFile, keepLeadSec = 0.045f, keepTailSec = 0.06f)
                Result.success(trimmedDur.coerceAtLeast(stats.durationSec.coerceAtMost(0.8f)).coerceAtLeast(0.8f))
            } finally {
                tempFile.delete()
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
