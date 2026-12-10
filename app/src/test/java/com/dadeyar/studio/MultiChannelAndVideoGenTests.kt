package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.ApiChannelResolver
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.StudioHelpCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiChannelAndVideoGenTests {

    @Test
    fun apiChannelResolverInheritsOrOverridesIndependently() {
        val base = AppSettings(
            aiCustomBaseUrl = "https://api.dadeyar.ir/v1",
            aiApiKey = "sk-main-123"
        )
        val inheritedVid = ApiChannelResolver.resolveVideoChannel(base)
        assertFalse(inheritedVid.isSeparate)
        assertEquals("https://api.dadeyar.ir/v1", inheritedVid.baseUrl)
        assertEquals("sk-main-123", inheritedVid.apiKey)

        val inheritedImg = ApiChannelResolver.resolveImageChannel(base)
        assertFalse(inheritedImg.isSeparate)
        assertEquals("sk-main-123", inheritedImg.apiKey)

        val inheritedAud = ApiChannelResolver.resolveAudioChannel(base)
        assertFalse(inheritedAud.isSeparate)
        assertEquals("sk-main-123", inheritedAud.apiKey)

        val separated = base.copy(
            useSeparateVideoApi = true,
            videoApiBaseUrl = "https://kling.custom.ir/v1",
            videoApiKey = "sk-video-999",
            videoApiModelName = "kling-v2-master",
            useSeparateImageApi = true,
            imageApiBaseUrl = "https://flux.custom.ir/v1",
            imageApiKey = "sk-image-888",
            imageApiModelName = "flux-1.1-pro",
            useSeparateAudioApi = true,
            audioApiBaseUrl = "https://audio.custom.ir/v1",
            audioApiKey = "sk-audio-777"
        )
        val vid = ApiChannelResolver.resolveVideoChannel(separated)
        assertTrue(vid.isSeparate)
        assertEquals("https://kling.custom.ir/v1", vid.baseUrl)
        assertEquals("sk-video-999", vid.apiKey)
        assertEquals("kling-v2-master", vid.model)

        val img = ApiChannelResolver.resolveImageChannel(separated)
        assertTrue(img.isSeparate)
        assertEquals("https://flux.custom.ir/v1", img.baseUrl)
        assertEquals("sk-image-888", img.apiKey)
        assertEquals("flux-1.1-pro", img.model)

        val aud = ApiChannelResolver.resolveAudioChannel(separated)
        assertTrue(aud.isSeparate)
        assertEquals("https://audio.custom.ir/v1", aud.baseUrl)
        assertEquals("sk-audio-777", aud.apiKey)
    }

    @Test
    fun separatedEdgeAndGeminiAudioChannelsResolveIndependently() {
        val base = AppSettings(
            aiCustomBaseUrl = "https://api.dadeyar.ir/v1",
            aiApiKey = "sk-main-123",
            edgeTtsBaseUrl = "https://edge.custom.ir/v1",
            edgeTtsApiKey = "sk-edge-111",
            edgeTtsModelName = "edge-tts",
            geminiTtsBaseUrl = "https://gemini.custom.ir/v1",
            geminiTtsApiKey = "sk-gem-222",
            geminiTtsModelName = "gemini-2.5-pro-preview-tts"
        )
        val edge = ApiChannelResolver.resolveEdgeTtsChannel(base)
        assertEquals("https://edge.custom.ir/v1", edge.baseUrl)
        assertEquals("sk-edge-111", edge.apiKey)
        assertEquals("edge-tts", edge.model)

        val gem = ApiChannelResolver.resolveGeminiAudioChannel(base)
        assertEquals("https://gemini.custom.ir/v1", gem.baseUrl)
        assertEquals("sk-gem-222", gem.apiKey)
        assertEquals("gemini-2.5-pro-preview-tts", gem.model)

        val el = ApiChannelResolver.resolveElevenLabsChannel(
            base.copy(elevenLabsApiKey = "sk_el_999", elevenLabsBaseUrl = "https://api.elevenlabs.io")
        )
        assertEquals("https://api.elevenlabs.io", el.baseUrl)
        assertEquals("sk_el_999", el.apiKey)
    }

    @Test
    fun videoAndImageEndpointBuildersAndResponseParsersWorkCleanly() {
        assertEquals(
            "https://api.dadeyar.ir/v1/videos/generations",
            MultiSourceVideoGenerator.buildVideoGenerationsEndpoint("https://api.dadeyar.ir/v1/chat/completions")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/videos/generations/job_42",
            MultiSourceVideoGenerator.buildVideoStatusEndpoint("https://api.dadeyar.ir", " job_42 ")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/images/generations",
            AiImageGeneratorService.buildImageGenerationsEndpoint("https://api.dadeyar.ir")
        )

        val syncVid = MultiSourceVideoGenerator.parseVideoApiResponse(
            """{"data":[{"url":"https://cdn.example.com/clip.mp4"}]}"""
        )
        assertEquals("https://cdn.example.com/clip.mp4", syncVid.videoUrl)

        val asyncVid = MultiSourceVideoGenerator.parseVideoApiResponse(
            """{"status":"queued","task_id":"task-987"}"""
        )
        assertEquals("task-987", asyncVid.taskId)

        val failedVid = MultiSourceVideoGenerator.parseVideoApiResponse(
            """{"status":"failed","error":"insufficient credits"}"""
        )
        assertEquals("insufficient credits", failedVid.failedError)

        val (b64, imgUrl) = AiImageGeneratorService.extractImageResultFromJson(
            """{"data":[{"b64_json":"AAAA","url":"https://img.example.com/a.png"}]}"""
        )
        assertEquals("AAAA", b64)
        assertEquals("https://img.example.com/a.png", imgUrl)
        assertEquals(3, VideoGenSource.entries.size)
    }

    @Test
    fun gatewayRelayRoutesMetaUploadAndElevenLabsCleanly() {
        val settings = AppSettings(
            useGatewayRelay = true,
            aiCustomBaseUrl = "https://api.dadeyar.ir/v1",
            aiApiKey = "sk-relay-key",
            elevenLabsUseGatewayRelay = true
        )
        val cfg = GatewayRelayConfig.fromSettings(settings)
        assertTrue(cfg.isActive)

        assertEquals(
            "https://api.dadeyar.ir/v1/relay/meta/v21.0/12345/media",
            cfg.metaGraphUrl("12345/media")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/media/upload",
            cfg.mediaUploadUrl("")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/elevenlabs/v1/voices",
            cfg.elevenLabsUrl("https://api.elevenlabs.io", "/v1/voices")
        )
    }

    @Test
    fun studioHelpCatalogCoversAllTopicsWithNonEmptyPersianGuidance() {
        HelpTopic.entries.forEach { topic ->
            val content = StudioHelpCatalog.entries[topic]
            assertNotNull("Missing HelpTopic entry for $topic", content)
            assertTrue("Empty title for $topic", content!!.titleFa.isNotBlank())
            assertTrue("Empty summary for $topic", content.summaryFa.isNotBlank())
            assertTrue("Empty steps for $topic", content.stepsFa.isNotEmpty())
            assertTrue("Empty tip for $topic", content.beginnerTipFa.isNotBlank())
        }
        assertTrue(StudioHelpCatalog.quickStartOrder.isNotEmpty())
    }
}
