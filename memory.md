# Memory — Dadeyar Studio (`داده‌یار استادیو`)

## 1. هویت پروژه و مسیرها
- **اپ اصلی:** `Dadeyar Studio` (`داده‌یار استادیو`) — `com.dadeyar.studio` — مسیر: `C:\Users\Ehsan\Desktop\video-generator`
- **اپ آتنتیکیتور:** `Dadeyar Authenticator` (`داده‌یار آتنتیکیتور`) — `com.dadeyar.authenticator` — مسیر: `C:\Users\Ehsan\Desktop\dadeyar-authenticator\android`
- **مخزن Git:** `https://github.com/dadeyar/dadeyar-studio.git` (کامیت محلی در هر تغییر؛ `push` فقط پس از تکمیل نهایی محصول)
- **تبلت هدف:** `Xiaomi Pad 7` (`8/256`, `Snapdragon 7+ Gen 3`, Android 15) + ریسپانسیو برای سایر تبلت‌ها و گوشی‌ها
- **ابزار بیلد:** `JAVA_HOME=F:\AndroidToolchain\jdk-17`, `ANDROID_HOME=F:\AndroidToolchain\sdk`, `GRADLE_USER_HOME=F:\AndroidToolchain\gradle-home`
- **لوگو و اسپلش:** تصویر `splash_brand_logo.jpg` (`DY dadeyar solutions co`) کپی‌شده از `MotionStudio`

## 2. قرارداد فنی کلیدی
- **لایسنس آفلاین:** پروتکل `HMAC-SHA256` (`WINDOW_SECONDS = 300`, `MASTER_SECRET` مشترک)، فرمت کد `PN-XXXX-XXXX` (`P` = `1:1mo, 2:3mo, 3:1yr, 4:lifetime`، `N` = `1..9`)، قفل روی `Device ID` هشت‌کاراکتری (`XXXX-XXXX`)، ثبت `used_code_hashes` برای یک‌بارمصرف بودن و بررسی بازگردانی ساعت.
- **API هوش مصنوعی:** مدل پیش‌فرض `gemini-4-hydrogen` + امکان تغییر آزادانه کلید، مدل و Base URL (`Gemini REST` و `OpenAI-Compatible`).
- **صدا:** موتور پیش‌فرض کلون صدا **HuggingFace OmniVoice (`https://k2-fsa-omnivoice.hf.space`)** + تبدیل صدای لب‌خوانی **Seed-VC با کشف خودکار سرور زنده (`HuggingFaceSpaceResolver`)** و پشتیبان **`WSOLA Time-Sync`** + صدای بومی Flow + `Gemini TTS` + میکروفون + فایل صوتی.
- **قوانین کشف‌شده از تست Flow (عطر Blue Lady / کاراکتر sara):**
  1. ثبات چهره با `Characters` (`Portrait + Body + Voice`).
  2. استودیویی شدن محصول با ۱–۳ زاویه عکس خانگی.
  3. شات ۸ثانیه‌ای با حرکت: `۶–۸ کلمه`؛ شات تمام‌صحبت: `۱۲–۱۵ کلمه`.
  4. اعراب کامل فارسی + استفاده از `یِک + اسمِ + صفت` به‌جای «اسم+ی+صفت».
  5. در نمای دور `16:9` برای حفظ دقیق لیبل، شات پایانی با عکس استودیویی محصول باشد.

## 3. وضعیت فازها
- [x] **فاز ۱ (تکمیل و تاییدشده):** مستندسازی، Git، `Dadeyar Authenticator` (`DadeyarAuthenticator.apk` — ۶/۶ تست واحد پاس)، هسته `Dadeyar Studio` (`DadeyarStudio.apk` — ۵/۵ تست واحد پاس؛ قفل فعال‌سازی یک‌بارمصرف + تنظیمات API/VoiceStudio + UI ریسپانسیو + لوگوی برند و اسپلش) + گراف `graphify` (`416 nodes, 1002 edges, 23 communities`)
- [x] **فاز ۲ (تکمیل و تاییدشده):** انتقال کلون صدا به `k2-fsa-omnivoice.hf.space` + ۶ استودیوی مستقل (`STT`, `Voice Clone`, `Auto-Dub`, `Character Studio`, `Environment Studio + ML Kit`, `Product Studio`) + استخراج الگو از ویدئو — `DadeyarStudio.apk` (`140,391,055` بایت، **۱۰/۱۰ تست واحد پاس**)، گراف `graphify` (`600 nodes, 1892 edges, 21 communities`)
- [x] **فاز ۳ (تکمیل و تاییدشده):** ویزارد ۸ مرحله‌ای تبلیغات + کشف خودکار `Seed-VC` + پشتیبان `OmniVoice WSOLA` لب‌خوانی + سناریونویس با قوانین Flow + ادغام سخت‌افزاری `Media3 Transformer` (`9:16` و `16:9`) + زیرنویس مینیمال — `DadeyarStudio.apk` (`146,938,320` بایت، **۱۴/۱۴ تست واحد پاس**)، گراف `graphify` (`758 nodes, 2562 edges, 38 communities`)
- [x] **فاز ۴ (تکمیل و تاییدشده — `v1.0.0` + ماژول ارتقای تصویر):** انتقال کامل ۵۶ قالب موشن‌گرافیک (۸ دسته) + **۱۲ تم متنوع با ۱۰ الگوی پس‌زمینه متمایز** + **۸ افکت سینمایی تغییر سکانس** + **۸ قالب آماده ویدئوهای تبلیغاتی** + **ابزار مستقل و یکپارچه ارتقای کیفیت، آپ‌اسکیل (۲× تا ۴K) و تنظیم ابعاد استاندارد تصویر (`9:16` / `16:9` / `1:1` / `4:5`)** + تقویم شمسی و زمان‌بندی انتشار اینستاگرام — `DadeyarStudio.apk` (`109,212,789` بایت، **۲۴/۲۴ تست واحد پاس** در ۵ سوئیت)، گراف `graphify` (`1312 nodes, 4732 edges, 57 communities, 81 files`) + پوش‌شده روی GitHub (`origin/master`)

- [x] **نسخه `v1.1.0` (تکمیل و تاییدشده):** پکیج هویت ثابت کاراکتر (DNA چهره + ۳ زاویه + اتصال صدای کلون‌شده + ۸ لباس آماده/سفارشی و تغییر لباس در گام ۲ تبلیغات) + نمایش/پخش/حذف مخزن صداهای کلون‌شده در `VoiceCloneScreen` + سیستم کنترل کیفیت و گزارش‌دهی ساختاریافته (`APP_CRASH` / قطعی سرویس / رندر / بازخورد کاربر) با ارسال لحظه‌ای به ربات بله (`@dadeyarstudio_bot`، Chat ID `163342751`) و جمع‌بندی ایمیل روزانه در نوبت‌های **۰۸:۰۰، ۱۴:۰۰ و ۲۰:۰۰ تهران** به `ehanalvandi1984@gmail.com` — `DadeyarStudio.apk` (`108,655,285` بایت، **۲۸/۲۸ تست واحد پاس** در ۶ سوئیت)، گراف `graphify` (`1405 nodes, 5082 edges, 56 communities`).
- [x] **نسخه `v1.1.1` (تکمیل و تاییدشده):** اصلاح آدرس ایمیل پیش‌فرض گزارش‌ها به `ehanalvandi1984@gmail.com` + مهاجرت خودکار تنظیمات ذخیره‌شده + ساخت بخش «درباره برنامه و سازنده» (`AboutStudioScreen` + `AboutAuthorSectionCard` در ابزارها و تنظیمات) برای معرفی **احسان الوندی** (`@ehsanalvandi`, `www.ehsanalvandi.ir`) — `DadeyarStudio.apk` (`108,704,433` بایت، **۲۹/۲۹ تست واحد پاس** در ۶ سوئیت).
- [x] **نسخه `v1.2.0` (تکمیل و تاییدشده):** پشتیبانی از تمام مدل‌ها و گیت‌وی‌های AI + کلید **Effort (`Auto / Low / Medium / High`)** + دریافت زنده لیست مدل‌ها و مدل‌های تخصصی STT/TTS/بینایی + ارسال صوت (`input_audio` / `/v1/audio/transcriptions`) + چندپروتکلی‌شدن TTS (`/v1/audio/speech` و Gemini REST روی گیت‌وی) + حالت بدون فیلترشکن **`GatewayRelayConfig`** روی `/v1/relay/...` برای HuggingFace / OmniVoice / Seed-VC / Instagram + دکمه تست `/v1/relay/capabilities` — `DadeyarStudio.apk` (`108,835,509` بایت، **۳۴/۳۴ تست واحد پاس** در ۷ سوئیت)، گراف `graphify` (`1462 nodes, 5349 edges, 62 communities`).
- [x] **نسخه `v1.3.0` (تکمیل و تاییدشده):** استودیوی **تایم‌لاین حرفه‌ای و آسان (`TimelineLayoutEngine` + `StudioTimelineBoard` + `MotionTimelineStudioPanel` + `CommercialTimelineStudio`)** برای هر دو بخش موشن‌گرافیک و تبلیغات با محور زمان LTR، ۴ لایه هم‌تراز (ویدیو، صدا، زیرنویس/مدیا، موزیک متن)، دکمه‌های میان‌سکانسی ترنزیشن (`⇄`)، حالت دوتایی ساده/چندلایه، اسکراب Playhead، تقسیم/تکثیر/جابجایی سکانس و **برش زمانی دقیق فریم (`trimStartSec/trimEndSec` در `Media3 ClippingConfiguration`)** — `DadeyarStudio.apk` (`109,327,029` بایت، **۳۸/۳۸ تست واحد پاس** در ۸ سوئیت)، گراف `graphify` (`1537 nodes, 5793 edges, 55 communities`).
