package com.dadeyar.studio.motion.model

import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.VoiceMood
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.util.UUID

@Serializable
enum class TemplateCategory(val titleFa: String, val icon: String) {
    BRANDING_INTRO("معرفی و برندینگ", "✨"),
    AI_TECH("هوش مصنوعی و تکنولوژی", "🤖"),
    EDUCATION_LISTS("آموزشی و لیست نکات", "📚"),
    STATS_DATA("آمار، نمودار و مالی", "📊"),
    TYPOGRAPHY_HOOKS("تایپوگرافی و قلاب", "🔥"),
    COMPARE_VERSUS("مقایسه و قبل/بعد", "⚡"),
    SOCIAL_PRODUCT("اینستاگرام و محصول", "📱"),
    CTA_OUTRO("کال‌تو‌اکشن و پایان", "🎯")
}

@Serializable
enum class SceneTemplate(
    val titleFa: String,
    val descFa: String,
    val category: TemplateCategory
) {
    // 1. BRANDING_INTRO (7)
    HERO_LOGO("معرفی لوگو و برند", "عنوان درشت با حلقه نوری و تگ‌ها", TemplateCategory.BRANDING_INTRO),
    CINEMATIC_TITLE("تیتر سینمایی", "ورود دراماتیک عنوان با خط نوری طلایی/نئون", TemplateCategory.BRANDING_INTRO),
    NEON_GLITCH_REVEAL("رونمایی نئون گلیچ", "نمایش عنوان با افکت سایبرپانک و جابجایی رنگی", TemplateCategory.BRANDING_INTRO),
    MINIMAL_BADGE_INTRO("معرفی با بج مینیمال", "کارت شیشه‌ای تمیز با آیکون و برچسب برند", TemplateCategory.BRANDING_INTRO),
    SPLIT_CURTAIN_REVEAL("پرده دوگانه برند", "باز شدن دو پنل از وسط برای نمایش تیتر", TemplateCategory.BRANDING_INTRO),
    GRADIENT_WAVE_TITLE("موج گرادیانت عنوان", "بنر موج‌دار رنگی با تایپوگرافی بولد", TemplateCategory.BRANDING_INTRO),
    SPOTLIGHT_EMBLEM("نورپردازی اسپا‌ت‌لایت", "دایره نور متحرک روی لوگوی مرکزی", TemplateCategory.BRANDING_INTRO),

    // 2. AI_TECH (7)
    CHAT_BOTS("پنجره چت ربات‌ها", "نمایش پیام‌رسان هوشمند با کارت‌های ربات", TemplateCategory.AI_TECH),
    HUB_CONNECT("شبکه اتصالات", "اتصال هسته مرکزی به چند ابزار", TemplateCategory.AI_TECH),
    DUAL_SYNC("ارتباط دو دستگاه", "ارسال دستور بین موبایل و کامپیوتر", TemplateCategory.AI_TECH),
    CODE_TERMINAL_TYPING("ترمینال کد و هوش مصنوعی", "پنجره کدنویسی با تایپ زنده و خروجی سبز", TemplateCategory.AI_TECH),
    NEURAL_NODES_FLOW("شبکه عصبی و نودها", "نودهای متصل هوش مصنوعی با پالس داده", TemplateCategory.AI_TECH),
    API_PIPELINE_STEPS("خط لوله پردازش API", "جریان داده بین ۳ مرحله ورودی تا خروجی", TemplateCategory.AI_TECH),
    HUD_SCANNER_CARD("اسکنر راداری HUD", "قاب علمی-تخیلی با خط اسکن لیزری", TemplateCategory.AI_TECH),

    // 3. EDUCATION_LISTS (7)
    FEATURE_GRID("گرید ۴ ویژگی", "کارت‌های دوتایی + بنر امنیت/مزیت", TemplateCategory.EDUCATION_LISTS),
    NUMBERED_STEPS_3("۳ گام شماره‌دار", "آموزش سه‌مرحله‌ای با دایره‌های شماره‌دار", TemplateCategory.EDUCATION_LISTS),
    NUMBERED_STEPS_5("۵ نکته طلایی", "لیست سریع و فشرده ۵ مورد آموزشی", TemplateCategory.EDUCATION_LISTS),
    CHECKLIST_ANIMATED("چک‌لیست تیک‌خور", "آیتم‌هایی که یکی‌یکی تیک سبز می‌خورند", TemplateCategory.EDUCATION_LISTS),
    MINDMAP_BRANCHES("نقشه ذهنی شاخه‌ای", "ایده مرکزی با ۴ شاخه متصل به اطراف", TemplateCategory.EDUCATION_LISTS),
    PROS_CONS_SPLIT("مزایا در برابر معایب", "دو ستون سبز (مزایا) و قرمز (معایب)", TemplateCategory.EDUCATION_LISTS),
    TIMELINE_VERTICAL("خط زمانی عمودی", "مسیر مرحله‌به‌مرحله از بالا به پایین", TemplateCategory.EDUCATION_LISTS),

    // 4. STATS_DATA (7)
    BIG_STAT_COUNTER("شمارنده عدد بزرگ", "نمایش عدد رشد (مثلاً ۳۰۰٪) با شمارش متحرک", TemplateCategory.STATS_DATA),
    BAR_CHART_RISING("نمودار میله‌ای صعودی", "۴ ستون آماری با رشد از پایین به بالا", TemplateCategory.STATS_DATA),
    DONUT_PERCENT_RING("نمودار دایره‌ای درصد", "حلقه پیشرفت رنگی برای نمایش سهم یا درصد", TemplateCategory.STATS_DATA),
    GROWTH_LINE_GRAPH("نمودار خطی رشد", "منحنی صعودی نئونی با نقطه درخشان پایانی", TemplateCategory.STATS_DATA),
    THREE_METRICS_ROW("سه شاخص کلیدی", "۳ باکس آمار کنار هم با آیکون و رشد", TemplateCategory.STATS_DATA),
    PRICE_TIER_COMPARE("مقایسه رایگان و حرفه‌ای", "دو پلن قیمتی/امکاناتی با تگ پیشنهادی", TemplateCategory.STATS_DATA),
    KPI_DASHBOARD_MINI("داشبورد مدیریتی مینی", "پنل تحلیل عملکرد با نوارهای پیشرفت", TemplateCategory.STATS_DATA),

    // 5. TYPOGRAPHY_HOOKS (7)
    KINETIC_BIG_HOOK("قلاب تایپوگرافی بزرگ", "تیتر بسیار درشت و کوبنده برای ۳ ثانیه اول", TemplateCategory.TYPOGRAPHY_HOOKS),
    WORD_BY_WORD_POP("پاپ‌آپ کلمه به کلمه", "ظاهر شدن ضربه‌ای کلمات قلاب روی صفحه", TemplateCategory.TYPOGRAPHY_HOOKS),
    WARNING_MYTH_BUSTER("هشدار و باور غلط", "کادر قرمز هشدار برای اصلاح یک اشتباه رایج", TemplateCategory.TYPOGRAPHY_HOOKS),
    QUESTION_MARK_HOOK("قلاب سوالی بزرگ", "علامت سوال ۳بعدی تپنده در پس‌زمینه", TemplateCategory.TYPOGRAPHY_HOOKS),
    QUOTE_EDITORIAL("نقل‌قول تحریریه", "کادر شیک با گیومه‌های بزرگ و نام منبع", TemplateCategory.TYPOGRAPHY_HOOKS),
    HIGHLIGHT_MARKER_TEXT("هایلایت ماژیکی متن", "خط ماژیک رنگی متحرک زیر کلمات کلیدی", TemplateCategory.TYPOGRAPHY_HOOKS),
    BOLD_STATEMENT_STACK("پشته‌سازی عبارات بولد", "۳ خط تایپوگرافی لایه‌لایه با رنگ متضاد", TemplateCategory.TYPOGRAPHY_HOOKS),

    // 6. COMPARE_VERSUS (7)
    BEFORE_AFTER_SPLIT("قبل و بعد دوگانه", "مقایسه وضعیت قبلی و نتیجه جدید", TemplateCategory.COMPARE_VERSUS),
    VS_BATTLE_CARDS("نبرد دو گزینه (VS)", "دو کارت روبه‌رو با نشان رعد و برق VS", TemplateCategory.COMPARE_VERSUS),
    OLD_VS_NEW_WAY("روش قدیمی در برابر روش جدید", "خط خوردن روش قدیمی و درخشش روش هوشمند", TemplateCategory.COMPARE_VERSUS),
    RATING_STARS_REVIEW("امتیازدهی ۵ ستاره", "کارت بررسی با پر شدن تدریجی ستاره‌ها", TemplateCategory.COMPARE_VERSUS),
    SWIPE_CARDS_STACK("دسته کارت‌های چرخشی", "نمایش لایه‌ای کارت‌ها مثل ورق زدن", TemplateCategory.COMPARE_VERSUS),
    MATRIX_QUADRANT("ماتریس ۴ بخشی", "نمودار چهارخانه‌ای دسته‌بندی استراتژیک", TemplateCategory.COMPARE_VERSUS),
    WINNER_BADGE_COMPARE("معرفی برنده مقایسه", "دو کارت با تاج و مدال طلایی برای برنده", TemplateCategory.COMPARE_VERSUS),

    // 7. SOCIAL_PRODUCT (7)
    NOTIFICATION_POPUPS("پاپ‌آپ نوتیفیکیشن‌ها", "بالا آمدن پی‌در‌پی اعلان‌های گوشی", TemplateCategory.SOCIAL_PRODUCT),
    SOCIAL_COMMENT_CARD("کارت کامنت اینستاگرام", "پاسخ به یک سوال یا کامنت پرتکرار مخاطب", TemplateCategory.SOCIAL_PRODUCT),
    PRODUCT_SHOWCASE_TAG("معرفی محصول و برچسب", "نمایش کارت محصول با تگ ویژگی و قیمت", TemplateCategory.SOCIAL_PRODUCT),
    STORY_POLL_INTERACTIVE("نظرسنجی استوری ریلز", "دو گزینه نظرسنجی با حرکت نوار درصد", TemplateCategory.SOCIAL_PRODUCT),
    APP_MOCKUP_HIGHLIGHT("قاب گوشی و معرفی اپ", "نمای تبلت/موبایل با هایلایت بخش کلیدی", TemplateCategory.SOCIAL_PRODUCT),
    TESTIMONIAL_BUBBLE("حباب نظر مشتری", "نقل‌قول رضایت کاربر با آواتار و تیک آبی", TemplateCategory.SOCIAL_PRODUCT),
    FLASH_OFFER_COUNTDOWN("پیشنهاد ویژه و تایمر", "کارت تخفیف/فرصت با حلقه شمارش معکوس", TemplateCategory.SOCIAL_PRODUCT),

    // 8. CTA_OUTRO (7)
    BOLD_CTA("کال‌تو‌اکشن پایانی", "دعوت به کامنت/فالو با دکمه پالس‌دار", TemplateCategory.CTA_OUTRO),
    COMMENT_KEYWORD_PULSE("کامنت گذاشتن کلمه کلیدی", "بزرگ‌نمایی کلمه کلیدی (مثلاً: ربات) برای دریافت لینک", TemplateCategory.CTA_OUTRO),
    SAVE_SHARE_REMINDER("یادآور سیو و ارسال", "انیمیشن آیکون‌های بوکمارک، قلب و اشتراک", TemplateCategory.CTA_OUTRO),
    FOLLOW_PROFILE_CARD("کارت فالو پیج", "شبیه‌سازی پروفایل اینستاگرام با دکمه فالو", TemplateCategory.CTA_OUTRO),
    LINK_IN_BIO_ARROW("فلش لینک در بیو", "اشاره متحرک به بالای صفحه / لینک بیو", TemplateCategory.CTA_OUTRO),
    PART_TWO_TEASER("پیش‌نمایش قسمت دوم", "کادر جذاب «در پارت بعدی می‌بینید...»", TemplateCategory.CTA_OUTRO),
    OUTRO_BRAND_SIGN_OFF("امضای پایانی برند", "خداحافظی حرفه‌ای با لوگو و آیدی پیج", TemplateCategory.CTA_OUTRO)
}

@Serializable
enum class MotionBackgroundPattern(val titleFa: String) {
    EDITORIAL_FRAME("قاب مجله‌ای و خط حاشیه"),
    MINIMAL_CLEAN("مینیمال تمیز"),
    PASTEL_BLOBS("حباب‌های پاستلی لطیف"),
    AQUA_DOTS("نقاط هندسی منظم"),
    LUXURY_ART_DECO("قاب طلایی آرت‌دکو"),
    CYBER_GRID("شبکه نئون سایبری"),
    ORGANIC_WAVES("امواج روان ارگانیک"),
    SUNSET_HORIZON("افق خورشیدی گرم"),
    BRUTALIST_DIAGONAL("بروتالیست راه‌راه هندسی"),
    CINEMA_SPOTLIGHT("نورافکن سینمایی استودیو")
}

/**
 * 12 visually diverse themes spanning editorial light, Apple clean, pastel beauty,
 * aqua sky, luxury noir gold, cyber neon, emerald organic, sunset terracotta,
 * acid brutalist, crimson cinema, espresso caramel, and violet coral.
 */
@Serializable
enum class ColorTheme(
    override val titleFa: String,
    override val styleBadgeFa: String,
    override val bgTop: Long,
    override val bgMid: Long,
    override val bgBottom: Long,
    override val orb1: Long,
    override val orb2: Long,
    override val accentPrimary: Long,
    override val accentSecondary: Long,
    override val cardBg: Long,
    override val textPrimary: Long,
    override val textSecondary: Long,
    override val isLight: Boolean = false,
    override val pattern: MotionBackgroundPattern = MotionBackgroundPattern.CYBER_GRID
) : MotionThemeColors {
    WARM_EDITORIAL_CREAM(
        titleFa = "کرم ادیتوریال و طلایی",
        styleBadgeFa = "روشن مجله‌ای",
        bgTop = 0xFFFAF6F0,
        bgMid = 0xFFF5EFE6,
        bgBottom = 0xFFEBE1D1,
        orb1 = 0xFFD97706,
        orb2 = 0xFFE7D3B8,
        accentPrimary = 0xFFB45309,
        accentSecondary = 0xFF9F1239,
        cardBg = 0xF5FFFFFF,
        textPrimary = 0xFF1C1917,
        textSecondary = 0xFF57534E,
        isLight = true,
        pattern = MotionBackgroundPattern.EDITORIAL_FRAME
    ),
    MINIMAL_APPLE_LIGHT(
        titleFa = "سفید مینیمال تمیز",
        styleBadgeFa = "روشن مینیمال",
        bgTop = 0xFFFFFFFF,
        bgMid = 0xFFF1F5F9,
        bgBottom = 0xFFE2E8F0,
        orb1 = 0xFF93C5FD,
        orb2 = 0xFFC7D2FE,
        accentPrimary = 0xFF2563EB,
        accentSecondary = 0xFF4F46E5,
        cardBg = 0xFAFFFFFF,
        textPrimary = 0xFF0F172A,
        textSecondary = 0xFF475569,
        isLight = true,
        pattern = MotionBackgroundPattern.MINIMAL_CLEAN
    ),
    PASTEL_ROSE_BEAUTY(
        titleFa = "پاستل رز و عاجی",
        styleBadgeFa = "روشن آرایشی",
        bgTop = 0xFFFFF1F2,
        bgMid = 0xFFFFE4E6,
        bgBottom = 0xFFFECDD3,
        orb1 = 0xFFFDA4AF,
        orb2 = 0xFFFBCFE8,
        accentPrimary = 0xFFE11D48,
        accentSecondary = 0xFFBE185D,
        cardBg = 0xF5FFFDFD,
        textPrimary = 0xFF6B0F2B,
        textSecondary = 0xFF881337,
        isLight = true,
        pattern = MotionBackgroundPattern.PASTEL_BLOBS
    ),
    FRESH_AQUA_SKY(
        titleFa = "آسمانی و فیروزه‌ای روشن",
        styleBadgeFa = "روشن تازه",
        bgTop = 0xFFECFEFF,
        bgMid = 0xFFCFFAFE,
        bgBottom = 0xFFA5F3FC,
        orb1 = 0xFF67E8F9,
        orb2 = 0xFF5EEAD4,
        accentPrimary = 0xFF0891B2,
        accentSecondary = 0xFF0D9488,
        cardBg = 0xF5FFFFFF,
        textPrimary = 0xFF083344,
        textSecondary = 0xFF155E75,
        isLight = true,
        pattern = MotionBackgroundPattern.AQUA_DOTS
    ),
    LUXURY_NOIR_GOLD(
        titleFa = "لوکس مشکی و شامپاین",
        styleBadgeFa = "مشکی طلایی",
        bgTop = 0xFF14110D,
        bgMid = 0xFF0B0A09,
        bgBottom = 0xFF050403,
        orb1 = 0xFFCA8A04,
        orb2 = 0xFF78350F,
        accentPrimary = 0xFFE5C158,
        accentSecondary = 0xFFD97706,
        cardBg = 0xE6171410,
        textPrimary = 0xFFFEF9E7,
        textSecondary = 0xFFE5C158,
        isLight = false,
        pattern = MotionBackgroundPattern.LUXURY_ART_DECO
    ),
    CYBER_NEON(
        titleFa = "نئون سایبری داده‌یار",
        styleBadgeFa = "تکنولوژی",
        bgTop = 0xFF131C42,
        bgMid = 0xFF070C1B,
        bgBottom = 0xFF03050C,
        orb1 = 0xFF7C3AED,
        orb2 = 0xFF06B6D4,
        accentPrimary = 0xFF06B6D4,
        accentSecondary = 0xFFEC4899,
        cardBg = 0xD40F172A,
        textPrimary = 0xFFFFFFFF,
        textSecondary = 0xFFCBD5E1,
        isLight = false,
        pattern = MotionBackgroundPattern.CYBER_GRID
    ),
    EMERALD_SAND(
        titleFa = "زمردی ارگانیک و شنی",
        styleBadgeFa = "طبیعی",
        bgTop = 0xFF0D3B31,
        bgMid = 0xFF0A2E26,
        bgBottom = 0xFF041712,
        orb1 = 0xFF10B981,
        orb2 = 0xFF0EA5E9,
        accentPrimary = 0xFF10B981,
        accentSecondary = 0xFFF5E6D3,
        cardBg = 0xD80E332B,
        textPrimary = 0xFFFDF8F0,
        textSecondary = 0xFFE7D3B8,
        isLight = false,
        pattern = MotionBackgroundPattern.ORGANIC_WAVES
    ),
    SUNSET_TERRACOTTA(
        titleFa = "غروب تراکوتا و کهربایی",
        styleBadgeFa = "گرم و پرانرژی",
        bgTop = 0xFF7C2D12,
        bgMid = 0xFF431407,
        bgBottom = 0xFF1C0A04,
        orb1 = 0xFFEA580C,
        orb2 = 0xFFF59E0B,
        accentPrimary = 0xFFF59E0B,
        accentSecondary = 0xFFFB7185,
        cardBg = 0xD8451A09,
        textPrimary = 0xFFFFFBEB,
        textSecondary = 0xFFFDE68A,
        isLight = false,
        pattern = MotionBackgroundPattern.SUNSET_HORIZON
    ),
    BRUTALIST_ACID_LIME(
        titleFa = "بروتالیست لیمویی",
        styleBadgeFa = "مدرن و جسور",
        bgTop = 0xFF121216,
        bgMid = 0xFF09090B,
        bgBottom = 0xFF040406,
        orb1 = 0xFF84CC16,
        orb2 = 0xFF18181B,
        accentPrimary = 0xFFBEF264,
        accentSecondary = 0xFF22D3EE,
        cardBg = 0xEB18181B,
        textPrimary = 0xFFFAFAFA,
        textSecondary = 0xFFD9F99D,
        isLight = false,
        pattern = MotionBackgroundPattern.BRUTALIST_DIAGONAL
    ),
    CINEMA_CRIMSON(
        titleFa = "سینمایی زرشکی و نقره‌ای",
        styleBadgeFa = "دراماتیک",
        bgTop = 0xFF4C0519,
        bgMid = 0xFF2B0810,
        bgBottom = 0xFF120307,
        orb1 = 0xFFBE123C,
        orb2 = 0xFFE11D48,
        accentPrimary = 0xFFF43F5E,
        accentSecondary = 0xFFF59E0B,
        cardBg = 0xDC380A17,
        textPrimary = 0xFFF8FAFC,
        textSecondary = 0xFFFECDD3,
        isLight = false,
        pattern = MotionBackgroundPattern.CINEMA_SPOTLIGHT
    ),
    ESPRESSO_CARAMEL(
        titleFa = "قهوه و کارامل کافه‌ای",
        styleBadgeFa = "کافه و گرم",
        bgTop = 0xFF342116,
        bgMid = 0xFF1F140E,
        bgBottom = 0xFF0F0906,
        orb1 = 0xFFB45309,
        orb2 = 0xFF78350F,
        accentPrimary = 0xFFD97706,
        accentSecondary = 0xFFF59E0B,
        cardBg = 0xDF2B1A11,
        textPrimary = 0xFFFEF3C7,
        textSecondary = 0xFFFCD34D,
        isLight = false,
        pattern = MotionBackgroundPattern.ORGANIC_WAVES
    ),
    ROYAL_VIOLET_CORAL(
        titleFa = "بنفش سلطنتی و مرجانی",
        styleBadgeFa = "خلاقانه",
        bgTop = 0xFF2E1065,
        bgMid = 0xFF1A0B2E,
        bgBottom = 0xFF0D0417,
        orb1 = 0xFF7C3AED,
        orb2 = 0xFFFB7185,
        accentPrimary = 0xFFFB7185,
        accentSecondary = 0xFFFBBF24,
        cardBg = 0xDA231140,
        textPrimary = 0xFFFFFFFF,
        textSecondary = 0xFFFDA4AF,
        isLight = false,
        pattern = MotionBackgroundPattern.CINEMA_SPOTLIGHT
    )
}

@Serializable
enum class MotionBgmStyle(val titleFa: String) {
    NONE("بدون موسیقی"),
    UPBEAT_REELS("پرانرژی ریلز"),
    MODERN_TECH("تکنولوژی مدرن"),
    CALM_EDU("ملایم آموزشی")
}

object MotionVoiceSourceSerializer : KSerializer<MotionVoiceSource> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("MotionVoiceSource", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: MotionVoiceSource) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): MotionVoiceSource =
        when (decoder.decodeString().trim().uppercase()) {
            "EDGE_TTS_IRANIAN", "GEMINI_TTS" -> MotionVoiceSource.EDGE_TTS_IRANIAN
            "GEMINI_AUDIO_TTS" -> MotionVoiceSource.GEMINI_AUDIO_TTS
            "ELEVENLABS_CLONE", "OMNIVOICE_FREE_CLONE", "VOICESTUDIO_CLONE" -> MotionVoiceSource.ELEVENLABS_CLONE
            "OFFLINE_ANDROID_TTS" -> MotionVoiceSource.OFFLINE_ANDROID_TTS
            "MANUAL_MIC" -> MotionVoiceSource.MANUAL_MIC
            else -> MotionVoiceSource.EDGE_TTS_IRANIAN
        }
}

@Serializable(with = MotionVoiceSourceSerializer::class)
enum class MotionVoiceSource(val titleFa: String) {
    EDGE_TTS_IRANIAN("گوینده ایرانی فوری (edge-tts • دلارا/فرید)"),
    GEMINI_AUDIO_TTS("گوینده حرفه‌ای Gemini Audio"),
    ELEVENLABS_CLONE("کلون صدا (ElevenLabs • آینده/کلیددار)"),
    OFFLINE_ANDROID_TTS("گوینده آفلاین دستگاه"),
    MANUAL_MIC("ضبط با میکروفون یا انتخاب فایل صوتی")
}

@Serializable
data class MotionSceneCardItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "فعال",
    val iconText: String = "🤖"
)

@Serializable
enum class MediaEnterAnim(val titleFa: String) {
    FADE_IN("محو به ظاهر"),
    ZOOM_IN("بزرگ‌نمایی"),
    SLIDE_UP("ورود از پایین"),
    SLIDE_RIGHT("ورود از راست"),
    SLIDE_LEFT("ورود از چپ"),
    BOUNCE_POP("پاپ فنری"),
    ROTATE_IN("ورود چرخشی")
}

@Serializable
enum class MediaExitAnim(val titleFa: String) {
    NONE("ثابت تا پایان سکانس"),
    FADE_OUT("محو تدریجی"),
    ZOOM_OUT("کوچک‌نمایی"),
    SLIDE_DOWN("خروج به پایین"),
    SLIDE_LEFT("خروج به چپ")
}

@Serializable
enum class MediaPlacement(val titleFa: String) {
    TOP_CARD("کادر بالا"),
    CENTER_CARD("کادر وسط"),
    BOTTOM_CARD("کادر پایین"),
    TOP_RIGHT_PIP("گوشه بالا راست"),
    TOP_LEFT_PIP("گوشه بالا چپ"),
    FULL_BACKGROUND("تمام پس‌زمینه")
}

@Serializable
enum class MediaVisualStyle(val titleFa: String) {
    CLEAN_ROUNDED("گوشه‌گرد تمیز"),
    NEON_GLOW("قاب نئون درخشان"),
    POLAROID_GLASS("قاب شیشه‌ای پولاروید"),
    CIRCLE_BADGE("قاب دایره‌ای"),
    CINEMATIC_VIGNETTE("سینمایی تیره"),
    GRAYSCALE("سیاه‌وسفید هنری"),
    WARM_FILTER("فیلتر گرم"),
    CYBER_TINT("فیلتر سایبری")
}

@Serializable
data class SceneMediaOverlay(
    val fileName: String? = null,
    val isVideo: Boolean = false,
    val enterAnim: MediaEnterAnim = MediaEnterAnim.BOUNCE_POP,
    val exitAnim: MediaExitAnim = MediaExitAnim.FADE_OUT,
    val startOffsetSec: Float = 0.2f,
    val displayDurationSec: Float = 0f,
    val placement: MediaPlacement = MediaPlacement.TOP_CARD,
    val style: MediaVisualStyle = MediaVisualStyle.NEON_GLOW,
    val scale: Float = 0.85f
)

@Serializable
data class MotionSceneItem(
    val id: String = UUID.randomUUID().toString(),
    val orderIndex: Int = 0,
    val template: SceneTemplate = SceneTemplate.CHAT_BOTS,
    val headline: String = "",
    val subheadline: String = "",
    val narrationText: String = "",
    val captions: List<String> = emptyList(),
    val cards: List<MotionSceneCardItem> = emptyList(),
    val audioFileName: String? = null,
    val rawVideoFileName: String? = null,
    val mediaOverlay: SceneMediaOverlay? = null,
    val durationSec: Float = 6.0f
)

@Serializable
data class CommentCtaConfig(
    val enabled: Boolean = true,
    val keyword: String = "ربات",
    val messageTemplate: String = "کلمه «{keyword}» رو توی کامنت بنویس تا لینک و راهنماش رو برات بفرستم 👇",
    val headline: String = "می‌خوای لینک و آموزشش رو برات بفرستم؟",
    val durationSec: Float = 4.5f,
    val generateVoice: Boolean = true,
    val audioFileName: String? = null
) {
    fun resolvedMessage(): String = messageTemplate.replace("{keyword}", keyword.trim().ifBlank { "ربات" })
}

@Serializable
data class BrandOutroConfig(
    val enabled: Boolean = true,
    val brandTitle: String = "راهکار های داده یار",
    val pageHandle: String = "www.dadeyarsolutions.ir",
    val tagline: String = "راهکارهای هوشمند و فناوری روز",
    val customImagePath: String = "",
    val durationSec: Float = 3.5f,
    val voiceText: String = ""
)

@Serializable
data class MotionProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "پروژه موشن جدید",
    val topic: String = "",
    val aspectRatio: AspectRatio = AspectRatio.PORTRAIT_9_16,
    val theme: ColorTheme = ColorTheme.CYBER_NEON,
    val customTheme: CustomThemeSpec? = null,
    val appliedSkillId: String? = null,
    val customMusicRecipe: CustomMusicRecipe? = null,
    val transitionStyle: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE,
    val bgmStyle: MotionBgmStyle = MotionBgmStyle.UPBEAT_REELS,
    val bgmVolume: Float = 0.18f,
    val showCaptions: Boolean = true,
    val showHeaderPill: Boolean = true,
    val headerLabel: String = "معرفی ابزار هوش مصنوعی",
    val voiceSource: MotionVoiceSource = MotionVoiceSource.EDGE_TTS_IRANIAN,
    val selectedVoiceProfileId: String = "",
    val edgeVoice: EdgePersianVoice = EdgePersianVoice.DILARA,
    val narratorVoice: GeminiVoice = GeminiVoice.DESPINA,
    val narratorMood: VoiceMood = VoiceMood.LUXURY,
    val scenes: List<MotionSceneItem> = emptyList(),
    val commentCta: CommentCtaConfig = CommentCtaConfig(),
    val brandOutro: BrandOutroConfig? = null,
    val rawVideoFileName: String? = null,
    val rawVideoDim: Float = 0.45f,
    val rawVideoStartSec: Float = 0f,
    val rawVideoAudioVolume: Float = 0.25f,
    val instagramCaption: String = "",
    val linkedAgentSessionId: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun resolveBrandOutro(fallback: BrandOutroConfig): BrandOutroConfig = brandOutro ?: fallback

    fun resolvedTheme(): MotionThemeColors = customTheme ?: theme
}

@Serializable
enum class InstagramPublishMode(val titleFa: String) {
    AUTO_GRAPH_API("انتشار خودکار با Instagram Graph API"),
    SMART_NOTIFY_REELS("رندر خودکار + اعلان آماده انتشار در اینستاگرام")
}

@Serializable
enum class ScheduleStatus(val titleFa: String) {
    SCHEDULED("زمان‌بندی شده 🗓️"),
    RUNNING("در حال رندر و ارسال ⏳"),
    PUBLISHED("منتشر شد در اینستاگرام ✅"),
    READY_FOR_TAP("آماده ارسال با یک لمس 📲"),
    FAILED("خطا در ارسال ⚠️"),
    CANCELLED("لغو شده")
}

@Serializable
data class ScheduledPost(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val projectTitle: String,
    val caption: String,
    val jalaliDateText: String,
    val tehranTimeText: String,
    val scheduledEpochMillis: Long,
    val publishMode: InstagramPublishMode = InstagramPublishMode.SMART_NOTIFY_REELS,
    val status: ScheduleStatus = ScheduleStatus.SCHEDULED,
    val statusMessage: String = "در صف انتشار بر اساس ساعت تهران",
    val exportedFilePath: String = "",
    val workRequestId: String = ""
)

data class MotionTimelineEntry(
    val scene: MotionSceneItem,
    val startSec: Float,
    val voiceEndSec: Float,
    val endSec: Float
)

data class MotionTimeline(
    val entries: List<MotionTimelineEntry>,
    val totalDurationSec: Float
) {
    fun entryAt(timeSec: Float): MotionTimelineEntry? {
        if (entries.isEmpty()) return null
        if (timeSec < entries.first().startSec) return entries.first()
        return entries.firstOrNull { timeSec >= it.startSec && timeSec < it.endSec } ?: entries.last()
    }

    companion object {
        const val INTRO_DELAY_SEC = 0.25f
        const val PAUSE_AFTER_SCENE_SEC = 0.35f
        const val OUTRO_HOLD_SEC = 1.00f

        fun build(
            scenes: List<MotionSceneItem>,
            audioDurationBySceneIdSec: Map<String, Float> = emptyMap()
        ): MotionTimeline {
            if (scenes.isEmpty()) {
                return MotionTimeline(emptyList(), 2.0f)
            }
            var cursor = INTRO_DELAY_SEC
            val entries = scenes.mapIndexed { index, sc ->
                val actualAudioDur = audioDurationBySceneIdSec[sc.id]?.takeIf { it > 0.25f } ?: 0f
                val requiredFromAudio = if (actualAudioDur > 0f) actualAudioDur + 0.35f else 0f
                val voiceDur = maxOf(sc.durationSec.coerceAtLeast(2.0f), requiredFromAudio)
                val pause = if (index == scenes.lastIndex) OUTRO_HOLD_SEC else PAUSE_AFTER_SCENE_SEC
                val start = cursor
                val voiceEnd = start + voiceDur
                val end = voiceEnd + pause
                cursor = end
                MotionTimelineEntry(scene = sc, startSec = start, voiceEndSec = voiceEnd, endSec = end)
            }
            return MotionTimeline(entries = entries, totalDurationSec = cursor)
        }
    }
}

object SampleMotionProjects {
    fun createOpenMausBotSample(): MotionProject {
        return MotionProject(
            id = "sample-openmausbot",
            title = "معرفی ابزار هوش مصنوعی",
            topic = "معرفی ابزار متن‌باز هوش مصنوعی برای مدیریت تیم ایجنت‌ها",
            theme = ColorTheme.CYBER_NEON,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            bgmStyle = MotionBgmStyle.UPBEAT_REELS,
            bgmVolume = 0.16f,
            showCaptions = true,
            headerLabel = "معرفی ابزار هوش مصنوعی",
            scenes = listOf(
                MotionSceneItem(
                    id = "sc-1",
                    orderIndex = 0,
                    template = SceneTemplate.CHAT_BOTS,
                    headline = "⚡ تیم هوش مصنوعی توی پیام‌رسان تو!",
                    subheadline = "تیم ایجنت‌های من",
                    narrationText = "تصور کن توی یک اپلیکیشن پیام‌رسان، به‌جای همکارهای واقعی، یه تیم کامل از ربات‌های هوش مصنوعی داشته باشی!",
                    captions = listOf(
                        "تصور کن توی یک پیام‌رسان...",
                        "به‌جای همکارهای واقعی،",
                        "یه تیم کامل از ربات‌های هوش مصنوعی داشته باشی!"
                    ),
                    cards = listOf(
                        MotionSceneCardItem(title = "برنامه‌نویس هوشمند", subtitle = "باگ‌ها رفع شد و پروژه آماده انتشاره ✓", badge = "فعال", iconText = "🤖"),
                        MotionSceneCardItem(title = "تحلیل‌گر و پژوهشگر", subtitle = "گزارش رقبا و ترندهای امروز آماده شد ✓", badge = "فعال", iconText = "🔍"),
                        MotionSceneCardItem(title = "دستیار ایمیل و تقویم", subtitle = "۱۲ ایمیل مهم پاسخ داده شد ✓", badge = "فعال", iconText = "📧")
                    ),
                    durationSec = 7.2f
                ),
                MotionSceneItem(
                    id = "sc-2",
                    orderIndex = 1,
                    template = SceneTemplate.HERO_LOGO,
                    headline = "Dadeyar AI Studio",
                    subheadline = "استودیوی هوشمند تولید محتوا",
                    narrationText = "این دقیقاً کاریه که استدیو داده یار انجام می‌ده؛ ابزار کامل ساخت ویدئوی تبلیغاتی و موشن‌گرافیک روی تبلت.",
                    captions = listOf(
                        "این دقیقاً کاریه که استدیو داده یار انجام می‌ده!",
                        "ساخت ویدئو و موشن‌گرافیک حرفه‌ای روی تبلت."
                    ),
                    cards = listOf(
                        MotionSceneCardItem(title = "بدون نیاز به سرور", iconText = "⚡"),
                        MotionSceneCardItem(title = "خروجی ۶۰ فریم", iconText = "🎬")
                    ),
                    durationSec = 7.4f
                ),
                MotionSceneItem(
                    id = "sc-3",
                    orderIndex = 2,
                    template = SceneTemplate.FEATURE_GRID,
                    headline = "۴ مزیت کلیدی استودیو",
                    subheadline = "کاملاً امن و سریع روی تبلت شیائومی پد ۷",
                    narrationText = "با ۵۶ قالب متنوع، کلون صدای فارسی و زمان‌بندی انتشار اینستاگرام همه کارها روی خود تبلت انجام می‌شه.",
                    captions = listOf(
                        "۵۶ قالب موشن + ۱۲ تم متنوع!",
                        "کلون صدای فارسی و زمان‌بندی انتشار."
                    ),
                    cards = listOf(
                        MotionSceneCardItem(title = "۵۶ قالب", subtitle = "تنوع کامل", iconText = "✨"),
                        MotionSceneCardItem(title = "۱۲ تم رنگ", subtitle = "روشن و لوکس", iconText = "🎨"),
                        MotionSceneCardItem(title = "ترنزیشن", subtitle = "سینمایی", iconText = "🎬"),
                        MotionSceneCardItem(title = "انتشار", subtitle = "تقویم شمسی", iconText = "🗓️")
                    ),
                    durationSec = 7.2f
                )
            )
        )
    }

    fun createBlankMotionProject(
        title: String = "پروژه موشن جدید",
        ratio: AspectRatio = AspectRatio.PORTRAIT_9_16,
        transition: SceneTransitionStyle = SceneTransitionStyle.CROSS_FADE
    ): MotionProject {
        return MotionProject(
            title = title,
            topic = "",
            aspectRatio = ratio,
            theme = ColorTheme.MINIMAL_APPLE_LIGHT,
            transitionStyle = transition,
            bgmStyle = MotionBgmStyle.NONE,
            showCaptions = true,
            showHeaderPill = false,
            headerLabel = "",
            voiceSource = MotionVoiceSource.EDGE_TTS_IRANIAN,
            scenes = emptyList(),
            commentCta = CommentCtaConfig(
                enabled = false,
                keyword = "",
                headline = "",
                messageTemplate = "کلمه «{keyword}» رو توی کامنت بنویس تا لینک بفرستم 👇"
            ),
            brandOutro = BrandOutroConfig(
                enabled = false,
                brandTitle = "",
                pageHandle = "",
                tagline = ""
            ),
            instagramCaption = ""
        )
    }

    fun createEmptyManualProject(title: String = "پروژه موشن جدید"): MotionProject {
        return MotionProject(
            title = title,
            topic = "",
            theme = ColorTheme.WARM_EDITORIAL_CREAM,
            transitionStyle = SceneTransitionStyle.LIGHT_LEAK,
            bgmStyle = MotionBgmStyle.CALM_EDU,
            headerLabel = "استدیو داده یار",
            voiceSource = MotionVoiceSource.EDGE_TTS_IRANIAN,
            scenes = listOf(
                MotionSceneItem(
                    orderIndex = 0,
                    template = SceneTemplate.HERO_LOGO,
                    headline = "عنوان اصلی ویدئو",
                    subheadline = "زیرعنوان یا توضیح کوتاه",
                    narrationText = "متن نریشن سکانس اول را اینجا بنویسید یا صدای خودتان را ضبط کنید.",
                    captions = listOf("عنوان اصلی ویدئو", "توضیح کوتاه سکانس اول"),
                    cards = listOf(
                        MotionSceneCardItem(title = "نکته اول", iconText = "✨"),
                        MotionSceneCardItem(title = "نکته دوم", iconText = "🚀")
                    ),
                    durationSec = 5.0f
                ),
                MotionSceneItem(
                    orderIndex = 1,
                    template = SceneTemplate.BOLD_CTA,
                    headline = "نظرت رو برامون بنویس!",
                    subheadline = "لایک و ذخیره فراموش نشه ❤️",
                    narrationText = "اگه این ویدئو برات مفید بود حتماً ذخیره‌اش کن و نظرت رو توی کامنت بنویس.",
                    captions = listOf("اگه مفید بود ذخیره‌اش کن!", "نظرت رو توی کامنت بنویس ❤️"),
                    cards = listOf(
                        MotionSceneCardItem(title = "موبایل", subtitle = "پیشنهاد جدید", iconText = "📱"),
                        MotionSceneCardItem(title = "استودیو", subtitle = "آماده انتشار", iconText = "🎬")
                    ),
                    durationSec = 5.0f
                )
            )
        )
    }
}
