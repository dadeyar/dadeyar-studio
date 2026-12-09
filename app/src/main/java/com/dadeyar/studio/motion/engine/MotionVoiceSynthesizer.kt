package com.dadeyar.studio.motion.engine

import android.content.Context
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.VoiceStudioService
import java.io.File

data class MotionVoiceResult(
    val durationSec: Float,
    val usedFallback: Boolean,
    val statusMessageFa: String
)

/**
 * Unified voice synthesis router for Motion Studio (both Timeline & Classic tabs).
 * Enforces audible output verification, honest error reporting, and smart online fallback
 * when ZeroGPU quota is exhausted or Android's offline Persian TTS pack is missing.
 */
object MotionVoiceSynthesizer {

    suspend fun synthesizeSceneVoice(
        context: Context?,
        project: MotionProject,
        narrationText: String,
        outWavFile: File,
        settings: AppSettings,
        voiceProfiles: List<SavedVoiceProfile>,
        geminiTtsService: GeminiTtsService,
        omniVoiceService: OmniVoiceSpaceService,
        voiceStudioService: VoiceStudioService,
        selectedProfileIdOverride: String? = null
    ): Result<MotionVoiceResult> {
        val cleanText = narrationText.trim()
        if (cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val voiceConfig = VoiceConfig(geminiVoice = project.narratorVoice)

        return when (project.voiceSource) {
            MotionVoiceSource.MANUAL_MIC -> {
                Result.failure(
                    IllegalStateException(
                        "حالت ضبط دستی/فایل فعال است؛ از دکمه «ضبط با میکروفون» یا «انتخاب فایل صوتی» استفاده کنید یا منبع صدا را روی «گوینده هوشمند فارسی» بگذارید."
                    )
                )
            }

            MotionVoiceSource.VOICESTUDIO_CLONE -> {
                val voicesRes = voiceStudioService.listVoices(settings.voiceStudioUrl, settings.voiceStudioApiKey)
                if (voicesRes.isFailure) {
                    return Result.failure(
                        RuntimeException(
                            "سرور محلی VoiceStudio در ${settings.voiceStudioUrl} روشن یا در دسترس نیست. برای صداگذاری فوری بدون سرور محلی، «گوینده هوشمند فارسی» را انتخاب کنید.",
                            voicesRes.exceptionOrNull()
                        )
                    )
                }
                val voices = voicesRes.getOrNull().orEmpty()
                val vid = voices.firstOrNull()?.id.orEmpty()
                if (vid.isBlank()) {
                    return Result.failure(
                        IllegalStateException(
                            "هیچ صدایی روی سرور VoiceStudio ثبت نشده است. یک نمونه صدا آپلود کنید یا «گوینده هوشمند فارسی» را انتخاب کنید."
                        )
                    )
                }
                val synthRes = voiceStudioService.synthesize(
                    baseUrl = settings.voiceStudioUrl,
                    apiKey = settings.voiceStudioApiKey,
                    voiceId = vid,
                    text = cleanText,
                    speed = 1.0f,
                    outWavFile = outWavFile
                )
                synthRes.map { dur ->
                    MotionVoiceResult(
                        durationSec = dur,
                        usedFallback = false,
                        statusMessageFa = "صدای سکانس با VoiceStudio ساخته شد ✅ (${"%.1f".format(dur)}s)"
                    )
                }
            }

            MotionVoiceSource.GEMINI_TTS -> {
                val apiRes = geminiTtsService.synthesizeSpeech(
                    settings = settings,
                    text = cleanText,
                    voiceConfig = voiceConfig,
                    outWavFile = outWavFile
                )
                if (apiRes.isSuccess) {
                    val dur = apiRes.getOrThrow()
                    return Result.success(
                        MotionVoiceResult(
                            durationSec = dur,
                            usedFallback = false,
                            statusMessageFa = "صدای سکانس با گوینده «${project.narratorVoice.titleFa}» ساخته شد ✅ (${"%.1f".format(dur)}s)"
                        )
                    )
                }
                val offlineRes = if (context != null) {
                    OfflineAndroidTtsEngine.synthesizeToWav(
                        context = context,
                        text = cleanText,
                        outWavFile = outWavFile
                    )
                } else {
                    Result.failure(IllegalStateException("Context unavailable"))
                }
                if (offlineRes.isSuccess) {
                    val dur = offlineRes.getOrThrow()
                    Result.success(
                        MotionVoiceResult(
                            durationSec = dur,
                            usedFallback = true,
                            statusMessageFa = "سرویس آنلاین موقتاً در دسترس نبود؛ با گوینده آفلاین ساخته شد ✅ (${"%.1f".format(dur)}s)"
                        )
                    )
                } else {
                    Result.failure(
                        apiRes.exceptionOrNull()
                            ?: RuntimeException("خطا در تولید صدای گوینده هوشمند فارسی.")
                    )
                }
            }

            MotionVoiceSource.OMNIVOICE_FREE_CLONE -> {
                val targetProfileId = selectedProfileIdOverride?.takeIf { it.isNotBlank() }
                    ?: project.selectedVoiceProfileId
                val prof = voiceProfiles.firstOrNull { it.id == targetProfileId }
                    ?: voiceProfiles.firstOrNull()
                if (prof == null || !File(prof.refAudioPath).exists()) {
                    if (GeminiTtsService.canUseOnlineTts(settings)) {
                        val apiRes = geminiTtsService.synthesizeSpeech(
                            settings = settings,
                            text = cleanText,
                            voiceConfig = voiceConfig,
                            outWavFile = outWavFile
                        )
                        if (apiRes.isSuccess) {
                            val dur = apiRes.getOrThrow()
                            return Result.success(
                                MotionVoiceResult(
                                    durationSec = dur,
                                    usedFallback = true,
                                    statusMessageFa = "صدای مرجعی ثبت نشده بود؛ با گوینده فارسی آنلاین ساخته شد ✅ (${"%.1f".format(dur)}s)"
                                )
                            )
                        }
                    }
                    return Result.failure(
                        IllegalStateException("هنوز صدای مرجعی در استودیوی کلون صدا ضبط نشده است.")
                    )
                }

                val omniRes = omniVoiceService.cloneAndSynthesize(
                    spaceBaseUrl = settings.omniVoiceSpaceUrl,
                    targetText = cleanText,
                    refAudioFile = File(prof.refAudioPath),
                    refText = prof.refText,
                    speed = 1.04f,
                    outWavFile = outWavFile,
                    relayConfig = GatewayRelayConfig.fromSettings(settings),
                    colabServerUrl = settings.colabVideoServerUrl,
                    colabUseRelay = settings.colabUseGatewayRelay,
                    reportToQualityMonitor = !GeminiTtsService.canUseOnlineTts(settings)
                )
                if (omniRes.isSuccess) {
                    val dur = omniRes.getOrThrow()
                    return Result.success(
                        MotionVoiceResult(
                            durationSec = dur,
                            usedFallback = false,
                            statusMessageFa = "صدای کلون‌شده «${prof.name}» آماده شد ✅ (${"%.1f".format(dur)}s)"
                        )
                    )
                }

                if (GeminiTtsService.canUseOnlineTts(settings)) {
                    val apiRes = geminiTtsService.synthesizeSpeech(
                        settings = settings,
                        text = cleanText,
                        voiceConfig = voiceConfig,
                        outWavFile = outWavFile
                    )
                    if (apiRes.isSuccess) {
                        val dur = apiRes.getOrThrow()
                        return Result.success(
                            MotionVoiceResult(
                                durationSec = dur,
                                usedFallback = true,
                                statusMessageFa = "سهمیه رایگان کلون صدا (OmniVoice/ZeroGPU) پر شده بود؛ با گوینده فارسی آنلاین ساخته شد ✅ (${"%.1f".format(dur)}s)"
                            )
                        )
                    }
                }

                Result.failure(
                    omniRes.exceptionOrNull()
                        ?: RuntimeException("سرویس کلون رایگان صدا (OmniVoice) در دسترس نیست.")
                )
            }

            MotionVoiceSource.OFFLINE_ANDROID_TTS -> {
                val offlineRes = if (context != null) {
                    OfflineAndroidTtsEngine.synthesizeToWav(
                        context = context,
                        text = cleanText,
                        outWavFile = outWavFile
                    )
                } else {
                    Result.failure(IllegalStateException("گوینده آفلاین روی محیط غیراندرویدی فعال نیست."))
                }
                if (offlineRes.isSuccess) {
                    val dur = offlineRes.getOrThrow()
                    return Result.success(
                        MotionVoiceResult(
                            durationSec = dur,
                            usedFallback = false,
                            statusMessageFa = "صدای آفلاین سکانس آماده شد ✅ (${"%.1f".format(dur)}s)"
                        )
                    )
                }

                if (GeminiTtsService.canUseOnlineTts(settings)) {
                    val apiRes = geminiTtsService.synthesizeSpeech(
                        settings = settings,
                        text = cleanText,
                        voiceConfig = voiceConfig,
                        outWavFile = outWavFile
                    )
                    if (apiRes.isSuccess) {
                        val dur = apiRes.getOrThrow()
                        return Result.success(
                            MotionVoiceResult(
                                durationSec = dur,
                                usedFallback = true,
                                statusMessageFa = "بسته فارسی گوینده آفلاین روی دستگاه نصب نبود؛ با گوینده هوشمند آنلاین ساخته شد ✅ (${"%.1f".format(dur)}s)"
                            )
                        )
                    }
                }

                Result.failure(
                    offlineRes.exceptionOrNull()
                        ?: RuntimeException("بسته صدای فارسی روی گوینده آفلاین دستگاه نصب نیست.")
                )
            }
        }
    }
}
