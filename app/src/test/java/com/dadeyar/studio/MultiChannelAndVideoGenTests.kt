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
    fun applyFreeDefaultsPresetSetsAllZeroKeyHfSpacesWithoutErasingUserKey() {
        val initial = AppSettings(
            aiCustomBaseUrl = "https://my-private-gateway.ir/v1",
            aiApiKey = "sk-user-secret-key",
            useSeparateVideoApi = true
        )
        val updated = ApiChannelResolver.applyFreeDefaultsPreset(initial)

        // Preserves main key and gateway URL
        assertEquals("https://my-private-gateway.ir/v1", updated.aiCustomBaseUrl)
        assertEquals("sk-user-secret-key", updated.aiApiKey)

        // Populates all 5 free HF Space URLs and flips preferences
        assertEquals(ApiChannelResolver.DEFAULT_OMNIVOICE_SPACE, updated.omniVoiceSpaceUrl)
        assertEquals(ApiChannelResolver.DEFAULT_SEEDVC_SPACE, updated.seedVcSpaceUrl)
        assertEquals(ApiChannelResolver.DEFAULT_HF_VIDEO_SPACE, updated.hfVideoSpaceUrl)
        assertEquals(ApiChannelResolver.DEFAULT_HF_IMAGE_SPACE, updated.hfImageSpaceUrl)
        assertEquals(ApiChannelResolver.DEFAULT_HF_WHISPER_SPACE, updated.hfWhisperSpaceUrl)
        assertTrue(updated.preferFreeHfImageGen)
        assertTrue(updated.preferFreeHfWhisperStt)
        assertEquals(VideoGenSource.HF_FREE_VIDEO_SPACE, updated.defaultVideoGenSource)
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
            "https://demo-tunnel.trycloudflare.com/health",
            MultiSourceVideoGenerator.buildColabHealthUrl("https://demo-tunnel.trycloudflare.com/")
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

        val sseBody = "event: complete\ndata: [{\"video\":{\"path\":\"/tmp/out.mp4\"}}]\n"
        assertEquals(
            "https://ltx.hf.space/gradio_api/file=/tmp/out.mp4",
            MultiSourceVideoGenerator.parseGradioVideoUrl(sseBody, "https://ltx.hf.space/")
        )

        val (b64, imgUrl) = AiImageGeneratorService.extractImageResultFromJson(
            """{"data":[{"b64_json":"AAAA","url":"https://img.example.com/a.png"}]}"""
        )
        assertEquals("AAAA", b64)
        assertEquals("https://img.example.com/a.png", imgUrl)
    }

    @Test
    fun gatewayRelayCoversFreeVideoImageAndWhisperSpaces() {
        val settings = AppSettings(
            useGatewayRelay = true,
            aiCustomBaseUrl = "https://api.dadeyar.ir/v1",
            aiApiKey = "sk-relay-key"
        )
        val cfg = GatewayRelayConfig.fromSettings(settings)
        assertTrue(cfg.isActive)

        assertEquals(
            "https://api.dadeyar.ir/v1/relay/hf-space/lightricks-ltx-video-distilled/gradio_api/call/predict",
            cfg.rewriteHfSpaceUrl("https://lightricks-ltx-video-distilled.hf.space/gradio_api/call/predict")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/hf-space/black-forest-labs-flux-1-schnell/gradio_api/call/infer",
            cfg.rewriteHfSpaceUrl("https://black-forest-labs-flux-1-schnell.hf.space/gradio_api/call/infer")
        )
        assertEquals(
            "https://api.dadeyar.ir/v1/relay/hf-space/hf-audio-whisper-large-v3-turbo",
            cfg.rewriteHfSpaceUrl("https://hf-audio-whisper-large-v3-turbo.hf.space")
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
