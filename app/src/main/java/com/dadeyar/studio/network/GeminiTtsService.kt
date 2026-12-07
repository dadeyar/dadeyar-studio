package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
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
                            String(rawBytes, 0, 4, Charsets.US_ASCII) == "RIFF"
                        ) {
                            outWavFile.writeBytes(rawBytes)
                        } else {
                            val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
                            WavUtils.wrapPcmToWav(rawBytes, outWavFile, sampleRate = rate, channels = 1)
                        }
                        val dur = WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(1.5f)
                        return Result.success(dur)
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
        val ttsModel = settings.aiTtsModelName.trim().ifBlank { "tts-1" }
        val endpoint = AiProviderService.buildOpenAiSpeechEndpoint(baseUrl)
        val openAiVoice = mapToOpenAiVoice(voiceConfig.geminiVoice)
        val payload = buildOpenAiSpeechPayload(
            model = ttsModel,
            inputText = text.trim(),
            voice = openAiVoice,
            speed = voiceConfig.speed.multiplier
        )

        var lastErrorMsg = "خطای تولید صوت /v1/audio/speech"
        for (attempt in 0..1) {
            val req = Request.Builder()
                .url(endpoint)
                .header("Authorization", "Bearer $cleanKey")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            try {
                var shouldRetry429 = false
                val res = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errBody = resp.body?.string().orEmpty()
                        if (resp.code == 429 && attempt == 0) {
                            shouldRetry429 = true
                            return@use null
                        }
                        val friendly = AiProviderService.friendlyHttpError(resp.code, errBody)
                        lastErrorMsg = "خطای سرویس تولید صوت (${resp.code}): $friendly"
                        com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                            category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                            component = "GeminiTtsService(OpenAI:$ttsModel)",
                            title = "خطای تولید صوت /v1/audio/speech (${resp.code})",
                            causeSummary = lastErrorMsg
                        )
                        return@use Result.failure<Float>(RuntimeException(lastErrorMsg))
                    }
                    val bytes = resp.body?.bytes()
                        ?: return@use Result.failure<Float>(IllegalStateException("فایل صوتی خروجی خالی بود."))
                    outWavFile.parentFile?.mkdirs()
                    if (bytes.size > 44 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") {
                        outWavFile.writeBytes(bytes)
                    } else {
                        val tempFile = File(outWavFile.parentFile, "tts_raw_${System.currentTimeMillis()}.tmp")
                        try {
                            tempFile.writeBytes(bytes)
                            val decRes = AudioDecoder.decodeFileToMono44100Wav(tempFile, outWavFile)
                            if (decRes.isFailure) {
                                tempFile.copyTo(outWavFile, overwrite = true)
                            }
                        } finally {
                            tempFile.delete()
                        }
                    }
                    val dur = WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(1.5f)
                    Result.success(dur)
                }
                if (shouldRetry429) {
                    delay(3000L)
                    continue
                }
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

        fun buildTtsInputText(text: String, voiceConfig: VoiceConfig): String {
            return "[${voiceConfig.mood.ttsTag}, ${voiceConfig.speed.ttsTag}, Iranian Persian] ${text.trim()}"
        }

        fun mapToOpenAiVoice(geminiVoice: GeminiVoice): String = when (geminiVoice) {
            GeminiVoice.DESPINA -> "nova"
            GeminiVoice.AOEDE -> "shimmer"
            GeminiVoice.KORE -> "alloy"
            GeminiVoice.PUCK -> "echo"
            GeminiVoice.CHARON -> "onyx"
            GeminiVoice.ORION -> "fable"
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
