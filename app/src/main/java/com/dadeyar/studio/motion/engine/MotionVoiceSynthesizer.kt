package com.dadeyar.studio.motion.engine

import android.content.Context
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.network.EdgeTtsService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import java.io.File

data class MotionVoiceResult(
    val durationSec: Float,
    val usedFallback: Boolean,
    val statusMessageFa: String,
    val createdElevenLabsVoiceId: String? = null,
    val usedCache: Boolean = false
)

/**
 * Unified voice synthesis router for Motion Studio (both Timeline & Classic tabs).
 * Separates Engine 1 (Iranian edge-tts), Engine 2 (Gemini Audio TTS with auto-fallback to edge-tts),
 * ElevenLabs Voice Cloning (future/key-based with edge-tts fallback), and Android offline TTS fallback.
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
        elevenLabsService: ElevenLabsService = ElevenLabsService(),
        selectedProfileIdOverride: String? = null,
        skipIfCached: Boolean = false
    ): Result<MotionVoiceResult> {
        val cleanText = narrationText.trim()
        if (cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("متن نریشن سکانس خالی است."))
        }

        val voiceConfig = VoiceConfig(
            edgeVoice = project.edgeVoice,
            geminiVoice = project.narratorVoice,
            mood = project.narratorMood
        )
        val cacheVoiceId = when (project.voiceSource) {
            MotionVoiceSource.EDGE_TTS_IRANIAN -> project.edgeVoice.neuralName
            MotionVoiceSource.GEMINI_AUDIO_TTS -> project.narratorVoice.apiName
            MotionVoiceSource.ELEVENLABS_CLONE -> selectedProfileIdOverride?.takeIf { it.isNotBlank() }
                ?: project.selectedVoiceProfileId
            else -> project.voiceSource.name
        }
        val cacheKey = WavUtils.computeAudioCacheKey(
            text = cleanText,
            engineTag = project.voiceSource.name,
            voiceTag = cacheVoiceId,
            moodTag = project.narratorMood.name
        )
        if (skipIfCached && WavUtils.isAudioCacheHit(outWavFile, cacheKey)) {
            val cachedStats = WavUtils.analyzeWavAudio(outWavFile)
            if (cachedStats != null && cachedStats.isAudible) {
                return Result.success(
                    MotionVoiceResult(
                        durationSec = cachedStats.durationSec,
                        usedFallback = false,
                        statusMessageFa = "صدای آماده قبلی سکانس بدون مصرف سهمیه استفاده شد ✅ (${"%.1f".format(cachedStats.durationSec)}s)",
                        usedCache = true
                    )
                )
            }
        }

        val synthesisResult: Result<MotionVoiceResult> = when (project.voiceSource) {
            MotionVoiceSource.MANUAL_MIC -> {
                Result.failure(
                    IllegalStateException(
                        "حالت ضبط دستی/فایل فعال است؛ از دکمه «ضبط با میکروفون» یا «انتخاب فایل صوتی» استفاده کنید یا منبع صدا را روی «گوینده ایرانی فوری (edge-tts)» بگذارید."
                    )
                )
            }

            MotionVoiceSource.EDGE_TTS_IRANIAN -> {
                val apiRes = geminiTtsService.synthesizeSpeechDetailed(
                    settings = settings,
                    text = cleanText,
                    voiceConfig = voiceConfig,
                    outWavFile = outWavFile,
                    preferredModeOverride = AiTtsMode.EDGE_TTS
                )
                if (apiRes.isSuccess) {
                    val outcome = apiRes.getOrThrow()
                    return Result.success(
                        MotionVoiceResult(
                            durationSec = outcome.durationSec,
                            usedFallback = false,
                            statusMessageFa = "صدای سکانس با Edge-TTS «${project.edgeVoice.titleFa}» ساخته شد ✅ (${"%.1f".format(outcome.durationSec)}s)"
                        )
                    )
                }
                Result.failure(apiRes.exceptionOrNull() ?: IllegalStateException("تولید صدا با مایکروسافت Edge-TTS ناموفق بود."))
            }

            MotionVoiceSource.GEMINI_AUDIO_TTS -> {
                val apiRes = geminiTtsService.synthesizeSpeechDetailed(
                    settings = settings,
                    text = cleanText,
                    voiceConfig = voiceConfig,
                    outWavFile = outWavFile,
                    preferredModeOverride = AiTtsMode.GEMINI_AUDIO
                )
                if (apiRes.isSuccess) {
                    val outcome = apiRes.getOrThrow()
                    return Result.success(
                        MotionVoiceResult(
                            durationSec = outcome.durationSec,
                            usedFallback = false,
                            statusMessageFa = "صدای حرفه‌ای Gemini «${project.narratorVoice.titleFa} • ${project.narratorMood.titleFa}» آماده شد ✅ (${"%.1f".format(outcome.durationSec)}s)"
                        )
                    )
                }
                Result.failure(apiRes.exceptionOrNull() ?: IllegalStateException("تولید صدا با گوگل Gemini Audio ناموفق بود."))
            }

            MotionVoiceSource.ELEVENLABS_CLONE -> {
                val targetProfileId = selectedProfileIdOverride?.takeIf { it.isNotBlank() }
                    ?: project.selectedVoiceProfileId
                val prof = voiceProfiles.firstOrNull { it.id == targetProfileId }
                    ?: voiceProfiles.firstOrNull()

                var newlyCreatedId: String? = null
                if (ElevenLabsService.isConfigured(settings) && prof != null) {
                    val resolvedVoiceId = prof.elevenLabsVoiceId.trim().ifBlank {
                        val refFile = File(prof.refAudioPath)
                        if (refFile.exists()) {
                            elevenLabsService.createInstantVoiceClone(
                                settings = settings,
                                voiceName = prof.name,
                                sampleFiles = listOf(refFile)
                            ).getOrNull()?.also { newlyCreatedId = it }.orEmpty()
                        } else ""
                    }
                    if (resolvedVoiceId.isNotBlank()) {
                        val elRes = elevenLabsService.synthesizeTextToSpeech(
                            settings = settings,
                            voiceId = resolvedVoiceId,
                            text = cleanText,
                            speed = 1.0f,
                            outWavFile = outWavFile
                        )
                        if (elRes.isSuccess) {
                            val dur = elRes.getOrThrow()
                            return Result.success(
                                MotionVoiceResult(
                                    durationSec = dur,
                                    usedFallback = false,
                                    statusMessageFa = "صدای کلون‌شده ElevenLabs «${prof.name}» آماده شد ✅ (${"%.1f".format(dur)}s)",
                                    createdElevenLabsVoiceId = newlyCreatedId
                                )
                            )
                        }
                    }
                }

                if (EdgeTtsService.canUse(settings)) {
                    val edgeRes = geminiTtsService.synthesizeSpeech(
                        settings = settings,
                        text = cleanText,
                        voiceConfig = voiceConfig,
                        outWavFile = outWavFile,
                        preferredModeOverride = AiTtsMode.EDGE_TTS
                    )
                    if (edgeRes.isSuccess) {
                        val dur = edgeRes.getOrThrow()
                        val reason = if (!ElevenLabsService.isConfigured(settings)) {
                            "کلید ElevenLabs تنظیم نشده بود؛"
                        } else {
                            "کلون ElevenLabs در دسترس نبود؛"
                        }
                        return Result.success(
                            MotionVoiceResult(
                                durationSec = dur,
                                usedFallback = true,
                                statusMessageFa = "$reason با گوینده ایرانی فوری (edge-tts) ساخته شد ✅ (${"%.1f".format(dur)}s)"
                            )
                        )
                    }
                }

                Result.failure(
                    IllegalStateException("کلید ElevenLabs در تنظیمات (بخش ۲) وارد نشده است و گوینده آنلاین هم در دسترس نبود.")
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

                Result.failure(
                    offlineRes.exceptionOrNull()
                        ?: RuntimeException("بسته صدای فارسی روی گوینده آفلاین دستگاه نصب نیست.")
                )
            }
        }
        if (synthesisResult.isSuccess) {
            WavUtils.writeAudioCacheTag(outWavFile, cacheKey)
        }
        return synthesisResult
    }

    private suspend fun fallbackOfflineOrFail(
        context: Context?,
        cleanText: String,
        outWavFile: File,
        apiError: Throwable?
    ): Result<MotionVoiceResult> {
        val offlineRes = if (context != null) {
            OfflineAndroidTtsEngine.synthesizeToWav(
                context = context,
                text = cleanText,
                outWavFile = outWavFile
            )
        } else {
            Result.failure(IllegalStateException("Context unavailable"))
        }
        return if (offlineRes.isSuccess) {
            val dur = offlineRes.getOrThrow()
            Result.success(
                MotionVoiceResult(
                    durationSec = dur,
                    usedFallback = true,
                    statusMessageFa = "سرویس آنلاین موقتاً در دسترس نبود؛ با گوینده آفلاین ساخته شد ✅ (${"%.1f".format(dur)}s)"
                )
            )
        } else {
            Result.failure(apiError ?: RuntimeException("خطا در تولید صدای گوینده فارسی."))
        }
    }
}
