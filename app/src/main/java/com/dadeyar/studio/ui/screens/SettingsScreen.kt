package com.dadeyar.studio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiProviderType
import com.dadeyar.studio.data.AiThinkingEffort
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.engine.OfflineTtsStatus
import com.dadeyar.studio.network.AiImageGeneratorService
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ApiChannelResolver
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiAudioTtsService
import com.dadeyar.studio.network.GeminiKeyPoolTracker
import com.dadeyar.studio.network.GeminiModelQuotaState
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.MultiSourceVideoGenerator
import com.dadeyar.studio.quality.BaleAndEmailReporter
import com.dadeyar.studio.quality.StudioQualityMonitor
import com.dadeyar.studio.security.LicenseDuration
import com.dadeyar.studio.security.LicenseStatus
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    deviceId: String,
    licenseStatus: LicenseStatus,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    onSaveSettings: (AppSettings) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var draft by remember(settings) { mutableStateOf(settings) }
    var showApiKey by remember { mutableStateOf(false) }
    var showBaleToken by remember { mutableStateOf(false) }
    var showSmtpPass by remember { mutableStateOf(false) }

    var testingAi by remember { mutableStateOf(false) }
    var aiTestMessage by remember { mutableStateOf<String?>(null) }
    var aiTestOk by remember { mutableStateOf(false) }

    var testingEdgeTts by remember { mutableStateOf(false) }
    var edgeTestMsg by remember { mutableStateOf<String?>(null) }
    var edgeTestOk by remember { mutableStateOf(false) }
    var showEdgeKey by remember { mutableStateOf(false) }

    var testingGeminiAudio by remember { mutableStateOf(false) }
    var discoveringGeminiTtsModels by remember { mutableStateOf(false) }
    var geminiQuotaRefreshTick by remember { mutableStateOf(0) }
    var geminiTestMsg by remember { mutableStateOf<String?>(null) }
    var geminiTestOk by remember { mutableStateOf(false) }
    var showGeminiTtsKey by remember { mutableStateOf(false) }
    var newGeminiKeysInput by remember { mutableStateOf("") }
    var geminiKeyPoolNotice by remember { mutableStateOf<String?>(null) }

    var testingElevenLabs by remember { mutableStateOf(false) }
    var elevenLabsTestMsg by remember { mutableStateOf<String?>(null) }
    var elevenLabsTestOk by remember { mutableStateOf(false) }
    var showElevenLabsKey by remember { mutableStateOf(false) }

    var offlineTtsStatus by remember { mutableStateOf<OfflineTtsStatus?>(null) }
    LaunchedEffect(Unit) {
        offlineTtsStatus = OfflineAndroidTtsEngine.probePersianAvailability(context)
    }

    var testingBale by remember { mutableStateOf(false) }
    var baleStatusMsg by remember { mutableStateOf<String?>(null) }
    var baleStatusOk by remember { mutableStateOf(false) }

    var loadingModels by remember { mutableStateOf(false) }
    var fetchedModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var modelsSearch by remember { mutableStateOf("") }
    var modelsStatusMsg by remember { mutableStateOf<String?>(null) }
    var showAdvancedModels by remember { mutableStateOf(false) }

    var testingRelay by remember { mutableStateOf(false) }
    var relayStatusMsg by remember { mutableStateOf<String?>(null) }
    var relayStatusOk by remember { mutableStateOf(false) }
    var showRelayKey by remember { mutableStateOf(false) }

    var testingVideoApi by remember { mutableStateOf(false) }
    var videoApiMsg by remember { mutableStateOf<String?>(null) }
    var videoApiOk by remember { mutableStateOf(false) }
    var showVideoApiKey by remember { mutableStateOf(false) }

    var testingImageApi by remember { mutableStateOf(false) }
    var imageApiMsg by remember { mutableStateOf<String?>(null) }
    var imageApiOk by remember { mutableStateOf(false) }
    var showImageApiKey by remember { mutableStateOf(false) }

    var showAudioApiKey by remember { mutableStateOf(false) }

    var savedToast by remember { mutableStateOf(false) }

    fun absorbPendingGeminiKeys(source: AppSettings): Pair<AppSettings, Int> {
        val parsedNew = ApiChannelResolver.parseMultiKeys(newGeminiKeysInput)
        if (parsedNew.isEmpty()) return source to 0
        val existing = ApiChannelResolver.resolveExplicitGeminiKeyPool(source)
        val merged = (existing + parsedNew).distinct()
        val addedCount = merged.size - existing.size
        GeminiKeyPoolTracker.reset()
        val updated = source.copy(
            geminiTtsApiKeys = merged,
            geminiTtsApiKey = merged.firstOrNull().orEmpty()
        )
        newGeminiKeysInput = ""
        return updated to addedCount
    }

    val quickModels = listOf(
        "gemini-helium",
        "gemini-4-hydrogen",
        "gemini-2.5-flash",
        "gpt-4o",
        "claude-sonnet-4-5",
        "deepseek-chat"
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
                StudioTooltip("ذخیره دائمی تمام تغییرات تنظیمات در حافظه امن دستگاه") {
                    Button(onClick = {
                        val (updated, _) = absorbPendingGeminiKeys(draft)
                        draft = updated
                        onSaveSettings(updated)
                        savedToast = true
                    }) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره تنظیمات")
                    }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("۱. کلید و مدل هوش مصنوعی (کانال اصلی)", style = MaterialTheme.typography.titleLarge)
                        HelpInfoButton(HelpTopic.API_CHANNELS_OVERVIEW)
                    }
                    Text(
                        "می‌توانید به گیت‌وی اختصاصی داده‌یار، گوگل جمنای، OpenAI، Claude، OpenRouter یا هر سرویس سازگار متصل شوید.",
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
                                draft = if (draft.syncMainAiToRelay) {
                                    draft.copy(aiApiKey = it, relayApiKey = it.trim())
                                } else {
                                    draft.copy(aiApiKey = it)
                                }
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
                                StudioTooltipIconButton(
                                    tooltipFa = if (showApiKey) "مخفی کردن کلید" else "نمایش کلید",
                                    onClick = { showApiKey = !showApiKey }
                                ) {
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
                            placeholder = { Text("gemini-helium") },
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
                                draft = if (draft.syncMainAiToRelay) {
                                    draft.copy(aiCustomBaseUrl = it, relayBaseUrl = it.trim())
                                } else {
                                    draft.copy(aiCustomBaseUrl = it)
                                }
                                savedToast = false
                            },
                            label = { Text("آدرس Endpoint / گیت‌وی (اختیاری)") },
                            placeholder = {
                                Text(
                                    if (draft.aiProviderType == AiProviderType.GEMINI) {
                                        "مثلاً: https://api.dadeyar.ir/v1beta (یا پیش‌فرض گوگل)"
                                    } else {
                                        "مثلاً: https://api.dadeyar.ir/v1 یا https://api.openai.com/v1"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Optional 1-click sync from Main AI channel to VPN-Free Gateway Relay (1-B)
                    val toggleMainToRelay: (Boolean) -> Unit = { checked ->
                        draft = if (checked) {
                            draft.copy(
                                syncMainAiToRelay = true,
                                useGatewayRelay = true,
                                relayBaseUrl = draft.aiCustomBaseUrl.trim(),
                                relayApiKey = draft.aiApiKey.trim()
                            )
                        } else {
                            draft.copy(syncMainAiToRelay = false)
                        }
                        savedToast = false
                    }
                    StudioTooltip("با فعال کردن این تیک، کلید و آدرس گیت‌وی همین بخش به‌صورت خودکار برای رله بدون فیلترشکن (بخش ۱-ب) نیز تنظیم می‌شوند") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (draft.syncMainAiToRelay) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (draft.syncMainAiToRelay) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { toggleMainToRelay(!draft.syncMainAiToRelay) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = draft.syncMainAiToRelay,
                                    onCheckedChange = toggleMainToRelay
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "استفاده از این کلید و آدرس گیت‌وی برای «حالت بدون فیلترشکن — رله امن گیت‌وی (Relay)»",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        "اختیاری: با انتخاب این تیک، کلید و آدرس گیت‌وی بالا خودکار در بخش ۱-ب هم تنظیم و رله فعال می‌شود (بخش ۱-ب همچنان جداگانه قابل ویرایش است).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (draft.syncMainAiToRelay && draft.aiCustomBaseUrl.isBlank()) {
                        Text(
                            "توجه: برای کارکرد رله امن گیت‌وی، آدرس گیت‌وی (مثلاً https://api.dadeyar.ir/v1) را در فیلد Endpoint بالا وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFBBF24)
                        )
                    }

                    // Effort selector (Auto / Low / Medium / High)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("میزان تلاش استدلال مدل (Effort / Thinking):", style = MaterialTheme.typography.labelLarge)
                        HelpInfoButton(HelpTopic.THINKING_EFFORT)
                    }
                    Text(
                        "در حالت «پیش‌فرض مدل» هیچ محدودیتی ارسال نمی‌شود؛ سطوح کم، متوسط و زیاد برای کنترل عمق تحلیل و سرعت است (اگر مدلی پشتیبانی نکند، استودیو خودکار بدون آن ادامه می‌دهد).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiThinkingEffort.entries.forEach { effort ->
                            FilterChip(
                                selected = draft.aiThinkingEffort == effort,
                                onClick = {
                                    draft = draft.copy(aiThinkingEffort = effort)
                                    savedToast = false
                                },
                                label = { Text(effort.titleFa) }
                            )
                        }
                    }

                    // Live fetch models & advanced specialized model routing
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTooltip("دریافت مستقیم فهرست مدل‌های فعال از سرور متصل") {
                            OutlinedButton(
                                enabled = !loadingModels && draft.aiApiKey.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        loadingModels = true
                                        modelsStatusMsg = null
                                        val res = aiService.fetchAvailableModels(draft)
                                        loadingModels = false
                                        res.onSuccess { list ->
                                            fetchedModels = list
                                            modelsStatusMsg = "${list.size} مدل فعال از سرور دریافت شد ✅"
                                        }.onFailure { err ->
                                            modelsStatusMsg = err.localizedMessage ?: "خطا در دریافت لیست مدل‌ها"
                                        }
                                    }
                                }
                            ) {
                                if (loadingModels) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("دریافت لیست مدل‌های سرور")
                            }
                        }

                        StudioTooltip("تنظیم مدل مجزا برای تحلیل تصویر، تبدیل گفتار به متن (STT) و تبدیل متن به گفتار (TTS)") {
                            OutlinedButton(
                                onClick = { showAdvancedModels = !showAdvancedModels }
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (showAdvancedModels) "بستن مدل‌های تخصصی (STT/TTS/بینایی)" else "تنظیم مدل‌های تخصصی (STT/TTS/بینایی)")
                            }
                        }
                    }

                    modelsStatusMsg?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (fetchedModels.isNotEmpty()) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                        )
                    }

                    if (fetchedModels.isNotEmpty()) {
                        if (fetchedModels.size > 10) {
                            OutlinedTextField(
                                value = modelsSearch,
                                onValueChange = { modelsSearch = it },
                                label = { Text("فیلتر نام مدل‌های دریافتی") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        val shown = fetchedModels
                            .filter { modelsSearch.isBlank() || it.contains(modelsSearch.trim(), ignoreCase = true) }
                            .take(60)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            shown.forEach { m ->
                                FilterChip(
                                    selected = draft.aiModelName == m,
                                    onClick = {
                                        draft = draft.copy(aiModelName = m)
                                        savedToast = false
                                    },
                                    label = { Text(m) }
                                )
                            }
                        }
                    }

                    if (showAdvancedModels) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "در صورت خالی بودن هر فیلد، از همان مدل اصلی و ارائه‌دهنده بالا استفاده می‌شود:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = draft.aiVisionModelName,
                                    onValueChange = { draft = draft.copy(aiVisionModelName = it); savedToast = false },
                                    label = { Text("مدل تحلیل تصویر/فریم (اختیاری)") },
                                    placeholder = { Text("مثلاً: gpt-4o یا gemini-2.5-flash") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.aiSttModelName,
                                    onValueChange = { draft = draft.copy(aiSttModelName = it); savedToast = false },
                                    label = { Text("مدل تبدیل گفتار به متن STT (اختیاری)") },
                                    placeholder = { Text("مثلاً: whisper-1") },
                                    isError = AiProviderService.looksLikeApiKey(draft.aiSttModelName),
                                    supportingText = if (AiProviderService.looksLikeApiKey(draft.aiSttModelName)) {
                                        { Text("اینجا نام مدل است نه کلید API! کلید AIza/AQ را در «بخش ۲ ← استخر کلیدهای شخصی Gemini Audio» بگذارید.") }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                "تنظیمات مستقل گوینده ۱ (edge-tts ایرانی) و گوینده ۲ (Gemini Audio TTS) در بخش ۲ پایین صفحه قرار دارند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioTooltip("ارسال پیام آزمایشی برای اطمینان از صحت کلید و آدرس مدل") {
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

            // 1-B. Dadeyar Gateway VPN-Free Relay Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("۱-ب. حالت بدون فیلترشکن — رله امن گیت‌وی (Relay)", style = MaterialTheme.typography.titleLarge)
                        }
                        HelpInfoButton(HelpTopic.GATEWAY_RELAY)
                    }
                    Text(
                        "با فعال‌سازی این گزینه، آپلود موقت مدیا، انتشار خودکار اینستاگرام و درخواست‌های رله‌ای ElevenLabs از طریق سرور داده‌یار بدون نیاز به VPN عبور می‌کنند. (پنجره وب Google Flow در Split-Screen مستقیم روی دستگاه باز می‌شود.)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عبور سرویس‌های مسدود از رله بدون فیلترشکن", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = draft.useGatewayRelay,
                            onCheckedChange = {
                                draft = draft.copy(useGatewayRelay = it)
                                savedToast = false
                            }
                        )
                    }

                    if (draft.syncMainAiToRelay) {
                        Text(
                            "همگام با کلید و گیت‌وی کانال اصلی (بخش ۱) ✓ — تغییر دستی فیلدهای زیر این همگام‌سازی را جدا می‌کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF34D399)
                        )
                    } else {
                        Text(
                            "اگر فیلدهای زیر خالی بمانند، آدرس و کلید API بخش ۱ به‌صورت خودکار برای رله استفاده می‌شوند:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = draft.relayBaseUrl,
                            onValueChange = { draft = draft.copy(relayBaseUrl = it, syncMainAiToRelay = false); savedToast = false },
                            label = { Text("آدرس سرور رله گیت‌وی (اختیاری)") },
                            placeholder = { Text("پیش‌فرض: همان آدرس بخش ۱") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.relayApiKey,
                            onValueChange = { draft = draft.copy(relayApiKey = it, syncMainAiToRelay = false); savedToast = false },
                            label = { Text("کلید API اختصاصی رله (اختیاری)") },
                            placeholder = { Text("پیش‌فرض: همان کلید API بخش ۱") },
                            singleLine = true,
                            visualTransformation = if (showRelayKey) {
                                androidx.compose.ui.text.input.VisualTransformation.None
                            } else {
                                androidx.compose.ui.text.input.PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                StudioTooltipIconButton(
                                    tooltipFa = if (showRelayKey) "مخفی کردن کلید رله" else "نمایش کلید رله",
                                    onClick = { showRelayKey = !showRelayKey }
                                ) {
                                    Icon(
                                        if (showRelayKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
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
                        StudioTooltip("بررسی آنلاین دسترسی رله گیت‌وی برای عبور اینستاگرام، آپلود مدیا و ElevenLabs") {
                            OutlinedButton(
                                enabled = !testingRelay,
                                onClick = {
                                    scope.launch {
                                        testingRelay = true
                                        relayStatusMsg = null
                                        val cfg = GatewayRelayConfig.fromSettings(draft.copy(useGatewayRelay = true))
                                        val res = GatewayRelayConfig.checkCapabilities(cfg)
                                        testingRelay = false
                                        relayStatusOk = res.isSuccess
                                        relayStatusMsg = res.getOrElse { it.localizedMessage ?: "خطا در بررسی رله" }
                                    }
                                }
                            ) {
                                if (testingRelay) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("تست وضعیت رله (/v1/relay/capabilities)")
                            }
                        }
                        relayStatusMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (relayStatusOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 1-C. Separable API Channels
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("۱-ج. کانال‌های مجزای API (ویدئو، تصویر، صوت و STT)", style = MaterialTheme.typography.titleLarge)
                        HelpInfoButton(HelpTopic.API_CHANNELS_OVERVIEW)
                    }
                    Text(
                        "به‌صورت پیش‌فرض تمام بخش‌ها از همان کلید و آدرس اصلی بخش ۱ ارث‌بری می‌کنند. هر زمان خواستید می‌توانید برای ویدئو، تصویر یا تبدیل گفتار به متن کلید/سرویس کاملاً مجزا ست کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Video Generation Channel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("کانال ساخت ویدئو (آفلاین + Video API تجاری)", style = MaterialTheme.typography.titleSmall)
                                HelpInfoButton(HelpTopic.VIDEO_4_METHODS)
                            }
                            Text("روش پیش‌فرض ساخت شات در استودیو:", style = MaterialTheme.typography.labelMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VideoGenSource.entries.forEach { src ->
                                    FilterChip(
                                        selected = draft.defaultVideoGenSource == src,
                                        onClick = { draft = draft.copy(defaultVideoGenSource = src); savedToast = false },
                                        label = { Text(src.titleFa) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("استفاده از API مجزای ویدئو (Veo / Kling / Wan)", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = draft.useSeparateVideoApi,
                                    onCheckedChange = { draft = draft.copy(useSeparateVideoApi = it); savedToast = false }
                                )
                            }
                            if (draft.useSeparateVideoApi) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = draft.videoApiBaseUrl,
                                        onValueChange = { draft = draft.copy(videoApiBaseUrl = it); savedToast = false },
                                        label = { Text("Endpoint کانال ویدئو (پیش‌فرض: همان بخش ۱)") },
                                        placeholder = { Text("https://api.dadeyar.ir/v1") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.videoApiKey,
                                        onValueChange = { draft = draft.copy(videoApiKey = it); savedToast = false },
                                        label = { Text("کلید API اختصاصی ویدئو (پیش‌فرض: بخش ۱)") },
                                        singleLine = true,
                                        visualTransformation = if (showVideoApiKey) {
                                            androidx.compose.ui.text.input.VisualTransformation.None
                                        } else {
                                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { showVideoApiKey = !showVideoApiKey }) {
                                                Icon(
                                                    if (showVideoApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.videoApiModelName,
                                        onValueChange = { draft = draft.copy(videoApiModelName = it); savedToast = false },
                                        label = { Text("نام مدل ویدئو (مثلاً veo-3.1, kling-v2, wan-2.1)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("veo-3.1-fast-generate-preview", "kling-v2-master", "wan-2.1-i2v", "ltx-video-0.9.8").forEach { m ->
                                        AssistChip(
                                            onClick = { draft = draft.copy(videoApiModelName = m); savedToast = false },
                                            label = { Text(m) }
                                        )
                                    }
                                }
                                StudioTooltip("آزمایش اتصال به کانال API ساخت ویدئو") {
                                    OutlinedButton(
                                        enabled = !testingVideoApi,
                                        onClick = {
                                            scope.launch {
                                                testingVideoApi = true
                                                videoApiMsg = null
                                                val res = MultiSourceVideoGenerator().testVideoApiChannel(draft)
                                                testingVideoApi = false
                                                videoApiOk = res.isSuccess
                                                videoApiMsg = res.getOrElse { it.localizedMessage ?: "خطا در تست کانال ویدئو" }
                                            }
                                        }
                                    ) {
                                        if (testingVideoApi) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("تست کانال Video API")
                                    }
                                }
                                videoApiMsg?.let { msg ->
                                    Text(
                                        msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (videoApiOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    // Image Generation Channel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("کانال ساخت تصویر مستقیم (برای کاراکتر، محصول و محیط)", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("استفاده از API مجزای تصویر (DALL-E / Imagen / Flux Pro)", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = draft.useSeparateImageApi,
                                    onCheckedChange = { draft = draft.copy(useSeparateImageApi = it); savedToast = false }
                                )
                            }
                            if (draft.useSeparateImageApi) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = draft.imageApiBaseUrl,
                                        onValueChange = { draft = draft.copy(imageApiBaseUrl = it); savedToast = false },
                                        label = { Text("Endpoint کانال تصویر (پیش‌فرض: همان بخش ۱)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.imageApiKey,
                                        onValueChange = { draft = draft.copy(imageApiKey = it); savedToast = false },
                                        label = { Text("کلید API اختصاصی تصویر (پیش‌فرض: بخش ۱)") },
                                        singleLine = true,
                                        visualTransformation = if (showImageApiKey) {
                                            androidx.compose.ui.text.input.VisualTransformation.None
                                        } else {
                                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { showImageApiKey = !showImageApiKey }) {
                                                Icon(
                                                    if (showImageApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.imageApiModelName,
                                        onValueChange = { draft = draft.copy(imageApiModelName = it); savedToast = false },
                                        label = { Text("نام مدل تصویر (مثلاً gpt-image-1 یا flux-1.1-pro)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            StudioTooltip("آزمایش اتصال به کانال API ساخت تصویر") {
                                OutlinedButton(
                                    enabled = !testingImageApi,
                                    onClick = {
                                        scope.launch {
                                            testingImageApi = true
                                            imageApiMsg = null
                                            val res = AiImageGeneratorService().testImageApiChannel(draft)
                                            testingImageApi = false
                                            imageApiOk = res.isSuccess
                                            imageApiMsg = res.getOrElse { it.localizedMessage ?: "خطا در تست کانال تصویر" }
                                        }
                                    }
                                ) {
                                    if (testingImageApi) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تست کانال ساخت تصویر")
                                }
                            }
                            imageApiMsg?.let { msg ->
                                Text(
                                    msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (imageApiOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // Audio / Whisper STT Channel
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("کانال تبدیل گفتار به متن (STT — /v1/audio/transcriptions + LLM)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "فایل‌های ویدئویی و صوتی طولانی (حتی بالای ۲۰ مگابایت) خودکار به قطعات ۴۵ ثانیه‌ای WAV تقسیم و از گیت‌وی تبدیل به متن می‌شوند؛ در صورت خطا فالبک چندوجهی LLM فعال است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("استفاده از API مجزای صوت/STT", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = draft.useSeparateAudioApi,
                                    onCheckedChange = { draft = draft.copy(useSeparateAudioApi = it); savedToast = false }
                                )
                            }
                            if (draft.useSeparateAudioApi) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = draft.audioApiBaseUrl,
                                        onValueChange = { draft = draft.copy(audioApiBaseUrl = it); savedToast = false },
                                        label = { Text("Endpoint کانال صوت (پیش‌فرض: بخش ۱)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.audioApiKey,
                                        onValueChange = { draft = draft.copy(audioApiKey = it); savedToast = false },
                                        label = { Text("کلید API اختصاصی صوت (پیش‌فرض: بخش ۱)") },
                                        singleLine = true,
                                        visualTransformation = if (showAudioApiKey) {
                                            androidx.compose.ui.text.input.VisualTransformation.None
                                        } else {
                                            androidx.compose.ui.text.input.PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { showAudioApiKey = !showAudioApiKey }) {
                                                Icon(
                                                    if (showAudioApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Separated Persian TTS Engines (Edge-TTS vs Gemini Audio) & Future ElevenLabs Commercial Clone
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("۲. گوینده‌های فارسی (موتور ۱ و ۲ مستقل) + کلون تجاری آینده", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "موتور ۱ (edge-tts با صدای دلارا/فرید تهرانی روی گیت‌وی) کاملاً رایگان و همیشه آنلاین است. موتور ۲ (Gemini Audio بومی با responseModalities: AUDIO) کاملاً مستقل تنظیم می‌شود و هنگام خطا خودکار به edge-tts برمی‌گردد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("موتور اصلی نریشن آنلاین:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiTtsMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.aiTtsMode == mode,
                                onClick = {
                                    draft = draft.copy(aiTtsMode = mode)
                                    savedToast = false
                                },
                                label = { Text(mode.titleFa) }
                            )
                        }
                    }

                    // Engine 1: Iranian Edge-TTS
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (draft.aiTtsMode == AiTtsMode.EDGE_TTS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("موتور ۱ — گوینده فارسی سریع و رایگان (edge-tts: دلارا / فرید)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "روی /v1/audio/speech گیت‌وی داده‌یار اجرا می‌شود؛ در صورت خالی بودن فیلدهای زیر خودکار از آدرس و کلید بخش ۱ استفاده می‌کند.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = draft.edgeTtsModelName,
                                    onValueChange = { draft = draft.copy(edgeTtsModelName = it); savedToast = false },
                                    label = { Text("نام مدل (edge-tts)") },
                                    placeholder = { Text("edge-tts") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.edgeTtsBaseUrl,
                                    onValueChange = { draft = draft.copy(edgeTtsBaseUrl = it); savedToast = false },
                                    label = { Text("Endpoint مجزای Engine 1 (اختیاری)") },
                                    placeholder = { Text("https://api.dadeyarsolutions.ir/v1") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.edgeTtsApiKey,
                                    onValueChange = { draft = draft.copy(edgeTtsApiKey = it); savedToast = false },
                                    label = { Text("کلید مجزای Engine 1 (اختیاری)") },
                                    singleLine = true,
                                    visualTransformation = if (showEdgeKey) {
                                        androidx.compose.ui.text.input.VisualTransformation.None
                                    } else {
                                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showEdgeKey = !showEdgeKey }) {
                                            Icon(
                                                if (showEdgeKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text("صدای پیش‌فرض مایکروسافت (دلارا / فرید):", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EdgePersianVoice.entries.forEach { ev ->
                                    FilterChip(
                                        selected = draft.defaultEdgeVoice == ev,
                                        onClick = { draft = draft.copy(defaultEdgeVoice = ev); savedToast = false },
                                        label = { Text(ev.titleFa) }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    enabled = !testingEdgeTts,
                                    onClick = {
                                        onSaveSettings(draft)
                                        testingEdgeTts = true
                                        edgeTestMsg = null
                                        scope.launch {
                                            val r = geminiTtsService.testEdgeTts(draft)
                                            testingEdgeTts = false
                                            edgeTestOk = r.isSuccess
                                            edgeTestMsg = r.getOrElse { it.localizedMessage ?: "خطا در تست edge-tts" }
                                        }
                                    }
                                ) {
                                    if (testingEdgeTts) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تست موتور ۱ (edge-tts)")
                                }
                                edgeTestMsg?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = if (edgeTestOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    // Engine 2: Native Gemini Audio TTS
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (draft.aiTtsMode == AiTtsMode.GEMINI_AUDIO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("موتور ۲ — گوینده حرفه‌ای Gemini Audio (بومی گوگل)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "مستقیم از مدل‌های صوتی جمنای (responseModalities: [\"AUDIO\"]) روی گیت‌وی (/v1beta و /v1/relay/gemini بدون فیلترشکن) یا گوگل استفاده می‌کند و با لهجه تهرانی تنظیم شده است.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = draft.geminiTtsModelName,
                                    onValueChange = { draft = draft.copy(geminiTtsModelName = it); savedToast = false },
                                    label = { Text("مدل صوتی جمنای (Gemini Audio Model)") },
                                    placeholder = { Text("gemini-3.8-flash-tts") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.geminiTtsBaseUrl,
                                    onValueChange = { draft = draft.copy(geminiTtsBaseUrl = it); savedToast = false },
                                    label = { Text("Endpoint مجزای Gemini Audio (پیش‌فرض: بخش ۱)") },
                                    placeholder = { Text("https://api.dadeyarsolutions.ir/v1 یا گوگل مستقیم") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            val currentGeminiPool = ApiChannelResolver.resolveExplicitGeminiKeyPool(draft)
                            Text(
                                "استخر کلیدهای شخصی Gemini Audio (${currentGeminiPool.size} کلید ثبت‌شده — چرخش خودکار بدون خطا)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                "تعداد نامحدود کلید Google AI Studio (AIza... یا AQ....) اضافه کنید (یا چند کلید را باهم در خط‌های جداگانه بچسبانید)؛ با پر شدن سهمیه هر کلید، اپ بدون اعلان خطا خودکار سراغ کلید بعدی می‌رود. (خالی = استخر سرور)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = newGeminiKeysInput,
                                    onValueChange = {
                                        newGeminiKeysInput = it
                                        geminiKeyPoolNotice = null
                                        savedToast = false
                                    },
                                    label = { Text("افزودن کلید Google AI Studio جدید (یک یا چند کلید با هم)") },
                                    placeholder = { Text("AIza... / AQ.... (هر خط یا با کاما یک کلید)") },
                                    minLines = 1,
                                    maxLines = 4,
                                    visualTransformation = if (showGeminiTtsKey) {
                                        androidx.compose.ui.text.input.VisualTransformation.None
                                    } else {
                                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showGeminiTtsKey = !showGeminiTtsKey }) {
                                            Icon(
                                                if (showGeminiTtsKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = newGeminiKeysInput.isNotBlank(),
                                        onClick = {
                                            val (updated, added) = absorbPendingGeminiKeys(draft)
                                            draft = updated
                                            onSaveSettings(updated)
                                            val total = ApiChannelResolver.resolveExplicitGeminiKeyPool(updated).size
                                            geminiKeyPoolNotice = if (added > 0) {
                                                "$added کلید جدید به استخر اضافه و ذخیره شد ✅ (مجموع: $total کلید)"
                                            } else {
                                                "این کلید از قبل در استخر ثبت شده است (مجموع: $total کلید)"
                                            }
                                            savedToast = false
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("افزودن کلید به استخر")
                                    }
                                    if (currentGeminiPool.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                GeminiKeyPoolTracker.reset()
                                                val updated = draft.copy(
                                                    geminiTtsApiKey = "",
                                                    geminiTtsApiKeys = emptyList()
                                                )
                                                draft = updated
                                                onSaveSettings(updated)
                                                geminiKeyPoolNotice = "تمام کلیدهای شخصی پاک شدند (استفاده از استخر سرور)."
                                                savedToast = false
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("پاک‌سازی استخر (${currentGeminiPool.size})")
                                        }
                                    }
                                }
                                geminiKeyPoolNotice?.let { msg ->
                                    Text(
                                        msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF34D399)
                                    )
                                }
                                val discoveredTts = remember(geminiQuotaRefreshTick, geminiTestMsg) {
                                    GeminiKeyPoolTracker.getDiscoveredModels()
                                }
                                val effectiveTtsModels = remember(draft.geminiTtsModelName, discoveredTts, geminiQuotaRefreshTick) {
                                    GeminiAudioTtsService.buildModelCandidates(draft.geminiTtsModelName, discoveredTts)
                                }
                                val poolHealth = remember(currentGeminiPool, effectiveTtsModels, geminiQuotaRefreshTick, testingGeminiAudio, discoveringGeminiTtsModels) {
                                    GeminiKeyPoolTracker.inspectPoolHealth(currentGeminiPool, effectiveTtsModels)
                                }
                                if (currentGeminiPool.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "سلامت استخر کلیدها و مدل‌های جمنای: ${poolHealth.totalReadyPairs} از ${poolHealth.totalPairs} مسیر آماده" +
                                                    if (poolHealth.totalReadyPairs == 0 && poolHealth.soonestRecoverySec > 0L)
                                                        " • آزادسازی تقریبی: ${GeminiKeyPoolTracker.formatDurationFa(poolHealth.soonestRecoverySec)}"
                                                    else "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (poolHealth.totalReadyPairs > 0) Color(0xFF34D399) else Color(0xFFFBBF24)
                                            )
                                            Text(
                                                "نکته سهمیه گوگل: هر مدل Flash TTS در طرح رایگان Google Cloud روزانه ۱۰ درخواست در هر پروژه دارد (ساخت چند کلید داخل یک پروژه سهمیه را افزایش نمی‌دهد؛ برای سهمیه مستقل از پروژه‌های جداگانه کلید بگیرید). مدل پرو (2.5-pro-tts) روی حساب رایگان سهمیه ۰ دارد.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        currentGeminiPool.forEachIndexed { idx, keyItem ->
                                            val keyHealth = poolHealth.keys.getOrNull(idx)
                                            val inCooldown = keyHealth?.keyInCooldown == true || GeminiKeyPoolTracker.isKeyInCooldown(keyItem)
                                            val readyCount = keyHealth?.readyModels ?: 0
                                            val totalCount = keyHealth?.totalModels ?: effectiveTtsModels.size
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    when {
                                                        inCooldown || readyCount == 0 -> Color(0xFFF59E0B).copy(alpha = 0.55f)
                                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                    }
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                "#${idx + 1} • ${if (showGeminiTtsKey) keyItem else ApiChannelResolver.maskApiKey(keyItem)}",
                                                                style = MaterialTheme.typography.bodyMedium
                                                            )
                                                            val keyStatusText = when {
                                                                inCooldown -> "کلید موقتاً در استراحت (${GeminiKeyPoolTracker.formatDurationFa(keyHealth?.cooldownRemainingSec ?: 0L)})"
                                                                readyCount > 0 -> "$readyCount از $totalCount مدل آماده ✅"
                                                                else -> "تمام مدل‌های این کلید در سهمیه پر یا رایگان-صفر است"
                                                            }
                                                            Text(
                                                                keyStatusText,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (!inCooldown && readyCount > 0) Color(0xFF34D399) else Color(0xFFFBBF24)
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val nextList = currentGeminiPool.filterIndexed { i, _ -> i != idx }
                                                                GeminiKeyPoolTracker.reset()
                                                                geminiQuotaRefreshTick++
                                                                val updated = draft.copy(
                                                                    geminiTtsApiKeys = nextList,
                                                                    geminiTtsApiKey = nextList.firstOrNull().orEmpty()
                                                                )
                                                                draft = updated
                                                                onSaveSettings(updated)
                                                                geminiKeyPoolNotice = "کلید #${idx + 1} حذف شد (باقی‌مانده: ${nextList.size} کلید)"
                                                            }
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Delete,
                                                                contentDescription = "حذف کلید",
                                                                tint = MaterialTheme.colorScheme.error
                                                            )
                                                        }
                                                    }
                                                    keyHealth?.let { kh ->
                                                        FlowRow(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            kh.modelStates.forEach { ms ->
                                                                val shortName = ms.model.removePrefix("gemini-")
                                                                val (badge, badgeColor) = when (ms.status) {
                                                                    GeminiModelQuotaState.QuotaHealth.READY -> "آماده" to Color(0xFF34D399)
                                                                    GeminiModelQuotaState.QuotaHealth.SHORT_COOLDOWN ->
                                                                        "${ms.retryRemainingSec}s" to Color(0xFFFBBF24)
                                                                    GeminiModelQuotaState.QuotaHealth.DAILY_EXHAUSTED ->
                                                                        "روزانه پر (${GeminiKeyPoolTracker.formatDurationFa(ms.retryRemainingSec)})" to Color(0xFFF87171)
                                                                    GeminiModelQuotaState.QuotaHealth.ZERO_LIMIT ->
                                                                        "غیرفعال رایگان" to MaterialTheme.colorScheme.onSurfaceVariant
                                                                }
                                                                Text(
                                                                    "$shortName: $badge",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = badgeColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                effectiveTtsModels.forEach { m ->
                                    FilterChip(
                                        selected = draft.geminiTtsModelName.equals(m, ignoreCase = true),
                                        onClick = { draft = draft.copy(geminiTtsModelName = m); savedToast = false },
                                        label = { Text(m) }
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    enabled = !discoveringGeminiTtsModels && !testingGeminiAudio,
                                    onClick = {
                                        val (updated, _) = absorbPendingGeminiKeys(draft)
                                        draft = updated
                                        onSaveSettings(updated)
                                        discoveringGeminiTtsModels = true
                                        scope.launch {
                                            val disc = geminiTtsService.discoverGeminiAudioModels(updated)
                                            discoveringGeminiTtsModels = false
                                            geminiQuotaRefreshTick++
                                            if (disc.isSuccess) {
                                                val list = disc.getOrThrow()
                                                geminiKeyPoolNotice = "${list.size} مدل زنده TTS از سرور گوگل کشف شد: ${list.joinToString("، ")}"
                                            } else {
                                                geminiKeyPoolNotice = disc.exceptionOrNull()?.localizedMessage
                                            }
                                        }
                                    }
                                ) {
                                    Text(if (discoveringGeminiTtsModels) "در حال کشف مدل‌ها..." else "کشف خودکار مدل‌های فعال TTS")
                                }
                                TextButton(
                                    onClick = {
                                        GeminiKeyPoolTracker.reset()
                                        geminiQuotaRefreshTick++
                                        geminiKeyPoolNotice = "حافظه محدودیت‌های موقت و روزانه کلیدها بازنشانی شد ✅"
                                    }
                                ) {
                                    Text("بازنشانی حافظه سهمیه")
                                }
                            }
                            com.dadeyar.studio.ui.components.GeminiGenderAndVoiceSelector(
                                selectedGeminiVoice = draft.defaultGeminiVoice,
                                onGeminiVoiceSelected = { draft = draft.copy(defaultGeminiVoice = it); savedToast = false },
                                voiceSectionLabel = "صدای پیش‌فرض Gemini Audio:"
                            )
                            Text("لحن پیش‌فرض Gemini Audio:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VoiceMood.entries.forEach { m ->
                                    FilterChip(
                                        selected = draft.defaultGeminiMood == m,
                                        onClick = { draft = draft.copy(defaultGeminiMood = m); savedToast = false },
                                        label = { Text(m.titleFa) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "عبور از رله امن گیت‌وی (/v1/relay/gemini بدون فیلترشکن)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "با وارد کردن کلید شخصی (AIza... / AQ....) یا فعال‌سازی این گزینه، کلید گوگل بدون فیلترشکن از سرور داده‌یار عبور می‌کند.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = draft.geminiTtsUseGatewayRelay,
                                    onCheckedChange = { draft = draft.copy(geminiTtsUseGatewayRelay = it); savedToast = false }
                                )
                            }
                            Text(
                                "موتور ۲ (Gemini Audio) و موتور ۱ (مایکروسافت Edge-TTS) کاملاً مستقل هستند و سوییچ خودکار بین آن‌ها غیرفعال است تا صدای خروجی همیشه دقیقاً مطابق انتخاب شما تولید شود.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("صدای پیش‌فرض مایکروسافت (دلارا / فرید):", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EdgePersianVoice.entries.forEach { ev ->
                                    FilterChip(
                                        selected = draft.defaultEdgeVoice == ev,
                                        onClick = { draft = draft.copy(defaultEdgeVoice = ev); savedToast = false },
                                        label = { Text(ev.titleFa) }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    enabled = !testingGeminiAudio,
                                    onClick = {
                                        val (updated, _) = absorbPendingGeminiKeys(draft)
                                        draft = updated
                                        onSaveSettings(updated)
                                        testingGeminiAudio = true
                                        geminiTestMsg = null
                                        scope.launch {
                                            val r = geminiTtsService.testGeminiAudio(updated)
                                            testingGeminiAudio = false
                                            geminiQuotaRefreshTick++
                                            geminiTestOk = r.isSuccess
                                            geminiTestMsg = r.getOrElse { it.localizedMessage ?: "خطا در تست Gemini Audio" }
                                        }
                                    }
                                ) {
                                    if (testingGeminiAudio) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تست موتور ۲ (Gemini Audio)")
                                }
                                geminiTestMsg?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = if (geminiTestOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    // Commercial ElevenLabs Voice Cloning (Future / Key-based)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("کلون صدای تجاری و لب‌خوانی (ElevenLabs API — آینده / کلیددار)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "در صورت وارد کردن کلید ElevenLabs، استودیوی کلون صدا و دوبله از صدای ذخیره‌شده خزانه مستقیماً روی سرویس رسمی ElevenLabs استفاده می‌کنند (در غیر این صورت خودکار با edge-tts تولید می‌شود).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = draft.elevenLabsApiKey,
                                    onValueChange = { draft = draft.copy(elevenLabsApiKey = it); savedToast = false },
                                    label = { Text("کلید ElevenLabs API (xi-api-key)") },
                                    placeholder = { Text("sk_...") },
                                    singleLine = true,
                                    visualTransformation = if (showElevenLabsKey) {
                                        androidx.compose.ui.text.input.VisualTransformation.None
                                    } else {
                                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showElevenLabsKey = !showElevenLabsKey }) {
                                            Icon(
                                                if (showElevenLabsKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.elevenLabsBaseUrl,
                                    onValueChange = { draft = draft.copy(elevenLabsBaseUrl = it); savedToast = false },
                                    label = { Text("Endpoint ElevenLabs (پیش‌فرض: https://api.elevenlabs.io/v1)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = draft.elevenLabsModelId,
                                    onValueChange = { draft = draft.copy(elevenLabsModelId = it); savedToast = false },
                                    label = { Text("مدل ElevenLabs (پیش‌فرض: eleven_multilingual_v2)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("عبور ElevenLabs از رله گیت‌وی (بدون فیلترشکن)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = draft.elevenLabsUseGatewayRelay,
                                    onCheckedChange = { draft = draft.copy(elevenLabsUseGatewayRelay = it); savedToast = false }
                                )
                            }
                            Text("صدای پیش‌فرض مایکروسافت (دلارا / فرید):", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EdgePersianVoice.entries.forEach { ev ->
                                    FilterChip(
                                        selected = draft.defaultEdgeVoice == ev,
                                        onClick = { draft = draft.copy(defaultEdgeVoice = ev); savedToast = false },
                                        label = { Text(ev.titleFa) }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    enabled = !testingElevenLabs && draft.elevenLabsApiKey.isNotBlank(),
                                    onClick = {
                                        onSaveSettings(draft)
                                        testingElevenLabs = true
                                        elevenLabsTestMsg = null
                                        scope.launch {
                                            val r = elevenLabsService.testConnection(draft)
                                            testingElevenLabs = false
                                            elevenLabsTestOk = r.isSuccess
                                            elevenLabsTestMsg = r.getOrElse { it.localizedMessage ?: "خطا در تست ElevenLabs" }
                                        }
                                    }
                                ) {
                                    if (testingElevenLabs) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تست اتصال ElevenLabs")
                                }
                                elevenLabsTestMsg?.let { msg ->
                                    Text(msg, style = MaterialTheme.typography.bodySmall, color = if (elevenLabsTestOk) Color(0xFF34D399) else MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    // Offline Android TTS Status Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("وضعیت گوینده آفلاین اندروید (فالبک اضطراری ۰ مگابایت)", style = MaterialTheme.typography.titleSmall)
                            val stText = when (offlineTtsStatus) {
                                OfflineTtsStatus.READY -> "بسته زبان فارسی گوینده آفلاین روی دستگاه آماده است ✅"
                                OfflineTtsStatus.MISSING_PERSIAN_PACK -> "بسته صدای فارسی در Google TTS اندروید نصب نیست (هنگام اینترنت، از edge-tts استفاده کنید یا بسته را از تنظیمات اندروید دانلود کنید)."
                                OfflineTtsStatus.ENGINE_UNAVAILABLE -> "موتور TTS سیستم روی دستگاه در دسترس نیست."
                                null -> "در حال بررسی..."
                            }
                            Text(stText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { OfflineAndroidTtsEngine.openAndroidTtsSettings(context) }) {
                                Text("باز کردن تنظیمات TTS اندروید")
                            }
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
                    Text("۳. پیش‌فرض‌های پروژه، زمان‌بندی صدا/سکانس، زیرنویس و برند", style = MaterialTheme.typography.titleLarge)

                    // Manual Voice-to-Scene Start Sync Controls (Requirement #6)
                    val offsetSign = if (draft.audioSceneLeadOffsetSec > 0.005f) "+" else ""
                    Text(
                        "تنظیم دستی تاخیر/تقدم شروع صوت گوینده نسبت به شروع سکانس: ${offsetSign}${"%.2f".format(draft.audioSceneLeadOffsetSec)} ثانیه",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        "مقدار ۰ = همزمانی کامل در لحظه ورود سکانس (منفی = شروع صوت کمی زودتر، مثبت = کمی بعد از ورود سکانس).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = draft.audioSceneLeadOffsetSec.coerceIn(-0.40f, 0.50f),
                        onValueChange = { draft = draft.copy(audioSceneLeadOffsetSec = it); savedToast = false },
                        valueRange = -0.40f..0.50f
                    )
                    Text(
                        "زمان مکث و اطمینان بعد از اتمام صحبت گوینده در هر سکانس: ${"%.2f".format(draft.scenePostAudioPadSec)} ثانیه",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = draft.scenePostAudioPadSec.coerceIn(0.05f, 1.00f),
                        onValueChange = { draft = draft.copy(scenePostAudioPadSec = it); savedToast = false },
                        valueRange = 0.05f..1.00f
                    )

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
        }
    }
}
