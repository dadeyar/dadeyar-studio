package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EdgePersianVoice
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.GeminiVoice
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.data.VoiceEffectPreset
import com.dadeyar.studio.data.VoiceMood
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.FlowDownloadsHelper
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.RecentDeviceVideo
import com.dadeyar.studio.engine.VoiceEffectsProcessor
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import com.dadeyar.studio.ui.components.InlineVideoPreviewCard
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommercialShotInspector(
    settings: AppSettings,
    storage: StudioStorage,
    project: StudioProject,
    selectedScene: SceneItem,
    selSceneIdx: Int,
    rawDur: Float,
    curStart: Float,
    curEnd: Float,
    character: CharacterPreset?,
    environment: EnvironmentPreset?,
    product: ProductAsset?,
    voiceProfiles: List<SavedVoiceProfile>,
    scenarioEngine: CommercialScenarioEngine,
    workflows: StudioAiWorkflows,
    lipSyncReplacer: LipSyncVoiceReplacer,
    onUpdate: (StudioProject) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onPickVideoClip: () -> Unit,
    onOpenShotGenerator: (VideoGenSource) -> Unit,
    onVoiceUpdated: () -> Unit,
    onShowMessage: (String) -> Unit,
    requestedTabOverride: Pair<Int, Int>? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(project.id) { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(requestedTabOverride) {
        requestedTabOverride?.first?.let { target ->
            if (target in 0..2) activeTab = target
        }
    }
    var recentDownloadsDialogOpen by remember { mutableStateOf(false) }
    var recentVideos by remember { mutableStateOf<List<RecentDeviceVideo>>(emptyList()) }
    var skillVideosDialogOpen by remember { mutableStateOf(false) }
    val skillSampleBank = remember(context) {
        com.dadeyar.studio.motion.storage.CreativeLibraryStorage(context).loadSkillSampleVideos()
    }
    var checkingQuality by remember { mutableStateOf(false) }
    var showFlowPrompt by remember { mutableStateOf(false) }
    var diacritizing by remember { mutableStateOf(false) }

    val linkedVoice = character?.linkedVoiceProfileId?.takeIf { id -> voiceProfiles.any { it.id == id } }
    var selectedProfileId by remember(character?.id, voiceProfiles.size) {
        mutableStateOf(
            selectedScene.selectedVoiceProfileId?.takeIf { id -> voiceProfiles.any { it.id == id } }
                ?: linkedVoice
                ?: voiceProfiles.firstOrNull()?.id.orEmpty()
        )
    }
    var replacingVoice by remember { mutableStateOf(false) }
    var directTtsEngine by remember(selectedScene.id, settings.aiTtsMode) { mutableStateOf(settings.aiTtsMode) }
    var directEdgeVoice by remember(selectedScene.id, settings.defaultEdgeVoice) { mutableStateOf(settings.defaultEdgeVoice) }
    var directNarratorVoice by remember(selectedScene.id, settings.defaultGeminiVoice) { mutableStateOf(settings.defaultGeminiVoice) }
    var directNarratorMood by remember(selectedScene.id, settings.defaultGeminiMood) { mutableStateOf(settings.defaultGeminiMood) }
    val directTtsService = remember { GeminiTtsService() }
    val voicePreviewPlayer = remember { PreviewAudioPlayer() }
    var playingConvertedVoice by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose { voicePreviewPlayer.stop() }
    }

    val quickVoicePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val out = File(storage.mediaDir("voice_profiles"), "profile_${System.currentTimeMillis()}.wav")
            AudioDecoder.decodeUriToMono44100Wav(context, uri, out).onSuccess { dur ->
                val prof = SavedVoiceProfile(
                    name = "صدای کلون (${"%.0f".format(dur)}s)",
                    refAudioPath = out.absolutePath
                )
                onVoiceProfilesChanged(storage.upsertVoiceProfile(prof))
                selectedProfileId = prof.id
                onShowMessage("صدا به مخزن اضافه شد ✅")
            }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در افزودن صدا") }
        }
    }

    val directReplaceAudioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val outWav = File(storage.mediaDir("lip_sync_voice"), "picked_${selSceneIdx}_${System.currentTimeMillis()}.wav")
            AudioDecoder.decodeUriToMono44100Wav(context, uri, outWav).onSuccess { dur ->
                val list = project.scenes.toMutableList()
                list[selSceneIdx] = selectedScene.copy(
                    convertedVoiceWavPath = outWav.absolutePath,
                    convertedVoiceMethodFa = "فایل صوتی دستگاه (${"%.1f".format(dur)}s)",
                    audioChoice = SceneAudioChoice.CUSTOM_VOICEOVER
                )
                onUpdate(project.copy(scenes = list))
                onVoiceUpdated()
                onShowMessage("صدای شات ${selSceneIdx + 1} از فایل دستگاه جایگزین شد ✅ (${"%.1f".format(dur)}s)")
            }.onFailure { err ->
                onShowMessage(err.localizedMessage ?: "خطا در تبدیل فایل صوتی انتخاب‌شده")
            }
        }
    }

    ToolSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ویرایشگر شات ${selSceneIdx + 1}: ${selectedScene.title}", style = MaterialTheme.typography.titleMedium)
                HelpInfoButton(HelpTopic.VIDEO_4_METHODS)
            }
        }

        val tabs = listOf("🎬 ویدئو و برش", "📝 دیالوگ و سناریو", "🎙️ صدا و لب‌خوانی")
        TabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.background) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(label, maxLines = 1) }
                )
            }
        }

        when (activeTab) {
            0 -> {
                val hasClip = selectedScene.renderedClipPath.isNotBlank() && File(selectedScene.renderedClipPath).exists()
                val prompt = selectedScene.flowShotPromptEn.ifBlank {
                    CommercialScenarioEngine.buildFlowShotPrompt(
                        shotIndex = selSceneIdx + 1,
                        aspectRatio = project.aspectRatio,
                        characterDesc = character?.flowPromptEn.orEmpty(),
                        environmentDesc = environment?.flowPromptEn.orEmpty(),
                        productName = product?.name ?: project.name,
                        visualActionEn = selectedScene.visualActionEn.ifBlank { "Medium shot presenting the product warmly" },
                        dialogueFaDiacritized = selectedScene.dialogueFaDiacritized,
                        voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTooltip("ساخت ویدئوی این شات با ۳ موتور (آفلاین از عکس Ken Burns، قالب موشن، یا Video API تجاری)") {
                        Button(onClick = { onOpenShotGenerator(settings.defaultVideoGenSource) }) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ساخت ویدئوی شات", color = Color.Black)
                        }
                    }
                    StudioTooltip("درج سریع یک سکانس موشن‌گرافیک فارسی ۱۰۲ قالبه بین شات‌های تبلیغ") {
                        OutlinedButton(onClick = { onOpenShotGenerator(VideoGenSource.OFFLINE_MOTION_TEMPLATE) }) {
                            Text("+ شات موشن‌گرافیک")
                        }
                    }
                    StudioTooltip("انتخاب آخرین ویدئوهای دانلودشده از Google Flow در پوشه Downloads") {
                        OutlinedButton(onClick = {
                            scope.launch {
                                recentVideos = FlowDownloadsHelper.getRecentVideos(context, limit = 10)
                                recentDownloadsDialogOpen = true
                            }
                        }) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("از دانلودها")
                        }
                    }
                    StudioTooltip("بارگذاری فایل ویدئو MP4 از حافظه دستگاه") {
                        OutlinedButton(onClick = onPickVideoClip) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (hasClip) "تعویض فایل" else "فایل MP4")
                        }
                    }
                    if (skillSampleBank.isNotEmpty()) {
                        StudioTooltip("انتخاب از بانک ویدئوهای نمونه ذخیره‌شده در کارگاه مهارت") {
                            OutlinedButton(onClick = { skillVideosDialogOpen = true }) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("بانک ویدئوهای مهارت (${skillSampleBank.size})")
                            }
                        }
                    }
                    StudioTooltip("باز کردن سایت Google Flow در مرورگر دستگاه") {
                        OutlinedButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://flow.google.com")))
                            }.onFailure { onShowMessage("مرورگر باز نشد.") }
                        }) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Google Flow")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioTooltip("نمایش یا ویرایش پرامپت انگلیسی آماده برای Google Flow") {
                        TextButton(onClick = { showFlowPrompt = !showFlowPrompt }) {
                            Text(if (showFlowPrompt) "بستن پرامپت Flow" else "مشاهده/ویرایش پرامپت Flow")
                        }
                    }
                    StudioTooltipIconButton(
                        tooltipFa = "کپی سریع پرامپت انگلیسی این شات",
                        onClick = {
                            clipboard.setText(AnnotatedString(prompt))
                            onShowMessage("پرامپت شات ${selSceneIdx + 1} کپی شد ✅")
                        }
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "کپی پرامپت", modifier = Modifier.size(18.dp))
                    }
                }

                if (showFlowPrompt) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { p ->
                            val list = project.scenes.toMutableList().also { it[selSceneIdx] = selectedScene.copy(flowShotPromptEn = p) }
                            onUpdate(project.copy(scenes = list))
                        },
                        label = { Text("پرامپت انگلیسی شات (برای Google Flow یا AI)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (hasClip) {
                    InlineVideoPreviewCard(
                        videoPath = selectedScene.renderedClipPath,
                        titleFa = "پیش‌نمایش شات ${selSceneIdx + 1}: ${selectedScene.title}",
                        onRegenerate = { onOpenShotGenerator(settings.defaultVideoGenSource) },
                        onDelete = {
                            val list = project.scenes.toMutableList().also {
                                it[selSceneIdx] = selectedScene.copy(
                                    renderedClipPath = "",
                                    isCompletedInFlow = false,
                                    qualityPassed = null,
                                    qualityCheckNote = ""
                                )
                            }
                            onUpdate(project.copy(scenes = list))
                            onVoiceUpdated()
                            onShowMessage("کلیپ شات ${selSceneIdx + 1} حذف شد.")
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "فایل متصل: ${File(selectedScene.renderedClipPath).name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF34D399),
                            modifier = Modifier.weight(1f)
                        )
                        StudioTooltip("بررسی کیفیت تصویر، شباهت کاراکتر و سلامت محصول با هوش مصنوعی") {
                            OutlinedButton(
                                enabled = !checkingQuality,
                                onClick = {
                                    scope.launch {
                                        checkingQuality = true
                                        val res = scenarioEngine.inspectFlowClipQuality(
                                            context = context,
                                            settings = settings,
                                            clipFile = File(selectedScene.renderedClipPath),
                                            characterSummary = character?.appearanceSummaryFa.orEmpty(),
                                            productName = product?.name ?: project.name
                                        )
                                        checkingQuality = false
                                        res.onSuccess { qc ->
                                            val list = project.scenes.toMutableList().also {
                                                it[selSceneIdx] = selectedScene.copy(qualityPassed = qc.passed, qualityCheckNote = qc.noteFa)
                                            }
                                            onUpdate(project.copy(scenes = list))
                                        }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در کنترل کیفیت") }
                                    }
                                }
                            ) {
                                if (checkingQuality) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("کنترل کیفیت AI")
                            }
                        }
                    }

                    if (selectedScene.qualityCheckNote.isNotBlank()) {
                        Text(
                            selectedScene.qualityCheckNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedScene.qualityPassed == true) Color(0xFF6EE7B7) else Color(0xFFFBBF24)
                        )
                    }
                }

                Text(
                    "برش شروع و پایان (طول موثر: ${"%.1f".format(curEnd - curStart)} ثانیه از ${"%.1f".format(rawDur)}s):",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("شروع: ${"%.1f".format(curStart)}s", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = curStart,
                            onValueChange = { s ->
                                val safeS = s.coerceIn(0f, (curEnd - 0.8f).coerceAtLeast(0f))
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(trimStartSec = safeS, trimEndSec = curEnd)
                                onUpdate(project.copy(scenes = list))
                            },
                            valueRange = 0f..(rawDur - 0.8f).coerceAtLeast(0.1f)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("پایان: ${"%.1f".format(curEnd)}s", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = curEnd,
                            onValueChange = { e ->
                                val safeE = e.coerceIn((curStart + 0.8f).coerceAtMost(rawDur), rawDur)
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(trimStartSec = curStart, trimEndSec = safeE)
                                onUpdate(project.copy(scenes = list))
                            },
                            valueRange = 0.8f..rawDur
                        )
                    }
                }
                if (curStart > 0.05f || curEnd < rawDur - 0.05f) {
                    OutlinedButton(onClick = {
                        val list = project.scenes.toMutableList()
                        list[selSceneIdx] = selectedScene.copy(trimStartSec = 0f, trimEndSec = 0f)
                        onUpdate(project.copy(scenes = list))
                    }) { Text("حذف برش (بازگشت به طول کامل)") }
                }
            }

            1 -> {
                val words = CommercialScenarioEngine.countPersianWords(selectedScene.dialogueFaDiacritized)
                val limit = CommercialScenarioEngine.wordCountLimitForShot(selectedScene.hasAction)
                val wordStatusColor = if (words == 0 || words in limit) Color(0xFF34D399) else Color(0xFFFBBF24)

                OutlinedTextField(
                    value = selectedScene.title,
                    onValueChange = { t ->
                        val list = project.scenes.toMutableList()
                        list[selSceneIdx] = selectedScene.copy(title = t)
                        onUpdate(project.copy(scenes = list))
                    },
                    label = { Text("عنوان شات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("همراه با اکشن/حرکت محصول در شات (محدودیت ۶–۸ کلمه)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = selectedScene.hasAction,
                        onCheckedChange = { act ->
                            val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                                shotIndex = selSceneIdx + 1,
                                aspectRatio = project.aspectRatio,
                                characterDesc = character?.flowPromptEn.orEmpty(),
                                environmentDesc = environment?.flowPromptEn.orEmpty(),
                                productName = product?.name ?: project.name,
                                visualActionEn = selectedScene.visualActionEn,
                                dialogueFaDiacritized = selectedScene.dialogueFaDiacritized,
                                voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                            )
                            val list = project.scenes.toMutableList().also {
                                it[selSceneIdx] = selectedScene.copy(hasAction = act, flowShotPromptEn = updatedPrompt)
                            }
                            onUpdate(project.copy(scenes = list))
                        }
                    )
                }

                OutlinedTextField(
                    value = selectedScene.dialogueFaDiacritized,
                    onValueChange = { d ->
                        val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                            shotIndex = selSceneIdx + 1,
                            aspectRatio = project.aspectRatio,
                            characterDesc = character?.flowPromptEn.orEmpty(),
                            environmentDesc = environment?.flowPromptEn.orEmpty(),
                            productName = product?.name ?: project.name,
                            visualActionEn = selectedScene.visualActionEn,
                            dialogueFaDiacritized = d,
                            voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                        )
                        val list = project.scenes.toMutableList().also {
                            it[selSceneIdx] = selectedScene.copy(dialogueFaDiacritized = d, flowShotPromptEn = updatedPrompt)
                        }
                        onUpdate(project.copy(scenes = list))
                    },
                    label = { Text("متن دیالوگ / زیرنویس فارسی (با اعراب)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "تعداد کلمه: $words (بازه پیشنهادی: ${limit.first} تا ${limit.last})",
                        style = MaterialTheme.typography.labelSmall,
                        color = wordStatusColor
                    )
                    StudioTooltip("اضافه‌کردن اعراب کامل فارسی با هوش مصنوعی برای تلفظ دقیق گوینده") {
                        OutlinedButton(
                            enabled = selectedScene.dialogueFaDiacritized.isNotBlank() && !diacritizing,
                            onClick = {
                                scope.launch {
                                    diacritizing = true
                                    val res = workflows.diacritizePersianForSpeech(settings, selectedScene.dialogueFaDiacritized)
                                    diacritizing = false
                                    res.onSuccess { diacritized ->
                                        val d = diacritized.trim()
                                        val updatedPrompt = CommercialScenarioEngine.buildFlowShotPrompt(
                                            shotIndex = selSceneIdx + 1,
                                            aspectRatio = project.aspectRatio,
                                            characterDesc = character?.flowPromptEn.orEmpty(),
                                            environmentDesc = environment?.flowPromptEn.orEmpty(),
                                            productName = product?.name ?: project.name,
                                            visualActionEn = selectedScene.visualActionEn,
                                            dialogueFaDiacritized = d,
                                            voiceModeIsFlowLipSync = project.voiceModeIsFlowLipSync
                                        )
                                        val list = project.scenes.toMutableList().also {
                                            it[selSceneIdx] = selectedScene.copy(dialogueFaDiacritized = d, flowShotPromptEn = updatedPrompt)
                                        }
                                        onUpdate(project.copy(scenes = list))
                                        onShowMessage("اعراب‌گذاری انجام شد ✅")
                                    }.onFailure { onShowMessage(it.localizedMessage ?: "خطا در اعراب‌گذاری") }
                                }
                            }
                        ) {
                            if (diacritizing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(4.dp))
                            }
                            Text("اعراب‌گذاری هوشمند")
                        }
                    }
                }
            }

            2 -> {
                val clipExists = selectedScene.renderedClipPath.isNotBlank() && File(selectedScene.renderedClipPath).exists()
                val hasConverted = selectedScene.convertedVoiceWavPath.isNotBlank() && File(selectedScene.convertedVoiceWavPath).exists()

                Text("منبع صدای این شات:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SceneAudioChoice.entries.forEach { ch ->
                        FilterChip(
                            selected = selectedScene.audioChoice == ch,
                            onClick = {
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(audioChoice = ch)
                                onUpdate(project.copy(scenes = list))
                                onVoiceUpdated()
                            },
                            label = { Text(ch.titleFa) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مخزن صداهای کلون‌شده:", style = MaterialTheme.typography.labelLarge)
                    StudioTooltip("افزودن فایل صوتی جدید از حافظه دستگاه به مخزن صداها") {
                        OutlinedButton(onClick = { quickVoicePicker.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("افزودن فایل صدا")
                        }
                    }
                }

                if (voiceProfiles.isEmpty()) {
                    Text(
                        "هنوز صدایی در مخزن ذخیره نکرده‌اید (از دکمه‌ی بالا یا استودیوی کلون صدا یک نمونه صدا اضافه کنید).",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFBBF24)
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        voiceProfiles.forEach { vp ->
                            FilterChip(
                                selected = selectedProfileId == vp.id,
                                onClick = { selectedProfileId = vp.id },
                                label = { Text(vp.name) }
                            )
                        }
                    }

                    if (clipExists) {
                        val activeProfile = voiceProfiles.firstOrNull { it.id == selectedProfileId } ?: voiceProfiles.first()
                        StudioTooltip("تبدیل صدای کلیپ یا تولید گویندگی با ElevenLabs (یا پشتیبانی خودکار گوینده ایرانی)") {
                            Button(
                                enabled = !replacingVoice,
                                onClick = {
                                    scope.launch {
                                        replacingVoice = true
                                        val outWav = File(storage.mediaDir("lip_sync_voice"), "conv_${selSceneIdx}_${System.currentTimeMillis()}.wav")
                                        val res = lipSyncReplacer.replaceClipVoice(
                                            settings = settings,
                                            flowClipFile = File(selectedScene.renderedClipPath),
                                            dialogueTextDiacritized = selectedScene.dialogueFaDiacritized,
                                            targetVoiceSampleWav = File(activeProfile.refAudioPath),
                                            targetVoiceName = activeProfile.name,
                                            targetElevenLabsVoiceId = activeProfile.elevenLabsVoiceId,
                                            workDir = storage.mediaDir("lip_sync_work"),
                                            outWavFile = outWav,
                                            useSeparateVoiceover = (selectedScene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER),
                                            preferredEngineOverride = directTtsEngine,
                                            voiceConfigOverride = VoiceConfig(
                                                edgeVoice = directEdgeVoice,
                                                geminiVoice = directNarratorVoice,
                                                mood = directNarratorMood
                                            )
                                        )
                                        replacingVoice = false
                                        res.onSuccess { r ->
                                            val list = project.scenes.toMutableList()
                                            list[selSceneIdx] = selectedScene.copy(
                                                convertedVoiceWavPath = r.outputWavFile.absolutePath,
                                                convertedVoiceMethodFa = r.methodLabelFa,
                                                selectedVoiceProfileId = activeProfile.id,
                                                audioChoice = if (selectedScene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER) {
                                                    SceneAudioChoice.CUSTOM_VOICEOVER
                                                } else {
                                                    SceneAudioChoice.CLONED_SYNCED
                                                }
                                            )
                                            onUpdate(project.copy(scenes = list))
                                            onVoiceUpdated()
                                            onShowMessage("صدای شات ${selSceneIdx + 1} جایگزین شد ✅ (${r.methodLabelFa})")
                                        }.onFailure { err ->
                                            onShowMessage(err.localizedMessage ?: "خطا در جایگزینی صدا")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (replacingVoice) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                                } else {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (selectedScene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER) {
                                        "ساخت صدای گوینده جداگانه با صدای کلون‌شده"
                                    } else {
                                        "تبدیل صدا با حفظ لب‌خوانی"
                                    },
                                    color = Color.Black
                                )
                            }
                        }
                    } else {
                        Text(
                            "برای تبدیل صدای لب‌خوانی، ابتدا در تب «ویدئو و برش» یک کلیپ برای این شات بسازید یا انتخاب کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Direct Persian Narrator TTS (cleanly separated between Edge-TTS & Gemini Audio)
                Text("تولید مستقیم صدای گوینده فارسی (بدون کلون):", style = MaterialTheme.typography.labelLarge)
                TtsEngineAndVoiceSelector(
                    showEngineToggle = true,
                    selectedEngine = directTtsEngine,
                    onEngineSelected = { directTtsEngine = it },
                    selectedEdgeVoice = directEdgeVoice,
                    onEdgeVoiceSelected = { directEdgeVoice = it },
                    selectedGeminiVoice = directNarratorVoice,
                    onGeminiVoiceSelected = { directNarratorVoice = it },
                    selectedMood = directNarratorMood,
                    onMoodSelected = { directNarratorMood = it },
                    geminiFallbackToEdgeEnabled = settings.geminiTtsFallbackToEdge
                )
                OutlinedButton(
                    enabled = !replacingVoice && selectedScene.dialogueFaDiacritized.isNotBlank(),
                    onClick = {
                        scope.launch {
                            replacingVoice = true
                            val outWav = File(storage.mediaDir("lip_sync_voice"), "tts_${selSceneIdx}_${System.currentTimeMillis()}.wav")
                            val res = directTtsService.synthesizeSpeechDetailed(
                                settings = settings,
                                text = selectedScene.dialogueFaDiacritized,
                                voiceConfig = VoiceConfig(
                                    edgeVoice = directEdgeVoice,
                                    geminiVoice = directNarratorVoice,
                                    mood = directNarratorMood
                                ),
                                outWavFile = outWav,
                                preferredModeOverride = directTtsEngine
                            )
                            replacingVoice = false
                            res.onSuccess { outcome ->
                                val methodLabel = if (outcome.activeEngine == AiTtsMode.GEMINI_AUDIO) {
                                    "Gemini Audio (${directNarratorVoice.titleFa} • ${directNarratorMood.titleFa})"
                                } else if (outcome.fellBackToEdge) {
                                    "Edge-TTS (فالبک خودکار پس از نبود Gemini Audio)"
                                } else {
                                    "مایکروسافت Edge-TTS (${directEdgeVoice.titleFa})"
                                }
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(
                                    convertedVoiceWavPath = outWav.absolutePath,
                                    convertedVoiceMethodFa = methodLabel,
                                    audioChoice = SceneAudioChoice.CUSTOM_VOICEOVER
                                )
                                onUpdate(project.copy(scenes = list))
                                onVoiceUpdated()
                                onShowMessage("صدای شات ${selSceneIdx + 1} با $methodLabel ساخته شد ✅ (${"%.1f".format(outcome.durationSec)}s)")
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "خطا در تولید صدای گوینده شات")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (directTtsEngine == AiTtsMode.GEMINI_AUDIO) {
                            "تولید با گوگل Gemini Audio (${directNarratorVoice.titleFa})"
                        } else {
                            "تولید با مایکروسافت Edge-TTS (${directEdgeVoice.titleFa})"
                        }
                    )
                }
                OutlinedButton(
                    enabled = !replacingVoice,
                    onClick = { directReplaceAudioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("جایگزینی صدا با فایل ضبط‌شده از دستگاه (WAV/MP3)")
                }

                if (hasConverted) {
                    var editSpeed by remember(selectedScene.id, selectedScene.voiceSpeed) { mutableFloatStateOf(selectedScene.voiceSpeed) }
                    var editEffect by remember(selectedScene.id, selectedScene.voiceEffect) { mutableStateOf(selectedScene.voiceEffect) }

                    if (clipExists) {
                        OutlinedButton(
                            onClick = { directReplaceAudioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("جایگزینی صدا با فایل صوتی از دستگاه")
                        }
                    }

                    Text("روش انجام‌شده: ${selectedScene.convertedVoiceMethodFa}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                    val offSign = if (selectedScene.voiceStartOffsetSec > 0.005f) "+" else ""
                    Text("تاخیر/تقدم شروع صدای این شات: ${offSign}${"%.2f".format(selectedScene.voiceStartOffsetSec)}s", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = selectedScene.voiceStartOffsetSec.coerceIn(-0.40f, 1.50f),
                        onValueChange = { off ->
                            val list = project.scenes.toMutableList().also {
                                it[selSceneIdx] = selectedScene.copy(voiceStartOffsetSec = off)
                            }
                            onUpdate(project.copy(scenes = list))
                        },
                        valueRange = -0.40f..1.50f
                    )
                    Text("سرعت پخش صدا: ${"%.2f".format(editSpeed)}x", style = MaterialTheme.typography.bodySmall)
                    Slider(value = editSpeed, onValueChange = { editSpeed = it }, valueRange = 0.75f..1.50f)

                    Text("افکت صوتی شات:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoiceEffectPreset.entries.forEach { fx ->
                            FilterChip(
                                selected = editEffect == fx,
                                onClick = { editEffect = fx },
                                label = { Text(fx.titleFa) }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioTooltip("پخش آزمایشی صدای ساخته‌شده این شات") {
                            OutlinedButton(onClick = {
                                if (playingConvertedVoice) {
                                    voicePreviewPlayer.stop()
                                    playingConvertedVoice = false
                                } else {
                                    playingConvertedVoice = true
                                    voicePreviewPlayer.play(File(selectedScene.convertedVoiceWavPath)) { playingConvertedVoice = false }
                                }
                            }) {
                                Icon(if (playingConvertedVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (playingConvertedVoice) "توقف پخش" else "پخش صدای کلون‌شده")
                            }
                        }
                        StudioTooltip("اعمال تغییر سرعت و افکت صوتی انتخابی روی فایل صدای شات") {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val fxOut = File(storage.mediaDir("lip_sync_voice"), "fx_${selSceneIdx}_${System.currentTimeMillis()}.wav")
                                    VoiceEffectsProcessor.applySpeedAndEffect(
                                        inputWav = File(selectedScene.convertedVoiceWavPath),
                                        outWav = fxOut,
                                        speed = editSpeed,
                                        effect = editEffect
                                    ).onSuccess {
                                        val list = project.scenes.toMutableList().also {
                                            it[selSceneIdx] = selectedScene.copy(
                                                convertedVoiceWavPath = fxOut.absolutePath,
                                                voiceSpeed = editSpeed,
                                                voiceEffect = editEffect
                                            )
                                        }
                                        onUpdate(project.copy(scenes = list))
                                        onVoiceUpdated()
                                        onShowMessage("سرعت و افکت «${editEffect.titleFa}» اعمال شد ✅")
                                    }.onFailure { err ->
                                        onShowMessage(err.localizedMessage ?: "خطا در پردازش افکت")
                                    }
                                }
                            }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("اعمال سرعت و افکت")
                            }
                        }
                    }
                }
            }
        }
    }

    if (recentDownloadsDialogOpen) {
        AlertDialog(
            onDismissRequest = { recentDownloadsDialogOpen = false },
            title = { Text("انتخاب از ویدئوهای اخیر دستگاه (Downloads)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recentVideos.isEmpty()) {
                        Text("ویدئوی اخیری در گالری یافت نشد. از دکمه «فایل MP4» استفاده کنید.")
                    } else {
                        recentVideos.forEach { vid ->
                            OutlinedButton(
                                onClick = {
                                    recentDownloadsDialogOpen = false
                                    scope.launch {
                                        val out = File(storage.mediaDir("flow_clips"), "shot_${selSceneIdx + 1}_${System.currentTimeMillis()}.mp4")
                                        ProductImageEnhancer.copyUriToFile(context, vid.uri, out).onSuccess { file ->
                                            val list = project.scenes.toMutableList().also {
                                                it[selSceneIdx] = selectedScene.copy(
                                                    renderedClipPath = file.absolutePath,
                                                    isCompletedInFlow = true,
                                                    trimStartSec = 0f,
                                                    trimEndSec = 0f
                                                )
                                            }
                                            onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                                            onVoiceUpdated()
                                            onShowMessage("کلیپ «${vid.displayName}» به شات ${selSceneIdx + 1} متصل شد ✅")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${vid.displayName} (${"%.1f".format(vid.durationSec)}s)")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { recentDownloadsDialogOpen = false }) { Text("بستن") }
            }
        )
    }

    if (skillVideosDialogOpen) {
        AlertDialog(
            onDismissRequest = { skillVideosDialogOpen = false },
            title = { Text("بانک ویدئوهای استخراج‌شده از کارگاه مهارت") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    skillSampleBank.forEach { sk ->
                        OutlinedButton(
                            onClick = {
                                skillVideosDialogOpen = false
                                val srcFile = File(sk.sourceVideoLocalPath)
                                if (srcFile.exists() && srcFile.length() > 1024L) {
                                    val out = File(storage.mediaDir("flow_clips"), "skillclip_${selSceneIdx + 1}_${System.currentTimeMillis()}.mp4")
                                    srcFile.copyTo(out, overwrite = true)
                                    val list = project.scenes.toMutableList().also {
                                        it[selSceneIdx] = selectedScene.copy(
                                            renderedClipPath = out.absolutePath,
                                            isCompletedInFlow = true,
                                            trimStartSec = 0f,
                                            trimEndSec = 0f
                                        )
                                    }
                                    onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                                    onVoiceUpdated()
                                    onShowMessage("کلیپ از مهارت «${sk.nameFa}» به شات ${selSceneIdx + 1} اضافه شد ✅")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${sk.nameFa} (${sk.sourceVideoName.ifBlank { "نمونه" }})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { skillVideosDialogOpen = false }) { Text("بستن") }
            }
        )
    }
}
