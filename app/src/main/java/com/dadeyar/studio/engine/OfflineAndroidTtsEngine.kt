package com.dadeyar.studio.engine

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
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

class MissingPersianOfflineVoiceException(message: String) : IllegalStateException(message)

enum class OfflineTtsStatus(val titleFa: String) {
    READY("بسته فارسی آفلاین روی دستگاه آماده است ✅"),
    MISSING_PERSIAN_PACK("بسته صدای فارسی در Google TTS دستگاه نصب نیست ⚠️"),
    ENGINE_UNAVAILABLE("موتور گفتار اندروید در دسترس نیست")
}

/**
 * Always-available zero-megabyte on-device offline TTS fallback powered by Android's TextToSpeech engine.
 * Probes Google TTS (`com.google.android.tts`) alongside the default OEM engine and provides
 * one-tap access to Android TTS settings whenever the Persian offline pack isn't installed.
 */
object OfflineAndroidTtsEngine {

    private const val GOOGLE_TTS_PKG = "com.google.android.tts"

    fun openAndroidTtsSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return true
        }
        return false
    }

    fun isMissingPersianPackError(throwable: Throwable?): Boolean {
        if (throwable is MissingPersianOfflineVoiceException) return true
        val msg = throwable?.localizedMessage.orEmpty()
        return msg.contains("بسته صدای فارسی") || msg.contains("بسته فارسی")
    }

    suspend fun probePersianAvailability(context: Context): OfflineTtsStatus = withContext(Dispatchers.Main) {
        var sawEngine = false
        for (enginePkg in listOf<String?>(GOOGLE_TTS_PKG, null)) {
            val tts = createTts(context.applicationContext, enginePkg) ?: continue
            sawEngine = true
            val ok = try {
                selectPersianLocale(tts)
            } finally {
                runCatching { tts.shutdown() }
            }
            if (ok) return@withContext OfflineTtsStatus.READY
        }
        if (sawEngine) OfflineTtsStatus.MISSING_PERSIAN_PACK else OfflineTtsStatus.ENGINE_UNAVAILABLE
    }

    suspend fun synthesizeToWav(
        context: Context,
        text: String,
        outWavFile: File,
        speechRate: Float = 1.0f
    ): Result<Float> = withContext(Dispatchers.Main) {
        val cleanText = PersianSpeechNormalizer.prepareForEdgeTts(text)
        if (cleanText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("متن نریشن خالی است."))
        }

        val tempRaw = File(context.cacheDir, "offline_tts_${System.currentTimeMillis()}.wav")
        var activeTts: TextToSpeech? = null
        try {
            val needsPersian = WavUtils.containsPersianOrArabic(cleanText)
            var foundAnyEngine = false
            for (enginePkg in listOf<String?>(GOOGLE_TTS_PKG, null)) {
                val candidate = createTts(context.applicationContext, enginePkg) ?: continue
                foundAnyEngine = true
                if (!needsPersian || selectPersianLocale(candidate)) {
                    activeTts = candidate
                    break
                }
                runCatching { candidate.shutdown() }
            }

            if (!foundAnyEngine) {
                return@withContext Result.failure(
                    IllegalStateException("موتور گفتار آفلاین روی دستگاه آماده نشد؛ می‌توانید از گوینده ایرانی آنلاین (edge-tts) استفاده کنید.")
                )
            }

            val tts = activeTts ?: return@withContext Result.failure(
                MissingPersianOfflineVoiceException(
                    "بسته صدای فارسی در Google TTS دستگاه نصب نیست؛ از دکمه زیر تنظیمات TTS اندروید را باز کرده و زبان فارسی را دانلود کنید یا به edge-tts سوییچ کنید."
                )
            )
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
                    MissingPersianOfflineVoiceException(
                        "بسته صدای فارسی در Google TTS دستگاه نصب نیست؛ تنظیمات Text-to-Speech اندروید را باز کنید یا از گوینده ایرانی edge-tts استفاده کنید."
                    )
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
                        MissingPersianOfflineVoiceException("بسته صدای فارسی Google TTS کامل نصب نیست و خروجی قابل‌شنیدنی نداد.")
                    )
                }
                Result.success(stats.durationSec.coerceAtLeast(0.8f))
            }
        } catch (e: Exception) {
            Result.failure(
                if (e is MissingPersianOfflineVoiceException) e
                else RuntimeException("خطای گوینده آفلاین دستگاه: ${e.localizedMessage ?: "نامشخص"}", e)
            )
        } finally {
            runCatching { activeTts?.stop() }
            runCatching { activeTts?.shutdown() }
            tempRaw.delete()
        }
    }

    private suspend fun createTts(appCtx: Context, enginePkg: String?): TextToSpeech? {
        var holder: TextToSpeech? = null
        val status = withTimeoutOrNull(4_000L) {
            suspendCancellableCoroutine<Int> { cont ->
                val engine = if (enginePkg != null) {
                    TextToSpeech(appCtx, { st -> if (cont.isActive) cont.resume(st) }, enginePkg)
                } else {
                    TextToSpeech(appCtx) { st -> if (cont.isActive) cont.resume(st) }
                }
                holder = engine
                cont.invokeOnCancellation { runCatching { engine.shutdown() } }
            }
        }
        return if (status == TextToSpeech.SUCCESS) holder else {
            runCatching { holder?.shutdown() }
            null
        }
    }

    private fun selectPersianLocale(tts: TextToSpeech): Boolean {
        val faIr = Locale("fa", "IR")
        val faOnly = Locale("fa")
        if (tts.isLanguageAvailable(faIr) >= TextToSpeech.LANG_AVAILABLE &&
            tts.setLanguage(faIr) >= TextToSpeech.LANG_AVAILABLE
        ) {
            return true
        }
        return tts.isLanguageAvailable(faOnly) >= TextToSpeech.LANG_AVAILABLE &&
            tts.setLanguage(faOnly) >= TextToSpeech.LANG_AVAILABLE
    }
}
