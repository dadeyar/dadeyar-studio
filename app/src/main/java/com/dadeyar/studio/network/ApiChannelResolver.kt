package com.dadeyar.studio.network

import com.dadeyar.studio.data.AppSettings

data class ResolvedApiChannel(
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val isSeparate: Boolean
)

data class ResolvedGeminiAudioRequest(
    val url: String,
    val headers: Map<String, String>,
    val usesGatewayRelay: Boolean,
    val usesPersonalUpstreamKey: Boolean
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
        val safeModel = settings.aiSttModelName.trim()
            .takeUnless { AiProviderService.looksLikeApiKey(it) }
            .orEmpty()
            .ifBlank { "whisper-1" }
        return if (settings.useSeparateAudioApi) {
            ResolvedApiChannel(
                baseUrl = settings.audioApiBaseUrl.trim().ifBlank { settings.aiCustomBaseUrl.trim() },
                apiKey = settings.audioApiKey.trim().ifBlank { settings.aiApiKey.trim() },
                model = safeModel,
                isSeparate = true
            )
        } else {
            ResolvedApiChannel(
                baseUrl = settings.aiCustomBaseUrl.trim(),
                apiKey = settings.aiApiKey.trim(),
                model = safeModel,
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

    fun parseMultiKeys(rawText: String): List<String> = rawText
        .split('\n', '\r', ',', '،', ';', '؛')
        .map { it.trim().trim('"', '\'') }
        .filter { it.isNotBlank() }
        .distinct()

    fun resolveExplicitGeminiKeyPool(settings: AppSettings): List<String> = buildList {
        addAll(parseMultiKeys(settings.geminiTtsApiKey))
        settings.geminiTtsApiKeys.forEach { addAll(parseMultiKeys(it)) }
    }.distinct()

    fun maskApiKey(rawKey: String): String {
        val clean = rawKey.trim()
        return when {
            clean.length <= 6 -> "••••"
            clean.length <= 12 -> "${clean.take(3)}••••${clean.takeLast(2)}"
            else -> "${clean.take(6)}••••••${clean.takeLast(4)}"
        }
    }

    fun resolveGeminiAudioChannel(settings: AppSettings): ResolvedApiChannel {
        val explicitBase = settings.geminiTtsBaseUrl.trim()
        val explicitKey = resolveExplicitGeminiKeyPool(settings).firstOrNull().orEmpty()
        val explicitModel = settings.geminiTtsModelName.trim()
            .ifBlank { settings.aiTtsModelName.trim() }
            .ifBlank { "gemini-3.8-flash-tts" }
        val base = explicitBase.ifBlank { settings.aiCustomBaseUrl.trim() }
        val key = explicitKey.ifBlank { settings.aiApiKey.trim() }
        return ResolvedApiChannel(
            baseUrl = base,
            apiKey = key,
            model = explicitModel,
            isSeparate = explicitBase.isNotBlank() || explicitKey.isNotBlank()
        )
    }

    /**
     * Resolves the exact URL + auth header split for native Gemini Audio TTS (`d2c66cc`):
     * - Personal Google AI Studio key (`AIza...`) routed via Dadeyar `/v1/relay/gemini/v1beta/...`
     *   sends `Authorization: Bearer <DADEYAR_KEY>` + `X-Upstream-Goog-Api-Key: <AIza...>`.
     * - Standard Dadeyar Gateway passthrough (`.../v1beta/models/...`) sends `Authorization` only.
     * - Direct `generativelanguage.googleapis.com` sends ONLY `x-goog-api-key` (never OAuth `Bearer AIza...`).
     */
    fun resolveGeminiAudioRequest(
        settings: AppSettings,
        model: String,
        explicitKeyOverride: String? = null
    ): ResolvedGeminiAudioRequest {
        val channel = resolveGeminiAudioChannel(settings)
        val cleanModel = model.trim().removePrefix("models/").ifBlank { "gemini-3.8-flash-tts" }
        val explicitBase = settings.geminiTtsBaseUrl.trim()
        val explicitKey = explicitKeyOverride?.trim()
            ?: resolveExplicitGeminiKeyPool(settings).firstOrNull().orEmpty()
        val effectiveChannelKey = if (explicitKeyOverride != null) {
            explicitKey.ifBlank { settings.aiApiKey.trim() }
        } else {
            channel.apiKey.trim()
        }
        val rawRelayCfg = GatewayRelayConfig.fromSettings(settings)
        val gatewayRoot = rawRelayCfg.gatewayRoot
            .ifBlank { GatewayRelayConfig.extractGatewayRoot(explicitBase) }
            .ifBlank { GatewayRelayConfig.extractGatewayRoot(DEFAULT_GATEWAY_ROOT) }
        val gatewayKey = rawRelayCfg.apiKey.ifBlank { settings.aiApiKey.trim() }

        val isPersonalGoogleKey = explicitKey.startsWith("AIza", ignoreCase = false) ||
            explicitKey.startsWith("AQ.", ignoreCase = false)
        val explicitPointsToGateway = explicitBase.isNotBlank() &&
            !explicitBase.contains("googleapis.com", ignoreCase = true) &&
            GatewayRelayConfig.extractGatewayRoot(explicitBase).equals(gatewayRoot, ignoreCase = true)

        val useRelay = gatewayKey.isNotBlank() && gatewayRoot.isNotBlank() && (
            settings.geminiTtsUseGatewayRelay ||
                (isPersonalGoogleKey && (explicitBase.isBlank() || explicitPointsToGateway))
            )

        if (useRelay) {
            val headers = linkedMapOf("Authorization" to "Bearer $gatewayKey")
            val hasSeparateUpstreamKey = explicitKey.isNotBlank() && explicitKey != gatewayKey
            if (hasSeparateUpstreamKey) {
                headers["X-Upstream-Goog-Api-Key"] = explicitKey
            }
            return ResolvedGeminiAudioRequest(
                url = "$gatewayRoot/v1/relay/gemini/v1beta/models/$cleanModel:generateContent",
                headers = headers,
                usesGatewayRelay = true,
                usesPersonalUpstreamKey = hasSeparateUpstreamKey
            )
        }

        val cleanKey = effectiveChannelKey
        val baseForDirect = if (explicitBase.isBlank() && isPersonalGoogleKey && settings.aiCustomBaseUrl.isBlank()) {
            ""
        } else {
            channel.baseUrl
        }
        val endpointUrl = if (explicitKey.isNotBlank() && explicitKey != gatewayKey && explicitPointsToGateway && gatewayKey.isNotBlank()) {
            val base = AiProviderService.normalizeGeminiApiBase(baseForDirect)
            "$base/models/$cleanModel:generateContent"
        } else {
            AiProviderService.buildGeminiEndpoint(cleanModel, cleanKey, baseForDirect)
        }
        val headers = linkedMapOf<String, String>()
        val finalIsGoogleOfficial = endpointUrl.contains("googleapis.com", ignoreCase = true)
        if (cleanKey.isNotBlank()) {
            if (finalIsGoogleOfficial) {
                // Google official REST expects API key via x-goog-api-key (never OAuth Authorization Bearer)
                headers["x-goog-api-key"] = cleanKey
            } else if (explicitKey.isNotBlank() && explicitKey != gatewayKey && explicitPointsToGateway && gatewayKey.isNotBlank()) {
                headers["Authorization"] = "Bearer $gatewayKey"
                headers["X-Upstream-Goog-Api-Key"] = explicitKey
            } else {
                // Do NOT send x-goog-api-key alongside Authorization: Bearer on Dadeyar Gateway,
                // otherwise d2c66cc treats x-goog-api-key as an upstream Google AI Studio key -> 400 API_KEY_INVALID.
                headers["Authorization"] = "Bearer $cleanKey"
            }
        }
        return ResolvedGeminiAudioRequest(
            url = endpointUrl,
            headers = headers,
            usesGatewayRelay = false,
            usesPersonalUpstreamKey = explicitKey.isNotBlank() && explicitKey != gatewayKey &&
                (finalIsGoogleOfficial || explicitPointsToGateway)
        )
    }

    /**
     * Resolves the `GET /v1beta/models?pageSize=100` request URL + headers matching
     * [resolveGeminiAudioRequest] so model discovery works both through Dadeyar Relay
     * (`/v1/relay/gemini/...`) and direct Google AI Studio REST.
     */
    fun resolveGeminiListModelsRequest(
        settings: AppSettings,
        explicitKeyOverride: String? = null
    ): ResolvedGeminiAudioRequest {
        val audioReq = resolveGeminiAudioRequest(
            settings = settings,
            model = "gemini-3.8-flash-tts",
            explicitKeyOverride = explicitKeyOverride
        )
        val cleanUrl = audioReq.url
            .replace("/models/gemini-3.8-flash-tts:generateContent", "/models?pageSize=100")
            .replace(":generateContent", "?pageSize=100")
        return audioReq.copy(url = cleanUrl)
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
