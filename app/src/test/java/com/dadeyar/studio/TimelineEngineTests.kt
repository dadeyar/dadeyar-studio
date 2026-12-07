package com.dadeyar.studio

import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEngineTests {

    @Test
    fun motionTimelineSnapshotAlignsWithMotionTimelineEntries() {
        val proj: MotionProject = SampleMotionProjects.createEmptyManualProject("تست تایم‌لاین")
            .copy(bgmStyle = MotionBgmStyle.UPBEAT_REELS, transitionStyle = SceneTransitionStyle.ZOOM_PUSH)
        val outro = BrandOutroConfig(enabled = true, brandTitle = "داده‌یار", pageHandle = "@dadeyar")
        val audioIds = setOf(proj.scenes.first().id)

        val snapshot = TimelineLayoutEngine.fromMotionProject(proj, outro, audioIds)
        // 2 scenes + 1 CTA (default enabled) + 1 Brand Outro = 4 blocks
        assertEquals(4, snapshot.blocks.size)
        assertEquals(TimelineBlockKind.SCENE_CLIP, snapshot.blocks[0].kind)
        assertEquals(0, snapshot.blocks[0].sceneIndex)
        assertTrue(snapshot.blocks[0].hasVoice)
        assertFalse(snapshot.blocks[1].hasVoice)
        assertEquals(TimelineBlockKind.CTA_PACKSHOT, snapshot.blocks[2].kind)
        assertEquals(-1, snapshot.blocks[2].sceneIndex)
        assertEquals(TimelineBlockKind.BRAND_OUTRO, snapshot.blocks[3].kind)
        assertTrue(snapshot.hasBgm)
        assertEquals(SceneTransitionStyle.ZOOM_PUSH, snapshot.transitionStyle)
        assertTrue(snapshot.totalDurationSec > 15f)
    }

    @Test
    fun commercialTimelineSnapshotIncludesIntroShotsCtaOutroAndRespectsTrimming() {
        val shot1 = SceneItem(
            id = "s1",
            orderIndex = 0,
            title = "شات ۱",
            durationSec = 8,
            dialogueFaDiacritized = "سلام به استودیو",
            renderedClipPath = "/fake/clip1.mp4",
            trimStartSec = 1.5f,
            trimEndSec = 6.5f,
            audioChoice = SceneAudioChoice.CLONED_SYNCED,
            convertedVoiceWavPath = "/fake/voice1.wav"
        )
        val shot2 = SceneItem(
            id = "s2",
            orderIndex = 1,
            title = "شات ۲",
            durationSec = 8,
            dialogueFaDiacritized = "محصول شگفت‌انگیز"
        )
        val project = StudioProject(
            name = "کمپین تست",
            introEnabled = true,
            introTextFa = "شروع تبلیغ",
            ctaMessageFa = "همین حالا سفارش دهید",
            ctaKeywordOrPhone = "09120000000",
            outroBrandName = "برند داده‌یار",
            bgmStyle = BgmStyle.LUXURY_WARM,
            scenes = listOf(shot1, shot2)
        )
        val prod = ProductAsset(name = "عطر", enhancedPhotoPath = "/fake/prod.jpg")
        val existing = setOf("/fake/clip1.mp4", "/fake/voice1.wav")

        val snapshot = TimelineLayoutEngine.fromCommercialProject(
            project = project,
            product = prod,
            clipDurationsSec = mapOf("s1" to 8.0f),
            existingFilePaths = existing
        )

        // Intro (2.5s) + Shot 1 (5.0s trimmed) + Shot 2 (8.0s) + CTA (3.5s) + Outro (3.0s) = 22.0s
        assertEquals(5, snapshot.blocks.size)
        assertEquals(TimelineBlockKind.INTRO, snapshot.blocks[0].kind)
        assertEquals(2.5f, snapshot.blocks[0].durationSec, 0.01f)

        val blockShot1 = snapshot.blocks[1]
        assertEquals(5.0f, blockShot1.durationSec, 0.01f)
        assertTrue(blockShot1.isReady)
        assertTrue(blockShot1.hasVoice)
        assertTrue(blockShot1.voiceBadge.contains("کلون"))

        val blockShot2 = snapshot.blocks[2]
        assertFalse(blockShot2.isReady)

        assertEquals(TimelineBlockKind.CTA_PACKSHOT, snapshot.blocks[3].kind)
        assertEquals(TimelineBlockKind.BRAND_OUTRO, snapshot.blocks[4].kind)
        assertEquals(22.0f, snapshot.totalDurationSec, 0.05f)
    }

    @Test
    fun reorderSplitAndDuplicatePreserveSceneOrderAndValidDurations() {
        val base = listOf(
            MotionSceneItem(orderIndex = 0, headline = "اول", narrationText = "کلمه یک دو سه چهار پنج شش", durationSec = 8.0f),
            MotionSceneItem(orderIndex = 1, headline = "دوم", narrationText = "متن دوم", durationSec = 6.0f)
        )

        val swapped = TimelineLayoutEngine.reorderList(base, 0, 1)
        assertEquals("دوم", swapped[0].headline)
        assertEquals("اول", swapped[1].headline)

        val split = TimelineLayoutEngine.splitMotionScene(base, 0)
        assertEquals(3, split.size)
        assertEquals(4.0f, split[0].durationSec, 0.01f)
        assertEquals(4.0f, split[1].durationSec, 0.01f)
        assertTrue(split[1].headline.contains("ادامه"))
        assertEquals(0, split[0].orderIndex)
        assertEquals(1, split[1].orderIndex)
        assertEquals(2, split[2].orderIndex)

        val dup = TimelineLayoutEngine.duplicateMotionScene(base, 1)
        assertEquals(3, dup.size)
        assertTrue(dup[2].headline.contains("کپی"))
        assertEquals(2, dup[2].orderIndex)
    }

    @Test
    fun playheadMappingAndBlockLookupHandleBoundsRoundTripCleanly() {
        val proj = SampleMotionProjects.createEmptyManualProject("تست")
        val snapshot = TimelineLayoutEngine.fromMotionProject(proj, BrandOutroConfig(enabled = false))
        val zoom = 24f

        val midTime = snapshot.blocks[1].startSec + 1.2f
        val found = TimelineLayoutEngine.blockAtTime(snapshot, midTime)
        assertNotNull(found)
        assertEquals(snapshot.blocks[1].id, found!!.id)

        val offsetDp = TimelineLayoutEngine.computePlayheadOffsetDp(midTime, snapshot, zoom)
        val roundTrip = TimelineLayoutEngine.timeAtOffsetDp(offsetDp, snapshot, zoom)
        assertEquals(midTime, roundTrip, 0.1f)

        assertEquals(0f, TimelineLayoutEngine.computePlayheadOffsetDp(-5f, snapshot, zoom), 0.01f)
        assertEquals(snapshot.totalDurationSec, TimelineLayoutEngine.timeAtOffsetDp(99999f, snapshot, zoom), 0.01f)
    }

    @Test
    fun emptyNewCommercialProjectProducesCleanEmptyTimelineAndLegacyJsonDecodesSafely() {
        val fresh = StudioProject(name = "پروژه جدید تست", scenes = emptyList())
        val emptySnapshot = TimelineLayoutEngine.fromCommercialProject(fresh, null)
        assertTrue(emptySnapshot.blocks.isEmpty())
        assertEquals(1.0f, emptySnapshot.totalDurationSec, 0.01f)

        val legacyJson = """{"id":"legacy-1","name":"سفارش قدیمی","wizardStepIndex":6}"""
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<StudioProject>(legacyJson)
        assertEquals("legacy-1", decoded.id)
        assertEquals(6, decoded.wizardStepIndex)
        assertTrue(decoded.scenes.isEmpty())
    }
}
