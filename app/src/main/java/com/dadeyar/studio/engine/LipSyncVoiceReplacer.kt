package com.dadeyar.studio.engine

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VoiceReplacementResult(
    val outputWavFile: File,
    val methodLabelFa: String,
    val createdElevenLabsVoiceId: String? = null
)

/**
 * Replaces a Flow video clip's character voice while preserving lip-sync & ambient SFX:
 *  1) If ElevenLabs API key is configured, uses Speech-to-Speech (`eleven_multilingual_sts_v2`)
 *     for full cadence preservation or Multilingual TTS with the profile's cloned voice.
 *  2) Otherwise (or on fallback), uses Iranian `edge-tts` / Gemini Audio TTS + WSOLA Time-Sync
 *     inside the Flow clip's speech window while keeping surrounding sound effects intact.
 */
class LipSyncVoiceReplacer(
    private val elevenLabsService: ElevenLabsService = ElevenLabsService(),
    private val geminiTtsService: GeminiTtsService = GeminiTtsService()
) {

    suspend fun replaceClipVoice(
        settings: AppSettings,
        flowClipFile: File,
        dialogueTextDiacritized: String,
        targetVoiceSampleWav: File,
        targetVoiceName: String = "DadeyarClone",
        targetElevenLabsVoiceId: String = "",
        workDir: File,
        outWavFile: File,
        useSeparateVoiceover: Boolean = false,
        preferredEngineOverride: com.dadeyar.studio.data.AiTtsMode? = null,
        voiceConfigOverride: VoiceConfig? = null
    ): Result<VoiceReplacementResult> = withContext(Dispatchers.IO) {
        if (!flowClipFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("ابتدا کلیپ ویدئوی شات را برای این سکانس انتخاب یا تولید کنید."))
        }
        val hasTargetSample = targetVoiceSampleWav.exists() && targetVoiceSampleWav.length() > 44
        val canElevenLabs = ElevenLabsService.isConfigured(settings) && (hasTargetSample || targetElevenLabsVoiceId.isNotBlank())
        if (!canElevenLabs && !GeminiTtsService.canUseOnlineTts(settings)) {
            return@withContext Result.failure(
                IllegalArgumentException("نه کلید ElevenLabs ثبت شده و نه کلید گوینده آنلاین بخش ۱؛ لطفاً در تنظیمات کلید گیت‌وی یا ElevenLabs وارد کنید.")
            )
        }

        workDir.mkdirs()
        val extractedFlowWav = File(workDir, "flow_orig_${System.currentTimeMillis()}.wav")
        val decRes = AudioDecoder.decodeFileToMono44100Wav(flowClipFile, extractedFlowWav)
        val hasAudioTrack = decRes.isSuccess && extractedFlowWav.exists() && extractedFlowWav.length() > 44
        val origMonoOpt = if (hasAudioTrack) runCatching { WavUtils.toMono44100(WavUtils.readWav(extractedFlowWav)) }.getOrNull() else null
        val clipHasSpeech = origMonoOpt != null && TimeSyncAudioEngine.hasSpeech(origMonoOpt)

        var createdVoiceId: String? = null
        if (canElevenLabs) {
            val resolvedVoiceId = targetElevenLabsVoiceId.trim().ifBlank {
                val created = elevenLabsService.createInstantVoiceClone(
                    settings = settings,
                    voiceName = targetVoiceName.ifBlank { "DadeyarVoice" },
                    sampleFiles = listOf(targetVoiceSampleWav)
                )
                created.getOrNull()?.also { createdVoiceId = it }.orEmpty()
            }

            if (resolvedVoiceId.isNotBlank()) {
                if (!useSeparateVoiceover && hasAudioTrack && clipHasSpeech) {
                    val stsRes = elevenLabsService.convertSpeechToSpeech(
                        settings = settings,
                        voiceId = resolvedVoiceId,
                        sourceWavFile = extractedFlowWav,
                        outWavFile = outWavFile
                    )
                    if (stsRes.isSuccess) {
                        extractedFlowWav.delete()
                        return@withContext Result.success(
                            VoiceReplacementResult(
                                outputWavFile = outWavFile,
                                methodLabelFa = "ElevenLabs Speech-to-Speech (حفظ کامل لب‌خوانی)",
                                createdElevenLabsVoiceId = createdVoiceId
                            )
                        )
                    }
                }

                if (dialogueTextDiacritized.isNotBlank()) {
                    val rawEl = File(workDir, "el_raw_${System.currentTimeMillis()}.wav")
                    val elTts = elevenLabsService.synthesizeTextToSpeech(
                        settings = settings,
                        voiceId = resolvedVoiceId,
                        text = dialogueTextDiacritized,
                        speed = 1.0f,
                        outWavFile = rawEl
                    )
                    if (elTts.isSuccess) {
                        val newMono = WavUtils.toMono44100(WavUtils.readWav(rawEl))
                        if (origMonoOpt != null && origMonoOpt.isNotEmpty() && !useSeparateVoiceover) {
                            TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(origMonoOpt, newMono, outWavFile)
                        } else {
                            WavUtils.writeWav(outWavFile, WavUtils.normalizeAndSoftLimit(newMono), TimeSyncAudioEngine.SAMPLE_RATE, 1)
                        }
                        extractedFlowWav.delete()
                        rawEl.delete()
                        return@withContext Result.success(
                            VoiceReplacementResult(
                                outputWavFile = outWavFile,
                                methodLabelFa = "کلون صدای ElevenLabs + همگام‌سازی WSOLA",
                                createdElevenLabsVoiceId = createdVoiceId
                            )
                        )
                    }
                    rawEl.delete()
                }
            }
        }

        // Standard reliable path: Iranian Edge-TTS / Gemini Audio TTS + WSOLA time-sync
        if (dialogueTextDiacritized.isBlank()) {
            extractedFlowWav.delete()
            return@withContext Result.failure(
                RuntimeException("متن دیالوگ سکانس خالی است؛ برای تولید صدای گوینده ایرانی، متن فارسی سکانس را در تب «دیالوگ و سناریو» وارد کنید.")
            )
        }

        val rawSpeechWav = File(workDir, "tts_raw_${System.currentTimeMillis()}.wav")
        val chosenVoiceCfg = voiceConfigOverride ?: VoiceConfig(
            edgeVoice = settings.defaultEdgeVoice,
            geminiVoice = settings.defaultGeminiVoice,
            mood = settings.defaultGeminiMood
        )
        val ttsRes = geminiTtsService.synthesizeSpeechDetailed(
            settings = settings,
            text = dialogueTextDiacritized,
            voiceConfig = chosenVoiceCfg,
            outWavFile = rawSpeechWav,
            preferredModeOverride = preferredEngineOverride
        )
        if (ttsRes.isFailure) {
            extractedFlowWav.delete()
            rawSpeechWav.delete()
            return@withContext Result.failure(
                ttsRes.exceptionOrNull() ?: RuntimeException("تولید صدای جایگزین ناموفق بود.")
            )
        }
        val ttsOutcome = ttsRes.getOrThrow()

        val newMono = WavUtils.toMono44100(WavUtils.readWav(rawSpeechWav))
        if (origMonoOpt != null && origMonoOpt.isNotEmpty() && !useSeparateVoiceover) {
            TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(origMonoOpt, newMono, outWavFile)
        } else {
            WavUtils.writeWav(outWavFile, WavUtils.normalizeAndSoftLimit(newMono), TimeSyncAudioEngine.SAMPLE_RATE, 1)
        }

        extractedFlowWav.delete()
        rawSpeechWav.delete()

        val engineTitle = if (ttsOutcome.activeEngine == com.dadeyar.studio.data.AiTtsMode.GEMINI_AUDIO) {
            "Gemini Audio (${chosenVoiceCfg.geminiVoice.titleFa})"
        } else {
            "Edge-TTS (${chosenVoiceCfg.edgeVoice.titleFa})"
        }
        Result.success(
            VoiceReplacementResult(
                outputWavFile = outWavFile,
                methodLabelFa = if (useSeparateVoiceover || !clipHasSpeech) {
                    "$engineTitle (سرعت طبیعی)"
                } else {
                    "$engineTitle + همگام‌سازی زمانی WSOLA"
                }
            )
        )
    }
}
