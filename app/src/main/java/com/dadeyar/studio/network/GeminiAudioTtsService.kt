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
 * Thread-safe key pool rotator & cooldown tracker for unlimited user-registered
 * Gemini Audio API keys (`AIza...`). Switches seamlessly to the next healthy key
 * without interrupting synthesis or surfacing intermediate quota alerts.
 */
object GeminiKeyPoolTracker {
    private val lock = Any()
    private var lastHealthyKey: String? = null
    private val cooldownUntilMs = mutableMapOf<String, Long>()

    fun orderKeys(keys: List<String>, nowMs: Long = System.currentTimeMillis()): List<String> {
        val clean = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return emptyList()
        synchronized(lock) {
            val expired = cooldownUntilMs.entries.filter { it.value <= nowMs }.map { it.key }
            expired.forEach { cooldownUntilMs.remove(it) }

            val ready = clean.filter { !cooldownUntilMs.containsKey(it) }
            val cooling = clean.filter { cooldownUntilMs.containsKey(it) }
                .sortedBy { cooldownUntilMs[it] ?: Long.MAX_VALUE }

            val orderedReady = if (ready.size > 1 && lastHealthyKey != null && lastHealthyKey in ready) {
                val idx = ready.indexOf(lastHealthyKey)
                ready.drop(idx) + ready.take(idx)
            } else {
                ready
            }
            return orderedReady + cooling
        }
    }

    fun markSuccess(key: String) {
        val k = key.trim()
        if (k.isBlank()) return
        synchronized(lock) {
            cooldownUntilMs.remove(k)
            lastHealthyKey = k
        }
    }

    fun markFailure(
        key: String,
        httpCode: Int,
        responseBody: String = "",
        nowMs: Long = System.currentTimeMillis()
    ) {
        val k = key.trim()
        if (k.isBlank()) return
        val lower = responseBody.lowercase()
        val cooldownMs = when {
            httpCode == 429 || lower.contains("resource_exhausted") -> {
                if (lower.contains("day") || lower.contains("daily") || lower.contains("rpd") || lower.contains("quota")) {
                    15 * 60_000L
                } else {
                    65_000L
                }
            }
            httpCode == 401 || httpCode == 403 || lower.contains("api_key_invalid") || lower.contains("api key not valid") -> {
                30 * 60_000L
            }
            else -> 15_000L
        }
        synchronized(lock) {
            cooldownUntilMs[k] = nowMs + cooldownMs
            if (lastHealthyKey == k) {
                lastHealthyKey = null
            }
        }
    }

    fun isKeyInCooldown(key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val k = key.trim()
        if (k.isBlank()) return false
        synchronized(lock) {
            val until = cooldownUntilMs[k] ?: return false
            if (until <= nowMs) {
                cooldownUntilMs.remove(k)
                return false
            }
            return true
        }
    }

    fun isKeyOrQuotaFailure(httpCode: Int, responseBody: String): Boolean {
        if (httpCode in setOf(401, 403, 429)) return true
        val lower = responseBody.lowercase()
        return lower.contains("resource_exhausted") ||
            lower.contains("quota") ||
            lower.contains("rate limit") ||
            lower.contains("api_key_invalid") ||
            lower.contains("api key not valid") ||
            lower.contains("api key expired")
    }

    fun reset() {
        synchronized(lock) {
            lastHealthyKey = null
            cooldownUntilMs.clear()
        }
    }
}

/**
 * Engine 2: Native Google Gemini Audio TTS (`responseModalities: ["AUDIO"]`), supporting
 * `gemini-2.5-flash-preview-tts`, `gemini-2.5-pro-preview-tts`, unlimited personal Google AI Studio
 * keys with automatic silent failover (`GeminiKeyPoolTracker` + `X-Upstream-Goog-Api-Key` via `/v1/relay/gemini`),
 * and custom Gemini REST endpoints completely independent from Microsoft `edge-tts`.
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
                text = "محصولات جدید استودیو داده‌یار با کیفیت حرفه‌ای و صدای طبیعی ایرانی آماده تولید هستند.",
                voiceConfig = VoiceConfig(
                    geminiVoice = settings.defaultGeminiVoice,
                    mood = settings.defaultGeminiMood
                ),
                outWavFile = tmpWav
            )
            val resolvedSample = ApiChannelResolver.resolveGeminiAudioRequest(settings, channel.model)
            val poolCount = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings).size
            val modeTag = buildString {
                if (resolvedSample.usesGatewayRelay) append(" • رله گیت‌وی")
                if (poolCount > 1) append(" • استخر $poolCount کلید")
            }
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
        val explicitPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
        val effectivePool: List<String?> = if (explicitPool.isNotEmpty()) {
            GeminiKeyPoolTracker.orderKeys(explicitPool)
        } else {
            listOf(null)
        }
        val hasMultipleKeys = explicitPool.size > 1
        val max429Retries = if (hasMultipleKeys) 0 else 2
        val maxTransientRetries = if (hasMultipleKeys) 0 else 1

        var lastError = "خطا در تولید صدای Gemini Audio."
        keyLoop@ for (keyOverride in effectivePool) {
            for (model in modelCandidates) {
                val resolved = ApiChannelResolver.resolveGeminiAudioRequest(settings, model, explicitKeyOverride = keyOverride)
                if (resolved.headers.isEmpty()) {
                    lastError = "کلید API برای موتور Gemini Audio وارد نشده است."
                    continue@keyLoop
                }
                try {
                    val snapshot = GatewayRateLimitSupport.executeWithRetry(
                        client = client,
                        buildRequest = {
                            val builder = Request.Builder().url(resolved.url)
                            resolved.headers.forEach { (k, v) -> builder.header(k, v) }
                            builder.post(payload.toRequestBody(jsonMediaType)).build()
                        },
                        max429Retries = max429Retries,
                        maxTransientRetries = maxTransientRetries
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
                        if (keyOverride != null) {
                            GeminiKeyPoolTracker.markSuccess(keyOverride)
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
                        if (keyOverride != null && GeminiKeyPoolTracker.isKeyOrQuotaFailure(snapshot.code, bodyStr)) {
                            // Exhausted / invalid personal key: cool it down and move silently to the next key without error notification
                            GeminiKeyPoolTracker.markFailure(keyOverride, snapshot.code, bodyStr)
                            continue@keyLoop
                        }
                        if (snapshot.code == 429) {
                            continue@keyLoop
                        } else if (snapshot.code !in listOf(400, 404, 500, 502, 503, 504, 524)) {
                            if (hasMultipleKeys) {
                                if (keyOverride != null) {
                                    GeminiKeyPoolTracker.markFailure(keyOverride, snapshot.code, bodyStr)
                                }
                                continue@keyLoop
                            }
                            if (!settings.geminiTtsFallbackToEdge) {
                                StudioQualityMonitor.reportError(
                                    category = QualityReportCategory.SERVICE_UNAVAILABLE,
                                    component = "GeminiAudioTtsService($model)",
                                    title = "خطای تولید صدای Gemini Audio (${snapshot.code})",
                                    causeSummary = lastError
                                )
                            }
                            return@withContext Result.failure(RuntimeException(lastError))
                        }
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    lastError = "خطای Gemini Audio: ${e.localizedMessage ?: "نامشخص"}"
                    if (hasMultipleKeys) {
                        if (keyOverride != null) {
                            GeminiKeyPoolTracker.markFailure(keyOverride, 503, lastError)
                        }
                        continue@keyLoop
                    }
                }
            }
            if (keyOverride != null) {
                GeminiKeyPoolTracker.markFailure(keyOverride, 503, lastError)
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
