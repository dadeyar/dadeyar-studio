package com.dadeyar.studio

import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.DubTrackAssembler
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.EdgeTtsService
import com.dadeyar.studio.network.GeminiAudioTtsService
import com.dadeyar.studio.network.StudioAiWorkflows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

class Phase2EnginesTests {

    @Test
    fun appSettingsSeparatesEdgeTtsAndGeminiAudioEnginesAndNormalizesIranianPersian() {
        val settings = AppSettings()
        assertEquals(AiTtsMode.GEMINI_AUDIO, settings.aiTtsMode)
        assertEquals("edge-tts", settings.edgeTtsModelName)
        assertEquals("gemini-3.8-flash-tts", settings.geminiTtsModelName)
        assertFalse(settings.geminiTtsFallbackToEdge)

        val edgeCandidates = EdgeTtsService.buildEdgeTtsCandidates(settings.edgeTtsModelName, "سلام دنیا", GeminiVoice.DESPINA)
        assertEquals("edge-tts" to "fa-IR-DilaraNeural", edgeCandidates.first())

        val audioModels = GeminiAudioTtsService.buildModelCandidates(settings.geminiTtsModelName)
        assertTrue(audioModels.contains("gemini-3.8-flash-tts"))
        assertTrue(audioModels.contains("gemini-3.8-flash-lite-tts"))
        assertTrue(audioModels.contains("gemini-3.1-flash-tts-preview"))
        assertTrue(audioModels.contains("gemini-2.5-flash-preview-tts"))
        assertTrue(audioModels.contains("gemini-2.5-pro-preview-tts"))
        assertEquals("gemini-3.8-flash-tts", audioModels.first())
        // Legacy saved 2.5 default promotes live 3.8/3.1 Gemini TTS models first
        assertEquals(
            "gemini-3.8-flash-tts",
            GeminiAudioTtsService.buildModelCandidates("gemini-2.5-flash-preview-tts").first()
        )

        // Normalize Arabic forms + strip robotic harakat & semicolons for fluid Edge-TTS prosody
        val rawText = "عَطْرِ لاكْچِري، يكي از بِهْتَرين\u200Cها در كشور است؛ حتماً امتحان کنید\u200C."
        val prepared = PersianSpeechNormalizer.prepareForEdgeTts(rawText)
        assertFalse(prepared.contains('\u0652')) // no sukoon
        assertFalse(prepared.contains('\u064E')) // no fatha breaking Edge-TTS prosody
        assertFalse(prepared.contains('\u0650')) // no kasra breaking Edge-TTS prosody
        assertFalse(prepared.contains('\u064F')) // no damma breaking Edge-TTS prosody
        assertFalse(prepared.contains('؛')) // smooth commas replace jarring semicolons
        assertTrue(prepared.contains('\u064B')) // keeps natural adverbial tanwin on حتماً
        assertTrue(prepared.contains('ی'))
        assertTrue(prepared.contains('ک'))
        val midExclaim = PersianSpeechNormalizer.prepareForEdgeTts("خبر فوری! سفرهای جهانی رونق گرفت.")
        assertEquals("خبر فوری، سفرهای جهانی رونق گرفت.", midExclaim)

        val gemPrep = PersianSpeechNormalizer.prepareForGeminiAudio(rawText, VoiceConfig())
        assertTrue(gemPrep.contains("تهرانی") || gemPrep.contains("Iran"))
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

    @Test
    fun wavUtilsStreamingHeaderRejectsNonWavAndMeasuresDuration() {
        val fakeMp4 = File.createTempFile("fake_mp4_", ".mp4")
        val realWav = File.createTempFile("real_wav_", ".wav")
        try {
            fakeMp4.writeBytes(byteArrayOf(0, 0, 0, 24, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte()) + ByteArray(64))
            assertNull(WavUtils.readWavHeader(fakeMp4))
            assertEquals(0f, WavUtils.getWavDurationSec(fakeMp4), 0.001f)

            val samples = ShortArray(48000 * 2 * 3) { 1000 } // 3s stereo 48kHz
            WavUtils.writeWav(realWav, samples, sampleRate = 48000, channels = 2)
            val hdr = WavUtils.readWavHeader(realWav)!!
            assertEquals(48000, hdr.sampleRate)
            assertEquals(2, hdr.channels)
            assertEquals(16, hdr.bitsPerSample)
            assertEquals(3.0f, WavUtils.getWavDurationSec(realWav), 0.02f)
        } finally {
            fakeMp4.delete()
            realWav.delete()
        }
    }

    @Test
    fun streamingDubPipelineHandlesTrimDownsampleAndFileAssembly() {
        val origWav = File.createTempFile("orig_48k_", ".wav")
        val trimmedWav = File.createTempFile("trim_", ".wav")
        val down16kWav = File.createTempFile("down_16k_", ".wav")
        val segWav = File.createTempFile("seg_44k_", ".wav")
        val rawPcm = File.createTempFile("raw_pcm_", ".raw")
        val normWav = File.createTempFile("norm_wav_", ".wav")
        val mixedWav = File.createTempFile("mixed_dub_", ".wav")
        try {
            // 4 sec stereo 48kHz source
            val origStereo = ShortArray(48000 * 2 * 4) { 3000 }
            WavUtils.writeWav(origWav, origStereo, sampleRate = 48000, channels = 2)

            val trimDur = VideoAnalyzer.trimWavFile(origWav, trimmedWav, startSec = 1.0f, durationSec = 2.0f).getOrThrow()
            assertEquals(2.0f, trimDur, 0.05f)
            assertEquals(2.0f, WavUtils.getWavDurationSec(trimmedWav), 0.05f)

            VideoAnalyzer.downsampleWavTo16k(origWav, down16kWav, maxSeconds = 4f).getOrThrow()
            val hdr16 = WavUtils.readWavHeader(down16kWav)!!
            assertEquals(16000, hdr16.sampleRate)
            assertEquals(1, hdr16.channels)
            assertEquals(4.0f, WavUtils.getWavDurationSec(down16kWav), 0.1f)

            // Streaming normalize
            val oneSecBytes = ByteArray(44100 * 2) { 0x10 }
            FileOutputStream(rawPcm).use { it.write(oneSecBytes) }
            WavUtils.normalizeStreamingPcmFileToWav(rawPcm, 44100L, 4112, normWav, sampleRate = 44100)
            assertEquals(1.0f, WavUtils.getWavDurationSec(normWav), 0.02f)

            // Assemble dub track via file streaming
            WavUtils.writeWav(segWav, ShortArray(44100) { 12000 }, sampleRate = 44100, channels = 1)
            val totalDur = DubTrackAssembler.assembleDubTrackFromFile(
                totalDurationSec = 4.0f,
                segments = listOf(0.5f to segWav),
                originalWavFile = origWav,
                keepAmbientBed = true,
                outWavFile = mixedWav
            )
            assertEquals(4.0f, totalDur, 0.05f)
            assertEquals(4.0f, WavUtils.getWavDurationSec(mixedWav), 0.05f)
        } finally {
            origWav.delete(); trimmedWav.delete(); down16kWav.delete()
            segWav.delete(); rawPcm.delete(); normWav.delete(); mixedWav.delete()
        }
    }

    @Test
    fun concatWavFilesWithCrossfadeStitchesMultipleChunksCleanly() {
        val c1 = File.createTempFile("cc_1_", ".wav")
        val c2 = File.createTempFile("cc_2_", ".wav")
        val out = File.createTempFile("cc_out_", ".wav")
        try {
            val sr = 44100
            val oneSec = ShortArray(sr) { 1000 }
            WavUtils.writeWav(c1, oneSec, sampleRate = sr, channels = 1)
            WavUtils.writeWav(c2, ShortArray(sr) { 2000 }, sampleRate = sr, channels = 1)

            val dur = WavUtils.concatWavFilesWithCrossfade(listOf(c1, c2), out, crossfadeSec = 0.2f)
            assertTrue("Expected stitched duration around 1.8s, got $dur", dur in 1.75f..1.85f)
            val hdr = WavUtils.readWavHeader(out)
            assertEquals(44100, hdr?.sampleRate)
            assertEquals(1, hdr?.channels)
        } finally {
            c1.delete(); c2.delete(); out.delete()
        }
    }

    @Test
    fun dubTrackAssemblerStrictFitNeverExceedsVideoDurationWhenSegmentsOverflow() {
        val seg1 = File.createTempFile("strict_seg1_", ".wav")
        val seg2 = File.createTempFile("strict_seg2_", ".wav")
        val out = File.createTempFile("strict_dub_out_", ".wav")
        try {
            val sr = 44100
            // Each segment has 0.4s leading silence + 3.8s audible tone + 0.4s trailing silence = 4.6s
            fun makePaddedTone(): ShortArray {
                val total = (sr * 4.6f).toInt()
                val lead = (sr * 0.4f).toInt()
                val speechEnd = (sr * 4.2f).toInt()
                return ShortArray(total) { i ->
                    if (i in lead until speechEnd) 14000 else 0
                }
            }
            WavUtils.writeWav(seg1, makePaddedTone(), sampleRate = sr, channels = 1)
            WavUtils.writeWav(seg2, makePaddedTone(), sampleRate = sr, channels = 1)

            val outDur = DubTrackAssembler.assembleDubTrackFromFile(
                totalDurationSec = 6.0f,
                segments = listOf(0.0f to seg1, 3.0f to seg2),
                originalWavFile = null,
                keepAmbientBed = false,
                outWavFile = out,
                strictFitToTotalDuration = true
            )
            assertEquals(6.0f, outDur, 0.05f)
            assertEquals(6.0f, WavUtils.getWavDurationSec(out), 0.05f)
        } finally {
            seg1.delete(); seg2.delete(); out.delete()
        }
    }
}
