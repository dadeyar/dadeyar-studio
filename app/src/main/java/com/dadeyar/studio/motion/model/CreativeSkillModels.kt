package com.dadeyar.studio.motion.model

import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.VoiceGender
import com.dadeyar.studio.data.VoiceMood
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Shared color palette & visual atmosphere contract implemented by built-in [ColorTheme]
 * presets and dynamic [CustomThemeSpec] themes learned from videos or created by the Agent.
 */
interface MotionThemeColors {
    val titleFa: String
    val styleBadgeFa: String
    val bgTop: Long
    val bgMid: Long
    val bgBottom: Long
    val orb1: Long
    val orb2: Long
    val accentPrimary: Long
    val accentSecondary: Long
    val cardBg: Long
    val textPrimary: Long
    val textSecondary: Long
    val isLight: Boolean
    val pattern: MotionBackgroundPattern
}

@Serializable
enum class MotionEasingStyle(val titleFa: String) {
    SMOOTH_CINEMATIC("سینمایی نرم"),
    SNAP_BOUNCE("ضربه‌ای و پرانرژی"),
    SPRING_POP("فنری و پرشی"),
    LINEAR_TECH("دقیق و خطی تکنولوژی")
}

@Serializable
enum class MotionEntranceDirection(val titleFa: String) {
    BOTTOM_RISE("ورود از پایین به بالا"),
    RIGHT_SLIDE("ورود افقی راست‌به‌چپ"),
    LEFT_SLIDE("ورود افقی چپ‌به‌راست"),
    CENTER_ZOOM("زوم و گشودگی از مرکز")
}

@Serializable
enum class MotionShapeMotif(val titleFa: String) {
    ROUNDED_GLASS("کادرهای شیشه‌ای نرم"),
    HEXAGON_TECH("المان‌های هندسی و شش‌ضلعی"),
    NEON_RINGS("حلقه‌ها و موج‌های نورانی"),
    EDITORIAL_LINES("خطوط ظریف و قاب مجله‌ای")
}

@Serializable
data class SkillMotionProfile(
    val easingStyle: MotionEasingStyle = MotionEasingStyle.SNAP_BOUNCE,
    val entranceDirection: MotionEntranceDirection = MotionEntranceDirection.BOTTOM_RISE,
    val shapeMotif: MotionShapeMotif = MotionShapeMotif.ROUNDED_GLASS,
    val kineticTempo: Float = 1.0f,
    val cornerRadiusPx: Float = 28f,
    val identityDescriptionFa: String = "",
    val visualElementsFa: String = "",
    val presentationLogicFa: String = "",
    val animationNotesFa: String = "",
    val extractedEmblemPath: String = ""
)

@Serializable
data class CustomThemeSpec(
    val id: String = UUID.randomUUID().toString(),
    override val titleFa: String,
    override val styleBadgeFa: String = "تم سفارشی",
    override val bgTop: Long = 0xFF10182F,
    override val bgMid: Long = 0xFF090F20,
    override val bgBottom: Long = 0xFF040711,
    override val orb1: Long = 0xFF06B6D4,
    override val orb2: Long = 0xFF8B5CF6,
    override val accentPrimary: Long = 0xFF22D3EE,
    override val accentSecondary: Long = 0xFFF472B6,
    override val cardBg: Long = 0xDC0F172A,
    override val textPrimary: Long = 0xFFFFFFFF,
    override val textSecondary: Long = 0xFFCBD5E1,
    override val isLight: Boolean = false,
    override val pattern: MotionBackgroundPattern = MotionBackgroundPattern.CYBER_GRID,
    val subtitleStyleTagFa: String = "کادر شیشه‌ای وسط پایین",
    val colorSummaryFa: String = "",
    val typographyNoteFa: String = "تایپوگرافی پرکنتراست و خوانا",
    val motionProfile: SkillMotionProfile? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) : MotionThemeColors

/**
 * Parametric instrumental music score recipe (scale, chords, tempo, arpeggio, groove)
 * synthesized locally into unique high-quality stereo WAV files without needing external music APIs.
 */
@Serializable
data class CustomMusicRecipe(
    val id: String = UUID.randomUUID().toString(),
    val titleFa: String,
    val moodTagFa: String = "پرانرژی مدرن",
    val scaleName: String = "Minor",
    val bpm: Double = 104.0,
    val chordFrequencies: List<List<Double>> = listOf(
        listOf(220.00, 261.63, 329.63, 392.00),
        listOf(174.61, 220.00, 261.63, 329.63),
        listOf(196.00, 246.94, 293.66, 392.00),
        listOf(164.81, 196.00, 246.94, 329.63)
    ),
    val arpFrequencies: List<List<Double>> = listOf(
        listOf(440.00, 523.25, 659.25, 523.25),
        listOf(349.23, 440.00, 523.25, 440.00),
        listOf(392.00, 493.88, 587.33, 493.88),
        listOf(329.63, 392.00, 493.88, 392.00)
    ),
    val drumEnergy: Float = 0.22f,
    val hatEnergy: Float = 0.06f,
    val padWarmth: Float = 0.24f,
    val bassPresence: Float = 0.28f,
    val arpDecaySpeed: Double = 7.0,
    val wavFilePath: String = "",
    val isCopiedFromVideo: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class SkillTemplateSlot(
    val orderIndex: Int = 0,
    val roleNameFa: String = "سکانس",
    val template: SceneTemplate = SceneTemplate.HERO_LOGO,
    val headlineHintFa: String = "",
    val subheadlineHintFa: String = "",
    val narrationPacingHintFa: String = "",
    val recommendedDurationSec: Float = 5.0f,
    val subtitlePlacementTag: String = "پایین مرکز"
)

@Serializable
data class SkillTemplateBlueprint(
    val id: String = UUID.randomUUID().toString(),
    val nameFa: String,
    val pacingSummaryFa: String = "",
    val transitionStyle: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE,
    val aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val preferredSubtitleStyleFa: String = "زیرنویس ریتمیک دوخطی",
    val preferredVoiceGender: VoiceGender = VoiceGender.FEMALE,
    val preferredMood: VoiceMood = VoiceMood.EXCITED,
    val preferredBgmStyle: MotionBgmStyle = MotionBgmStyle.UPBEAT_REELS,
    val avgShotDurationSec: Float = 5.0f,
    val motionProfile: SkillMotionProfile? = null,
    val slots: List<SkillTemplateSlot> = emptyList()
)

/**
 * Learned Skill extracted from a sample video or motion graphic, explicitly separating:
 * Part 1 ([themeSpec]): visual color palette, pattern, typography, voice mood & music style
 * Part 2 ([templateBlueprint]): scene ordering, transitions, rhythm, captions & layout slots
 */
@Serializable
data class LearnedVideoSkill(
    val id: String = UUID.randomUUID().toString(),
    val nameFa: String,
    val sourceVideoName: String = "",
    val sourceSummaryFa: String = "",
    val visualAnalysisFa: String = "",
    val audioMusicAnalysisFa: String = "",
    val themeSpec: CustomThemeSpec,
    val templateBlueprint: SkillTemplateBlueprint,
    val musicRecipe: CustomMusicRecipe? = null,
    val sourceVideoLocalPath: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class SkillExchangeBundle(
    val format: String = "dadeyar-video-skill",
    val version: Int = 1,
    val skill: LearnedVideoSkill
)
