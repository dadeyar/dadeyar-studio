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

    private val uploadClient = client.newBuilder()
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun cloneAndSynthesize(
        spaceBaseUrl: String,
        targetText: String,
        refAudioFile: File,
        refText: String,
        speed: Float,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null,
        language: String = "Auto",
        colabServerUrl: String = "",
        colabUseRelay: Boolean = false,
        reportToQualityMonitor: Boolean = true
    ): Result<Float> = withContext(Dispatchers.IO) {
        if (!refAudioFile.exists() || refAudioFile.length() < 100) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا یک نمونه صدای کوتاه (۳ تا ۱۰ ثانیه) ضبط یا انتخاب کنید."))
        }
        if (targetText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن خالی است."))
        }

        val cleanColab = colabServerUrl.trim().trimEnd('/')
        if (cleanColab.isNotBlank()) {
            val colabRes = cloneViaColabServer(
                colabBaseUrl = cleanColab,
                targetText = targetText,
                refAudioFile = refAudioFile,
                refText = refText,
                speed = speed,
                outWavFile = outWavFile,
                relayConfig = if (colabUseRelay) relayConfig else null
            )
            if (colabRes.isSuccess) return@withContext colabRes
        }

        val normalized = normalizeSpaceUrl(spaceBaseUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("آدرس سرویس OmniVoice معتبر نیست."))
        val effectiveLang = resolveEffectiveLanguage(language, targetText)
        val candidateSpaces = (listOf(normalized) + DEFAULT_MIRROR_SPACES).distinct()

        var lastException: Exception? = null
        for (candidateSpace in candidateSpaces) {
            val base = relayConfig?.rewriteHfSpaceUrl(candidateSpace) ?: candidateSpace
            try {
                val uploadedPath = uploadReferenceAudio(base, refAudioFile, relayConfig)
                val dataArrayJson = """
                    [
                      ${jsonEscape(targetText)},
                      ${jsonEscape(effectiveLang)},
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
                        val errTxt = resp.body?.string().orEmpty()
                        throw RuntimeException(
                            HuggingFaceSpaceResolver.sanitizeHttpErrorBody(resp.code, errTxt, "خطای دانلود فایل صوتی کلون‌شده")
                        )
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
                    return@withContext Result.success(stats.durationSec.coerceAtLeast(1.0f))
                } finally {
                    tempDl.delete()
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                lastException = e
            }
        }

        val finalError = lastException ?: IllegalStateException("سرویس کلون صدای OmniVoice پاسخ نداد.")
        if (reportToQualityMonitor && !isZeroGpuQuotaError(finalError.localizedMessage)) {
            com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                category = com.dadeyar.studio.quality.QualityReportCategory.SERVICE_UNAVAILABLE,
                component = "OmniVoiceSpaceService",
                title = "عدم موفقیت سرویس کلون صدای OmniVoice",
                throwable = finalError,
                causeSummary = "آدرس سرویس در دسترس نیست یا صف HuggingFace شلوغ است: ${finalError.localizedMessage ?: "نامشخص"}"
            )
        }
        val vpnHint = if (relayConfig?.isActive != true) {
            " (در صورت نداشتن VPN، گزینه «رله بدون فیلترشکن» را در تنظیمات فعال کنید)"
        } else {
            ""
        }
        Result.failure(RuntimeException("خطای کلون رایگان OmniVoice: ${finalError.localizedMessage ?: "نامشخص"}$vpnHint", finalError))
    }

    private fun cloneViaColabServer(
        colabBaseUrl: String,
        targetText: String,
        refAudioFile: File,
        refText: String,
        speed: Float,
        outWavFile: File,
        relayConfig: GatewayRelayConfig?
    ): Result<Float> {
        val endpoint = "$colabBaseUrl/api/voice-clone"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("text", targetText.trim())
            .addFormDataPart("ref_text", refText.trim())
            .addFormDataPart("speed", speed.coerceIn(0.75f, 1.35f).toString())
            .addFormDataPart("ref_audio", refAudioFile.name, refAudioFile.asRequestBody("audio/wav".toMediaType()))
            .build()
        val reqBuilder = Request.Builder().url(endpoint).post(body)
        relayConfig?.applyAuthIfNeeded(reqBuilder, endpoint)
        return try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty().take(180)
                    return Result.failure(RuntimeException("خطای Colab Voice Clone (${resp.code}): $err"))
                }
                val bytes = resp.body?.bytes()
                    ?: return Result.failure(IllegalStateException("خروجی صوتی Colab خالی بود."))
                if (bytes.size < 128 || WavUtils.isLikelyJsonOrTextError(bytes)) {
                    return Result.failure(IllegalStateException("خروجی Colab معتبر نبود."))
                }
                val ext = WavUtils.detectAudioExtension(bytes, resp.header("Content-Type").orEmpty())
                val tempDl = File(outWavFile.parentFile ?: refAudioFile.parentFile, "colab_vc_${System.currentTimeMillis()}.$ext")
                try {
                    tempDl.writeBytes(bytes)
                    outWavFile.parentFile?.mkdirs()
                    val decRes = AudioDecoder.decodeFileToMono44100Wav(tempDl, outWavFile)
                    if (decRes.isFailure) {
                        if (WavUtils.readWavHeader(tempDl) != null) {
                            tempDl.copyTo(outWavFile, overwrite = true)
                        } else {
                            outWavFile.delete()
                            return Result.failure(RuntimeException("خطا در تبدیل خروجی صوتی Colab ($ext)."))
                        }
                    }
                    val stats = WavUtils.analyzeWavAudio(outWavFile)
                    if (stats == null || !stats.isAudible) {
                        outWavFile.delete()
                        return Result.failure(IllegalStateException("فایل صوتی کلون‌شده در Colab خالی یا بی‌صدا بود."))
                    }
                    Result.success(stats.durationSec.coerceAtLeast(1.0f))
                } finally {
                    tempDl.delete()
                }
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای اتصال به Colab Voice Clone: ${e.localizedMessage ?: "نامشخص"}", e))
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
        uploadClient.newCall(reqBuilder.build()).execute().use { resp ->
            val respStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw RuntimeException(
                    HuggingFaceSpaceResolver.sanitizeHttpErrorBody(resp.code, respStr, "آپلود نمونه صدا ناموفق بود")
                )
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

        val DEFAULT_MIRROR_SPACES = listOf(
            "https://k2-fsa-omnivoice.hf.space",
            "https://harmonyshoes-omnivoice.hf.space",
            "https://mlx-community-omnivoice.hf.space"
        )

        fun resolveEffectiveLanguage(requestedLanguage: String, targetText: String): String {
            val clean = requestedLanguage.trim()
            if (clean.isNotBlank() && !clean.equals("Auto", ignoreCase = true)) return clean
            return if (WavUtils.containsPersianOrArabic(targetText)) "Persian" else "Auto"
        }

        fun isZeroGpuQuotaError(message: String?): Boolean {
            val m = message?.lowercase().orEmpty()
            if (m.isBlank()) return false
            return m.contains("سهمیه موقت gpu") ||
                m.contains("zerogpu") ||
                m.contains("gpu quota") ||
                m.contains("quota exceeded") ||
                m.contains("exceeded your gpu")
        }

        fun normalizeSpaceUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
        }

        fun parseSseCompleteAudioUrl(sseBody: String, baseUrl: String): String? =
            GradioSseParser.parseGradioSse(sseBody, baseUrl).mediaUrl
    }
}
