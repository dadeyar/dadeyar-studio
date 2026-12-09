package com.dadeyar.studio.network

import com.dadeyar.studio.data.VoiceStudioVoice
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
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

class VoiceStudioService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun checkHealth(baseUrl: String, apiKey: String = ""): Result<String> = withContext(Dispatchers.IO) {
        val base = normalizeUrl(baseUrl) ?: return@withContext Result.failure(
            IllegalArgumentException("آدرس سرور VoiceStudio معتبر نیست.")
        )
        val req = Request.Builder()
            .url("$base/health")
            .applyAuth(apiKey)
            .get()
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success("سرور VoiceStudio متصل است ✅")
                } else {
                    Result.failure(RuntimeException("پاسخ ناموفق سرور (${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("عدم دسترسی به VoiceStudio در $base: ${e.localizedMessage ?: "سرور روشن نیست"}"))
        }
    }

    suspend fun listVoices(baseUrl: String, apiKey: String = ""): Result<List<VoiceStudioVoice>> =
        withContext(Dispatchers.IO) {
            val base = normalizeUrl(baseUrl) ?: return@withContext Result.failure(
                IllegalArgumentException("آدرس سرور نامعتبر است.")
            )
            val req = Request.Builder()
                .url("$base/v1/audio/voices")
                .applyAuth(apiKey)
                .get()
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        Result.success(parseVoicesJson(body))
                    } else {
                        Result.failure(RuntimeException("خطا در دریافت لیست صداها (${resp.code})"))
                    }
                }
            } catch (e: Exception) {
                Result.failure(RuntimeException("خطای ارتباط با VoiceStudio: ${e.localizedMessage ?: "نامشخص"}"))
            }
        }

    suspend fun uploadVoice(
        baseUrl: String,
        apiKey: String = "",
        name: String,
        sampleFile: File
    ): Result<VoiceStudioVoice> = withContext(Dispatchers.IO) {
        val base = normalizeUrl(baseUrl) ?: return@withContext Result.failure(
            IllegalArgumentException("آدرس سرور نامعتبر است.")
        )
        if (!sampleFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("فایل نمونه صدا یافت نشد."))
        }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("name", name)
            .addFormDataPart("language", "fa")
            .addFormDataPart("file", sampleFile.name, sampleFile.asRequestBody("audio/wav".toMediaType()))
            .build()
        val req = Request.Builder()
            .url("$base/v1/audio/voices")
            .applyAuth(apiKey)
            .post(body)
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                val respStr = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Result.success(parseSingleVoice(respStr, name))
                } else {
                    Result.failure(RuntimeException("ثبت نمونه صدا در VoiceStudio ناموفق بود (${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای ارسال نمونه صدا: ${e.localizedMessage ?: "نامشخص"}"))
        }
    }

    suspend fun synthesize(
        baseUrl: String,
        apiKey: String = "",
        voiceId: String,
        text: String,
        speed: Float,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val base = normalizeUrl(baseUrl) ?: return@withContext Result.failure(
            IllegalArgumentException("آدرس سرور VoiceStudio نامعتبر است.")
        )
        if (voiceId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا یک صدای کلون‌شده از VoiceStudio انتخاب کنید."))
        }
        val escapedText = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
        val escapedVoice = voiceId.replace("\\", "\\\\").replace("\"", "\\\"")
        val payload = """
            {
              "model": "omnivoice",
              "input": "$escapedText",
              "voice": "$escapedVoice",
              "response_format": "wav",
              "speed": $speed
            }
        """.trimIndent()

        val req = Request.Builder()
            .url("$base/v1/audio/speech")
            .applyAuth(apiKey)
            .post(payload.toRequestBody(jsonMediaType))
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای تولید صدا در VoiceStudio (${resp.code})"))
                }
                val bytes = resp.body?.bytes()
                if (bytes == null || bytes.size < 128) {
                    return@withContext Result.failure(RuntimeException("فایل صوتی از سرور دریافت نشد."))
                }
                if (WavUtils.isLikelyJsonOrTextError(bytes)) {
                    return@withContext Result.failure(RuntimeException("پاسخ خطای متنی از سرور VoiceStudio دریافت شد."))
                }
                outWavFile.parentFile?.mkdirs()
                val ext = WavUtils.detectAudioExtension(bytes, resp.header("Content-Type").orEmpty())
                val tempFile = File(outWavFile.parentFile, "vs_raw_${System.currentTimeMillis()}.$ext")
                try {
                    tempFile.writeBytes(bytes)
                    val decRes = AudioDecoder.decodeFileToMono44100Wav(tempFile, outWavFile)
                    if (decRes.isFailure) {
                        if (WavUtils.readWavHeader(tempFile) != null) {
                            tempFile.copyTo(outWavFile, overwrite = true)
                        } else {
                            outWavFile.delete()
                            return@withContext Result.failure(
                                RuntimeException("فایل صوتی VoiceStudio قابل رمزگشایی نبود ($ext).")
                            )
                        }
                    }
                } finally {
                    tempFile.delete()
                }
                val stats = WavUtils.analyzeWavAudio(outWavFile)
                if (stats == null || !stats.isAudible) {
                    outWavFile.delete()
                    return@withContext Result.failure(RuntimeException("فایل صوتی خروجی VoiceStudio خالی یا بی‌صدا بود."))
                }
                Result.success(stats.durationSec.coerceAtLeast(1.0f))
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای ارتباط با VoiceStudio: ${e.localizedMessage ?: "نامشخص"}"))
        }
    }

    private fun Request.Builder.applyAuth(apiKey: String): Request.Builder {
        if (apiKey.isNotBlank()) {
            addHeader("Authorization", "Bearer ${apiKey.trim()}")
        }
        return this
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun normalizeUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.length > 10) withScheme else null
        }

        fun parseVoicesJson(rawBody: String): List<VoiceStudioVoice> {
            val element: JsonElement = json.parseToJsonElement(rawBody)
            val arr: JsonArray = when {
                element is JsonArray -> element
                element.jsonObject["voices"] is JsonArray -> element.jsonObject["voices"]!!.jsonArray
                element.jsonObject["data"] is JsonArray -> element.jsonObject["data"]!!.jsonArray
                else -> JsonArray(emptyList())
            }
            return arr.mapNotNull { item ->
                val obj = item.jsonObject
                val id = obj["id"]?.jsonPrimitive?.content
                    ?: obj["voice_id"]?.jsonPrimitive?.content
                    ?: obj["name"]?.jsonPrimitive?.content
                    ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.content ?: id
                val lang = obj["language"]?.jsonPrimitive?.content ?: "fa"
                VoiceStudioVoice(id = id, name = name, language = lang)
            }
        }

        private fun parseSingleVoice(rawBody: String, fallbackName: String): VoiceStudioVoice {
            return try {
                val obj = json.parseToJsonElement(rawBody).jsonObject
                val id = obj["id"]?.jsonPrimitive?.content
                    ?: obj["voice_id"]?.jsonPrimitive?.content
                    ?: fallbackName
                val name = obj["name"]?.jsonPrimitive?.content ?: fallbackName
                VoiceStudioVoice(id = id, name = name)
            } catch (_: Exception) {
                VoiceStudioVoice(id = fallbackName, name = fallbackName)
            }
        }
    }
}
