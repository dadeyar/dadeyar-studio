package com.dadeyar.studio

import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.engine.CommercialAudioAssembler
import com.dadeyar.studio.engine.TimeSyncAudioEngine
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.HuggingFaceSpaceResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class Phase3CommercialTests {

    @Test
    fun huggingFaceSpaceResolverFiltersRunningGradioSpacesAndParsesEndpoints() {
        val spacesApiJson = """
            [
              {"id": "Plachta/Seed-VC", "sdk": "gradio", "runtime": {"stage": "RUNNING"}},
              {"id": "user/Sleeping_VC", "sdk": "gradio", "runtime": {"stage": "PAUSED"}},
              {"id": "user/StaticSite", "sdk": "static", "runtime": {"stage": "RUNNING"}},
              {"id": "CustomHost/Seed.VC", "sdk": "gradio", "host": "https://custom-seed.hf.space", "runtime": {"stage": "RUNNING"}}
            ]
        """.trimIndent()
        val urls = HuggingFaceSpaceResolver.parseRunningGradioSpaceUrls(spacesApiJson)
        assertEquals(2, urls.size)
        assertEquals("https://plachta-seed-vc.hf.space", urls[0])
        assertEquals("https://custom-seed.hf.space", urls[1])

        val infoJson = """
            {
              "named_endpoints": {
                "/predict_v1": {"parameters": [1, 2, 3, 4, 5, 6]},
                "/convert_voice": {"parameters": [1, 2, 3]}
              }
            }
        """.trimIndent()
        val endpoints = HuggingFaceSpaceResolver.parseGradioNamedEndpoints(infoJson)
        assertTrue("/predict_v1" in endpoints)
        assertEquals(6, HuggingFaceSpaceResolver.countEndpointParameters(infoJson, "/predict_v1"))
    }

    @Test
    fun timeSyncAudioEngineDetectsSpeechWindowStretchesAndPreservesSfx() {
        val sr = TimeSyncAudioEngine.SAMPLE_RATE
        // 3s Flow audio: 0.0-1.0s quiet SFX (200), 1.0-2.2s loud speech (18000), 2.2-3.0s quiet SFX (200)
        val flowAudio = ShortArray(sr * 3) { i ->
            when {
                i in sr until (sr * 2.2).roundToInt() -> (sin(2.0 * PI * 220.0 * i / sr) * 18000).roundToInt().toShort()
                else -> (sin(2.0 * PI * 800.0 * i / sr) * 200).roundToInt().toShort()
            }
        }
        val (startSec, endSec) = TimeSyncAudioEngine.detectSpeechWindow(flowAudio)
        assertTrue("Expected start near 1.0, got $startSec", startSec in 0.9f..1.1f)
        assertTrue("Expected end near 2.2, got $endSec", endSec in 2.1f..2.3f)

        // New speech 0.8s -> stretched to fit ~1.2s window
        val newSpeech = ShortArray((sr * 0.8f).roundToInt()) { i ->
            (sin(2.0 * PI * 300.0 * i / sr) * 15000).roundToInt().toShort()
        }
        val stretched = TimeSyncAudioEngine.timeStretchWsola(newSpeech, (sr * 1.2f).roundToInt())
        assertEquals((sr * 1.2f).roundToInt(), stretched.size)

        val outFile = File.createTempFile("timesync_test_", ".wav")
        try {
            val dur = TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(flowAudio, newSpeech, outFile)
            assertEquals(3.0f, dur, 0.05f)
            val wav = WavUtils.readWav(outFile)
            assertEquals(sr, wav.sampleRate)
            assertEquals(sr * 3, wav.samples.size)
        } finally {
            outFile.delete()
        }
    }

    @Test
    fun commercialScenarioEngineParsesJsonAndEnforcesFlowPromptRules() {
        val raw = """
            ```json
            [
              {
                "title": "معرفی با محصول",
                "hasAction": true,
                "visualActionEn": "Sara sprays Blue Lady once near her wrist.",
                "dialogueFaDiacritized": "یِک پاف کافیه تا تَمومِ روز دِرَخشِش داشته باشی."
              },
              {
                "title": "دعوت نهایی",
                "hasAction": false,
                "visualActionEn": "Sara smiles warmly holding the bottle.",
                "dialogueFaDiacritized": "بلو لِیدی یِک اِنتِخابِ خاص بَرایِ هَر روز و هَر لَحظه‌یِ ماندِگارِ شُماست."
              }
            ]
            ```
        """.trimIndent()

        val scenesLipSync = CommercialScenarioEngine.parseCommercialScenarioJson(
            rawText = raw,
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            voiceModeIsFlowLipSync = true,
            characterDesc = "Sara",
            environmentDesc = "Luxury room",
            productName = "Blue Lady",
            characterVoice = "Despina"
        )
        assertEquals(2, scenesLipSync.size)
        assertTrue(scenesLipSync[0].flowShotPromptEn.contains("Despina"))
        assertTrue(scenesLipSync[0].flowShotPromptEn.contains("vertical 9:16"))

        val voiceOverPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
            shotIndex = 1,
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            characterDesc = "Sara",
            environmentDesc = "Luxury room",
            productName = "Blue Lady",
            visualActionEn = "She smiles.",
            dialogueFaDiacritized = "متن نریشن",
            voiceModeIsFlowLipSync = false
        )
        assertTrue(voiceOverPrompt.contains("No dialogue, no speech, mouth closed"))
        assertFalse(voiceOverPrompt.contains("Despina"))
        assertTrue(voiceOverPrompt.contains("horizontal 16:9 widescreen"))
        assertEquals(8, CommercialScenarioEngine.wordCountLimitForShot(true).last)
        assertEquals(15, CommercialScenarioEngine.wordCountLimitForShot(false).last)
    }

    @Test
    fun commercialAudioAssemblerMixesScenesAndAutoDuckedBgm() {
        val sr = CommercialAudioAssembler.SAMPLE_RATE
        val outFile = File.createTempFile("comm_master_", ".wav")
        try {
            val speech = ShortArray(sr * 2) { 10000 }
            val totalDur = CommercialAudioAssembler.assembleCommercialMasterWav(
                segmentClips = listOf(
                    1.0f to null,     // Intro
                    2.0f to speech,   // Shot 1
                    1.5f to null      // Outro
                ),
                bgmStyle = BgmStyle.LUXURY_WARM,
                outWavFile = outFile
            )
            assertEquals(4.5f, totalDur, 0.05f)
            val wav = WavUtils.readWav(outFile)
            assertEquals(sr, wav.sampleRate)
            assertTrue(wav.samples.size >= (sr * 4.4).roundToInt())
        } finally {
            outFile.delete()
        }
    }
}
