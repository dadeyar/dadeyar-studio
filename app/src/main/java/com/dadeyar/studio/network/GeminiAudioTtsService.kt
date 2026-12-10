package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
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

/**
 * Engine 2: Native Google Gemini Audio TTS (`responseModalities: ["AUDIO"]`), supporting
 * `gemini-2.5-flash-preview-tts`, `gemini-2.5-pro-preview-tts`, direct Google AI Studio keys
 * (`X-Upstream-Goog-Api-Key` via `/v1/relay/gemini`), and custom Gemini REST endpoints
 * completely independent from Microsoft `edge-tts`.
 */
class GeminiAudioTtsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(150, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveGeminiAudioChannel(settings)
        if (!canUse(settings)) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور ۲ (Gemini Audio) وارد نشده است."))
        }
        val tmpWav = File.createTempFile("gemini_tts_test_", ".wav")
        try {
            val res = synthesizeSpeech(
                settings = settings,
                text = "سلام، این تست صدای حرفه‌ای ایرانی جمنای است.",
                voiceConfig = VoiceConfig(
                    geminiVoice = settings.defaultGeminiVoice,
                    mood = settings.defaultGeminiMood
                ),
                outWavFile = tmpWav
            )
            val resolvedSample = ApiChannelResolver.resolveGeminiAudioRequest(settings, channel.model)
            val modeTag = if (resolvedSample.usesGatewayRelay) " • رله گیت‌وی" else ""
            res.map { dur -> "موتور ۲ (Gemini Audio • ${settings.defaultGeminiVoice.titleFa}$modeTag) فعال است ✅ (${channel.model} • ${"%.1f".format(dur)}s)" }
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
        val channel = ApiChannelResolver.resolveGeminiAudioChannel(settings)
        if (!canUse(settings)) {
            return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور Gemini Audio وارد نشده است."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val modelCandidates = buildModelCandidates(channel.model)
        val payload = buildGeminiAudioPayload(text, voiceConfig)

        var lastError = "خطا در تولید صدای Gemini Audio."
        for (model in modelCandidates) {
            val resolved = ApiChannelResolver.resolveGeminiAudioRequest(settings, model)
            if (resolved.headers.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("کلید API برای موتور Gemini Audio وارد نشده است."))
            }
            try {
                val snapshot = GatewayRateLimitSupport.executeWithRetry(
                    client = client,
                    buildRequest = {
                        val builder = Request.Builder().url(resolved.url)
                        resolved.headers.forEach { (k, v) -> builder.header(k, v) }
                        builder.post(payload.toRequestBody(jsonMediaType)).build()
                    },
                    max429Retries = 3,
                    maxTransientRetries = 2
                )
                val bodyStr = snapshot.bodyText
                if (snapshot.isSuccessful) {
                    val (mime, b64) = extractAudioInlineData(bodyStr)
                    val rawBytes = Base64.decode(b64, Base64.DEFAULT)
                    outWavFile.parentFile?.mkdirs()
                    if (mime.contains("wav", ignoreCase = true) && rawBytes.size > 44 &&
                        String(rawBytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                        String(rawBytes, 8, 4, Charsets.US_ASCII) == "WAVE"
                    ) {
                        val tmpWav = File(outWavFile.parentFile, "gem_raw_${System.currentTimeMillis()}.wav")
                        try {
                            tmpWav.writeBytes(rawBytes)
                            val decRes = AudioDecoder.decodeFileToMono44100Wav(tmpWav, outWavFile)
                            if (decRes.isFailure) tmpWav.copyTo(outWavFile, overwrite = true)
                        } finally {
                            tmpWav.delete()
                        }
                    } else if (!WavUtils.isLikelyJsonOrTextError(rawBytes) && rawBytes.size >= 128) {
                        val rate = Regex("rate=(\\d+)").find(mime)?.groupValues?.get(1)?.toIntOrNull() ?: 24000
                        val tmpPcmWav = File(outWavFile.parentFile, "gem_pcm_${System.currentTimeMillis()}.wav")
                        try {
                            WavUtils.wrapPcmToWav(rawBytes, tmpPcmWav, sampleRate = rate, channels = 1)
                            val decRes = AudioDecoder.decodeFileToMono44100Wav(tmpPcmWav, outWavFile)
                            if (decRes.isFailure) tmpPcmWav.copyTo(outWavFile, overwrite = true)
                        } finally {
                            tmpPcmWav.delete()
                        }
                    } else {
                        throw IllegalStateException("پاسخ صوتی دریافتی از Gemini Audio معتبر نبود.")
                    }
                    val stats = WavUtils.analyzeWavAudio(outWavFile)
                    if (stats == null || !stats.isAudible) {
                        outWavFile.delete()
                        throw IllegalStateException("فایل صوتی تولیدشده توسط Gemini Audio خالی یا بی‌صدا بود.")
                    }
                    return@withContext Result.success(stats.durationSec.coerceAtLeast(1.0f))
                } else {
                    val detail = AiProviderService.friendlyHttpError(snapshot.code, bodyStr)
                    val poolHint = if (snapshot.code == 503 && !resolved.usesPersonalUpstreamKey) {
                        " (راهنما: در تنظیمات ← موتور ۲ کلید شخصی AIza... وارد کنید یا در پنل ادمین یک اکانت gemini بسازید)"
                    } else {
                        ""
                    }
                    lastError = "خطای سرویس Gemini Audio (${snapshot.code}): $detail$poolHint"
                    if (snapshot.code == 429) {
                        break
                    } else if (snapshot.code !in listOf(400, 404, 500, 502, 503, 504, 524)) {
                        StudioQualityMonitor.reportError(
                            category = QualityReportCategory.SERVICE_UNAVAILABLE,
                            component = "GeminiAudioTtsService($model)",
                            title = "خطای تولید صدای Gemini Audio (${snapshot.code})",
                            causeSummary = lastError
                        )
                        return@withContext Result.failure(RuntimeException(lastError))
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                lastError = "خطای Gemini Audio: ${e.localizedMessage ?: "نامشخص"}"
            }
        }
        Result.failure(RuntimeException(lastError))
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        val DEFAULT_AUDIO_MODELS = listOf(
            "gemini-2.5-flash-preview-tts",
            "gemini-2.5-pro-preview-tts"
        )

        fun canUse(settings: AppSettings): Boolean =
            ApiChannelResolver.resolveGeminiAudioRequest(settings, settings.geminiTtsModelName).headers.isNotEmpty() ||
                ApiChannelResolver.resolveGeminiAudioChannel(settings).apiKey.isNotBlank()

        fun buildModelCandidates(preferredModel: String): List<String> {
            val clean = preferredModel.trim()
            return buildList {
                if (clean.isNotBlank() &&
                    !clean.equals("edge-tts", ignoreCase = true) &&
                    !clean.startsWith("tts-", ignoreCase = true) &&
                    !clean.equals("gemini-3.8-flash-tts", ignoreCase = true)
                ) {
                    add(clean)
                }
                addAll(DEFAULT_AUDIO_MODELS)
            }.distinct()
        }

        fun buildGeminiAudioPayload(text: String, voiceConfig: VoiceConfig): String {
            val directedPrompt = PersianSpeechNormalizer.prepareForGeminiAudio(text, voiceConfig)
            return """
                {
                  "contents": [{"role": "user", "parts": [{"text": ${jsonEscape(directedPrompt)}}]}],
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
        }

        fun extractAudioInlineData(rawResponse: String): Pair<String, String> {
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
            throw IllegalStateException("فایل صوتی در پاسخ Gemini Audio وجود نداشت.")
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
