package com.dadeyar.studio

import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiThinkingEffort
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiTtsService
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
}
