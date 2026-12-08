package com.dadeyar.studio

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiThinkingEffort
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.engine.ColabNotebookHelper
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.GradioSseParser
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import com.dadeyar.studio.network.SeedVcService
import okhttp3.Request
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

        assertEquals("nova", GeminiTtsService.mapToOpenAiVoice(GeminiVoice.DESPINA))
        assertEquals("onyx", GeminiTtsService.mapToOpenAiVoice(GeminiVoice.CHARON))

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
            "https://api.dadeyar.ir/v1/relay/hf/spaces?search=omnivoice&sort=likes&direction=-1&limit=12",
            relay.hfSpacesSearchUrl("omnivoice", 12)
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/hf-space/k2-fsa-omnivoice/gradio_api/call/_clone_fn",
            relay.rewriteHfSpaceUrl("https://k2-fsa-omnivoice.hf.space/gradio_api/call/_clone_fn")
        )
        // Idempotent when already rewritten by server SSE
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/hf-space/k2-fsa-omnivoice/gradio_api/file=abc.wav",
            relay.rewriteHfSpaceUrl("https://api.dadeyar.ir/v1/relay/hf-space/k2-fsa-omnivoice/gradio_api/file=abc.wav")
        )
        assertEquals(
            "https://k2-fsa-omnivoice.hf.space",
            GatewayRelayConfig.extractOriginalHfSubdomainUrl("https://api.dadeyar.ir/v1/relay/hf-space/k2-fsa-omnivoice/gradio_api/info")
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
    fun parseCapabilitiesSummaryReadsNestedLimitsAndHfTokenStatus() {
        val jsonOk = """
            {
              "ok": true,
              "hf_token_configured": true,
              "relays": {},
              "limits": {
                "max_upload_bytes": 26214400,
                "media_ttl_seconds": 7200,
                "stage_dir_cap_bytes": 419430400
              }
            }
        """.trimIndent()
        val summaryOk = GatewayRelayConfig.parseCapabilitiesSummary(jsonOk, "https://api.dadeyarsolutions.ir")
        assertTrue(summaryOk.contains("HF_TOKEN/ZeroGPU فعال ✅"))
        assertTrue(summaryOk.contains("سقف آپلود: 25MB"))
        assertTrue(summaryOk.contains("نگهداری فایل: 2h"))

        val jsonNoToken = """{"ok": true, "hf_token_configured": false, "limits": {"max_upload_bytes": 10485760, "media_ttl_seconds": 3600}}"""
        val summaryNoToken = GatewayRelayConfig.parseCapabilitiesSummary(jsonNoToken, "https://api.dadeyarsolutions.ir")
        assertTrue(summaryNoToken.contains("HF_TOKEN روی سرور تنظیم نشده ⚠️"))
        assertTrue(summaryNoToken.contains("سقف آپلود: 10MB"))
        assertTrue(summaryNoToken.contains("نگهداری فایل: 1h"))
    }

    @Test
    fun friendlyHttpErrorExtractsDetailAndErrorMessageFor429And502() {
        val err429 = AiProviderService.friendlyHttpError(429, """{"detail": "RPM limit exceeded"}""")
        assertTrue(err429.contains("429"))
        assertTrue(err429.contains("RPM limit exceeded"))

        val err502 = AiProviderService.friendlyHttpError(502, """{"error": {"message": "Upstream pool busy"}}""")
        assertTrue(err502.contains("502"))
        assertTrue(err502.contains("Upstream pool busy"))
    }

    @Test
    fun fluxInferPayloadMatchesSchnell6AndDev7Schemas() {
        val schnell = AiImageGeneratorService.buildFluxInferPayload("Luxury perfume bottle", 768, 1344, 6)
        assertEquals("""{"data": ["Luxury perfume bottle", 0, true, 768, 1344, 4]}""", schnell)

        val dev = AiImageGeneratorService.buildFluxInferPayload("Luxury perfume bottle", 1344, 768, 7)
        assertEquals("""{"data": ["Luxury perfume bottle", 0, true, 1344, 768, 3.5, 28]}""", dev)
    }

    @Test
    fun colabOneCellScriptMatchesClientContractAndT4Offload() {
        val script = ColabNotebookHelper.getOneCellColabScript()
        assertTrue(script.contains("\"status\": \"completed\""))
        assertTrue(script.contains("duration_sec: float"))
        assertTrue(script.contains("image_base64: str"))
        assertTrue(script.contains("enable_model_cpu_offload()"))
        assertTrue(script.contains("LTXImageToVideoPipeline.from_pipe"))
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
    fun newEmptyMotionProjectDefaultsToGeminiTts() {
        val proj = SampleMotionProjects.createEmptyManualProject("تست")
        assertEquals(MotionVoiceSource.GEMINI_TTS, proj.voiceSource)
    }

    @Test
    fun gradioQueueParserUnmasksZeroGpuQuotaAndExtractsAudioUrl() {
        val quotaSse = """
            data: {"msg":"estimation","rank":0}
            data: {"msg":"process_completed","output":{"error":"You have exceeded your ZeroGPU runs limit."},"success":false,"title":"ZeroGPU quota exceeded"}
        """.trimIndent()
        val quotaRes = GradioSseParser.parseGradioQueueData(quotaSse, "https://plachta-seed-vc.hf.space")
        assertTrue(quotaRes.errorMessage?.contains("ZeroGPU") == true)

        val okSse = """
            data: {"msg":"process_completed","output":{"data":[{"url":"/file=/tmp/out.wav"},{"path":"/tmp/full.wav"}]},"success":true}
        """.trimIndent()
        val okRes = GradioSseParser.parseGradioQueueData(okSse, "https://plachta-seed-vc.hf.space")
        assertEquals("https://plachta-seed-vc.hf.space/gradio_api/file=/tmp/full.wav", okRes.mediaUrl)
    }

    @Test
    fun relayConfigForwardsPersonalHfTokenViaUpstreamAuth() {
        val cfg = GatewayRelayConfig(
            enabled = true,
            gatewayRoot = "https://api.dadeyarsolutions.ir",
            apiKey = "dy-key",
            hfAccessToken = "hf_personal_123"
        )
        val req = Request.Builder().url("https://api.dadeyarsolutions.ir/v1/relay/hf-space/plachta-seed-vc/config")
        cfg.applyAuthIfNeeded(req, "https://api.dadeyarsolutions.ir/v1/relay/hf-space/plachta-seed-vc/config")
        val built = req.build()
        assertEquals("Bearer dy-key", built.header("Authorization"))
        assertEquals("Bearer hf_personal_123", built.header("X-Upstream-Authorization"))
    }

    @Test
    fun seedVcPayloadEnablesSingingF0ConditionAndPitchShift() {
        val payload = SeedVcService.buildSeedVcPayload(
            srcPath = "/tmp/song.wav",
            refPath = "/tmp/rosha.wav",
            paramCount = 8,
            singingMode = true,
            autoF0Adjust = true,
            pitchShift = -2,
            diffusionSteps = 18
        )
        assertTrue(payload.contains("18, 1.0, 0.7, true, true, -2"))
        assertTrue(ColabNotebookHelper.getOneCellColabScript().contains("/api/voice-convert"))
    }
}
