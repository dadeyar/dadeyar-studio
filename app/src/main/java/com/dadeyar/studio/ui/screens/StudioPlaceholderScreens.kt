package com.dadeyar.studio.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.StudioProject

@Composable
fun CommercialAdWizardPreviewScreen(
    activeProject: StudioProject?
) {
    val wizardSteps = listOf(
        "گام ۱: بریف مشتری، هدف تبلیغ و انتخاب فرمت (۹:۱۶ یا ۱۶:۹)",
        "گام ۲: انتخاب یا ساخت کاراکتر ثابت (از کتابخانه یا پرسشنامه)",
        "گام ۳: بارگذاری ۱ تا ۳ عکس خانگی محصول و ارتقای استودیویی",
        "گام ۴: انتخاب محیط پس‌زمینه (فروشگاه مشتری یا الگوی ویدئویی)",
        "گام ۵: سناریو و دیالوگ اعراب‌گذاری‌شده (قانون ۶–۱۵ کلمه در شات)",
        "گام ۶: کارت‌های گام‌به‌گام Google Flow (کپی پرامپت + بارگذاری خروجی)",
        "گام ۷: صداگذاری (Flow / VoiceStudio / OmniVoice) + موزیک + زیرنویس مینیمال",
        "گام ۸: سکانس CTA و معرفی برند (Outro) + ادغام سخت‌افزاری Media3"
    )
    var currentStep by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("ویزارد ویدئوی تبلیغاتی", style = MaterialTheme.typography.headlineMedium)
            }
            AssistChip(onClick = {}, label = { Text("پیاده‌سازی کامل در فاز ۳") })
        }

        if (activeProject != null) {
            Text(
                "پروژه فعال: ${activeProject.name} (${activeProject.aspectRatio.labelFa})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        LinearProgressIndicator(
            progress = { (currentStep + 1).toFloat() / wizardSteps.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(wizardSteps[currentStep], style = MaterialTheme.typography.titleLarge)
                Text(
                    "در فاز ۳، این ویزارد اسلایدوار به صورت کامل با سناریونویس اعراب‌گذار (Gemini 4 Hydrogen)، کپی مستقیم پرامپت‌های Flow، دریافت خودکار کلیپ از Downloads، کنترل چهره/محصول، جایگذاری پرسپکتیوی محصول در سکانس‌ها و ادغام سخت‌افزاری Media3 Transformer فعال می‌شود.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        enabled = currentStep > 0,
                        onClick = { if (currentStep > 0) currentStep-- }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("مرحله قبل")
                    }
                    Button(
                        enabled = currentStep < wizardSteps.lastIndex,
                        onClick = { if (currentStep < wizardSteps.lastIndex) currentStep++ }
                    ) {
                        Text("مرحله بعد")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
fun MotionGraphicsPreviewScreen(
    activeProject: StudioProject?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF818CF8))
                Text("استودیوی موشن‌گرافیک (۵۶ قالب)", style = MaterialTheme.typography.headlineMedium)
            }
            AssistChip(onClick = {}, label = { Text("انتقال کامل در فاز ۴") })
        }

        if (activeProject != null) {
            Text(
                "پروژه فعال: ${activeProject.name}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("موتور کامل MotionStudio v2.1", style = MaterialTheme.typography.titleLarge)
                Text(
                    "در فاز ۴، تمامی ۵۶ قالب انیمیشن فارسی در ۸ دسته‌بندی، پیش‌نمایش زنده ۶۰ فریم، تیترهای نمونه، مدیای اختصاصی هر سکانس، کار روی ویدئوی خام، رندر سخت‌افزاری MediaCodec با دکمه لغو و زمان‌بندی انتشار اینستاگرام با تقویم شمسی دقیقاً به این بخش منتقل می‌شوند.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
