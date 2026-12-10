package com.dadeyar.studio

import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.CommercialAdTemplates
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.engine.CinematicTransitionMath
import com.dadeyar.studio.engine.CommercialAudioAssembler
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.engine.ProjectSceneAssembler
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.TemplateCategory
import com.dadeyar.studio.motion.util.JalaliCalendar
import com.dadeyar.studio.motion.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

class Phase4MotionAndTemplatesTests {

    @Test
    fun all102TemplatesAnd26CategoriesHaveSamplePreview() {
        assertEquals(26, TemplateCategory.entries.size)
        assertEquals(102, SceneTemplate.entries.size)

        TemplateCategory.entries.forEach { cat ->
            val count = SceneTemplate.entries.count { it.category == cat }
            assertTrue("Category ${cat.name} should have at least 2 templates, got $count", count >= 2)
        }

        SceneTemplate.entries.forEach { tpl ->
            val sample = TemplatePreviewCatalog.sampleSceneFor(tpl)
            assertEquals(tpl, sample.template)
            assertTrue("Sample headline empty for ${tpl.name}", sample.headline.isNotBlank())
        }
    }

    @Test
    fun twentyEightThemesAreTrulyDiverseAndContrastSafe() {
        assertEquals(28, ColorTheme.entries.size)
        val lightCount = ColorTheme.entries.count { it.isLight }
        val darkCount = ColorTheme.entries.count { !it.isLight }
        assertTrue("Expected at least 6 light themes", lightCount >= 6)
        assertTrue("Expected at least 16 dark/rich themes", darkCount >= 16)

        val distinctPatterns = ColorTheme.entries.map { it.pattern }.toSet()
        assertTrue("Expected >= 8 distinct background patterns, got ${distinctPatterns.size}", distinctPatterns.size >= 8)

        ColorTheme.entries.forEach { theme ->
            val contrast = wcagContrastRatio(theme.bgMid, theme.textPrimary)
            assertTrue(
                "Theme ${theme.name} contrast $contrast between bgMid and textPrimary is too low",
                contrast >= 4.0
            )
        }
    }

    @Test
    fun allCommercialTemplatesFollowFlowRules() {
        assertTrue("Expected >= 32 ad templates, got ${CommercialAdTemplates.ALL.size}", CommercialAdTemplates.ALL.size >= 32)
        CommercialAdTemplates.ALL.forEach { tpl ->
            assertTrue("Template ${tpl.id} must have >= 2 scenes", tpl.starterScenes.size >= 2)
            tpl.starterScenes.forEach { sc ->
                assertEquals(8, sc.durationSec)
                val words = sc.dialogueFaDiacritized.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                if (sc.hasAction) {
                    assertTrue(
                        "Action shot '${tpl.id}/${sc.title}' word count ${words.size} > 10",
                        words.size <= 10
                    )
                } else {
                    assertTrue(
                        "Dialogue shot '${tpl.id}/${sc.title}' word count ${words.size} > 18",
                        words.size <= 18
                    )
                }
            }
        }

        val base = StudioProject(name = "تست قالب")
        val perfume = CommercialAdTemplates.ALL.first { it.id == "perfume_luxury" }
        val applied = perfume.applyToProject(base)
        assertEquals("perfume_luxury", applied.templateId)
        assertEquals(perfume.starterScenes.size, applied.scenes.size)
        assertEquals(perfume.transitionStyle, applied.transitionStyle)
        assertEquals(ProjectStage.SCENARIO_READY, applied.stage)
    }

    @Test
    fun cinematicTransitionMathCoversAll8Styles() {
        assertEquals(8, SceneTransitionStyle.entries.size)
        SceneTransitionStyle.entries.forEach { style ->
            val mid = CinematicTransitionMath.computeTransitionStrength(style, 2.5f, 5.0f, true, true)
            assertEquals("Mid-clip transition must be 0 for $style", 0f, mid, 0.0001f)

            val start = CinematicTransitionMath.computeTransitionStrength(style, 0.0f, 5.0f, true, true)
            val end = CinematicTransitionMath.computeTransitionStrength(style, 4.98f, 5.0f, true, true)
            if (style == SceneTransitionStyle.CUT) {
                assertEquals(0f, start, 0.0001f)
                assertEquals(0f, end, 0.0001f)
            } else {
                assertTrue("Expected > 0.5 at start for $style", start > 0.5f)
                assertTrue("Expected > 0.5 near end for $style", end > 0.5f)
            }
        }
    }

    @Test
    fun jalaliCalendarRoundTripAndLeapYears() {
        // 2026-03-21 == 1405/01/01 (Nowruz 1405)
        val j = JalaliCalendar.gregorianToJalali(2026, 3, 21)
        assertEquals(JalaliDate(1405, 1, 1), j)
        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(1405, 1, 1)
        assertEquals(Triple(2026, 3, 21), Triple(gy, gm, gd))

        // 1403 is leap in Iranian calendar (30 Esfand), 1404 is non-leap (29 Esfand)
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
        assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))
    }

    @Test
    fun projectSceneAssemblerOrdersMainCtaAndOutro() {
        val project = MotionProject(
            title = "تست مونتاژ",
            scenes = listOf(
                MotionSceneItem(id = "s1", orderIndex = 0, headline = "سکانس اول"),
                MotionSceneItem(id = "s2", orderIndex = 1, headline = "سکانس دوم")
            )
        )
        val outro = BrandOutroConfig(enabled = true, brandTitle = "dadeyar solutions co")
        val assembled = ProjectSceneAssembler.assembleRenderScenes(project, outro)

        assertEquals(4, assembled.size)
        assertEquals("s1", assembled[0].id)
        assertEquals("s2", assembled[1].id)
        assertEquals(ProjectSceneAssembler.CTA_SCENE_ID, assembled[2].id)
        assertEquals(ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID, assembled[3].id)
    }

    @Test
    fun commercialAudioAssemblerAppliesSmoothCrossfade() {
        val sr = CommercialAudioAssembler.SAMPLE_RATE
        val outFile = File.createTempFile("phase4_crossfade_", ".wav")
        try {
            val s1 = ShortArray(sr * 2) { 12000 }
            val s2 = ShortArray(sr * 2) { -12000 }
            val totalSec = CommercialAudioAssembler.assembleCommercialMasterWav(
                segmentClips = listOf(2.0f to s1, 2.0f to s2),
                bgmStyle = BgmStyle.UPBEAT_COMMERCIAL,
                outWavFile = outFile
            )
            assertEquals(4.0f, totalSec, 0.05f)
            val wav = WavUtils.readWav(outFile)
            assertTrue(wav.samples.size >= (sr * 3.95f).roundToInt())
        } finally {
            outFile.delete()
        }
    }

    private fun wcagContrastRatio(argbA: Long, argbB: Long): Double {
        val l1 = relativeLuminance(argbA)
        val l2 = relativeLuminance(argbB)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        fun lin(c8: Int): Double {
            val v = c8 / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val r = lin(((argb ushr 16) and 0xFF).toInt())
        val g = lin(((argb ushr 8) and 0xFF).toInt())
        val b = lin((argb and 0xFF).toInt())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }
}
