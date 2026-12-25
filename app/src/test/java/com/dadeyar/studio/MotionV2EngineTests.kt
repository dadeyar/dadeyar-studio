package com.dadeyar.studio

import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.motion.engine.MotionSfxSynthesizer
import com.dadeyar.studio.motion.engine.MotionV2PayloadBuilder
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.MotionRenderEngine
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionV2Layout
import com.dadeyar.studio.motion.model.MotionV2Style
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.network.MotionAiGenerator
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.timeline.SubtitleTimingEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MotionV2EngineTests {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun defaultsUseGeminiHeliumAndGeminiAudioTtsWithAll8Styles() {
        val settings = AppSettings()
        assertEquals("gemini-helium", settings.aiModelName)
        assertEquals(AiTtsMode.GEMINI_AUDIO, settings.aiTtsMode)

        assertEquals(8, MotionV2Style.entries.size)
        assertEquals(
            setOf(
                MotionV2Style.MINIMAL_BLUEPRINT,
                MotionV2Style.PRODUCT_SAAS,
                MotionV2Style.CREAM_GRID_EDU,
                MotionV2Style.PAPER_COLLAGE,
                MotionV2Style.MINT_MINIMAL_TALKING,
                MotionV2Style.NIGHT_TO_DAWN,
                MotionV2Style.ROOM_MASCOT_QA,
                MotionV2Style.VINTAGE_EDITORIAL
            ),
            MotionV2Style.entries.toSet()
        )

        val project = MotionProject()
        assertEquals(MotionRenderEngine.MODERN_WEB_V2, project.renderEngine)
        assertEquals(MotionVoiceSource.GEMINI_AUDIO_TTS, project.voiceSource)
        assertTrue(project.enableSfx)
        assertTrue(project.v2AutoMixStyles)
    }

    @Test
    fun legacyProjectJsonWithoutV2FieldsDeserializesSafely() {
        val legacyJson = """
            {
              "id": "legacy-1",
              "title": "پروژه قدیمی",
              "topic": "تست سازگاری",
              "scenes": [
                {
                  "id": "sc-1",
                  "orderIndex": 0,
                  "template": "HERO_LOGO",
                  "headline": "تیتر قدیمی",
                  "narrationText": "متن تست قدیمی برای بررسی سازگاری",
                  "durationSec": 5.0
                }
              ]
            }
        """.trimIndent()

        val decoded = json.decodeFromString<MotionProject>(legacyJson)
        assertEquals("legacy-1", decoded.id)
        assertEquals(MotionRenderEngine.MODERN_WEB_V2, decoded.renderEngine)
        assertEquals(MotionV2Style.PRODUCT_SAAS, decoded.v2Style)
        assertTrue(decoded.enableSfx)
        assertEquals(1, decoded.scenes.size)
        assertEquals(MotionV2Layout.AUTO, decoded.scenes.first().v2Layout)
        assertEquals("", decoded.scenes.first().highlightWord)
        assertEquals(null, decoded.scenes.first().v2Style)

        val roundTripped = json.decodeFromString<MotionProject>(json.encodeToString(decoded))
        assertEquals(decoded.renderEngine, roundTripped.renderEngine)
        assertEquals(decoded.v2Style, roundTripped.v2Style)
    }

    @Test
    fun compactWordCuesAreDisjointAndMonotonic() {
        val narration = "امروز می‌خواهیم درباره موتور جدید موشن گرافیک در دادیار استودیو با کیفیت بالا صحبت کنیم."
        val cues = SubtitleTimingEngine.buildCompactWordCues(
            rawCaptions = emptyList(),
            fallbackNarration = narration,
            sceneDurationSec = 6.5f,
            startOffsetSec = 0.2f,
            endMarginSec = 0.1f,
            maxWordsPerCue = 5
        )
        assertTrue(cues.isNotEmpty())
        var prevCueEnd = 0f
        for (cue in cues) {
            assertTrue("Cue word count <= 5", cue.words.size <= 5)
            assertTrue("Cue starts after previous end", cue.startSec >= prevCueEnd - 0.0001f)
            assertTrue("Cue end > start", cue.endSec > cue.startSec)
            var prevWordEnd = cue.startSec
            for (w in cue.words) {
                assertTrue("Word monotonic start", w.startSec >= prevWordEnd - 0.0001f)
                assertTrue("Word end > start", w.endSec > w.startSec)
                prevWordEnd = w.endSec
            }
            prevCueEnd = cue.endSec
        }
    }

    @Test
    fun payloadBuilderSupportsPortraitAndLandscapeWithCues() {
        val scenes = MotionV2Style.entries.mapIndexed { idx, style ->
            MotionSceneItem(
                id = "s-$idx",
                orderIndex = idx,
                template = SceneTemplate.FEATURE_GRID,
                headline = "تیتر نمونه ${idx + 1}",
                subheadline = "زیرتیتر کوتاه برای نمایش سبک",
                narrationText = "این یک جمله تستی برای بررسی زیرنویس کلمه به کلمه است.",
                highlightWord = "نمونه",
                v2Style = style,
                v2Layout = MotionV2Layout.NODE_CONNECTOR,
                timeLabel = if (style == MotionV2Style.NIGHT_TO_DAWN) "۲۳:۳۰" else "",
                cards = listOf(MotionSceneCardItem(title = "کارت اول", subtitle = "توضیح کوتاه", badge = "جدید")),
                durationSec = 4.5f
            )
        }
        val portrait = MotionProject(
            title = "دموی ۸ سبک",
            headerLabel = "دادیار استودیو",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            scenes = scenes,
            commentCta = MotionProject().commentCta.copy(enabled = false),
            brandOutro = MotionProject().brandOutro?.copy(enabled = false)
        )
        val pTimeline = MotionTimeline.build(portrait.scenes, emptyMap())
        val pJson = json.parseToJsonElement(MotionV2PayloadBuilder.buildPayloadJson(portrait, pTimeline)).jsonObject
        assertFalse(pJson["isLandscape"]!!.jsonPrimitive.boolean)
        val entries = pJson["entries"]!!.jsonArray
        assertEquals(8, entries.size)
        assertEquals("NIGHT_TO_DAWN", entries[5].jsonObject["v2Style"]!!.jsonPrimitive.content)
        assertEquals("۲۳:۳۰", entries[5].jsonObject["timeLabel"]!!.jsonPrimitive.content)
        assertTrue(entries[0].jsonObject["narration"]!!.jsonPrimitive.content.contains("زیرنویس"))
        assertTrue(entries[0].jsonObject["cues"]!!.jsonArray.isNotEmpty())

        val landscape = portrait.copy(aspectRatio = AspectRatio.LANDSCAPE_16_9)
        val lJson = json.parseToJsonElement(MotionV2PayloadBuilder.buildPayloadJson(landscape, pTimeline)).jsonObject
        assertTrue(lJson["isLandscape"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun sfxSynthesizerGeneratesBoundedFiniteAudioAcrossAllStyles() {
        val scenes = MotionV2Style.entries.mapIndexed { idx, style ->
            MotionSceneItem(
                id = "sfx-$idx",
                orderIndex = idx,
                headline = "شات ${idx + 1}",
                highlightWord = "شات",
                v2Style = style,
                sfxCue = if (idx == 7) "click" else "",
                cards = listOf(MotionSceneCardItem(title = "A"), MotionSceneCardItem(title = "B")),
                durationSec = 2.5f
            )
        }
        val project = MotionProject(
            scenes = scenes,
            commentCta = MotionProject().commentCta.copy(enabled = false),
            brandOutro = MotionProject().brandOutro?.copy(enabled = false)
        )
        val timeline = MotionTimeline.build(project.scenes, emptyMap())
        val totalSamples = (timeline.totalDurationSec * MotionSfxSynthesizer.SAMPLE_RATE).toInt() + 100
        val left = FloatArray(totalSamples)
        val right = FloatArray(totalSamples)

        MotionSfxSynthesizer.mixTimelineSfxInto(timeline, MotionV2Style.PRODUCT_SAAS, left, right)

        var maxAmp = 0f
        for (i in 0 until totalSamples) {
            assertTrue("Left finite", left[i].isFinite())
            assertTrue("Right finite", right[i].isFinite())
            val a = maxOf(abs(left[i]), abs(right[i]))
            if (a > maxAmp) maxAmp = a
        }
        assertTrue("SFX should be audible (maxAmp=$maxAmp)", maxAmp > 0.05f)
        assertTrue("SFX should stay bounded without harsh clipping (maxAmp=$maxAmp)", maxAmp < 1.5f)
    }

    @Test
    fun aiGeneratorParsesAll8StylesAndNormalizesSceneCount() {
        val gen = MotionAiGenerator(AiProviderService())
        val raw = """
            ```json
            {
              "title": "معرفی دادیار",
              "headerLabel": "نسخه ۲.۲",
              "theme": "CYBER_NEON",
              "transitionStyle": "SLIDE_LEFT",
              "bgmStyle": "MODERN_TECH",
              "v2Style": "MINIMAL_BLUEPRINT",
              "ctaKeyword": "موشن",
              "scenes": [
                {
                  "template": "KINETIC_BIG_HOOK",
                  "v2Style": "MINIMAL_BLUEPRINT",
                  "v2Layout": "HERO_HOOK",
                  "headline": "موشن حرفه‌ای با موبایل",
                  "subheadline": "بدون نیاز به کامپیوتر",
                  "highlightWord": "حرفه‌ای",
                  "sfxCue": "marker",
                  "narrationText": "با دادیار استودیو موشن گرافیک حرفه‌ای بسازید.",
                  "captions": ["موشن حرفه‌ای با موبایل"],
                  "cards": [{"title": "سرعت بالا", "subtitle": "رندر آفلاین روی تبلت", "badge": "۱"}],
                  "durationSec": 5.0
                },
                {
                  "template": "TIMELINE_VERTICAL",
                  "v2Style": "NIGHT_TO_DAWN",
                  "v2Layout": "TIMELINE_STEPS",
                  "headline": "از ایده تا خروجی نهایی",
                  "subheadline": "فقط در چند دقیقه",
                  "sfxCue": "invalid_cue",
                  "narrationText": "در چند گام ساده ویدیو آماده است.",
                  "cards": [{"title": "گام اول", "subtitle": "نوشتن سناریو", "badge": "شروع"}],
                  "durationSec": 6.0
                }
              ]
            }
            ```
        """.trimIndent()

        val result = gen.parseAiResponse(
            raw = raw,
            currentProject = MotionProject(v2AutoMixStyles = true),
            cleanTopic = "ساخت موشن گرافیک",
            targetScenes = 4
        )
        assertEquals(4, result.scenes.size)
        assertEquals(MotionV2Style.MINIMAL_BLUEPRINT, result.scenes[0].v2Style)
        assertEquals(MotionV2Layout.HERO_HOOK, result.scenes[0].v2Layout)
        assertEquals("حرفه‌ای", result.scenes[0].highlightWord)
        assertEquals("marker", result.scenes[0].sfxCue)

        assertEquals(MotionV2Style.NIGHT_TO_DAWN, result.scenes[1].v2Style)
        assertEquals("chime", result.scenes[1].sfxCue)
        assertTrue(result.scenes[1].timeLabel.isNotBlank())
        assertEquals(MotionV2Layout.OUTRO_CTA, result.scenes[3].v2Layout)
        assertEquals("موشن", result.commentCta.keyword)

        // When autoMix is disabled, all scenes stay locked to the chosen root style
        val fixedResult = gen.parseAiResponse(
            raw = raw,
            currentProject = MotionProject(v2AutoMixStyles = false),
            cleanTopic = "ساخت موشن گرافیک",
            targetScenes = 2
        )
        assertEquals(MotionV2Style.MINIMAL_BLUEPRINT, fixedResult.scenes[0].v2Style)
        assertEquals(MotionV2Style.MINIMAL_BLUEPRINT, fixedResult.scenes[1].v2Style)
    }

    @Test
    fun topicImageFetcherMapsKeywordsAndParsesBestRasterUrl() {
        val fetcher = com.dadeyar.studio.motion.network.MotionTopicImageFetcher
        assertEquals(
            "Android robot logo",
            fetcher.buildSearchQuery("معرفی اپ اندروید", "روی گوشی اندروید اجرا میشه")
        )
        assertEquals(
            "Google Gemini logo",
            fetcher.buildSearchQuery("قدرت جمینای", "تولید خودکار سناریو")
        )
        assertEquals(
            "GitHub logo",
            fetcher.buildSearchQuery("انتشار در گیت‌هاب", "")
        )

        val mockJson = """
            {
              "query": {
                "pages": {
                  "1": {
                    "imageinfo": [{"mime": "image/svg+xml", "url": "https://example.com/icon.svg"}]
                  },
                  "2": {
                    "imageinfo": [{"mime": "image/jpeg", "thumburl": "https://example.com/photo.jpg", "thumbwidth": 800}]
                  },
                  "3": {
                    "title": "File:Brand logo.png",
                    "imageinfo": [{"mime": "image/png", "thumburl": "https://example.com/logo.png", "thumbwidth": 640, "thumbheight": 640}]
                  },
                  "4": {
                    "title": "File:Iran map scan.png",
                    "imageinfo": [{"mime": "image/png", "thumburl": "https://example.com/bad_map.png", "thumbwidth": 900, "thumbheight": 600}]
                  }
                }
              }
            }
        """.trimIndent()
        assertEquals("https://example.com/logo.png", fetcher.parseBestImageUrl(mockJson))
    }
}
