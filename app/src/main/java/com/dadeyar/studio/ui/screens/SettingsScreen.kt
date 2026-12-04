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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.VoiceStudioService
import com.dadeyar.studio.quality.BaleAndEmailReporter
import com.dadeyar.studio.quality.StudioQualityMonitor
import com.dadeyar.studio.security.LicenseDuration
import com.dadeyar.studio.security.LicenseStatus
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    deviceId: String,
    licenseStatus: LicenseStatus,
    aiService: AiProviderService,
    voiceStudioService: VoiceStudioService,
    onSaveSettings: (AppSettings) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var draft by remember(settings) { mutableStateOf(settings) }
    var showApiKey by remember { mutableStateOf(false) }
    var showVoiceKey by remember { mutableStateOf(false) }
    var showBaleToken by remember { mutableStateOf(false) }
    var showSmtpPass by remember { mutableStateOf(false) }

    var testingAi by remember { mutableStateOf(false) }
    var aiTestMessage by remember { mutableStateOf<String?>(null) }
    var aiTestOk by remember { mutableStateOf(false) }

    var testingVoice by remember { mutableStateOf(false) }
    var voiceTestMessage by remember { mutableStateOf<String?>(null) }
    var voiceTestOk by remember { mutableStateOf(false) }
    var testingBale by remember { mutableStateOf(false) }
    var baleStatusMsg by remember { mutableStateOf<String?>(null) }
    var baleStatusOk by remember { mutableStateOf(false) }
    var savedToast by remember { mutableStateOf(false) }

    val quickModels = listOf(
        "gemini-4-hydrogen",
        "gemini-3.8-flash",
        "gemini-2.5-flash",
        "gpt-4o-mini"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تنظیمات هسته و اتصال API", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = {
                    onSaveSettings(draft)
                    savedToast = true
                }) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ذخیره تنظیمات")
                }
            }

            if (savedToast) {
                Text(
                    "تنظیمات با موفقیت ذخیره شد ✅",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF34D399)
                )
            }

            // 1. AI API Settings
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("۱. کلید و مدل هوش مصنوعی", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "می‌توانید کلید API گوگل (پیش‌فرض: gemini-4-hydrogen) یا هر سرویس سازگار با Gemini / OpenAI را وارد کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProviderType.entries.forEach { p ->
                            FilterChip(
                                selected = draft.aiProviderType == p,
                                onClick = {
                                    draft = draft.copy(aiProviderType = p)
                                    savedToast = false
                                },
                                label = { Text(p.titleFa) }
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.aiApiKey,
                            onValueChange = {
                                draft = draft.copy(aiApiKey = it)
                                savedToast = false
                            },
                            label = { Text("کلید API هوش مصنوعی") },
                            placeholder = { Text("AIzaSy... یا sk-...") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) {
                                androidx.compose.ui.text.input.VisualTransformation.None
                            } else {
                                androidx.compose.ui.text.input.PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = draft.aiModelName,
                            onValueChange = {
                                draft = draft.copy(aiModelName = it)
                                savedToast = false
                            },
                            label = { Text("نام مدل هوش مصنوعی") },
                            placeholder = { Text("gemini-4-hydrogen") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickModels.forEach { m ->
                            AssistChip(
                                onClick = {
                                    draft = draft.copy(aiModelName = m)
                                    savedToast = false
                                },
                                label = { Text(m) }
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.aiCustomBaseUrl,
                            onValueChange = {
                                draft = draft.copy(aiCustomBaseUrl = it)
                                savedToast = false
                            },
                            label = { Text("آدرس Endpoint سفارشی (اختیاری)") },
                            placeholder = {
                                Text(
                                    if (draft.aiProviderType == AiProviderType.GEMINI) {
                                        "پیش‌فرض: https://generativelanguage.googleapis.com/v1beta"
                                    } else {
                                        "مثلاً: https://api.openai.com/v1"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            enabled = !testingAi,
                            onClick = {
                                onSaveSettings(draft)
                                testingAi = true
                                aiTestMessage = null
                                scope.launch {
                                    val res = aiService.testConnection(draft)
                                    testingAi = false
                                    aiTestOk = res.isSuccess
                                    aiTestMessage = res.getOrElse { it.localizedMessage ?: "خطا در اتصال" }
                                }
                            }
                        ) {
                            if (testingAi) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تست اتصال هوش مصنوعی")
                        }
                        if (aiTestMessage != null) {
                            Text(
                                text = aiTestMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (aiTestOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 2. VoiceStudio (HuggingFace Primary) & Optional Local Server Settings
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("۲. موتور کلون صدای VoiceStudio روی HuggingFace (بدون نیاز به سرور)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "به‌صورت پیش‌فرض، تبلت مستقیماً به فضای آنلاین رایگان k2-fsa/OmniVoice (هسته اصلی VoiceStudio) در Hugging Face متصل می‌شود و نیاز به هیچ سرور یا کامپیوتر روشنی ندارید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.omniVoiceSpaceUrl,
                            onValueChange = {
                                draft = draft.copy(omniVoiceSpaceUrl = it)
                                savedToast = false
                            },
                            label = { Text("آدرس HuggingFace VoiceStudio / OmniVoice Space") },
                            placeholder = { Text("https://k2-fsa-omnivoice.hf.space") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.seedVcSpaceUrl,
                            onValueChange = {
                                draft = draft.copy(seedVcSpaceUrl = it)
                                savedToast = false
                            },
                            label = { Text("آدرس Seed-VC (در صورت خاموش شدن به‌صورت خودکار جایگزین می‌شود)") },
                            placeholder = { Text("https://plachta-seed-vc.hf.space") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {
                                draft = draft.copy(
                                    omniVoiceSpaceUrl = "https://k2-fsa-omnivoice.hf.space",
                                    seedVcSpaceUrl = "https://plachta-seed-vc.hf.space"
                                )
                                savedToast = false
                            },
                            label = { Text("بازنشانی به سرورهای پیش‌فرض") }
                        )
                    }

                    Text(
                        "تنظیمات اختیاری سرور محلی (در صورت اجرای VoiceStudio روی کامپیوتر شخصی):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.voiceStudioUrl,
                            onValueChange = {
                                draft = draft.copy(voiceStudioUrl = it)
                                savedToast = false
                            },
                            label = { Text("آدرس سرور محلی VoiceStudio (اختیاری)") },
                            placeholder = { Text("http://192.168.1.100:3900") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.voiceStudioApiKey,
                            onValueChange = {
                                draft = draft.copy(voiceStudioApiKey = it)
                                savedToast = false
                            },
                            label = { Text("کلید اختیاری VoiceStudio (API Key)") },
                            singleLine = true,
                            visualTransformation = if (showVoiceKey) {
                                androidx.compose.ui.text.input.VisualTransformation.None
                            } else {
                                androidx.compose.ui.text.input.PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showVoiceKey = !showVoiceKey }) {
                                    Icon(
                                        if (showVoiceKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            enabled = !testingVoice,
                            onClick = {
                                onSaveSettings(draft)
                                testingVoice = true
                                voiceTestMessage = null
                                scope.launch {
                                    val health = voiceStudioService.checkHealth(draft.voiceStudioUrl, draft.voiceStudioApiKey)
                                    if (health.isSuccess) {
                                        val voices = voiceStudioService.listVoices(draft.voiceStudioUrl, draft.voiceStudioApiKey)
                                        voiceTestOk = true
                                        val count = voices.getOrNull()?.size ?: 0
                                        voiceTestMessage = "${health.getOrNull()} • $count صدای کلون‌شده یافت شد."
                                    } else {
                                        voiceTestOk = false
                                        voiceTestMessage = health.exceptionOrNull()?.localizedMessage ?: "خطا در اتصال"
                                    }
                                    testingVoice = false
                                }
                            }
                        ) {
                            if (testingVoice) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تست VoiceStudio")
                        }
                        if (voiceTestMessage != null) {
                            Text(
                                text = voiceTestMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (voiceTestOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 3. Project Defaults & Brand Outro
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("۳. پیش‌فرض‌های پروژه، زیرنویس و برند", style = MaterialTheme.typography.titleLarge)

                    Text("نسبت تصویر پیش‌فرض:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatio.entries.forEach { ratio ->
                            FilterChip(
                                selected = draft.defaultAspectRatio == ratio,
                                onClick = {
                                    draft = draft.copy(defaultAspectRatio = ratio)
                                    savedToast = false
                                },
                                label = { Text(ratio.labelFa) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("زیرنویس هوشمند مینیمال", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "روشن/خاموش بودن خودکار زیرنویس خوانا در پروژه‌های جدید",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = draft.defaultSubtitlesEnabled,
                            onCheckedChange = {
                                draft = draft.copy(defaultSubtitlesEnabled = it)
                                savedToast = false
                            }
                        )
                    }

                    OutlinedTextField(
                        value = draft.defaultBrandName,
                        onValueChange = {
                            draft = draft.copy(defaultBrandName = it)
                            savedToast = false
                        },
                        label = { Text("نام پیش‌فرض برند در سکانس پایانی (Outro)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.defaultBrandHandle,
                        onValueChange = {
                            draft = draft.copy(defaultBrandHandle = it)
                            savedToast = false
                        },
                        label = { Text("شناسه یا راه ارتباطی پیج/برند") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("افکت پیش‌فرض تغییر سکانس (Transition):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SceneTransitionStyle.entries.forEach { tr ->
                            FilterChip(
                                selected = draft.defaultTransitionStyle == tr,
                                onClick = {
                                    draft = draft.copy(defaultTransitionStyle = tr)
                                    savedToast = false
                                },
                                label = { Text(tr.titleFa) }
                            )
                        }
                    }
                }
            }

            // 4. Instagram Graph API (Optional Auto-Publish)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("۴. انتشار خودکار اینستاگرام (اختیاری - Graph API)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "برای زمان‌بندی خودکار با اعلان نیازی به پر کردن این بخش نیست؛ در صورت داشتن دسترسی Graph API می‌توانید انتشار تمام‌خودکار ریلز را فعال کنید.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.instagramUserId,
                            onValueChange = {
                                draft = draft.copy(instagramUserId = it)
                                savedToast = false
                            },
                            label = { Text("Instagram Business User ID (اختیاری)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.instagramAccessToken,
                            onValueChange = {
                                draft = draft.copy(instagramAccessToken = it)
                                savedToast = false
                            },
                            label = { Text("Instagram Access Token (اختیاری)") },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.videoUploadEndpoint,
                            onValueChange = {
                                draft = draft.copy(videoUploadEndpoint = it)
                                savedToast = false
                            },
                            label = { Text("آدرس سرور واسط آپلود MP4 (پیش‌فرض: tmpfiles.org)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 5. Quality Control, Bale Bot & 3x Daily Email Digest
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("۵. کنترل کیفیت، ربات بله و گزارش ایمیل", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "خطاهای کرش، قطعی سرویس‌ها و گزارش کاربران در لحظه به ربات بله ارسال می‌شود و خلاصه دسته‌بندی‌شده روزی ۳ بار (ساعات ۸ صبح، ۱۴ و ۲۰ به وقت تهران) برای ایمیل شما آماده/ارسال می‌گردد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ارسال لحظه‌ای خطاها به ربات بله", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = draft.baleInstantReportsEnabled,
                            onCheckedChange = { draft = draft.copy(baleInstantReportsEnabled = it) }
                        )
                    }

                    OutlinedTextField(
                        value = draft.baleBotToken,
                        onValueChange = { draft = draft.copy(baleBotToken = it) },
                        label = { Text("توکن بازوی بله (Bale Bot Token)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showBaleToken) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showBaleToken = !showBaleToken }) {
                                Icon(
                                    if (showBaleToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "نمایش توکن"
                                )
                            }
                        }
                    )

                    OutlinedTextField(
                        value = draft.baleChatId,
                        onValueChange = { draft = draft.copy(baleChatId = it) },
                        label = { Text("چت‌آیدی مقصد بله (Chat ID)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !testingBale && draft.baleBotToken.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    testingBale = true
                                    val found = BaleAndEmailReporter.discoverLatestBaleChatId(draft.baleBotToken)
                                    testingBale = false
                                    found.onSuccess { (id, label) ->
                                        draft = draft.copy(baleChatId = id)
                                        onSaveSettings(draft)
                                        baleStatusOk = true
                                        baleStatusMsg = "چت‌آیدی کشف و ذخیره شد: $id ($label) ✅"
                                    }.onFailure { err ->
                                        baleStatusOk = false
                                        baleStatusMsg = err.localizedMessage ?: "خطا در کشف Chat ID"
                                    }
                                }
                            }
                        ) {
                            Text("کشف خودکار Chat ID از آخرین پیام")
                        }

                        Button(
                            enabled = !testingBale && draft.baleBotToken.isNotBlank() && draft.baleChatId.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    testingBale = true
                                    onSaveSettings(draft)
                                    val res = StudioQualityMonitor.sendTestBaleReport(context)
                                    testingBale = false
                                    baleStatusOk = res.isSuccess
                                    baleStatusMsg = if (res.isSuccess) {
                                        "پیام آزمایشی به بله ارسال شد ✅"
                                    } else {
                                        res.exceptionOrNull()?.localizedMessage ?: "خطا در ارسال به بله"
                                    }
                                }
                            }
                        ) {
                            if (testingBale) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(6.dp))
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("تست ربات بله")
                        }
                    }

                    baleStatusMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (baleStatusOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ارسال جمع‌بندی ایمیل (۸ صبح، ۱۴ و ۲۰)", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = draft.emailDigestEnabled,
                            onCheckedChange = { draft = draft.copy(emailDigestEnabled = it) }
                        )
                    }

                    OutlinedTextField(
                        value = draft.reportEmail,
                        onValueChange = { draft = draft.copy(reportEmail = it) },
                        label = { Text("ایمیل مقصد گزارش‌های کنترل کیفیت") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text(
                        "اختیاری — برای ارسال خودکار بی‌صدا (بدون نیاز به تایید دستی ایمیل) آدرس جیمیل فرستنده و App Password ۱۶ رقمی گوگل را وارد کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = draft.smtpSenderEmail,
                        onValueChange = { draft = draft.copy(smtpSenderEmail = it) },
                        label = { Text("ایمیل فرستنده SMTP Gmail (اختیاری)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = draft.smtpAppPassword,
                        onValueChange = { draft = draft.copy(smtpAppPassword = it) },
                        label = { Text("App Password جیمیل (اختیاری)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showSmtpPass) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showSmtpPass = !showSmtpPass }) {
                                Icon(
                                    if (showSmtpPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "نمایش رمز"
                                )
                            }
                        }
                    )
                }
            }

            // 6. License Info Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1E36)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                            Text("وضعیت لایسنس دستگاه", style = MaterialTheme.typography.titleMedium)
                        }
                        Text("شناسه یکتای دستگاه: $deviceId", style = MaterialTheme.typography.bodyMedium)
                        val detail = when (licenseStatus) {
                            is LicenseStatus.Active -> if (licenseStatus.duration == LicenseDuration.LIFETIME) {
                                "پلن دائمی فعال است."
                            } else {
                                "پلن ${licenseStatus.duration.titleFa} • ${licenseStatus.daysRemaining} روز باقی‌مانده"
                            }
                            else -> "نامشخص"
                        }
                        Text(detail, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF67E8F9))
                    }
                }
            }

            // 7. About App & Author
            com.dadeyar.studio.ui.screens.tools.AboutAuthorSectionCard()
        }
    }
}
