package com.dadeyar.studio.motion.model

import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.VoiceMood
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AgentOutputKind(val titleFa: String) {
    MOTION_GRAPHICS("موشن‌گرافیک هوشمند"),
    COMMERCIAL_VIDEO("ویدئوی تبلیغاتی AI و آفلاین")
}

@Serializable
enum class AgentMusicMode(val titleFa: String) {
    NONE("بدون موسیقی"),
    LIBRARY_PRESET("انتخاب از کتابخانه سبک‌ها"),
    CUSTOM_COMPOSED("موسیقی اختصاصی ساخته‌شده")
}

@Serializable
data class AgentSceneDraft(
    val id: String = UUID.randomUUID().toString(),
    val orderIndex: Int = 0,
    val headline: String = "",
    val subheadline: String = "",
    val narrationText: String = "",
    val captions: List<String> = emptyList(),
    val template: SceneTemplate = SceneTemplate.HERO_LOGO,
    val cards: List<MotionSceneCardItem> = emptyList(),
    val durationSec: Float = 5.5f,
    val visualPromptEn: String = "",
    val audioFileName: String? = null,
    val useCustomAudio: Boolean = false,
    val mediaPath: String? = null
)

@Serializable
data class AgentSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "جلسه جدید ایجنت",
    val userPrompt: String = "",
    val standardizedPrompt: String = "",
    val requestedShotCount: Int = 5,
    val outputKind: AgentOutputKind = AgentOutputKind.MOTION_GRAPHICS,
    val aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val transitionStyle: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE,
    val useCustomTheme: Boolean = false,
    val builtInTheme: ColorTheme = ColorTheme.MINIMAL_APPLE_LIGHT,
    val customTheme: CustomThemeSpec? = null,
    val appliedSkillId: String? = null,
    val templateBlueprintNameFa: String = "",
    val musicMode: AgentMusicMode = AgentMusicMode.CUSTOM_COMPOSED,
    val builtInBgmStyle: MotionBgmStyle = MotionBgmStyle.UPBEAT_REELS,
    val customMusicRecipe: CustomMusicRecipe? = null,
    val bgmVolume: Float = 0.18f,
    val subtitlesEnabled: Boolean = true,
    val showHeaderPill: Boolean = false,
    val headerLabel: String = "",
    val ttsEngine: AiTtsMode = AiTtsMode.EDGE_TTS,
    val edgeVoice: EdgePersianVoice = EdgePersianVoice.DILARA,
    val geminiVoice: GeminiVoice = GeminiVoice.DESPINA,
    val voiceMood: VoiceMood = VoiceMood.EXCITED,
    val commentCta: CommentCtaConfig = CommentCtaConfig(enabled = false, keyword = "", headline = ""),
    val brandOutro: BrandOutroConfig = BrandOutroConfig(enabled = false, brandTitle = "", pageHandle = "", tagline = ""),
    val scenes: List<AgentSceneDraft> = emptyList(),
    val instagramCaption: String = "",
    val exportedMp4Path: String = "",
    val linkedMotionProjectId: String? = null,
    val linkedCommercialProjectId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun resolvedTheme(): MotionThemeColors = if (useCustomTheme && customTheme != null) customTheme else builtInTheme
}
