package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings

data class ResolvedApiChannel(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val isSeparate: Boolean
)

/**
 * Implements independent API channel resolution with clean smart inheritance:
 * 1) Video Generation (`/v1/videos/generations`)
 * 2) Image Generation (`/v1/images/generations`)
 * 3) Audio STT (`/v1/audio/transcriptions`)
 * 4) Edge-TTS Iranian Voice Engine (`/v1/audio/speech` — Microsoft Neural Delara/Farid)
 * 5) Google Gemini Native Audio TTS (`responseModalities: ["AUDIO"]`)
 * 6) ElevenLabs Commercial Voice Clone & Speech-to-Speech (Future / Key-based)
 */
object ApiChannelResolver {

    const val DEFAULT_GATEWAY_ROOT = "https://api.dadeyarsolutions.ir/v1"
    const val DEFAULT_ELEVENLABS_BASE = "https://api.elevenlabs.io/v1"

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

    fun resolveEdgeTtsChannel(settings: AppSettings): ResolvedApiChannel {
        val audioFallback = resolveAudioChannel(settings)
        val explicitBase = settings.edgeTtsBaseUrl.trim()
        val explicitKey = settings.edgeTtsApiKey.trim()
        val explicitModel = settings.edgeTtsModelName.trim().ifBlank { "edge-tts" }
        val base = explicitBase
            .ifBlank { audioFallback.baseUrl }
            .ifBlank { settings.aiCustomBaseUrl.trim() }
            .ifBlank { DEFAULT_GATEWAY_ROOT }
        val key = explicitKey
            .ifBlank { audioFallback.apiKey }
            .ifBlank { settings.aiApiKey.trim() }
        return ResolvedApiChannel(
            baseUrl = base,
            apiKey = key,
            model = explicitModel,
            isSeparate = explicitBase.isNotBlank() || explicitKey.isNotBlank() || audioFallback.isSeparate
        )
    }

    fun resolveGeminiAudioChannel(settings: AppSettings): ResolvedApiChannel {
        val explicitBase = settings.geminiTtsBaseUrl.trim()
        val explicitKey = settings.geminiTtsApiKey.trim()
        val explicitModel = settings.geminiTtsModelName.trim()
            .ifBlank { settings.aiTtsModelName.trim() }
            .ifBlank { "gemini-2.5-flash-preview-tts" }
        val base = explicitBase.ifBlank { settings.aiCustomBaseUrl.trim() }
        val key = explicitKey.ifBlank { settings.aiApiKey.trim() }
        return ResolvedApiChannel(
            baseUrl = base,
            apiKey = key,
            model = explicitModel,
            isSeparate = explicitBase.isNotBlank() || explicitKey.isNotBlank()
        )
    }

    fun resolveElevenLabsChannel(settings: AppSettings): ResolvedApiChannel {
        val cleanBase = settings.elevenLabsBaseUrl.trim().ifBlank { DEFAULT_ELEVENLABS_BASE }
        val cleanKey = settings.elevenLabsApiKey.trim()
        val cleanModel = settings.elevenLabsModelId.trim().ifBlank { "eleven_multilingual_v2" }
        return ResolvedApiChannel(
            baseUrl = cleanBase,
            apiKey = cleanKey,
            model = cleanModel,
            isSeparate = true
        )
    }
}
