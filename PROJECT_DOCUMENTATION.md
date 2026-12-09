# مستندات فنی جامع پروژه «داده‌یار استادیو» (`Dadeyar Studio`)

> **هدف این فایل:** مرجع زنده، شماره‌گذاری‌شده و ماژولار برای ایجنت‌های برنامه‌نویسی و نگهداری سیستم. برای صرفه‌جویی در توکن، از فهرست شماره `[0]` بخش مرتبط را پیدا کرده و فقط همان محدوده را بخوانید.

---

## [0] فهرست هوشمند سرفصل‌ها و نقشه فایل‌ها

| شناسه بخش | موضوع سرفصل | وضعیت |
|---|---|---|
| `[1]` | معماری کلان، دستگاه هدف (`Xiaomi Pad 7`) و پشته فنی | فعال (فاز ۱) |
| `[2]` | سیستم لایسنس امنیتی آفلاین و اپلیکیشن `Dadeyar Authenticator` | تکمیل‌شده (فاز ۱) |
| `[3]` | هسته `Dadeyar Studio`، مدل‌های داده، تنظیمات API و موتورهای صوتی (`Edge-TTS` / `Gemini Audio` / `ElevenLabs`) | به‌روزرسانی‌شده (`v2.0.0`) |
| `[4]` | استودیوهای مستقل (STT گیت‌وی ۴۵ثانیه‌ای، خزانه صدا و ElevenLabs، Auto-Dub، کاراکتر، محیط ML Kit، محصول) | به‌روزرسانی‌شده (`v2.0.0`) |
| `[5]` | استودیوی یکپارچه «استودیو» (تبلیغات + موشن‌گرافیک، ۶ سبک Ken Burns، قالب‌های ۵۶گانه ۱۰مگابیت و Media3) | به‌روزرسانی‌شده (`v2.0.0`) |
| `[6]` | استودیوی موشن‌گرافیک (۵۶ قالب + ۱۲ تم متنوع + ترنزیشن + تقویم شمسی + اینستاگرام) | تکمیل‌شده (فاز ۴) |
| `[7]` | قوانین طلایی Google Flow و محدودیت‌های شناخته‌شده | فعال |
| `[8]` | راهنمای بیلد، اجرای تست‌ها و بروزرسانی `graphify` | فعال |
| `[9]` | تاریخچه تغییرات (`Changelog`) | فعال |

---

## [1] معماری کلان، دستگاه هدف و پشته فنی

- **مسیر پروژه اصلی:** `C:\Users\Ehsan\Desktop\video-generator` (`com.dadeyar.studio`)
- **مسیر اپلیکیشن احراز هویت:** `C:\Users\Ehsan\Desktop\dadeyar-authenticator\android` (`com.dadeyar.authenticator`)
- **دستگاه هدف پیش‌فرض:** تبلت **Xiaomi Pad 7** (`8 GB RAM / 256 GB`، `Snapdragon 7+ Gen 3`، Android 15)؛ رابط کاربری ریسپانسیو با پشتیبانی خودکار از تبلت‌ها (`NavigationRail` در عرض `>= 600dp`) و گوشی‌ها/حالت `Split-Screen` (`NavigationBar` در عرض `< 600dp`).
- **پشته فنی:**
  - Kotlin `2.0.21`، Jetpack Compose (`BOM 2024.10.01`)، Material 3، کاملاً RTL فارسی با فونت `Vazirmatn`
  - Android Gradle Plugin `8.7.2`، `compileSdk = 35`، `targetSdk = 35`، `minSdk = 28`
  - شبکه و سریال‌سازی: `OkHttp 4.12.0`، `kotlinx-serialization-json 1.7.3`، `coroutines 1.9.0`
  - ابزارهای بیلد روی درایو `F:` (`F:\AndroidToolchain`) برای حفظ فضای درایو `C:`

---

## [2] سیستم لایسنس امنیتی آفلاین و اپلیکیشن `Dadeyar Authenticator`

### [2.1] پروتکل رمزنگاری مشترک (`LicenseCrypto`)
فایل‌های هم‌الگوریتم در هر دو پروژه:
- `C:\Users\Ehsan\Desktop\dadeyar-authenticator\android\app\src\main\java\com\dadeyar\authenticator\security\LicenseCrypto.kt`
- `C:\Users\Ehsan\Desktop\video-generator\app\src\main\java\com\dadeyar\studio\security\LicenseCrypto.kt`

**جزئیات فنی پروتکل:**
- **پنجره زمانی (`WINDOW_SECONDS`):** `300L` ثانیه (۵ دقیقه).
- **کدهای مدت اعتبار (`LicenseDuration`):**
  - `1` ← `ONE_MONTH` (۳۰ روز)
  - `2` ← `THREE_MONTHS` (۹۰ روز)
  - `3` ← `ONE_YEAR` (۳۶۵ روز)
  - `4` ← `LIFETIME` (دائمی)
- **قالب کد یک‌بارمصرف:** `PN-XXXX-XXXX` (`P` = کد پلن `1..4`، `N` = شمارنده چرخشی `1..9` برای یکتاسازی هر کد، `XXXXXXXX` = ۸ رقم استخراج‌شده از `HMAC-SHA256(MASTER_SECRET, "$deviceId|$P|$N|$window")` با dynamic truncation استاندارد RFC 4226).
- **تضمین یک‌بارمصرف و تک‌دستگاه بودن:**
  - `deviceId` (۸ کاراکتر `XXXX-XXXX`) در ورودی HMAC قفل شده است؛ بنابراین کد فقط روی همان دستگاه معتبر است.
  - در سمت `Dadeyar Studio` کلاس `LicenseManager` هش `SHA-256` هر کد مصرف‌شده را در `used_code_hashes` ذخیره می‌کند تا کد دوباره قابل استفاده نباشد، وضعیت فعال‌سازی را با `signLicenseState` امضا می‌کند، و آخرین زمان مشاهده‌شده (`last_seen_epoch_sec`) را برای جلوگیری از دستکاری ساعت دستگاه بررسی می‌کند.

### [2.2] ساختار ماژول‌های `Dadeyar Authenticator`
- `security/LicenseCrypto.kt`: تولید و اعتبارسنجی کد یک‌بارمصرف متصل به دستگاه و امضای وضعیت.
- `data/AuthStorage.kt`: ذخیره امن پین ادمین (`SHA-256 + salt`)، نانس بعدی هر دستگاه، و تاریخچه کدهای صادرشده.
- `ui/components/SplashScreenOverlay.kt`: اسپلش‌اسکرین انیمیشنی با لوگوی برند `splash_brand_logo.jpg`.
- `ui/screens/PinLockScreen.kt`: تعریف اولیه و ورود با پین ادمین.
- `ui/screens/AuthenticatorScreen.kt`: دو تب «تولید کد فعال‌سازی» (ورودی Device ID + دکمه چسباندن + انتخاب ۴ پلن + تایمر زنده ۵ دقیقه‌ای + کپی/اشتراک‌گذاری) و «تاریخچه کدها».

---

## [3] هسته `Dadeyar Studio`، مدل‌های داده، تنظیمات API و موتورهای صوتی

### [3.1] ماژول‌های پیاده‌سازی‌شده در فاز ۱
- `security/LicenseCrypto.kt` و `security/LicenseManager.kt`: مدیریت قفل لایسنس، بررسی انقضا، قفل ضدتکرار و ضدبازگردانی ساعت.
- `data/StudioModels.kt`: مدل‌های آماده برای هر ۴ فاز و سریالایزرهای مهاجرت امن نسخه‌های قبلی (`AiTtsModeSerializer`، `VideoGenSourceSerializer`، `KenBurnsStyleSerializer`، `VoiceSourceSerializer`، `AppSettings` با کانال‌های مجزای `edge-tts` / `Gemini Audio` / `ElevenLabs`).
- `data/StudioStorage.kt`: ذخیره‌سازی JSON روی حافظه داخلی اپ (`filesDir/dadeyar_studio/`).
- `engine/PersianSpeechNormalizer.kt`: نرمال‌سازی حروف عربی به فارسی، حذف کلمات غیر‌ایرانی (دری/تاجیکی) و حذف سکون رباتیک پیش از ارسال به موتورهای گفتار، با قانون `یِک + اسمِ + صفت`.
- `network/AiProviderService.kt`: کلاینت منعطف هوش مصنوعی با پشتیبانی از **Google Gemini REST** (مدل پیش‌فرض `gemini-4-hydrogen` + تغییر آزاد مدل و Base URL) و **OpenAI-Compatible REST**، دارای متدهای `testConnection`, `generateText`, `generateMultimodal` و پاک‌سازی خطاهای HTML دروازه (`504/520/522/524`).
- `network/EdgeTtsService.kt`: موتور ۱ گفتار فارسی سریع و رایگان روی `/v1/audio/speech` گیت‌وی (`fa-IR-DilaraNeural` و `fa-IR-FaridNeural`) با تلاش مجدد خودکار در خطاهای موقت (`429/502/503/504/524`).
- `network/GeminiAudioTtsService.kt`: موتور ۲ گفتار حرفه‌ای با مدل‌های بومی صوتی جمنای (`responseModalities: ["AUDIO"]` مثل `gemini-2.5-flash-preview-tts`, `gemini-2.5-pro-preview-tts`, `gemini-3.8-flash-tts`) و تنظیمات مستقل Endpoint/Key.
- `network/GeminiTtsService.kt`: هماهنگ‌کننده جداسازی موتور ۱ (`EDGE_TTS`) و موتور ۲ (`GEMINI_AUDIO`) به همراه فالبک خودکار به `EdgeTtsService` هنگام خطای `Gemini Audio`.
- `network/ElevenLabsService.kt`: کلاینت کلون تجاری آینده‌نگر (`voices`, `voices/add`, `text-to-speech`, `speech-to-speech`) با پشتیبانی مستقیم یا از طریق رله گیت‌وی (`/v1/relay/elevenlabs/...`).
- `engine/OfflineAndroidTtsEngine.kt`: فالبک اضطراری صفرمگابایتی روی دستگاه به همراه تشخیص نصب‌نبودن بسته فارسی (`MissingPersianOfflineVoiceException`)، بررسی آماده بودن (`probePersianAvailability`) و دکمه باز کردن مستقیم تنظیمات TTS اندروید (`openAndroidTtsSettings`).
- `engine/WavUtils.kt`: پردازش، خواندن، نوشتن و نرمال‌سازی فایل‌های WAV و PCM.
- `ui/theme/Theme.kt`: تم تاریک استودیویی منطبق با برند `DY`، فونت وزیرمتن و `LayoutDirection.Rtl`.
- `ui/components/SplashScreenOverlay.kt`: صفحه اسپلش برند در ابتدای ورود.
- `ui/screens/ActivationScreen.kt`: صفحه قفل فعال‌سازی با نمایش `Device ID`، کپی/اشتراک‌گذاری و ورود کد `PN-XXXX-XXXX`.
- `ui/screens/MainShellScreen.kt` + `HomeScreen.kt` + `SettingsScreen.kt` + `ToolsHubScreen.kt` + `StudioPlaceholderScreens.kt`: پوسته ریسپانسیو تبلت، مدیریت پروژه‌ها، و تنظیمات کامل و عملیاتی API هوش مصنوعی و VoiceStudio.

---

## [4] استودیوهای مستقل (فاز ۲ — تکمیل‌شده)

### [4.1] معماری پایدار صداگذاری و حذف سرویس‌های ناپایدار (`v2.0.0`)
- تمامی وابستگی‌های ناپایدار **HuggingFace Spaces** (`OmniVoice`, `Seed-VC`, `FLUX`, `Whisper HF`, `LTX-Video HF`)، سرور شخصی **Google Colab / Kaggle** (`ColabNotebookHelper.kt` و `.ipynb`) و سرور محلی Wi-Fi (`VoiceStudioService.kt` پورت `3900`) به‌طور کامل حذف شده‌اند.
- جایگزین پیش‌فرض و پایدار در کل اپ، **موتور ۱ (`edge-tts`: دلارا / فرید تهرانی روی گیت‌وی)**، **موتور ۲ (`Gemini Audio` بومی جمنای به‌صورت مستقل)** و **کلون تجاری `ElevenLabsService`** (در صورت ثبت کلید API در تنظیمات بخش ۲) به‌همراه حفظ کامل خزانه صداهای ضبط‌شده روی تبلت است.

### [4.2] ماژول‌های ارتقایافته (`engine/`, `network/`, `ui/screens/tools/`)
- `engine/VoiceRecorder.kt`: ضبط مستقیم میکروفون (`44.1kHz mono PCM WAV` با نمایش سطح صدا) و پخش پیش‌نمایش صوت (`PreviewAudioPlayer`).
- `engine/VideoAnalyzer.kt`: استخراج ۴ فریم کلیدی از ویدئو با تامبنیل JPEG، اندازه‌گیری مدت ویدئو، برش نمونه صدای گوینده (`trimWavFile`) برای Auto-Dub و تبدیل به WAV کم‌حجم `16kHz` برای آپلود سریع به AI.
- `engine/ProductImageEnhancer.kt`: ارتقای آفلاین تصویر محصول (نور، کنتراست، گرما، اشباع و وینیت)، ذخیره در گالری (`Pictures/DadeyarStudio`) و تولید پرامپت استودیویی چندزاویه‌ای Google Flow (`buildFlowProductStudioPrompt`).
- `engine/ImageUpscaleAndReframeEngine.kt` و `ui/screens/tools/ImageUpscaleStudioScreen.kt`: موتور و استودیوی مستقل + پنجره یکپارچه (`ImageUpscaleReframeDialog`) برای افزایش وضوح (`2×` و `4×` تا `4K` با شارپنس تطبیقی مبتنی بر روشنایی برای جلوگیری از نویز سایه‌ها)، اصلاح چرخش EXIF و تطبیق بدون کشیدگی به ابعاد استاندارد `9:16`، `16:9`، `1:1` و `4:5`.
- `engine/SubjectCompositor.kt`: جداسازی آفلاین سوژه انسانی با **Google ML Kit Selfie Segmentation** + مات پس‌زمینه متصل به لبه (`SubjectMatteMath` Flood-Fill برای حفظ بخش‌های سفید داخل محصول + پرزگیری `3×3` لبه + سایه محیطی زیر سوژه) و چرخش پرسپکتیو (`android.graphics.Camera`).
- `engine/DubTrackAssembler.kt` و `engine/VideoAudioMuxer.kt`: زمان‌بندی بدون تداخل قطعات دوبله، میکس `Auto-Ducking` (کاهش صدای محیط اصلی هنگام گفتار)، انکود سخت‌افزاری AAC و ترکیب بدون انکود مجدد ویدئو (`MediaExtractor` + `MediaMuxer`) با ذخیره در گالری (`Movies/DadeyarStudio`).
- `network/StudioAiWorkflows.kt`: اعراب‌گذاری فارسی تهرانی با `PersianSpeechNormalizer.IRANIAN_PERSIAN_DIACRITIC_SYSTEM_RULE`، اولویت ۱ **تبدیل صدا به متن روی `/v1/audio/transcriptions` گیت‌وی با تکه‌تکه‌کردن خودکار ۴۵ ثانیه‌ای WAV** (پشتیبانی فایل‌های بالای ۲۰ مگابایت بدون تایم‌اوت) و اولویت ۲ فالبک چندوجهی LLM (`<= 6MB`).
- `ui/screens/tools/`: صفحات `SpeechToTextScreen.kt`، `VoiceCloneScreen.kt` (خزانه صدا + ElevenLabs + گوینده ایرانی)، `AutoDubScreen.kt`، `CharacterStudioScreen.kt`، `EnvironmentStudioScreen.kt` و `ProductStudioScreen.kt`.

---

## [5] استودیوی تبلیغاتی گام‌به‌گام (فاز ۳ — تکمیل‌شده)

### [5.1] جایگزینی صدای کلیپ‌های تبلیغاتی (`ElevenLabs` + `WSOLA Time-Sync`)
- `engine/TimeSyncAudioEngine.kt` و `engine/LipSyncVoiceReplacer.kt`: جایگزینی صدای کلیپ‌های Google Flow از طریق **ElevenLabs (`convertSpeechToSpeech` / `synthesizeTextToSpeech`)** در صورت فعال‌بودن کلید، و پشتیبانی خودکار توسط **گوینده ایرانی (`edge-tts` / `Gemini Audio`)** + کشش زمانی بدون تغییر تُن صدا (`WSOLA`) برای انطباق کامل با پنجره دیالوگ و حفظ افکت‌های محیطی قبل و بعد از گفتار.

### [5.2] سناریونویسی، کارت‌های Flow، ساخت شات و ادغام سخت‌افزاری (`Media3 Transformer`)
- `engine/OfflineShotGenerator.kt` و `network/MultiSourceVideoGenerator.kt`: ساخت شات مستقل تبلیغاتی در ۳ مسیر پایدار: **آفلاین از عکس Ken Burns** با **۶ حرکت دوربین سینمایی** (`ZOOM_IN_CENTER`, `ZOOM_OUT_REVEAL`, `PAN_LEFT_TO_RIGHT`, `PAN_RIGHT_TO_LEFT`, `DIAGONAL_DRIFT`, `HERO_BREATH`) و بهبود خودکار شارپنس ملایم (`0.34f`) + کاهش نویز، **قالب موشن ۵۶گانه آفلاین**، و **`Video API` تجاری (`/v1/videos/generations`)**.
- `motion/engine/`: ارتقای `MotionCanvasRenderer.kt` با کش‌کردن `StaticLayout` و سایه‌نوشت زیرنویس خوانا، `MotionAudioMixer.kt` با De-clicking ۱۲ میلی‌ثانیه‌ای سکانس‌ها و `15ms` فید مستر، و `MotionVideoExporter.kt` با بیت‌ریت `10 Mbps` (`BITRATE_MODE_VBR`).
- `network/CommercialScenarioEngine.kt`: سناریونویس چندسکانسی (`۲ تا ۸ شات ۸ثانیه‌ای`) منطبق با قوانین بخش `[7]` و قوانین لهجه تهرانی `PersianSpeechNormalizer` + کنترل کیفیت فریم‌ها با AI (`inspectFlowClipQuality`).
- `engine/FlowDownloadsHelper.kt`: لیست‌کردن فوری آخرین ویدئوهای دانلودشده در `Downloads` برای اتصال سریع به شات‌ها.
- `engine/BgmSynthesizer.kt`, `engine/CardBitmapRenderer.kt`, `engine/CommercialVideoMerger.kt`: رندر کارت‌های `Intro`، `Packshot/CTA` (با عکس واقعی محصول)، `Brand Outro`، زیرنویس مینیمال اختیاری در ناحیه امن پایین تصویر، میکس موسیقی پس‌زمینه با `Auto-Ducking` (`۱۶٪` هنگام گفتار) و ادغام سخت‌افزاری تصویر با **AndroidX Media3 Transformer (`1.4.1`)** برای هر دو ابعاد `9:16` و `16:9`.
- `engine/CinematicTransitionEffects.kt` و `CommercialVideoMerger.kt`: پشتیبانی از **۸ افکت سینمایی تغییر سکانس (`SceneTransitionStyle`: CUT / CROSS_FADE / DIP_TO_BLACK / FLASH_WHITE / WHIP_PAN_LEFT / ZOOM_PUSH / LIGHT_LEAK / CURTAIN_WIPE)**.
- `data/CommercialAdTemplates.kt`: افزودن **۲۰ قالب آماده کسب‌وکارهای ایرانی** قابل انتخاب با یک لمس در `HomeScreen` و شیت بریف.
- `ui/screens/` (`UnifiedStudioScreen.kt` + `MainShellScreen.kt` + `commercial/CommercialStudioScreen.kt`, `CommercialSetupSheets.kt`, `CommercialShotInspector.kt`, `CommercialTimelineStudio.kt`) + `engine/TimelinePreviewAudioController.kt` + `ui/components/StudioTooltips.kt`.

---

## [6] استودیوی موشن‌گرافیک (فاز ۴ — تکمیل‌شده)
- `motion/model/MotionModels.kt`: مدل کامل **۵۶ قالب در ۸ دسته‌بندی (`TemplateCategory`)** + **۱۲ تم بصری کاملاً متمایز (`ColorTheme`) با ۱۰ الگوی پس‌زمینه (`MotionBackgroundPattern`)** (از کرم ادیتوریال روشن و سفید مینیمال و پاستل رز و آسمانی تا مشکی طلایی آرت‌دکو، نئون سایبری، زمردی شنی، تراکوتا، بروتالیست لیمویی، سینمایی زرشکی، قهوه کارامل و بنفش مرجانی) + پشتیبانی `SceneTransitionStyle` و ابعاد `9:16` و `16:9`.
- `motion/engine/templates/`: `TemplateDrawPrimitives.kt` (رندر کارت‌ها و دکمه‌های خوانا با تشخیص کنتراست خودکار تم‌های روشن/تیره/بروتالیست/لوکس)، `BrandingTechTemplates.kt`, `EduDataTemplates.kt`, `TypoCompareTemplates.kt`, `SocialCtaTemplates.kt` و `TemplatePreviewCatalog.kt`.
- `motion/engine/`: `MotionCanvasRenderer.kt` (رندر زنده ۶۰ فریم با ۱۰ الگوی پس‌زمینه و ۸ ترنزیشن سینمایی در هر دو فرمت `9:16` و `16:9`), `MediaOverlayRenderer.kt`, `ProjectSceneAssembler.kt` (سکانس‌ها ← دعوت به کامنت ← برند آوترو), `MotionAudioMixer.kt`, `RawVideoFrameProvider.kt` و `MotionVideoExporter.kt` (رندر سخت‌افزاری H.264 + AAC با لغو آنی).
- `motion/network/` و `motion/worker/` و `motion/util/`: `MotionAiGenerator.kt` (سناریو و انتخاب خودکار قالب و تم با `gemini-4-hydrogen` / OpenAI), `JalaliCalendar.kt`, `InstagramPublisher.kt` (Graph API + ارسال مستقیم با کپی کپشن) و `InstagramScheduleWorker.kt` (`WorkManager`).
- `ui/screens/motion/`: `MotionStudioScreen.kt`, `MotionTemplatePickerDialog.kt`, `MotionScheduleSection.kt` و `JalaliDateTimePickerDialog.kt`، متصل‌شده در `MainShellScreen.kt` (جایگزین اسکلت موقت پیشین).

---

## [7] قوانین طلایی Google Flow و محدودیت‌های شناخته‌شده
1. **ثبات شخصیت:** استفاده اجباری از ساختار `Characters` (`Portrait` + `Create body` + `Select a voice`).
2. **طول دیالوگ شات ۸ ثانیه‌ای:** حداکثر `۱۲–۱۵` کلمه در شات تمام‌صحبت و `۶–۸` کلمه در شات همراه با اکشن.
3. **قانون اعراب فارسی:** پرهیز از «اسم + ی نکره + صفت» (`انتخابی خاص`) و جایگزینی با `یِک + اسمِ + صفت` (`یِک اِنتِخابِ خاص`) همراه با اعراب کامل.
4. **محدودیت نمای دور `16:9`:** جزئیات لیبل محصول در شات‌های دور ممکن است تغییر کند؛ شات پایانی (`Packshot`) از عکس استودیویی واقعی محصول ساخته می‌شود.
5. **مصرف کردیت:** حدود ۲۴ کردیت به ازای هر شات ۸ ثانیه‌ای در `Omni 1.2 Flash`.
6. **محدودیت ریسک خودکارسازی Flow:** ارسال پرامپت به Flow به‌صورت هدایتگر دستی (کپی/پیست در حالت Split-Screen) انجام می‌شود تا خطر مسدود شدن اکانت گوگل وجود نداشته باشد.

---

## [8] راهنمای بیلد، اجرای تست‌ها و بروزرسانی `graphify`

### [8.1] متغیرهای محیطی بیلد (PowerShell)
```powershell
$env:JAVA_HOME = "F:\AndroidToolchain\jdk-17"
$env:ANDROID_HOME = "F:\AndroidToolchain\sdk"
$env:ANDROID_SDK_ROOT = "F:\AndroidToolchain\sdk"
$env:GRADLE_USER_HOME = "F:\AndroidToolchain\gradle-home"
```

### [8.2] دستورات تست و بیلد
- **Dadeyar Authenticator:**
  `cd C:\Users\Ehsan\Desktop\dadeyar-authenticator\android; .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon`
- **Dadeyar Studio:**
  `cd C:\Users\Ehsan\Desktop\video-generator; .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon`

### [8.3] بروزرسانی گراف دانش (`graphify`)
گراف دانش قبلی در پوشه‌ی `graphify-out/` مربوط به اسکن نسخه `v1.6.5` پیش از بازآرایی `v2.0.0` است (`1941` گره / `7388` یال).

---

## [9] تاریخچه تغییرات (`Changelog`)
- **v2.0.0 — بازآرایی معماری پایدار، حذف کامل HuggingFace/Colab/VoiceStudio، جداسازی موتورهای گفتار فارسی تهرانی، کلون تجاری ElevenLabs، ارتقای موتورهای آفلاین و STT تکه‌ای گیت‌وی (2026-12-10):**
  - **پاکسازی کامل سرویس‌های ناپایدار و مهاجرت امن داده‌های ذخیره‌شده:** حذف ۷ فایل ویدئویی/صوتی ناپایدار شامل `HuggingFaceSpaceResolver.kt`، `OmniVoiceSpaceService.kt`، `SeedVcService.kt`، `VoiceStudioService.kt`، `ColabNotebookHelper.kt` و فایل‌های نوت‌بوک `Dadeyar_Free_GPU_Video_Server.ipynb` به‌همراه پاکسازی رله HF از [GatewayRelayConfig.kt](app/src/main/java/com/dadeyar/studio/network/GatewayRelayConfig.kt) و [ApiChannelResolver.kt](app/src/main/java/com/dadeyar/studio/network/ApiChannelResolver.kt)؛ افزودن سریالایزرهای مهاجرت در [StudioModels.kt](app/src/main/java/com/dadeyar/studio/data/StudioModels.kt) و [MotionModels.kt](app/src/main/java/com/dadeyar/studio/motion/model/MotionModels.kt) تا تنظیمات، پروژه‌ها و صدای ذخیره‌شدهٔ مخزن («روشا») در تبلت بدون افت داده مهاجرت یابند.
  - **جداسازی موتور ۱ و ۲ و حذف کامل لهجهٔ افغانی با اعراب‌گذاری سبک تهرانی:** ایجاد [`PersianSpeechNormalizer.kt`](app/src/main/java/com/dadeyar/studio/engine/PersianSpeechNormalizer.kt)، [`EdgeTtsService.kt`](app/src/main/java/com/dadeyar/studio/network/EdgeTtsService.kt) (موتور ۱ سریع و رایگان ایرانی `fa-IR-DilaraNeural` / `fa-IR-FaridNeural` با تلاش مجدد خطاهای `429/502/503/504/524`) و [`GeminiAudioTtsService.kt`](app/src/main/java/com/dadeyar/studio/network/GeminiAudioTtsService.kt) (موتور ۲ بومی جمنای با `responseModalities: ["AUDIO"]`، Endpoint/Key مجزا و فالبک خودکار به `edge-tts`) به‌همراه هماهنگی در [`GeminiTtsService.kt`](app/src/main/java/com/dadeyar/studio/network/GeminiTtsService.kt) و تقویت پرامپت‌های تهرانی در [`CommercialScenarioEngine.kt`](app/src/main/java/com/dadeyar/studio/network/CommercialScenarioEngine.kt) و [`MotionAiGenerator.kt`](app/src/main/java/com/dadeyar/studio/motion/network/MotionAiGenerator.kt) + پاک‌سازی خطاهای HTML `504` در [`AiProviderService.kt`](app/src/main/java/com/dadeyar/studio/network/AiProviderService.kt).
  - **کلون تجاری ElevenLabs، بسته آفلاین اندروید و تکه‌تکه‌کردن ۴۵ثانیه‌ای STT روی گیت‌وی:** ایجاد [`ElevenLabsService.kt`](app/src/main/java/com/dadeyar/studio/network/ElevenLabsService.kt) و اتصال به [`VoiceCloneScreen.kt`](app/src/main/java/com/dadeyar/studio/ui/screens/tools/VoiceCloneScreen.kt)، [`AutoDubScreen.kt`](app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt)، [`LipSyncVoiceReplacer.kt`](app/src/main/java/com/dadeyar/studio/engine/LipSyncVoiceReplacer.kt)، [`CommercialShotInspector.kt`](app/src/main/java/com/dadeyar/studio/ui/screens/commercial/CommercialShotInspector.kt) و [`MotionVoiceSynthesizer.kt`](app/src/main/java/com/dadeyar/studio/motion/engine/MotionVoiceSynthesizer.kt)؛ ارتقای [`OfflineAndroidTtsEngine.kt`](app/src/main/java/com/dadeyar/studio/engine/OfflineAndroidTtsEngine.kt) و تایم‌لاین/تنظیمات با تشخیص بسته فارسی و دکمه‌های مستقیم «باز کردن تنظیمات TTS اندروید» و «سوییچ به edge-tts ایرانی»؛ و ارتقای [`StudioAiWorkflows.kt`](app/src/main/java/com/dadeyar/studio/network/StudioAiWorkflows.kt) به اولویت `/v1/audio/transcriptions` با تکه‌تکه‌کردن ۴۵ ثانیه‌ای + فالبک چندوجهی LLM.
  - **بهینه‌سازی موتورهای هسته آفلاین:** افزودن ۶ حرکت دوربین (`DIAGONAL_DRIFT` و `HERO_BREATH`) و شارپنس ملایم در [`OfflineShotGenerator.kt`](app/src/main/java/com/dadeyar/studio/engine/OfflineShotGenerator.kt)، مات سیل Flood-Fill + پرزگیری لبه `3×3` + سایه محیطی در [`SubjectCompositor.kt`](app/src/main/java/com/dadeyar/studio/engine/SubjectCompositor.kt)، شارپنس تطبیقی مبتنی بر روشنایی در [`ImageUpscaleAndReframeEngine.kt`](app/src/main/java/com/dadeyar/studio/engine/ImageUpscaleAndReframeEngine.kt)، کش `StaticLayout` و سایه زیرنویس در [`MotionCanvasRenderer.kt`](app/src/main/java/com/dadeyar/studio/motion/engine/MotionCanvasRenderer.kt)، De-clicking `12ms` در [`MotionAudioMixer.kt`](app/src/main/java/com/dadeyar/studio/motion/engine/MotionAudioMixer.kt) و خروجی `10 Mbps` VBR در [`MotionVideoExporter.kt`](app/src/main/java/com/dadeyar/studio/motion/engine/MotionVideoExporter.kt).
  - **تست واحد، بیلد و تایید زنده (`Xiaomi Pad 7`):** ارتقای نسخه به `versionCode = 15` / `versionName = "2.0.0"` در [build.gradle.kts](app/build.gradle.kts)، پاس کامل **۶۸/۶۸ تست واحد** در ۱۱ سوئیت (`0` خطا / `0` ردشده)، خروجی نهایی `DadeyarStudio.apk` (`112,810,179` بایت)، تایید زندهٔ مهاجرت داده‌ها (`پروژه‌های اخیر` و صدای «روشا»)، تست زندهٔ موفق موتور ۱ (`موتور ۱ (edge-tts ایران) فعال است ✅ (5.1s)`)، تولید زندهٔ صوت WAV درون اپ (`1,257,420` بایت)، تشخیص بسته آفلاین فارسی در `Xiaomi Pad 7` و **صفر کرش** در `logcat`.
- **v1.6.5 — رفع خطای ۵۰۴ کلادفلر و failover چندسروره در OmniVoice + لهجه فارسی ایرانی گوینده هوشمند آنلاین (2026-12-09):**
  - **مقاوم‌سازی در برابر خطای `504` و نشت HTML کلادفلر ([`HuggingFaceSpaceResolver.kt`](app/src/main/java/com/dadeyar/studio/network/HuggingFaceSpaceResolver.kt)):** افزودن `sanitizeHttpErrorBody` برای تبدیل صفحات HTML/Cloudflare و خطاهای دروازه (`502/503/504/520/522/524`) به پیام فارسی تمیز، استفاده از `controlClient` با تایم‌اوت سریع `45s` برای متادیتا و شروع پردازش، و تکرار خودکار ۱باره با تاخیر `1.5s` در خطاهای موقت `502/503/504/524`.
  - **Failover چندسروره در OmniVoice و انتخاب صریح زبان فارسی ([`OmniVoiceSpaceService.kt`](app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt) و [`LipSyncVoiceReplacer.kt`](app/src/main/java/com/dadeyar/studio/engine/LipSyncVoiceReplacer.kt)):** افزودن `DEFAULT_MIRROR_SPACES` (`k2-fsa-omnivoice`، `harmonyshoes-omnivoice` و `mlx-community-omnivoice`) با جابه‌جایی خودکار در صورت `504`/خطا، تایم‌اوت سریع `45s` برای آپلود صوت مرجع و `resolveEffectiveLanguage` برای ارسال صریح `"Persian"` روی متن فارسی.
  - **رفع لهجه افغانی/خارجی در گوینده هوشمند فارسی آنلاین ([`GeminiTtsService.kt`](app/src/main/java/com/dadeyar/studio/network/GeminiTtsService.kt)):** افزودن `mapToIranianEdgeVoice` (`fa-IR-DilaraNeural` برای خانم و `fa-IR-FaridNeural` برای آقا) و `buildOpenAiSpeechCandidates` با اولویت `"edge-tts"` + صداهای `fa-IR` برای متن فارسی به‌همراه فالبک کامل در خطاهای `400/404/422/500/502/503/504` و برچسب‌گذاری دقیق `native Iranian Tehrani Persian fa-IR accent` در Gemini REST.
  - **تست واحد و بیلد (`v1.6.5`):** ارتقای نسخه به `versionCode = 14` / `versionName = "1.6.5"` در [build.gradle.kts](app/build.gradle.kts)، افزودن ۳ تست جدید در [VoiceOverReliabilityTests.kt](app/src/test/java/com/dadeyar/studio/VoiceOverReliabilityTests.kt)، پاس کامل **۷۶/۷۶ تست واحد** در ۱۱ سوئیت و خروجی `DadeyarStudio.apk`.
- **v1.6.4 — حذف کامل اسپم گزارش‌های خطای ZeroGPU روی بله و افزودن کلون صدای متنی روی سرور Colab T4 (2026-12-09):**
  - **جلوگیری از ارسال پیام خطای بله برای سهمیه ZeroGPU و فالبک‌های خودکار ([`OmniVoiceSpaceService.kt`](app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt) و [`SeedVcService.kt`](app/src/main/java/com/dadeyar/studio/network/SeedVcService.kt)):** افزودن `isZeroGpuQuotaError` و فلگ `reportToQualityMonitor` در `cloneAndSynthesize` به‌گونه‌ای که خطای سهمیه روزانه ZeroGPU (که هنگام داشتن فالبک خودکار آنلاین یا اتمام سهمیه حساب رایگان رخ می‌دهد) دیگر به ربات کنترل کیفیت بله گزارش نشود و صرفاً فالبک فارسی اجرا شود؛ اتصال `reportToQualityMonitor = !GeminiTtsService.canUseOnlineTts(settings)` و آدرس `colabVideoServerUrl` در [`MotionVoiceSynthesizer.kt`](app/src/main/java/com/dadeyar/studio/motion/engine/MotionVoiceSynthesizer.kt)، [`AutoDubScreen.kt`](app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt)، [`LipSyncVoiceReplacer.kt`](app/src/main/java/com/dadeyar/studio/engine/LipSyncVoiceReplacer.kt) و [`VoiceCloneScreen.kt`](app/src/main/java/com/dadeyar/studio/ui/screens/tools/VoiceCloneScreen.kt).
  - **کلون صدای نامحدود متنی روی سرور رایگان Colab/Kaggle T4 ([`ColabNotebookHelper.kt`](app/src/main/java/com/dadeyar/studio/engine/ColabNotebookHelper.kt) و نوت‌بوک‌های `.ipynb`):** افزودن اندپوینت `POST /api/voice-clone` (ترکیب گفتار فارسی `edge-tts` + انتقال صدای `Seed-VC` روی T4) در کد یک‌سلولی Colab، [assets/Dadeyar_Free_GPU_Video_Server.ipynb](app/src/main/assets/Dadeyar_Free_GPU_Video_Server.ipynb) و [notebooks/Dadeyar_Free_GPU_Video_Server.ipynb](notebooks/Dadeyar_Free_GPU_Video_Server.ipynb) به‌طوری‌که با ثبت لینک Cloudflare، هم استودیوی کلون صدا و هم موشن/دوبله مستقیماً بدون محدودیت ZeroGPU کلون صدا را انجام دهند.
  - **تست واحد، بیلد و تایید زنده (`Xiaomi Pad 7`):** ارتقای نسخه به `versionCode = 13` / `versionName = "1.6.4"` در [build.gradle.kts](app/build.gradle.kts)، پاس کامل **۷۳/۷۳ تست واحد** در ۱۱ سوئیت ([VoiceOverReliabilityTests.kt](app/src/test/java/com/dadeyar/studio/VoiceOverReliabilityTests.kt))، خروجی `DadeyarStudio.apk` (`110,998,071` بایت) و تست زنده کلون رایگان صدا روی `Xiaomi Pad 7` با تولید `14.83s` WAV استاندارد (`peak=22935, rms=4147.8`) و **صفر گزارش خطای جدید (`55 -> 55`)** و **صفر کرش**.
- **v1.6.3 — رفع جامع تمام باگ‌های صداگذاری، دیکود ایمن MP3/WAV، راستی‌آزمایی خروجی شنیداری و فالبک یکپارچه آنلاین (2026-12-09):**
  - **تشخیص فرمت، جلوگیری از فایل بی‌صدا و راستی‌آزمایی صوت (`WavUtils.kt` و `OfflineAndroidTtsEngine.kt`):** افزودن `WavAudioStats`، `containsPersianOrArabic`، `isLikelyJsonOrTextError`، `detectAudioExtension` (تشخیص `RIFF/WAVE`, `ID3` و فریم `0xFF 0xF3` MPEG-2 Layer 3، `OGG`, `FLAC`, `M4A`) و `analyzeWavAudio` در [WavUtils.kt](app/src/main/java/com/dadeyar/studio/engine/WavUtils.kt)؛ مسدودکردن فالبک صامت انگلیسی برای متن فارسی و اعتبارسنجی `isAudible` در [OfflineAndroidTtsEngine.kt](app/src/main/java/com/dadeyar/studio/engine/OfflineAndroidTtsEngine.kt) به‌طوری‌که دیگر فایل‌های ۰.۴۳ ثانیه‌ای سکوت با موفقیت جعلی (`✅`) برنگردانند.
  - **اصلاح دیکودینگ و اعتبارسنجی سرویس‌های صوتی آنلاین (`GeminiTtsService.kt`، `OmniVoiceSpaceService.kt`، `VoiceStudioService.kt`):** افزودن `canUseOnlineTts`، زنجیره مدل‌های کاندید (`aiTtsModelName -> tts-1 -> edge-tts`)، مسدودکردن کپی فایل‌های `.tmp`/MP3/JSON به `.wav` بدون رمزگشایی واقعی با `AudioDecoder`، ذخیره با پسوند تشخیص‌داده‌شده پیش از دیکود به WAV مونو `44.1kHz` و راستی‌آزمایی خروجی شنیداری در [GeminiTtsService.kt](app/src/main/java/com/dadeyar/studio/network/GeminiTtsService.kt)، [OmniVoiceSpaceService.kt](app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt) و [VoiceStudioService.kt](app/src/main/java/com/dadeyar/studio/network/VoiceStudioService.kt).
  - **موتور یکپارچه صداگذاری موشن‌گرافیک و ارتقای پنل تایم‌لاین (`MotionVoiceSynthesizer.kt`، `MotionModels.kt`، `MotionTimelineStudioPanel.kt`، `MotionStudioScreen.kt`):** ایجاد [MotionVoiceSynthesizer.kt](app/src/main/java/com/dadeyar/studio/motion/engine/MotionVoiceSynthesizer.kt) برای هدایت صادقانه هر ۵ منبع صدا (`GEMINI_TTS`، `OMNIVOICE_FREE_CLONE`، `OFFLINE_ANDROID_TTS`، `VOICESTUDIO_CLONE` با خطای دقیق عدم دسترسی به سرور محلی، و `MANUAL_MIC`) همراه با فالبک خودکار به گوینده فارسی آنلاین هنگام پر بودن سهمیه ZeroGPU یا نبود بسته فارسی Google TTS؛ افزودن فیلد `narratorVoice: GeminiVoice` به `MotionProject` در [MotionModels.kt](app/src/main/java/com/dadeyar/studio/motion/model/MotionModels.kt)؛ افزودن انتخاب‌گر منبع صدا، ۶ گوینده خانم/آقا، دکمه **«ساخت صوت همه سکانس‌ها»**، دکمه **«پخش صدا»** و ثبت دائمی `selectedVoiceProfileId` در [MotionTimelineStudioPanel.kt](app/src/main/java/com/dadeyar/studio/ui/screens/motion/MotionTimelineStudioPanel.kt) و [MotionStudioScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/motion/MotionStudioScreen.kt).
  - **فالبک پایدار در دوبله و استودیوی تبلیغات (`AutoDubScreen.kt`، `LipSyncVoiceReplacer.kt`، `CommercialShotInspector.kt`):** افزودن فالبک خودکار به گوینده فارسی آنلاین هنگام خطای ZeroGPU در [AutoDubScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt) و روش سوم پشتیبان در [LipSyncVoiceReplacer.kt](app/src/main/java/com/dadeyar/studio/engine/LipSyncVoiceReplacer.kt) به‌علاوه دکمه مستقیم «تولید صدای گوینده هوشمند فارسی» با انتخاب ۶ گوینده خانم/آقا در تب صدای [CommercialShotInspector.kt](app/src/main/java/com/dadeyar/studio/ui/screens/commercial/CommercialShotInspector.kt).
  - **تست واحد، بیلد و تایید زنده روی تبلت (`Xiaomi Pad 7`):** ارتقای نسخه به `versionCode = 12` / `versionName = "1.6.3"` در [build.gradle.kts](app/build.gradle.kts)، پاس کامل **۷۱/۷۱ تست واحد** در ۱۱ سوئیت (افزودن ۷ تست جدید در [VoiceOverReliabilityTests.kt](app/src/test/java/com/dadeyar/studio/VoiceOverReliabilityTests.kt))، بیلد `DadeyarStudio.apk` (`110,997,675` بایت) و تایید زنده روی `Xiaomi Pad 7` برای خطای دقیق `VoiceStudio`، گوینده خانم (`14.83s`)، گوینده آقا (`15.17s`)، فالبک حالت آفلاین، فالبک `OmniVoice` و تولید تمام ۵ سکانس پروژه بدون کرش (`44.1kHz mono PCM WAV` با `peak=22935`, `rms>4069`).
- **v1.6.2 — تبدیل مستقیم صدا به صدا و ترانه (`Seed-VC`)، خطایابی شفاف صف ZeroGPU، توکن شخصی HuggingFace و تکمیل اندپوینت صوتی Colab (2026-12-09):**
  - **تبدیل مستقیم صدا/ترانه با حفظ ملودی و زبان اصلی (`SeedVcService.kt` + `VoiceCloneScreen.kt` + `WavUtils.kt`):** افزودن حالت مستقیم **`تبدیل مستقیم صدا / ترانه (Seed-VC)`** به‌صورت پیش‌فرض در تب «صدا به صدای کلون» در [VoiceCloneScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/tools/VoiceCloneScreen.kt) با پشتیبانی کامل از حالت آواز (`f0_condition`)، تطبیق خودکار گام صدا (`auto_f0_adjust`)، تنظیم تغییر زیر و بمی (`Pitch Shift` در بازه `-12..+12`)، انتخاب زیر‌بازه زمانی برای آهنگ‌های طولانی (>25s) یا تکه‌بندی خودکار ۲۲ ثانیه‌ای با هم‌پوشانی و چسباندن استریمینگ کم‌مصرف حافظه (`concatWavFilesWithCrossfade` در [WavUtils.kt](app/src/main/java/com/dadeyar/studio/engine/WavUtils.kt)) و دانلود استریمینگ در [SeedVcService.kt](app/src/main/java/com/dadeyar/studio/network/SeedVcService.kt).
  - **شفاف‌سازی خطاهای صف Gradio و عبور از محدودیت عمومی ZeroGPU (`HuggingFaceSpaceResolver.kt` + `GatewayRelayConfig.kt` + `SettingsScreen.kt`):** پیاده‌سازی `invokeGradioEndpoint` و `parseGradioQueueData` در [HuggingFaceSpaceResolver.kt](app/src/main/java/com/dadeyar/studio/network/HuggingFaceSpaceResolver.kt) برای فراخوانی مستقیم `/gradio_api/queue/join` و `/queue/data` و نمایش واضح پیام پر شدن سهمیه روزانه ZeroGPU به‌جای پاسخ گنگ `event: error / data: null`؛ افزودن فیلد اختیاری `hfAccessToken` در [StudioModels.kt](app/src/main/java/com/dadeyar/studio/data/StudioModels.kt) و بخش ۲ [SettingsScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/SettingsScreen.kt) و تزریق خودکار آن از طریق `X-Upstream-Authorization` (در حالت رله) یا `Authorization` مستقیم در [GatewayRelayConfig.kt](app/src/main/java/com/dadeyar/studio/network/GatewayRelayConfig.kt).
  - **رفع باگ‌های چندزبانه و STT (`OmniVoiceSpaceService.kt`، `AiProviderService.kt`، `StudioAiWorkflows.kt`):** تغییر زبان پیش‌فرض `OmniVoice` از `"Persian"` ثابت به `"Auto"` و مهاجرت به `invokeGradioEndpoint` در [OmniVoiceSpaceService.kt](app/src/main/java/com/dadeyar/studio/network/OmniVoiceSpaceService.kt)؛ افزودن فالبک `hf-audio/whisper-large-v3` در `transcribeViaFreeHfWhisper` ([AiProviderService.kt](app/src/main/java/com/dadeyar/studio/network/AiProviderService.kt))؛ افزودن نگهبان `6MB` پیش از تبدیل Base64 در `transcribeAudio` و حذف تکرار بی‌مورد Whisper در [StudioAiWorkflows.kt](app/src/main/java/com/dadeyar/studio/network/StudioAiWorkflows.kt).
  - **سرور رایگان Colab/Kaggle GPU برای تبدیل آواز و صدا (`ColabNotebookHelper.kt` + `.ipynb`):** افزودن اندپوینت `POST /api/voice-convert` با `Seed-VC` روی GPU T4 در [ColabNotebookHelper.kt](app/src/main/java/com/dadeyar/studio/engine/ColabNotebookHelper.kt)، [Dadeyar_Free_GPU_Video_Server.ipynb](app/src/main/assets/Dadeyar_Free_GPU_Video_Server.ipynb) و [notebooks/Dadeyar_Free_GPU_Video_Server.ipynb](notebooks/Dadeyar_Free_GPU_Video_Server.ipynb).
  - **تست واحد، بیلد و تایید زنده (`Xiaomi Pad 7`):** ارتقای نسخه به `versionCode = 11` / `versionName = "1.6.2"` در [build.gradle.kts](app/build.gradle.kts)، پاس کامل **۶۴/۶۴ تست واحد** در ۱۰ سوئیت (افزودن تست‌های `concatWavFilesWithCrossfade`، `parseGradioQueueData`، تزریق `X-Upstream-Authorization` و payload آواز `Seed-VC` در [Phase2EnginesTests.kt](app/src/test/java/com/dadeyar/studio/Phase2EnginesTests.kt) و [GatewayAndMultiModelTests.kt](app/src/test/java/com/dadeyar/studio/GatewayAndMultiModelTests.kt))، بیلد `DadeyarStudio.apk` (`111,343,755` بایت) و تایید زنده UI و پروفایل مخزن «روشا» بدون کرش روی تبلت.
- **v1.6.1 — رفع کامل کرش حافظه (OOM) در دوبله خودکار ویدئوهای حجیم (>20MB) با خط‌لوله صوتی استریمینگ با RAM ثابت (2026-12-08):**
  - **رفع ریشه‌ای `OutOfMemoryError` (`AndroidManifest.xml` + خط‌لوله صوتی استریمینگ):** افزودن `android:largeHeap="true"` به [AndroidManifest.xml](app/src/main/AndroidManifest.xml) و بازنویسی کامل زنجیره پردازش صوتی دوبله خودکار به‌صورت استریمینگ با مصرف RAM ثابت.
  - **هسته‌ی WAV و دیکودر استریمینگ (`WavUtils.kt` و `AudioDecoder.kt`):** افزودن `WavHeaderInfo`، `readWavHeader` با اعتبارسنجی ۱۲ بایتی `RIFF....WAVE` بدون بافر کل فایل، `buildWavHeaderBytes`، `getWavDurationSec`، `writeWav` با بافر `32KB`، `readWav` مبتنی بر `RandomAccessFile` و `normalizeStreamingPcmFileToWav` در [WavUtils.kt](app/src/main/java/com/dadeyar/studio/engine/WavUtils.kt)؛ بازنویسی [AudioDecoder.kt](app/src/main/java/com/dadeyar/studio/engine/AudioDecoder.kt) با `StreamingMono44kResampler` روی فایل PCM خام، استفاده مستقیم از `MediaExtractor.setDataSource(context, uri, null)` بدون کپی تکراری ویدئو به `cacheDir`، حذف سقف مصنوعی `180f` و گرفتن `Throwable`.
  - **برش، نمونه‌برداری ۱۶کیلوهرتز، میکس و ماکس استریمینگ (`VideoAnalyzer.kt`، `DubTrackAssembler.kt`، `VideoAudioMuxer.kt`):** پیاده‌سازی `trimWavFile` با seek مستقیم و `downsampleWavTo16k` استریمینگ (`maxSeconds = 300f`) در [VideoAnalyzer.kt](app/src/main/java/com/dadeyar/studio/engine/VideoAnalyzer.kt)؛ افزودن `assembleDubTrackFromFile` در [DubTrackAssembler.kt](app/src/main/java/com/dadeyar/studio/engine/DubTrackAssembler.kt) با پردازش تکه‌ای `44100` فریم و Auto-Ducking؛ استریم مستقیم PCM در بافرهای `16KB` به انکودر AAC و افزایش بافر ویدئو به `2MB..4MB` در [VideoAudioMuxer.kt](app/src/main/java/com/dadeyar/studio/engine/VideoAudioMuxer.kt).
  - **نگهبان حجم آپلود و پاک‌سازی فایل‌های موقت (`StudioAiWorkflows.kt` و `AutoDubScreen.kt`):** افزودن محدودیت ایمن `6MB` پیش از Base64 در `transcribeAndTranslateForDubbing` ([StudioAiWorkflows.kt](app/src/main/java/com/dadeyar/studio/network/StudioAiWorkflows.kt))؛ مهاجرت مرحله ۲ به `assembleDubTrackFromFile` به‌همراه بلوک `try/catch/finally` برای حذف خودکار `dub_seg_*.wav`، `dub_mixed_*.wav`، `auto_ref_*.wav` و حذف `orig_*.wav` قبلی در [AutoDubScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/tools/AutoDubScreen.kt).
  - **تست واحد، بیلد و تایید زنده (`Xiaomi Pad 7`):** ارتقای نسخه به `versionCode = 10` / `versionName = "1.6.1"` در [build.gradle.kts](app/build.gradle.kts)، پاس کامل **۶۰/۶۰ تست واحد** در ۱۰ سوئیت (افزودن تست‌های هدر/برش/داون‌سمپل/اسمبلی استریمینگ در [Phase2EnginesTests.kt](app/src/test/java/com/dadeyar/studio/Phase2EnginesTests.kt))، خروجی `DadeyarStudio.apk` (`110,816,683` بایت) و اجرای کامل مرحله ۱ و ۲ روی ویدئوی واقعی **۳۱ مگابایتی / ۸۵۵.۰ ثانیه‌ای** (`VID_20261208_154209_055.mp4`) با ۴۴ بخش دوبله، خروجی `DadeyarDub_1796734433521.mp4` (`31M`)، مصرف `Dalvik Heap Alloc = 11,220 KB` و **صفر کرش**.
- **v1.6.0 — استودیوی یکپارچه (ادغام تبلیغات و موشن‌گرافیک + حذف ویزارد)، Tooltip فارسی، صدای پیش‌نمایش تایم‌لاین و یکپارچگی کامل با `dadeyar-api` (2026-12-08):**
  - **استودیوی یکپارچه «استودیو» و حذف ویزارد ۸ مرحله‌ای:** ادغام خط تولید تبلیغات و موشن‌گرافیک زیر تب واحد **«استودیو»** (ناوبری ۵‌بخشی: `خانه، استودیو، ابزارها، تنظیمات، درباره ما`) در [UnifiedStudioScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/UnifiedStudioScreen.kt) و [CommercialStudioScreen.kt](app/src/main/java/com/dadeyar/studio/ui/screens/commercial/CommercialStudioScreen.kt)؛ حذف کامل `CommercialWizardScreen*.kt` و تبدیل پنل‌های پیش‌تولید (بریف و ۲۰ قالب، کاراکتر و لباس، محصول، محیط) به دیالوگ/شیت بازشو ([CommercialSetupSheets.kt](app/src/main/java/com/dadeyar/studio/ui/screens/commercial/CommercialSetupSheets.kt)) و انتقال ابزارهای تنظیم شات به بازرس ۳تبه داخل تایم‌لاین ([CommercialShotInspector.kt](app/src/main/java/com/dadeyar/studio/ui/screens/commercial/CommercialShotInspector.kt)).
  - **رفع باگ تایم‌لاین پروژه جدید و فعال‌سازی کامل صدای پیش‌نمایش:** مدیریت ایزوله‌ی پروژه‌ها در `MainShellScreen.kt` با `key(project.id)` و `timelineKey` تا پروژه جدید همیشه با تایم‌لاین تازه باز شود؛ پیاده‌سازی [`TimelinePreviewAudioController.kt`](app/src/main/java/com/dadeyar/studio/engine/TimelinePreviewAudioController.kt) برای پخش هم‌زمان صدای نریشن/کلیپ و موزیک پس‌زمینه (۲۴ثانیه‌ای حلقه‌شده با `Auto-Ducking`، `Seek` و دکمه قطع/وصل صدا) در هر دو تایم‌لاین تبلیغات و موشن + تنظیم ولوم صریح در `MediaPreviewModal.kt`.
  - **افزودن Tooltip فارسی و همگام‌سازی اختیاری رله:** ایجاد [`StudioTooltips.kt`](app/src/main/java/com/dadeyar/studio/ui/components/StudioTooltips.kt) (`StudioTooltip` و `StudioTooltipIconButton`) روی دکمه‌ها و ابزارهای تایم‌لاین، تنظیمات و استودیو؛ افزودن تیک اختیاری `syncMainAiToRelay` در بخش ۱ تنظیمات (`GatewayRelayConfig.fromSettings`) جهت کپی/همگام‌سازی کلید و آدرس کانال اصلی به رله بدون حذف استقلال بخش ۱-ب.
  - **یکپارچه‌سازی کامل با `dadeyar-api` و اصلاح Spaceها/Colab:**
    - به‌روزرسانی `GatewayRelayConfig.kt` برای خواندن اسکیمای جدید `/v1/relay/capabilities` (`limits.max_upload_bytes`، `limits.media_ttl_seconds`، `hf_token_configured`) و افزودن `applyUpstreamAuth` برای قرارداد `X-Upstream-Authorization`.
    - نمایش جزئیات واقعی سرور (`detail` / `error.message`) در `AiProviderService.friendlyHttpError` برای `429/500/502/503`، افزایش `readTimeout` شبکه در تمام سرویس‌ها به `310s` مطابق تایم‌اوت ۳۰۰ثانیه‌ای رله ZeroGPU سرور، نمایش تا ۶۰ مدل دریافتی از `/v1/models` در تنظیمات، افزودن Retry خودکار `429` به `GeminiTtsService.synthesizeViaOpenAiSpeech` + اولویت‌دهی `gemini-2.5-flash-preview-tts` و تنظیم پیش‌فرض صدای پروژه‌های جدید موشن (`createEmptyManualProject`) به `MotionVoiceSource.GEMINI_TTS`.
    - اصلاح الگوریتم کشف و فراخوانی HuggingFace (`strictEndpointMatch` در `HuggingFaceSpaceResolver.kt`، اسکیمای `13/14` پارامتری `LTX-Video` با رشته خالی `""` به‌جای `null`، پاک‌سازی واژگان غیرانگلیسی در پرامپت ویدئو با `sanitizeVideoPromptEn`، حذف فالبک‌های مرده‌ی Wan / `seed-vc-v2` / `whisper-jax`، اصلاح payload هفت‌پارامتری `flux-1-dev`، حذف نشت JSON خام `{"error": null}` و افزودن fallback مستقیم یک‌مرحله‌ای HF و پشتیبانی URL نسبی `/v1/relay/media/...` در Video/Image API).
    - رفع ۳ باگ Google Colab/Kaggle در [`ColabNotebookHelper.kt`](app/src/main/java/com/dadeyar/studio/engine/ColabNotebookHelper.kt) و نوت‌بوک [`Dadeyar_Free_GPU_Video_Server.ipynb`](notebooks/Dadeyar_Free_GPU_Video_Server.ipynb) (`"completed"`/`"done"`، `duration_sec: float`، `image_base64` Image-to-Video و `enable_model_cpu_offload()` + `vae.enable_tiling()` برای GPU رایگان T4).
  - **تست و تایید زنده (`Xiaomi Pad 7`):** پاس کامل **۵۸/۵۸ تست واحد** در ۱۰ سوئیت (`GatewayAndMultiModelTests` + `V15FixesAndEnginesTests`)، بیلد **`DadeyarStudio.apk`** (`110,783,895` بایت، `versionCode = 9` / `versionName = "1.6.0"`), تست زنده موفق تمامی اندپوینت‌ها (`GET /v1/models` ۴۰ مدل، `POST /v1/videos/generations`، `POST /v1/images/generations`، `POST /v1/audio/speech`، `/v1/relay/capabilities` با `HF_TOKEN/ZeroGPU فعال` و ویدئوسازی مستقیم HF روی رله).
- **v1.5.0 — رفع کامل خطاهای سرور/SSE/MLKit، زوم سراسری مدیا، بسته‌بندی آفلاین Colab، ۲۰ قالب و ۱۲ موزیک، کنترل سرعت/افکت صدا و خروجی موشن‌گرافیک (2026-12-07):**
  - رفع تمام خطاهای ۴۲۲/۴۲۹/۵۰۳/۴۰۴ و سرویس‌های HuggingFace: تعمیر `HuggingFaceSpaceResolver` (اسکن اسپیس‌های فاقد `runtime.stage`)، پیاده‌سازی `GradioSseParser` برای خواندن تمام خروجی‌ها و `event: error` در `SeedVcService` (`/predict_1` و `/predict`)، `OmniVoiceSpaceService`، و `MultiSourceVideoGenerator` (اسکیمای ۱۳-پارامتری `LTX-Video-Distilled`)، انتقال پیش‌فرض Whisper به `openai-whisper.hf.space` (`preferFreeHfWhisperStt = true`)، حذف سقوط اشتباه FLUX به ۴۰۴ و تلاش مجدد خودکار در `429` و فال‌بک خودکار `422` به Whisper/تحلیل متنی در STT، Auto-Dub، استخراج از ویدئو و کنترل کیفیت AI.
  - افزودن موتور **`OfflineAndroidTtsEngine.kt`** (به‌عنوان `MotionVoiceSource.OFFLINE_ANDROID_TTS` و پشتیبان خودکار خطای `503/429`)، پردازنده سرعت و ۵ افکت صوتی **`VoiceEffectsProcessor.kt`** (`0.75x..1.50x` + استودیویی/رادیویی/اکو/تیزری)، و رفع کندی اسلوموشن صدا در `TimeSyncAudioEngine.kt` + `LipSyncVoiceReplacer.kt`.
  - رفع کرش و خطای جداسازی سوژه آفلاین در **`SubjectCompositor.kt`** (کپی یک‌باره URI و استخراج کامل `MaskSnapshot` پیش از بستن ML Kit + مات پس‌زمینه).
  - ارتقای UX در تمام استودیوها: زوم و ذخیره گالری روی تمام تصاویر و ویدئوها (`MediaPreviewModal.kt` + `ToolScaffold.kt`)، اصلاح کادر پیش‌نمایش کامل محصول (`ContentScale.Fit`)، بسته‌بندی آفلاین نوت‌بوک **`app/src/main/assets/Dadeyar_Free_GPU_Video_Server.ipynb`** با `ColabNotebookHelper` (رفع کامل `404` مخزن خصوصی گیت‌هاب)، مسیریابی مستقیم به تک‌استودیوها از گام ۲/۳/۴، پیش‌نمایش ویدئویی شات‌ها در دیالوگ و گام ۶، فیلتر تمام‌قد کاراکتر با ذخیره در گالری، پخش واقعی صدای تایم‌لاین (`MediaPlayer`)، **۲۰ قالب آماده کسب‌وکارهای ایرانی (`CommercialAdTemplates`)**، **۱۲ سبک موسیقی پس‌زمینه (`BgmSynthesizer`)**، و دکمه ساخت/ذخیره MP4 در هر دو نمای تایم‌لاین و کلاسیک موشن‌گرافیک.
  - پاس کامل **۴۹/۴۹ تست واحد** در ۱۰ سوئیت (`V15FixesAndEnginesTests` با ۶ تست جدید)، بیلد **`DadeyarStudio.apk`** (`110,636,163` بایت) و بروزرسانی `graphify` (`1704 nodes, 6623 edges, 77 communities`).
- **v1.4.0 — جداسازی ۴ کانال API، ۴ روش مستقل ساخت ویدئو بدون Flow، ساخت مستقیم تصویر و راهنمای سه‌لایه فارسی (2026-12-06):**
  - پیاده‌سازی **جداسازی ۴ کانال API با ارث‌بری هوشمند (`ApiChannelResolver.kt` + `SettingsScreen.kt`)**: کلید و Endpoint اصلی بخش ۱ برای تمام بخش‌ها ارث‌بری می‌شود، اما کاربر می‌تواند کانال‌های **ساخت ویدئو (`Veo / Kling / Wan`)**، **ساخت تصویر (`FLUX / DALL-E / Imagen`)**، **صوت (`STT Whisper / TTS`)** و **سرور GPU شخصی Colab/Kaggle** را با تست اتصال مستقل جدا کند، یا با دکمه تک‌ضرب **«راه‌اندازی سریع با سرویس‌های رایگان (بدون کلید)»** هر ۵ اسپیس رایگان HuggingFace (`OmniVoice`, `Seed-VC`, `LTX-Video`, `FLUX.1-schnell`, `Whisper`) را بدون دست‌زدن به کلید اصلی پر کند.
  - پیاده‌سازی **۴ موتور ساخت ویدئوی شات بدون نیاز به Google Flow (`OfflineShotGenerator.kt` + `MultiSourceVideoGenerator.kt` + `CommercialShotGeneratorDialog.kt`)** متصل به **استودیوی تایم‌لاین (`CommercialTimelineStudio.kt`)** و **گام ۶ ویزارد (`WizardStep6FlowShots`)**:
    1. حرکت سینمایی آفلاین روی عکس (`OFFLINE_KEN_BURNS` با `Media3 MatrixTransformation`) با پهنای‌باند صفر؛
    2. کلیپ موشن‌گرافیک ۵۶ قالبه آفلاین (`OFFLINE_MOTION_TEMPLATE` با `MotionVideoExporter(saveToGallery = false)`)؛
    3. اسپیس رایگان ویدئوی HuggingFace (`HF_FREE_VIDEO_SPACE`: `LTX-Video / Wan2.1`) با عبور اختیاری/خودکار از رله داده‌یار؛
    4. سرور GPU رایگان شخصی گوگل Colab یا Kaggle (`COLAB_KAGGLE_GPU`) به همراه نوت‌بوک آماده **`notebooks/Dadeyar_Free_GPU_Video_Server.ipynb`** (فشرده‌سازی تصویر مرجع تا `1024px` و اتصال مستقیم پیش‌فرض برای بهینه‌سازی ترافیک رله سرور)، و کانال پولی `VIDEO_API` با محافظ سهمیه و **Fallback هوشمند** در صورت خطا.
  - افزودن **تولید مستقیم تصویر با AI (`AiImageGeneratorService.kt`)** داخل استودیوهای کاراکتر (`CharacterStudioScreen.kt`)، محصول (`ProductStudioScreen.kt`) و محیط (`EnvironmentStudioScreen.kt`) بدون نیاز به کپی پرامپت در Flow.
  - ایجاد **سیستم راهنمای سه‌لایه و غیرتخصصی فارسی (`StudioHelpSystem.kt`)** شامل آیکون‌های راهنمای متنی (`HelpInfoButton`) در ۱۰ موضوع در کل اپ، **پنجره شروع سریع (`QuickStartHelpDialog`)** در صفحه خانه (`HomeScreen.kt`) و برچسب‌های شفاف هزینه/خطا.
  - پاس کامل **۴۳/۴۳ تست واحد** در ۹ سوئیت (`MultiChannelAndVideoGenTests` با ۵ تست جدید)، بیلد **`DadeyarStudio.apk`** (`110,257,059` بایت) و بروزرسانی `graphify` (`1630 nodes, 6308 edges, 63 communities`).
- **v1.3.1 — برندسازی جدید، لوگوی اختصاصی، منوی مستقل «درباره ما» و تصویر سینمایی سازنده (2026-12-05):**
  - جایگزینی کامل **لوگوی جدید استودیو داده‌یار (`DY` / `DADEYAR STUDIO` / `استودیو داده یار`)** در اسپلش‌اسکرین (`splash_brand_logo.jpg`)، بنر عریض درباره (`brand_logo_wide.jpg`)، آیکون تطبیقی لانچر (`ic_launcher_foreground.png`)، سایدبار ناوبری و کارت‌های پایانی Outro.
  - به‌روزرسانی کامل نام برند به **«راهکار های داده یار»**، نام شرکت به **«راهکار های نوین داده یار»** و آدرس وب‌سایت به **`https://www.dadeyarsolutions.ir`** در تنظیمات، کارت‌های پایانی (به‌همراه مهاجرت خودکار در `StudioStorage.getSettings()`) و بخش درباره.
  - انتقال صفحه‌ی **`AboutStudioScreen.kt`** به **منوی مستقل «درباره ما»** در ناوبری اصلی (`StudioDestination.ABOUT` در `MainShellScreen.kt`) به‌همراه نمایش **پورتریت سینمایی ویرایش‌شده سازنده (احسان الوندی در پس‌زمینه ساحل مرجانی و دریای فیروزه‌ای هنگام غروب آفتاب — `author_ehsan_portrait.jpg`)**، دکمه‌های مستقیم تلگرام (`@ehsanalvandi`)، وب‌سایت (`www.dadeyarsolutions.ir`) و ایمیل پشتیبانی.
  - پاس کامل **۳۸/۳۸ تست واحد** در ۸ سوئیت، بیلد **`DadeyarStudio.apk`** (`109,732,767` بایت) و بروزرسانی `graphify` (`1534 nodes, 5811 edges, 69 communities`).
- **v1.3.0 — استودیوی تایم‌لاین حرفه‌ای و آسان (`Timeline Studio`) برای موشن‌گرافیک و تبلیغات (2026-12-05):**
  - طراحی و پیاده‌سازی بر پایه پژوهش UX پنج ابزار مرجع (**InShot**، **CapCut**، **Instagram Edits**، **Premiere Pro** و **After Effects**): محور زمان **LTR** با کارت‌های فارسی خوانا، دکمه‌های میان‌سکانسی ترنزیشن (`⇄`)، ۴ لایه رنگی هم‌تراز (`ویدیو/سکانس`، `گویندگی/لب‌خوانی`، `زیرنویس/مدیا` و `موسیقی پس‌زمینه + Auto-Ducking`)، حالت دوگانه **نمای ساده / نمای چندلایه** و نوار ابزار زمینه پایین.
  - ایجاد هسته **`TimelineModels.kt` / `TimelineLayoutEngine`** و کامپوننت مشترک **`StudioTimelineBoard.kt`** (پخش، اسکراب Playhead با لمس/درگ، زوم، افزودن، جابجایی، تقسیم، تکثیر، حذف سکانس و تغییر ترنزیشن/موزیک).
  - یکپارچه‌سازی کامل در **موشن‌گرافیک (`MotionStudioScreen.kt` + `MotionTimelineStudioPanel.kt`)** با پیش‌نمایش زنده ۶۰ فریم و تنظیم سریع تیتر/مدت‌زمان/قالب/صدا، و در **تبلیغات (`CommercialWizardScreen.kt` + `CommercialTimelineStudio.kt`)** به همراه افزودن **برش زمانی دقیق فریم (`trimStartSec / trimEndSec`)** در `SceneItem` و `CommercialVideoMerger` (`MediaItem.ClippingConfiguration` + برش صوت هماهنگ).
  - پاس کامل **۳۸/۳۸ تست واحد** در ۸ سوئیت (`TimelineEngineTests` با ۴ تست جدید)، بیلد **`DadeyarStudio.apk`** (`109,327,029` بایت) و بروزرسانی `graphify` (`1537 nodes, 5793 edges, 55 communities`).
- **v1.2.0 — پشتیبانی همه‌مدلی (Multi-Model)، کنترل Effort و حالت بدون فیلترشکن Dadeyar Gateway Relay (2026-12-05):**
  - افزودن کنترل **میزان تلاش استدلال مدل (`AiThinkingEffort`: `Auto / Low / Medium / High`)** هم برای Gemini (`thinkingLevel` / `thinkingBudget` به‌همراه پرش خودکار بخش‌های `thought`) و هم سرویس‌های OpenAI-Compatible (`reasoning_effort`) با Fallback خودکار در صورت عدم پشتیبانی مدل.
  - آزادسازی کامل لایه هوش مصنوعی در `AiProviderService.kt` و `StudioAiWorkflows.kt`: افزایش تایم‌اوت شبکه به ۲۱۰ ثانیه، نرمال‌سازی هوشمند آدرس‌های گیت‌وی (`/v1` و `/v1beta`)، پشتیبانی ارسال صوت (`input_audio` و `/v1/audio/transcriptions`) و دوبله خودکار ۲مرحله‌ای برای مدل‌های غیرچندرسانه‌ای، دریافت زنده لیست مدل‌های فعال سرور (`/v1/models` و `/v1beta/models`) و تفکیک اختیاری مدل بینایی / STT / TTS.
  - چندپروتکلی‌شدن **`GeminiTtsService.kt`** (`AiTtsMode`: پشتیبانی هم‌زمان Gemini TTS روی گیت‌وی/گوگل و OpenAI `/v1/audio/speech`).
  - ایجاد **`GatewayRelayConfig.kt`** و اتصال به `HuggingFaceSpaceResolver`، `OmniVoiceSpaceService`، `SeedVcService`، `LipSyncVoiceReplacer` و `InstagramPublisher` برای عبور بدون نیاز به فیلترشکن از مسیرهای `/v1/relay/hf/spaces`، `/v1/relay/hf-space/{sub}`، `/v1/relay/meta/v21.0/...` و `/v1/relay/media/upload` + دکمه تست `/v1/relay/capabilities` در `SettingsScreen.kt`.
  - پاس کامل **۳۴/۳۴ تست واحد** در ۷ سوئیت (`GatewayAndMultiModelTests` با ۵ تست جدید)، بیلد **`DadeyarStudio.apk`** (`108,835,509` بایت) و بروزرسانی `graphify` (`1462 nodes, 5349 edges, 62 communities`).
- **v1.1.1 — اصلاح ایمیل گزارش‌ها + صفحه و کارت «درباره برنامه و سازنده» (2026-12-05):**
  - اصلاح آدرس ایمیل پیش‌فرض گزارش‌ها به **`ehanalvandi1984@gmail.com`** در `local.properties`، `app/build.gradle.kts` (`versionCode = 3`, `versionName = "1.1.1"`), `StudioModels.kt` و مهاجرت خودکار (`getSettings()`) در `StudioStorage.kt` برای نصب‌های قبلی.
  - ایجاد صفحه و کارت **`AboutStudioScreen.kt`** (`AboutAuthorSectionCard`, `StudioAboutInfo`) جهت معرفی نویسنده و طراح نرم‌افزار **احسان الوندی** با لینک مستقیم تلگرام (`@ehsanalvandi`)، وب‌سایت (`www.ehsanalvandi.ir`) و ایمیل پشتیبانی، و اتصال به بخش ابزارها (`ToolRoute.ABOUT`) و پایین صفحه تنظیمات.
  - پاس کامل **۲۹/۲۹ تست واحد** در ۶ سوئیت (`QualityAndCharacterUpgradeTests` با ۵ تست) و بیلد **`DadeyarStudio.apk`** (`108,704,433` بایت).
- **v1.1.0 — پکیج هویت ثابت کاراکتر + تغییر لباس، مخزن صدا و کنترل کیفیت بله/ایمیل (2026-12-04):**
  - ارتقای کامل **`CharacterStudioScreen.kt`** و مدل‌های `CharacterPreset` / `CharacterOutfitPresets` (۸ پوشش آماده + لباس سفارشی، DNA قفل‌شده چهره مستقل از لباس، شیت ۳ زاویه پرتره/سه‌رخ/تمام‌قد، آپ‌اسکیل چهره، اتصال صدای ثابت کلون‌شده و تغییر لباس هم در مخزن کاراکتر و هم اختصاصی در هر پروژه تبلیغاتی در گام ۲ ویزارد).
  - افزودن **مخزن صداهای کلون‌شده** به بالای صفحه مستقل **`VoiceCloneScreen.kt`** با امکان انتخاب یک‌ضرب به عنوان مرجع، پخش/توقف پیش‌نمایش و حذف همگام با کل اپ.
  - پیاده‌سازی کامل **سیستم کنترل کیفیت و گزارش‌دهی (`com.dadeyar.studio.quality.*` + `QualityControlScreen.kt`)** با دسته‌بندی ساختاریافته خطاها (`APP_CRASH`, `SERVICE_UNAVAILABLE`, `MEDIA_RENDER`, `SETTINGS_OR_API`, `USER_FEEDBACK`)، پاک‌سازی خودکار کلیدها و توکن‌ها، اتصال خودکار به سرویس‌ها و رندرها، **ارسال لحظه‌ای به ربات بله** (`@dadeyarstudio_bot`، Chat ID کشف‌شده `163342751`) و **جمع‌بندی ایمیل ۳ نوبت روزانه (۸ صبح، ۱۴ و ۲۰ به‌وقت تهران)** با `WorkManager` به `ehanalvandi1984@gmail.com` (پشتیبانی SMTP جیمیل بدون نیاز به تعامل یا اعلان+Intent ایمیل).
  - پاس کامل **۲۸/۲۸ تست واحد** در ۶ سوئیت (شامل ۴ تست جدید در `QualityAndCharacterUpgradeTests`)، بیلد **`DadeyarStudio.apk`** (`108,655,285` بایت) و بروزرسانی `graphify` (`1405 nodes, 5082 edges, 56 communities`).
- **v1.0.1 — ابزار ارتقای تصویر و استانداردسازی ابعاد (2026-12-04):**
  - افزودن ماژول مستقل و یکپارچه `ImageUpscaleAndReframeEngine.kt` + `ImageUpscaleStudioScreen.kt` (قابل استفاده هم در بخش «ابزارها» و هم مستقیماً روی تصاویر محصول/محیط تبلیغات و مدیای سکانس‌های موشن‌گرافیک).
  - پاس کامل **۲۴/۲۴ تست واحد** در ۵ سوئیت (شامل `ImageUpscaleEngineTests` با ۳ تست)، بیلد **`DadeyarStudio.apk`** (`109,212,789` بایت) و بروزرسانی `graphify`.
- **v1.0.0 — فاز ۴ (2026-12-04):**
  - انتقال کامل **موتور موشن‌گرافیک (`MotionStudio v2.1`)** شامل ۵۶ قالب در ۸ دسته‌بندی، پیش‌نمایش زنده ۶۰ فریم، ویرایشگر کامل مدیا و صدا (Gemini TTS / HuggingFace OmniVoice / VoiceStudio / میکروفون)، تقویم شمسی جلالی و زمان‌بندی انتشار اینستاگرام (`WorkManager` + `Graph API`).
  - افزودن **۱۲ تم رنگ و الگوی پس‌زمینه کاملاً متنوع** (`MotionBackgroundPattern` و بهبود خوانایی تم‌های روشن/بروتالیست/لوکس).
  - پیاده‌سازی **۸ افکت سینمایی تغییر سکانس (`SceneTransitionStyle`)** در هر دو خط تولید (در تبلیغات با `Media3 MatrixTransformation` + `BitmapOverlay` و رمپ صوتی ۳۵ میلی‌ثانیه‌ای، و در موشن‌گرافیک در رندر زنده و خروجی MP4).
  - افزودن **۸ قالب آماده ویدئوی تبلیغاتی (`CommercialAdTemplates`)** منطبق با قوانین Google Flow در صفحه خانه و گام ۱ ویزارد تبلیغات.
  - بهینه‌سازی ABI در `app/build.gradle.kts` (`arm64-v8a`, `armeabi-v7a`) و حذف فایل‌های کش `.kotlin/` از ایندکس گیت؛ خروجی نهایی **`DadeyarStudio.apk`** (`108,098,229` بایت) و پاس کامل **۲۱/۲۱ تست واحد** در ۴ سوئیت (`DadeyarStudioCoreTests`, `Phase2EnginesTests`, `Phase3CommercialTests`, `Phase4MotionAndTemplatesTests`) و بروزرسانی `graphify`.
- **v0.3.0-phase3 (2026-12-04):**
  - پیاده‌سازی کامل **ویزارد ۸ مرحله‌ای تبلیغات** (`CommercialWizardScreen`) شامل مدیریت چندسکانسی، اشتراک‌گذاری سناریو برای تایید مشتری، کنترل کیفیت AI، انتخاب سریع دانلودهای Flow و کارت‌های `Intro / Packshot CTA / Brand Outro`.
  - پیاده‌سازی سیستم **کشف خودکار سرور HuggingFace (`HuggingFaceSpaceResolver`) + `SeedVcService` + `TimeSyncAudioEngine (WSOLA)`** جهت تبدیل صدای کاراکتر Flow به صدای کلون‌شده با حفظ لب‌خوانی و مقایسه A/B.
  - پیاده‌سازی موتور ادغام سخت‌افزاری **AndroidX Media3 Transformer (`1.4.1`)** با پشتیبانی `9:16` و `16:9`، زیرنویس مینیمال و موسیقی پس‌زمینه با `Auto-Ducking`.
  - تست و بیلد **`DadeyarStudio.apk`** (`146,938,320` بایت، **۱۴/۱۴ تست واحد پاس‌شده** در ۳ سوئیت تست) و بروزرسانی `graphify`.
- **v0.2.0-phase2 (2026-12-04):**
  - انتقال موتور پیش‌فرض کلون صدا به **`https://k2-fsa-omnivoice.hf.space`** (اجرای مستقیم از تبلت بدون سرور).
  - پیاده‌سازی کامل ۶ استودیوی مستقل فاز ۲: تبدیل صدا به متن (`STT`)، کلون صدا (متن و صدا-به-صدا)، دوبله‌ی ویدئو (`Auto-Dub` با `Auto-Ducking` و Mux سخت‌افزاری)، استودیوی کاراکتر + الگو از ویدئو، استودیوی محیط + جداسازی سوژه با `ML Kit`، و استودیوی ارتقای سینمایی محصول.
  - تست و بیلد **`DadeyarStudio.apk`** (`140,391,055` بایت، **۱۰/۱۰ تست واحد پاس‌شده** در `DadeyarStudioCoreTests` + `Phase2EnginesTests`) و بروزرسانی `graphify`.
- **v0.1.0-phase1 (2026-12-04):**
  - راه‌اندازی Git محلی با ریموت `https://github.com/dadeyar/dadeyar-studio.git` (بدون push تا اتمام محصول)، ایجاد `DESIGN_SPEC.md`، `PROJECT_DOCUMENTATION.md` و `memory.md`.
  - ساخت کامل و تایید **`Dadeyar Authenticator`** (`C:\Users\Ehsan\Desktop\dadeyar-authenticator\android\DadeyarAuthenticator.apk` — `55,498,066` بایت، **۶/۶ تست واحد پاس‌شده** در `LicenseCryptoTest`).
  - ساخت اسکلت هسته **`Dadeyar Studio`** (`C:\Users\Ehsan\Desktop\video-generator\DadeyarStudio.apk` — `58,132,446` بایت، **۵/۵ تست واحد پاس‌شده** در `DadeyarStudioCoreTests`) شامل قفل فعال‌سازی یک‌بارمصرف متصل به دستگاه، تنظیمات کامل API (`gemini-4-hydrogen` / دلخواه) و `VoiceStudio`، پوسته ریسپانسیو تبلت (`Xiaomi Pad 7`)، آیکون و اسپلش‌اسکرین برند، و تولید گراف `graphify`.
