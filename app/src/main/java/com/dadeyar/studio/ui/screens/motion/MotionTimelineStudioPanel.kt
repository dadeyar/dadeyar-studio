package com.dadeyar.studio.ui.screens.motion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.engine.OfflineTtsStatus
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.motion.engine.MotionVoiceSynthesizer
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import com.dadeyar.studio.ui.components.StudioTimelineBoard
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotionTimelineStudioPanel(
    project: MotionProject,
    brandOutro: BrandOutroConfig,
    settings: AppSettings,
    motionStorage: MotionStorage,
    geminiTtsService: GeminiTtsService,
    elevenLabsService: ElevenLabsService,
    voiceProfiles: List<SavedVoiceProfile>,
    audioPlayer: PreviewAudioPlayer,
    playTimeSec: Float,
    isPlaying: Boolean,
    isMuted: Boolean = false,
    onToggleMute: () -> Unit = {},
    selectedSceneIdx: Int,
    audioRefreshTick: Int = 0,
    onAudioUpdated: () -> Unit = {},
    isExporting: Boolean = false,
    exportProgress: Float = 0f,
    exportMsg: String? = null,
    lastExportedFile: File? = null,
    onStartExport: () -> Unit = {},
    onCancelExport: () -> Unit = {},
    onShareExported: (File) -> Unit = {},
    onSelectScene: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onUpdateProject: (MotionProject) -> Unit,
    onOpenClassicTab: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedBlockId by remember(project.id) { mutableStateOf<String?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showBgmDialog by remember { mutableStateOf(false) }
    var wizardDialogTrack by remember(project.id) { mutableStateOf<com.dadeyar.studio.timeline.TimelineTrackType?>(null) }
    var synthesizingVoice by remember { mutableStateOf(false) }
    var synthesizingAll by remember { mutableStateOf(false) }
    var playingSceneAudio by remember(project.id, selectedSceneIdx) { mutableStateOf(false) }

    val existingAudioIds = remember(project.id, project.scenes, audioRefreshTick) {
        buildSet {
            project.scenes.forEach { sc ->
                val f = motionStorage.sceneAudioFile(project.id, sc.id)
                if (f.exists() && f.length() > 44) add(sc.id)
            }
            val ctaFile = motionStorage.sceneAudioFile(project.id, com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID)
            if (ctaFile.exists() && ctaFile.length() > 44) {
                add(com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID)
            }
            val outroFile = motionStorage.brandOutroAudioFile(project.id)
            if (outroFile.exists() && outroFile.length() > 44) {
                add(com.dadeyar.studio.motion.engine.ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID)
            }
        }
    }
    val audioDurations = remember(project.id, project.scenes, project.commentCta.enabled, brandOutro.enabled, audioRefreshTick) {
        motionStorage.collectAudioDurationMap(project)
    }

    val snapshot = remember(project, brandOutro, existingAudioIds, audioDurations, settings.scenePostAudioPadSec) {
        TimelineLayoutEngine.fromMotionProject(project, brandOutro, existingAudioIds, audioDurations, postAudioPadSec = settings.scenePostAudioPadSec)
    }

    val activeBlock = snapshot.blocks.firstOrNull { it.id == selectedBlockId }
        ?: project.scenes.getOrNull(selectedSceneIdx)?.let { sc -> snapshot.blocks.firstOrNull { it.id == sc.id } }
        ?: snapshot.blocks.firstOrNull()
    val selSceneIdx = activeBlock?.sceneIndex ?: -1
    val selectedScene = project.scenes.getOrNull(selSceneIdx)

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick shortcut pills for AI generation and Themes
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudioTooltip("باز کردن سناریوساز هوشمند AI و تنظیم تعداد شات و کل پروژه موشن") {
                OutlinedButton(onClick = { onOpenClassicTab(0) }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("سناریوساز AI (${project.scenes.size}/${project.requestedSceneCount} شات)")
                }
            }
            StudioTooltip("انتخاب از ۲۸ تم رنگی متنوع و تم‌های سفارشی کارگاه مهارت/ایجنت") {
                OutlinedButton(onClick = { onOpenClassicTab(1) }) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تم: ${project.resolvedTheme().titleFa}")
                }
            }
        }

        StudioTimelineBoard(
            snapshot = snapshot,
            selectedBlockId = activeBlock?.id,
            playTimeSec = playTimeSec,
            isPlaying = isPlaying,
            sceneCount = project.scenes.size,
            canSplitSelected = selectedScene != null && selectedScene.durationSec >= 4.0f,
            canDeleteSelected = project.scenes.size > 1 && selectedScene != null,
            timelineKey = project.id,
            isMuted = isMuted,
            onToggleMute = onToggleMute,
            onSelectBlock = { block ->
                selectedBlockId = block.id
                if (block.sceneIndex >= 0) onSelectScene(block.sceneIndex)
            },
            onTogglePlay = onTogglePlay,
            onSeek = onSeek,
            onAddScene = {
                val added = com.dadeyar.studio.motion.model.MotionSceneItem(
                    orderIndex = project.scenes.size,
                    template = SceneTemplate.HERO_LOGO,
                    headline = "",
                    subheadline = "",
                    narrationText = "",
                    durationSec = 5.0f
                )
                val next = project.scenes + added
                onUpdateProject(project.copy(scenes = next))
                selectedBlockId = added.id
                onSelectScene(next.lastIndex)
                onShowMessage("سکانس خام جدید به انتهای تایم‌لاین اضافه شد ✅")
            },
            onMoveSelectedBackward = {
                if (selSceneIdx > 0) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, selSceneIdx, selSceneIdx - 1)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdateProject(project.copy(scenes = next))
                    onSelectScene(selSceneIdx - 1)
                }
            },
            onMoveSelectedForward = {
                if (selSceneIdx in 0 until project.scenes.lastIndex) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, selSceneIdx, selSceneIdx + 1)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdateProject(project.copy(scenes = next))
                    onSelectScene(selSceneIdx + 1)
                }
            },
            onDuplicateSelected = {
                if (selSceneIdx in project.scenes.indices) {
                    val next = TimelineLayoutEngine.duplicateMotionScene(project.scenes, selSceneIdx)
                    onUpdateProject(project.copy(scenes = next))
                    val nextIdx = (selSceneIdx + 1).coerceAtMost(next.lastIndex)
                    selectedBlockId = next[nextIdx].id
                    onSelectScene(nextIdx)
                    onShowMessage("سکانس تکثیر شد ✅")
                }
            },
            onSplitSelected = {
                if (selSceneIdx in project.scenes.indices) {
                    val next = TimelineLayoutEngine.splitMotionScene(project.scenes, selSceneIdx)
                    onUpdateProject(project.copy(scenes = next))
                    onSelectScene(selSceneIdx)
                    onShowMessage("سکانس به دو بخش تقسیم شد ✅")
                }
            },
            onDeleteSelected = {
                if (project.scenes.size > 1 && selSceneIdx in project.scenes.indices) {
                    val next = project.scenes.toMutableList().apply { removeAt(selSceneIdx) }
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    val newIdx = (selSceneIdx - 1).coerceAtLeast(0)
                    onUpdateProject(project.copy(scenes = next))
                    selectedBlockId = next.getOrNull(newIdx)?.id
                    onSelectScene(newIdx)
                }
            },
            onTransitionChanged = { tr ->
                onUpdateProject(project.copy(transitionStyle = tr))
                onShowMessage("ترنزیشن روی «${tr.titleFa}» تنظیم شد")
            },
            onClickBgmTrack = { showBgmDialog = true },
            onLongPressBgm = { showBgmDialog = true },
            onLongPressBlock = { block, track ->
                selectedBlockId = block.id
                if (block.sceneIndex >= 0) onSelectScene(block.sceneIndex)
                if (track == com.dadeyar.studio.timeline.TimelineTrackType.BGM) {
                    showBgmDialog = true
                } else {
                    wizardDialogTrack = track
                }
            },
            onResizeBlockDuration = { block, deltaSec ->
                val idx = block.sceneIndex
                if (idx in project.scenes.indices) {
                    val sc = project.scenes[idx]
                    val nextDur = (sc.durationSec + deltaSec).coerceIn(2.0f, 60f)
                    val list = project.scenes.toMutableList()
                    list[idx] = sc.copy(durationSec = nextDur)
                    onUpdateProject(project.copy(scenes = list))
                }
            },
            onReorderScene = { fromIdx, toIdx ->
                if (fromIdx in project.scenes.indices && toIdx in project.scenes.indices && fromIdx != toIdx) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, fromIdx, toIdx)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdateProject(project.copy(scenes = next))
                    onSelectScene(toIdx)
                }
            },
            onShiftVoiceOffset = { block, deltaSec ->
                val idx = block.sceneIndex
                if (idx in project.scenes.indices) {
                    val sc = project.scenes[idx]
                    val nextOff = (sc.voiceStartOffsetSec + deltaSec).coerceIn(-0.40f, 1.50f)
                    val list = project.scenes.toMutableList()
                    list[idx] = sc.copy(voiceStartOffsetSec = nextOff)
                    onUpdateProject(project.copy(scenes = list))
                }
            }
        )

        if (project.scenes.isEmpty()) {
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                Text("پروژه موشن جدید: «${project.title}»", style = MaterialTheme.typography.titleMedium)
                Text(
                    "این پروژه کاملاً خام ساخته شده و هیچ متن، تصویر یا سناریوی کپی‌شده‌ای ندارد. برای شروع می‌توانید سکانس خام بسازید یا از AI استفاده کنید:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = {
                        val added = com.dadeyar.studio.motion.model.MotionSceneItem(
                            orderIndex = 0,
                            template = SceneTemplate.HERO_LOGO,
                            headline = "",
                            subheadline = "",
                            narrationText = "",
                            durationSec = 5.0f
                        )
                        onUpdateProject(project.copy(scenes = listOf(added)))
                        selectedBlockId = added.id
                        onSelectScene(0)
                    }) {
                        Text("افزودن سکانس خام", color = Color.Black)
                    }
                    OutlinedButton(onClick = { onOpenClassicTab(0) }) {
                        Text("تولید خودکار با هوش مصنوعی")
                    }
                }
            }
        }

        // Contextual Quick Inspector for the selected Timeline block
        if (activeBlock != null) {
            when (activeBlock.kind) {
                TimelineBlockKind.SCENE_CLIP -> if (selectedScene != null) {
                    ToolSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "تنظیم سریع سکانس ${selSceneIdx + 1}: ${selectedScene.template.titleFa}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = { onOpenClassicTab(2) }) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ویرایش کامل مدیا/کارت")
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showTemplatePicker = true }) {
                                Text("تغییر قالب (${selectedScene.template.titleFa})")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("زیرنویس:", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.width(4.dp))
                                Switch(
                                    checked = project.showCaptions,
                                    onCheckedChange = { onUpdateProject(project.copy(showCaptions = it)) }
                                )
                            }
                        }

                        Text("مدت‌زمان سکانس: ${"%.1f".format(selectedScene.durationSec)} ثانیه")
                        Slider(
                            value = selectedScene.durationSec.coerceIn(2.5f, 60f),
                            onValueChange = { dur ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(durationSec = dur)
                                onUpdateProject(project.copy(scenes = list))
                            },
                            valueRange = 2.5f..60f
                        )

                        OutlinedTextField(
                            value = selectedScene.headline,
                            onValueChange = { h ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(headline = h)
                                onUpdateProject(project.copy(scenes = list))
                            },
                            label = { Text("تیتر اصلی سکانس") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = selectedScene.subheadline,
                            onValueChange = { sub ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(subheadline = sub)
                                onUpdateProject(project.copy(scenes = list))
                            },
                            label = { Text("زیرتیتر / توضیح") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = selectedScene.narrationText,
                            onValueChange = { nar ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(narrationText = nar)
                                onUpdateProject(project.copy(scenes = list))
                            },
                            label = { Text("متن نریشن / گویندگی این سکانس") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("موتور صدای پروژه:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MotionVoiceSource.entries.forEach { vs ->
                                FilterChip(
                                    selected = project.voiceSource == vs,
                                    onClick = { onUpdateProject(project.copy(voiceSource = vs)) },
                                    label = { Text(vs.titleFa) }
                                )
                            }
                        }

                        var offlinePackStatus by remember { mutableStateOf<OfflineTtsStatus?>(null) }
                        var showMissingOfflinePrompt by remember { mutableStateOf(false) }
                        LaunchedEffect(project.voiceSource) {
                            if (project.voiceSource == MotionVoiceSource.OFFLINE_ANDROID_TTS) {
                                offlinePackStatus = OfflineAndroidTtsEngine.probePersianAvailability(context)
                            } else {
                                showMissingOfflinePrompt = false
                            }
                        }

                        if (project.voiceSource == MotionVoiceSource.ELEVENLABS_CLONE) {
                            if (voiceProfiles.isNotEmpty()) {
                                Text("صدای مرجع از خزانه صدا (ElevenLabs):", style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    voiceProfiles.forEach { vp ->
                                        val isSel = project.selectedVoiceProfileId == vp.id ||
                                            (project.selectedVoiceProfileId.isBlank() && vp.id == voiceProfiles.first().id)
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { onUpdateProject(project.copy(selectedVoiceProfileId = vp.id)) },
                                            label = { Text(vp.name) }
                                        )
                                    }
                                }
                            }
                            if (!ElevenLabsService.isConfigured(settings)) {
                                Text(
                                    "کلید ElevenLabs در تنظیمات ثبت نشده؛ به‌صورت خودکار با گوینده ایرانی (edge-tts) تولید می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        if (project.voiceSource == MotionVoiceSource.OFFLINE_ANDROID_TTS &&
                            (showMissingOfflinePrompt || (offlinePackStatus != null && offlinePackStatus != OfflineTtsStatus.READY))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "بسته زبان فارسی گوینده آفلاین روی دستگاه فعال نیست.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = {
                                            OfflineAndroidTtsEngine.openAndroidTtsSettings(context)
                                        }) {
                                            Text("باز کردن تنظیمات TTS اندروید")
                                        }
                                        Button(onClick = {
                                            showMissingOfflinePrompt = false
                                            onUpdateProject(project.copy(voiceSource = MotionVoiceSource.EDGE_TTS_IRANIAN))
                                        }) {
                                            Text("سوییچ به edge-tts ایرانی", color = Color.Black)
                                        }
                                    }
                                }
                            }
                        }

                        if (project.voiceSource == MotionVoiceSource.GEMINI_AUDIO_TTS) {
                            TtsEngineAndVoiceSelector(
                                showEngineToggle = false,
                                selectedEngine = AiTtsMode.GEMINI_AUDIO,
                                onEngineSelected = {},
                                selectedEdgeVoice = project.edgeVoice,
                                onEdgeVoiceSelected = { onUpdateProject(project.copy(edgeVoice = it)) },
                                selectedGeminiVoice = project.narratorVoice,
                                onGeminiVoiceSelected = { onUpdateProject(project.copy(narratorVoice = it)) },
                                selectedMood = project.narratorMood,
                                onMoodSelected = { onUpdateProject(project.copy(narratorMood = it)) },
                                geminiFallbackToEdgeEnabled = settings.geminiTtsFallbackToEdge
                            )
                        } else if (project.voiceSource in listOf(
                                MotionVoiceSource.EDGE_TTS_IRANIAN,
                                MotionVoiceSource.ELEVENLABS_CLONE,
                                MotionVoiceSource.OFFLINE_ANDROID_TTS
                            )
                        ) {
                            TtsEngineAndVoiceSelector(
                                showEngineToggle = false,
                                selectedEngine = AiTtsMode.EDGE_TTS,
                                onEngineSelected = {},
                                selectedEdgeVoice = project.edgeVoice,
                                onEdgeVoiceSelected = { onUpdateProject(project.copy(edgeVoice = it)) },
                                selectedGeminiVoice = project.narratorVoice,
                                onGeminiVoiceSelected = {},
                                selectedMood = project.narratorMood,
                                onMoodSelected = {}
                            )
                        }

                        val sceneWav = motionStorage.sceneAudioFile(project.id, selectedScene.id)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                enabled = !synthesizingVoice && !synthesizingAll && selectedScene.narrationText.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        synthesizingVoice = true
                                        val wavOut = motionStorage.sceneAudioFile(project.id, selectedScene.id)
                                        val res = MotionVoiceSynthesizer.synthesizeSceneVoice(
                                            context = context,
                                            project = project,
                                            narrationText = selectedScene.narrationText,
                                            outWavFile = wavOut,
                                            settings = settings,
                                            voiceProfiles = voiceProfiles,
                                            geminiTtsService = geminiTtsService,
                                            elevenLabsService = elevenLabsService
                                        )
                                        synthesizingVoice = false
                                        res.onSuccess { vRes ->
                                            showMissingOfflinePrompt = false
                                            val list = project.scenes.toMutableList()
                                            list[selSceneIdx] = selectedScene.copy(
                                                audioFileName = wavOut.name,
                                                durationSec = (vRes.durationSec + 0.35f).coerceIn(2.5f, 180f)
                                            )
                                            onUpdateProject(project.copy(scenes = list))
                                            onAudioUpdated()
                                            onShowMessage(vRes.statusMessageFa)
                                        }.onFailure { err ->
                                            if (OfflineAndroidTtsEngine.isMissingPersianPackError(err)) {
                                                showMissingOfflinePrompt = true
                                            }
                                            onShowMessage(err.localizedMessage ?: "خطا در تولید صدای سکانس")
                                        }
                                    }
                                }
                            ) {
                                if (synthesizingVoice) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                                    Spacer(Modifier.width(6.dp))
                                } else {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("ساخت صوت همین سکانس", color = Color.Black)
                            }

                            OutlinedButton(
                                enabled = !synthesizingVoice && !synthesizingAll && project.scenes.any { it.narrationText.isNotBlank() },
                                onClick = {
                                    scope.launch {
                                        synthesizingAll = true
                                        val updatedList = project.scenes.toMutableList()
                                        var successCount = 0
                                        var firstError: String? = null
                                        for (i in updatedList.indices) {
                                            val sc = updatedList[i]
                                            if (sc.narrationText.isBlank()) continue
                                            val out = motionStorage.sceneAudioFile(project.id, sc.id)
                                            val r = MotionVoiceSynthesizer.synthesizeSceneVoice(
                                                context = context,
                                                project = project,
                                                narrationText = sc.narrationText,
                                                outWavFile = out,
                                                settings = settings,
                                                voiceProfiles = voiceProfiles,
                                                geminiTtsService = geminiTtsService,
                                                elevenLabsService = elevenLabsService,
                                                skipIfCached = true
                                            )
                                            if (r.isSuccess) {
                                                val vr = r.getOrThrow()
                                                updatedList[i] = sc.copy(
                                                    audioFileName = out.name,
                                                    durationSec = (vr.durationSec + settings.scenePostAudioPadSec.coerceIn(0.05f, 1.0f)).coerceIn(2.5f, 180f)
                                                )
                                                successCount++
                                                if (!vr.usedCache && project.voiceSource == MotionVoiceSource.GEMINI_AUDIO_TTS && i < updatedList.lastIndex) {
                                                    kotlinx.coroutines.delay(750L)
                                                }
                                            } else {
                                                val err = r.exceptionOrNull()
                                                if (OfflineAndroidTtsEngine.isMissingPersianPackError(err)) {
                                                    showMissingOfflinePrompt = true
                                                }
                                                if (firstError == null) firstError = err?.localizedMessage
                                            }
                                        }
                                        synthesizingAll = false
                                        if (successCount > 0) {
                                            onUpdateProject(project.copy(scenes = updatedList))
                                            onAudioUpdated()
                                            onShowMessage("صدای $successCount سکانس ساخته شد ✅")
                                        } else {
                                            onShowMessage(firstError ?: "تولید صدای سکانس‌ها ناموفق بود.")
                                        }
                                    }
                                }
                            ) {
                                if (synthesizingAll) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text("ساخت صوت همه سکانس‌ها")
                            }

                            if (sceneWav.exists() && sceneWav.length() > 44) {
                                OutlinedButton(onClick = {
                                    if (playingSceneAudio) {
                                        audioPlayer.stop()
                                        playingSceneAudio = false
                                    } else {
                                        playingSceneAudio = true
                                        audioPlayer.play(sceneWav) { playingSceneAudio = false }
                                    }
                                }) {
                                    Icon(
                                        if (playingSceneAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (playingSceneAudio) "توقف" else "پخش صدا")
                                }
                            }

                            OutlinedButton(onClick = { onOpenClassicTab(2) }) {
                                Text("ضبط میکروفون / تنظیمات پیشرفته")
                            }
                        }
                    }
                }
                TimelineBlockKind.CTA_PACKSHOT -> {
                    ToolSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("کارت فراخوان کامنت (CTA)", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = project.commentCta.enabled,
                                onCheckedChange = {
                                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(enabled = it)))
                                }
                            )
                        }
                        if (project.commentCta.enabled) {
                            OutlinedTextField(
                                value = project.commentCta.keyword,
                                onValueChange = { kw ->
                                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(keyword = kw)))
                                },
                                label = { Text("کلمه کلیدی کامنت") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = project.commentCta.headline,
                                onValueChange = { hl ->
                                    onUpdateProject(project.copy(commentCta = project.commentCta.copy(headline = hl)))
                                },
                                label = { Text("متن کارت CTA") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                else -> {
                    ToolSectionCard {
                        val effectiveOutro = project.resolveBrandOutro(brandOutro)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("امضای پایانی برند (Brand Outro)", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = effectiveOutro.enabled,
                                onCheckedChange = { enabled ->
                                    val nextOutro = effectiveOutro.copy(
                                        enabled = enabled,
                                        brandTitle = if (enabled && effectiveOutro.brandTitle.isBlank()) settings.defaultBrandName else effectiveOutro.brandTitle,
                                        pageHandle = if (enabled && effectiveOutro.pageHandle.isBlank()) settings.defaultBrandHandle else effectiveOutro.pageHandle
                                    )
                                    onUpdateProject(project.copy(brandOutro = nextOutro))
                                }
                            )
                        }
                        if (effectiveOutro.enabled) {
                            OutlinedTextField(
                                value = effectiveOutro.brandTitle,
                                onValueChange = { t -> onUpdateProject(project.copy(brandOutro = effectiveOutro.copy(brandTitle = t))) },
                                label = { Text("نام برند") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = effectiveOutro.pageHandle,
                                onValueChange = { h -> onUpdateProject(project.copy(brandOutro = effectiveOutro.copy(pageHandle = h))) },
                                label = { Text("آدرس پیج / وب‌سایت") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Permanent optional toggles for Comment CTA & Brand Outro in Timeline Studio
        ToolSectionCard {
            val effectiveOutro = project.resolveBrandOutro(brandOutro)
            Text("کارت‌های پایانی اختیاری (فراخوان کامنت و امضای برند)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = project.commentCta.enabled,
                    onClick = {
                        onUpdateProject(project.copy(commentCta = project.commentCta.copy(enabled = !project.commentCta.enabled)))
                    },
                    label = { Text(if (project.commentCta.enabled) "فراخوان کامنت: فعال ✓" else "فراخوان کامنت (خاموش)") }
                )
                FilterChip(
                    selected = effectiveOutro.enabled,
                    onClick = {
                        val nextOn = !effectiveOutro.enabled
                        onUpdateProject(
                            project.copy(
                                brandOutro = effectiveOutro.copy(
                                    enabled = nextOn,
                                    brandTitle = if (nextOn && effectiveOutro.brandTitle.isBlank()) settings.defaultBrandName else effectiveOutro.brandTitle,
                                    pageHandle = if (nextOn && effectiveOutro.pageHandle.isBlank()) settings.defaultBrandHandle else effectiveOutro.pageHandle
                                )
                            )
                        )
                    },
                    label = { Text(if (effectiveOutro.enabled) "امضای برند: فعال ✓" else "امضای برند (خاموش)") }
                )
            }
        }

        // Visible Export & Save to Gallery Card inside Timeline Studio
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
            Text("ساخت خروجی نهایی و ذخیره روی دستگاه (MP4)", style = MaterialTheme.typography.titleMedium)
            if (isExporting) {
                LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth())
                Text(exportMsg ?: "در حال رندر ویدئو...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                OutlinedButton(onClick = onCancelExport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Cancel, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("لغو فوری رندر")
                }
            } else {
                StudioTooltip("رندر ۶۰ فریم تایم‌لاین موشن‌گرافیک همراه با صوت، موسیقی و زیرنویس و ذخیره در گالری") {
                    Button(onClick = onStartExport, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                        Spacer(Modifier.width(6.dp))
                        Text("خروجی نهایی MP4 و ذخیره در گالری (${project.aspectRatio.width}×${project.aspectRatio.height})", color = Color.Black)
                    }
                }
            }
            if (lastExportedFile != null && lastExportedFile.exists()) {
                com.dadeyar.studio.ui.components.InlineVideoPreviewCard(
                    videoPath = lastExportedFile.absolutePath,
                    titleFa = "پیش‌نمایش خروجی نهایی موشن‌گرافیک",
                    onRegenerate = onStartExport
                )
                OutlinedButton(onClick = { onShareExported(lastExportedFile) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک‌گذاری ویدئو")
                }
            }
        }
    }

    if (wizardDialogTrack != null && selectedScene != null && selSceneIdx in project.scenes.indices) {
        val wizTrack = wizardDialogTrack!!
        val wizTitle = when (wizTrack) {
            com.dadeyar.studio.timeline.TimelineTrackType.VIDEO_MAIN -> "ویزارد ویدئو و سکانس ${selSceneIdx + 1}"
            com.dadeyar.studio.timeline.TimelineTrackType.VOICE_AUDIO -> "ویزارد صدای گوینده سکانس ${selSceneIdx + 1}"
            com.dadeyar.studio.timeline.TimelineTrackType.SUBTITLE_OVERLAY -> "ویزارد متن و زیرنویس سکانس ${selSceneIdx + 1}"
            com.dadeyar.studio.timeline.TimelineTrackType.BGM -> "تنظیمات موسیقی متن"
        }
        AlertDialog(
            onDismissRequest = { wizardDialogTrack = null },
            title = { Text(wizTitle) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (wizTrack) {
                        com.dadeyar.studio.timeline.TimelineTrackType.VIDEO_MAIN -> {
                            Text("قالب بصری: ${selectedScene.template.titleFa}")
                            OutlinedButton(onClick = {
                                wizardDialogTrack = null
                                showTemplatePicker = true
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("تغییر قالب سکانس")
                            }
                            Text("مدت‌زمان سکانس: ${"%.1f".format(selectedScene.durationSec)} ثانیه")
                            Slider(
                                value = selectedScene.durationSec.coerceIn(2.0f, 60f),
                                onValueChange = { dur ->
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(durationSec = dur)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                valueRange = 2.0f..60f
                            )
                            OutlinedTextField(
                                value = selectedScene.headline,
                                onValueChange = { h ->
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(headline = h)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                label = { Text("تیتر اصلی روی تصویر") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(onClick = {
                                wizardDialogTrack = null
                                onOpenClassicTab(2)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("ورود به تنظیمات تصویر/مدیای این سکانس")
                            }
                        }
                        com.dadeyar.studio.timeline.TimelineTrackType.VOICE_AUDIO -> {
                            val offSign = if (selectedScene.voiceStartOffsetSec > 0.005f) "+" else ""
                            Text("زمان شروع صوت نسبت به ورود سکانس: ${offSign}${"%.2f".format(selectedScene.voiceStartOffsetSec)} ثانیه")
                            Slider(
                                value = selectedScene.voiceStartOffsetSec.coerceIn(-0.40f, 1.50f),
                                onValueChange = { off ->
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(voiceStartOffsetSec = off)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                valueRange = -0.40f..1.50f
                            )
                            OutlinedTextField(
                                value = selectedScene.narrationText,
                                onValueChange = { nar ->
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(narrationText = nar)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                label = { Text("متن نریشن / گویندگی") },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(onClick = {
                                wizardDialogTrack = null
                                onOpenClassicTab(2)
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("ضبط میکروفون / انتخاب فایل صوتی از دستگاه")
                            }
                        }
                        com.dadeyar.studio.timeline.TimelineTrackType.SUBTITLE_OVERLAY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("نمایش زیرنویس فارسی")
                                Switch(
                                    checked = project.showCaptions,
                                    onCheckedChange = { onUpdateProject(project.copy(showCaptions = it)) }
                                )
                            }
                            OutlinedTextField(
                                value = selectedScene.captions.joinToString("\n"),
                                onValueChange = { raw ->
                                    val caps = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(captions = caps)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                label = { Text("خطوط زیرنویس سکانس (هر خط یک زمان‌بندی)") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = selectedScene.subheadline,
                                onValueChange = { sub ->
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(subheadline = sub)
                                    onUpdateProject(project.copy(scenes = list))
                                },
                                label = { Text("زیرتیتر تصویری") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { wizardDialogTrack = null }) { Text("تایید و بستن") }
            }
        )
    }

    if (showTemplatePicker && selectedScene != null) {
        MotionTemplatePickerDialog(
            currentTemplate = selectedScene.template,
            theme = project.theme,
            onDismiss = { showTemplatePicker = false },
            onSelect = { chosenTpl, replaceTitles ->
                showTemplatePicker = false
                val list = project.scenes.toMutableList()
                list[selSceneIdx] = TemplatePreviewCatalog.applyTemplate(selectedScene, chosenTpl, replaceTitles)
                onUpdateProject(project.copy(scenes = list))
            }
        )
    }

    if (showBgmDialog) {
        val dlgCtx = androidx.compose.ui.platform.LocalContext.current
        com.dadeyar.studio.ui.components.MusicLibraryPickerDialog(
            quickOptions = MotionBgmStyle.entries.toList(),
            selectedQuickOption = project.bgmStyle,
            selectedCustomRecipeId = project.customMusicRecipe?.id,
            optionLabel = { it.titleFa },
            isMuteOption = { it == MotionBgmStyle.NONE },
            synthesizeQuickPreview = { bgm ->
                val out = java.io.File(dlgCtx.cacheDir, "mbgm_prev_${bgm.name}.wav")
                val pcm = com.dadeyar.studio.engine.BgmSynthesizer.generateMono44100(
                    style = when (bgm) {
                        MotionBgmStyle.UPBEAT_REELS -> com.dadeyar.studio.data.BgmStyle.UPBEAT_COMMERCIAL
                        MotionBgmStyle.MODERN_TECH -> com.dadeyar.studio.data.BgmStyle.MODERN_TECH
                        MotionBgmStyle.CALM_EDU -> com.dadeyar.studio.data.BgmStyle.LOFI_CHILL
                        MotionBgmStyle.NONE -> com.dadeyar.studio.data.BgmStyle.NONE
                    },
                    durationSec = 4.5f
                )
                com.dadeyar.studio.engine.WavUtils.writeWav(
                    out,
                    com.dadeyar.studio.engine.WavUtils.normalizeAndSoftLimit(pcm),
                    44100,
                    1
                )
                out
            },
            onSelectQuickOption = { bgm ->
                onUpdateProject(project.copy(bgmStyle = bgm, customMusicRecipe = null))
            },
            onSelectCustomRecipe = { track ->
                onUpdateProject(
                    project.copy(
                        bgmStyle = if (project.bgmStyle == MotionBgmStyle.NONE) MotionBgmStyle.UPBEAT_REELS else project.bgmStyle,
                        customMusicRecipe = track
                    )
                )
            },
            onDismiss = { showBgmDialog = false }
        )
    }
}
