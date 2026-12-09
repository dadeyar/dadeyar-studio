package com.dadeyar.studio.network

import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import java.io.File

/**
 * Cleanly separated TTS coordinator routing between:
 *  - Engine 1 ([EdgeTtsService]): Microsoft `edge-tts` Iranian voices (`fa-IR-DilaraNeural` / `fa-IR-FaridNeural`)
 *  - Engine 2 ([GeminiAudioTtsService]): Google Gemini Native Audio (`responseModalities: ["AUDIO"]`)
 *    with automatic fallback to Engine 1 when Gemini Audio is unavailable on the active gateway/key.
 */
class GeminiTtsService(
    private val edgeTtsService: EdgeTtsService = EdgeTtsService(),
    private val geminiAudioService: GeminiAudioTtsService = GeminiAudioTtsService()
) {

    suspend fun synthesizeSpeech(
        settings: AppSettings,
        text: String,
        voiceConfig: VoiceConfig,
        outWavFile: File,
        preferredModeOverride: AiTtsMode? = null
    ): Result<Float> {
        val targetMode = preferredModeOverride ?: settings.aiTtsMode
        return when (targetMode) {
            AiTtsMode.EDGE_TTS -> edgeTtsService.synthesizeSpeech(
                settings = settings,
                text = text,
                voiceConfig = voiceConfig,
                outWavFile = outWavFile
            )
            AiTtsMode.GEMINI_AUDIO -> {
                val gemRes = geminiAudioService.synthesizeSpeech(
                    settings = settings,
                    text = text,
                    voiceConfig = voiceConfig,
                    outWavFile = outWavFile
                )
                if (gemRes.isSuccess) return gemRes

                if (settings.geminiTtsFallbackToEdge && EdgeTtsService.canUse(settings)) {
                    val edgeRes = edgeTtsService.synthesizeSpeech(
                        settings = settings,
                        text = text,
                        voiceConfig = voiceConfig,
                        outWavFile = outWavFile
                    )
                    if (edgeRes.isSuccess) return edgeRes
                }
                gemRes
            }
        }
    }

    suspend fun testEdgeTts(settings: AppSettings): Result<String> =
        edgeTtsService.testConnection(settings)

    suspend fun testGeminiAudio(settings: AppSettings): Result<String> =
        geminiAudioService.testConnection(settings)

    companion object {
        fun canUseOnlineTts(settings: AppSettings): Boolean =
            EdgeTtsService.canUse(settings) || GeminiAudioTtsService.canUse(settings)

        fun buildOpenAiSpeechCandidates(
            customModel: String,
            text: String,
            geminiVoice: GeminiVoice
        ): List<Pair<String, String>> =
            EdgeTtsService.buildEdgeTtsCandidates(customModel, text, geminiVoice)

        fun buildOpenAiSpeechPayload(
            model: String,
            inputText: String,
            voice: String,
            speed: Float = 1.0f
        ): String = EdgeTtsService.buildSpeechPayload(model, inputText, voice, speed)
    }
}
