package com.dadeyar.studio.motion.engine.templates

import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate

object TemplatePreviewCatalog {

    fun sampleSceneFor(template: SceneTemplate): MotionSceneItem {
        return when (template) {
            // 1. BRANDING_INTRO
            SceneTemplate.HERO_LOGO -> MotionSceneItem(
                template = template,
                headline = "استودیو هوشمند داده‌یار",
                subheadline = "ساخت ریلز حرفه‌ای در چند دقیقه",
                cards = listOf(
                    MotionSceneCardItem(title = "سریع و خودکار", iconText = "⚡"),
                    MotionSceneCardItem(title = "خروجی ۱۰۸۰×۱۹۲۰", iconText = "🎬")
                ),
                captions = listOf("معرفی برند و ابزار حرفه‌ای شما")
            )
            SceneTemplate.CINEMATIC_TITLE -> MotionSceneItem(
                template = template,
                headline = "آینده تولید محتوا اینجاست",
                subheadline = "مجموعه ترفندهای هوش مصنوعی ۱۴۰۵",
                cards = listOf(
                    MotionSceneCardItem(title = "کیفیت سینمایی", iconText = "🎥"),
                    MotionSceneCardItem(title = "زیرنویس فارسی", iconText = "✨"),
                    MotionSceneCardItem(title = "موزیک اختصاصی", iconText = "🎵")
                )
            )
            SceneTemplate.NEON_GLITCH_REVEAL -> MotionSceneItem(
                template = template,
                headline = "نسل جدید تکنولوژی",
                subheadline = "سرعت، دقت، هوشمندی ⚡"
            )
            SceneTemplate.MINIMAL_BADGE_INTRO -> MotionSceneItem(
                template = template,
                headline = "راهکار هوشمند کسب‌وکار",
                subheadline = "ساده، شفاف و کاملاً خودکار",
                cards = listOf(MotionSceneCardItem(title = "برند", iconText = "💎"))
            )
            SceneTemplate.SPLIT_CURTAIN_REVEAL -> MotionSceneItem(
                template = template,
                headline = "رونمایی از ابزار جدید",
                subheadline = "چیزی که منتظرش بودی!"
            )
            SceneTemplate.GRADIENT_WAVE_TITLE -> MotionSceneItem(
                template = template,
                headline = "خلاقیت بدون محدودیت",
                subheadline = "ایده‌ات رو به ویدئو تبدیل کن"
            )
            SceneTemplate.SPOTLIGHT_EMBLEM -> MotionSceneItem(
                template = template,
                headline = "نکته طلایی امروز",
                subheadline = "تا آخر این ویدئو همراه ما باش"
            )

            // 2. AI_TECH
            SceneTemplate.CHAT_BOTS -> MotionSceneItem(
                template = template,
                headline = "⚡ تیم هوش مصنوعی توی پیام‌رسان تو!",
                subheadline = "دستیارهای آنلاین من",
                cards = listOf(
                    MotionSceneCardItem(title = "برنامه‌نویس AI", subtitle = "کد و باگ‌ها حل شد ✓", badge = "فعال", iconText = "🤖"),
                    MotionSceneCardItem(title = "تحلیل‌گر بازار", subtitle = "گزارش ترندها آماده است ✓", badge = "فعال", iconText = "🔍"),
                    MotionSceneCardItem(title = "مدیر محتوا", subtitle = "سناریوی ریلز نوشته شد ✓", badge = "فعال", iconText = "✍️")
                )
            )
            SceneTemplate.HUB_CONNECT -> MotionSceneItem(
                template = template,
                headline = "اتصال یکپارچه به ابزارهای محبوب",
                subheadline = "هسته مرکزی AI",
                cards = listOf(
                    MotionSceneCardItem(title = "Claude", subtitle = "متصل ✓", iconText = "C"),
                    MotionSceneCardItem(title = "Gemini", subtitle = "متصل ✓", iconText = "G"),
                    MotionSceneCardItem(title = "Notion", subtitle = "متصل ✓", iconText = "N")
                )
            )
            SceneTemplate.DUAL_SYNC -> MotionSceneItem(
                template = template,
                headline = "کنترل کامل از هر جا با موبایل!",
                subheadline = "همگام‌سازی آنی و امن",
                cards = listOf(
                    MotionSceneCardItem(title = "گوشی موبایل", subtitle = "ارسال دستور 🚀", iconText = "📱"),
                    MotionSceneCardItem(title = "کامپیوتر دفتر", subtitle = "انجام شد ✅", iconText = "💻")
                )
            )
            SceneTemplate.CODE_TERMINAL_TYPING -> MotionSceneItem(
                template = template,
                headline = "اجرای خودکار پروژه با یک دستور",
                cards = listOf(
                    MotionSceneCardItem(title = "> Connecting to AI Engine..."),
                    MotionSceneCardItem(title = "> Generating Persian Reels..."),
                    MotionSceneCardItem(title = "✓ Render Complete: 1080x1920")
                )
            )
            SceneTemplate.NEURAL_NODES_FLOW -> MotionSceneItem(
                template = template,
                headline = "پردازش هوشمند چندلایه",
                cards = listOf(
                    MotionSceneCardItem(title = "ایده", iconText = "💡"),
                    MotionSceneCardItem(title = "سناریو", iconText = "📝"),
                    MotionSceneCardItem(title = "هسته AI", iconText = "🧠"),
                    MotionSceneCardItem(title = "صدا", iconText = "🎙️"),
                    MotionSceneCardItem(title = "ویدئو", iconText = "🎬")
                )
            )
            SceneTemplate.API_PIPELINE_STEPS -> MotionSceneItem(
                template = template,
                headline = "فرآیند ۳ مرحله‌ای هوش مصنوعی",
                cards = listOf(
                    MotionSceneCardItem(title = "ورودی موضوع", subtitle = "فقط یک خط ایده بده", iconText = "۱"),
                    MotionSceneCardItem(title = "تولید هوشمند", subtitle = "ساخت سناریو، صدا و گرافیک", iconText = "۲"),
                    MotionSceneCardItem(title = "انتشار خودکار", subtitle = "ارسال زمان‌بندی‌شده به ریلز", iconText = "۳")
                )
            )
            SceneTemplate.HUD_SCANNER_CARD -> MotionSceneItem(
                template = template,
                headline = "اسکن و تحلیل هوشمند محتوا",
                subheadline = "دقت بالا در تشخیص سبک و رنگ"
            )

            // 3. EDUCATION_LISTS
            SceneTemplate.FEATURE_GRID -> MotionSceneItem(
                template = template,
                headline = "۴ مزیت کلیدی این روش",
                subheadline = "کاملاً امن و ذخیره روی سیستم خودت",
                cards = listOf(
                    MotionSceneCardItem(title = "سرعت بالا", subtitle = "صرفه‌جویی در زمان", iconText = "⚡"),
                    MotionSceneCardItem(title = "کاملاً رایگان", subtitle = "بدون هزینه اضافی", iconText = "💎"),
                    MotionSceneCardItem(title = "حریم خصوصی", subtitle = "امنیت داده‌ها", iconText = "🔒"),
                    MotionSceneCardItem(title = "کیفیت عالی", subtitle = "خروجی Full HD", iconText = "✨")
                )
            )
            SceneTemplate.NUMBERED_STEPS_3 -> MotionSceneItem(
                template = template,
                headline = "۳ قدم ساده برای شروع",
                cards = listOf(
                    MotionSceneCardItem(title = "گام اول: انتخاب ایده", subtitle = "موضوع جذاب و ترند انتخاب کن"),
                    MotionSceneCardItem(title = "گام دوم: ساخت خودکار", subtitle = "صدا و گرافیک رو با AI بساز"),
                    MotionSceneCardItem(title = "گام سوم: انتشار منظم", subtitle = "ساعت اوج بازدید زمان‌بندی کن")
                )
            )
            SceneTemplate.NUMBERED_STEPS_5 -> MotionSceneItem(
                template = template,
                headline = "۵ نکته طلایی رشد پیج",
                cards = listOf(
                    MotionSceneCardItem(title = "قلاب قوی در ۳ ثانیه اول"),
                    MotionSceneCardItem(title = "زیرنویس خوانا و فارسی"),
                    MotionSceneCardItem(title = "ریتم تند و بدون مکث"),
                    MotionSceneCardItem(title = "کال‌تو‌اکشن کلمه کلیدی"),
                    MotionSceneCardItem(title = "انتشار منظم و زمان‌بندی")
                )
            )
            SceneTemplate.CHECKLIST_ANIMATED -> MotionSceneItem(
                template = template,
                headline = "چک‌لیست قبل از انتشار ریلز",
                cards = listOf(
                    MotionSceneCardItem(title = "کیفیت ۱۰۸۰×۱۹۲۰ عمودی"),
                    MotionSceneCardItem(title = "صدای واضح و بدون نویز"),
                    MotionSceneCardItem(title = "زیرنویس در ناحیه امن"),
                    MotionSceneCardItem(title = "کپشن و هشتگ هدفمند")
                )
            )
            SceneTemplate.MINDMAP_BRANCHES -> MotionSceneItem(
                template = template,
                headline = "نقشه راه تولید محتوا",
                cards = listOf(
                    MotionSceneCardItem(title = "آموزش کوتاه", iconText = "📚"),
                    MotionSceneCardItem(title = "معرفی ابزار", iconText = "🛠️"),
                    MotionSceneCardItem(title = "بررسی و مقایسه", iconText = "⚖️"),
                    MotionSceneCardItem(title = "داستان‌گویی", iconText = "🎬")
                )
            )
            SceneTemplate.PROS_CONS_SPLIT -> MotionSceneItem(
                template = template,
                headline = "مزایا و معایب این ابزار",
                cards = listOf(
                    MotionSceneCardItem(title = "سرعت بسیار بالا"),
                    MotionSceneCardItem(title = "نیاز به اینترنت پرسرعت"),
                    MotionSceneCardItem(title = "کیفیت صدای طبیعی"),
                    MotionSceneCardItem(title = "محدودیت پلن رایگان")
                )
            )
            SceneTemplate.TIMELINE_VERTICAL -> MotionSceneItem(
                template = template,
                headline = "مسیر رشد در ۹۰ روز",
                cards = listOf(
                    MotionSceneCardItem(title = "ماه اول: پایه‌گذاری", subtitle = "انتشار منظم و تست قالب‌ها"),
                    MotionSceneCardItem(title = "ماه دوم: بهینه‌سازی", subtitle = "تحلیل آمار و افزایش تعامل"),
                    MotionSceneCardItem(title = "ماه سوم: اوج‌گیری", subtitle = "فروش و جذب مخاطب وفادار")
                )
            )

            // 4. STATS_DATA
            SceneTemplate.BIG_STAT_COUNTER -> MotionSceneItem(
                template = template,
                headline = "افزایش سرعت تولید محتوا تا",
                subheadline = "۳۰۰٪+"
            )
            SceneTemplate.BAR_CHART_RISING -> MotionSceneItem(
                template = template,
                headline = "رشد بازدید پیج در ۴ فصل",
                cards = listOf(
                    MotionSceneCardItem(title = "بهار", subtitle = "۳۵٪"),
                    MotionSceneCardItem(title = "تابستان", subtitle = "۵۸٪"),
                    MotionSceneCardItem(title = "پاییز", subtitle = "۷۹٪"),
                    MotionSceneCardItem(title = "زمستان", subtitle = "۹۶٪")
                )
            )
            SceneTemplate.DONUT_PERCENT_RING -> MotionSceneItem(
                template = template,
                headline = "کاربرانی که ویدئو را تا انتها می‌بینند",
                subheadline = "۸۴٪"
            )
            SceneTemplate.GROWTH_LINE_GRAPH -> MotionSceneItem(
                template = template,
                headline = "روند صعودی تعامل و فالوور",
                subheadline = "رشد پایدار ماهانه 📈"
            )
            SceneTemplate.THREE_METRICS_ROW -> MotionSceneItem(
                template = template,
                headline = "نتایج استفاده از استودیوی هوشمند",
                cards = listOf(
                    MotionSceneCardItem(title = "۱۰x", subtitle = "سرعت بیشتر", iconText = "⚡"),
                    MotionSceneCardItem(title = "۹۵٪", subtitle = "صرفه‌جویی هزینه", iconText = "💰"),
                    MotionSceneCardItem(title = "۲۴/۷", subtitle = "آماده تولید", iconText = "🚀")
                )
            )
            SceneTemplate.PRICE_TIER_COMPARE -> MotionSceneItem(
                template = template,
                headline = "مقایسه روش سنتی و هوشمند",
                cards = listOf(
                    MotionSceneCardItem(title = "تدوین دستی", subtitle = "ساعت‌ها زمان و هزینه بالا", badge = "سنتی"),
                    MotionSceneCardItem(title = "موشن‌استودیو", subtitle = "سریع، خودکار و حرفه‌ای", badge = "پیشنهادی ⭐")
                )
            )
            SceneTemplate.KPI_DASHBOARD_MINI -> MotionSceneItem(
                template = template,
                headline = "گزارش عملکرد ریلز این هفته",
                cards = listOf(
                    MotionSceneCardItem(title = "بازدید اکسپلور", subtitle = "۸۸٪"),
                    MotionSceneCardItem(title = "نرخ ذخیره (Save)", subtitle = "۷۴٪"),
                    MotionSceneCardItem(title = "اشتراک‌گذاری", subtitle = "۹۲٪")
                )
            )

            // 5. TYPOGRAPHY_HOOKS
            SceneTemplate.KINETIC_BIG_HOOK -> MotionSceneItem(
                template = template,
                headline = "این ترفند رو ۹۰٪ افراد نمی‌دونن!",
                subheadline = "تا آخرش ببین 🔥"
            )
            SceneTemplate.WORD_BY_WORD_POP -> MotionSceneItem(
                template = template,
                headline = "فقط با یک ابزار رایگان!"
            )
            SceneTemplate.WARNING_MYTH_BUSTER -> MotionSceneItem(
                template = template,
                headline = "هنوز ویدئوهات رو دستی تدوین می‌کنی؟",
                subheadline = "وقتت رو با روش جدید ذخیره کن ✓"
            )
            SceneTemplate.QUESTION_MARK_HOOK -> MotionSceneItem(
                template = template,
                headline = "چرا بعضی ریلزها میلیونی می‌شن؟",
                subheadline = "راز اصلی توی ۳ ثانیه اوله!"
            )
            SceneTemplate.QUOTE_EDITORIAL -> MotionSceneItem(
                template = template,
                headline = "کیفیت و استمرار، برنده‌ی واقعی الگوریتم اینستاگرام است.",
                subheadline = "اصل طلایی رشد پیج"
            )
            SceneTemplate.HIGHLIGHT_MARKER_TEXT -> MotionSceneItem(
                template = template,
                headline = "مهم‌ترین راز تولید محتوای موفق:",
                subheadline = "ساده بگو، اما حرفه‌ای بساز!"
            )
            SceneTemplate.BOLD_STATEMENT_STACK -> MotionSceneItem(
                template = template,
                headline = "سریع‌تر بساز",
                subheadline = "بهتر دیده شو",
                cards = listOf(
                    MotionSceneCardItem(title = "سریع‌تر بساز ⚡"),
                    MotionSceneCardItem(title = "جذاب‌تر ارائه بده 🎨"),
                    MotionSceneCardItem(title = "بیشتر بفروش 🚀")
                )
            )

            // 6. COMPARE_VERSUS
            SceneTemplate.BEFORE_AFTER_SPLIT -> MotionSceneItem(
                template = template,
                headline = "تفاوت قبل و بعد از اتوماسیون",
                cards = listOf(
                    MotionSceneCardItem(title = "کار دستی طولانی", subtitle = "۴ ساعت زمان برای یک ریلز", iconText = "😓"),
                    MotionSceneCardItem(title = "ساخت با هوش مصنوعی", subtitle = "فقط ۳ دقیقه با خروجی عالی", iconText = "🚀")
                )
            )
            SceneTemplate.VS_BATTLE_CARDS -> MotionSceneItem(
                template = template,
                headline = "کدوم بهتره؟",
                cards = listOf(
                    MotionSceneCardItem(title = "ابزار اول", subtitle = "پولی و نیازمند سیستم قوی"),
                    MotionSceneCardItem(title = "ابزار دوم", subtitle = "رایگان، سریع و روی تبلت")
                )
            )
            SceneTemplate.OLD_VS_NEW_WAY -> MotionSceneItem(
                template = template,
                headline = "روش قدیمی رو فراموش کن!",
                subheadline = "استفاده از هوش مصنوعی روی تبلت",
                cards = listOf(
                    MotionSceneCardItem(title = "سردرگمی و نرم‌افزارهای سنگین"),
                    MotionSceneCardItem(title = "ساخت ویدئو با چند کلیک ساده")
                )
            )
            SceneTemplate.RATING_STARS_REVIEW -> MotionSceneItem(
                template = template,
                headline = "امتیاز کاربران به این ابزار هوش مصنوعی",
                subheadline = "امتیاز ۴.۹ از ۵ ⭐"
            )
            SceneTemplate.SWIPE_CARDS_STACK -> MotionSceneItem(
                template = template,
                headline = "ورق بزن و ویژگی‌ها رو ببین",
                subheadline = "کاربردهای شگفت‌انگیز",
                cards = listOf(
                    MotionSceneCardItem(title = "ساخت خودکار سناریو و صدا", subtitle = "مخصوص تولید محتوای فارسی", iconText = "🔥")
                )
            )
            SceneTemplate.MATRIX_QUADRANT -> MotionSceneItem(
                template = template,
                headline = "۴ رکن اصلی یک ریلز پربازدید",
                cards = listOf(
                    MotionSceneCardItem(title = "قلاب قوی", iconText = "🪝"),
                    MotionSceneCardItem(title = "گرافیک تمیز", iconText = "🎨"),
                    MotionSceneCardItem(title = "صدای شاداب", iconText = "🎙️"),
                    MotionSceneCardItem(title = "دعوت به تعامل", iconText = "💬")
                )
            )
            SceneTemplate.WINNER_BADGE_COMPARE -> MotionSceneItem(
                template = template,
                headline = "بهترین انتخاب برای پیج‌های آموزشی",
                cards = listOf(
                    MotionSceneCardItem(title = "موشن‌گرافیک با زیرنویس فارسی"),
                    MotionSceneCardItem(title = "پست اسلایدی ساده بدون صدا")
                )
            )

            // 7. SOCIAL_PRODUCT
            SceneTemplate.NOTIFICATION_POPUPS -> MotionSceneItem(
                template = template,
                headline = "وقتی ریلزت وارد اکسپلور می‌شه:",
                cards = listOf(
                    MotionSceneCardItem(title = "اینستاگرام", subtitle = "۱۲۰ کامنت جدید دریافت شد 🔥", badge = "الان", iconText = "💬"),
                    MotionSceneCardItem(title = "فروشگاه", subtitle = "سفارش جدید ثبت شد! 🎉", badge = "۱د پیش", iconText = "🛍️"),
                    MotionSceneCardItem(title = "فالوور جدید", subtitle = "+۴۵۰ نفر پیج رو فالو کردن", badge = "۲د پیش", iconText = "⭐")
                )
            )
            SceneTemplate.SOCIAL_COMMENT_CARD -> MotionSceneItem(
                template = template,
                headline = "«چطوری با تبلت بدون سیستم قوی موشن‌گرافیک بسازم؟»",
                subheadline = "جوابش توی همین ویدئو هست 👇"
            )
            SceneTemplate.PRODUCT_SHOWCASE_TAG -> MotionSceneItem(
                template = template,
                headline = "استودیوی کامل ساخت ریلز روی تبلت",
                subheadline = "سریع، فارسی و همیشه همراه تو ⭐",
                cards = listOf(MotionSceneCardItem(title = "اپلیکیشن", iconText = "📱"))
            )
            SceneTemplate.STORY_POLL_INTERACTIVE -> MotionSceneItem(
                template = template,
                headline = "کدوم آموزش رو بعدی بذارم؟",
                cards = listOf(
                    MotionSceneCardItem(title = "کلون صدای فارسی 🎙️", subtitle = "۸۲٪"),
                    MotionSceneCardItem(title = "زمان‌بندی اکسپلور 📊", subtitle = "۱۸٪")
                )
            )
            SceneTemplate.APP_MOCKUP_HIGHLIGHT -> MotionSceneItem(
                template = template,
                headline = "نمای ساده و هوشمند اپلیکیشن",
                cards = listOf(
                    MotionSceneCardItem(title = "سناریو و صدا با یک لمس", iconText = "✨"),
                    MotionSceneCardItem(title = "خروجی مستقیم ۱۰۸۰×۱۹۲۰", iconText = "🚀")
                )
            )
            SceneTemplate.TESTIMONIAL_BUBBLE -> MotionSceneItem(
                template = template,
                headline = "«قبلاً یک روز کامل درگیر تدوین بودم، الان زیر ۱۰ دقیقه ریلز می‌سازم!»",
                subheadline = "✓ تجربه واقعی ادمین پیج"
            )
            SceneTemplate.FLASH_OFFER_COUNTDOWN -> MotionSceneItem(
                template = template,
                headline = "این آموزش رو قبل از پاک شدن سیو کن!",
                subheadline = "فرصت استفاده همین الان ⏳"
            )

            // 8. CTA_OUTRO
            SceneTemplate.BOLD_CTA -> MotionSceneItem(
                template = template,
                headline = "دوست داری لینک و آموزش کاملش رو بفرستم؟",
                subheadline = "کامنت بذار: ربات 👇"
            )
            SceneTemplate.COMMENT_KEYWORD_PULSE -> MotionSceneItem(
                template = template,
                headline = "برای دریافت لینک و راهنمای نصب",
                subheadline = "ربات"
            )
            SceneTemplate.SAVE_SHARE_REMINDER -> MotionSceneItem(
                template = template,
                headline = "حمایتت به ما انرژی می‌ده!"
            )
            SceneTemplate.FOLLOW_PROFILE_CARD -> MotionSceneItem(
                template = template,
                headline = "هر روز ترفندهای کاربردی هوش مصنوعی",
                subheadline = "فالو کن و زنگوله رو بزن 🔔"
            )
            SceneTemplate.LINK_IN_BIO_ARROW -> MotionSceneItem(
                template = template,
                headline = "لینک دانلود و آموزش کامل همین بالاست!",
                subheadline = "بزن روی لینک بیو 🔗"
            )
            SceneTemplate.PART_TWO_TEASER -> MotionSceneItem(
                template = template,
                headline = "توی پارت دوم روش کلون صدای خودت رو یاد می‌دم!",
                subheadline = "حتماً فالو داشته باش تا از دست ندی 🔥"
            )
            SceneTemplate.OUTRO_BRAND_SIGN_OFF -> MotionSceneItem(
                template = template,
                headline = "راهکار های داده یار",
                subheadline = "www.dadeyarsolutions.ir"
            )
            else -> DomainSampleCatalog.sampleSceneFor(template)
        }
    }

    fun applyTemplate(current: MotionSceneItem, template: SceneTemplate, replaceWithSampleTitles: Boolean): MotionSceneItem {
        if (!replaceWithSampleTitles) {
            return current.copy(template = template)
        }
        val sample = sampleSceneFor(template)
        return current.copy(
            template = template,
            headline = sample.headline,
            subheadline = sample.subheadline.ifBlank { current.subheadline },
            cards = if (sample.cards.isNotEmpty()) sample.cards else current.cards
        )
    }
}
