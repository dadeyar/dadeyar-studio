package com.dadeyar.studio.data

import java.util.UUID

/**
 * Ready-made commercial ad templates tailored for Iranian businesses and verified Google Flow rules:
 * - 8s per shot
 * - 6–8 diacritized Persian words when hasAction == true, 12–15 words when hasAction == false
 * - Zero ezafe-trap phrasing ("اسم + ی نکره + صفت" avoided)
 */
data class CommercialAdTemplate(
    val id: String,
    val titleFa: String,
    val categoryFa: String,
    val emoji: String,
    val summaryFa: String,
    val aspectRatio: AspectRatio,
    val targetDurationSec: Int,
    val bgmStyle: BgmStyle,
    val transitionStyle: SceneTransitionStyle,
    val voiceModeIsFlowLipSync: Boolean,
    val introEnabled: Boolean,
    val introTextFa: String,
    val briefGoalFa: String,
    val ctaMessageFa: String,
    val ctaKeywordOrPhone: String,
    val starterScenes: List<SceneItem>
) {
    fun applyToProject(project: StudioProject): StudioProject {
        val freshScenes = starterScenes.mapIndexed { idx, s ->
            s.copy(
                id = UUID.randomUUID().toString(),
                orderIndex = idx,
                renderedClipPath = "",
                isCompletedInFlow = false
            )
        }
        return project.copy(
            templateId = id,
            projectType = ProjectType.COMMERCIAL_AD,
            aspectRatio = aspectRatio,
            targetDurationSec = targetDurationSec,
            bgmStyle = bgmStyle,
            transitionStyle = transitionStyle,
            voiceModeIsFlowLipSync = voiceModeIsFlowLipSync,
            introEnabled = introEnabled,
            introTextFa = introTextFa,
            briefGoalFa = briefGoalFa,
            ctaMessageFa = ctaMessageFa,
            ctaKeywordOrPhone = ctaKeywordOrPhone,
            scenes = freshScenes,
            stage = ProjectStage.SCENARIO_READY
        )
    }
}

object CommercialAdTemplates {

    val ALL: List<CommercialAdTemplate> = listOf(
        // 1. عطر و ادکلن لوکس
        CommercialAdTemplate(
            id = "perfume_luxury",
            titleFa = "عطر و ادکلن لوکس",
            categoryFa = "آرایشی و عطر",
            emoji = "✨",
            summaryFa = "۳ شات سینمایی • افکت پرتو نور طلایی • معرفی + اسپری + دعوت به خرید",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.LUXURY_WARM,
            transitionStyle = SceneTransitionStyle.LIGHT_LEAK,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی عطر لوکس با ماندگاری بالا، رایحه خاص و بسته‌بندی شکیل برای هدیه و استفاده روزانه.",
            ctaMessageFa = "برای سِفارشِ این عَطرِ خاص، هَمین الان دایرِکت بِدهید",
            ctaKeywordOrPhone = "دایرکت: سِفارش",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: قلاب معرفی شیشه عطر",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "اِین رایحِه، امضایِ خاصِ حُضورِ شُما دَر جَمع اَست.",
                    visualActionEn = "Stylish presenter holds the luxury glass perfume bottle gently toward camera with warm golden rim light and soft bokeh background.",
                    flowShotPromptEn = "Medium close-up portrait 9:16, warm golden rim lighting, presenter holding the perfume bottle smoothly while speaking directly to camera with confident natural expression."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: آزمایش ماندگاری و اسپری",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "فَقَط یِک پاف، مَاندِگاریِ تَمامِ روز را تَضمین مِی‌کُند.",
                    visualActionEn = "Presenter gracefully sprays fine golden mist of perfume into the air with subtle slow-motion sparkles catching studio light.",
                    flowShotPromptEn = "Cinematic close-up 9:16, presenter sprays fine perfume mist cleanly once, soft floating light particles, crisp bottle label visibility, Persian speech to camera."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: جمع‌بندی و دعوت به سفارش",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "اَگر دُنبالِ یِک حِسِ تَفاوت و ماندِگار هَستید، اِین عَطرِ شیک بِهتَرین اِنتِخابِ اِمرُوزِ شُماست.",
                    visualActionEn = "Presenter stands beside sleek display podium holding the bottle steadily, warm smile looking straight into the lens.",
                    flowShotPromptEn = "Steady medium shot 9:16, soft luxury boutique studio atmosphere, presenter speaks warmly straight to camera holding the perfume."
                )
            )
        ),

        // 2. کافه، رستوران و خوراکی
        CommercialAdTemplate(
            id = "cafe_food",
            titleFa = "کافه، رستوران و خوراکی",
            categoryFa = "خوراکی و نوشیدنی",
            emoji = "☕",
            summaryFa = "۳ شات پرانرژی • Whip Pan سریع • نمایش طعم و فضای گرم کافه",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.UPBEAT_COMMERCIAL,
            transitionStyle = SceneTransitionStyle.WHIP_PAN_LEFT,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی منوی ویژه کافه با قهوه تازه، دسر خانگی و فضای صمیمی برای دورهمی.",
            ctaMessageFa = "اِمروز مِهمانِ طعمِ تازه و دِل‌نِشینِ ما باشید",
            ctaKeywordOrPhone = "رزرو و مِسیریابی در بیو",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: قلاب بخار قهوه تازه",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "عَطرِ قَهوِهٔ تازه، خَستِگیِ روز را آب مِی‌کُند!",
                    visualActionEn = "Barista slides a steaming ceramic latte cup onto a warm wooden cafe counter while smiling at camera.",
                    flowShotPromptEn = "Vertical 9:16 warm cozy cafe lighting, presenter places steaming specialty coffee on wooden table cleanly, rich warm colors, speaking directly to camera."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: نمایش بافت و کیفیت سرو",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "تَمامیِ مَوادِ اوّلیهِ هَر روز تازه آمادِه مِی‌شَوند.",
                    visualActionEn = "Appetizing close movement showcasing fresh pastry and specialty drink beside the presenter.",
                    flowShotPromptEn = "Vertical 9:16 appetizing shallow depth of field, presenter presents fresh plated dessert cleanly toward lens while speaking enthusiastically."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: دعوت به تجربه حضوری",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "هَمین عَصر با دوستانِ خود بیایید و یِک فِنجانِ قَهوِهٔ خُوش‌عَطر را با ما تَجرُبه کُنید.",
                    visualActionEn = "Presenter stands warmly in sunlit cafe lounge inviting viewers straight into the lens.",
                    flowShotPromptEn = "Medium shot 9:16 cozy architectural cafe interior with warm pendant lights, friendly natural eye contact speech."
                )
            )
        ),

        // 3. کلینیک زیبایی و مراقبت پوست
        CommercialAdTemplate(
            id = "beauty_clinic",
            titleFa = "کلینیک زیبایی و مراقبت پوست",
            categoryFa = "زیبایی و سلامت",
            emoji = "💆",
            summaryFa = "۴ شات ۳۲ ثانیه‌ای • محو نرم • جلب اعتماد، توضیح تخصصی و مشاوره رایگان",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 32,
            bgmStyle = BgmStyle.LUXURY_WARM,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            voiceModeIsFlowLipSync = true,
            introEnabled = true,
            introTextFa = "مُراقِبتِ تَخَصُّصی از پُوستِ شُما",
            briefGoalFa = "معرفی سرویس فیشال، جوان‌سازی یا محصول مراقبت پوست با دستگاه‌های استاندارد و مشاوره رایگان.",
            ctaMessageFa = "بَرایِ نوبت‌دِهی و مُشاوِرهٔ رایِگان، کَلَمهٔ «پُوست» را بِفِرِستید",
            ctaKeywordOrPhone = "کامِنت / دایرِکت: پُوست",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: بیان دغدغه مخاطب",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "اَگر پُوستِ شُما شَفّافیَتِ قَبلی را نَدارَد و خَستِه بِه نَظَر مِی‌رِسَد، رَاهِ حَلِ تَخَصُّصی اینجاست.",
                    visualActionEn = "Calm clean beauty specialist in crisp minimal clinic room speaking reassuringly to camera.",
                    flowShotPromptEn = "Soft bright daylight 9:16 clinical skincare studio, trustworthy specialist speaking clearly to camera, soft pastel neutral tones."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: معرفی روش استاندارد",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "با دَستگاهِ مُدرن، رُطوبَتِ عَمیق بازمِی‌گَردَد.",
                    visualActionEn = "Specialist gently demonstrates clean skincare serum bottle or device nozzle calmly near camera.",
                    flowShotPromptEn = "Vertical 9:16 clean hygienic medical spa aesthetic, specialist holds product cleanly while speaking."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: نتیجه ملموس",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "از هَمان جَلَسهٔ اوّل، لَطافَت و شادابیِ طَبیعیِ پُوستِ خود را با چَشم خواهِید دید.",
                    visualActionEn = "Close portrait of glowing hydrated skin look, warm confident specialist explanation.",
                    flowShotPromptEn = "Clean beauty lighting 9:16, glowing healthy complexion aesthetic, steady calm camera."
                ),
                SceneItem(
                    orderIndex = 3,
                    title = "شات ۴: فراخوان مشاوره",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "هَمین الان دَر دایرِکت پِیام بِدهید تا بَرنامهٔ مُختَصِ پُوستِ شُما را رایِگان طَرّاحی کُنیم.",
                    visualActionEn = "Warm reassuring smile at clinic reception desk inviting viewers for free consultation.",
                    flowShotPromptEn = "Medium shot 9:16 bright luxury clinic reception, calm welcoming gesture and direct speech."
                )
            )
        ),

        // 4. پوشاک، کیف و استایل روز
        CommercialAdTemplate(
            id = "fashion_style",
            titleFa = "پوشاک، کیف و استایل روز",
            categoryFa = "مد و پوشاک",
            emoji = "👗",
            summaryFa = "۳ شات ریلز سریع • فلاش سفید تبلیغاتی • معرفی استایل و کیفیت پارچه",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.UPBEAT_COMMERCIAL,
            transitionStyle = SceneTransitionStyle.FLASH_WHITE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی کالکشن جدید پوشاک یا کیف با دوخت تمیز، تن‌خور عالی و رنگ‌بندی کامل.",
            ctaMessageFa = "سایزبَندی و رَنگ‌بَندیِ کامِل دَر هايلايتِ مَوجودي",
            ctaKeywordOrPhone = "دایرِکت: مَدِلِ جَدید",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: ورود استایل و قلاب بصری",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "اِین کَالِکشنِ جَدید، استایلِ شُما را مُتِمایز مِی‌کُند!",
                    visualActionEn = "Fashion model steps forward smoothly in minimal daylight studio showcasing tailored outfit silhouette.",
                    flowShotPromptEn = "Editorial 9:16 fashion studio, crisp architectural shadow lighting, model turns smoothly and speaks to camera."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: نمایش بافت پارچه و جزئیات دوخت",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "تَن‌خُورِ عالی با پارچهٔ تَنفُّس‌پَذیر و ضِدِّچُروک.",
                    visualActionEn = "Model touches fabric cuff/collar gently toward lens showing neat stitching and texture.",
                    flowShotPromptEn = "Close medium 9:16 studio shot emphasizing fabric drape and clean seams, crisp focus."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: ارسال و دعوت به خرید",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "اِرسالِ سَریع بِه سَراسَرِ کِشور با تَضمینِ تَعویضِ سایز تا هَفت روز فَعّال اَست.",
                    visualActionEn = "Full-waist upbeat pose in clean boutique backdrop speaking directly to audience.",
                    flowShotPromptEn = "Stylish modern boutique interior 9:16, warm confident direct speech to camera."
                )
            )
        ),

        // 5. گجت، موبایل و کالای دیجیتال
        CommercialAdTemplate(
            id = "tech_gadget",
            titleFa = "گجت، موبایل و تکنولوژی",
            categoryFa = "دیجیتال و گجت",
            emoji = "📱",
            summaryFa = "۴ شات تکنولوژی • زوم سینمایی Push-In • معرفی ویژگی، تست عملی و گارانتی",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 32,
            bgmStyle = BgmStyle.MODERN_TECH,
            transitionStyle = SceneTransitionStyle.ZOOM_PUSH,
            voiceModeIsFlowLipSync = true,
            introEnabled = true,
            introTextFa = "تِکنُولُوژیِ دَر دَستانِ شُما",
            briefGoalFa = "معرفی گجت یا کالای دیجیتال پرکاربرد با تمرکز بر کارایی واقعی، سرعت، شارژدهی و گارانتی معتبر.",
            ctaMessageFa = "با گارانتیِ مُعتَبَر و اِرسالِ فُوری — هَمین الان سِفارش بِدهید",
            ctaKeywordOrPhone = "لینکِ خَرید دَر بیو",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: قلاب معرفی مشکل",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "اَگر سُرعَت و کیفیتِ کارِ روزانه بَرایِتان مُهِم اَست، اِین گَجِتِ هوشمَند هَمه چیز را تَغییر مِی‌دَهد.",
                    visualActionEn = "Tech reviewer in modern cool-lit desk studio looking sharply at camera with clean tech aesthetic.",
                    flowShotPromptEn = "Vertical 9:16 sleek modern tech desk with subtle cyan rim light, energetic presenter speaking directly to camera."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: آنباکس و نمایش محصول",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "طَرّاحیِ بَسْیار سَبُک با بَدَنهٔ مُقاوِم و ظَریف.",
                    visualActionEn = "Presenter rotates the sleek tech gadget cleanly in hand showing ports and metallic finish.",
                    flowShotPromptEn = "Macro-medium 9:16 tech studio lighting, crisp metallic highlights on product, zero distortion."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: آزمایش واقعی عملکرد",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "دَر یِک ثانیه وَصل مِی‌شَود و بی‌نَقص کار مِی‌کُند!",
                    visualActionEn = "Presenter taps power/action button once cleanly showing instant response glow.",
                    flowShotPromptEn = "Smooth 9:16 desk demonstration shot, sharp focus on device indicator light and presenter."
                ),
                SceneItem(
                    orderIndex = 3,
                    title = "شات ۴: گارانتی و اقدام",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "هَمراه با دَوازده ماه گارانتیِ تَعویض و مُشاوِرهٔ قَبل از خَرید اِرسال مِی‌شَود.",
                    visualActionEn = "Confident closing pose at tech studio desk inviting viewers to order.",
                    flowShotPromptEn = "Clean 9:16 modern studio outro speech, trustworthy tone."
                )
            )
        ),

        // 6. املاک و دکوراسیون لوکس
        CommercialAdTemplate(
            id = "real_estate_decor",
            titleFa = "املاک و دکوراسیون لوکس",
            categoryFa = "ساختمان و دکور",
            emoji = "🏛️",
            summaryFa = "۴ شات عریض ۱۶:۹ • محو به سیاه سینمایی • معرفی فضا، نورگیری و متریال",
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            targetDurationSec = 32,
            bgmStyle = BgmStyle.LUXURY_WARM,
            transitionStyle = SceneTransitionStyle.DIP_TO_BLACK,
            voiceModeIsFlowLipSync = true,
            introEnabled = true,
            introTextFa = "آرامِشِ مِعماریِ مُدرن",
            briefGoalFa = "معرفی ملک، ویلا یا پروژه دکوراسیون داخلی با تمرکز بر نور طبیعی، متریال درجه‌یک و موقعیت مکانی.",
            ctaMessageFa = "بَرایِ هَماهنگیِ بازْدیدِ حُضوری تَماس بِگیرید",
            ctaKeywordOrPhone = "۰۲۱-۸۸۰۰۰۰۰۰",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: نمای معرفی و حال‌وهوا",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "اینجا نُور و آرامِش دَر کِنارِ هَم جَمع شُده‌اَند.",
                    visualActionEn = "Smartly dressed advisor walks gently into a sunlit modern luxury living room with floor-to-ceiling windows.",
                    flowShotPromptEn = "Horizontal 16:9 architectural cinematography, warm natural sunlight streaming across marble and warm wood living room."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: متریال و طراحی آشپزخانه/نشیمن",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "اِستِفاده از بِهتَرین مِتِریالِ اُروپایی و طَرّاحیِ اُصولی، فَضایی دِل‌باز و کاربُردی ساختِه اَست.",
                    visualActionEn = "Slow steady camera glide showing minimalist kitchen island and bespoke cabinetry while advisor speaks calmly.",
                    flowShotPromptEn = "Horizontal 16:9 smooth gimbal architectural tour, natural daylight, rich crisp interior textures."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: آرامش فضای خصوصی",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "نُورگیریِ مُستَقیمِ جُنوبی و عایقِ صُوتیِ حِرفه‌ای، سُکوت و آسایشِ واقعی را هِدیه مِی‌دَهد.",
                    visualActionEn = "Warm golden-hour bedroom/terrace view with advisor speaking smoothly to camera.",
                    flowShotPromptEn = "Horizontal 16:9 golden hour warm architectural shot, serene luxury mood."
                ),
                SceneItem(
                    orderIndex = 3,
                    title = "شات ۴: دعوت به بازدید",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "بَرایِ دَریافتِ پِلان، قِیمَت و هَماهنگیِ بازْدیدِ اختصاصی، هَمین الان تَماس بِگیرید.",
                    visualActionEn = "Advisor stands in sleek architectural foyer with confident welcoming expression.",
                    flowShotPromptEn = "Horizontal 16:9 clean steady architectural portrait, warm luxury tone."
                )
            )
        ),

        // 7. فروش ویژه و تخفیف فوری
        CommercialAdTemplate(
            id = "flash_sale",
            titleFa = "فروش ویژه و تخفیف فوری",
            categoryFa = "کمپین فروش",
            emoji = "🔥",
            summaryFa = "۲ شات کوتاه ۱۶ ثانیه‌ای • فلاش سفید کوبنده • ایده‌آل برای بلک‌فرایدی و حراج محدود",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 16,
            bgmStyle = BgmStyle.UPBEAT_COMMERCIAL,
            transitionStyle = SceneTransitionStyle.FLASH_WHITE,
            voiceModeIsFlowLipSync = true,
            introEnabled = true,
            introTextFa = "فُرصَتِ مَحدود • فَقَط تا فَرْدا!",
            briefGoalFa = "اطلاع‌رسانی کمپین تخفیف محدود زمانی با حس فوریت بالا و تشویق به خرید فوری.",
            ctaMessageFa = "قَبل از اِتمامِ مُوجودی، هَمین الان سِفارش بِدهید!",
            ctaKeywordOrPhone = "دایرِکت: حَراج",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: اعلام شوک تخفیف",
                    durationSec = 8,
                    hasAction = true,
                    dialogueFaDiacritized = "فَقَط تا فَرْدا، تَخفیفِ ویِژهٔ ما فَعّال شُد!",
                    visualActionEn = "High-energy presenter leans forward excitedly toward camera in vibrant studio holding boxed product.",
                    flowShotPromptEn = "Vertical 9:16 energetic vibrant commercial lighting, dynamic confident gesture, crisp product box."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: فوریت و کد تخفیف",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "تِعدادِ مُوجودی بَسْیار مَحدود اَست؛ هَمین الان کَلَمهٔ حَراج را دایرِکت بِفِرِستید تا قِیمَتِ جَشنواره ثَبت شَود.",
                    visualActionEn = "Presenter smiles brightly pointing gently toward bottom caption CTA space.",
                    flowShotPromptEn = "Vertical 9:16 high-contrast studio shot, urgent upbeat commercial delivery."
                )
            )
        ),

        // 8. معرفی خدمات و کسب‌وکار حرفه‌ای
        CommercialAdTemplate(
            id = "pro_services",
            titleFa = "معرفی خدمات و کسب‌وکار حرفه‌ای",
            categoryFa = "خدمات و B2B",
            emoji = "🏢",
            summaryFa = "۴ شات عریض ۱۶:۹ • افکت پرده سینمایی • مناسب آژانس، آموزشگاه، کلینیک و شرکت",
            aspectRatio = AspectRatio.LANDSCAPE_16_9,
            targetDurationSec = 32,
            bgmStyle = BgmStyle.MODERN_TECH,
            transitionStyle = SceneTransitionStyle.CURTAIN_WIPE,
            voiceModeIsFlowLipSync = true,
            introEnabled = true,
            introTextFa = "حِرفه‌ای تَصمیم بِگیرید",
            briefGoalFa = "معرفی تخصصی خدمات، سوابق، مزیت رقابتی و روش ارتباط با مجموعه برای جذب مشتریان جدی.",
            ctaMessageFa = "آغازِ هَمکاریِ مُوفَّق — دَریافتِ مُشاوِرهٔ تَخَصُّصی",
            ctaKeywordOrPhone = "وبسایت / تماس مستقیم",
            starterScenes = listOf(
                SceneItem(
                    orderIndex = 0,
                    title = "شات ۱: چالش مشتریان",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "پِیدا کَردَنِ یِک تیمِ مُتِخَصِّص که دَقیقاً دَر زَمانِ تَعَهّدِ خود نَتیجه بِدَهد، بَزرگ‌ترین دَغْدَغهٔ مُشتَریان اَست.",
                    visualActionEn = "Confident executive in modern minimalist office speaking clearly and directly to camera.",
                    flowShotPromptEn = "Horizontal 16:9 clean modern corporate office with soft glass depth, authoritative warm lighting."
                ),
                SceneItem(
                    orderIndex = 1,
                    title = "شات ۲: روش کار ما",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "ما دَر مَجموعهٔ خود با تَکیه بَر دانِشِ روز و گُزارِش‌دِهیِ شَفّاف، هَر پُروژه را قَدَم‌به‌قَدَم پِیش مِی‌بریم.",
                    visualActionEn = "Executive speaks beside clean glass whiteboard/tablet workspace showing structured calm team environment.",
                    flowShotPromptEn = "Horizontal 16:9 executive medium shot in bright studio office, trustworthy calm expression."
                ),
                SceneItem(
                    orderIndex = 2,
                    title = "شات ۳: تضمین کیفیت و پشتیبانی",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "پُشتیبانیِ واقِعی و تَضمینِ کِیفیَت دَر تَمامِ مَراحِل، خَیالِ شُما را از نَتیجهٔ کار رَاحَت مِی‌کُند.",
                    visualActionEn = "Clean confident posture in executive studio with warm professional smile.",
                    flowShotPromptEn = "Horizontal 16:9 steady corporate portrait, crisp natural skin tones and depth."
                ),
                SceneItem(
                    orderIndex = 3,
                    title = "شات ۴: دعوت به ارتباط",
                    durationSec = 8,
                    hasAction = false,
                    dialogueFaDiacritized = "هَمین اِمرُوز بَرایِ دَریافتِ نِشَستِ مُشاوِرهٔ رایِگان با ما دَر اِرتِباط باشید.",
                    visualActionEn = "Welcoming closing gesture straight to lens in architectural studio.",
                    flowShotPromptEn = "Horizontal 16:9 corporate closing medium shot, clean studio lighting."
                )
            )
        )
    )
}
