package com.dadeyar.studio

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.engine.BuiltInMusicCatalog
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.motion.model.AgentSceneDraft
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.CustomThemeSpec
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.SkillTemplateBlueprint
import com.dadeyar.studio.motion.model.TemplateCategory
import com.dadeyar.studio.network.GeminiKeyPoolTracker
import com.dadeyar.studio.timeline.SubtitleTimingEngine
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V209UpgradeTests {

    @Test
    fun geminiModelRotationAvoidsDailyExhaustedModelsAndSeparatesEngines() {
        GeminiKeyPoolTracker.reset()
        val settings = AppSettings()
        assertEquals("gemini-3.8-flash-tts", settings.geminiTtsModelName)
        assertFalse("Gemini must not auto-switch to Edge-TTS by default", settings.geminiTtsFallbackToEdge)
        assertTrue(settings.geminiTtsUseGatewayRelay)

        assertEquals(10, GeminiVoice.entries.size)
        assertTrue(GeminiVoice.entries.count { it.gender == VoiceGender.FEMALE } >= 5)
        assertTrue(GeminiVoice.entries.count { it.gender == VoiceGender.MALE } >= 5)

        val key = "AIzaTestKey123"
        val models = listOf("gemini-2.5-flash-preview-tts", "gemini-3.8-flash-tts", "gemini-3.8-flash-lite-tts")
        GeminiKeyPoolTracker.markModelKeyFailure(
            key = key,
            model = "gemini-2.5-flash-preview-tts",
            httpCode = 429,
            responseBody = "Quota exceeded for metric: generativelanguage.googleapis.com/generate_content_free_tier_requests, generate_requests_per_model_per_day",
            nowMs = 1_000_000L
        )
        // Daily-exhausted model is quarantined out of candidate order until reset/cooldown expiry
        val orderedAfterDaily = GeminiKeyPoolTracker.orderModelsForKey(key, models, nowMs = 1_005_000L)
        assertEquals("gemini-3.8-flash-tts", orderedAfterDaily.first())
        assertFalse(orderedAfterDaily.contains("gemini-2.5-flash-preview-tts"))

        // Short RPM limit keeps the model in list, moved to the end behind ready models
        GeminiKeyPoolTracker.markModelKeyFailure(
            key = key,
            model = "gemini-3.8-flash-tts",
            httpCode = 429,
            responseBody = """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","details":[{"retryDelay":"12s"}]}}""",
            nowMs = 1_006_000L
        )
        val orderedAfterRpm = GeminiKeyPoolTracker.orderModelsForKey(key, models, nowMs = 1_007_000L)
        assertEquals("gemini-3.8-flash-lite-tts", orderedAfterRpm.first())
        assertEquals("gemini-3.8-flash-tts", orderedAfterRpm.last())
        GeminiKeyPoolTracker.reset()
    }

    @Test
    fun subtitleCuesAreStrictlyDisjointAndZeroStartDelay() {
        assertEquals(0.0f, MotionTimeline.INTRO_DELAY_SEC, 0.0001f)
        val cues = SubtitleTimingEngine.buildTimedCues(
            rawCaptions = listOf(
                "این یک تیتر اول برای آزمایش زیرنویس است و نباید روی بعدی بیفتد",
                "جمله دوم هم باید دقیقاً بعد از تمام شدن جمله اول ظاهر شود"
            ),
            fallbackNarration = "",
            sceneDurationSec = 7.0f,
            startOffsetSec = 0.0f
        )
        assertTrue("Expected at least 2 disjoint cues", cues.size >= 2)
        for (i in 0 until cues.lastIndex) {
            assertTrue(
                "Cue $i end (${cues[i].endSec}) overlaps cue ${i + 1} start (${cues[i + 1].startSec})",
                cues[i].endSec <= cues[i + 1].startSec + 0.0005f
            )
        }
        val midCaption = SubtitleTimingEngine.activeCaptionAt(cues, cues.first().startSec + 0.05f)
        assertNotNull(midCaption)
        assertEquals(cues.first().text, midCaption)
    }

    @Test
    fun builtInMusicRepositoryHasAtLeastFifteenDistinctSynthesizableTracks() {
        val tracks = BuiltInMusicCatalog.CURATED_TRACKS
        assertTrue("Expected >= 15 curated music styles, got ${tracks.size}", tracks.size >= 15)
        assertEquals(tracks.size, tracks.map { it.id }.distinct().size)
        assertEquals(tracks.size, tracks.map { it.titleFa }.distinct().size)

        val pcmA = ParametricMusicEngine.generateMono44100(tracks[0], 1.5f)
        val pcmB = ParametricMusicEngine.generateMono44100(tracks[1], 1.5f)
        assertEquals(44100 + 22050, pcmA.size)
        assertEquals(44100 + 22050, pcmB.size)
        assertFalse(pcmA.contentEquals(pcmB))
    }

    @Test
    fun expandedCategoriesTemplatesAndThemesCoverRequestedIndustries() {
        assertEquals(26, TemplateCategory.entries.size)
        assertEquals(102, SceneTemplate.entries.size)
        assertEquals(28, ColorTheme.entries.size)
        assertTrue(CommercialAdTemplates.ALL.size >= 32)

        val catNames = TemplateCategory.entries.map { it.titleFa }.joinToString(" | ")
        listOf("حسابداری", "هوش مصنوعی", "برنامه‌نویسی", "خودرو", "مسکن", "غذا", "بانک", "صنعت").forEach { kw ->
            assertTrue("Expected industry keyword '$kw' in TemplateCategory titles", catNames.contains(kw))
        }
    }

    @Test
    fun newSerializationFieldsRoundTripSafely() {
        val json = Json { ignoreUnknownKeys = true }

        val scene = SceneItem(title = "شات همگام", voiceStartOffsetSec = 0.25f)
        val decodedScene = json.decodeFromString<SceneItem>(json.encodeToString(scene))
        assertEquals(0.25f, decodedScene.voiceStartOffsetSec, 0.0001f)

        val draft = AgentSceneDraft(headline = "تیتر", useCustomAudio = true, audioFileName = "voice_custom.wav")
        val decodedDraft = json.decodeFromString<AgentSceneDraft>(json.encodeToString(draft))
        assertTrue(decodedDraft.useCustomAudio)
        assertEquals("voice_custom.wav", decodedDraft.audioFileName)

        val skill = LearnedVideoSkill(
            nameFa = "مهارت نمونه",
            themeSpec = CustomThemeSpec(titleFa = "تم"),
            templateBlueprint = SkillTemplateBlueprint(nameFa = "قالب"),
            sourceVideoLocalPath = "/data/local/skill_src_sample.mp4"
        )
        val decodedSkill = json.decodeFromString<LearnedVideoSkill>(json.encodeToString(skill))
        assertEquals("/data/local/skill_src_sample.mp4", decodedSkill.sourceVideoLocalPath)
    }
}
