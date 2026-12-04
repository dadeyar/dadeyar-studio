package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.DubTrackAssembler
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.StudioAiWorkflows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase2EnginesTests {

    @Test
    fun appSettingsUsesHuggingFaceOmniVoiceByDefaultAndParsesSse() {
        val settings = AppSettings()
        assertEquals("https://k2-fsa-omnivoice.hf.space", settings.omniVoiceSpaceUrl)

        val sse = """
            event: generating
            data: null

            event: complete
            data: [{"path": "/tmp/gradio/abc/out.wav", "url": "https://k2-fsa-omnivoice.hf.space/gradio_api/file=/tmp/gradio/abc/out.wav"}]
        """.trimIndent()
        val parsed = OmniVoiceSpaceService.parseSseCompleteAudioUrl(sse, settings.omniVoiceSpaceUrl)
        assertEquals("https://k2-fsa-omnivoice.hf.space/gradio_api/file=/tmp/gradio/abc/out.wav", parsed)
    }

    @Test
    fun aiProviderServiceBuildsMultiPartGeminiPayload() {
        val payload = AiProviderService.buildGeminiMultiPartsPayload(
            prompt = "Analyze frames",
            mediaParts = listOf("image/jpeg" to "AAA", "image/jpeg" to "BBB")
        )
        assertTrue(payload.contains("\"text\": \"Analyze frames\""))
        assertTrue(payload.contains("\"data\": \"AAA\""))
        assertTrue(payload.contains("\"data\": \"BBB\""))
    }

    @Test
    fun studioAiWorkflowsParsesDubSegmentsAndPresetsCleanly() {
        val dubRaw = """
            ```json
            [
              {"startSec": 0.5, "endSec": 3.8, "originalText": "Hello world", "translatedText": "سَلام دُنیا"},
              {"startSec": 4.0, "endSec": 7.5, "originalText": "Special choice", "translatedText": "یِک اِنتِخابِ خاص"}
            ]
            ```
        """.trimIndent()
        val segs = StudioAiWorkflows.parseDubSegmentsJson(dubRaw)
        assertEquals(2, segs.size)
        assertEquals(0.5f, segs[0].startSec, 0.01f)
        assertEquals("یِک اِنتِخابِ خاص", segs[1].translatedText)

        val envRaw = """
            {"name": "کافه مدرن", "descriptionFa": "نور گرم صبحگاهی", "flowPromptEn": "Modern warm cafe"}
        """.trimIndent()
        val env = StudioAiWorkflows.parseEnvironmentExtractJson(envRaw, "/tmp/env.jpg")
        assertEquals("کافه مدرن", env.name)
        assertEquals("الگو از ویدئو", env.sourceTag)
        assertEquals("/tmp/env.jpg", env.mediaPath)

        val charRaw = """
            {"name": "سارا", "gender": "FEMALE", "appearanceSummaryFa": "کت کرم", "flowPromptEn": "Portrait", "suggestedFlowVoice": "Despina"}
        """.trimIndent()
        val ch = StudioAiWorkflows.parseCharacterExtractJson(charRaw, "/tmp/char.jpg")
        assertEquals(VoiceGender.FEMALE, ch.gender)
        assertEquals("Despina", ch.assignedFlowVoice)

        val bundleRaw = """
            {"name": "آریا", "summaryFa": "کت مشکی", "portraitPromptEn": "P1", "bodyPromptEn": "B1", "suggestedFlowVoice": "Charon"}
        """.trimIndent()
        val bundle = StudioAiWorkflows.parseCharacterPromptBundleJson(bundleRaw, VoiceGender.MALE)
        assertEquals("P1", bundle.portraitPromptEn)
        assertEquals("B1", bundle.bodyPromptEn)
    }

    @Test
    fun dubTrackAssemblerShiftsOverlapsAndMixesAmbientSafely() {
        val tempOut = File.createTempFile("dub_test_", ".wav")
        try {
            val oneSecSpeech = WavUtils.WavData(44100, 1, ShortArray(44100) { 12000 })
            val origAmbient = ShortArray(44100 * 4) { 8000 }

            val dur = DubTrackAssembler.assembleDubTrack(
                totalDurationSec = 4.0f,
                segments = listOf(
                    0.5f to oneSecSpeech,
                    0.8f to oneSecSpeech // overlaps 0.5..1.5 -> must shift after 1.5 + 0.08
                ),
                originalMono44100 = origAmbient,
                keepAmbientBed = true,
                outWavFile = tempOut
            )
            assertTrue(dur >= 4.0f)
            val resultWav = WavUtils.readWav(tempOut)
            assertEquals(44100, resultWav.sampleRate)
            assertTrue(resultWav.samples.size >= 44100 * 4)
        } finally {
            tempOut.delete()
        }
    }

    @Test
    fun productImageEnhancerBuildsMultiAngleFlowPrompt() {
        val prompt = ProductImageEnhancer.buildFlowProductStudioPrompt(
            productName = "Blue Lady",
            angleCount = 3,
            aspectRatio = AspectRatio.LANDSCAPE_16_9
        )
        assertTrue(prompt.contains("3 uploaded photos"))
        assertTrue(prompt.contains("Blue Lady"))
        assertTrue(prompt.contains("horizontal 16:9 widescreen"))
        assertTrue(prompt.contains("100% faithfully"))
    }
}
