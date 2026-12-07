package com.dadeyar.studio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class HelpTopic {
    FREE_QUICK_SETUP,
    API_CHANNELS_OVERVIEW,
    THINKING_EFFORT,
    GATEWAY_RELAY,
    VIDEO_4_METHODS,
    COLAB_KAGGLE_30SEC,
    TIMELINE_BEGINNER,
    VOICE_CLONE_VAULT,
    CHARACTER_IDENTITY_OUTFIT,
    QUALITY_CONTROL
}

data class HelpTopicContent(
    val topic: HelpTopic,
    val titleFa: String,
    val summaryFa: String,
    val stepsFa: List<String>,
    val beginnerTipFa: String
)

/**
 * Structured, jargon-free Persian help repository for the 3-layer UX guidance system:
 * Layer 1: Inline `❓` icons anywhere in the UI
 * Layer 2: Quick-Start Guide Hub on Home screen
 * Layer 3: Clear badges & actionable error hints
 */
object StudioHelpCatalog {

    val entries: Map<HelpTopic, HelpTopicContent> = mapOf(
        HelpTopic.FREE_QUICK_SETUP to HelpTopicContent(
            topic = HelpTopic.FREE_QUICK_SETUP,
            titleFa = "تفاوت سرویس‌های رایگانِ بدون کلید با سرویس‌های کلیددار",
            summaryFa = "برای کلون صدا (OmniVoice)، لب‌خوانی (Seed-VC)، ساخت تصویر (FLUX)، تبدیل گفتار به متن (Whisper) و ساخت ویدئو (LTX/Wan2.1) روی HuggingFace نیازی به خرید اشتراک یا واردکردن کلید اختصاصی نیست و اپ آدرس‌های رایگان پیش‌فرض را پر می‌کند.",
            stepsFa = listOf(
                "برای پر کردن همه سرویس‌های رایگان، دکمه «راه‌اندازی سریع رایگان» را در بالای تنظیمات بزنید.",
                "برای سناریونویسی AI یا اگر داخل ایران بدون VPN هستید، کلید اصلی/گیت‌وی خود را در بخش ۱ وارد و رله را روشن کنید.",
                "مدل‌های حرفه‌ای مثل Veo، Kling، OpenAI یا Claude کلید API اختصاصی (یا کلید گیت‌وی داده‌یار) می‌خواهند."
            ),
            beginnerTipFa = "اگر تازه‌کار هستید: فقط دکمه «راه‌اندازی سریع رایگان» را بزنید و یک کلید در بخش ۱ بگذارید؛ بقیه گزینه‌ها خودکار تنظیم می‌شوند!"
        ),
        HelpTopic.API_CHANNELS_OVERVIEW to HelpTopicContent(
            topic = HelpTopic.API_CHANNELS_OVERVIEW,
            titleFa = "چطور API ها را برای متن، تصویر، ویدئو و صدا جدا کنیم؟",
            summaryFa = "به‌صورت پیش‌فرض همه بخش‌ها از همان کلید و آدرس اصلی بخش ۱ استفاده می‌کنند (ارث‌بری هوشمند). اما اگر بخواهید مثلاً سناریو را با Claude/Gemini بنویسید و ویدئو را با یک کلید دیگر مثل Veo یا Kling بسازید، می‌توانید برای هر بخش کلید مجزا بدهید.",
            stepsFa = listOf(
                "اگر یک کلید همه‌کاره (مثل گیت‌وی داده‌یار) دارید، نیازی به روشن‌کردن کلید مجزا نیست.",
                "برای جداسازی، در بخش ۱-ج سوییچ «استفاده از API مجزا» را فقط برای همان کانال دلخواه روشن کنید.",
                "با دکمه «تست اتصال» کنار همان کانال، از درست‌بودن کلید مطمئن شوید."
            ),
            beginnerTipFa = "تنظیم اصلی بخش ۱ کافی است؛ کانال مجزا فقط برای زمانی است که ۲ کلید یا سرویس متفاوت دارید."
        ),
        HelpTopic.THINKING_EFFORT to HelpTopicContent(
            topic = HelpTopic.THINKING_EFFORT,
            titleFa = "کلید میزان تلاش استدلال مدل (Auto / Low / Medium / High)",
            summaryFa = "این گزینه تعیین می‌کند هوش مصنوعی چقدر قبل از نوشتن سناریو فکر کند. هرچه بیشتر باشد سناریو دقیق‌تر و عمیق‌تر می‌شود ولی چند ثانیه زمان و توکن بیشتری مصرف می‌کند.",
            stepsFa = listOf(
                "پیش‌فرض (Auto): مناسب‌ترین حالت امن برای همه مدل‌ها بدون اعمال محدودیت اضافی.",
                "کم (Low): سریع و کم‌هزینه — عالی برای اعراب‌گذاری، متن کوتاه و کارهای سریع.",
                "متوسط (Medium): تعادل خوب برای اکثر ویدئوهای موشن‌گرافیک و تبلیغاتی.",
                "زیاد (High): تحلیل عمیق — عالی برای سناریوهای تبلیغاتی حساس و بررسی چند فریم ویدئو."
            ),
            beginnerTipFa = "اگر مطمئن نیستید، روی «پیش‌فرض مدل (Auto)» یا «متوسط» بگذارید."
        ),
        HelpTopic.GATEWAY_RELAY to HelpTopicContent(
            topic = HelpTopic.GATEWAY_RELAY,
            titleFa = "کارکرد بدون فیلترشکن در ایران (رله گیت‌وی داده‌یار)",
            summaryFa = "با روشن‌کردن رله بدون فیلترشکن، درخواست‌های HuggingFace (کلون صدا، لب‌خوانی، تصویر و ویدئوی رایگان، Whisper) و اینستاگرام از طریق سرور خارجی داده‌یار با امنیت کامل عبور می‌کنند و به اینترنت آزاد وصل می‌شوند.",
            stepsFa = listOf(
                "در بخش ۱ آدرس گیت‌وی داده‌یار و کلید خودتان را وارد کنید.",
                "در بخش ۱-ب سوییچ «رله بدون فیلترشکن» را روشن و دکمه تست رله را بزنید.",
                "تنها صفحه‌ای که مستقیم در مرورگر تبلت باز می‌شود وب‌سایت Google Flow است."
            ),
            beginnerTipFa = "حتی اگر VPN هم روی تبلت روشن باشد، رله بدون خطا به کار خود ادامه می‌دهد."
        ),
        HelpTopic.VIDEO_4_METHODS to HelpTopicContent(
            topic = HelpTopic.VIDEO_4_METHODS,
            titleFa = "۴ روش ساخت ویدئوی شات (کاملاً مستقل از Google Flow)",
            summaryFa = "در تایم‌لاین یکپارچه استودیو مجبور نیستید حتماً منتظر Google Flow بمانید؛ با زدن «ساخت ویدئوی شات» می‌توانید از میان ۴ روش بدون Flow بهترین گزینه را انتخاب کنید:",
            stepsFa = listOf(
                "۱) آفلاین روی تبلت (از عکس): بدون نیاز به اینترنت و فوری! روی عکس محصول یا محیط شما حرکت دوربین سینمایی (زوم/پن) می‌اندازد.",
                "۲) آفلاین قالب موشن‌گرافیک: یکی از ۵۶ قالب حرفه‌ای موشن را به کلیپ MP4 آماده تبلیغ تبدیل می‌کند.",
                "۳) HuggingFace رایگان: بدون کلید، پرامپت و عکس شما را به سرور LTX-Video / Wan2.1 می‌فرستد (همراه رله بدون VPN).",
                "۴) Google Colab / Kaggle رایگان: نوت‌بوک را روی جیمیل خود Run کنید و لینک موقت بدهید تا شات‌ها روی GPU رایگان T4 ساخته شوند.",
                "۵) Video API حرفه‌ای: اگر کلید Veo / Kling / Wan یا گیت‌وی داده‌یار دارید مستقیم با کیفیت بالا رندر بگیرید."
            ),
            beginnerTipFa = "سریع‌ترین روش برای شروع: اول با «آفلاین از عکس» و «قالب موشن» شات‌های بدون نقص بسازید یا از HuggingFace رایگان استفاده کنید!"
        ),
        HelpTopic.COLAB_KAGGLE_30SEC to HelpTopicContent(
            topic = HelpTopic.COLAB_KAGGLE_30SEC,
            titleFa = "آموزش ۳۰ ثانیه‌ای GPU رایگان Google Colab / Kaggle",
            summaryFa = "نیازی به کدنویسی یا خرید کلید ندارید! برای هر نوبت ۲ تا ۴ ساعته کار رایگان روی GPU قدرتمند گوگل فقط کافی است نوت‌بوک آماده ما را در مرورگر اجرا کنید:",
            stepsFa = listOf(
                "دکمه «باز کردن نوت‌بوک آماده Colab» را در تنظیمات (یا پنجره ساخت شات) لمس کنید.",
                "در صفحه بازشده روی کلید Run (▶) کلیک کنید و حدود ۱ تا ۲ دقیقه منتظر بمانید تا لینک trycloudflare نمایش داده شود.",
                "لینک ساخته‌شده را کپی کرده و در باکس Colab داخل اپ پیست و ذخیره کنید."
            ),
            beginnerTipFa = "هر بار سهمیه ۳–۴ ساعته تمام شد، با یک جیمیل دیگر همین لینک جدید را پیست کنید تا بلافاصله ادامه دهید."
        ),
        HelpTopic.TIMELINE_BEGINNER to HelpTopicContent(
            topic = HelpTopic.TIMELINE_BEGINNER,
            titleFa = "نحوه کار با تایم‌لاین تدوین (آسان مثل InShot، دقیق مثل CapCut)",
            summaryFa = "در تایم‌لاین تمام داستان ویدئو از چپ به راست چیده شده و با لمس هر سکانس فقط ابزارهای مربوط به همان قسمت پایین باز می‌شود:",
            stepsFa = listOf(
                "روی خط‌کش زمانی بالا ضربه بزنید یا بکشید تا لحظه پخش را ببینید.",
                "هر بلوک آبی یک سکانس ویدئوست؛ دکمه ⇄ بین سکانس‌ها افکت تغییر سکانس (ترنزیشن) را عوض می‌کند.",
                "لایه سبز مخصوص گویندگی/کلون صدا، لایه زرد مخصوص زیرنویس و لایه صورتی مخصوص موسیقی متن است.",
                "در تبلیغات می‌توانید شات‌ها را از شروع/پایان برش بزنید، جابجا کنید، تقسیم کنید یا یک‌ضرب به MP4 تبدیل کنید."
            ),
            beginnerTipFa = "اگر تایم‌لاین چندلایه شلوغ به نظر رسید، بالا دکمه «نمای ساده» را بزنید تا فقط ردیف اصلی نمایش داده شود."
        ),
        HelpTopic.VOICE_CLONE_VAULT to HelpTopicContent(
            topic = HelpTopic.VOICE_CLONE_VAULT,
            titleFa = "ذخیره صدا در مخزن و کلون کردن بدون خطا",
            summaryFa = "هر صدایی که با میکروفون ضبط یا از حافظه تبلت انتخاب می‌کنید در «مخزن صداهای کلون‌شده» نگه داشته می‌شود تا در تمام پروژه‌های آینده بارها از همان گوینده ثابت استفاده کنید.",
            stepsFa = listOf(
                "فایل صوتی کوتاه (۳ تا ۱۰ ثانیه، بدون موزیک پس‌زمینه و بدون نویز) ضبط یا از حافظه وارد کنید.",
                "نامی برای آن بنویسید و «ذخیره در مخزن» را بزنید.",
                "در لیست بالای صفحه کلون صدا، تبلیغات و موشن‌گرافیک همیشه با یک لمس قابل انتخاب و پخش است."
            ),
            beginnerTipFa = "نوشتن دقیق متنِ گفته شده در فایل مرجع، شباهت و کیفیت کلون را چند برابر بهتر می‌کند!"
        ),
        HelpTopic.CHARACTER_IDENTITY_OUTFIT to HelpTopicContent(
            topic = HelpTopic.CHARACTER_IDENTITY_OUTFIT,
            titleFa = "ساخت کاراکتر ثابت (چهره یکسان در همه ابزارها) و تغییر لباس",
            summaryFa = "پکیج هویت کاراکتر، ویژگی‌های صورت و سن شخصیت را مستقل از لباس قفل می‌کند تا چهره در Flow، Colab و Video API تغییر نکند و در عین حال بتوانید برای هر تبلیغ لباس متفاوت بپوشانید.",
            stepsFa = listOf(
                "تصویر پرتره (و در صورت داشتن سه‌رخ و تمام‌قد) را وارد یا با AI مستقیم بسازید.",
                "در زمان ساخت ویدئو (از دکمه «کاراکتر و لباس» بالای تایم‌لاین استودیو) می‌توانید فقط پوشش پیش‌فرض را به یکی از ۸ لباس آماده یا لباس دلخواه تغییر دهید.",
                "همچنین می‌توانید یک صدای ثابت از مخزن را به همان کاراکتر متصل کنید."
            ),
            beginnerTipFa = "در تمام زوایا فقط لباس را عوض کنید و عبارت قفل چهره (`Locked Visual DNA`) را تغییر ندهید."
        ),
        HelpTopic.QUALITY_CONTROL to HelpTopicContent(
            topic = HelpTopic.QUALITY_CONTROL,
            titleFa = "سیستم کنترل کیفیت، گزارش به ربات بله و جمع‌بندی ایمیل",
            summaryFa = "خطاهای کرش، قطعی سرویس‌های اینترنتی، خطای رندر و بازخورد کاربران به‌صورت دسته‌بندی‌شده ذخیره می‌شوند (کلیدها و توکن‌های محرمانه خودکار سانسور می‌شوند).",
            stepsFa = listOf(
                "گزارش‌ها در لحظه به ربات بله (Chat ID: 163342751) ارسال می‌شوند.",
                "خلاصه دسته‌بندی‌شده روزی ۳ نوبت در ساعات ۰۸:۰۰، ۱۴:۰۰ و ۲۰:۰۰ به‌وقت تهران برای ایمیل پشتیبانی آماده/ارسال می‌شود.",
                "از صفحه کنترل کیفیت می‌توانید هر زمان پیام تست یا گزارش کاربر بفرستید."
            ),
            beginnerTipFa = "برای ارسال کاملاً خودکار ایمیل در پس‌زمینه، در بخش ۵ تنظیمات App Password جیمیل وارد کنید."
        )
    )

    val quickStartOrder: List<HelpTopic> = listOf(
        HelpTopic.FREE_QUICK_SETUP,
        HelpTopic.VIDEO_4_METHODS,
        HelpTopic.COLAB_KAGGLE_30SEC,
        HelpTopic.TIMELINE_BEGINNER,
        HelpTopic.API_CHANNELS_OVERVIEW,
        HelpTopic.GATEWAY_RELAY
    )
}

@Composable
fun HelpInfoButton(
    topic: HelpTopic,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    IconButton(
        onClick = { open = true },
        modifier = modifier.size(34.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
            contentDescription = "راهنما",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
    if (open) {
        HelpTopicDialog(topic = topic, onDismiss = { open = false })
    }
}

@Composable
fun HelpTopicDialog(
    topic: HelpTopic,
    onDismiss: () -> Unit
) {
    val content = StudioHelpCatalog.entries[topic] ?: return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFFFBBF24))
                Text(content.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(content.summaryFa, style = MaterialTheme.typography.bodyMedium)
                content.stepsFa.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A2E25),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "💡 پیشنهاد برای شروع سریع: ${content.beginnerTipFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6EE7B7),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("متوجه شدم", color = Color.Black)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickStartHelpDialog(
    onDismiss: () -> Unit,
    onGoSettings: () -> Unit,
    onGoTools: () -> Unit
) {
    var activeTopic by remember { mutableStateOf(HelpTopic.FREE_QUICK_SETUP) }
    val content = StudioHelpCatalog.entries[activeTopic]!!

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFFFBBF24))
                Text("راهنمای شروع سریع استودیو داده‌یار", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioHelpCatalog.quickStartOrder.forEach { t ->
                        val shortLabel = when (t) {
                            HelpTopic.FREE_QUICK_SETUP -> "رایگان یا کلید؟"
                            HelpTopic.VIDEO_4_METHODS -> "ساخت ویدئو بدون Flow"
                            HelpTopic.COLAB_KAGGLE_30SEC -> "راهنمای Colab"
                            HelpTopic.TIMELINE_BEGINNER -> "تایم‌لاین"
                            HelpTopic.API_CHANNELS_OVERVIEW -> "جداسازی API"
                            HelpTopic.GATEWAY_RELAY -> "بدون فیلترشکن"
                            else -> StudioHelpCatalog.entries[t]?.titleFa.orEmpty()
                        }
                        FilterChip(
                            selected = activeTopic == t,
                            onClick = { activeTopic = t },
                            label = { Text(shortLabel) }
                        )
                    }
                }

                Text(content.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(content.summaryFa, style = MaterialTheme.typography.bodySmall)
                content.stepsFa.forEach { st ->
                    Text("• $st", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0A2E25)
                ) {
                    Text(
                        text = "💡 ${content.beginnerTipFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6EE7B7),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onDismiss()
                        onGoSettings()
                    }) { Text("رفتن به تنظیمات") }
                    OutlinedButton(onClick = {
                        onDismiss()
                        onGoTools()
                    }) { Text("استودیوهای ابزار") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
