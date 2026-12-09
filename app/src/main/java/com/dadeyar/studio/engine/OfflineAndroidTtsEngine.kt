package com.dadeyar.studio.engine

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Always-available on-device offline TTS fallback powered by Android's TextToSpeech engine.
 * Synthesizes clean mono 44.1kHz WAV narration whenever cloud TTS (503/429) or HuggingFace is offline.
 */
object OfflineAndroidTtsEngine {

    suspend fun synthesizeToWav(
        context: Context,
        text: String,
        outWavFile: File,
        speechRate: Float = 1.0f
    ): Result<Float> = withContext(Dispatchers.Main) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن خالی است."))
        }

        val tempRaw = File(context.cacheDir, "offline_tts_${System.currentTimeMillis()}.wav")
        var ttsRef: TextToSpeech? = null
        try {
            val initStatus = withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine<Int> { cont ->
                    lateinit var engine: TextToSpeech
                    engine = TextToSpeech(context.applicationContext) { status ->
                        if (cont.isActive) cont.resume(status)
                    }
                    ttsRef = engine
                    cont.invokeOnCancellation { runCatching { engine.shutdown() } }
                }
            }
            val tts = ttsRef
            if (initStatus != TextToSpeech.SUCCESS || tts == null) {
                return@withContext Result.failure(
                    IllegalStateException("موتور گفتار آفلاین روی دستگاه آماده نشد؛ یا اینترنت را برای سرویس آنلاین متصل کنید.")
                )
            }

            // Pick Persian locale if installed on device; reject silent English fallback for Persian text
            val needsPersian = WavUtils.containsPersianOrArabic(cleanText)
            val faLocale = Locale("fa", "IR")
            val faOnly = Locale("fa")
            var persianSelected = false
            val avail = tts.isLanguageAvailable(faLocale)
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                val res = tts.setLanguage(faLocale)
                persianSelected = res >= TextToSpeech.LANG_AVAILABLE
            }
            if (!persianSelected && tts.isLanguageAvailable(faOnly) >= TextToSpeech.LANG_AVAILABLE) {
                val res = tts.setLanguage(faOnly)
                persianSelected = res >= TextToSpeech.LANG_AVAILABLE
            }
            if (needsPersian && !persianSelected) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "بسته صدای فارسی در Google TTS دستگاه نصب نیست (از تنظیمات اندروید → Text-to-Speech زبان فارسی را دانلود کنید یا از گوینده هوشمند آنلاین استفاده کنید)."
                    )
                )
            }
            tts.setSpeechRate(speechRate.coerceIn(0.75f, 1.35f))

            val uttId = "dadeyar_${UUID.randomUUID()}"
            val synthSuccess = withTimeoutOrNull(25_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == uttId && cont.isActive) cont.resume(true)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId == uttId && cont.isActive) cont.resume(false)
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (utteranceId == uttId && cont.isActive) cont.resume(false)
                        }
                    })
                    val params = Bundle()
                    val code = tts.synthesizeToFile(cleanText, params, tempRaw, uttId)
                    if (code != TextToSpeech.SUCCESS && cont.isActive) {
                        cont.resume(false)
                    }
                }
            } ?: false

            if (!synthSuccess || !tempRaw.exists() || tempRaw.length() < 64) {
                return@withContext Result.failure(
                    RuntimeException("بسته صدای فارسی در Google TTS دستگاه نصب نیست (از تنظیمات اندروید Text-to-Speech زبان فارسی را دانلود کنید یا گوینده هوشمند آنلاین را بزنید).")
                )
            }

            withContext(Dispatchers.IO) {
                outWavFile.parentFile?.mkdirs()
                val dec = AudioDecoder.decodeFileToMono44100Wav(tempRaw, outWavFile)
                if (dec.isFailure) {
                    if (WavUtils.readWavHeader(tempRaw) != null) {
                        tempRaw.copyTo(outWavFile, overwrite = true)
                    } else {
                        outWavFile.delete()
                        return@withContext Result.failure(
                            RuntimeException("فایل خروجی گوینده آفلاین معتبر نبود: ${dec.exceptionOrNull()?.localizedMessage ?: "نامشخص"}")
                        )
                    }
                }
                val stats = WavUtils.analyzeWavAudio(outWavFile)
                if (stats == null || !stats.isAudible) {
                    outWavFile.delete()
                    return@withContext Result.failure(
                        RuntimeException("گوینده آفلاین دستگاه صدای قابل‌شنیدنی تولید نکرد؛ بسته زبان فارسی Google TTS روی دستگاه کامل نصب نیست.")
                    )
                }
                Result.success(stats.durationSec.coerceAtLeast(0.8f))
            }
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطای گوینده آفلاین دستگاه: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            runCatching { ttsRef?.stop() }
            runCatching { ttsRef?.shutdown() }
            tempRaw.delete()
        }
    }
}
