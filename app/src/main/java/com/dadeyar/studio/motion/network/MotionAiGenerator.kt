package com.dadeyar.studio.motion.network

import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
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

        val allTemplateNames = SceneTemplate.entries.joinToString(", ") { it.name }
        val allThemeNames = ColorTheme.entries.joinToString(", ") { "${it.name} (${it.styleBadgeFa})" }
        val allTransitions = SceneTransitionStyle.entries.joinToString(", ") { it.name }

        val systemPrompt = """
            You are an expert Iranian Persian social media motion graphics scriptwriter and director.
            Output ONLY valid JSON with this exact schema:
            {
              "title": "short Persian title",
              "headerLabel": "short 2-4 word Persian header badge",
              "theme": "exact enum name from ColorTheme list",
              "transitionStyle": "exact enum name from SceneTransitionStyle list",
              "bgmStyle": "UPBEAT_REELS | MODERN_TECH | CALM_EDU",
              "instagramCaption": "engaging Persian caption with 4 relevant hashtags",
              "ctaKeyword": "short 1-word Persian comment keyword",
              "scenes": [
                {
                  "template": "exact enum name from SceneTemplate list",
                  "headline": "punchy Persian headline",
                  "subheadline": "short Persian subheadline",
                  "narrationText": "natural spoken Iranian Persian narration (2-3 sentences)",
                  "captions": ["short subtitle line 1", "short subtitle line 2"],
                  "cards": [
                    {"title": "short title", "subtitle": "short desc", "badge": "جدید", "iconText": "✨"}
                  ],
                  "durationSec": 6.5
                }
              ]
            }
            Design rules:
            - Pick EXACTLY $targetScenes diverse templates matching $targetScenes distinct scenes in the "scenes" array from: [$allTemplateNames]
            - Pick matching visual theme from: [$allThemeNames] (consider light editorial/pastel/minimal themes for lifestyle, beauty, education, cafe; dark neon/brutalist/crimson for tech, cinema, bold hooks!)
            - Pick transition from: [$allTransitions]
            - Write narration strictly in fluent contemporary Iranian Tehrani Persian (NEVER Afghan Dari/Tajik vocabulary), with light clarifying diacritics only (کسره اضافه و رفع ابهام، بدون سکون/تنوین غیرطبیعی) and natural punctuation so edge-tts pronounces every sentence smoothly.
        """.trimIndent()

        val res = aiService.generateText(
            settings = settings,
            systemPrompt = systemPrompt,
            userPrompt = "موضوع ریلز / موشن‌گرافیک: $cleanTopic\nفرمت خروجی: ${currentProject.aspectRatio.labelFa}\nتعداد سکانس دقیق مورد نیاز: $targetScenes شات"
        )

        return res.mapCatching { raw ->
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
            val igCap = root["instagramCaption"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val ctaKw = root["ctaKeyword"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
                ?: currentProject.commentCta.keyword

            val scenesArray = root["scenes"]?.jsonArray.orEmpty()
            val parsedScenes = scenesArray.mapIndexedNotNull { idx, elem ->
                val obj = elem.jsonObject
                val tpl = runCatching { SceneTemplate.valueOf(obj["template"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
                    .getOrDefault(SceneTemplate.HERO_LOGO)
                val cards = obj["cards"]?.jsonArray?.map { ce ->
                    val c = ce.jsonObject
                    MotionSceneCardItem(
                        title = c["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        subtitle = c["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        badge = c["badge"]?.jsonPrimitive?.contentOrNull ?: "فعال",
                        iconText = c["iconText"]?.jsonPrimitive?.contentOrNull ?: "✨"
                    )
                }.orEmpty()
                val caps = obj["captions"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
                val dur = obj["durationSec"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()?.coerceIn(3f, 15f) ?: 6.0f
                MotionSceneItem(
                    orderIndex = idx,
                    template = tpl,
                    headline = obj["headline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    subheadline = obj["subheadline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    narrationText = obj["narrationText"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    captions = caps,
                    cards = cards,
                    durationSec = dur
                )
            }

            require(parsedScenes.isNotEmpty()) { "سکانسی در خروجی هوش مصنوعی یافت نشد." }
            val normalizedScenes = normalizeSceneCount(parsedScenes, targetScenes, cleanTopic)

            currentProject.copy(
                title = title,
                topic = cleanTopic,
                headerLabel = header,
                theme = theme,
                transitionStyle = transition,
                bgmStyle = bgm,
                requestedSceneCount = targetScenes,
                instagramCaption = igCap.ifBlank { currentProject.instagramCaption },
                commentCta = currentProject.commentCta.copy(keyword = ctaKw),
                scenes = normalizedScenes
            )
        }
    }

    private fun normalizeSceneCount(
        scenes: List<MotionSceneItem>,
        targetCount: Int,
        topic: String
    ): List<MotionSceneItem> {
        if (scenes.size == targetCount) return scenes.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        if (scenes.size > targetCount) return scenes.take(targetCount).mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        val extras = mutableListOf<MotionSceneItem>()
        extras.addAll(scenes)
        val templates = SceneTemplate.entries
        val startOffset = scenes.size
        while (extras.size < targetCount) {
            val idx = extras.size
            val tpl = templates[(startOffset + idx * 3) % templates.size]
            extras.add(
                MotionSceneItem(
                    orderIndex = idx,
                    template = tpl,
                    headline = if (idx == targetCount - 1) "جمع‌بندی و اقدام نهایی" else "نکته کلیدی ${idx + 1}",
                    subheadline = topic.take(40),
                    narrationText = if (idx == targetCount - 1) {
                        "برای دریافت اطلاعات بیشتر و استفاده از «${topic.take(36)}»، همین حالا اقدام کنید."
                    } else {
                        "در بخش ${idx + 1} به جزئیات کاربردی «${topic.take(36)}» می‌پردازیم."
                    },
                    captions = listOf("نکته ${idx + 1}", topic.take(28)),
                    durationSec = 5.5f
                )
            )
        }
        return extras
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
