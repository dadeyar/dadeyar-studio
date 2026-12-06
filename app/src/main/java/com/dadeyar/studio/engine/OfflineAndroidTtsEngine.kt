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

            // Pick Persian locale if installed on device, otherwise default locale cleanly
            val faLocale = Locale("fa", "IR")
            val avail = tts.isLanguageAvailable(faLocale)
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = faLocale
            } else {
                val faOnly = Locale("fa")
                if (tts.isLanguageAvailable(faOnly) >= TextToSpeech.LANG_AVAILABLE) {
                    tts.language = faOnly
                }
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
                    RuntimeException("بسته صدای فارسی در Google TTS دستگاه نصب نیست (از تنظیمات اندروید Text-to-Speech زبان فارسی را دانلود کنید یا کلون صدای آنلاین را بزنید).")
                )
            }

            withContext(Dispatchers.IO) {
                outWavFile.parentFile?.mkdirs()
                val dec = AudioDecoder.decodeFileToMono44100Wav(tempRaw, outWavFile)
                if (dec.isSuccess) {
                    Result.success(dec.getOrThrow().coerceAtLeast(1.2f))
                } else {
                    tempRaw.copyTo(outWavFile, overwrite = true)
                    Result.success(WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(1.5f))
                }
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
