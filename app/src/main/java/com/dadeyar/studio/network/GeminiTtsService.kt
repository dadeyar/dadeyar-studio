package com.dadeyar.studio.network

import android.util.Base64
import com.dadeyar.studio.data.VoiceConfig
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
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val ttsModels = listOf(
        "gemini-3.8-flash-tts",
        "gemini-2.5-flash-preview-tts"
    )

    suspend fun synthesizeSpeech(
        apiKey: String,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API گوگل در تنظیمات وارد نشده است."))
        }
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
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
        for (model in ttsModels) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$cleanKey"
            val req = Request.Builder().url(url).post(payload.toRequestBody(jsonMediaType)).build()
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
                        return@withContext Result.success(dur)
                    } else {
                        lastError = "خطای سرویس Gemini TTS (${resp.code})"
                        if (resp.code == 429) delay(1800L) else if (resp.code !in listOf(404, 500, 503)) {
                            return@withContext Result.failure(RuntimeException(lastError))
                        }
                    }
                }
            } catch (e: Exception) {
                lastError = "خطای تولید صوت: ${e.localizedMessage ?: "نامشخص"}"
            }
        }
        Result.failure(RuntimeException(lastError))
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

    private fun jsonEscape(value: String): String =
        "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")
            .replace("\t", "\\t") + "\""

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun buildTtsInputText(text: String, voiceConfig: VoiceConfig): String {
            return "[${voiceConfig.mood.ttsTag}, ${voiceConfig.speed.ttsTag}, Iranian Persian] ${text.trim()}"
        }
    }
}
