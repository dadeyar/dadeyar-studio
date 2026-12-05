package com.dadeyar.studio.network

import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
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

class OmniVoiceSpaceService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun cloneAndSynthesize(
        spaceBaseUrl: String,
        targetText: String,
        refAudioFile: File,
        refText: String,
        speed: Float,
        outWavFile: File,
        relayConfig: GatewayRelayConfig? = null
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
            val payload = """
                {
                  "data": [
                    ${jsonEscape(targetText)},
                    "Persian",
                    {"path": ${jsonEscape(uploadedPath)}, "meta": {"_type": "gradio.FileData"}},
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
                }
            """.trimIndent()

            val callUrl = "$base/gradio_api/call/_clone_fn"
            val callReqBuilder = Request.Builder()
                .url(callUrl)
                .post(payload.toRequestBody(jsonMediaType))
            relayConfig?.applyAuthIfNeeded(callReqBuilder, callUrl)

            val eventId = client.newCall(callReqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای شروع کلون صدا (${resp.code}): ${body.take(140)}")
                }
                val obj = json.parseToJsonElement(body).jsonObject
                obj["event_id"]?.jsonPrimitive?.content
                    ?: throw IllegalStateException("شناسه پردازش از OmniVoice دریافت نشد.")
            }

            val sseUrl = "$base/gradio_api/call/_clone_fn/$eventId"
            val sseReqBuilder = Request.Builder().url(sseUrl).get()
            relayConfig?.applyAuthIfNeeded(sseReqBuilder, sseUrl)

            val sseBody = client.newCall(sseReqBuilder.build()).execute().use { resp ->
                val txt = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw RuntimeException("خطای دریافت خروجی کلون (${resp.code})")
                }
                txt
            }

            val rawAudioUrl = parseSseCompleteAudioUrl(sseBody, base)
                ?: throw IllegalStateException("فایل صوتی کلون‌شده در پاسخ یافت نشد.")
            val audioUrl = relayConfig?.rewriteHfSpaceUrl(rawAudioUrl) ?: rawAudioUrl

            val dlReqBuilder = Request.Builder().url(audioUrl).get()
            relayConfig?.applyAuthIfNeeded(dlReqBuilder, audioUrl)
            val dlReq = dlReqBuilder.build()
            val tempDl = File(outWavFile.parentFile ?: refAudioFile.parentFile, "omnivoice_dl_${System.currentTimeMillis()}.tmp")
            try {
                client.newCall(dlReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw RuntimeException("خطای دانلود فایل صوتی کلون‌شده (${resp.code})")
                    }
                    val bytes = resp.body?.bytes() ?: throw IllegalStateException("فایل صوتی خالی بود.")
                    tempDl.writeBytes(bytes)
                }
                outWavFile.parentFile?.mkdirs()
                val decodeRes = AudioDecoder.decodeFileToMono44100Wav(tempDl, outWavFile)
                if (decodeRes.isSuccess) {
                    return@withContext Result.success(decodeRes.getOrThrow().coerceAtLeast(1.5f))
                }
                tempDl.copyTo(outWavFile, overwrite = true)
                val dur = WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(1.5f)
                Result.success(dur)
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

        fun parseSseCompleteAudioUrl(sseBody: String, baseUrl: String): String? {
            val cleanBase = baseUrl.trimEnd('/')
            var lastEvent = ""
            for (line in sseBody.lines()) {
                val trimmed = line.trim()
                if (trimmed.startsWith("event:")) {
                    lastEvent = trimmed.removePrefix("event:").trim()
                } else if (trimmed.startsWith("data:") && (lastEvent == "complete" || lastEvent.isEmpty())) {
                    val dataStr = trimmed.removePrefix("data:").trim()
                    if (dataStr == "null" || !dataStr.startsWith("[")) continue
                    val arr = runCatching { json.parseToJsonElement(dataStr).jsonArray }.getOrNull() ?: continue
                    val first = arr.firstOrNull() ?: continue
                    if (first is JsonObject) {
                        val directUrl = first["url"]?.jsonPrimitive?.content
                        if (!directUrl.isNullOrBlank()) return directUrl
                        val path = first["path"]?.jsonPrimitive?.content
                        if (!path.isNullOrBlank()) return "$cleanBase/gradio_api/file=$path"
                    } else if (first is JsonArray) {
                        val obj = first.firstOrNull()?.jsonObject ?: continue
                        val directUrl = obj["url"]?.jsonPrimitive?.content
                        if (!directUrl.isNullOrBlank()) return directUrl
                        val path = obj["path"]?.jsonPrimitive?.content
                        if (!path.isNullOrBlank()) return "$cleanBase/gradio_api/file=$path"
                    }
                }
            }
            return null
        }
    }
}
