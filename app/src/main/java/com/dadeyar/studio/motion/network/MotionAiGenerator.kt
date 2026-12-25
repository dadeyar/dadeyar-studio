package com.dadeyar.studio.motion.network

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionRenderEngine
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionV2Layout
import com.dadeyar.studio.motion.model.MotionV2Style
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.network.AiProviderService
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MotionAiGenerator(private val aiService: AiProviderService) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun generateMotionScript(
        settings: AppSettings,
        currentProject: MotionProject,
        topic: String,
        requestedSceneCount: Int = currentProject.requestedSceneCount
    ): Result<MotionProject> {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) {
            return Result.failure(IllegalArgumentException("موضوع ویدئو را بنویسید."))
        }
        val targetScenes = requestedSceneCount.coerceIn(2, 15)
        val isWebV2 = currentProject.renderEngine == MotionRenderEngine.MODERN_WEB_V2

        val allTemplateNames = SceneTemplate.entries.joinToString(", ") { it.name }
        val allThemeNames = ColorTheme.entries.joinToString(", ") { "${it.name} (${it.styleBadgeFa})" }
        val allTransitions = SceneTransitionStyle.entries.joinToString(", ") { it.name }
        val allV2Styles = MotionV2Style.entries.joinToString(", ") { "${it.name} (${it.titleFa}: ${it.subtitleFa})" }
        val allV2Layouts = MotionV2Layout.entries.filter { it != MotionV2Layout.AUTO }.joinToString(", ") { "${it.name} (${it.titleFa})" }

        val voiceDirection = when (currentProject.voiceSource) {
            MotionVoiceSource.GEMINI_AUDIO_TTS ->
                "Write narration strictly in natural, warm, conversational Iranian Tehrani Persian (NEVER Afghan Dari/Tajik vocabulary). Do NOT add unnecessary Arabic diacritics/tashkeel or artificial sukun/tanwin because Google Gemini TTS understands fluent Persian natively; use only natural punctuation (، . ؟ !) and short punchy sentences."
            else ->
                "Write narration strictly in fluent contemporary Iranian Tehrani Persian (NEVER Afghan Dari/Tajik vocabulary), with light clarifying diacritics only (کسره اضافه و رفع ابهام، بدون سکون/تنوین غیرطبیعی) and natural punctuation so edge-tts pronounces every sentence smoothly."
        }

        val v2Direction = if (isWebV2) {
            """
            - Visual Engine V2 is ACTIVE! Pick cohesive, varied visual direction across shots:
              * Available "v2Style" values (use ALL harmoniously or alternate thoughtfully when autoMix=${currentProject.v2AutoMixStyles}, preferred default=${currentProject.v2Style.name}): [$allV2Styles]
              * Available "v2Layout" values (do NOT repeat the same layout consecutively): [$allV2Layouts]
              * "highlightWord": EXACTLY 1-2 key Persian words copied verbatim from "headline" to circle/highlight with a hand-drawn marker oval.
              * "sfxCue": one of "whoosh", "pop", "marker", "click", "paper", "stamp", "chime".
              * "timeLabel": short time badge like "۲۳:۰۰" or "۰۷:۳۰" ONLY when v2Style is NIGHT_TO_DAWN (otherwise "").
              * STRICT AUDIO-TO-VISUAL ALIGNMENT (CRITICAL): The narrator's exact words MUST match the visual elements shown on screen in the exact same order! Every "card" is a visual beat triggered while the narrator speaks that part of "narrationText". Do NOT invent generic placeholder cards.
              * Keep copy ultra-concise for crisp motion graphics: headline <= 6 words, subheadline <= 9 words, each card title <= 4 words, card subtitle <= 7 words, 0 emojis inside headlines or card titles.
              * High-Energy Pacing & Beats: NEVER write long slow monologue slides! Keep each shot punchy (target 4.5 to 6.5 seconds, 1-2 crisp energetic sentences in narrationText). Give EVERY shot 4 sequential beat cards (except OUTRO_CTA which uses 2-3 cards) whose titles mirror the exact spoken phrases in order so every 1.2-1.8 seconds a brand-new visual action pops onto the screen!
              * For the opening shot (index 0), favor HERO_HOOK. For the closing shot (index ${targetScenes - 1}), favor OUTRO_CTA. Rotate energetically through SPLIT_TABLET_DIFF, NODE_CONNECTOR, CHECKLIST_NOTE, CHART_METRICS, TIMELINE_STEPS, COMMENT_QA, QUOTE_STAMP without repeating adjacent layouts.
              * When autoMix is false, keep v2Style fixed to "${currentProject.v2Style.name}".
            """.trimIndent()
        } else {
            "- Keep headlines punchy and concise (<= 6 words), subheadline <= 9 words, card title <= 4 words."
        }

        val systemPrompt = """
            You are an expert Iranian Persian social media motion graphics scriptwriter and art director.
            Output ONLY valid JSON with this exact schema:
            {
              "title": "short Persian title",
              "headerLabel": "short 2-4 word Persian header badge",
              "theme": "exact enum name from ColorTheme list",
              "transitionStyle": "exact enum name from SceneTransitionStyle list",
              "bgmStyle": "UPBEAT_REELS | MODERN_TECH | CALM_EDU",
              "v2Style": "exact enum name from MotionV2Style list",
              "instagramCaption": "engaging Persian caption with 4 relevant hashtags",
              "ctaKeyword": "short 1-word Persian comment keyword",
              "scenes": [
                {
                  "template": "exact enum name from SceneTemplate list",
                  "v2Style": "exact enum name from MotionV2Style list",
                  "v2Layout": "exact enum name from MotionV2Layout list",
                  "headline": "punchy Persian headline (max 6 words, NO emojis)",
                  "subheadline": "short Persian subheadline (max 9 words)",
                  "highlightWord": "1-2 key words copied verbatim from headline",
                  "sfxCue": "whoosh | pop | marker | click | paper | stamp | chime",
                  "timeLabel": "",
                  "narrationText": "natural spoken Iranian Persian narration (1-2 crisp energetic sentences tightly matching headline and cards)",
                  "captions": ["short subtitle phrase 1", "short subtitle phrase 2", "short subtitle phrase 3"],
                  "cards": [
                    {"title": "exact beat phrase from narration (max 4 words)", "subtitle": "short paired detail (max 7 words)", "badge": "۱", "iconText": ""}
                  ],
                  "durationSec": 5.5
                }
              ]
            }
            Design rules:
            - Output EXACTLY $targetScenes distinct scenes in the "scenes" array.
            - Pick diverse "template" values from: [$allTemplateNames]
            - Pick matching visual "theme" from: [$allThemeNames]
            - Pick "transitionStyle" from: [$allTransitions]
            - Provide 4 sequential beat cards per scene (OUTRO_CTA: 2-3 cards). Card 1 MUST match the first phrase of narrationText, Card 2 the second phrase, Card 3 the third, Card 4 the payoff/result!
            $v2Direction
            - $voiceDirection
        """.trimIndent()

        val res = aiService.generateText(
            settings = settings,
            systemPrompt = systemPrompt,
            userPrompt = "موضوع ریلز / موشن‌گرافیک: $cleanTopic\nفرمت خروجی: ${currentProject.aspectRatio.labelFa}\nموتور رندر: ${currentProject.renderEngine.titleFa}\nسبک پیش‌فرض V2: ${currentProject.v2Style.name} (${currentProject.v2Style.titleFa})\nتنوع خودکار سبک‌ها: ${if (currentProject.v2AutoMixStyles) "فعال" else "ثابت"}\nتعداد سکانس دقیق مورد نیاز: $targetScenes شات"
        )

        return res.mapCatching { raw ->
            parseAiResponse(raw, currentProject, cleanTopic, targetScenes)
        }
    }

    internal fun parseAiResponse(
        raw: String,
        currentProject: MotionProject,
        cleanTopic: String,
        targetScenes: Int
    ): MotionProject {
        val cleaned = extractJsonObject(raw)
        val root = json.parseToJsonElement(cleaned).jsonObject

        val title = root["title"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: cleanTopic.take(36)
        val header = root["headerLabel"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: title.take(28)
        val theme = runCatching { ColorTheme.valueOf(root["theme"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .getOrDefault(currentProject.theme)
        val transition = runCatching { SceneTransitionStyle.valueOf(root["transitionStyle"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .getOrDefault(currentProject.transitionStyle)
        val bgm = runCatching { MotionBgmStyle.valueOf(root["bgmStyle"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .getOrDefault(currentProject.bgmStyle)
        val rootV2Style = runCatching { MotionV2Style.valueOf(root["v2Style"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .getOrDefault(currentProject.v2Style)
        val igCap = root["instagramCaption"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val ctaKw = root["ctaKeyword"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: currentProject.commentCta.keyword

        val validLayouts = MotionV2Layout.entries.filter { it != MotionV2Layout.AUTO }
        val allowedSfx = setOf("whoosh", "pop", "marker", "click", "paper", "stamp", "chime")
        val allStyles = MotionV2Style.entries

        val scenesArray = root["scenes"]?.jsonArray.orEmpty()
        val expectedLastIdx = maxOf(scenesArray.lastIndex, targetScenes - 1)
        val parsedScenes = scenesArray.mapIndexedNotNull { idx, elem ->
            val obj = elem.jsonObject
            val tpl = runCatching { SceneTemplate.valueOf(obj["template"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
                .getOrDefault(SceneTemplate.HERO_LOGO)
            val sceneStyleRaw = obj["v2Style"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val parsedStyle = runCatching { MotionV2Style.valueOf(sceneStyleRaw) }.getOrNull()
            val effectiveStyle = when {
                !currentProject.v2AutoMixStyles -> rootV2Style
                parsedStyle != null -> parsedStyle
                else -> allStyles[(rootV2Style.ordinal + idx) % allStyles.size]
            }
            val parsedLayout = runCatching { MotionV2Layout.valueOf(obj["v2Layout"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
                .getOrDefault(MotionV2Layout.AUTO)
            val fallbackLayout = when (idx) {
                0 -> MotionV2Layout.HERO_HOOK
                expectedLastIdx -> MotionV2Layout.OUTRO_CTA
                else -> validLayouts[idx % validLayouts.size]
            }
            val finalLayout = if (parsedLayout == MotionV2Layout.AUTO) fallbackLayout else parsedLayout
            val headline = obj["headline"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val rawHighlight = obj["highlightWord"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            val highlightWord = rawHighlight.ifBlank {
                pickHighlightFallback(headline)
            }
            val rawSfx = obj["sfxCue"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().lowercase()
            val sfxCue = if (rawSfx in allowedSfx) rawSfx else defaultSfxForStyle(effectiveStyle, idx, expectedLastIdx)
            val timeLabel = obj["timeLabel"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                .ifBlank { if (effectiveStyle == MotionV2Style.NIGHT_TO_DAWN) defaultTimeLabel(idx, maxOf(scenesArray.size, targetScenes)) else "" }

            val cards = obj["cards"]?.jsonArray?.map { ce ->
                val c = ce.jsonObject
                MotionSceneCardItem(
                    title = c["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    subtitle = c["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    badge = c["badge"]?.jsonPrimitive?.contentOrNull ?: "فعال",
                    iconText = c["iconText"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.orEmpty()
            val caps = obj["captions"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
            val dur = obj["durationSec"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()?.coerceIn(3f, 15f) ?: 6.0f
            MotionSceneItem(
                orderIndex = idx,
                template = tpl,
                headline = headline,
                subheadline = obj["subheadline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                narrationText = obj["narrationText"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                captions = caps,
                cards = cards,
                durationSec = dur,
                highlightWord = highlightWord,
                v2Style = effectiveStyle,
                v2Layout = finalLayout,
                sfxCue = sfxCue,
                timeLabel = timeLabel
            )
        }

        require(parsedScenes.isNotEmpty()) { "سکانسی در خروجی هوش مصنوعی یافت نشد." }
        val normalizedScenes = normalizeSceneCount(
            scenes = parsedScenes,
            targetCount = targetScenes,
            topic = cleanTopic,
            defaultStyle = rootV2Style,
            autoMixStyles = currentProject.v2AutoMixStyles
        )

        return currentProject.copy(
            title = title,
            topic = cleanTopic,
            headerLabel = header,
            theme = theme,
            transitionStyle = transition,
            bgmStyle = bgm,
            v2Style = rootV2Style,
            requestedSceneCount = targetScenes,
            instagramCaption = igCap.ifBlank { currentProject.instagramCaption },
            commentCta = currentProject.commentCta.copy(keyword = ctaKw),
            scenes = normalizedScenes
        )
    }

    private fun normalizeSceneCount(
        scenes: List<MotionSceneItem>,
        targetCount: Int,
        topic: String,
        defaultStyle: MotionV2Style,
        autoMixStyles: Boolean
    ): List<MotionSceneItem> {
        if (scenes.size == targetCount) return scenes.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        if (scenes.size > targetCount) return scenes.take(targetCount).mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        val extras = mutableListOf<MotionSceneItem>()
        extras.addAll(scenes)
        val templates = SceneTemplate.entries
        val styles = MotionV2Style.entries
        val layouts = listOf(
            MotionV2Layout.NODE_CONNECTOR,
            MotionV2Layout.CHECKLIST_NOTE,
            MotionV2Layout.TIMELINE_STEPS,
            MotionV2Layout.CHART_METRICS,
            MotionV2Layout.SPLIT_TABLET_DIFF,
            MotionV2Layout.QUOTE_STAMP
        )
        val startOffset = scenes.size
        while (extras.size < targetCount) {
            val idx = extras.size
            val isLast = idx == targetCount - 1
            val tpl = templates[(startOffset + idx * 3) % templates.size]
            val style = if (autoMixStyles) styles[(defaultStyle.ordinal + idx) % styles.size] else defaultStyle
            val layout = if (isLast) MotionV2Layout.OUTRO_CTA else layouts[idx % layouts.size]
            val headline = if (isLast) "همین حالا شروع کن" else "گام ${idx + 1}: اجرای سریع"
            extras.add(
                MotionSceneItem(
                    orderIndex = idx,
                    template = tpl,
                    headline = headline,
                    subheadline = topic.take(40),
                    narrationText = if (isLast) {
                        "برای دریافت اطلاعات بیشتر و استفاده از «${topic.take(36)}»، همین حالا اقدام کنید."
                    } else {
                        "در بخش ${idx + 1} به جزئیات کاربردی «${topic.take(36)}» می‌پردازیم."
                    },
                    captions = listOf(if (isLast) "اقدام نهایی" else "گام ${idx + 1}", topic.take(28)),
                    durationSec = 5.5f,
                    highlightWord = if (isLast) "شروع" else "سریع",
                    v2Style = style,
                    v2Layout = layout,
                    sfxCue = defaultSfxForStyle(style, idx, targetCount - 1),
                    timeLabel = if (style == MotionV2Style.NIGHT_TO_DAWN) defaultTimeLabel(idx, targetCount) else ""
                )
            )
        }
        return extras
    }

    private fun pickHighlightFallback(headline: String): String {
        val words = headline.split(Regex("\\s+")).filter { it.length >= 3 }
        return words.lastOrNull().orEmpty()
    }

    private fun defaultSfxForStyle(style: MotionV2Style, idx: Int, lastIdx: Int): String = when {
        idx == lastIdx -> "click"
        style == MotionV2Style.PAPER_COLLAGE -> "paper"
        style == MotionV2Style.VINTAGE_EDITORIAL -> "stamp"
        style == MotionV2Style.MINIMAL_BLUEPRINT || style == MotionV2Style.CREAM_GRID_EDU -> "marker"
        style == MotionV2Style.NIGHT_TO_DAWN -> "chime"
        idx == 0 -> "whoosh"
        else -> "pop"
    }

    private fun defaultTimeLabel(idx: Int, count: Int): String {
        val labels = listOf("۲۳:۰۰", "۰۱:۳۰", "۰۴:۰۰", "۰۶:۰۰", "۰۷:۳۰")
        val pos = if (count <= 1) 0 else ((idx.toFloat() / (count - 1).coerceAtLeast(1)) * labels.lastIndex).toInt()
        return labels[pos.coerceIn(0, labels.lastIndex)]
    }

    private val codeFenceRegex = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE)

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val match = codeFenceRegex.find(trimmed)
        val stripped = (match?.groupValues?.getOrNull(1) ?: trimmed)
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start in 0 until end) stripped.substring(start, end + 1) else stripped
    }
}
