package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.concurrent.TimeUnit

class GeminiTtsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val defaultGeminiTtsModels = listOf(
        "gemini-2.5-flash-preview-tts",
        "gemini-3.8-flash-tts"
    )

    suspend fun synthesizeSpeech(
        apiKey: String,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> = synthesizeSpeech(
        settings = AppSettings(aiApiKey = apiKey),
        text = text,
        voiceConfig = voiceConfig,
        outWavFile = outWavFile
    )

    suspend fun synthesizeSpeech(
        settings: AppSettings,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveAudioChannel(settings)
        val cleanKey = channel.apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API صوت/اصلی در تنظیمات وارد نشده است."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val effectiveBase = channel.baseUrl.ifBlank { settings.aiCustomBaseUrl }
        val useOpenAiSpeech = when (settings.aiTtsMode) {
            AiTtsMode.OPENAI_SPEECH -> true
            AiTtsMode.GEMINI_TTS -> false
            AiTtsMode.AUTO -> settings.aiProviderType == AiProviderType.OPENAI_COMPATIBLE || channel.isSeparate
        }

        if (useOpenAiSpeech) {
            synthesizeViaOpenAiSpeech(settings, effectiveBase, cleanKey, text, voiceConfig, outWavFile)
        } else {
            synthesizeViaGeminiRest(settings, effectiveBase, cleanKey, text, voiceConfig, outWavFile)
        }
    }

    private suspend fun synthesizeViaGeminiRest(
        settings: AppSettings,
        baseUrl: String,
        cleanKey: String,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> {
        val customModel = settings.aiTtsModelName.trim()
        val modelCandidates = if (customModel.isNotBlank() && !customModel.startsWith("tts-", ignoreCase = true)) {
            (listOf(customModel) + defaultGeminiTtsModels).distinct()
        } else {
            defaultGeminiTtsModels
        }

        val spokenPrompt = buildTtsInputText(text, voiceConfig)
        val payload = """
            {
              "contents": [{"role": "user", "parts": [{"text": ${jsonEscape(spokenPrompt)}}]}],
              "generationConfig": {
                "responseModalities": ["AUDIO"],
                "speechConfig": {
                  "voiceConfig": {
                    "prebuiltVoiceConfig": {
                      "voiceName": "${voiceConfig.geminiVoice.apiName}"
                    }
                  }
                }
              }
            }
        """.trimIndent()

        var lastError = "خطا در تولید صدای جمنای."
        for (model in modelCandidates) {
            val url = AiProviderService.buildGeminiEndpoint(model, cleanKey, baseUrl)
            val req = Request.Builder()
                .url(url)
                .header("x-goog-api-key", cleanKey)
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val (mime, b64) = extractAudioInlineData(bodyStr)
                        val rawBytes = Base64.decode(b64, Base64.DEFAULT)
                        outWavFile.parentFile?.mkdirs()
                        if (mime.contains("wav", ignoreCase = true) && rawBytes.size > 44 &&
                            String(rawBytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                            String(rawBytes, 8, 4, Charsets.US_ASCII) == "WAVE"
                        ) {
                            outWavFile.writeBytes(rawBytes)
                        } else if (!WavUtils.isLikelyJsonOrTextError(rawBytes) && rawBytes.size >= 128) {
                            val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
                            WavUtils.wrapPcmToWav(rawBytes, outWavFile, sampleRate = rate, channels = 1)
                        } else {
                            throw IllegalStateException("پاسخ صوتی دریافتی از جمنای معتبر نبود.")
                        }
                        val stats = WavUtils.analyzeWavAudio(outWavFile)
                        if (stats == null || !stats.isAudible) {
                            outWavFile.delete()
                            throw IllegalStateException("فایل صوتی تولیدشده توسط جمنای خالی یا بی‌صدا بود.")
                        }
                        return Result.success(stats.durationSec.coerceAtLeast(1.0f))
                    } else {
                        lastError = "خطای سرویس Gemini TTS (${resp.code})"
                        if (resp.code == 429) delay(1800L) else if (resp.code !in listOf(404, 500, 503)) {
                            com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                                category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                                component = "GeminiTtsService($model)",
                                title = "خطای تولید صدای جمنای (${resp.code})",
                                causeSummary = lastError
                            )
                            return Result.failure(RuntimeException(lastError))
                        }
                    }
                }
            } catch (e: Exception) {
                lastError = "خطای تولید صوت: ${e.localizedMessage ?: "نامشخص"}"
            }
        }
        com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
            category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
            component = "GeminiTtsService(Gemini)",
            title = "عدم موفقیت تولید صدای جمنای",
            causeSummary = lastError
        )
        return Result.failure(RuntimeException(lastError))
    }

    private suspend fun synthesizeViaOpenAiSpeech(
        settings: AppSettings,
        baseUrl: String,
        cleanKey: String,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> {
        val candidates = buildOpenAiSpeechCandidates(
            customModel = settings.aiTtsModelName,
            text = text,
            geminiVoice = voiceConfig.geminiVoice
        )
        val endpoint = AiProviderService.buildOpenAiSpeechEndpoint(baseUrl)

        var lastErrorMsg = "خطای تولید صوت /v1/audio/speech"
        var lastErrorCode = 0
        for ((ttsModel, targetVoice) in candidates) {
            val payload = buildOpenAiSpeechPayload(
                model = ttsModel,
                inputText = text.trim(),
                voice = targetVoice,
                speed = voiceConfig.speed.multiplier
            )
            for (attempt in 0..1) {
                val req = Request.Builder()
                    .url(endpoint)
                    .header("Authorization", "Bearer $cleanKey")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()

                try {
                    var shouldRetry429 = false
                    var shouldTryNextModel = false
                    val res: Result<Float>? = client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val errBody = resp.body?.string().orEmpty()
                            if (resp.code == 429 && attempt == 0) {
                                shouldRetry429 = true
                                return@use null
                            }
                            lastErrorCode = resp.code
                            val friendly = AiProviderService.friendlyHttpError(resp.code, errBody)
                            lastErrorMsg = "خطای سرویس تولید صوت (${resp.code}): $friendly"
                            if (resp.code in listOf(400, 404, 422, 500, 502, 503, 504)) {
                                shouldTryNextModel = true
                                return@use null
                            }
                            com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                                category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                                component = "GeminiTtsService(OpenAI:$ttsModel)",
                                title = "خطای تولید صوت /v1/audio/speech (${resp.code})",
                                causeSummary = lastErrorMsg
                            )
                            return@use Result.failure<Float>(RuntimeException(lastErrorMsg))
                        }

                        val contentType = resp.header("Content-Type").orEmpty()
                        val bytes = resp.body?.bytes()
                        if (bytes == null || bytes.size < 128) {
                            lastErrorMsg = "فایل صوتی خروجی خالی بود."
                            shouldTryNextModel = true
                            return@use null
                        }
                        if (WavUtils.isLikelyJsonOrTextError(bytes)) {
                            val errText = String(bytes, Charsets.UTF_8).take(400)
                            lastErrorMsg = "پاسخ متنی/خطا از سرویس صدا: ${AiProviderService.friendlyHttpError(resp.code, errText)}"
                            shouldTryNextModel = true
                            return@use null
                        }

                        outWavFile.parentFile?.mkdirs()
                        val ext = WavUtils.detectAudioExtension(bytes, contentType)
                        if (ext == "wav") {
                            val tmpWav = File(outWavFile.parentFile, "tts_raw_${System.currentTimeMillis()}.wav")
                            try {
                                tmpWav.writeBytes(bytes)
                                val decRes = AudioDecoder.decodeFileToMono44100Wav(tmpWav, outWavFile)
                                if (decRes.isFailure) {
                                    // Already verified RIFF/WAVE header via detectAudioExtension
                                    tmpWav.copyTo(outWavFile, overwrite = true)
                                }
                            } finally {
                                tmpWav.delete()
                            }
                        } else {
                            val tempFile = File(outWavFile.parentFile, "tts_raw_${System.currentTimeMillis()}.$ext")
                            try {
                                tempFile.writeBytes(bytes)
                                val decRes = AudioDecoder.decodeFileToMono44100Wav(tempFile, outWavFile)
                                if (decRes.isFailure) {
                                    outWavFile.delete()
                                    val decMsg = decRes.exceptionOrNull()?.localizedMessage ?: "خطای رمزگشایی"
                                    return@use Result.failure<Float>(
                                        RuntimeException("خطا در تبدیل فایل صوتی دریافتی ($ext) به WAV: $decMsg")
                                    )
                                }
                            } finally {
                                tempFile.delete()
                            }
                        }

                        val stats = WavUtils.analyzeWavAudio(outWavFile)
                        if (stats == null || !stats.isAudible) {
                            outWavFile.delete()
                            return@use Result.failure<Float>(
                                IllegalStateException("فایل صوتی تولیدشده معتبر یا قابل‌شنیدن نبود.")
                            )
                        }
                        Result.success(stats.durationSec.coerceAtLeast(1.0f))
                    }
                    if (shouldRetry429) {
                        delay(3000L)
                        continue
                    }
                    if (shouldTryNextModel) break
                    if (res != null) return res
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                        category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                        component = "GeminiTtsService(OpenAI:$ttsModel)",
                        title = "اختلال اتصال به سرویس /v1/audio/speech",
                        throwable = e
                    )
                    return Result.failure(RuntimeException("خطای تولید صوت OpenAI/Gateway: ${e.localizedMessage ?: "نامشخص"}", e))
                }
            }
        }
        com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
            category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
            component = "GeminiTtsService(OpenAI)",
            title = "خطای تولید صوت /v1/audio/speech (${if (lastErrorCode > 0) lastErrorCode else "ERR"})",
            causeSummary = lastErrorMsg
        )
        return Result.failure(RuntimeException(lastErrorMsg))
    }

    private fun extractAudioInlineData(rawResponse: String): Pair<String, String> {
        val root = json.parseToJsonElement(rawResponse).jsonObject
        val candidates = root["candidates"]?.jsonArray ?: throw IllegalStateException("پاسخ صوتی دریافت نشد.")
        val parts = candidates[0].jsonObject["content"]?.jsonObject?.get("parts")?.jsonArray
            ?: throw IllegalStateException("داده صوتی خالی است.")
        for (p in parts) {
            val inline = p.jsonObject["inlineData"]?.jsonObject ?: continue
            val mime = inline["mimeType"]?.jsonPrimitive?.content ?: "audio/L16;rate=24000"
            val data = inline["data"]?.jsonPrimitive?.content ?: continue
            return mime to data
        }
        throw IllegalStateException("فایل صوتی در پاسخ وجود نداشت.")
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun canUseOnlineTts(settings: AppSettings): Boolean =
            ApiChannelResolver.resolveAudioChannel(settings).apiKey.trim().isNotBlank()

        fun buildTtsInputText(text: String, voiceConfig: VoiceConfig): String {
            return if (WavUtils.containsPersianOrArabic(text)) {
                "[native Iranian Tehrani Persian fa-IR accent, ${voiceConfig.mood.ttsTag}, ${voiceConfig.speed.ttsTag}] ${text.trim()}"
            } else {
                "[${voiceConfig.mood.ttsTag}, ${voiceConfig.speed.ttsTag}] ${text.trim()}"
            }
        }

        fun mapToOpenAiVoice(geminiVoice: GeminiVoice): String = when (geminiVoice) {
            GeminiVoice.DESPINA -> "nova"
            GeminiVoice.AOEDE -> "shimmer"
            GeminiVoice.KORE -> "alloy"
            GeminiVoice.PUCK -> "echo"
            GeminiVoice.CHARON -> "onyx"
            GeminiVoice.ORION -> "fable"
        }

        fun mapToIranianEdgeVoice(geminiVoice: GeminiVoice): String = when (geminiVoice.gender) {
            VoiceGender.FEMALE -> "fa-IR-DilaraNeural"
            VoiceGender.MALE -> "fa-IR-FaridNeural"
        }

        fun buildOpenAiSpeechCandidates(
            customModel: String,
            text: String,
            geminiVoice: GeminiVoice
        ): List<Pair<String, String>> {
            val cleanCustom = customModel.trim()
            val openAiVoice = mapToOpenAiVoice(geminiVoice)
            return if (WavUtils.containsPersianOrArabic(text)) {
                val faIrVoice = mapToIranianEdgeVoice(geminiVoice)
                buildList {
                    if (cleanCustom.isNotBlank()) {
                        add(cleanCustom to faIrVoice)
                        add(cleanCustom to openAiVoice)
                    }
                    add("edge-tts" to faIrVoice)
                    add("tts-1" to faIrVoice)
                    add("edge-tts" to openAiVoice)
                    add("tts-1" to openAiVoice)
                }.distinct()
            } else {
                buildList {
                    if (cleanCustom.isNotBlank()) add(cleanCustom to openAiVoice)
                    add("tts-1" to openAiVoice)
                    add("edge-tts" to openAiVoice)
                }.distinct()
            }
        }

        fun buildOpenAiSpeechPayload(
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

        private fun jsonEscape(value: String): String =
            "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t") + "\""
    }
}
