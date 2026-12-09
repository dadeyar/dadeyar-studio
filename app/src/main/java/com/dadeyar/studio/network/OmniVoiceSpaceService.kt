package com.dadeyar.studio.network

import com.dadeyar.studio.engine.AudioDecoder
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

class OmniVoiceSpaceService(
    private val resolver: HuggingFaceSpaceResolver = HuggingFaceSpaceResolver()
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(310, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun cloneAndSynthesize(
        spaceBaseUrl: String,
        targetText: String,
        refAudioFile: File,
        refText: String,
        speed: Float,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null,
        language: String = "Auto"
    ): Result<Float> = withContext(Dispatchers.IO) {
        val normalized = normalizeSpaceUrl(spaceBaseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("آدرس سرویس OmniVoice معتبر نیست."))
        val base = relayConfig?.rewriteHfSpaceUrl(normalized) ?: normalized
        if (!refAudioFile.exists() || refAudioFile.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا یک نمونه صدای کوتاه (۳ تا ۱۰ ثانیه) ضبط یا انتخاب کنید."))
        }
        if (targetText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن خالی است."))
        }

        try {
            val uploadedPath = uploadReferenceAudio(base, refAudioFile, relayConfig)
            val dataArrayJson = """
                [
                  ${jsonEscape(targetText)},
                  ${jsonEscape(language.ifBlank { "Auto" })},
                  {"path": ${jsonEscape(uploadedPath)}, "orig_name": "ref.wav", "meta": {"_type": "gradio.FileData"}},
                  ${jsonEscape(refText.trim())},
                  "",
                  32,
                  2.0,
                  true,
                  ${speed.coerceIn(0.75f, 1.35f)},
                  null,
                  true,
                  true
                ]
            """.trimIndent()

            val parsed = resolver.invokeGradioEndpoint(
                httpClient = client,
                baseUrl = base,
                apiName = "_clone_fn",
                dataJsonArray = dataArrayJson,
                relayConfig = relayConfig
            )
            if (parsed.errorMessage != null) {
                throw IllegalStateException(parsed.errorMessage)
            }
            val rawAudioUrl = parsed.mediaUrl
                ?: throw IllegalStateException("فایل صوتی کلون‌شده در پاسخ یافت نشد.")
            val audioUrl = relayConfig?.rewriteHfSpaceUrl(rawAudioUrl) ?: rawAudioUrl

            val dlReqBuilder = Request.Builder().url(audioUrl).get()
            relayConfig?.applyAuthIfNeeded(dlReqBuilder, audioUrl)
            val dlReq = dlReqBuilder.build()
            val bytesAndCt = client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای دانلود فایل صوتی کلون‌شده (${resp.code})")
                }
                val bytes = resp.body?.bytes() ?: throw IllegalStateException("فایل صوتی خالی بود.")
                bytes to resp.header("Content-Type").orEmpty()
            }
            val rawBytes = bytesAndCt.first
            val contentType = bytesAndCt.second
            if (rawBytes.size < 128 || WavUtils.isLikelyJsonOrTextError(rawBytes)) {
                throw IllegalStateException("فایل صوتی کلون‌شده معتبر نبود یا خطای متنی دریافت شد.")
            }
            val ext = WavUtils.detectAudioExtension(rawBytes, contentType)
            val tempDl = File(outWavFile.parentFile ?: refAudioFile.parentFile, "omnivoice_dl_${System.currentTimeMillis()}.$ext")
            try {
                tempDl.writeBytes(rawBytes)
                outWavFile.parentFile?.mkdirs()
                val decodeRes = AudioDecoder.decodeFileToMono44100Wav(tempDl, outWavFile)
                if (decodeRes.isFailure) {
                    if (WavUtils.readWavHeader(tempDl) != null) {
                        tempDl.copyTo(outWavFile, overwrite = true)
                    } else {
                        outWavFile.delete()
                        throw RuntimeException("خطا در تبدیل خروجی صوتی کلون‌شده ($ext): ${decodeRes.exceptionOrNull()?.localizedMessage ?: "نامشخص"}")
                    }
                }
                val stats = WavUtils.analyzeWavAudio(outWavFile)
                if (stats == null || !stats.isAudible) {
                    outWavFile.delete()
                    throw IllegalStateException("فایل صوتی کلون‌شده خالی یا بی‌صدا بود.")
                }
                Result.success(stats.durationSec.coerceAtLeast(1.0f))
            } finally {
                tempDl.delete()
            }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                    component = "OmniVoiceSpaceService",
                    title = "عدم موفقیت سرویس کلون صدای OmniVoice",
                    throwable = e,
                    causeSummary = "آدرس سرویس در دسترس نیست یا صف HuggingFace شلوغ است: ${e.localizedMessage ?: "نامشخص"}"
                )
            }
            val vpnHint = if (relayConfig?.isActive != true) {
                " (در صورت نداشتن VPN، گزینه «رله بدون فیلترشکن» را در تنظیمات فعال کنید)"
            } else {
                ""
            }
            Result.failure(RuntimeException("خطای کلون رایگان OmniVoice: ${e.localizedMessage ?: "نامشخص"}$vpnHint", e))
        }
    }

    private fun uploadReferenceAudio(
        baseUrl: String,
        wavFile: File,
        relayConfig: GatewayRelayConfig?
    ): String {
        val uploadUrl = "$baseUrl/gradio_api/upload"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("files", wavFile.name, wavFile.asRequestBody("audio/wav".toMediaType()))
            .build()
        val reqBuilder = Request.Builder()
            .url(uploadUrl)
            .post(body)
        relayConfig?.applyAuthIfNeeded(reqBuilder, uploadUrl)
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val respStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw RuntimeException("آپلود نمونه صدا ناموفق بود (${resp.code})")
            }
            val arr = json.parseToJsonElement(respStr).jsonArray
            return arr[0].jsonPrimitive.content
        }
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

        fun normalizeSpaceUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        }

        fun parseSseCompleteAudioUrl(sseBody: String, baseUrl: String): String? =
            GradioSseParser.parseGradioSse(sseBody, baseUrl).mediaUrl
    }
}
