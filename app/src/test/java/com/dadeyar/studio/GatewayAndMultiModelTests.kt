package com.dadeyar.studio

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiThinkingEffort
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.EdgeTtsService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiAudioTtsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GatewayAndMultiModelTests {

    @Test
    fun openAiAndGeminiEndpointsNormalizeAllUrlVariantsCleanly() {
        // Bare root domain without /v1 -> auto-appends /v1
        assertEquals(
            "https://api.dadeyar.ir/v1/chat/completions",
            AiProviderService.buildOpenAiEndpoint("https://api.dadeyar.ir")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/audio/transcriptions",
            AiProviderService.buildOpenAiTranscriptionsEndpoint("https://api.dadeyar.ir/")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/audio/speech",
            AiProviderService.buildOpenAiSpeechEndpoint("https://api.dadeyar.ir/v1/chat/completions")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/models",
            AiProviderService.buildOpenAiModelsEndpoint("https://api.dadeyar.ir/v1")
        )
        assertEquals(
            "https://openrouter.ai/api/v1/chat/completions",
            AiProviderService.buildOpenAiEndpoint("https://openrouter.ai/api/v1")
        )

        // Gemini variants: bare domain vs /v1beta
        assertEquals(
            "https://api.dadeyar.ir/v1beta/models/gemini-4-hydrogen:generateContent?key=KEY",
            AiProviderService.buildGeminiEndpoint("models/gemini-4-hydrogen", "KEY", "https://api.dadeyar.ir")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1beta/models/gemini-2.5-flash:generateContent?key=KEY",
            AiProviderService.buildGeminiEndpoint("gemini-2.5-flash", "KEY", "https://api.dadeyar.ir/v1beta/")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1beta/models?key=KEY",
            AiProviderService.buildGeminiModelsEndpoint("KEY", "https://api.dadeyar.ir")
        )
    }

    @Test
    fun thinkingEffortPayloadsMapForGeminiAndOpenAiAndSkipThoughtParts() {
        val autoGemini = AiProviderService.buildGeminiTextPayload("sys", "hi", AiThinkingEffort.AUTO, "gemini-4-hydrogen")
        assertFalse(autoGemini.contains("thinkingConfig"))

        val highGemini4 = AiProviderService.buildGeminiTextPayload("sys", "hi", AiThinkingEffort.HIGH, "gemini-4-hydrogen")
        assertTrue(highGemini4.contains("\"thinkingLevel\": \"HIGH\""))

        val medGemini25 = AiProviderService.buildGeminiTextPayload("sys", "hi", AiThinkingEffort.MEDIUM, "gemini-2.5-flash")
        assertTrue(medGemini25.contains("\"thinkingBudget\": 4096"))

        val lowOpenAi = AiProviderService.buildOpenAiPayload("gpt-5", "sys", "hi", AiThinkingEffort.LOW)
        assertTrue(lowOpenAi.contains("\"reasoning_effort\": \"low\""))

        // Verify Gemini thought=true parts are skipped when regular answer text exists
        val geminiRespWithThoughts = """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    {"text": "Internal reasoning draft", "thought": true},
                    {"text": "پاسخ نهایی"}
                  ]
                }
              }]
            }
        """.trimIndent()
        assertEquals("پاسخ نهایی", AiProviderService.extractGeminiCandidateText(geminiRespWithThoughts))
    }

    @Test
    fun openAiMultimodalAudioAndSpeechPayloadsAreValid() {
        val payload = AiProviderService.buildOpenAiMultiPartsPayload(
            model = "gpt-4o-audio-preview",
            prompt = "Transcribe and segment",
            mediaParts = listOf(
                "image/jpeg" to "IMG_B64",
                "audio/wav" to "WAV_B64"
            ),
            effort = AiThinkingEffort.MEDIUM
        )
        assertTrue(payload.contains("\"type\": \"image_url\""))
        assertTrue(payload.contains("data:image/jpeg;base64,IMG_B64"))
        assertTrue(payload.contains("\"type\": \"input_audio\""))
        assertTrue(payload.contains("\"format\": \"wav\""))
        assertTrue(payload.contains("\"reasoning_effort\": \"medium\""))

        assertEquals("mp3", AiProviderService.audioMimeToFormat("audio/mpeg"))
        assertEquals("ogg", AiProviderService.audioMimeToFormat("audio/ogg"))

        assertEquals("nova", EdgeTtsService.mapToOpenAiFallbackVoice(GeminiVoice.DESPINA))
        assertEquals("onyx", EdgeTtsService.mapToOpenAiFallbackVoice(GeminiVoice.CHARON))
        assertEquals("fa-IR-DilaraNeural", EdgeTtsService.mapToIranianEdgeVoice(GeminiVoice.DESPINA))
        assertEquals("fa-IR-FaridNeural", EdgeTtsService.mapToIranianEdgeVoice(GeminiVoice.CHARON))

        val speechJson = GeminiTtsService.buildOpenAiSpeechPayload("tts-1", "سلام دنیا", "nova", 1.12f)
        assertTrue(speechJson.contains("\"model\": \"tts-1\""))
        assertTrue(speechJson.contains("\"response_format\": \"wav\""))
    }

    @Test
    fun openAiExtractorHandlesStringAndArrayContentAndParsesModelsLists() {
        val arrayContentResp = """
            {
              "choices": [{
                "message": {
                  "content": [
                    {"type": "text", "text": "سلام "},
                    {"type": "output_text", "text": "کاربر"}
                  ]
                }
              }]
            }
        """.trimIndent()
        assertEquals("سلام کاربر", AiProviderService.extractOpenAiMessageText(arrayContentResp))

        val openAiModels = """{"data": [{"id": "gpt-4o"}, {"id": "claude-sonnet-4-5"}, {"id": "gpt-4o"}]}"""
        assertEquals(listOf("claude-sonnet-4-5", "gpt-4o"), AiProviderService.parseOpenAiModelsJson(openAiModels))

        val geminiModels = """{"models": [{"name": "models/gemini-4-hydrogen"}, {"name": "models/gemini-2.5-flash"}]}"""
        assertEquals(listOf("gemini-2.5-flash", "gemini-4-hydrogen"), AiProviderService.parseGeminiModelsJson(geminiModels))
    }

    @Test
    fun gatewayRelayRewritesHfMetaAndMediaUrlsCorrectly() {
        assertEquals("https://api.dadeyar.ir", GatewayRelayConfig.extractGatewayRoot("https://api.dadeyar.ir/v1/chat/completions/"))
        assertEquals("https://api.dadeyar.ir", GatewayRelayConfig.extractGatewayRoot("api.dadeyar.ir/v1beta"))

        val activeSettings = AppSettings(
            aiProviderType = AiProviderType.OPENAI_COMPATIBLE,
            aiCustomBaseUrl = "https://api.dadeyar.ir/v1",
            aiApiKey = "dd-test-key",
            useGatewayRelay = true
        )
        val relay = GatewayRelayConfig.fromSettings(activeSettings)
        assertTrue(relay.isActive)
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/elevenlabs/v1/voices",
            relay.elevenLabsUrl("https://api.elevenlabs.io", "/v1/voices")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/meta/v21.0/12345/media",
            relay.metaGraphUrl("12345/media")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/media/upload",
            relay.mediaUploadUrl("")
        )
        assertEquals(
            "https://custom.cdn.ir/up",
            relay.mediaUploadUrl("https://custom.cdn.ir/up")
        )

        // When relay is OFF, original direct public URLs are preserved
        val directRelay = GatewayRelayConfig.fromSettings(activeSettings.copy(useGatewayRelay = false))
        assertFalse(directRelay.isActive)
        assertEquals("https://graph.facebook.com/v21.0/12345/media", directRelay.metaGraphUrl("12345/media"))
        assertEquals("https://tmpfiles.org/api/v1/upload", directRelay.mediaUploadUrl(""))
        assertEquals("https://api.elevenlabs.io/v1/voices", directRelay.elevenLabsUrl("https://api.elevenlabs.io", "/v1/voices"))
    }

    @Test
    fun syncMainAiToRelayUsesMainAiCredentialsAndPreservesManualOverrideWhenDisabled() {
        val synced = AppSettings(
            aiCustomBaseUrl = "https://main.dadeyar.ir/v1/chat/completions",
            aiApiKey = "main-key-123",
            relayBaseUrl = "https://old-relay.example.com",
            relayApiKey = "old-relay-key",
            syncMainAiToRelay = true,
            useGatewayRelay = true
        )
        val syncedCfg = GatewayRelayConfig.fromSettings(synced)
        assertTrue(syncedCfg.isActive)
        assertEquals("https://main.dadeyar.ir", syncedCfg.gatewayRoot)
        assertEquals("main-key-123", syncedCfg.apiKey)

        val separate = synced.copy(syncMainAiToRelay = false)
        val separateCfg = GatewayRelayConfig.fromSettings(separate)
        assertTrue(separateCfg.isActive)
        assertEquals("https://old-relay.example.com", separateCfg.gatewayRoot)
        assertEquals("old-relay-key", separateCfg.apiKey)
    }

    @Test
    fun parseCapabilitiesSummaryReadsNestedLimits() {
        val jsonOk = """
            {
              "ok": true,
              "relays": {},
              "limits": {
                "max_upload_bytes": 26214400,
                "media_ttl_seconds": 7200,
                "stage_dir_cap_bytes": 419430400
              }
            }
        """.trimIndent()
        val summaryOk = GatewayRelayConfig.parseCapabilitiesSummary(jsonOk, "https://api.dadeyarsolutions.ir")
        assertTrue(summaryOk.contains("رله امن گیت‌وی فعال است"))
        assertTrue(summaryOk.contains("سقف آپلود: 25MB"))
        assertTrue(summaryOk.contains("نگهداری فایل: 2h"))

        val jsonMin = """{"ok": true, "limits": {"max_upload_bytes": 10485760, "media_ttl_seconds": 3600}}"""
        val summaryMin = GatewayRelayConfig.parseCapabilitiesSummary(jsonMin, "https://api.dadeyarsolutions.ir")
        assertTrue(summaryMin.contains("سقف آپلود: 10MB"))
        assertTrue(summaryMin.contains("نگهداری فایل: 1h"))
    }

    @Test
    fun friendlyHttpErrorExtractsDetailAndErrorMessageFor429And502() {
        val err429 = AiProviderService.friendlyHttpError(429, """{"detail": "RPM limit exceeded"}""")
        assertTrue(err429.contains("429"))
        assertTrue(err429.contains("RPM limit exceeded"))

        val err502 = AiProviderService.friendlyHttpError(502, """{"error": {"message": "Upstream pool busy"}}""")
        assertTrue(err502.contains("502"))
        assertTrue(err502.contains("Upstream pool busy"))

        val err504Html = AiProviderService.friendlyHttpError(504, "<!DOCTYPE html><html><head><title>504</title></head></html>")
        assertTrue(err504Html.contains("504"))
        assertFalse(err504Html.contains("<html"))
        assertFalse(err504Html.contains("DOCTYPE"))
    }

    @Test
    fun edgeTtsAndGeminiAudioPayloadsMapVoicesIndependently() {
        val edgePayload = EdgeTtsService.buildSpeechPayload(
            model = "edge-tts",
            inputText = "سَلام و عَرضِ اَدَب",
            voice = "fa-IR-DilaraNeural",
            speed = 1.0f
        )
        assertTrue(edgePayload.contains("\"model\":\"edge-tts\"") || edgePayload.contains("\"model\": \"edge-tts\""))
        assertTrue(edgePayload.contains("fa-IR-DilaraNeural"))

        val gemPayload = GeminiAudioTtsService.buildGeminiAudioPayload(
            text = "عطر لوکس تهرانی",
            voiceConfig = com.dadeyar.studio.data.VoiceConfig(geminiVoice = GeminiVoice.DESPINA)
        )
        assertTrue(gemPayload.contains("responseModalities"))
        assertTrue(gemPayload.contains("AUDIO"))
        assertTrue(gemPayload.contains("Despina"))
    }

    @Test
    fun videoApiResponseParsingAndRelativeMediaUrlResolution() {
        val queued = MultiSourceVideoGenerator.parseVideoApiResponse("""{"task_id": "vid_123", "status": "queued"}""")
        assertEquals("vid_123", queued.taskId)
        assertEquals(null, queued.videoUrl)

        val completed = MultiSourceVideoGenerator.parseVideoApiResponse(
            """{"task_id": "vid_123", "status": "completed", "video_url": "/v1/relay/media/out.mp4"}"""
        )
        assertEquals("/v1/relay/media/out.mp4", completed.videoUrl)
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1/relay/media/out.mp4",
            MultiSourceVideoGenerator.resolveMediaDownloadUrl("/v1/relay/media/out.mp4", "https://api.dadeyarsolutions.ir/v1")
        )
    }

    @Test
    fun newEmptyMotionProjectDefaultsToEdgeTtsIranian() {
        val proj = SampleMotionProjects.createEmptyManualProject("تست")
        assertEquals(MotionVoiceSource.EDGE_TTS_IRANIAN, proj.voiceSource)
    }

    @Test
    fun elevenLabsEndpointAndPayloadBuildersSupportRelayAndDirect() {
        val relayed = AppSettings(
            useGatewayRelay = true,
            aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
            aiApiKey = "dy-key",
            elevenLabsApiKey = "sk_el_123",
            elevenLabsUseGatewayRelay = true
        )
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1/relay/elevenlabs/v1/text-to-speech/voice42?output_format=mp3_44100_128",
            ElevenLabsService.buildEndpoint(relayed, "/v1/text-to-speech/voice42?output_format=mp3_44100_128")
        )

        val direct = relayed.copy(elevenLabsUseGatewayRelay = false)
        assertEquals(
            "https://api.elevenlabs.io/v1/voices/add",
            ElevenLabsService.buildEndpoint(direct, "voices/add")
        )
        assertEquals(
            "https://api.elevenlabs.io/v1/voices/add",
            ElevenLabsService.buildEndpoint(direct.copy(elevenLabsBaseUrl = "https://api.elevenlabs.io"), "/v1/voices/add")
        )

        val payload = ElevenLabsService.buildTtsPayload("سلام و احترام", "eleven_multilingual_v2", 1.05f)
        assertTrue(payload.contains("eleven_multilingual_v2"))
        assertTrue(payload.contains("1.05"))
    }

    @Test
    fun multimodalPayloadValidationMatchesGatewayLimits() {
        // 4 JPEG frames pass cleanly
        val okFrames = List(4) { "image/jpeg" to "AAAA" }
        assertTrue(AiProviderService.validateMultimodalParts(okFrames).isSuccess)

        // 10 PNG/WEBP/GIF frames allowed; 11 exceeds max 10
        val tenFrames = List(10) { "image/webp" to "AAAA" }
        assertTrue(AiProviderService.validateMultimodalParts(tenFrames).isSuccess)
        val elevenFrames = List(11) { "image/png" to "AAAA" }
        assertTrue(AiProviderService.validateMultimodalParts(elevenFrames).isFailure)

        // Unsupported image MIME rejected
        assertTrue(AiProviderService.validateMultimodalParts(listOf("image/tiff" to "AAAA")).isFailure)

        // Single image > 10MB decoded rejected (~13.5M base64 chars -> >10MB)
        val hugeB64 = "A".repeat(14_000_000)
        assertTrue(AiProviderService.validateMultimodalParts(listOf("image/jpeg" to hugeB64)).isFailure)

        // Total decoded image limit > 25MB across multiple 9MB images rejected
        val nineMbB64 = "A".repeat(12_000_000) // ~9MB decoded each
        assertTrue(
            AiProviderService.validateMultimodalParts(
                listOf("image/jpeg" to nineMbB64, "image/jpeg" to nineMbB64, "image/jpeg" to nineMbB64)
            ).isFailure
        )

        // Audio <= 25MB allowed in gateway fallback
        assertTrue(AiProviderService.validateMultimodalParts(listOf("audio/wav" to nineMbB64)).isSuccess)
        assertEquals(12_000_000L, com.dadeyar.studio.network.StudioAiWorkflows.MAX_MULTIMODAL_AUDIO_BYTES)
    }

    @Test
    fun gatewayRateLimitRetryAfterAndBackoffMath() {
        val gateway429Json = """
            {
              "detail": "تعداد درخواست هم‌زمان مجاز (5) تکمیل شده است. زمان انتظار صف (20 ثانیه) به پایان رسید.",
              "reason": "concurrency_limit",
              "retry_after": 5,
              "queue_timeout_seconds": 20.0
            }
        """.trimIndent()
        val advice = com.dadeyar.studio.network.GatewayRateLimitSupport.parseRateLimitAdvice(
            retryAfterHeader = "5",
            rateLimitReasonHeader = "concurrency_limit",
            bodyStr = gateway429Json
        )
        assertEquals("concurrency_limit", advice.reason)
        assertEquals(5L, advice.retryAfterSeconds)
        assertEquals(20.0, advice.queueTimeoutSeconds ?: 0.0, 0.01)

        // Concurrency limit backs off progressively: 5s, 7s, 9s
        assertEquals(
            5_000L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(429, "5", "concurrency_limit", gateway429Json, 0)
        )
        assertEquals(
            7_000L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(429, "5", "concurrency_limit", gateway429Json, 1)
        )

        // RPM limit honors exact Retry-After header + 600ms cushion up to 65s
        assertEquals(
            24_600L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(429, "24", "rpm_limit", "{}", 0)
        )

        // Body fallback works when headers absent
        assertEquals(
            8_000L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(429, null, null, """{"retry_after": 8}""", 0)
        )

        // Transient 504 backoff scales cleanly (2s, 4s)
        assertEquals(
            2_000L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(504, null, null, "<!DOCTYPE html>", 0)
        )
        assertEquals(
            4_000L,
            com.dadeyar.studio.network.GatewayRateLimitSupport.computeRetryDelayMs(504, null, null, "", 1)
        )

        val friendly429 = AiProviderService.friendlyHttpError(429, gateway429Json)
        assertTrue(friendly429.contains("تعداد درخواست هم‌زمان مجاز (5)"))
        assertTrue(friendly429.contains("5 ثانیه"))
    }

    @Test
    fun geminiAudioRelayNormalizationAndSplitAuthHeaders() {
        // Non-Google gateway trailing /v1 normalizes to /v1beta; Google official /v1 stays intact
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1beta",
            AiProviderService.normalizeGeminiApiBase("https://api.dadeyarsolutions.ir/v1")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1",
            AiProviderService.normalizeGeminiApiBase("https://generativelanguage.googleapis.com/v1")
        )

        val relayCfg = GatewayRelayConfig.fromSettings(
            AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                useGatewayRelay = true
            )
        )
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1/relay/gemini/v1beta/models/gemini-2.5-flash-preview-tts:generateContent",
            relayCfg.geminiRestUrl("models/gemini-2.5-flash-preview-tts")
        )

        val capSummary = GatewayRelayConfig.parseCapabilitiesSummary(
            """{"ok":true,"relays":{"gemini_rest":"/v1/relay/gemini/{gem_path}"},"limits":{"max_upload_bytes":52428800,"media_ttl_seconds":7200}}""",
            "https://api.dadeyarsolutions.ir"
        )
        assertTrue(capSummary.contains("رله Gemini REST: فعال"))

        // 1) Personal AIza... key with Dadeyar gateway auto-routes through /v1/relay/gemini with split headers
        val personalOverRelay = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
            AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                geminiTtsApiKey = "AIzaSyPersonalTest"
            ),
            "gemini-2.5-flash-preview-tts"
        )
        assertTrue(personalOverRelay.usesGatewayRelay)
        assertTrue(personalOverRelay.usesPersonalUpstreamKey)
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1/relay/gemini/v1beta/models/gemini-2.5-flash-preview-tts:generateContent",
            personalOverRelay.url
        )
        assertEquals("Bearer dd_gateway", personalOverRelay.headers["Authorization"])
        assertEquals("AIzaSyPersonalTest", personalOverRelay.headers["X-Upstream-Goog-Api-Key"])

        // 2) Explicit relay toggle without personal key routes to /v1/relay/gemini for admin pool
        val poolOverRelay = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
            AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                geminiTtsUseGatewayRelay = true
            ),
            "gemini-2.5-pro-preview-tts"
        )
        assertTrue(poolOverRelay.usesGatewayRelay)
        assertFalse(poolOverRelay.usesPersonalUpstreamKey)
        assertEquals("Bearer dd_gateway", poolOverRelay.headers["Authorization"])
        assertFalse(poolOverRelay.headers.containsKey("X-Upstream-Goog-Api-Key"))

        // 3) Direct official Google REST never sends Authorization Bearer for AIza key
        val directGoogle = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
            AppSettings(
                geminiTtsBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
                geminiTtsApiKey = "AIzaSyDirectTest",
                geminiTtsUseGatewayRelay = false
            ),
            "gemini-2.5-flash-preview-tts"
        )
        assertFalse(directGoogle.usesGatewayRelay)
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=AIzaSyDirectTest",
            directGoogle.url
        )
        assertEquals("AIzaSyDirectTest", directGoogle.headers["x-goog-api-key"])
        assertFalse(directGoogle.headers.containsKey("Authorization"))

        // 4) Non-relay gateway passthrough normalizes /v1 -> /v1beta and must NOT send x-goog-api-key alongside Bearer
        val gatewayDirect = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
            AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                geminiTtsUseGatewayRelay = false
            ),
            "gemini-2.5-flash-preview-tts"
        )
        assertFalse(gatewayDirect.usesGatewayRelay)
        assertFalse(gatewayDirect.usesPersonalUpstreamKey)
        assertEquals(
            "https://api.dadeyarsolutions.ir/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=dd_gateway",
            gatewayDirect.url
        )
        assertEquals("Bearer dd_gateway", gatewayDirect.headers["Authorization"])
        assertFalse(gatewayDirect.headers.containsKey("x-goog-api-key"))
        assertFalse(gatewayDirect.headers.containsKey("X-Upstream-Goog-Api-Key"))
    }

    @Test
    fun unlimitedGeminiKeyPoolParsesMasksRotatesAndSkipsExhaustedKeysSilently() {
        com.dadeyar.studio.network.GeminiKeyPoolTracker.reset()
        try {
            val parsed = com.dadeyar.studio.network.ApiChannelResolver.parseMultiKeys(
                " \"AIzaSyKeyOne1111\"\n AIzaSyKeyTwo2222 , AIzaSyKeyThree3333;AIzaSyKeyOne1111،AIzaSyKeyFour4444 "
            )
            assertEquals(
                listOf("AIzaSyKeyOne1111", "AIzaSyKeyTwo2222", "AIzaSyKeyThree3333", "AIzaSyKeyFour4444"),
                parsed
            )

            assertEquals("AIzaSy••••••1111", com.dadeyar.studio.network.ApiChannelResolver.maskApiKey("AIzaSyKeyOne1111"))

            val settings = AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                geminiTtsApiKey = "AIzaSyKeyOne1111",
                geminiTtsApiKeys = listOf("AIzaSyKeyOne1111", "AIzaSyKeyTwo2222", "AIzaSyKeyThree3333")
            )
            val pool = com.dadeyar.studio.network.ApiChannelResolver.resolveExplicitGeminiKeyPool(settings)
            assertEquals(listOf("AIzaSyKeyOne1111", "AIzaSyKeyTwo2222", "AIzaSyKeyThree3333"), pool)

            // Per-key override cleanly updates X-Upstream-Goog-Api-Key without mutating Settings
            val secondReq = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
                settings,
                "gemini-2.5-flash-preview-tts",
                explicitKeyOverride = "AIzaSyKeyTwo2222"
            )
            assertTrue(secondReq.usesGatewayRelay)
            assertEquals("Bearer dd_gateway", secondReq.headers["Authorization"])
            assertEquals("AIzaSyKeyTwo2222", secondReq.headers["X-Upstream-Goog-Api-Key"])

            // Exhaust Key1 (RPM 429) -> tracker promotes Key2 first silently without dropping Key1 permanently
            val t0 = 1_000_000L
            com.dadeyar.studio.network.GeminiKeyPoolTracker.markFailure(
                "AIzaSyKeyOne1111",
                httpCode = 429,
                responseBody = """{"error":{"status":"RESOURCE_EXHAUSTED","message":"Rate limit per minute"}}""",
                nowMs = t0
            )
            assertTrue(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyInCooldown("AIzaSyKeyOne1111", t0 + 1_000L))
            val afterFirstFail = com.dadeyar.studio.network.GeminiKeyPoolTracker.orderKeys(pool, t0 + 1_000L)
            assertEquals(listOf("AIzaSyKeyTwo2222", "AIzaSyKeyThree3333", "AIzaSyKeyOne1111"), afterFirstFail)

            // Key3 succeeds after Key2 hits daily quota -> sticky rotation starts on healthy Key3 next time
            com.dadeyar.studio.network.GeminiKeyPoolTracker.markFailure(
                "AIzaSyKeyTwo2222",
                httpCode = 429,
                responseBody = """{"error":{"message":"Quota exceeded for requests per day"}}""",
                nowMs = t0 + 2_000L
            )
            com.dadeyar.studio.network.GeminiKeyPoolTracker.markSuccess("AIzaSyKeyThree3333")
            val nextOrder = com.dadeyar.studio.network.GeminiKeyPoolTracker.orderKeys(pool, t0 + 10_000L)
            assertEquals("AIzaSyKeyThree3333", nextOrder.first())
            // RPM cooldown on Key1 (65s) expires while daily cooldown on Key2 (15m) stays active
            val afterRpmExpiry = com.dadeyar.studio.network.GeminiKeyPoolTracker.orderKeys(pool, t0 + 70_000L)
            assertFalse(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyInCooldown("AIzaSyKeyOne1111", t0 + 70_000L))
            assertTrue(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyInCooldown("AIzaSyKeyTwo2222", t0 + 70_000L))
            assertEquals(listOf("AIzaSyKeyThree3333", "AIzaSyKeyOne1111", "AIzaSyKeyTwo2222"), afterRpmExpiry)

            assertTrue(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyOrQuotaFailure(429, "{}"))
            assertTrue(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyOrQuotaFailure(400, "API_KEY_INVALID"))
            assertFalse(com.dadeyar.studio.network.GeminiKeyPoolTracker.isKeyOrQuotaFailure(404, "Model not found"))
        } finally {
            com.dadeyar.studio.network.GeminiKeyPoolTracker.reset()
        }
    }

    @Test
    fun supportsModernAqGoogleKeysAndGuardsMisplacedKeysInModelFields() {
        val aqReq = com.dadeyar.studio.network.ApiChannelResolver.resolveGeminiAudioRequest(
            AppSettings(
                aiCustomBaseUrl = "https://api.dadeyarsolutions.ir/v1",
                aiApiKey = "dd_gateway",
                geminiTtsApiKeys = listOf("AQ.Ab8RN6DummyUnitTestKey12345")
            ),
            "gemini-2.5-flash-preview-tts"
        )
        assertTrue(aqReq.usesGatewayRelay)
        assertTrue(aqReq.usesPersonalUpstreamKey)
        assertEquals("Bearer dd_gateway", aqReq.headers["Authorization"])
        assertEquals("AQ.Ab8RN6DummyUnitTestKey12345", aqReq.headers["X-Upstream-Goog-Api-Key"])

        assertTrue(AiProviderService.looksLikeApiKey("AQ.Ab8RN6DummyUnitTestKey12345"))
        assertTrue(AiProviderService.looksLikeApiKey("AIzaSyDummyKey1234567890"))
        assertFalse(AiProviderService.looksLikeApiKey("whisper-1"))
        assertFalse(AiProviderService.looksLikeApiKey("gemini-4-hydrogen-high"))
        assertFalse(AiProviderService.looksLikeApiKey("gemini-3.5-flash-lite"))

        val audioChan = com.dadeyar.studio.network.ApiChannelResolver.resolveAudioChannel(
            AppSettings(aiSttModelName = "AQ.Ab8RN6DummyUnitTestKey12345")
        )
        assertEquals("whisper-1", audioChan.model)

        assertTrue(
            com.dadeyar.studio.network.GatewayRateLimitSupport.isLongQuotaLockout(
                """{"detail":"You have exceeded your ZeroGPU quota (90s requested vs. 83s left)."}"""
            )
        )
        assertFalse(
            com.dadeyar.studio.network.GatewayRateLimitSupport.isLongQuotaLockout(
                """{"detail":"concurrency_limit","reason":"concurrency_limit","retry_after":5}"""
            )
        )
    }

    @Test
    fun cleanPersianHarakatSanitizerEdgeTtsProsodyAndDubbingSyncBudgetWorkTogether() {
        // 1) Broken LLM harakat on verbs (like کُردَن / کُردُن) is cleaned while standard tanwin stays intact
        val broken = "سفرها زیاد شُدُن و پرواز کُردُن خیلی راحت‌تر شده؛ حتماً امتحان کنید."
        val sanitized = com.dadeyar.studio.engine.PersianSpeechNormalizer.sanitizeBrokenHarakat(broken)
        assertFalse(sanitized.contains('\u064F'))
        assertTrue(sanitized.contains("شدن"))
        assertTrue(sanitized.contains("کردن"))
        assertTrue(sanitized.contains("حتماً"))

        // 2) Edge-TTS prosody converts %, colons, parentheses and long-clause conjunctions smoothly
        val rawEdge = "تخفیف 25% (فقط امروز): فروش پروازها افزایش پیدا کرد اما ظرفیت رو به اتمام است."
        val edgeReady = com.dadeyar.studio.engine.PersianSpeechNormalizer.prepareForEdgeTts(rawEdge)
        assertTrue(edgeReady.contains("25 درصد"))
        assertFalse(edgeReady.contains(":"))
        assertFalse(edgeReady.contains("("))
        assertTrue(edgeReady.contains("، اما"))

        // 3) Dubbing word budget catches 18->6 truncation (-1), verbose overflow (+1), and passes balanced segments
        val shortTruncated = listOf(
            com.dadeyar.studio.data.DubSegment(
                startSec = 0.2f,
                endSec = 7.6f,
                originalText = "Quick update global travel surges as updated visa policies boost tourism and airlines report record bookings this month",
                translatedText = "سفرها زیاد شده، ویزاها آسون‌تر شده."
            )
        )
        assertEquals(-1, com.dadeyar.studio.network.StudioAiWorkflows.checkDubbingWordBudgetMismatch(shortTruncated, 7.9f))

        val balanced = listOf(
            com.dadeyar.studio.data.DubSegment(
                startSec = 0.2f,
                endSec = 7.6f,
                originalText = "Quick update global travel surges as updated visa policies boost tourism and airlines report record bookings this month",
                translatedText = "خبر فوری، سفرهای جهانی با قوانین جدید ویزا رونق گرفته و شرکت‌های هواپیمایی این ماه رکورد بلیت‌فروشی را شکسته‌اند."
            )
        )
        assertEquals(null, com.dadeyar.studio.network.StudioAiWorkflows.checkDubbingWordBudgetMismatch(balanced, 7.9f))

        val calibratedEdgeSpeed = com.dadeyar.studio.engine.DubTrackAssembler.computeCalibratedSpeechSpeed(
            balanced.first().translatedText,
            targetSlotSec = 7.4f,
            isEdgeTts = true
        )
        assertTrue(calibratedEdgeSpeed in 1.03f..1.24f)

        val closedLoopSpeed = com.dadeyar.studio.engine.DubTrackAssembler.computeClosedLoopCorrectionSpeed(
            currentSpeed = 1.08f,
            measuredAudioSec = 9.2f,
            targetSlotSec = 7.4f
        )
        assertTrue(closedLoopSpeed > 1.20f && closedLoopSpeed <= 1.32f)

        // 4) Low temperature emitted cleanly for deterministic translation
        val gemTemp = AiProviderService.buildGeminiTextPayload("sys", "hi", temperature = 0.2f)
        assertTrue(gemTemp.contains("\"temperature\": 0.2"))
        val oaTemp = AiProviderService.buildOpenAiPayload("gemini-4-hydrogen", "sys", "hi", temperature = 0.2f)
        assertTrue(oaTemp.contains("\"temperature\": 0.2"))
    }

    @Test
    fun v208FixesAudioOverrunBlankProjectsOptionalCtaGenderFilterSkillsMusicAndAgentRoundTrip() {
        // 1) Long Persian conjunction sentence passes Android-safe regex without lookbehind PatternSyntaxException
        val longSentence = "این محصول کیفیت بسیار بالایی در تولید محتوا دارد اما برای نتیجه بهتر باید نور مناسبی تنظیم کنید."
        val preparedEdge = com.dadeyar.studio.engine.PersianSpeechNormalizer.prepareForEdgeTts(longSentence)
        assertTrue(preparedEdge.contains("، اما"))

        // 2) Gemini voices cleanly filter by selected gender (FEMALE / MALE)
        val femaleVoices = GeminiVoice.entries.filter { it.gender == com.dadeyar.studio.data.VoiceGender.FEMALE }
        val maleVoices = GeminiVoice.entries.filter { it.gender == com.dadeyar.studio.data.VoiceGender.MALE }
        assertTrue(femaleVoices.isNotEmpty() && maleVoices.isNotEmpty())
        assertTrue(femaleVoices.none { it in maleVoices })

        // 3) MotionTimeline never cuts off voiceover (>20s supported too) and Commercial CTA/Outro are opt-in
        val sc1 = com.dadeyar.studio.motion.model.MotionSceneItem(
            id = "long-voice-1",
            orderIndex = 0,
            headline = "سکانس طولانی",
            durationSec = 4.0f
        )
        val tl = com.dadeyar.studio.motion.model.MotionTimeline.build(
            scenes = listOf(sc1),
            audioDurationBySceneIdSec = mapOf("long-voice-1" to 23.4f)
        )
        assertEquals(0.0f, tl.entries.first().startSec, 0.001f)
        assertTrue(tl.entries.first().voiceEndSec >= 23.69f)
        assertTrue(tl.totalDurationSec >= 23.95f)

        // Blank Motion Project starts completely raw without copied scenes or enabled CTA/Outro
        val blankMotion = com.dadeyar.studio.motion.model.SampleMotionProjects.createBlankMotionProject("پروژه خام")
        assertTrue(blankMotion.scenes.isEmpty())
        assertFalse(blankMotion.commentCta.enabled)
        assertFalse(blankMotion.resolveBrandOutro(com.dadeyar.studio.motion.model.BrandOutroConfig(enabled = false)).enabled)

        // Optional Commercial CTA / Brand Outro switches behave strictly per opt-in flag
        val optedOutCommercial = com.dadeyar.studio.data.StudioProject(
            name = "خام",
            ctaEnabled = false,
            ctaMessageFa = "متن قدیمی",
            ctaKeywordOrPhone = "۰۹۱۲",
            outroEnabled = false,
            outroBrandName = "برند",
            scenes = listOf(com.dadeyar.studio.data.SceneItem(id = "s1", durationSec = 5))
        )
        val optedOutSnapshot = com.dadeyar.studio.timeline.TimelineLayoutEngine.fromCommercialProject(
            project = optedOutCommercial,
            product = com.dadeyar.studio.data.ProductAsset(name = "p", enhancedPhotoPath = "/fake.jpg"),
            existingFilePaths = setOf("/fake.jpg")
        )
        assertEquals(1, optedOutSnapshot.blocks.size)
        assertEquals(com.dadeyar.studio.timeline.TimelineBlockKind.SCENE_CLIP, optedOutSnapshot.blocks.first().kind)

        // 4) LearnedVideoSkill preserves Theme vs Template separation and ParametricMusicEngine synthesizes valid WAV
        val customTheme = com.dadeyar.studio.motion.model.CustomThemeSpec(
            titleFa = "تم طلایی تست",
            accentPrimary = 0xFFE5C158,
            isLight = false
        )
        val musicRecipe = com.dadeyar.studio.motion.model.CustomMusicRecipe(titleFa = "تراک تست", bpm = 110.0)
        val stereoPcm = com.dadeyar.studio.engine.ParametricMusicEngine.generateStereo44100(musicRecipe, 2.0f)
        assertEquals(44100 * 2 * 2, stereoPcm.size)
        assertTrue(stereoPcm.any { kotlin.math.abs(it.toInt()) > 50 })

        val skill = com.dadeyar.studio.motion.model.LearnedVideoSkill(
            nameFa = "مهارت ریلز آموزشی",
            sourceVideoName = "ref.mp4",
            themeSpec = customTheme,
            templateBlueprint = com.dadeyar.studio.motion.model.SkillTemplateBlueprint(
                nameFa = "قالب ۳ بخشی",
                slots = listOf(
                    com.dadeyar.studio.motion.model.SkillTemplateSlot(
                        orderIndex = 0,
                        roleNameFa = "قلاب",
                        template = com.dadeyar.studio.motion.model.SceneTemplate.KINETIC_BIG_HOOK,
                        headlineHintFa = "شروع جذاب",
                        recommendedDurationSec = 4.2f
                    )
                )
            ),
            musicRecipe = musicRecipe
        )
        val jsonFormatter = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val bundleJson = jsonFormatter.encodeToString(
            com.dadeyar.studio.motion.model.SkillExchangeBundle.serializer(),
            com.dadeyar.studio.motion.model.SkillExchangeBundle(skill = skill)
        )
        val decodedSkill = jsonFormatter.decodeFromString(
            com.dadeyar.studio.motion.model.SkillExchangeBundle.serializer(),
            bundleJson
        ).skill
        assertEquals("تم طلایی تست", decodedSkill.themeSpec.titleFa)
        assertEquals(1, decodedSkill.templateBlueprint.slots.size)

        // 5) AgentSession <-> MotionProject round-trip preserves theme, music, and linkedAgentSessionId
        val orchestrator = com.dadeyar.studio.network.AgentOrchestrator(AiProviderService(), GeminiTtsService())
        val agentSession = com.dadeyar.studio.motion.model.AgentSession(
            title = "کمپین ایجنت",
            userPrompt = "معرفی سرویس",
            useCustomTheme = true,
            customTheme = customTheme,
            musicMode = com.dadeyar.studio.motion.model.AgentMusicMode.CUSTOM_COMPOSED,
            customMusicRecipe = musicRecipe,
            scenes = listOf(
                com.dadeyar.studio.motion.model.AgentSceneDraft(
                    headline = "سکانس ۱",
                    narrationText = "سلام به همه",
                    durationSec = 6.0f
                )
            )
        )
        val motionProj = orchestrator.toMotionProject(agentSession)
        assertEquals(agentSession.id, motionProj.linkedAgentSessionId)
        assertEquals("تم طلایی تست", motionProj.customTheme?.titleFa)
        assertEquals("تراک تست", motionProj.customMusicRecipe?.titleFa)
        val returnedSession = orchestrator.syncBackFromMotionProject(
            agentSession,
            motionProj.copy(title = "کمپین ویرایش‌شده", showCaptions = false)
        )
        assertEquals("کمپین ویرایش‌شده", returnedSession.title)
        assertFalse(returnedSession.subtitlesEnabled)
    }
}
