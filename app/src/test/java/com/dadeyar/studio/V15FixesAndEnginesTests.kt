package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.VoiceEffectPreset
import com.dadeyar.studio.engine.BgmSynthesizer
import com.dadeyar.studio.engine.TimeSyncAudioEngine
import com.dadeyar.studio.engine.VoiceEffectsProcessor
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.GradioSseParser
import com.dadeyar.studio.network.HuggingFaceSpaceResolver
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class V15FixesAndEnginesTests {

    @Test
    fun huggingFaceResolverParsesSpacesWithoutRuntimeStageAndUsesSubdomain() {
        val sampleHubJson = """
            [
              {"id":"openai/whisper","sdk":"gradio","subdomain":"openai-whisper"},
              {"id":"other/docker","sdk":"docker","subdomain":"other-docker"},
              {"id":"lightricks/ltx-video-distilled","sdk":"gradio","runtime":{"stage":"RUNNING"},"host":"https://lightricks-ltx-video-distilled.hf.space"},
              {"id":"sleeping/app","sdk":"gradio","runtime":{"stage":"SLEEPING"},"subdomain":"sleeping-app"}
            ]
        """.trimIndent()
        val urls = HuggingFaceSpaceResolver.parseRunningGradioSpaceUrls(sampleHubJson)
        assertEquals(
            listOf(
                "https://openai-whisper.hf.space",
                "https://lightricks-ltx-video-distilled.hf.space"
            ),
            urls
        )
    }

    @Test
    fun gradioSseParserHandlesMultiElementArraysAndErrorEvents() {
        // Seed-VC returns [stream_null, final_audio_file]
        val seedVcSse = """
            event: complete
            data: [null, {"url": "https://plachta-seed-vc.hf.space/gradio_api/file=/tmp/final_vc.wav"}]
        """.trimIndent()
        val parsedVc = GradioSseParser.parseGradioSse(seedVcSse, "https://plachta-seed-vc.hf.space")
        assertEquals("https://plachta-seed-vc.hf.space/gradio_api/file=/tmp/final_vc.wav", parsedVc.mediaUrl)

        // Nested video object + path
        val videoSse = """
            event: complete
            data: [{"video": {"path": "/tmp/ltx_out.mp4"}}, 42]
        """.trimIndent()
        val parsedVid = GradioSseParser.parseGradioSse(videoSse, "https://lightricks-ltx-video-distilled.hf.space/")
        assertEquals(
            "https://lightricks-ltx-video-distilled.hf.space/gradio_api/file=/tmp/ltx_out.mp4",
            parsedVid.mediaUrl
        )

        // Whisper text output
        val whisperSse = """
            event: complete
            data: ["سلام دنیا این یک تست فارسی است"]
        """.trimIndent()
        val parsedTxt = GradioSseParser.parseGradioSse(whisperSse, "https://openai-whisper.hf.space")
        assertEquals("سلام دنیا این یک تست فارسی است", parsedTxt.textValue)

        // ZeroGPU quota error translation
        val errSse = """
            event: error
            data: {"message": "You have exceeded your GPU quota (60s requested vs 12s left)."}
        """.trimIndent()
        val parsedErr = GradioSseParser.parseGradioSse(errSse, "https://lightricks-ltx-video-distilled.hf.space")
        assertNotNull(parsedErr.errorMessage)
        assertTrue(parsedErr.errorMessage!!.contains("سهمیه موقت GPU"))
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
    fun appSettingsV15DefaultsEnableFreeWhisperAndFluxAndDetect422() {
        val defaults = AppSettings()
        assertEquals("https://openai-whisper.hf.space", defaults.hfWhisperSpaceUrl)
        assertTrue(defaults.preferFreeHfWhisperStt)
        assertTrue(defaults.preferFreeHfImageGen)

        assertTrue(
            AiProviderService.isBinaryUnsupportedError(
                "خطای سرور (422): ارائه‌دهنده متنی Antigravity CLI از فایل‌های چندرسانه‌ای باینری پشتیبانی نمی‌کند."
            )
        )
        assertFalse(AiProviderService.isBinaryUnsupportedError("timeout connecting to server"))
    }

    @Test
    fun ltxVideoPayloadUsesEmptyStringsNotNullForFilepathsAndSseNullErrorIsHumanReadable() {
        val textPayload = MultiSourceVideoGenerator.buildLtxVideoPayload(
            promptEn = "Luxury perfume commercial of عطر جدید",
            uploadedRefPath = null,
            width = 512,
            height = 704
        )
        assertTrue(textPayload.contains("\"text-to-video\""))
        assertTrue(textPayload.contains("\"\", \"\", 704, 512"))
        assertFalse(textPayload.contains(", null,"))
        assertFalse(textPayload.contains("عطر"))

        val payload14 = MultiSourceVideoGenerator.buildLtxVideoPayload(
            promptEn = "Luxury perfume commercial",
            uploadedRefPath = null,
            width = 512,
            height = 704,
            paramCount = 14
        )
        assertTrue(payload14.endsWith("false]}"))

        val imgPayload = MultiSourceVideoGenerator.buildLtxVideoPayload(
            promptEn = "Perfume splash",
            uploadedRefPath = "/tmp/gradio/ref.jpg",
            width = 512,
            height = 704
        )
        assertTrue(imgPayload.contains("\"image-to-video\""))
        assertTrue(imgPayload.contains("gradio.FileData"))
        assertTrue(imgPayload.contains("/tmp/gradio/ref.jpg"))
        assertFalse(imgPayload.contains(", null,"))

        val sseNullErr = GradioSseParser.parseGradioSse(
            "event: error\ndata: null\n",
            "https://lightricks-ltx-video-distilled.hf.space"
        )
        assertTrue(sseNullErr.errorMessage != null)
        assertFalse(sseNullErr.errorMessage!!.contains("null", ignoreCase = true))

        val sseJsonNullErr = GradioSseParser.parseGradioSse(
            "event: error\ndata: {\"error\": null}\n",
            "https://virwirl-ltx-2-5-pixel-video-upscaler.hf.space"
        )
        assertTrue(sseJsonNullErr.errorMessage != null)
        assertFalse(sseJsonNullErr.errorMessage!!.contains("null", ignoreCase = true))
        assertFalse(sseJsonNullErr.errorMessage!!.contains("{"))
    }
}
