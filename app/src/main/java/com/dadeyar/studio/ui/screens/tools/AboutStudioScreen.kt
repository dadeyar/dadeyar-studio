package com.dadeyar.studio.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.BuildConfig
import com.dadeyar.studio.R
import kotlinx.coroutines.launch

object StudioAboutInfo {
    const val APP_NAME_FA = "استدیو داده یار (Dadeyar Studio)"
    const val BRAND_NAME_FA = "راهکار های داده یار"
    const val COMPANY_NAME_FA = "راهکار های نوین داده یار"
    const val AUTHOR_NAME_FA = "احسان الوندی"
    const val TELEGRAM_HANDLE = "@ehsanalvandi"
    const val TELEGRAM_URL = "https://t.me/ehsanalvandi"
    const val WEBSITE_DISPLAY = "www.dadeyarsolutions.ir"
    const val WEBSITE_URL = "https://www.dadeyarsolutions.ir"
    const val SUPPORT_EMAIL = "ehanalvandi1984@gmail.com"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutStudioScreen(
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun openExternalUrl(url: String, failMsg: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { scope.launch { snackbar.showSnackbar(failMsg) } }
    }

    fun openEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${StudioAboutInfo.SUPPORT_EMAIL}")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(StudioAboutInfo.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "ارتباط با ${StudioAboutInfo.BRAND_NAME_FA}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { scope.launch { snackbar.showSnackbar("اپلیکیشن ایمیل روی دستگاه یافت نشد.") } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "بازگشت")
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("درباره نرم‌افزار، برند و سازنده", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "${StudioAboutInfo.BRAND_NAME_FA} • ${StudioAboutInfo.COMPANY_NAME_FA}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 1. Brand & Company Hero Card with new Widescreen Logo
                ToolSectionCard(accent = Color(0xFF38BDF8).copy(alpha = 0.35f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF3B82F6), Color(0xFFF59E0B))),
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.brand_logo_wide),
                            contentDescription = StudioAboutInfo.APP_NAME_FA,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xCC060C18),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "نسخه ${BuildConfig.VERSION_NAME} (بیلد ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF67E8F9),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = StudioAboutInfo.APP_NAME_FA,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = Color(0xFF38BDF8))
                        Text(
                            text = "برند: ${StudioAboutInfo.BRAND_NAME_FA}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Business, contentDescription = null, tint = Color(0xFFFBBF24))
                        Text(
                            text = "نام شرکت: ${StudioAboutInfo.COMPANY_NAME_FA}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        "استودیوی جامع هوش مصنوعی برای تولید ویدئوهای تبلیغاتی، موشن‌گرافیک فارسی ۱۰۲ قالبه، تایم‌لاین حرفه‌ای تدوین، کلون صدای فارسی، حفظ هویت کاراکتر و انتشار هوشمند شبکه‌های اجتماعی.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            openExternalUrl(
                                StudioAboutInfo.WEBSITE_URL,
                                "مرورگر برای باز کردن سایت ${StudioAboutInfo.WEBSITE_DISPLAY} یافت نشد."
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("وب‌سایت رسمی: ${StudioAboutInfo.WEBSITE_DISPLAY}", color = Color.Black)
                    }
                }

                // 2. Author / Creator Card with Cinematic Coral-Beach Sunset Portrait
                ToolSectionCard(accent = Color(0xFFF59E0B).copy(alpha = 0.28f)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFFF59E0B), Color(0xFF22D3EE), Color(0xFF38BDF8))
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.author_ehsan_portrait),
                                contentDescription = StudioAboutInfo.AUTHOR_NAME_FA,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f, fill = true).widthIn(min = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "نویسنده و معمار نرم‌افزار",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = StudioAboutInfo.AUTHOR_NAME_FA,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "موسس و طراح راهکارهای هوش مصنوعی در مجموعه «${StudioAboutInfo.COMPANY_NAME_FA}»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                            Text(
                                text = "تلگرام: ${StudioAboutInfo.TELEGRAM_HANDLE}  •  وب‌سایت: ${StudioAboutInfo.WEBSITE_DISPLAY}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "ایمیل پشتیبانی: ${StudioAboutInfo.SUPPORT_EMAIL}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                openExternalUrl(
                                    StudioAboutInfo.TELEGRAM_URL,
                                    "اپ تلگرام یا مرورگر برای ${StudioAboutInfo.TELEGRAM_HANDLE} یافت نشد."
                                )
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تلگرام ${StudioAboutInfo.TELEGRAM_HANDLE}")
                        }

                        OutlinedButton(
                            onClick = {
                                openExternalUrl(
                                    StudioAboutInfo.WEBSITE_URL,
                                    "مرورگر برای باز کردن سایت یافت نشد."
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(StudioAboutInfo.WEBSITE_DISPLAY)
                        }

                        OutlinedButton(onClick = { openEmail() }) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ارسال ایمیل پشتیبانی")
                        }
                    }
                }

                // 3. Capabilities Card
                ToolSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("امکانات کلیدی استدیو داده یار", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "• تایم‌لاین حرفه‌ای و آسان برای چیدمان، برش، تقسیم و ترنزیشن سکانس‌ها در موشن و تبلیغات\n" +
                            "• استودیوی یکپارچه تبلیغات و موشن‌گرافیک روی تایم‌لاین + گویندگی ایرانی (edge-tts / Gemini Audio) و کلون تجاری ElevenLabs\n" +
                            "• موتور موشن‌گرافیک فارسی ۱۰۲ قالبه با ۲۸ تم، پیش‌نمایش ۶۰ فریم و خروجی MP4\n" +
                            "• گیت‌وی بدون فیلترشکن (Dadeyar Gateway Relay) و پشتیبانی از مدل‌های متنوع AI\n" +
                            "• پکیج هویت ثابت کاراکتر (DNA چهره + تغییر پوشش)، مخزن صدا، ارتقای تصویر تا ۴K و سیستم کنترل کیفیت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
