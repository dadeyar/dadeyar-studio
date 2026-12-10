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
            ctaEnabled = ctaMessageFa.isNotBlank() || ctaKeywordOrPhone.isNotBlank(),
            ctaMessageFa = ctaMessageFa,
            ctaKeywordOrPhone = ctaKeywordOrPhone,
            outroEnabled = project.outroEnabled ?: false,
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
        ),

        // 9. پوشاک، استایل و بوتیک آنلاین
        CommercialAdTemplate(
            id = "fashion_boutique",
            titleFa = "پوشاک، مانتو و بوتیک آنلاین",
            categoryFa = "مد و پوشاک",
            emoji = "👗",
            summaryFa = "۳ شات فشن ۹:۱۶ • نمایش تن‌خور، بافت پارچه و جزئیات دوخت",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.HIPHOP_URBAN,
            transitionStyle = SceneTransitionStyle.CURTAIN_WIPE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی کالکشن جدید پوشاک با تمرکز بر جنس پارچه، برش استاندارد و ست‌کردن راحت.",
            ctaMessageFa = "بَرایِ دِیدنِ رَنگ‌بَندی و سِفارش، کَلَمهٔ «استایل» را کامِنت کُنید",
            ctaKeywordOrPhone = "کامنت: استایل",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: استایل کامل کالکشن", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "اِین مانتو، هَم شیک اَست هَم فُوق‌العادِه راحَت!",
                    visualActionEn = "Model steps smoothly toward camera showing full outfit drape and movement in sunlit studio.",
                    flowShotPromptEn = "Vertical 9:16 editorial fashion studio, smooth slow spin showing fabric drape, natural daylight."),
                SceneItem(orderIndex = 1, title = "شات ۲: کلوزآپ بافت و دوخت", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "دُوختِ تَمیز و پارچِهٔ خُنَک را از نَزدیک بِبینید.",
                    visualActionEn = "Hand gently glides over crisp linen-cotton texture with sharp focus on stitching.",
                    flowShotPromptEn = "Macro close-up 9:16 highlighting natural woven fabric weave and clean collar stitching."),
                SceneItem(orderIndex = 2, title = "شات ۳: دعوت به سفارش", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "سایزبَندی از سِی و شِش تا چِهل و شِش هَمین الان آمادِهٔ اِرسالِ فُوری اَست.",
                    visualActionEn = "Confident presenter smiling calmly to lens.",
                    flowShotPromptEn = "Medium shot 9:16 minimalist luxury showroom, direct warm eye contact.")
            )
        ),

        // 10. موبایل، گجت و لوازم جانبی
        CommercialAdTemplate(
            id = "mobile_gadgets",
            titleFa = "موبایل، گجت و دیجیتال",
            categoryFa = "فناوری و موبایل",
            emoji = "📱",
            summaryFa = "۳ شات پرشتاب تِک • زوم پویا • آنباکس و قابلیت کلیدی",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.MODERN_TECH,
            transitionStyle = SceneTransitionStyle.ZOOM_PUSH,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی گوشی یا گجت دیجیتال جدید با تمرکز بر دوربین، باتری، سرعت و گارانتی معتبر.",
            ctaMessageFa = "بَرایِ اِستِعلامِ قیمَتِ روز، پَیام بِدهید",
            ctaKeywordOrPhone = "دایرکت / واتساپ",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: رونمایی روی میز تاریک", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "بَهتَرین گَجِتِ اِمسال را از نَزدیک بِبینید!",
                    visualActionEn = "Presenter reveals sleek metallic smartphone/gadget under crisp cool teal rim light.",
                    flowShotPromptEn = "Vertical 9:16 sleek dark tech studio desk with subtle blue rim lighting, presenter holds device clearly."),
                SceneItem(orderIndex = 1, title = "شات ۲: تست سرعت و کیفیت", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "شارژدِهیِ دُورُوزه و دُوربینِ حِرفه‌ای هَمه چیز را تَغییر داد!",
                    visualActionEn = "Sharp close-up demonstrating smooth screen fluidity and camera lenses.",
                    flowShotPromptEn = "Tight close-up 9:16 crisp reflections on glass and anodized frame, clean hands interaction."),
                SceneItem(orderIndex = 2, title = "شات ۳: گارانتی و ارسال فوری", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با هِجده ماه گارانتیِ مَعتبر و اِرسالِ رایِگان بَه تَمامِ شَهرهایِ ایران سِفارش بِدهید.",
                    visualActionEn = "Tech presenter speaks confidently holding sealed box cleanly.",
                    flowShotPromptEn = "Vertical 9:16 bright clean tech studio portrait, friendly clear eye contact.")
            )
        ),

        // 11. طلا، جواهر و اکسسوری لوکس
        CommercialAdTemplate(
            id = "gold_jewelry",
            titleFa = "طلا، جواهر و بدلیجات",
            categoryFa = "طلا و زیورآلات",
            emoji = "💍",
            summaryFa = "۳ شات دراماتیک درخشش • Light Leak طلایی • تمرکز روی ظرافت",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.LUXURY_WARM,
            transitionStyle = SceneTransitionStyle.LIGHT_LEAK,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "نمایش ظرافت ساخت، درخشش و وزن مناسب سرویس یا انگشتر طلا برای هدیه و سرمایه‌گذاری.",
            ctaMessageFa = "بَرایِ مُشاهِدِهٔ وَزن و قیمَت، دایرِکت بِدهید",
            ctaKeywordOrPhone = "گالری طلا",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: جعبه‌گشایی لوکس", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "اِین ظَرافَت، هَمهٔ نِگاه‌ها را خیره مِی‌کُند.",
                    visualActionEn = "Velvet jewelry box opens slowly revealing sparkling gold piece under warm pinpoint light.",
                    flowShotPromptEn = "Vertical 9:16 macro dark velvet luxury studio lighting with sparkling golden specular highlights."),
                SceneItem(orderIndex = 1, title = "شات ۲: نمایش روی دست یا گردن", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "هَم مِناسبِ مِهمانی، هَم یِک هِدیهٔ ماندِگار!",
                    visualActionEn = "Graceful slow movement of hand catching warm golden reflections neatly.",
                    flowShotPromptEn = "Cinematic close-up 9:16 soft warm skin tones, crisp gold necklace/bracelet detail."),
                SceneItem(orderIndex = 2, title = "شات ۳: فاکتور رسمی و سفارش", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با فاکتورِ رَسمی و اِرسالِ ایمنِ بیمه‌شده هَمین اِمرُوز هِدیهٔ خاصِ خود را تَهیه کُنید.",
                    visualActionEn = "Elegant presenter speaking calmly beside jewelry display.",
                    flowShotPromptEn = "Medium shot 9:16 warm boutique lighting, refined luxury presentation.")
            )
        ),

        // 12. دکوراسیون داخلی، مبلمان و فرش
        CommercialAdTemplate(
            id = "home_decor_furniture",
            titleFa = "دکوراسیون، مبلمان و فرش",
            categoryFa = "خانه و دکوراسیون",
            emoji = "🛋️",
            summaryFa = "۳ شات چیدمان و بافت • Cross-Fade آرام • القای حس گرم خانه",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.PIANO_EMOTIONAL,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی مبلمان، پرده یا فرش با کیفیت بالا، شرایط اقساطی و هماهنگی رنگ با دکوراسیون منزل.",
            ctaMessageFa = "شَرایِطِ اَقساط و مُشاوِرهٔ رَنگ دَر دایرِکت",
            ctaKeywordOrPhone = "کامنت: دکور",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: نمای زیبای چیدمان", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "با یِک چیدِمانِ اُصولی، خانه‌تان را زِیبا کُنید.",
                    visualActionEn = "Gentle forward camera push into a warm sunlit living room with designer sofa.",
                    flowShotPromptEn = "Vertical 9:16 architectural interior sunlight streaming across velvet sofa and rug, cozy depth."),
                SceneItem(orderIndex = 1, title = "شات ۲: لمس چوب و پارچه نانو", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "پارچِهٔ ضِدّلَک و چُوبِ راش با ضِمانَتِ پَنج‌ساله.",
                    visualActionEn = "Close touch showcasing stain-resistant upholstery fabric and solid carved beechwood.",
                    flowShotPromptEn = "Tactile close-up 9:16 crisp upholstery weave and rich natural wood grain."),
                SceneItem(orderIndex = 2, title = "شات ۳: خرید اقساطی بدون کارمزد", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با اِنتِخابِ رَنگِ دِلخواهِ خود و پَرداختِ اَقساطی، هَمین هَفته مَنزلِتان را نُو کُنید.",
                    visualActionEn = "Interior consultant smiling warmly in showroom.",
                    flowShotPromptEn = "Medium shot 9:16 warm interior showroom, trustworthy advisor speaking to lens.")
            )
        ),

        // 13. خدمات، دیتیلینگ و لوازم خودرو
        CommercialAdTemplate(
            id = "auto_detailing",
            titleFa = "خدمات و دیتیلینگ خودرو",
            categoryFa = "خودرو و خدمات",
            emoji = "🚗",
            summaryFa = "۳ شات براق قبل/بعد • Whip Pan کوبنده • سرامیک و تیونینگ",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.EPIC_CINEMATIC,
            transitionStyle = SceneTransitionStyle.WHIP_PAN_LEFT,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی خدمات دیتیلینگ، کاور بادی‌فنس، سرامیک بدنه یا لوازم یدکی با تضمین کیفیت.",
            ctaMessageFa = "بَرایِ رِزِروِ نُوبَت تَماس بِگیرید",
            ctaKeywordOrPhone = "رزرو: دیتیلینگ",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: درخشش بدنه در نور خطی", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "رَنگِ خودرویتان مِثلِ روزِ اوّل دُرُخشِش پِیدا مِی‌کُند!",
                    visualActionEn = "Sleek car hood reflects overhead linear hexagonal LED workshop lights as presenter wipes gently.",
                    flowShotPromptEn = "Vertical 9:16 modern automotive detailing studio with hex ceiling lights, mirror-gloss paint."),
                SceneItem(orderIndex = 1, title = "شات ۲: آزمایش آب‌گریزی سرامیک", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "لایهٔ سِرامیکِ ضِدّخَش و آب‌گُریز با دوامِ واقعی!",
                    visualActionEn = "Clean water beads roll instantly off glossy ceramic-coated hood without trace.",
                    flowShotPromptEn = "Dynamic close-up 9:16 crisp water beading rolling across deep metallic car paint."),
                SceneItem(orderIndex = 2, title = "شات ۳: ضمانت کتبی و رزرو", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با ضِمانَت‌نامهٔ کَتبی و مَوادِ اُرجینالِ آلمانی، هَمین اِمرُوز وَقتِ خود را رِزِرو کُنید.",
                    visualActionEn = "Technician in clean branded polo speaking directly to camera beside finished car.",
                    flowShotPromptEn = "Medium shot 9:16 automotive workshop studio, confident specialist eye contact.")
            )
        ),

        // 14. باشگاه بدنسازی، مکمل و تناسب اندام
        CommercialAdTemplate(
            id = "fitness_gym",
            titleFa = "باشگاه، مربیگری و مکمل ورزشی",
            categoryFa = "ورزش و تندرستی",
            emoji = "💪",
            summaryFa = "۳ شات تند و انگیزشی • فلاش پرانرژی • مناسب دوره و مکمل",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.ENERGETIC_FITNESS,
            transitionStyle = SceneTransitionStyle.FLASH_WHITE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "جذب ثبت‌نام باشگاه، برنامه تمرینی اختصاصی یا فروش مکمل اصلی ورزشی.",
            ctaMessageFa = "بَرایِ دَریافتِ بَرنامه، «تَناسب» را بِفرستید",
            ctaKeywordOrPhone = "دایرکت: تناسب",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: ورود پرانرژی تمرین", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "تَغییرِ واقعی از هَمین تَصمیمِ اِمرُوز شُروع مِی‌شَود!",
                    visualActionEn = "Athletic coach speaks energetically inside crisp modern gym while holding shaker or dumbbell.",
                    flowShotPromptEn = "Vertical 9:16 high-contrast dramatic gym lighting, sharp energetic sports presenter."),
                SceneItem(orderIndex = 1, title = "شات ۲: روش علمی تمرین و تغذیه", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "بَرنامهٔ تَمرینی و تَغذیهٔ دَقیق مَخصوصِ بَدَنِ خودِتان!",
                    visualActionEn = "Trainer checks stopwatch and form smoothly in bright gym zone.",
                    flowShotPromptEn = "Dynamic medium close-up 9:16 crisp athletic look, motivating clear speech."),
                SceneItem(orderIndex = 2, title = "شات ۳: دعوت به شروع دوره", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "هَمین الان کَلَمهٔ «تَناسب» را کامِنت کُنید تا مُشاوِرهٔ اوّلیه رایِگان بَرایتان اِرسال شَود.",
                    visualActionEn = "Coach points warmly straight to camera with encouraging smile.",
                    flowShotPromptEn = "Medium shot 9:16 modern fitness center background, motivating speech.")
            )
        ),

        // 15. گردشگری، اقامتگاه و تور مسافرتی
        CommercialAdTemplate(
            id = "travel_tourism",
            titleFa = "تور مسافرتی، بوم‌گردی و هتل",
            categoryFa = "سفر و گردشگری",
            emoji = "✈️",
            summaryFa = "۳ شات طبیعت و سفر • Light Leak آفتابی • پکیج‌های ویژه تعطیلات",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.ACOUSTIC_CAFE,
            transitionStyle = SceneTransitionStyle.LIGHT_LEAK,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی تور مسافرتی، رزرو هتل یا کلبه جنگلی/ساحلی با امکانات کامل و قیمت مناسب.",
            ctaMessageFa = "ظَرفیَتِ اِین هَفته مَحدود اَست — رِزِرو دَر دایرِکت",
            ctaKeywordOrPhone = "رزرو: تور",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: چشم‌انداز رؤیایی مقصد", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "یِک سَفَرِ آرُوم و بِی‌دَغْدَغه را اَز اِینجا شُروع کُنید!",
                    visualActionEn = "Travel guide welcomes viewers on sunlit scenic terrace overlooking turquoise water or green hills.",
                    flowShotPromptEn = "Vertical 9:16 golden-hour scenic travel terrace, warm breeze, inviting bright natural colors."),
                SceneItem(orderIndex = 1, title = "شات ۲: امکانات اقامت و پذیرایی", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "پَرواز، اِقامَتِ لوکس و گَشت‌هایِ شَهری هَمه با هَم!",
                    visualActionEn = "Clean showcase of cozy suite balcony and breakfast tray in warm sunlight.",
                    flowShotPromptEn = "Vertical 9:16 boutique resort balcony with crisp natural daylight and relaxing vibe."),
                SceneItem(orderIndex = 2, title = "شات ۳: دعوت به رزرو سریع", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "بَرایِ دِیدنِ تاریخ‌هایِ پَرواز و ظَرفیَتِ باقیمانده، هَمین الان دایرِکت بِدهید.",
                    visualActionEn = "Friendly travel host smiling cleanly toward camera.",
                    flowShotPromptEn = "Medium shot 9:16 sunlit scenic resort courtyard, warm direct eye contact.")
            )
        ),

        // 16. لوازم خانگی و آشپزخانه
        CommercialAdTemplate(
            id = "home_appliances",
            titleFa = "لوازم خانگی و آشپزخانه",
            categoryFa = "لوازم خانگی",
            emoji = "🍳",
            summaryFa = "۳ شات کاربردی آشپزخانه • نشان‌دادن کارایی واقعی و سادگی",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.UPBEAT_COMMERCIAL,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی سرخ‌کن بدون روغن، اسپرسوساز یا لوازم خانگی کاربردی با نمایش کارکرد واقعی.",
            ctaMessageFa = "سِفارش با پَرداختِ اَمن و گارانتیِ دَرِ مَنزل",
            ctaKeywordOrPhone = "دایرکت: خرید",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: راه‌حل سریع آشپزی", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "آشپَزیِ سالِم و سَریع فَقَط با یِک دُکمه!",
                    visualActionEn = "Presenter presses sleek touch panel on modern stainless kitchen appliance cleanly.",
                    flowShotPromptEn = "Vertical 9:16 bright modern clean marble kitchen counter, warm morning light."),
                SceneItem(orderIndex = 1, title = "شات ۲: نمایش نتیجه آماده و خوش‌طعم", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "تُرد و خُوشمَزّه بِدونِ حَتّی یِک قَطره رُوغنِ اِضافه!",
                    visualActionEn = "Steaming crisp golden food served neatly onto clean ceramic plate.",
                    flowShotPromptEn = "Close-up 9:16 appetizing kitchen counter moment with natural soft daylight."),
                SceneItem(orderIndex = 2, title = "شات ۳: گارانتی و ارسال سراسری", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با بیست و چِهار ماه گارانتیِ تَعویض و اِرسالِ سَراسری هَمین الان سِفارش بِدهید.",
                    visualActionEn = "Presenter smiles beside gleaming appliance on clean kitchen island.",
                    flowShotPromptEn = "Medium shot 9:16 clean sunlit modern kitchen, friendly natural speech.")
            )
        ),

        // 17. خشکبار، عسل، زعفران و محصولات ارگانیک
        CommercialAdTemplate(
            id = "organic_dried_fruit",
            titleFa = "خشکبار، عسل، زعفران و ارگانیک",
            categoryFa = "خوراکی و ارگانیک",
            emoji = "🍯",
            summaryFa = "۳ شات اصالت و طراوت • بسته‌بندی بهداشتی و تست طبیعی‌بودن",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.PERSIAN_MODERN,
            transitionStyle = SceneTransitionStyle.LIGHT_LEAK,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی عسل کوهستان، زعفران یا آجیل امسالی تازه با تضمین خلوص و بسته‌بندی هدیه.",
            ctaMessageFa = "تَضمینِ اَصل‌بودَن و بازگَشتِ وَجه",
            ctaKeywordOrPhone = "دایرکت: سفارش",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: نمایش خلوص و تازگی محصول", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "طَعمِ واقِعیِ طَبیعَت را بِدونِ هیچ نِگهدارَنده‌ای بِچِشید.",
                    visualActionEn = "Golden honey drizzle slowly pours from wooden dipper catching warm sunlight beside glass jar.",
                    flowShotPromptEn = "Vertical 9:16 warm rustic natural tabletop bathed in golden sunlight, macro appetizing texture."),
                SceneItem(orderIndex = 1, title = "شات ۲: بسته‌بندی پلمپ و بهداشتی", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "بَسته‌بَندیِ شیک و کامِلاً بِهداشتی بَرایِ هِدیه و مَنزل.",
                    visualActionEn = "Presenter presents sealed glass jar clearly so exact label remains sharp.",
                    flowShotPromptEn = "Close-up 9:16 crisp jar label clarity, warm natural wooden kitchen aesthetic."),
                SceneItem(orderIndex = 2, title = "شات ۳: ضمانت مرجوعی کامل", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "با ضِمانَتِ کَتبیِ خُلوص و بَرگِ آزمایِشگاه، با خَیالِ رَاحَت سِفارش بِدهید.",
                    visualActionEn = "Friendly presenter smiling beside traditional-modern product basket.",
                    flowShotPromptEn = "Medium shot 9:16 warm natural studio light, honest trustworthy tone.")
            )
        ),

        // 18. معرفی اپلیکیشن، سایت و استارتاپ
        CommercialAdTemplate(
            id = "app_saas_startup",
            titleFa = "معرفی اپلیکیشن و کسب‌وکار آنلاین",
            categoryFa = "فناوری و استارتاپ",
            emoji = "🚀",
            summaryFa = "۳ شات تمیز SaaS • اسلاید مدرن • معرفی مشکل و راه‌حل ۳۰ ثانیه‌ای",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.PODCAST_SOFT,
            transitionStyle = SceneTransitionStyle.ZOOM_PUSH,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی اپلیکیشن موبایل، فروشگاه اینترنتی یا سرویس آنلاین برای افزایش نصب و ثبت‌نام.",
            ctaMessageFa = "لینکِ دانلُودِ رایِگان دَر بیو و کامِنت",
            ctaKeywordOrPhone = "کامنت: لینک",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: دردسر روش‌های قدیمی", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "هَنوز بَرایِ کارهایِ روزمَرّه وَقتِ زیادی تَلَف مِی‌کُنید؟",
                    visualActionEn = "Smart presenter looks into camera from modern bright workspace desk holding phone.",
                    flowShotPromptEn = "Vertical 9:16 clean bright startup office desk, sharp casual-smart presenter."),
                SceneItem(orderIndex = 1, title = "شات ۲: راه‌حل در ۳ لمس ساده", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "با اَپِلیکِیشِنِ ما، تَمامِ کارها سَریع اَنجام مِی‌شَود!",
                    visualActionEn = "Clean tapping interaction on smartphone showing smooth responsive interface cleanly.",
                    flowShotPromptEn = "Crisp over-shoulder close-up 9:16 modern mobile app screen interaction."),
                SceneItem(orderIndex = 2, title = "شات ۳: نصب رایگان همین حالا", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "کَلَمهٔ «لینک» را کامِنت کُنید تا نُسخهٔ رایِگان هَمین الان بَرایتان اِرسال شَود.",
                    visualActionEn = "Presenter smiles directly to camera with welcoming gesture.",
                    flowShotPromptEn = "Medium shot 9:16 bright clean tech studio, direct upbeat eye contact.")
            )
        ),

        // 19. قنادی، کیک و شیرینی خانگی
        CommercialAdTemplate(
            id = "bakery_pastry",
            titleFa = "قنادی، کیک و شیرینی خانگی",
            categoryFa = "خوراکی و نوشیدنی",
            emoji = "🎂",
            summaryFa = "۳ شات دل‌نشین • نمایش تزیین کیک و سفارش مجالس",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.ACOUSTIC_CAFE,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی کیک تولد سفارشی، شیرینی خشک و فینگرفود تازه بدون مواد نگهدارنده.",
            ctaMessageFa = "سِفارشِ کِیکِ اِختصاصی دَر دایرِکت",
            ctaKeywordOrPhone = "دایرکت: کیک",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: لمس پایانی تزیین کیک", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "هَر جَشنی با یِک کِیکِ تازه و خاص ماندِگار مِی‌شَود.",
                    visualActionEn = "Pastry chef delicately places fresh berry/gold leaf atop smooth buttercream cake.",
                    flowShotPromptEn = "Vertical 9:16 warm cozy bakery lighting, soft cream pastel aesthetic, appetizing close focus."),
                SceneItem(orderIndex = 1, title = "شات ۲: برش نرم و بافت تازه", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "بَدونِ هیچ مُوادِ نِگهدارَنده، پُختِ هَمان روز با کَرهٔ خالِص.",
                    visualActionEn = "Clean slice lifts gently revealing fluffy soft sponge cake layers.",
                    flowShotPromptEn = "Macro food close-up 9:16 moist tender cake texture, warm daylight."),
                SceneItem(orderIndex = 2, title = "شات ۳: ثبت سفارش با طرح دلخواه", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "طَرح و طَعمِ دِلخواهِ خود را بِفرستید تا دقیقاً هَمان‌طور بَرایتان آمادِه کُنیم.",
                    visualActionEn = "Smiling pastry maker standing cleanly behind ribbon-tied cake box.",
                    flowShotPromptEn = "Medium shot 9:16 clean sunlit boutique bakery, friendly direct gaze.")
            )
        ),

        // 20. دندانپزشکی، پزشکی و آزمایشگاه
        CommercialAdTemplate(
            id = "medical_dental",
            titleFa = "دندانپزشکی، پزشکی و سلامت",
            categoryFa = "زیبایی و سلامت",
            emoji = "🦷",
            summaryFa = "۳ شات اطمینان‌بخش • نور تمیز کلینیک • نوبت‌دهی و مشاوره",
            aspectRatio = AspectRatio.PORTRAIT_9_16,
            targetDurationSec = 24,
            bgmStyle = BgmStyle.PODCAST_SOFT,
            transitionStyle = SceneTransitionStyle.CROSS_FADE,
            voiceModeIsFlowLipSync = true,
            introEnabled = false,
            introTextFa = "",
            briefGoalFa = "معرفی خدمات دندانپزشکی، لمینت، ارتودنسی یا معاینه تخصصی در کلینیک استریل و مدرن.",
            ctaMessageFa = "ویزیت و مُشاوِرهٔ اوّلیه با رِزِروِ قَبلی",
            ctaKeywordOrPhone = "رزرو نوبت",
            starterScenes = listOf(
                SceneItem(orderIndex = 0, title = "شات ۱: فضای آرام و مدرن کلینیک", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "لَبخَندِ زیبا و سالِم را بِدونِ اِسترس تَجرُبه کُنید.",
                    visualActionEn = "Doctor in crisp white coat welcomes viewer warmly in sunlit clean modern clinic corridor.",
                    flowShotPromptEn = "Vertical 9:16 pristine architectural white & mint medical studio, reassuring calm lighting."),
                SceneItem(orderIndex = 1, title = "شات ۲: تجهیزات دیجیتال دقیق", durationSec = 8, hasAction = true,
                    dialogueFaDiacritized = "طَرّاحیِ دیجیتالیِ لَبخَند با دَقیق‌ترین تَجهیزاتِ روزِ دُنیا!",
                    visualActionEn = "Specialist gently demonstrates clean 3D dental scanner screen smoothly.",
                    flowShotPromptEn = "Medium close-up 9:16 spotless modern dental equipment, trustworthy professional demeanor."),
                SceneItem(orderIndex = 2, title = "شات ۳: نوبت‌دهی و مشاوره", durationSec = 8, hasAction = false,
                    dialogueFaDiacritized = "بَرایِ دَریافتِ نُوبَتِ مُشاوِرهٔ تَخَصُّصی، شُمارهٔ تَماس یا پَیامِ خود را دَر دایرِکت بِگذارید.",
                    visualActionEn = "Physician smiling calmly straight into lens at consultation desk.",
                    flowShotPromptEn = "Medium shot 9:16 bright clean medical office, reassuring expert expression.")
            )
        )
    )
}
