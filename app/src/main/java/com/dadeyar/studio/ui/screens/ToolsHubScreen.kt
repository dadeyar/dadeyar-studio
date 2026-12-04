package com.dadeyar.studio.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private data class ToolModuleSpec(
    val title: String,
    val description: String,
    val phaseTag: String,
    val countLabel: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsHubScreen(
    characterCount: Int,
    environmentCount: Int,
    productCount: Int
) {
    val modules = listOf(
        ToolModuleSpec(
            title = "دوبله‌ی خودکار ویدئو (Auto-Dub)",
            description = "دریافت ویدئو به هر زبان ← استخراج گفتار زمان‌بندی‌شده ← ترجمه ← تولید دوبله با VoiceStudio / OmniVoice و میکس صدا.",
            phaseTag = "فاز ۲",
            countLabel = "ماژول مستقل",
            icon = Icons.Rounded.Translate,
            accent = Color(0xFF22D3EE)
        ),
        ToolModuleSpec(
            title = "استودیوی کلون صدا (Voice Clone)",
            description = "کلون صدای کاربر با متن دلخواه (با اعراب‌گذاری خودکار) یا تبدیل صدا به صدا (Voice-to-Voice) برای استفاده در پروژه‌ها.",
            phaseTag = "فاز ۲",
            countLabel = "VoiceStudio + OmniVoice",
            icon = Icons.Rounded.GraphicEq,
            accent = Color(0xFF818CF8)
        ),
        ToolModuleSpec(
            title = "تبدیل صدا به متن (Speech-to-Text)",
            description = "ضبط میکروفون یا ورود فایل صوتی/ویدئویی و تبدیل دقیق به متن فارسی/انگلیسی قابل ارسال مستقیم به سناریو.",
            phaseTag = "فاز ۲",
            countLabel = "Gemini + Whisper",
            icon = Icons.Rounded.Mic,
            accent = Color(0xFF34D399)
        ),
        ToolModuleSpec(
            title = "استودیوی کاراکتر + الگو از ویدئو",
            description = "ساخت کاراکتر از عکس مرجع، پرسشنامه تعاملی، یا استخراج خودکار الگوی کاراکتری از ویدئوهای نمونه.",
            phaseTag = "فاز ۲",
            countLabel = "$characterCount کاراکتر ذخیره",
            icon = Icons.Rounded.FaceRetouchingNatural,
            accent = Color(0xFFF472B6)
        ),
        ToolModuleSpec(
            title = "شخصی‌سازی پس‌زمینه + الگو از ویدئو",
            description = "آپلود عکس/ویدئوی فروشگاه مشتری، جداسازی آفلاین سوژه انسانی (ML Kit) و استخراج الگوی محیطی از ویدئو.",
            phaseTag = "فاز ۲",
            countLabel = "$environmentCount محیط ذخیره",
            icon = Icons.Rounded.Landscape,
            accent = Color(0xFFFBBF24)
        ),
        ToolModuleSpec(
            title = "ارتقای سینمایی تصاویر محصول",
            description = "ارتقای فوری عکس خانگی محصول (حذف پس‌زمینه و اصلاح نور) یا تولید پرامپت استودیویی Flow از ۱ تا ۳ زاویه.",
            phaseTag = "فاز ۲",
            countLabel = "$productCount محصول ذخیره",
            icon = Icons.Rounded.AutoFixHigh,
            accent = Color(0xFF38BDF8)
        ),
        ToolModuleSpec(
            title = "تحلیلگر ویدئوی نمونه",
            description = "استخراج فریم‌های کلیدی و الگوبرداری هوشمند از محیط، نورپردازی و کاراکتر ویدئوی ورودی.",
            phaseTag = "فاز ۲",
            countLabel = "Gemini Multimodal",
            icon = Icons.Rounded.VideoSettings,
            accent = Color(0xFFA78BFA)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("استودیوهای مستقل و کتابخانه‌ها", style = MaterialTheme.typography.headlineMedium)
        Text(
            "تمام ابزارهای تخصصی صدا، دوبله، کاراکتر، محیط و محصول که در فاز ۲ به صورت کامل در این بخش فعال می‌شوند:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            modules.forEach { mod ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .width(340.dp)
                        .border(1.dp, mod.accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(mod.icon, contentDescription = null, tint = mod.accent, modifier = Modifier.size(28.dp))
                            AssistChip(onClick = {}, label = { Text("${mod.phaseTag} • ${mod.countLabel}") })
                        }
                        Text(mod.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            mod.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
