package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.VideoGenSource

data class ResolvedApiChannel(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val isSeparate: Boolean
)

/**
 * Implements "Main Key + Optional 4-Channel Separation (Smart Inheritance)".
 * Beginners enter just one Gateway/AI key, while power users can override Video, Image,
 * or Audio APIs independently — or fill all free zero-key HuggingFace defaults with 1 tap.
 */
object ApiChannelResolver {

    const val DEFAULT_OMNIVOICE_SPACE = "https://k2-fsa-omnivoice.hf.space"
    const val DEFAULT_SEEDVC_SPACE = "https://plachta-seed-vc.hf.space"
    const val DEFAULT_HF_VIDEO_SPACE = "https://lightricks-ltx-video-distilled.hf.space"
    const val DEFAULT_HF_IMAGE_SPACE = "https://black-forest-labs-flux-1-schnell.hf.space"
    const val DEFAULT_HF_WHISPER_SPACE = "https://hf-audio-whisper-large-v3-turbo.hf.space"

    fun resolveVideoChannel(settings: AppSettings): ResolvedApiChannel {
        return if (settings.useSeparateVideoApi) {
            ResolvedApiChannel(
                baseUrl = settings.videoApiBaseUrl.trim().ifBlank { settings.aiCustomBaseUrl.trim() },
                apiKey = settings.videoApiKey.trim().ifBlank { settings.aiApiKey.trim() },
                model = settings.videoApiModelName.trim().ifBlank { "veo-2.0-generate-001" },
                isSeparate = true
            )
        } else {
            ResolvedApiChannel(
                baseUrl = settings.aiCustomBaseUrl.trim(),
                apiKey = settings.aiApiKey.trim(),
                model = settings.videoApiModelName.trim().ifBlank { "veo-2.0-generate-001" },
                isSeparate = false
            )
        }
    }

    fun resolveImageChannel(settings: AppSettings): ResolvedApiChannel {
        return if (settings.useSeparateImageApi) {
            ResolvedApiChannel(
                baseUrl = settings.imageApiBaseUrl.trim().ifBlank { settings.aiCustomBaseUrl.trim() },
                apiKey = settings.imageApiKey.trim().ifBlank { settings.aiApiKey.trim() },
                model = settings.imageApiModelName.trim().ifBlank { "gpt-image-1" },
                isSeparate = true
            )
        } else {
            ResolvedApiChannel(
                baseUrl = settings.aiCustomBaseUrl.trim(),
                apiKey = settings.aiApiKey.trim(),
                model = settings.imageApiModelName.trim().ifBlank { "gpt-image-1" },
                isSeparate = false
            )
        }
    }

    fun resolveAudioChannel(settings: AppSettings): ResolvedApiChannel {
        return if (settings.useSeparateAudioApi) {
            ResolvedApiChannel(
                baseUrl = settings.audioApiBaseUrl.trim().ifBlank { settings.aiCustomBaseUrl.trim() },
                apiKey = settings.audioApiKey.trim().ifBlank { settings.aiApiKey.trim() },
                model = settings.aiSttModelName.trim().ifBlank { "whisper-1" },
                isSeparate = true
            )
        } else {
            ResolvedApiChannel(
                baseUrl = settings.aiCustomBaseUrl.trim(),
                apiKey = settings.aiApiKey.trim(),
                model = settings.aiSttModelName.trim().ifBlank { "whisper-1" },
                isSeparate = false
            )
        }
    }

    /**
     * Populates all 5 free zero-key HuggingFace spaces and flips free preferences ON,
     * while preserving the user's own LLM/Gateway key and URL untouched.
     */
    fun applyFreeDefaultsPreset(current: AppSettings): AppSettings {
        return current.copy(
            omniVoiceSpaceUrl = DEFAULT_OMNIVOICE_SPACE,
            seedVcSpaceUrl = DEFAULT_SEEDVC_SPACE,
            hfVideoSpaceUrl = DEFAULT_HF_VIDEO_SPACE,
            hfImageSpaceUrl = DEFAULT_HF_IMAGE_SPACE,
            hfWhisperSpaceUrl = DEFAULT_HF_WHISPER_SPACE,
            preferFreeHfImageGen = true,
            preferFreeHfWhisperStt = true,
            defaultVideoGenSource = VideoGenSource.HF_FREE_VIDEO_SPACE,
            useSeparateVideoApi = false,
            useSeparateImageApi = false,
            useSeparateAudioApi = false
        )
    }
}
