package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.KenBurnsStyle
import com.dadeyar.studio.data.VoiceEffectPreset
import com.dadeyar.studio.engine.BgmSynthesizer
import com.dadeyar.studio.engine.TimeSyncAudioEngine
import com.dadeyar.studio.engine.VoiceEffectsProcessor
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import com.dadeyar.studio.network.StudioAiWorkflows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class V15FixesAndEnginesTests {

    @Test
    fun chunkedSttWindowsSplitLongOrLargeAudioToPreventGatewayTimeouts() {
        // Short 20s recording fits in 1 chunk
        val shortWindows = StudioAiWorkflows.computeSttChunkWindows(20f)
        assertEquals(1, shortWindows.size)
        assertEquals(0f to 20f, shortWindows[0])

        // 130s recording (~>20MB video/audio extract) splits cleanly into <=45s chunks
        val longWindows = StudioAiWorkflows.computeSttChunkWindows(130f, chunkSec = 45f)
        assertEquals(3, longWindows.size)
        assertEquals(0f to 45f, longWindows[0])
        assertEquals(45f to 90f, longWindows[1])
        assertEquals(90f to 130f, longWindows[2])
    }

    @Test
    fun timeSyncAudioEngineDoesNotSlowMotionStretchSilentOfflineClips() {
        val sampleRate = 44100
        val silent8s = ShortArray(sampleRate * 8) // 8s of silent offline video audio
        val speech25s = ShortArray((sampleRate * 2.5f).roundToInt()) { i ->
            (sin(2.0 * PI * 220.0 * i / sampleRate) * 12000.0).roundToInt().toShort()
        }
        assertFalse(TimeSyncAudioEngine.hasSpeech(silent8s))
        assertTrue(TimeSyncAudioEngine.hasSpeech(speech25s))

        val outWav = File.createTempFile("dadeyar_noslow_", ".wav")
        try {
            TimeSyncAudioEngine.replaceSpeechWindowKeepingSfx(silent8s, speech25s, outWav)
            val resultWav = WavUtils.readWav(outWav)
            // Count how many samples have audible energy (> 500): must stay ~2.5s, NOT stretched to 8s!
            val activeSamples = resultWav.samples.count { abs(it.toInt()) > 500 }
            val activeSec = activeSamples.toFloat() / sampleRate.toFloat()
            assertTrue("Expected natural <= 3.2s active speech, got ${activeSec}s", activeSec in 1.8f..3.2f)
        } finally {
            outWav.delete()
        }
    }

    @Test
    fun voiceEffectsProcessorAppliesSpeedAndAllFivePresetsCleanly() {
        val sampleRate = 44100
        val inSamples = ShortArray(sampleRate * 2) { i ->
            (sin(2.0 * PI * 320.0 * i / sampleRate) * 9000.0).roundToInt().toShort()
        }
        val inWav = File.createTempFile("dadeyar_fx_in_", ".wav")
        val outFast = File.createTempFile("dadeyar_fx_fast_", ".wav")
        val outPreset = File.createTempFile("dadeyar_fx_preset_", ".wav")
        try {
            WavUtils.writeWav(inWav, inSamples, sampleRate, 1)

            val fastRes = VoiceEffectsProcessor.applySpeedAndEffect(
                inputWav = inWav,
                outWav = outFast,
                speed = 1.25f,
                effect = VoiceEffectPreset.STUDIO_CRISP
            )
            assertTrue(fastRes.isSuccess)
            val fastDur = fastRes.getOrThrow()
            assertTrue("Expected ~1.6s at 1.25x, got $fastDur", fastDur in 1.4f..1.8f)

            VoiceEffectPreset.entries.forEach { preset ->
                val res = VoiceEffectsProcessor.applySpeedAndEffect(inWav, outPreset, 1.0f, preset)
                assertTrue("Preset $preset failed", res.isSuccess)
                val w = WavUtils.readWav(outPreset)
                assertTrue("Preset $preset silent", w.samples.any { abs(it.toInt()) > 100 })
            }
        } finally {
            inWav.delete()
            outFast.delete()
            outPreset.delete()
        }
    }

    @Test
    fun commercialTemplatesExpandedToTwentyPlusAndBgmHasTwelveStyles() {
        assertTrue("Expected >= 20 ad templates, got ${CommercialAdTemplates.ALL.size}", CommercialAdTemplates.ALL.size >= 20)
        assertEquals(CommercialAdTemplates.ALL.size, CommercialAdTemplates.ALL.map { it.id }.distinct().size)

        assertEquals(12, BgmStyle.entries.size)
        BgmStyle.entries.filter { it != BgmStyle.NONE }.forEach { style ->
            val pcm = BgmSynthesizer.generateMono44100(style, 1.5f)
            assertTrue("BGM $style should be non-silent", pcm.any { abs(it.toInt()) > 50 })
        }
    }

    @Test
    fun kenBurnsSupportsAllSixOfflineCameraMotionsAndDetects422() {
        assertEquals(6, KenBurnsStyle.entries.size)
        assertTrue(KenBurnsStyle.DIAGONAL_DRIFT in KenBurnsStyle.entries)
        assertTrue(KenBurnsStyle.HERO_BREATH in KenBurnsStyle.entries)

        assertTrue(
            AiProviderService.isBinaryUnsupportedError(
                "خطای سرور (422): ارائه‌دهنده متنی Antigravity CLI از فایل‌های چندرسانه‌ای باینری پشتیبانی نمی‌کند."
            )
        )
        assertFalse(AiProviderService.isBinaryUnsupportedError("timeout connecting to server"))
    }
}
