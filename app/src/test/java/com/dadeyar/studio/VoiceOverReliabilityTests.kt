package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.MissingPersianOfflineVoiceException
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.engine.MotionVoiceSynthesizer
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class VoiceOverReliabilityTests {

    @Test
    fun detectAudioExtensionSniffsMpegWavOggFlacAndContentType() {
        val mpeg2Frame = byteArrayOf(0xFF.toByte(), 0xF3.toByte(), 0x64.toByte(), 0xC4.toByte(), 0x00)
        assertEquals("mp3", WavUtils.detectAudioExtension(mpeg2Frame, "application/octet-stream"))

        val id3Mp3 = "ID3\u0003\u0000".toByteArray(Charsets.US_ASCII)
        assertEquals("mp3", WavUtils.detectAudioExtension(id3Mp3))

        val riffWav = "RIFF\u0024\u0000\u0000\u0000WAVE".toByteArray(Charsets.US_ASCII)
        assertEquals("wav", WavUtils.detectAudioExtension(riffWav))

        val oggBytes = "OggS\u0000\u0002".toByteArray(Charsets.US_ASCII)
        assertEquals("ogg", WavUtils.detectAudioExtension(oggBytes))

        val flacBytes = "fLaC\u0000\u0000".toByteArray(Charsets.US_ASCII)
        assertEquals("flac", WavUtils.detectAudioExtension(flacBytes))

        val m4aBytes = byteArrayOf(0, 0, 0, 24, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 'M'.code.toByte(), '4'.code.toByte(), 'A'.code.toByte(), ' '.code.toByte())
        assertEquals("m4a", WavUtils.detectAudioExtension(m4aBytes))

        assertEquals("mp3", WavUtils.detectAudioExtension(byteArrayOf(1, 2, 3, 4), "audio/mpeg"))
    }

    @Test
    fun isLikelyJsonOrTextErrorDetectsJsonAndHtmlButAllowsBinaryAudio() {
        assertTrue(WavUtils.isLikelyJsonOrTextError("  {\"detail\":\"quota exceeded\"}".toByteArray()))
        assertTrue(WavUtils.isLikelyJsonOrTextError("<html>502 Bad Gateway</html>".toByteArray()))
        assertTrue(WavUtils.isLikelyJsonOrTextError(byteArrayOf()))

        val mpeg2Frame = byteArrayOf(0xFF.toByte(), 0xF3.toByte(), 0x64.toByte(), 0xC4.toByte())
        assertFalse(WavUtils.isLikelyJsonOrTextError(mpeg2Frame))

        val riffWav = WavUtils.buildWavHeaderBytes(1000L, 44100, 1)
        assertFalse(WavUtils.isLikelyJsonOrTextError(riffWav))
    }

    @Test
    fun analyzeWavAudioRejectsShortSilenceAndAcceptsAudibleSpeechTone() {
        val tempDir = createTempDir(prefix = "dadeyar_wav_test_")
        try {
            // 0.43s near-silence like broken Google TTS English fallback (peak=68)
            val silentSamples = ShortArray((44100 * 0.43f).toInt()) { idx -> if (idx % 2 == 0) 40 else -40 }
            val silentWav = File(tempDir, "silent.wav")
            WavUtils.writeWav(silentWav, silentSamples, sampleRate = 44100, channels = 1)
            val silentStats = WavUtils.analyzeWavAudio(silentWav)
            assertNotNull(silentStats)
            assertFalse(silentStats!!.isAudible)

            // 2.0s audible tone (peak=15000)
            val toneSamples = ShortArray(44100 * 2) { i ->
                (sin(2.0 * PI * 440.0 * i / 44100.0) * 15000.0).roundToInt().toShort()
            }
            val toneWav = File(tempDir, "audible.wav")
            WavUtils.writeWav(toneWav, toneSamples, sampleRate = 44100, channels = 1)
            val toneStats = WavUtils.analyzeWavAudio(toneWav)
            assertNotNull(toneStats)
            assertTrue(toneStats!!.isAudible)
            assertEquals(2.0f, toneStats.durationSec, 0.05f)
            assertTrue(toneStats.peakAbs >= 14900)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun containsPersianOrArabicRecognizesPersianScript() {
        assertTrue(WavUtils.containsPersianOrArabic("سلام دنیا"))
        assertFalse(WavUtils.containsPersianOrArabic("Hello world 123"))
    }

    @Test
    fun motionProjectLegacyJsonMigratesOldVoiceSourcesSafely() {
        val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }
        val legacyGeminiJson = """{"id":"p1","title":"پروژه قدیم","voiceSource":"GEMINI_TTS","scenes":[]}"""
        val projectGemini = jsonParser.decodeFromString(MotionProject.serializer(), legacyGeminiJson)
        assertEquals(GeminiVoice.DESPINA, projectGemini.narratorVoice)
        assertEquals(MotionVoiceSource.EDGE_TTS_IRANIAN, projectGemini.voiceSource)

        val legacyCloneJson = """{"id":"p2","title":"پروژه کلون","voiceSource":"OMNIVOICE_FREE_CLONE","scenes":[]}"""
        val projectClone = jsonParser.decodeFromString(MotionProject.serializer(), legacyCloneJson)
        assertEquals(MotionVoiceSource.ELEVENLABS_CLONE, projectClone.voiceSource)
    }

    @Test
    fun canUseOnlineTtsChecksResolvedAudioApiKey() {
        assertFalse(GeminiTtsService.canUseOnlineTts(AppSettings(aiApiKey = "   ")))
        assertTrue(GeminiTtsService.canUseOnlineTts(AppSettings(aiApiKey = "sk-test-key")))
        assertTrue(
            GeminiTtsService.canUseOnlineTts(
                AppSettings(aiApiKey = "", edgeTtsApiKey = "sk-edge")
            )
        )
    }

    @Test
    fun motionVoiceSynthesizerReturnsClearErrorsForManualMicAndUnconfiguredElevenLabs() = runTest {
        val tempDir = createTempDir(prefix = "dadeyar_synth_test_")
        try {
            val outWav = File(tempDir, "out.wav")
            val manualRes = MotionVoiceSynthesizer.synthesizeSceneVoice(
                context = null,
                project = MotionProject(voiceSource = MotionVoiceSource.MANUAL_MIC),
                narrationText = "سلام تست",
                outWavFile = outWav,
                settings = AppSettings(),
                voiceProfiles = emptyList(),
                geminiTtsService = GeminiTtsService(),
                elevenLabsService = ElevenLabsService()
            )
            assertTrue(manualRes.isFailure)
            assertTrue(manualRes.exceptionOrNull()!!.message!!.contains("میکروفون"))

            val unconfiguredCloneRes = MotionVoiceSynthesizer.synthesizeSceneVoice(
                context = null,
                project = MotionProject(voiceSource = MotionVoiceSource.ELEVENLABS_CLONE),
                narrationText = "سلام تست",
                outWavFile = outWav,
                settings = AppSettings(aiApiKey = "", elevenLabsApiKey = ""),
                voiceProfiles = emptyList(),
                geminiTtsService = GeminiTtsService(),
                elevenLabsService = ElevenLabsService()
            )
            assertTrue(unconfiguredCloneRes.isFailure)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun offlineTtsMissingPersianPackDetectionIdentifiesTypedAndTextErrors() {
        assertTrue(
            OfflineAndroidTtsEngine.isMissingPersianPackError(
                MissingPersianOfflineVoiceException("بسته صدای فارسی نصب نیست")
            )
        )
        assertFalse(OfflineAndroidTtsEngine.isMissingPersianPackError(IllegalStateException("Network timeout")))
    }

    @Test
    fun edgeAndGeminiAudioDefaultModelsAndVoicesAreSeparatedCleanly() {
        val femaleFa = GeminiTtsService.buildOpenAiSpeechCandidates("", "سلام به استدیو داده یار خوش آمدید", GeminiVoice.DESPINA)
        assertEquals("edge-tts" to "fa-IR-DilaraNeural", femaleFa.first())
        assertTrue(femaleFa.contains("tts-1" to "nova"))

        val maleFa = GeminiTtsService.buildOpenAiSpeechCandidates("", "سلام دوست عزیز", GeminiVoice.CHARON)
        assertEquals("edge-tts" to "fa-IR-FaridNeural", maleFa.first())

        val englishCandidates = GeminiTtsService.buildOpenAiSpeechCandidates("", "Welcome to Dadeyar Studio", GeminiVoice.DESPINA)
        assertEquals("edge-tts" to "en-US-JennyNeural", englishCandidates.first())

        val directFarid = com.dadeyar.studio.network.EdgeTtsService.buildEdgeTtsCandidates("", "سلام ایران", EdgePersianVoice.FARID)
        assertEquals("edge-tts" to "fa-IR-FaridNeural", directFarid.first())

        val vc = VoiceConfig(
            edgeVoice = EdgePersianVoice.FARID,
            geminiVoice = GeminiVoice.ORION,
            mood = VoiceMood.EXCITED,
            speedMultiplierOverride = 1.18f
        )
        assertEquals(1.18f, vc.resolvedSpeedMultiplier(), 0.001f)
        val gemPrompt = com.dadeyar.studio.engine.PersianSpeechNormalizer.prepareForGeminiAudio("خبر فوری", vc)
        assertTrue(gemPrompt.contains("energetic upbeat persuasive tone"))
        assertTrue(gemPrompt.contains("brisk lively pace"))
    }
}
