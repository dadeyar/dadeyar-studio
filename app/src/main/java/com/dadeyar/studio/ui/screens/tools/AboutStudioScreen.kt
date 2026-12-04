package com.dadeyar.studio.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    const val APP_NAME_FA = "استودیو داده‌یار (Dadeyar Studio)"
    const val AUTHOR_NAME_FA = "احسان الوندی"
    const val TELEGRAM_HANDLE = "@ehsanalvandi"
    const val TELEGRAM_URL = "https://t.me/ehsanalvandi"
    const val WEBSITE_DISPLAY = "www.ehsanalvandi.ir"
    const val WEBSITE_URL = "https://www.ehsanalvandi.ir"
    const val SUPPORT_EMAIL = "ehanalvandi1984@gmail.com"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutAuthorSectionCard(
    modifier: Modifier = Modifier,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current

    fun openExternalUrl(url: String, failMsg: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onMessage(failMsg) }
    }

    fun openEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${StudioAboutInfo.SUPPORT_EMAIL}")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(StudioAboutInfo.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, "ارتباط با نویسنده ${StudioAboutInfo.APP_NAME_FA}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onMessage("اپلیکیشن ایمیل روی دستگاه یافت نشد.") }
    }

    ToolSectionCard(
        modifier = modifier,
        accent = Color(0xFF38BDF8).copy(alpha = 0.25f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.splash_brand_logo),
                contentDescription = StudioAboutInfo.APP_NAME_FA,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = StudioAboutInfo.APP_NAME_FA,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نسخه ${BuildConfig.VERSION_NAME} (کد بیلد ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            "استودیوی هوشمند تولید ویدئوهای تبلیغاتی، موشن‌گرافیک فارسی، کلون صدا، ساخت کاراکتر ثابت و ارتقای سینمایی تصویر روی اندروید.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "نویسنده و طراح نرم‌افزار: ${StudioAboutInfo.AUTHOR_NAME_FA}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "تلگرام: ${StudioAboutInfo.TELEGRAM_HANDLE}  •  وب‌سایت: ${StudioAboutInfo.WEBSITE_DISPLAY}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Button(
                onClick = {
                    openExternalUrl(
                        StudioAboutInfo.WEBSITE_URL,
                        "مرورگر برای باز کردن سایت ${StudioAboutInfo.WEBSITE_DISPLAY} یافت نشد."
                    )
                }
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(StudioAboutInfo.WEBSITE_DISPLAY)
            }

            FilledTonalButton(
                onClick = {
                    openExternalUrl(
                        StudioAboutInfo.TELEGRAM_URL,
                        "اپ تلگرام یا مرورگر برای ${StudioAboutInfo.TELEGRAM_HANDLE} یافت نشد."
                    )
                }
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تلگرام ${StudioAboutInfo.TELEGRAM_HANDLE}")
            }

            OutlinedButton(onClick = { openEmail() }) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ارسال ایمیل")
            }
        }
    }
}

@Composable
fun AboutStudioScreen(
    onBack: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    ToolStudioScaffold(
        title = "درباره برنامه و سازنده",
        subtitle = "${StudioAboutInfo.APP_NAME_FA} • توسعه و طراحی توسط ${StudioAboutInfo.AUTHOR_NAME_FA}",
        snackbarHostState = snackbar,
        onBack = onBack
    ) {
        AboutAuthorSectionCard(
            onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
        )

        ToolSectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("امکانات اصلی اپلیکیشن", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "• ویزارد ۸ مرحله‌ای تبلیغات هوشمند + هماهنگی لب‌خوانی با Seed-VC و OmniVoice\n" +
                    "• موتور موشن‌گرافیک فارسی با ۵۶ قالب، ۱۲ تم رنگی، ۸ افکت سینمایی و رندر MP4\n" +
                    "• پکیج هویت کاراکتر ثابت (DNA چهره، ۳ زاویه و تغییر پوشش) + مخزن صداهای کلون‌شده\n" +
                    "• ابزار مستقل ارتقای کیفیت، آپ‌اسکیل (تا ۴K) و تغییر ابعاد استاندارد تصویر\n" +
                    "• سیستم کنترل کیفیت و ارسال خطاها به ربات بله و ایمیل پشتیبانی",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
