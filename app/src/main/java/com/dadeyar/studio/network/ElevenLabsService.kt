package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

data class ElevenLabsVoiceInfo(
    val voiceId: String,
    val name: String,
    val category: String = ""
)

/**
 * Commercial Voice Cloning, Multilingual Persian TTS, and Speech-to-Speech (Voice Changer)
 * client for ElevenLabs API (`/v1/voices`, `/v1/voices/add`, `/v1/text-to-speech`, `/v1/speech-to-speech`),
 * supporting direct access or optional Dadeyar Gateway Relay (`/v1/relay/elevenlabs/...`).
 */
class ElevenLabsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveElevenLabsChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API سرویس ElevenLabs هنوز وارد نشده است."))
        }
        val voicesRes = listVoices(settings)
        voicesRes.map { list ->
            "اتصال ElevenLabs برقرار است ✅ (${list.size} صدا در اکانت شما)"
        }
    }

    suspend fun listVoices(settings: AppSettings): Result<List<ElevenLabsVoiceInfo>> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveElevenLabsChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("کلید API سرویس ElevenLabs وارد نشده است."))
        }
        val url = buildEndpoint(settings, "voices")
        val req = buildAuthedRequest(settings, channel.apiKey, url).get().build()
        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        RuntimeException("خطای لیست صداهای ElevenLabs (${resp.code}): ${AiProviderService.friendlyHttpError(resp.code, body)}")
                    )
                }
                Result.success(parseVoicesJson(body))
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای ارتباط با ElevenLabs: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun createInstantVoiceClone(
        settings: AppSettings,
        voiceName: String,
        sampleFiles: List<File>,
        description: String = "Dadeyar Studio Iranian Persian Cloned Voice"
    ): Result<String> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveElevenLabsChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("برای ساخت صدای کلون‌شده، کلید ElevenLabs را در تنظیمات (بخش ۲) وارد کنید."))
        }
        val validFiles = sampleFiles.filter { it.exists() && it.length() > 128 }
        if (validFiles.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("فایل نمونه صدا یافت نشد."))
        }
        val mp = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("name", voiceName.trim().ifBlank { "DadeyarVoice" })
            .addFormDataPart("description", description)
        validFiles.forEach { file ->
            mp.addFormDataPart("files", file.name, file.asRequestBody("audio/wav".toMediaType()))
        }
        val url = buildEndpoint(settings, "voices/add")
        val req = buildAuthedRequest(settings, channel.apiKey, url).post(mp.build()).build()
        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        RuntimeException("خطا در ثبت صدای کلون ElevenLabs (${resp.code}): ${AiProviderService.friendlyHttpError(resp.code, body)}")
                    )
                }
                val voiceId = parseCreatedVoiceId(body)
                    ?: return@withContext Result.failure(IllegalStateException("شناسه صدای کلون‌شده از ElevenLabs دریافت نشد."))
                Result.success(voiceId)
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای ایجاد کلون صدا در ElevenLabs: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun synthesizeTextToSpeech(
        settings: AppSettings,
        voiceId: String,
        text: String,
        speed: Float = 1.0f,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveElevenLabsChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("کلید API سرویس ElevenLabs هنوز در تنظیمات وارد نشده است؛ می‌توانید صدای مرجع را در مخزن نگه دارید یا فعلاً از «گوینده ایرانی فوری (edge-tts)» استفاده کنید.")
            )
        }
        val cleanVoiceId = voiceId.trim()
        if (cleanVoiceId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا صدای مرجع را با ElevenLabs ثبت یا انتخاب کنید."))
        }
        val cleanText = PersianSpeechNormalizer.prepareForEdgeTts(text)
        if (cleanText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن خالی است."))
        }

        val url = buildEndpoint(settings, "text-to-speech/$cleanVoiceId")
        val payload = buildTtsPayload(cleanText, channel.model, speed)
        val req = buildAuthedRequest(settings, channel.apiKey, url)
            .header("Accept", "audio/mpeg")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        executeAudioDownload(req, outWavFile, "ElevenLabs(TTS)")
    }

    suspend fun convertSpeechToSpeech(
        settings: AppSettings,
        voiceId: String,
        sourceWavFile: File,
        outWavFile: File,
        modelId: String = "eleven_multilingual_sts_v2"
    ): Result<Float> = withContext(Dispatchers.IO) {
        val channel = ApiChannelResolver.resolveElevenLabsChannel(settings)
        if (channel.apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("برای تغییر صدای مستقیم (Speech-to-Speech)، کلید ElevenLabs را در تنظیمات وارد کنید.")
            )
        }
        val cleanVoiceId = voiceId.trim()
        if (cleanVoiceId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا یک صدای کلون‌شده ElevenLabs انتخاب کنید."))
        }
        if (!sourceWavFile.exists() || sourceWavFile.length() < 128) {
            return@withContext Result.failure(IllegalArgumentException("فایل صوتی ورودی معتبر نیست."))
        }

        val url = buildEndpoint(settings, "speech-to-speech/$cleanVoiceId")
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("audio", sourceWavFile.name, sourceWavFile.asRequestBody("audio/wav".toMediaType()))
            .addFormDataPart("model_id", modelId)
            .build()
        val req = buildAuthedRequest(settings, channel.apiKey, url)
            .header("Accept", "audio/mpeg")
            .post(body)
            .build()

        executeAudioDownload(req, outWavFile, "ElevenLabs(STS)")
    }

    private fun executeAudioDownload(req: Request, outWavFile: File, componentTag: String): Result<Float> {
        return try {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    val msg = "خطای سرویس ElevenLabs (${resp.code}): ${AiProviderService.friendlyHttpError(resp.code, err)}"
                    StudioQualityMonitor.reportError(
                        category = QualityReportCategory.SERVICE_UNAVAILABLE,
                        component = componentTag,
                        title = "خطای صداگذاری ElevenLabs (${resp.code})",
                        causeSummary = msg
                    )
                    return Result.failure(RuntimeException(msg))
                }
                val bytes = resp.body?.bytes()
                    ?: return Result.failure(IllegalStateException("خروجی صوتی ElevenLabs خالی بود."))
                if (bytes.size < 128 || WavUtils.isLikelyJsonOrTextError(bytes)) {
                    return Result.failure(IllegalStateException("خروجی ElevenLabs معتبر نبود."))
                }
                EdgeTtsService.decodeAudioBytesToWav(bytes, resp.header("Content-Type").orEmpty(), outWavFile)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            StudioQualityMonitor.reportError(
                category = QualityReportCategory.SERVICE_UNAVAILABLE,
                component = componentTag,
                title = "اختلال ارتباط با ElevenLabs",
                throwable = e
            )
            Result.failure(RuntimeException("خطای اتصال به ElevenLabs: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun buildAuthedRequest(settings: AppSettings, apiKey: String, targetUrl: String): Request.Builder {
        val relay = GatewayRelayConfig.fromSettings(settings)
        val b = Request.Builder().url(targetUrl)
        if (settings.elevenLabsUseGatewayRelay && relay.isActive && targetUrl.startsWith(relay.gatewayRoot, ignoreCase = true)) {
            b.header("Authorization", "Bearer ${relay.apiKey}")
            b.header("X-Upstream-Api-Key", apiKey.trim())
            b.header("xi-api-key", apiKey.trim())
        } else {
            b.header("xi-api-key", apiKey.trim())
        }
        return b
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun isConfigured(settings: AppSettings): Boolean =
            settings.elevenLabsApiKey.trim().isNotBlank()

        fun buildEndpoint(settings: AppSettings, pathAndQuery: String): String {
            val rawBase = settings.elevenLabsBaseUrl.trim().ifBlank { ApiChannelResolver.DEFAULT_ELEVENLABS_BASE }.trimEnd('/')
            val v1Base = if (rawBase.endsWith("/v1", ignoreCase = true)) rawBase else "$rawBase/v1"
            val subPath = pathAndQuery.trim().trimStart('/').let { p ->
                if (p.startsWith("v1/", ignoreCase = true)) p.drop(3) else p
            }
            val relay = GatewayRelayConfig.fromSettings(settings)
            return if (settings.elevenLabsUseGatewayRelay && relay.isActive) {
                relay.elevenLabsUrl(v1Base, "v1/$subPath")
            } else {
                "$v1Base/$subPath"
            }
        }

        fun buildTtsPayload(text: String, modelId: String, speed: Float): String {
            val safeSpeed = speed.coerceIn(0.7f, 1.2f)
            return """
                {
                  "text": ${jsonEscape(text)},
                  "model_id": ${jsonEscape(modelId.ifBlank { "eleven_multilingual_v2" })},
                  "voice_settings": {
                    "stability": 0.48,
                    "similarity_boost": 0.80,
                    "style": 0.25,
                    "use_speaker_boost": true,
                    "speed": $safeSpeed
                  }
                }
            """.trimIndent()
        }

        fun parseVoicesJson(raw: String): List<ElevenLabsVoiceInfo> {
            val root = json.parseToJsonElement(raw).jsonObject
            val arr = root["voices"]?.jsonArray ?: return emptyList()
            return arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["voice_id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: id
                val cat = obj["category"]?.jsonPrimitive?.contentOrNull.orEmpty()
                ElevenLabsVoiceInfo(voiceId = id, name = name, category = cat)
            }
        }

        fun parseCreatedVoiceId(raw: String): String? =
            runCatching {
                json.parseToJsonElement(raw).jsonObject["voice_id"]?.jsonPrimitive?.contentOrNull
            }.getOrNull()

        private fun jsonEscape(value: String): String =
            "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t") + "\""
    }
}
