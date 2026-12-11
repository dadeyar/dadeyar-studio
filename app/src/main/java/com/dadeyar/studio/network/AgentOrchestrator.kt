package com.dadeyar.studio.network

import android.content.Context
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.KenBurnsStyle
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.ProjectType
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.CommercialVideoMerger
import com.dadeyar.studio.engine.OfflineShotGenerator
import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.engine.PersianSpeechNormalizer
import com.dadeyar.studio.engine.VideoSkillLearner
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.engine.MotionVideoExporter
import com.dadeyar.studio.motion.model.AgentMusicMode
import com.dadeyar.studio.motion.model.AgentOutputKind
import com.dadeyar.studio.motion.model.AgentSceneDraft
import com.dadeyar.studio.motion.model.AgentSession
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.CommentCtaConfig
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.model.CustomThemeSpec
import com.dadeyar.studio.motion.model.LearnedVideoSkill
import com.dadeyar.studio.motion.model.MotionBackgroundPattern
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.SkillTemplateBlueprint
import com.dadeyar.studio.motion.model.SkillTemplateSlot
import com.dadeyar.studio.motion.storage.AgentStorage
import com.dadeyar.studio.motion.storage.CreativeLibraryStorage
import com.dadeyar.studio.motion.storage.MotionStorage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.UUID

/**
 * Full-pipeline AI Agent orchestrator:
 * - Designs complete scenario, custom/library theme, custom/skill template, composed/library music,
 *   voiceover settings, subtitles, CTA/Outro options, and per-scene timings from user prompt
 * - Supports post-build live editing & re-composition
 * - Converts bidirectionally between [AgentSession] and [MotionProject] / [StudioProject]
 */
class AgentOrchestrator(
    private val aiService: AiProviderService,
    private val geminiTtsService: GeminiTtsService
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * Rewrites and structures a raw user prompt into a comprehensive, editable
     * Standard Video Production Prompt covering Subject, Music, Subtitles, Narrator
     * Persona & Mood, Video Atmosphere, Template, Theme, CTA, and exact Scene Breakdown.
     */
    suspend fun enhanceToStandardVideoPrompt(
        rawPrompt: String,
        outputKind: AgentOutputKind,
        aspectRatio: AspectRatio,
        requestedShotCount: Int = 5,
        settings: AppSettings,
        appliedSkill: LearnedVideoSkill? = null
    ): Result<String> {
        val clean = rawPrompt.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("ابتدا پرامپت کامل خود را وارد کنید."))
        }
        val targetShots = requestedShotCount.coerceIn(2, 12)
        val deterministicFallback = buildDeterministicStandardVideoPrompt(
            cleanPrompt = clean,
            outputKind = outputKind,
            aspectRatio = aspectRatio,
            requestedShotCount = targetShots,
            appliedSkill = appliedSkill
        )
        if (settings.aiApiKey.isBlank()) {
            return Result.success(deterministicFallback)
        }

        val skillInfo = appliedSkill?.let {
            "الگوی مهارت انتخابی: «${it.nameFa}» • تم: ${it.themeSpec.titleFa} • قالب: ${it.templateBlueprint.nameFa}"
        }.orEmpty()

        val sysPrompt = """
            You are an expert Iranian Persian Creative Director and Prompt Engineer for video & motion graphics production.
            Your task: Take the user's raw prompt and REWRITE + UPGRADE it into a crystal-clear, structured, production-ready **Standard Persian Video Prompt** that the user can review and edit directly before generating the video.
            Include ALL of these clearly labeled sections in fluent contemporary Iranian Tehrani Persian (NO arbitrary Arabic harakat/diacritics like کُردُن; plain clean Persian script only, no JSON or markdown code blocks):
            موضوع و هدف ویدئو: (مشخصات دقیق سوژه، پیام اصلی و هدف)
            جو، فضا و لحن کلی ویدئو: (انرژی، اتمسفر بصری و احساس حاکم بر ویدئو)
            تم ویدئو (پالت رنگی، نور و پس‌زمینه): (توصیف دقیق تم روشن یا تیره، رنگ‌های اصلی و مکمل)
            قالب ویدئو و ترنزیشن‌ها: (ساختار ارائه، نوع چینش سکانس‌ها، انیمیشن و افکت تغییر صحنه)
            موسیقی پس‌زمینه: (سبک موسیقی، سرعت/ریتم، سازبندی و حجم نسبت به صدا)
            شخصیت و لحن صحبت راوی: (جنسیت گوینده، شخصیت و لحن دقیق گویش فارسی معیار تهرانی)
            وضعیت و سبک زیرنویس: (نمایش فعال/غیرفعال، نوع نمایش دوخطی ریتمیک و کادر زیرنویس)
            فراخوان پایانی (CTA) و برند: (نیاز یا عدم نیاز به فراخوان کامنت/خرید در انتها)
            سکانس‌ها ($targetShots سکانس دقیق):
            سکانس ۱ (مدت پیشنهادی): [نقش سکانس] — [توصیف صحنه، تیتر نمایشی و خلاصه گفتار راوی]
            ... دقیقاً به تعداد $targetShots سکانس بنویس.
        """.trimIndent()

        val userMsg = """
            پرامپت خام کاربر:
            $clean

            مشخصات فنی فعلی:
            نوع خروجی: ${outputKind.titleFa}
            ابعاد تصویر: ${aspectRatio.labelFa}
            تعداد سکانس درخواستی: $targetShots شات
            $skillInfo
        """.trimIndent()

        val aiRes = aiService.generateText(
            settings = settings,
            systemPrompt = sysPrompt,
            userPrompt = userMsg,
            temperature = 0.4f
        )
        val formatted = aiRes.fold(
            onSuccess = { raw ->
                val stripped = raw.trim()
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                if (stripped.length >= 60) PersianSpeechNormalizer.sanitizeBrokenHarakat(stripped) else deterministicFallback
            },
            onFailure = { deterministicFallback }
        )
        return Result.success(formatted)
    }

    fun buildDeterministicStandardVideoPrompt(
        cleanPrompt: String,
        outputKind: AgentOutputKind,
        aspectRatio: AspectRatio,
        requestedShotCount: Int = 5,
        appliedSkill: LearnedVideoSkill? = null
    ): String {
        val shots = requestedShotCount.coerceIn(2, 12)
        val topicLine = cleanPrompt.trim().lineSequence().firstOrNull()?.take(110).orEmpty()
        val themeHint = appliedSkill?.themeSpec?.let { "${it.titleFa} (${it.styleBadgeFa})" }
            ?: "تم مدرن و پرکنتراست متناسب با موضوع"
        val templateHint = appliedSkill?.templateBlueprint?.let { "${it.nameFa} با ترنزیشن ${it.transitionStyle.titleFa}" }
            ?: "ساختار قلاب ۳ ثانیه‌ای، معرفی مسئله، ارائه راه‌حل/مزایا و جمع‌بندی"
        val musicHint = appliedSkill?.musicRecipe?.let { "${it.titleFa} (${it.bpm.toInt()} BPM)" }
            ?: "موسیقی اختصاصی پرانرژی و هماهنگ با ریتم (${if (outputKind == AgentOutputKind.COMMERCIAL_VIDEO) "تبلیغاتی مدرن" else "موشن ریتمیک"})"

        return buildString {
            appendLine("موضوع و هدف ویدئو: $topicLine — معرفی حرفه‌ای و اثرگذار بر اساس پرامپت کاربر ($cleanPrompt)")
            appendLine("نوع خروجی و ابعاد: ${outputKind.titleFa} • ${aspectRatio.labelFa}")
            appendLine("جو، فضا و لحن کلی ویدئو: پرانرژی، مدرن، شفاف و متمرکز بر جذب سریع مخاطب در ۳ ثانیه اول")
            appendLine("تم ویدئو (رنگ، نور و پس‌زمینه): $themeHint")
            appendLine("قالب ویدئو و ترنزیشن‌ها: $templateHint")
            appendLine("موسیقی پس‌زمینه: $musicHint با کاهش خودکار صدا هنگام صحبت راوی")
            appendLine("شخصیت و لحن صحبت راوی: راوی حرفه‌ای فارسی‌زبان معیار تهرانی با لحن صمیمی، مطمئن و پرانرژی")
            appendLine("وضعیت و سبک زیرنویس: زیرنویس فارسی دقیق و هماهنگ با زمان گفتار، بدون غلط املایی و با کادر خوانا")
            appendLine("فراخوان پایانی (CTA): بر اساس نیاز پرامپت، دعوت واضح و محترمانه در سکانس پایانی")
            appendLine("سکانس‌ها ($shots سکانس):")
            for (i in 0 until shots) {
                val role = when (i) {
                    0 -> "قلاب آغازین (جذب توجه)"
                    shots - 1 -> "جمع‌بندی و نتیجه‌گیری"
                    1 -> "معرفی موضوع و چالش"
                    else -> "نکته کلیدی و مزیت ${i}"
                }
                appendLine("سکانس ${i + 1} (~۵ ثانیه): [$role] — نمایش تیتر متناسب و توضیح کوتاه به زبان روان تهرانی")
            }
        }.trim()
    }

    suspend fun designSessionFromPrompt(
        userPrompt: String,
        outputKind: AgentOutputKind,
        aspectRatio: AspectRatio,
        settings: AppSettings,
        library: CreativeLibraryStorage,
        appliedSkill: LearnedVideoSkill? = null,
        existingSession: AgentSession? = null,
        refinementFeedback: String = "",
        standardizedPrompt: String = existingSession?.standardizedPrompt.orEmpty(),
        requestedShotCount: Int = existingSession?.requestedShotCount ?: 5
    ): Result<AgentSession> {
        val cleanPrompt = userPrompt.trim()
        val cleanStandard = standardizedPrompt.trim()
        val effectivePrompt = cleanStandard.ifBlank { cleanPrompt }
        if (effectivePrompt.isBlank()) {
            return Result.failure(IllegalArgumentException("ابتدا پرامپت ویدئو را بنویسید یا پرامپت استاندارد را تکمیل کنید."))
        }
        val targetShots = requestedShotCount.coerceIn(2, 12)

        val tplNames = SceneTemplate.entries.joinToString(", ") { it.name }
        val trNames = SceneTransitionStyle.entries.joinToString(", ") { it.name }
        val patNames = MotionBackgroundPattern.entries.joinToString(", ") { it.name }

        val skillContext = if (appliedSkill != null) {
            """
            The user wants this video built following learned Skill "${appliedSkill.nameFa}":
            - Theme style: ${appliedSkill.themeSpec.titleFa} (isLight=${appliedSkill.themeSpec.isLight}, pattern=${appliedSkill.themeSpec.pattern.name})
            - Template slots: ${appliedSkill.templateBlueprint.slots.joinToString(" -> ") { "${it.roleNameFa}:${it.template.name}(${it.recommendedDurationSec}s)" }}
            """.trimIndent()
        } else ""

        val refineNote = if (refinementFeedback.isNotBlank() && existingSession != null) {
            """
            Modify/improve this existing scenario plan based on user's refinement instruction: "$refinementFeedback"
            Existing scenes summary: ${existingSession.scenes.joinToString(" | ") { "${it.headline}: ${it.narrationText}" }}
            """.trimIndent()
        } else ""

        val sysPrompt = """
            You are Dadeyar Autonomous Video Director AI. Design a complete production package strictly following the user's confirmed Standard Video Prompt.
            Output ONLY valid JSON:
            {
              "title": "عنوان کوتاه فارسی",
              "transitionStyle": "exact SceneTransitionStyle enum from [$trNames]",
              "subtitlesEnabled": true,
              "instagramCaption": "کپشن فارسی با ۴ هشتگ",
              "theme": {
                "titleFa": "نام تم اختصاصی",
                "styleBadgeFa": "برچسب ۲ کلمه‌ای",
                "bgTopHex": "#RRGGBB",
                "bgMidHex": "#RRGGBB",
                "bgBottomHex": "#RRGGBB",
                "accentPrimaryHex": "#RRGGBB",
                "accentSecondaryHex": "#RRGGBB",
                "isLight": false,
                "pattern": "exact MotionBackgroundPattern enum from [$patNames]",
                "subtitleStyleTagFa": "سبک زیرنویس"
              },
              "music": {
                "titleFa": "نام قطعه موسیقی اختصاصی",
                "moodTagFa": "حس موسیقی",
                "scaleName": "Minor | Major | Hijaz | Dorian",
                "bpm": 106,
                "drumEnergy": 0.22,
                "padWarmth": 0.24
              },
              "voice": {
                "gender": "FEMALE | MALE",
                "mood": "LUXURY | EXCITED | FRIENDLY | OFFICIAL"
              },
              "scenes": [
                {
                  "template": "exact SceneTemplate enum from [$tplNames]",
                  "headline": "تیتر کوتاه و جذاب فارسی",
                  "subheadline": "زیرعنوان کوتاه",
                  "narrationText": "گفتار روان و طبیعی تهرانی فارسی برای همین سکانس",
                  "captions": ["سطر اول زیرنویس", "سطر دوم زیرنویس"],
                  "cards": [{"title": "نکته", "subtitle": "توضیح کوتاه", "badge": "مهم", "iconText": "✨"}],
                  "visualPromptEn": "English cinematic shot prompt if rendered as real video",
                  "durationSec": 5.5
                }
              ]
            }
            Rules:
            - Write ALL Persian text in natural fluent Iranian Tehrani Persian WITHOUT arbitrary Arabic harakat (no کُردُن / شُدُن diacritics).
            - Produce EXACTLY $targetShots cohesive scenes matching the sequence and narrator/music/subtitle choices in the confirmed prompt. Each `narrationText` should match its `durationSec` (~2.2 Persian words per second).
            ${skillContext}
            ${refineNote}
        """.trimIndent()

        if (settings.aiApiKey.isBlank()) {
            val offline = buildDeterministicSession(
                cleanPrompt = cleanPrompt,
                outputKind = outputKind,
                aspectRatio = aspectRatio,
                settings = settings,
                library = library,
                appliedSkill = appliedSkill,
                existingSession = existingSession,
                standardizedPrompt = cleanStandard,
                requestedShotCount = targetShots
            )
            return Result.success(offline)
        }

        val combinedUserPrompt = buildString {
            if (cleanStandard.isNotBlank()) {
                appendLine("=== پرامپت استاندارد و ویرایش‌شده تاییدشده توسط کاربر ===")
                appendLine(cleanStandard)
                appendLine()
            }
            if (cleanPrompt.isNotBlank()) {
                appendLine("=== پرامپت اولیه کاربر ===")
                appendLine(cleanPrompt)
                appendLine()
            }
            appendLine("نوع خروجی: ${outputKind.titleFa}")
            appendLine("ابعاد: ${aspectRatio.labelFa}")
            appendLine("تعداد دقیق سکانس‌ها: $targetShots سکانس")
        }.trim()

        val res = aiService.generateText(
            settings = settings,
            systemPrompt = sysPrompt,
            userPrompt = combinedUserPrompt,
            temperature = 0.35f
        )

        val session = res.fold(
            onSuccess = { raw ->
                parseAiDesignedSession(
                    rawJson = raw,
                    cleanPrompt = cleanPrompt,
                    outputKind = outputKind,
                    aspectRatio = aspectRatio,
                    settings = settings,
                    library = library,
                    appliedSkill = appliedSkill,
                    existingSession = existingSession,
                    standardizedPrompt = cleanStandard,
                    requestedShotCount = targetShots
                )
            },
            onFailure = {
                buildDeterministicSession(
                    cleanPrompt = cleanPrompt,
                    outputKind = outputKind,
                    aspectRatio = aspectRatio,
                    settings = settings,
                    library = library,
                    appliedSkill = appliedSkill,
                    existingSession = existingSession,
                    standardizedPrompt = cleanStandard,
                    requestedShotCount = targetShots
                )
            }
        )
        return Result.success(session)
    }

    suspend fun composeCustomThemeWithAi(
        stylePrompt: String,
        settings: AppSettings,
        library: CreativeLibraryStorage
    ): CustomThemeSpec {
        val hint = stylePrompt.trim().ifBlank { "تم مدرن پرانرژی" }
        if (settings.aiApiKey.isNotBlank()) {
            val patNames = MotionBackgroundPattern.entries.joinToString(", ") { it.name }
            val sys = """
                Design a cohesive color theme palette for Persian motion graphics. Output ONLY valid JSON:
                {"titleFa":"نام تم","styleBadgeFa":"برچسب","bgTopHex":"#RRGGBB","bgMidHex":"#RRGGBB","bgBottomHex":"#RRGGBB","accentPrimaryHex":"#RRGGBB","accentSecondaryHex":"#RRGGBB","isLight":false,"pattern":"one from [$patNames]","subtitleStyleTagFa":"سبک زیرنویس"}
            """.trimIndent()
            val aiRes = aiService.generateText(settings, sys, "پرامپت تم: $hint", temperature = 0.55f)
            if (aiRes.isSuccess) {
                runCatching {
                    val o = json.parseToJsonElement(extractJsonObject(aiRes.getOrThrow())).jsonObject
                    val isLight = o["isLight"]?.jsonPrimitive?.booleanOrNull ?: false
                    val spec = CustomThemeSpec(
                        titleFa = o["titleFa"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "تم $hint",
                        styleBadgeFa = o["styleBadgeFa"]?.jsonPrimitive?.contentOrNull ?: "تم سفارشی AI",
                        bgTop = parseHexLong(o["bgTopHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFFAF6F0 else 0xFF131C42,
                        bgMid = parseHexLong(o["bgMidHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFF5EFE6 else 0xFF070C1B,
                        bgBottom = parseHexLong(o["bgBottomHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFEBE1D1 else 0xFF03050C,
                        orb1 = parseHexLong(o["accentPrimaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFF22D3EE,
                        orb2 = parseHexLong(o["accentSecondaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFFF472B6,
                        accentPrimary = parseHexLong(o["accentPrimaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFF22D3EE,
                        accentSecondary = parseHexLong(o["accentSecondaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFFF472B6,
                        cardBg = if (isLight) 0xF4FFFFFFL else 0xDC0F172AL,
                        textPrimary = if (isLight) 0xFF0F172AL else 0xFFFFFFFFL,
                        textSecondary = if (isLight) 0xFF475569L else 0xFFCBD5E1L,
                        isLight = isLight,
                        pattern = runCatching { MotionBackgroundPattern.valueOf(o["pattern"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
                            .getOrDefault(MotionBackgroundPattern.CYBER_GRID),
                        subtitleStyleTagFa = o["subtitleStyleTagFa"]?.jsonPrimitive?.contentOrNull ?: "کادر زیرنویس شیشه‌ای"
                    )
                    library.upsertCustomTheme(spec)
                    return spec
                }
            }
        }
        val seedLight = hint.contains("روشن") || hint.contains("سفید") || hint.contains("مینیمال") || hint.contains("کرم")
        val fallback = CustomThemeSpec(
            titleFa = "تم اختصاصی: ${hint.take(24)}",
            styleBadgeFa = if (seedLight) "روشن اختصاصی" else "تیره اختصاصی",
            bgTop = if (seedLight) 0xFFF8FAFC else 0xFF1E1B4B,
            bgMid = if (seedLight) 0xFFEFF6FF else 0xFF0F172A,
            bgBottom = if (seedLight) 0xFFE2E8F0 else 0xFF020617,
            orb1 = 0xFF0EA5E9,
            orb2 = 0xFFEC4899,
            accentPrimary = if (seedLight) 0xFF0284C7 else 0xFF38BDF8,
            accentSecondary = if (seedLight) 0xFFDB2777 else 0xFFF472B6,
            cardBg = if (seedLight) 0xF4FFFFFF else 0xD80F172A,
            textPrimary = if (seedLight) 0xFF0F172A else 0xFFFFFFFF,
            textSecondary = if (seedLight) 0xFF475569 else 0xFFCBD5E1,
            isLight = seedLight,
            pattern = if (seedLight) MotionBackgroundPattern.MINIMAL_CLEAN else MotionBackgroundPattern.ORGANIC_WAVES
        )
        library.upsertCustomTheme(fallback)
        return fallback
    }

    suspend fun composeNewMusicTrack(
        moodPrompt: String,
        settings: AppSettings,
        library: CreativeLibraryStorage
    ): CustomMusicRecipe {
        val hint = moodPrompt.trim().ifBlank { "موسیقی مدرن انگیزشی" }
        var recipe = CustomMusicRecipe(
            titleFa = "آهنگ اختصاصی: ${hint.take(26)}",
            moodTagFa = hint.take(28),
            scaleName = if (hint.contains("سنتی") || hint.contains("ایرانی")) "Hijaz" else if (hint.contains("شاد") || hint.contains("فروش")) "Major" else "Minor",
            bpm = if (hint.contains("آرام") || hint.contains("لوکس")) 82.0 else if (hint.contains("هیجان") || hint.contains("ورزش")) 122.0 else 104.0
        )
        if (settings.aiApiKey.isNotBlank()) {
            val sys = """
                Compose a parametric instrumental BGM recipe for a Persian video. Output ONLY JSON:
                {"titleFa":"نام آهنگ فارسی","moodTagFa":"حس","scaleName":"Minor|Major|Hijaz|Dorian","bpm":108,"drumEnergy":0.22,"hatEnergy":0.06,"padWarmth":0.24,"bassPresence":0.26}
            """.trimIndent()
            val res = aiService.generateText(settings, sys, "سبک آهنگ: $hint", temperature = 0.65f)
            if (res.isSuccess) {
                runCatching {
                    val o = json.parseToJsonElement(extractJsonObject(res.getOrThrow())).jsonObject
                    val scale = o["scaleName"]?.jsonPrimitive?.contentOrNull ?: recipe.scaleName
                    val (chords, arps) = VideoSkillLearner.defaultChordsAndArpForScale(scale)
                    recipe = recipe.copy(
                        titleFa = o["titleFa"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: recipe.titleFa,
                        moodTagFa = o["moodTagFa"]?.jsonPrimitive?.contentOrNull ?: recipe.moodTagFa,
                        scaleName = scale,
                        bpm = o["bpm"]?.jsonPrimitive?.doubleOrNull?.coerceIn(60.0, 148.0) ?: recipe.bpm,
                        chordFrequencies = chords,
                        arpFrequencies = arps,
                        drumEnergy = o["drumEnergy"]?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 0.38f) ?: 0.22f,
                        hatEnergy = o["hatEnergy"]?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 0.12f) ?: 0.06f,
                        padWarmth = o["padWarmth"]?.jsonPrimitive?.floatOrNull?.coerceIn(0.08f, 0.40f) ?: 0.24f,
                        bassPresence = o["bassPresence"]?.jsonPrimitive?.floatOrNull?.coerceIn(0.05f, 0.38f) ?: 0.26f
                    )
                }
            }
        } else {
            val (chords, arps) = VideoSkillLearner.defaultChordsAndArpForScale(recipe.scaleName)
            recipe = recipe.copy(chordFrequencies = chords, arpFrequencies = arps)
        }
        return library.upsertCustomMusic(recipe, autoRenderWav = true)
    }

    fun saveSessionBlueprintAsSkill(
        session: AgentSession,
        library: CreativeLibraryStorage
    ): LearnedVideoSkill {
        val activeTheme = session.resolvedTheme()
        val themeSpec = CustomThemeSpec(
            titleFa = if (session.useCustomTheme && session.customTheme != null) session.customTheme.titleFa else "تم ${session.title}",
            styleBadgeFa = activeTheme.styleBadgeFa,
            bgTop = activeTheme.bgTop,
            bgMid = activeTheme.bgMid,
            bgBottom = activeTheme.bgBottom,
            orb1 = activeTheme.orb1,
            orb2 = activeTheme.orb2,
            accentPrimary = activeTheme.accentPrimary,
            accentSecondary = activeTheme.accentSecondary,
            cardBg = activeTheme.cardBg,
            textPrimary = activeTheme.textPrimary,
            textSecondary = activeTheme.textSecondary,
            isLight = activeTheme.isLight,
            pattern = activeTheme.pattern
        )
        val slots = session.scenes.mapIndexed { idx, s ->
            SkillTemplateSlot(
                orderIndex = idx,
                roleNameFa = s.headline.take(24).ifBlank { "بخش ${idx + 1}" },
                template = s.template,
                headlineHintFa = s.headline,
                subheadlineHintFa = s.subheadline,
                narrationPacingHintFa = s.narrationText,
                recommendedDurationSec = s.durationSec
            )
        }
        val avgDur = (session.scenes.map { it.durationSec }.average().toFloat()).takeIf { !it.isNaN() } ?: 5.0f
        val skill = LearnedVideoSkill(
            nameFa = session.templateBlueprintNameFa.ifBlank { "الگوی ${session.title}" },
            sourceVideoName = "ساخته‌شده در ایجنت",
            sourceSummaryFa = session.userPrompt.take(140),
            visualAnalysisFa = "${session.aspectRatio.labelFa} • ${session.transitionStyle.titleFa}",
            audioMusicAnalysisFa = session.customMusicRecipe?.titleFa ?: session.builtInBgmStyle.titleFa,
            themeSpec = themeSpec,
            templateBlueprint = SkillTemplateBlueprint(
                nameFa = "قالب ${session.title}",
                pacingSummaryFa = "${slots.size} سکانس • میانگین ${"%.1f".format(avgDur)}ثانیه",
                transitionStyle = session.transitionStyle,
                aspectRatio = session.aspectRatio,
                preferredVoiceGender = if (session.ttsEngine == AiTtsMode.GEMINI_AUDIO) session.geminiVoice.gender else session.edgeVoice.gender,
                preferredMood = session.voiceMood,
                preferredBgmStyle = session.builtInBgmStyle,
                avgShotDurationSec = avgDur,
                slots = slots
            ),
            musicRecipe = session.customMusicRecipe
        )
        library.upsertSkill(skill)
        return skill
    }

    suspend fun synthesizeAllScenesAndSyncDurations(
        session: AgentSession,
        settings: AppSettings,
        agentStorage: AgentStorage,
        onStatus: (String) -> Unit
    ): Result<AgentSession> {
        val voiceCfg = VoiceConfig(
            edgeVoice = session.edgeVoice,
            geminiVoice = session.geminiVoice,
            mood = session.voiceMood
        )
        val updatedScenes = session.scenes.toMutableList()
        var synthesized = 0
        var firstErr: String? = null
        val engineVoiceId = if (session.ttsEngine == AiTtsMode.GEMINI_AUDIO) session.geminiVoice.apiName else session.edgeVoice.neuralName

        for (i in updatedScenes.indices) {
            val sc = updatedScenes[i]
            val wavFile = agentStorage.sessionAudioFile(session.id, sc.id)
            if (sc.useCustomAudio && wavFile.exists() && wavFile.length() > 44L) {
                val customDur = com.dadeyar.studio.engine.WavUtils.readDurationSec(wavFile)
                updatedScenes[i] = sc.copy(
                    audioFileName = wavFile.name,
                    durationSec = (customDur + settings.scenePostAudioPadSec).coerceIn(2.5f, 180f)
                )
                synthesized++
                continue
            }
            if (sc.narrationText.isBlank()) continue
            val cleanNarration = PersianSpeechNormalizer.sanitizeBrokenHarakat(sc.narrationText)
            val cacheKey = com.dadeyar.studio.engine.WavUtils.computeAudioCacheKey(
                text = cleanNarration,
                engineTag = session.ttsEngine.name,
                voiceTag = engineVoiceId,
                moodTag = session.voiceMood.name
            )
            if (com.dadeyar.studio.engine.WavUtils.isAudioCacheHit(wavFile, cacheKey)) {
                val stats = com.dadeyar.studio.engine.WavUtils.analyzeWavAudio(wavFile)
                if (stats != null && stats.isAudible) {
                    onStatus("استفاده از صدای آماده سکانس ${i + 1} از ${updatedScenes.size} (صرفه‌جویی سهمیه)...")
                    updatedScenes[i] = sc.copy(
                        audioFileName = wavFile.name,
                        durationSec = (stats.durationSec + settings.scenePostAudioPadSec).coerceIn(2.5f, 180f)
                    )
                    synthesized++
                    continue
                }
            }
            onStatus("تولید صدای سکانس ${i + 1} از ${updatedScenes.size}...")
            val res = geminiTtsService.synthesizeSpeechDetailed(
                settings = settings,
                text = cleanNarration,
                voiceConfig = voiceCfg,
                outWavFile = wavFile,
                preferredModeOverride = session.ttsEngine
            )
            if (res.isSuccess) {
                val out = res.getOrThrow()
                com.dadeyar.studio.engine.WavUtils.writeAudioCacheTag(wavFile, cacheKey)
                updatedScenes[i] = sc.copy(
                    audioFileName = wavFile.name,
                    durationSec = (out.durationSec + settings.scenePostAudioPadSec).coerceIn(2.5f, 180f)
                )
                synthesized++
                if (session.ttsEngine == AiTtsMode.GEMINI_AUDIO && i < updatedScenes.lastIndex) {
                    kotlinx.coroutines.delay(750L)
                }
            } else if (firstErr == null) {
                firstErr = res.exceptionOrNull()?.localizedMessage
            }
        }

        if (synthesized == 0 && updatedScenes.any { it.narrationText.isNotBlank() }) {
            return Result.failure(IllegalStateException(firstErr ?: "تولید صوت سکانس‌ها ناموفق بود."))
        }
        return Result.success(session.copy(scenes = updatedScenes))
    }

    suspend fun renderAgentVideo(
        context: Context,
        session: AgentSession,
        settings: AppSettings,
        agentStorage: AgentStorage,
        motionStorage: MotionStorage,
        onProgress: (Float, String) -> Unit
    ): Result<AgentSession> {
        if (session.scenes.isEmpty()) {
            return Result.failure(IllegalArgumentException("حداقل یک سکانس در سناریو لازم است."))
        }

        onProgress(0.05f, "تولید صداگذاری و همگام‌سازی خودکار مدت سکانس‌ها...")
        val syncedRes = synthesizeAllScenesAndSyncDurations(session, settings, agentStorage) { msg ->
            onProgress(0.18f, msg)
        }
        if (syncedRes.isFailure) {
            return Result.failure(syncedRes.exceptionOrNull() ?: IllegalStateException("خطا در تولید صوت"))
        }
        val synced = syncedRes.getOrThrow()
        val outMp4 = agentStorage.sessionExportFile(synced.id)

        if (synced.outputKind == AgentOutputKind.MOTION_GRAPHICS) {
            val motionProject = toMotionProject(synced)
            val audioMap = synced.scenes.associate { it.id to agentStorage.sessionAudioFile(synced.id, it.id) }
            val overlayImages = synced.scenes.mapNotNull { sc ->
                val p = sc.mediaPath?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val f = File(p)
                if (f.exists()) f.name to f else null
            }.toMap()
            val brandLogo = motionStorage.loadBrandLogoBitmap(synced.brandOutro)
            val exporter = MotionVideoExporter(context)
            val expRes = exporter.exportToGallery(
                project = motionProject,
                sceneAudioFiles = audioMap,
                sceneOverlayImageFiles = overlayImages,
                brandOutro = synced.brandOutro,
                brandLogoBitmap = brandLogo,
                alsoSaveLocalCopy = outMp4,
                saveToGallery = true,
                audioSceneLeadOffsetSec = settings.audioSceneLeadOffsetSec,
                postAudioPadSec = settings.scenePostAudioPadSec,
                onProgress = { p, msg ->
                    onProgress(0.25f + p * 0.75f, msg)
                }
            )
            return expRes.map {
                synced.copy(exportedMp4Path = outMp4.absolutePath)
            }
        } else {
            val workDir = File(context.cacheDir, "agent_comm_${synced.id.take(8)}").apply { mkdirs() }
            val commProj = prepareCommercialRenderProject(
                context = context,
                session = synced,
                agentStorage = agentStorage,
                workDir = workDir,
                onProgress = onProgress
            )
            val mergeRes = CommercialVideoMerger.mergeCommercialProject(
                context = context,
                project = commProj,
                product = null,
                workDir = workDir,
                audioSceneLeadOffsetSec = settings.audioSceneLeadOffsetSec,
                onProgress = { p, msg ->
                    onProgress(0.50f + p * 0.48f, msg)
                }
            )
            return mergeRes.mapCatching { rendered ->
                rendered.copyTo(outMp4, overwrite = true)
                synced.copy(exportedMp4Path = outMp4.absolutePath)
            }
        }
    }

    fun toMotionProject(session: AgentSession, targetProjectId: String? = null): MotionProject {
        val scenes = session.scenes.mapIndexed { idx, s ->
            val mediaOverlay = s.mediaPath?.takeIf { it.isNotBlank() }?.let { path ->
                com.dadeyar.studio.motion.model.SceneMediaOverlay(fileName = File(path).name, isVideo = false)
            }
            MotionSceneItem(
                id = s.id,
                orderIndex = idx,
                template = s.template,
                headline = s.headline,
                subheadline = s.subheadline,
                narrationText = s.narrationText,
                captions = s.captions,
                cards = s.cards,
                audioFileName = s.audioFileName,
                mediaOverlay = mediaOverlay,
                durationSec = s.durationSec
            )
        }
        return MotionProject(
            id = targetProjectId ?: session.linkedMotionProjectId ?: UUID.randomUUID().toString(),
            title = session.title,
            topic = session.userPrompt,
            aspectRatio = session.aspectRatio,
            theme = session.builtInTheme,
            customTheme = if (session.useCustomTheme) session.customTheme else null,
            appliedSkillId = session.appliedSkillId,
            appliedMotionProfile = session.customTheme?.motionProfile,
            customMusicRecipe = if (session.musicMode == AgentMusicMode.CUSTOM_COMPOSED) session.customMusicRecipe else null,
            requestedSceneCount = scenes.size.coerceIn(2, 15),
            transitionStyle = session.transitionStyle,
            bgmStyle = if (session.musicMode == AgentMusicMode.LIBRARY_PRESET) session.builtInBgmStyle else MotionBgmStyle.NONE,
            bgmVolume = session.bgmVolume,
            showCaptions = session.subtitlesEnabled,
            showHeaderPill = session.showHeaderPill,
            headerLabel = session.headerLabel,
            voiceSource = if (session.ttsEngine == AiTtsMode.GEMINI_AUDIO) MotionVoiceSource.GEMINI_AUDIO_TTS else MotionVoiceSource.EDGE_TTS_IRANIAN,
            edgeVoice = session.edgeVoice,
            narratorVoice = session.geminiVoice,
            narratorMood = session.voiceMood,
            scenes = scenes,
            commentCta = session.commentCta,
            brandOutro = session.brandOutro,
            instagramCaption = session.instagramCaption,
            linkedAgentSessionId = session.id
        )
    }

    fun syncBackFromMotionProject(session: AgentSession, project: MotionProject): AgentSession {
        val mappedScenes = project.scenes.mapIndexed { idx, sc ->
            val prev = session.scenes.firstOrNull { it.id == sc.id }
            AgentSceneDraft(
                id = sc.id,
                orderIndex = idx,
                headline = sc.headline,
                subheadline = sc.subheadline,
                narrationText = sc.narrationText,
                captions = sc.captions,
                template = sc.template,
                cards = sc.cards,
                durationSec = sc.durationSec,
                visualPromptEn = prev?.visualPromptEn.orEmpty(),
                audioFileName = sc.audioFileName,
                mediaPath = prev?.mediaPath
            )
        }
        return session.copy(
            title = project.title,
            userPrompt = session.userPrompt,
            standardizedPrompt = session.standardizedPrompt,
            requestedShotCount = mappedScenes.size.coerceIn(2, 12),
            aspectRatio = project.aspectRatio,
            transitionStyle = project.transitionStyle,
            useCustomTheme = project.customTheme != null,
            builtInTheme = project.theme,
            customTheme = project.customTheme ?: session.customTheme,
            musicMode = when {
                project.customMusicRecipe != null -> AgentMusicMode.CUSTOM_COMPOSED
                project.bgmStyle != MotionBgmStyle.NONE -> AgentMusicMode.LIBRARY_PRESET
                else -> AgentMusicMode.NONE
            },
            builtInBgmStyle = project.bgmStyle,
            customMusicRecipe = project.customMusicRecipe ?: session.customMusicRecipe,
            bgmVolume = project.bgmVolume,
            subtitlesEnabled = project.showCaptions,
            showHeaderPill = project.showHeaderPill,
            headerLabel = project.headerLabel,
            ttsEngine = if (project.voiceSource == MotionVoiceSource.GEMINI_AUDIO_TTS) AiTtsMode.GEMINI_AUDIO else AiTtsMode.EDGE_TTS,
            edgeVoice = project.edgeVoice,
            geminiVoice = project.narratorVoice,
            voiceMood = project.narratorMood,
            commentCta = project.commentCta,
            brandOutro = project.brandOutro ?: session.brandOutro,
            scenes = mappedScenes,
            instagramCaption = project.instagramCaption,
            linkedMotionProjectId = project.id
        )
    }

    fun toCommercialDraftProject(
        session: AgentSession,
        agentStorage: AgentStorage,
        targetProjectId: String? = null
    ): StudioProject {
        val ratio = session.aspectRatio
        val scenes = session.scenes.mapIndexed { idx, s ->
            val audioFile = agentStorage.sessionAudioFile(session.id, s.id)
            val hasWav = audioFile.exists() && audioFile.length() > 44
            SceneItem(
                id = s.id,
                orderIndex = idx,
                title = s.headline.ifBlank { "سکانس ${idx + 1}" },
                durationSec = s.durationSec.toInt().coerceAtLeast(3),
                dialogueFaDiacritized = s.narrationText,
                visualActionEn = s.visualPromptEn,
                flowShotPromptEn = s.visualPromptEn,
                narrationAudioPath = if (hasWav) audioFile.absolutePath else "",
                convertedVoiceWavPath = if (hasWav) audioFile.absolutePath else "",
                audioChoice = if (hasWav) SceneAudioChoice.CUSTOM_VOICEOVER else SceneAudioChoice.FLOW_ORIGINAL
            )
        }
        val mappedBgm = when (session.musicMode) {
            AgentMusicMode.NONE -> BgmStyle.NONE
            AgentMusicMode.LIBRARY_PRESET -> when (session.builtInBgmStyle) {
                MotionBgmStyle.UPBEAT_REELS -> BgmStyle.UPBEAT_COMMERCIAL
                MotionBgmStyle.MODERN_TECH -> BgmStyle.MODERN_TECH
                MotionBgmStyle.CALM_EDU -> BgmStyle.LUXURY_WARM
                MotionBgmStyle.NONE -> BgmStyle.NONE
            }
            AgentMusicMode.CUSTOM_COMPOSED -> BgmStyle.LUXURY_WARM
        }
        return StudioProject(
            id = targetProjectId ?: session.linkedCommercialProjectId ?: UUID.randomUUID().toString(),
            name = session.title,
            briefGoalFa = session.userPrompt,
            projectType = ProjectType.COMMERCIAL_AD,
            aspectRatio = ratio,
            subtitlesEnabled = session.subtitlesEnabled,
            bgmStyle = mappedBgm,
            customBgmRecipe = if (session.musicMode == AgentMusicMode.CUSTOM_COMPOSED) session.customMusicRecipe else null,
            transitionStyle = session.transitionStyle,
            scenes = scenes,
            introEnabled = false,
            ctaEnabled = session.commentCta.enabled,
            ctaKeywordOrPhone = session.commentCta.keyword,
            ctaMessageFa = session.commentCta.headline,
            outroEnabled = session.brandOutro.enabled,
            outroBrandName = session.brandOutro.brandTitle,
            outroBrandHandle = session.brandOutro.pageHandle,
            stage = ProjectStage.SCENARIO_READY,
            linkedAgentSessionId = session.id
        )
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private suspend fun prepareCommercialRenderProject(
        context: Context,
        session: AgentSession,
        agentStorage: AgentStorage,
        workDir: File,
        onProgress: (Float, String) -> Unit
    ): StudioProject {
        val draft = toCommercialDraftProject(session, agentStorage)
        val total = draft.scenes.size.coerceAtLeast(1)
        val populated = draft.scenes.mapIndexed { idx, sceneItem ->
            val srcDraft = session.scenes.getOrNull(idx)
            val audioFile = agentStorage.sessionAudioFile(session.id, sceneItem.id)
            val hasWav = audioFile.exists() && audioFile.length() > 44
            val voiceDur = if (hasWav) WavUtils.readDurationSec(audioFile) else 0f
            val targetClipDur = maxOf(srcDraft?.durationSec ?: 5.0f, voiceDur + 0.30f).coerceIn(3f, 180f)
            val clipOut = File(workDir, "agent_clip_${sceneItem.id.take(8)}_${System.currentTimeMillis()}.mp4")
            onProgress(0.24f + 0.22f * idx / total, "رندر کلیپ سکانس ${idx + 1} از $total...")
            val existingMedia = srcDraft?.mediaPath?.takeIf { it.isNotBlank() && File(it).exists() }
            if (existingMedia != null && existingMedia.endsWith(".mp4", true)) {
                File(existingMedia).copyTo(clipOut, overwrite = true)
            } else {
                val srcImg = existingMedia?.let(::File) ?: createThemePosterBitmapFile(
                    session,
                    srcDraft ?: AgentSceneDraft(headline = sceneItem.title),
                    workDir
                )
                OfflineShotGenerator.renderKenBurnsShotMp4(
                    context = context,
                    sourceImageFile = srcImg,
                    ratio = session.aspectRatio,
                    durationSec = targetClipDur,
                    style = KenBurnsStyle.entries[idx % KenBurnsStyle.entries.size],
                    outMp4File = clipOut,
                    workDir = workDir,
                    onProgress = { _, _ -> }
                )
            }
            sceneItem.copy(renderedClipPath = clipOut.absolutePath)
        }
        return draft.copy(scenes = populated)
    }

    fun syncBackFromCommercialProject(session: AgentSession, project: StudioProject): AgentSession {
        val mapped = project.scenes.mapIndexed { idx, sc ->
            val prev = session.scenes.firstOrNull { it.id == sc.id }
            AgentSceneDraft(
                id = sc.id,
                orderIndex = idx,
                headline = sc.title,
                subheadline = prev?.subheadline.orEmpty(),
                narrationText = sc.dialogueFaDiacritized,
                captions = if (sc.dialogueFaDiacritized.isNotBlank()) listOf(sc.dialogueFaDiacritized) else emptyList(),
                template = prev?.template ?: SceneTemplate.HERO_LOGO,
                cards = prev?.cards.orEmpty(),
                durationSec = sc.durationSec.toFloat().coerceAtLeast(3f),
                visualPromptEn = sc.flowShotPromptEn.ifBlank { sc.visualActionEn },
                mediaPath = prev?.mediaPath
            )
        }
        return AgentSession(
            id = session.id,
            title = project.name,
            userPrompt = session.userPrompt,
            standardizedPrompt = session.standardizedPrompt,
            requestedShotCount = mapped.size.coerceIn(2, 12),
            outputKind = session.outputKind,
            aspectRatio = project.aspectRatio,
            transitionStyle = project.transitionStyle,
            useCustomTheme = session.useCustomTheme,
            builtInTheme = session.builtInTheme,
            customTheme = session.customTheme,
            appliedSkillId = session.appliedSkillId,
            templateBlueprintNameFa = session.templateBlueprintNameFa,
            musicMode = session.musicMode,
            builtInBgmStyle = session.builtInBgmStyle,
            customMusicRecipe = session.customMusicRecipe,
            bgmVolume = session.bgmVolume,
            subtitlesEnabled = project.subtitlesEnabled,
            showHeaderPill = session.showHeaderPill,
            headerLabel = session.headerLabel,
            ttsEngine = session.ttsEngine,
            edgeVoice = session.edgeVoice,
            geminiVoice = session.geminiVoice,
            voiceMood = session.voiceMood,
            commentCta = session.commentCta.copy(
                enabled = project.ctaEnabled ?: session.commentCta.enabled,
                keyword = project.ctaKeywordOrPhone,
                headline = project.ctaMessageFa
            ),
            brandOutro = session.brandOutro.copy(
                enabled = project.outroEnabled ?: session.brandOutro.enabled,
                brandTitle = project.outroBrandName,
                pageHandle = project.outroBrandHandle
            ),
            scenes = mapped,
            instagramCaption = session.instagramCaption,
            exportedMp4Path = project.finalOutputPath.ifBlank { session.exportedMp4Path },
            linkedMotionProjectId = session.linkedMotionProjectId,
            linkedCommercialProjectId = project.id
        )
    }

    fun copySessionAudiosToMotionProject(
        session: AgentSession,
        targetMotionProjectId: String,
        agentStorage: AgentStorage,
        motionStorage: MotionStorage
    ) {
        session.scenes.forEach { sc ->
            val src = agentStorage.sessionAudioFile(session.id, sc.id)
            if (src.exists() && src.length() > 44) {
                val dst = motionStorage.sceneAudioFile(targetMotionProjectId, sc.id)
                dst.parentFile?.mkdirs()
                runCatching { src.copyTo(dst, overwrite = true) }
            }
        }
    }

    fun copyMotionAudiosToSession(
        motionProject: MotionProject,
        targetSessionId: String,
        motionStorage: MotionStorage,
        agentStorage: AgentStorage
    ) {
        motionProject.scenes.forEach { sc ->
            val src = motionStorage.sceneAudioFile(motionProject.id, sc.id)
            if (src.exists() && src.length() > 44) {
                val dst = agentStorage.sessionAudioFile(targetSessionId, sc.id)
                dst.parentFile?.mkdirs()
                runCatching { src.copyTo(dst, overwrite = true) }
            }
        }
    }

    private fun createThemePosterBitmapFile(
        session: AgentSession,
        scene: AgentSceneDraft,
        workDir: File
    ): File {
        val th = session.resolvedTheme()
        val w = session.aspectRatio.width
        val h = session.aspectRatio.height
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val bgPaint = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(th.bgTop.toInt(), th.bgMid.toInt(), th.bgBottom.toInt()),
                null,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        val titlePaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = th.textPrimary.toInt()
            textSize = if (w < h) 60f else 54f
            isFakeBoldText = true
        }
        val text = PersianSpeechNormalizer.normalizePersianGlyphs(scene.headline.ifBlank { session.title })
        val layout = android.text.StaticLayout.Builder.obtain(text, 0, text.length, titlePaint, (w * 0.82f).toInt())
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(w * 0.09f, (h - layout.height) * 0.42f)
        layout.draw(canvas)
        canvas.restore()

        val outPng = File(workDir, "poster_${scene.id.take(8)}_${System.currentTimeMillis()}.png")
        outPng.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, it) }
        bmp.recycle()
        return outPng
    }

    private fun parseAiDesignedSession(
        rawJson: String,
        cleanPrompt: String,
        outputKind: AgentOutputKind,
        aspectRatio: AspectRatio,
        settings: AppSettings,
        library: CreativeLibraryStorage,
        appliedSkill: LearnedVideoSkill?,
        existingSession: AgentSession?,
        standardizedPrompt: String = "",
        requestedShotCount: Int = 5
    ): AgentSession {
        val targetShots = requestedShotCount.coerceIn(2, 12)
        val fallback = buildDeterministicSession(
            cleanPrompt = cleanPrompt,
            outputKind = outputKind,
            aspectRatio = aspectRatio,
            settings = settings,
            library = library,
            appliedSkill = appliedSkill,
            existingSession = existingSession,
            standardizedPrompt = standardizedPrompt,
            requestedShotCount = targetShots
        )
        return runCatching {
            val root = json.parseToJsonElement(extractJsonObject(rawJson)).jsonObject
            val title = root["title"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: fallback.title
            val transition = runCatching {
                SceneTransitionStyle.valueOf(root["transitionStyle"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().uppercase())
            }.getOrDefault(fallback.transitionStyle)
            val subs = root["subtitlesEnabled"]?.jsonPrimitive?.booleanOrNull ?: true

            val thObj = root["theme"]?.jsonObject
            val customTheme = if (appliedSkill != null) {
                appliedSkill.themeSpec
            } else if (thObj != null) {
                val isLight = thObj["isLight"]?.jsonPrimitive?.booleanOrNull ?: false
                CustomThemeSpec(
                    titleFa = thObj["titleFa"]?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "تم اختصاصی $title",
                    styleBadgeFa = thObj["styleBadgeFa"]?.jsonPrimitive?.contentOrNull ?: "سفارشی ایجنت",
                    bgTop = parseHexLong(thObj["bgTopHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFFAF6F0 else 0xFF131C42,
                    bgMid = parseHexLong(thObj["bgMidHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFF5EFE6 else 0xFF070C1B,
                    bgBottom = parseHexLong(thObj["bgBottomHex"]?.jsonPrimitive?.contentOrNull) ?: if (isLight) 0xFFEBE1D1 else 0xFF03050C,
                    orb1 = parseHexLong(thObj["accentPrimaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFF22D3EE,
                    orb2 = parseHexLong(thObj["accentSecondaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFFF472B6,
                    accentPrimary = parseHexLong(thObj["accentPrimaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFF22D3EE,
                    accentSecondary = parseHexLong(thObj["accentSecondaryHex"]?.jsonPrimitive?.contentOrNull) ?: 0xFFF472B6,
                    cardBg = if (isLight) 0xF4FFFFFFL else 0xDC0F172AL,
                    textPrimary = if (isLight) 0xFF0F172AL else 0xFFFFFFFFL,
                    textSecondary = if (isLight) 0xFF475569L else 0xFFCBD5E1L,
                    isLight = isLight,
                    pattern = runCatching { MotionBackgroundPattern.valueOf(thObj["pattern"]?.jsonPrimitive?.contentOrNull.orEmpty().uppercase()) }
                        .getOrDefault(if (isLight) MotionBackgroundPattern.MINIMAL_CLEAN else MotionBackgroundPattern.CYBER_GRID),
                    subtitleStyleTagFa = thObj["subtitleStyleTagFa"]?.jsonPrimitive?.contentOrNull ?: "کادر زیرنویس خوانا"
                ).also { library.upsertCustomTheme(it) }
            } else null

            val muObj = root["music"]?.jsonObject
            val scale = muObj?.get("scaleName")?.jsonPrimitive?.contentOrNull ?: "Minor"
            val (chords, arps) = VideoSkillLearner.defaultChordsAndArpForScale(scale)
            val musicRecipe = appliedSkill?.musicRecipe ?: CustomMusicRecipe(
                titleFa = muObj?.get("titleFa")?.jsonPrimitive?.contentOrNull?.ifBlank { null } ?: "موسیقی اختصاصی $title",
                moodTagFa = muObj?.get("moodTagFa")?.jsonPrimitive?.contentOrNull ?: "پرانرژی و هماهنگ",
                scaleName = scale,
                bpm = muObj?.get("bpm")?.jsonPrimitive?.doubleOrNull?.coerceIn(65.0, 145.0) ?: 104.0,
                chordFrequencies = chords,
                arpFrequencies = arps,
                drumEnergy = muObj?.get("drumEnergy")?.jsonPrimitive?.floatOrNull?.coerceIn(0f, 0.36f) ?: 0.20f,
                padWarmth = muObj?.get("padWarmth")?.jsonPrimitive?.floatOrNull?.coerceIn(0.08f, 0.38f) ?: 0.24f
            ).let { library.upsertCustomMusic(it, autoRenderWav = true) }

            val vObj = root["voice"]?.jsonObject
            val vGenderStr = vObj?.get("gender")?.jsonPrimitive?.contentOrNull.orEmpty().uppercase()
            val edgeV = if (vGenderStr == "MALE") EdgePersianVoice.FARID else EdgePersianVoice.DILARA
            val gemV = if (vGenderStr == "MALE") GeminiVoice.PUCK else GeminiVoice.DESPINA
            val vMood = runCatching {
                VoiceMood.valueOf(vObj?.get("mood")?.jsonPrimitive?.contentOrNull.orEmpty().uppercase())
            }.getOrDefault(settings.defaultGeminiMood)

            val parsedScenes = root["scenes"]?.jsonArray?.mapIndexedNotNull { idx, elem ->
                val o = elem.jsonObject
                val tpl = runCatching {
                    SceneTemplate.valueOf(o["template"]?.jsonPrimitive?.contentOrNull.orEmpty().uppercase())
                }.getOrDefault(fallback.scenes.getOrNull(idx)?.template ?: SceneTemplate.HERO_LOGO)
                val cards = o["cards"]?.jsonArray?.map { ce ->
                    val c = ce.jsonObject
                    MotionSceneCardItem(
                        title = c["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        subtitle = c["subtitle"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        badge = c["badge"]?.jsonPrimitive?.contentOrNull ?: "مهم",
                        iconText = c["iconText"]?.jsonPrimitive?.contentOrNull ?: "✨"
                    )
                }.orEmpty()
                val rawNar = o["narrationText"]?.jsonPrimitive?.contentOrNull.orEmpty()
                AgentSceneDraft(
                    orderIndex = idx,
                    headline = o["headline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    subheadline = o["subheadline"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    narrationText = PersianSpeechNormalizer.sanitizeBrokenHarakat(rawNar),
                    captions = o["captions"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty(),
                    template = tpl,
                    cards = cards,
                    durationSec = o["durationSec"]?.jsonPrimitive?.floatOrNull?.coerceIn(3f, 25f) ?: 5.5f,
                    visualPromptEn = o["visualPromptEn"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.orEmpty().ifEmpty { fallback.scenes }
            val normalizedScenes = normalizeAgentSceneCount(parsedScenes, targetShots, title)

            AgentSession(
                id = existingSession?.id ?: UUID.randomUUID().toString(),
                title = title,
                userPrompt = cleanPrompt.ifBlank { cleanTitleHint(standardizedPrompt) },
                standardizedPrompt = standardizedPrompt.ifBlank { existingSession?.standardizedPrompt.orEmpty() },
                requestedShotCount = targetShots,
                outputKind = outputKind,
                aspectRatio = aspectRatio,
                transitionStyle = transition,
                useCustomTheme = customTheme != null,
                builtInTheme = existingSession?.builtInTheme ?: ColorTheme.MINIMAL_APPLE_LIGHT,
                customTheme = customTheme,
                appliedSkillId = appliedSkill?.id,
                templateBlueprintNameFa = appliedSkill?.templateBlueprint?.nameFa ?: "چیدمان هوشمند «$title»",
                musicMode = AgentMusicMode.CUSTOM_COMPOSED,
                builtInBgmStyle = appliedSkill?.templateBlueprint?.preferredBgmStyle ?: MotionBgmStyle.UPBEAT_REELS,
                customMusicRecipe = musicRecipe,
                subtitlesEnabled = subs,
                ttsEngine = settings.aiTtsMode,
                edgeVoice = edgeV,
                geminiVoice = gemV,
                voiceMood = vMood,
                commentCta = existingSession?.commentCta ?: CommentCtaConfig(enabled = false, keyword = "", headline = ""),
                brandOutro = existingSession?.brandOutro ?: BrandOutroConfig(enabled = false, brandTitle = "", pageHandle = ""),
                scenes = normalizedScenes,
                instagramCaption = root["instagramCaption"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                linkedMotionProjectId = existingSession?.linkedMotionProjectId,
                linkedCommercialProjectId = existingSession?.linkedCommercialProjectId
            )
        }.getOrDefault(fallback)
    }

    private fun cleanTitleHint(stdPrompt: String): String =
        stdPrompt.lineSequence().firstOrNull()?.take(80).orEmpty()

    private fun normalizeAgentSceneCount(
        scenes: List<AgentSceneDraft>,
        targetCount: Int,
        topic: String
    ): List<AgentSceneDraft> {
        val count = targetCount.coerceIn(2, 12)
        if (scenes.size == count) return scenes.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        if (scenes.size > count) return scenes.take(count).mapIndexed { idx, s -> s.copy(orderIndex = idx) }
        val list = scenes.toMutableList()
        val templates = SceneTemplate.entries
        while (list.size < count) {
            val idx = list.size
            val isLast = idx == count - 1
            list.add(
                AgentSceneDraft(
                    orderIndex = idx,
                    headline = if (isLast) "جمع‌بندی و اقدام نهایی" else "نکته کلیدی ${idx + 1}",
                    subheadline = topic.take(32),
                    narrationText = if (isLast) {
                        "برای تجربه حرفه‌ای «${topic.take(36)}»، همین حالا اقدام کنید."
                    } else {
                        "در بخش ${idx + 1} ویژگی مهم «${topic.take(32)}» را با هم می‌بینیم."
                    },
                    captions = listOf(if (isLast) "جمع‌بندی نهایی" else "نکته ${idx + 1}"),
                    template = if (isLast) SceneTemplate.BOLD_CTA else templates[(idx * 3 + 2) % templates.size],
                    durationSec = 5.2f
                )
            )
        }
        return list.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
    }

    private fun buildDeterministicSession(
        cleanPrompt: String,
        outputKind: AgentOutputKind,
        aspectRatio: AspectRatio,
        settings: AppSettings,
        library: CreativeLibraryStorage,
        appliedSkill: LearnedVideoSkill?,
        existingSession: AgentSession?,
        standardizedPrompt: String = "",
        requestedShotCount: Int = 5
    ): AgentSession {
        val targetShots = requestedShotCount.coerceIn(2, 12)
        val sourceSummary = cleanPrompt.ifBlank { standardizedPrompt }.trim()
        val baseTitle = sourceSummary.take(30).trim().ifBlank { "پروژه ویدئویی جدید" }
        val slots = appliedSkill?.templateBlueprint?.slots
        val initialScenes = if (!slots.isNullOrEmpty()) {
            slots.mapIndexed { idx, slot ->
                AgentSceneDraft(
                    orderIndex = idx,
                    headline = slot.headlineHintFa.ifBlank { baseTitle },
                    subheadline = slot.subheadlineHintFa,
                    narrationText = slot.narrationPacingHintFa.ifBlank { "در بخش ${idx + 1} به «$baseTitle» می‌پردازیم." },
                    captions = listOf(slot.headlineHintFa.ifBlank { baseTitle }),
                    template = slot.template,
                    durationSec = slot.recommendedDurationSec
                )
            }
        } else {
            listOf(
                AgentSceneDraft(
                    orderIndex = 0,
                    headline = baseTitle,
                    subheadline = "شروع و معرفی اصلی",
                    narrationText = "اگه دنبال آشنایی سریع و کاربردی با $baseTitle هستی، این ویدئو دقیقاً برای تو ساخته شده.",
                    captions = listOf(baseTitle, "معرفی سریع و کاربردی"),
                    template = SceneTemplate.KINETIC_BIG_HOOK,
                    durationSec = 5.2f
                ),
                AgentSceneDraft(
                    orderIndex = 1,
                    headline = "ویژگی‌ها و مزایای کلیدی",
                    subheadline = "مهم‌ترین نکات",
                    narrationText = "با انتخاب درست و اجرای اصولی، می‌تونی کیفیت خروجی و سرعت کارت رو چند برابر بهتر کنی.",
                    captions = listOf("افزایش کیفیت و سرعت اجرا"),
                    template = SceneTemplate.FEATURE_GRID,
                    cards = listOf(
                        MotionSceneCardItem(title = "ساده و سریع", subtitle = "آماده استفاده", iconText = "⚡"),
                        MotionSceneCardItem(title = "کاملاً حرفه‌ای", subtitle = "طراحی مدرن", iconText = "✨")
                    ),
                    durationSec = 5.6f
                ),
                AgentSceneDraft(
                    orderIndex = 2,
                    headline = "همین حالا شروع کن!",
                    subheadline = "ذخیره و امتحان کن",
                    narrationText = "این ویدئو رو ذخیره کن و همین الان اولین خروجی حرفه‌ای خودت رو بساز.",
                    captions = listOf("ذخیره کن و همین حالا امتحان کن"),
                    template = SceneTemplate.BOLD_CTA,
                    durationSec = 4.8f
                )
            )
        }
        val scenes = normalizeAgentSceneCount(initialScenes, targetShots, baseTitle)
        val (chords, arps) = VideoSkillLearner.defaultChordsAndArpForScale("Minor")
        val music = appliedSkill?.musicRecipe ?: library.upsertCustomMusic(
            CustomMusicRecipe(
                titleFa = "موسیقی اختصاصی $baseTitle",
                moodTagFa = "مدرن و هماهنگ",
                scaleName = "Minor",
                bpm = 104.0,
                chordFrequencies = chords,
                arpFrequencies = arps
            ),
            autoRenderWav = true
        )
        return AgentSession(
            id = existingSession?.id ?: UUID.randomUUID().toString(),
            title = baseTitle,
            userPrompt = cleanPrompt,
            standardizedPrompt = standardizedPrompt,
            requestedShotCount = targetShots,
            outputKind = outputKind,
            aspectRatio = aspectRatio,
            transitionStyle = appliedSkill?.templateBlueprint?.transitionStyle ?: SceneTransitionStyle.CROSS_FADE,
            useCustomTheme = appliedSkill != null,
            builtInTheme = ColorTheme.CYBER_NEON,
            customTheme = appliedSkill?.themeSpec,
            appliedSkillId = appliedSkill?.id,
            templateBlueprintNameFa = appliedSkill?.templateBlueprint?.nameFa ?: "الگوی ساختاریافته ${scenes.size} بخشی",
            musicMode = AgentMusicMode.CUSTOM_COMPOSED,
            customMusicRecipe = music,
            subtitlesEnabled = true,
            ttsEngine = settings.aiTtsMode,
            edgeVoice = settings.defaultEdgeVoice,
            geminiVoice = settings.defaultGeminiVoice,
            voiceMood = settings.defaultGeminiMood,
            commentCta = CommentCtaConfig(enabled = false, keyword = "", headline = ""),
            brandOutro = BrandOutroConfig(enabled = false, brandTitle = "", pageHandle = ""),
            scenes = scenes
        )
    }

    private fun parseHexLong(raw: String?): Long? {
        val hex = raw?.trim()?.removePrefix("#")?.removePrefix("0x")?.removePrefix("0X") ?: return null
        if (hex.length != 6 && hex.length != 8) return null
        val rgb = hex.toLongOrNull(16) ?: return null
        return if (hex.length == 6) 0xFF000000L or rgb else rgb
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val match = Regex("""```(?:json)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE).find(trimmed)
        val stripped = (match?.groupValues?.getOrNull(1) ?: trimmed).trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start in 0 until end) stripped.substring(start, end + 1) else stripped
    }
}
