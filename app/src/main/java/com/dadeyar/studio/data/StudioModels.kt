package com.dadeyar.studio.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.util.UUID

@Serializable
enum class AiProviderType(val titleFa: String) {
    GEMINI("گوگل جمنای (Gemini REST)"),
    OPENAI_COMPATIBLE("سرویس سازگار با OpenAI")
}

@Serializable
enum class AiThinkingEffort(
    val titleFa: String,
    val openAiValue: String?,
    val geminiLevel: String?,
    val geminiBudgetTokens: Int?
) {
    AUTO("پیش‌فرض مدل (Auto)", null, null, null),
    LOW("کم (Low - سریع)", "low", "LOW", 1024),
    MEDIUM("متوسط (Medium - متعادل)", "medium", "MEDIUM", 4096),
    HIGH("زیاد (High - عمیق)", "high", "HIGH", 10240)
}

object AiTtsModeSerializer : KSerializer<AiTtsMode> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("AiTtsMode", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: AiTtsMode) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): AiTtsMode =
        when (decoder.decodeString().trim().uppercase()) {
            "GEMINI_AUDIO", "GEMINI_TTS" -> AiTtsMode.GEMINI_AUDIO
            else -> AiTtsMode.EDGE_TTS
        }
}

@Serializable(with = AiTtsModeSerializer::class)
enum class AiTtsMode(val titleFa: String, val descFa: String) {
    EDGE_TTS(
        "موتور ۱: گوینده ایرانی فوری (edge-tts رایگان)",
        "سریع، همیشه آنلاین، بدون GPU با صدای تهرانی دلارا و فرید"
    ),
    GEMINI_AUDIO(
        "موتور ۲: گوینده حرفه‌ای Gemini Audio",
        "خروجی صوتی بومی جمنای (responseModalities: AUDIO) با پشتیبان خودکار edge-tts"
    )
}

object VideoGenSourceSerializer : KSerializer<VideoGenSource> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("VideoGenSource", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: VideoGenSource) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): VideoGenSource {
        val raw = decoder.decodeString().trim().uppercase()
        return VideoGenSource.entries.firstOrNull { it.name == raw } ?: VideoGenSource.OFFLINE_KEN_BURNS
    }
}

@Serializable(with = VideoGenSourceSerializer::class)
enum class VideoGenSource(val titleFa: String, val badgeFa: String) {
    OFFLINE_KEN_BURNS("آفلاین از عکس (حرکت سینمایی)", "آفلاین • فوری ⚡"),
    OFFLINE_MOTION_TEMPLATE("آفلاین با قالب موشن‌گرافیک", "آفلاین • ۱۰۲ قالب ✨"),
    VIDEO_API("موتور Video API (Veo / Kling / Wan)", "حرفه‌ای • کلیددار 🎬")
}

object KenBurnsStyleSerializer : KSerializer<KenBurnsStyle> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("KenBurnsStyle", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: KenBurnsStyle) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): KenBurnsStyle {
        val raw = decoder.decodeString().trim().uppercase()
        return KenBurnsStyle.entries.firstOrNull { it.name == raw } ?: KenBurnsStyle.ZOOM_IN
    }
}

@Serializable(with = KenBurnsStyleSerializer::class)
enum class KenBurnsStyle(val titleFa: String) {
    ZOOM_IN("زوم آرام به جلو (Push-In)"),
    ZOOM_OUT("عقب‌کشیدن سینمایی (Pull-Out)"),
    PAN_LEFT_TO_RIGHT("حرکت افقی چپ به راست"),
    PAN_RIGHT_TO_LEFT("حرکت افقی راست به چپ"),
    DIAGONAL_DRIFT("حرکت مورب سینمایی + زوم نرم"),
    HERO_BREATH("پالس تمرکز روی محصول (Hero Push)")
}

@Serializable
enum class AspectRatio(val labelFa: String, val width: Int, val height: Int, val promptTag: String) {
    PORTRAIT_9_16("عمودی ۹:۱۶ (ریلز و استوری)", 1080, 1920, "vertical 9:16"),
    LANDSCAPE_16_9("افقی ۱۶:۹ (یوتیوب و نمایشگر)", 1920, 1080, "horizontal 16:9 widescreen")
}

@Serializable
enum class ProjectType(val titleFa: String, val subtitleFa: String) {
    COMMERCIAL_AD("ویدئوی تبلیغاتی محصول", "تایم‌لاین یکپارچه تبلیغات + ۳۲ قالب آماده + صداگذاری فارسی"),
    MOTION_GRAPHICS("موشن‌گرافیک هوشمند", "۱۰۲ قالب انیمیشن + زیرنویس + رندر مستقیم ۶۰ فریم")
}

@Serializable
enum class ProjectStage(val titleFa: String) {
    BRIEF("ثبت بریف"),
    SCENARIO_READY("سناریو آماده"),
    FLOW_IN_PROGRESS("در حال ساخت در Flow"),
    ASSEMBLED("تدوین و آماده تحویل"),
    PUBLISHED("تحویل / منتشرشده")
}

object VoiceSourceSerializer : KSerializer<VoiceSource> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("VoiceSource", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: VoiceSource) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): VoiceSource =
        when (decoder.decodeString().trim().uppercase()) {
            "FLOW_NATIVE" -> VoiceSource.FLOW_NATIVE
            "EDGE_TTS_IRANIAN", "GEMINI_TTS" -> VoiceSource.EDGE_TTS_IRANIAN
            "GEMINI_AUDIO_TTS" -> VoiceSource.GEMINI_AUDIO_TTS
            "ELEVENLABS_CLONE", "OMNI_VOICE_ONLINE", "VOICE_STUDIO" -> VoiceSource.ELEVENLABS_CLONE
            "MIC_RECORD" -> VoiceSource.MIC_RECORD
            "IMPORTED_FILE" -> VoiceSource.IMPORTED_FILE
            else -> VoiceSource.EDGE_TTS_IRANIAN
        }
}

@Serializable(with = VoiceSourceSerializer::class)
enum class VoiceSource(val titleFa: String) {
    FLOW_NATIVE("صدای بومی کاراکتر در Google Flow"),
    EDGE_TTS_IRANIAN("گوینده ایرانی فوری (edge-tts • دلارا/فرید)"),
    GEMINI_AUDIO_TTS("گوینده حرفه‌ای Gemini Audio"),
    ELEVENLABS_CLONE("کلون صدا با ElevenLabs (آینده / کلیددار)"),
    MIC_RECORD("ضبط مستقیم میکروفون"),
    IMPORTED_FILE("فایل صوتی آماده (MP3/WAV)")
}

@Serializable
enum class VoiceGender(val titleFa: String) {
    FEMALE("خانم"),
    MALE("آقا")
}

@Serializable
enum class EdgePersianVoice(val neuralName: String, val titleFa: String, val gender: VoiceGender) {
    DILARA("fa-IR-DilaraNeural", "دلارا (خانم • فارسی تهرانی)", VoiceGender.FEMALE),
    FARID("fa-IR-FaridNeural", "فرید (آقا • فارسی تهرانی)", VoiceGender.MALE)
}

@Serializable
enum class GeminiVoice(val apiName: String, val titleFa: String, val gender: VoiceGender) {
    DESPINA("Despina", "دسپینا (گرم و نرم تبلیغاتی)", VoiceGender.FEMALE),
    AOEDE("Aoede", "آئوده (پرانرژی و شفاف)", VoiceGender.FEMALE),
    KORE("Kore", "کوره (ملایم و صمیمی)", VoiceGender.FEMALE),
    ZEPHYR("Zephyr", "زفیر (روشن و مدرن)", VoiceGender.FEMALE),
    LEDA("Leda", "لدا (جوان و لطیف)", VoiceGender.FEMALE),
    PUCK("Puck", "پاک (جوان و پویا)", VoiceGender.MALE),
    CHARON("Charon", "کارون (بم و مستند)", VoiceGender.MALE),
    ORUS("Orus", "اوروس (جدی و خبری)", VoiceGender.MALE),
    ORION("Orion", "اوریون (رسمی و مقتدر)", VoiceGender.MALE),
    FENRIR("Fenrir", "فنریر (پرانرژی و محکم)", VoiceGender.MALE)
}

@Serializable
enum class VoiceMood(val titleFa: String, val ttsTag: String) {
    LUXURY("لوکس و آرام", "warm luxury commercial tone"),
    EXCITED("پرانرژی و فروشنده", "energetic upbeat persuasive tone"),
    FRIENDLY("صمیمی و محاوره‌ای", "friendly conversational warm tone"),
    OFFICIAL("رسمی و معتبر", "calm authoritative narrator tone")
}

@Serializable
enum class VoiceSpeed(val titleFa: String, val multiplier: Float, val ttsTag: String) {
    SLOW("کمی آرام", 0.90f, "slightly slow clear pace"),
    NORMAL("طبیعی", 1.0f, "natural pace"),
    FAST("پویا و تند", 1.12f, "brisk dynamic pace")
}

@Serializable
data class VoiceConfig(
    val source: VoiceSource = VoiceSource.FLOW_NATIVE,
    val edgeVoice: EdgePersianVoice = EdgePersianVoice.DILARA,
    val geminiVoice: GeminiVoice = GeminiVoice.DESPINA,
    val mood: VoiceMood = VoiceMood.LUXURY,
    val speed: VoiceSpeed = VoiceSpeed.NORMAL,
    val speedMultiplierOverride: Float? = null,
    val elevenLabsVoiceId: String = "",
    val refCloneAudioPath: String = "",
    val refCloneText: String = ""
) {
    fun resolvedSpeedMultiplier(): Float =
        (speedMultiplierOverride ?: speed.multiplier).coerceIn(0.65f, 1.8f)
}

@Serializable
data class CharacterPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val gender: VoiceGender = VoiceGender.FEMALE,
    val appearanceSummaryFa: String = "",
    val flowPromptEn: String = "",
    val lockedVisualDnaEn: String = "",
    val defaultOutfitFa: String = "",
    val defaultOutfitEn: String = "",
    val portraitImagePath: String = "",
    val threeQuarterImagePath: String = "",
    val bodyImagePath: String = "",
    val linkedVoiceProfileId: String = "",
    val assignedFlowVoice: String = "Despina",
    val sourceTag: String = "دستی" // دستی | پرسشنامه | الگو از ویدئو
)

data class OutfitPreset(
    val id: String,
    val titleFa: String,
    val promptEn: String
)

object CharacterOutfitPresets {
    val ALL: List<OutfitPreset> = listOf(
        OutfitPreset("blazer_cream", "کت و شلوار کرم‌بژ رسمی", "wearing an elegant tailored cream-beige blazer over a silky ivory top with neat matching silk headscarf"),
        OutfitPreset("luxury_manteau", "مانتوی مجلسی لوکس تیره", "wearing a structured minimalist black evening manteau with subtle satin lapel trim and graceful headscarf"),
        OutfitPreset("casual_smart", "اسپرت روزمره تمیز", "wearing a crisp relaxed soft-denim overshirt over a clean white cotton tee with smart casual styling"),
        OutfitPreset("clinic_coat", "روپوش سفید کلینیک زیبایی", "wearing a spotless tailored white aesthetic clinic medical coat over soft sage-green inner wear"),
        OutfitPreset("cafe_warm", "استایل گرم کافه و باریستا", "wearing a warm olive linen apron over a terracotta knitted sweater in cozy artisanal style"),
        OutfitPreset("suit_dark", "کت‌وشلوار رسمی کلاسیک", "wearing a sharp midnight-navy tailored business suit with crisp white collared shirt"),
        OutfitPreset("fashion_editorial", "استایل فشن ترندی", "wearing an architectural camel trench coat with contemporary minimalist accessories"),
        OutfitPreset("tech_hoodie", "تی‌شرت یا هودی مدرن تکنولوژی", "wearing a sleek matte charcoal smart-casual overshirt/hoodie in clean tech creator look")
    )

    fun resolveCharacterPromptWithOutfit(
        character: CharacterPreset?,
        overrideOutfitEn: String = "",
        overrideOutfitFa: String = ""
    ): String {
        if (character == null) {
            val extra = overrideOutfitEn.ifBlank { overrideOutfitFa }.trim()
            return if (extra.isNotBlank()) "Iranian presenter ($extra)" else ""
        }
        val baseDna = character.lockedVisualDnaEn.ifBlank {
            character.flowPromptEn.ifBlank { character.appearanceSummaryFa }
        }.trim()
        val chosenOutfit = overrideOutfitEn.trim()
            .ifBlank { overrideOutfitFa.trim() }
            .ifBlank { character.defaultOutfitEn.trim() }
            .ifBlank { character.defaultOutfitFa.trim() }

        return buildString {
            append(baseDna)
            if (chosenOutfit.isNotBlank()) {
                append("\nLocked Facial Identity: Keep exact same face shape, skin tone, eye/nose/lip proportions, age, and distinctive features unchanged; Outfit for this video: ")
                append(chosenOutfit)
            }
        }.trim()
    }
}

@Serializable
data class EnvironmentPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val descriptionFa: String = "",
    val flowPromptEn: String = "",
    val mediaPath: String = "",
    val isVideoBackground: Boolean = false,
    val sourceTag: String = "کسب‌وکار" // کسب‌وکار | الگو از ویدئو
)

@Serializable
data class ProductAsset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val rawPhotoPaths: List<String> = emptyList(),
    val enhancedPhotoPath: String = "",
    val flowStudioPromptEn: String = ""
)

@Serializable
enum class SceneAudioChoice(val titleFa: String) {
    FLOW_ORIGINAL("صدای اصلی کاراکتر در Flow"),
    CLONED_SYNCED("صدای کلون‌شده با حفظ لب‌خوانی"),
    CUSTOM_VOICEOVER("گوینده جداگانه / فایل صوتی")
}

@Serializable
enum class SceneTransitionStyle(val titleFa: String, val descFa: String) {
    CUT("برش مستقیم سینمایی", "تغییر سریع و کوبنده بدون مکث"),
    CROSS_FADE("محو نرم (Cross-Fade)", "محو تدریجی و لطیف بین سکانس‌ها"),
    DIP_TO_BLACK("محو به سیاه سینمایی", "تیره‌شدن دراماتیک و ورود سکانس بعدی"),
    FLASH_WHITE("فلاش نور سفید تبلیغاتی", "درخشش سریع و پرانرژی مناسب ریلز"),
    WHIP_PAN_LEFT("حرکت سریع دوربین (Whip Pan)", "اسلاید پرشتاب افقی با حس حرکت دوربین"),
    ZOOM_PUSH("زوم سینمایی (Push-In)", "بزرگ‌نمایی پرانرژی به سمت سکانس بعدی"),
    LIGHT_LEAK("پرتو نور گرم (Light Leak)", "عبور پرتو نور طلایی-نارنجی سینمایی"),
    CURTAIN_WIPE("پرده سینمایی (Wipe)", "باز شدن پرده‌ای کادر جدید")
}

@Serializable
enum class BgmStyle(val titleFa: String) {
    NONE("بدون موزیک پس‌زمینه"),
    LUXURY_WARM("ملایم و لوکس تبلیغاتی"),
    UPBEAT_COMMERCIAL("پرانرژی ریلز"),
    MODERN_TECH("مدرن و تکنولوژی"),
    LOFI_CHILL("لوفای آرام و صمیمی"),
    EPIC_CINEMATIC("حماسی و سینمایی"),
    ACOUSTIC_CAFE("آکوستیک کافه و گیتار"),
    HIPHOP_URBAN("بیت مدرن شهری (ریتمیک)"),
    PERSIAN_MODERN("الهام سنتی-مدرن ایرانی"),
    PIANO_EMOTIONAL("پیانوی احساسی و داستانی"),
    ENERGETIC_FITNESS("پرشتاب و ورزشی"),
    PODCAST_SOFT("پادکستی و گفت‌وگومحور")
}

@Serializable
enum class VoiceEffectPreset(val titleFa: String) {
    NATURAL("طبیعی (بدون افکت)"),
    STUDIO_CRISP("شفاف و استودیویی"),
    RADIO_WARM("رادیویی و بم گرم"),
    SOFT_HALL_ECHO("اکوی سالن ملایم"),
    ENERGETIC_AD("تیزری پرقدرت")
}

@Serializable
data class SavedVoiceProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val refAudioPath: String,
    val refText: String = "",
    val elevenLabsVoiceId: String = "",
    val createdAtEpochSec: Long = System.currentTimeMillis() / 1000L
)

@Serializable
data class SceneItem(
    val id: String = UUID.randomUUID().toString(),
    val orderIndex: Int = 0,
    val title: String = "سکانس",
    val durationSec: Int = 8,
    val hasAction: Boolean = false,
    val dialogueFaDiacritized: String = "",
    val visualActionEn: String = "",
    val flowShotPromptEn: String = "",
    val characterId: String? = null,
    val environmentId: String? = null,
    val productPlacementScale: Float = 0.45f,
    val productPlacementX: Float = 0.5f,
    val productPlacementY: Float = 0.5f,
    val voiceConfig: VoiceConfig = VoiceConfig(),
    val renderedClipPath: String = "",
    val narrationAudioPath: String = "",
    val isCompletedInFlow: Boolean = false,
    val audioChoice: SceneAudioChoice = SceneAudioChoice.FLOW_ORIGINAL,
    val convertedVoiceWavPath: String = "",
    val convertedVoiceMethodFa: String = "",
    val selectedVoiceProfileId: String? = null,
    val qualityCheckNote: String = "",
    val qualityPassed: Boolean? = null,
    val overlayProductOnClip: Boolean = false,
    val productPerspectiveDeg: Float = 0f,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 0f,
    val voiceStartOffsetSec: Float = 0.0f,
    val voiceSpeed: Float = 1.0f,
    val voiceEffect: VoiceEffectPreset = VoiceEffectPreset.NATURAL
)

@Serializable
data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val clientName: String = "",
    val briefGoalFa: String = "",
    val projectType: ProjectType = ProjectType.COMMERCIAL_AD,
    val aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val targetDurationSec: Int = 48,
    val targetShotCount: Int = 0,
    val stage: ProjectStage = ProjectStage.BRIEF,
    val subtitlesEnabled: Boolean = true,
    val bgmStyle: BgmStyle = BgmStyle.NONE,
    val customBgmRecipe: com.dadeyar.studio.motion.model.CustomMusicRecipe? = null,
    val transitionStyle: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE,
    val templateId: String = "",
    val voiceModeIsFlowLipSync: Boolean = true,
    val wizardStepIndex: Int = 0,
    val characterId: String? = null,
    val characterOutfitOverrideFa: String = "",
    val characterOutfitOverrideEn: String = "",
    val environmentId: String? = null,
    val productId: String? = null,
    val scenes: List<SceneItem> = emptyList(),
    val introEnabled: Boolean = false,
    val introTextFa: String = "",
    val ctaEnabled: Boolean? = null,
    val ctaKeywordOrPhone: String = "",
    val ctaMessageFa: String = "",
    val outroEnabled: Boolean? = null,
    val outroBrandName: String = "",
    val outroBrandHandle: String = "",
    val outroLogoPath: String = "",
    val linkedAgentSessionId: String? = null,
    val finalOutputPath: String = "",
    val updatedAtEpochSec: Long = System.currentTimeMillis() / 1000L
) {
    fun resolveCtaEnabled(productImagePath: String = ""): Boolean =
        ctaEnabled ?: (ctaMessageFa.isNotBlank() || ctaKeywordOrPhone.isNotBlank() || productImagePath.isNotBlank())

    fun resolveOutroEnabled(): Boolean =
        outroEnabled ?: (outroBrandName.isNotBlank() || outroBrandHandle.isNotBlank())

    fun resolvedShotCount(): Int =
        if (targetShotCount in 2..12) targetShotCount else (targetDurationSec / 8).coerceIn(2, 12)
}

@Serializable
enum class DubTargetLanguage(val titleFa: String, val promptInstruction: String) {
    PERSIAN("فارسی روان و معیار ایران", "contemporary fluent Iranian Tehrani Persian (fa-IR) in clean standard Persian orthography WITHOUT arbitrary harakat/diacritics (never put َ ُ ِ on ordinary verbs/nouns like کردن، شدن، رفتن؛ keep only standard adverbial tanwin like حتماً/لطفاً)"),
    ENGLISH("انگلیسی", "Natural fluent English"),
    ARABIC("عربی", "Natural Modern Standard Arabic"),
    TURKISH("ترکی استانبولی", "Natural Istanbul Turkish")
}

@Serializable
data class DubSegment(
    val id: String = UUID.randomUUID().toString(),
    val startSec: Float = 0f,
    val endSec: Float = 0f,
    val originalText: String = "",
    val translatedText: String = "",
    val audioWavPath: String = ""
)

@Serializable
data class AppSettings(
    val aiProviderType: AiProviderType = AiProviderType.GEMINI,
    val aiApiKey: String = "",
    val aiModelName: String = "gemini-helium",
    val aiCustomBaseUrl: String = "",
    val aiThinkingEffort: AiThinkingEffort = AiThinkingEffort.AUTO,
    val aiVisionModelName: String = "",
    val aiSttModelName: String = "",
    val aiTtsModelName: String = "",
    val aiTtsMode: AiTtsMode = AiTtsMode.GEMINI_AUDIO,
    val syncMainAiToRelay: Boolean = false,
    val useGatewayRelay: Boolean = false,
    val relayBaseUrl: String = "",
    val relayApiKey: String = "",
    val useSeparateVideoApi: Boolean = false,
    val videoApiBaseUrl: String = "",
    val videoApiKey: String = "",
    val videoApiModelName: String = "veo-2.0-generate-001",
    val defaultVideoGenSource: VideoGenSource = VideoGenSource.OFFLINE_KEN_BURNS,
    val useSeparateImageApi: Boolean = false,
    val imageApiBaseUrl: String = "",
    val imageApiKey: String = "",
    val imageApiModelName: String = "gpt-image-1",
    val useSeparateAudioApi: Boolean = false,
    val audioApiBaseUrl: String = "",
    val audioApiKey: String = "",
    // Engine 1: Iranian Edge-TTS (on Dadeyar Gateway /v1/audio/speech)
    val edgeTtsBaseUrl: String = "",
    val edgeTtsApiKey: String = "",
    val edgeTtsModelName: String = "edge-tts",
    val defaultEdgeVoice: EdgePersianVoice = EdgePersianVoice.DILARA,
    // Engine 2: Google Gemini Native Audio TTS (responseModalities: ["AUDIO"])
    val geminiTtsBaseUrl: String = "",
    val geminiTtsApiKey: String = "",
    val geminiTtsApiKeys: List<String> = emptyList(),
    val geminiTtsModelName: String = "gemini-3.8-flash-tts",
    val geminiTtsUseGatewayRelay: Boolean = true,
    val geminiTtsFallbackToEdge: Boolean = false,
    val defaultGeminiVoice: GeminiVoice = GeminiVoice.DESPINA,
    val defaultGeminiMood: VoiceMood = VoiceMood.LUXURY,
    val audioSceneLeadOffsetSec: Float = 0.0f,
    val scenePostAudioPadSec: Float = 0.30f,
    // Commercial Voice Cloning & Speech-to-Speech (ElevenLabs - Future / API Key)
    val elevenLabsApiKey: String = "",
    val elevenLabsBaseUrl: String = "https://api.elevenlabs.io/v1",
    val elevenLabsUseGatewayRelay: Boolean = false,
    val elevenLabsModelId: String = "eleven_multilingual_v2",
    val defaultAspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val defaultSubtitlesEnabled: Boolean = true,
    val defaultTransitionStyle: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE,
    val defaultBrandName: String = "راهکار های داده یار",
    val defaultBrandHandle: String = "www.dadeyarsolutions.ir",
    val defaultBrandLogoPath: String = "",
    val instagramUserId: String = "",
    val instagramAccessToken: String = "",
    val videoUploadEndpoint: String = "",
    val baleBotToken: String = com.dadeyar.studio.BuildConfig.DEFAULT_BALE_BOT_TOKEN,
    val baleChatId: String = com.dadeyar.studio.BuildConfig.DEFAULT_BALE_CHAT_ID,
    val baleInstantReportsEnabled: Boolean = true,
    val reportEmail: String = com.dadeyar.studio.BuildConfig.DEFAULT_REPORT_EMAIL.ifBlank { "ehanalvandi1984@gmail.com" },
    val emailDigestEnabled: Boolean = true,
    val smtpSenderEmail: String = "",
    val smtpAppPassword: String = ""
)
