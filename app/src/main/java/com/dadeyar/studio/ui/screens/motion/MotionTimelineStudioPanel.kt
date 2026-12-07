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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.VoiceConfig
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.GatewayRelayConfig
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.network.OmniVoiceSpaceService
import com.dadeyar.studio.network.VoiceStudioService
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import com.dadeyar.studio.ui.components.StudioTimelineBoard
import com.dadeyar.studio.ui.components.StudioTooltip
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
    omniVoiceService: OmniVoiceSpaceService,
    voiceStudioService: VoiceStudioService,
    voiceProfiles: List<SavedVoiceProfile>,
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
    var synthesizingVoice by remember { mutableStateOf(false) }

    val existingAudioIds = remember(project.id, project.scenes, audioRefreshTick) {
        buildSet {
            project.scenes.forEach { sc ->
                if (motionStorage.sceneAudioFile(project.id, sc.id).exists()) add(sc.id)
            }
            if (motionStorage.sceneAudioFile(project.id, com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID).exists()) {
                add(com.dadeyar.studio.motion.engine.ProjectSceneAssembler.CTA_SCENE_ID)
            }
            if (motionStorage.brandOutroAudioFile().exists()) {
                add(com.dadeyar.studio.motion.engine.ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID)
            }
        }
    }

    val snapshot = remember(project, brandOutro, existingAudioIds) {
        TimelineLayoutEngine.fromMotionProject(project, brandOutro, existingAudioIds)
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
            StudioTooltip("باز کردن سناریوساز هوشمند AI و تنظیمات کل پروژه موشن") {
                OutlinedButton(onClick = { onOpenClassicTab(0) }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("سناریوساز هوشمند AI / پروژه‌ها")
                }
            }
            StudioTooltip("انتخاب از ۱۲ تم رنگی متنوع و افکت تغییر صحنه") {
                OutlinedButton(onClick = { onOpenClassicTab(1) }) {
                    Icon(Icons.Rounded.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("تم: ${project.theme.titleFa}")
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
                val added = TemplatePreviewCatalog.sampleSceneFor(SceneTemplate.FEATURE_GRID)
                    .copy(
                        id = UUID.randomUUID().toString(),
                        orderIndex = project.scenes.size,
                        durationSec = 5.5f
                    )
                val next = project.scenes + added
                onUpdateProject(project.copy(scenes = next))
                selectedBlockId = added.id
                onSelectScene(next.lastIndex)
                onShowMessage("سکانس جدید به انتهای تایم‌لاین اضافه شد ✅")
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
            onClickBgmTrack = { showBgmDialog = true }
        )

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
                            value = selectedScene.durationSec.coerceIn(2.5f, 15f),
                            onValueChange = { dur ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(durationSec = dur)
                                onUpdateProject(project.copy(scenes = list))
                            },
                            valueRange = 2.5f..15f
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

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = !synthesizingVoice && selectedScene.narrationText.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        synthesizingVoice = true
                                        val wavOut = motionStorage.sceneAudioFile(project.id, selectedScene.id)
                                        val res = when (project.voiceSource) {
                                            MotionVoiceSource.GEMINI_TTS -> {
                                                val apiRes = geminiTtsService.synthesizeSpeech(
                                                    settings = settings,
                                                    text = selectedScene.narrationText,
                                                    voiceConfig = VoiceConfig(),
                                                    outWavFile = wavOut
                                                )
                                                if (apiRes.isSuccess) apiRes
                                                else com.dadeyar.studio.engine.OfflineAndroidTtsEngine.synthesizeToWav(
                                                    context = context,
                                                    text = selectedScene.narrationText,
                                                    outWavFile = wavOut
                                                )
                                            }
                                            MotionVoiceSource.OMNIVOICE_FREE_CLONE -> {
                                                val prof = voiceProfiles.firstOrNull { it.id == project.selectedVoiceProfileId }
                                                    ?: voiceProfiles.firstOrNull()
                                                if (prof == null || !File(prof.refAudioPath).exists()) {
                                                    com.dadeyar.studio.engine.OfflineAndroidTtsEngine.synthesizeToWav(
                                                        context = context,
                                                        text = selectedScene.narrationText,
                                                        outWavFile = wavOut
                                                    )
                                                } else {
                                                    val omniRes = omniVoiceService.cloneAndSynthesize(
                                                        spaceBaseUrl = settings.omniVoiceSpaceUrl,
                                                        targetText = selectedScene.narrationText,
                                                        refAudioFile = File(prof.refAudioPath),
                                                        refText = prof.refText,
                                                        speed = 1.04f,
                                                        outWavFile = wavOut,
                                                        relayConfig = GatewayRelayConfig.fromSettings(settings)
                                                    )
                                                    if (omniRes.isSuccess) omniRes
                                                    else com.dadeyar.studio.engine.OfflineAndroidTtsEngine.synthesizeToWav(
                                                        context = context,
                                                        text = selectedScene.narrationText,
                                                        outWavFile = wavOut
                                                    )
                                                }
                                            }
                                            MotionVoiceSource.OFFLINE_ANDROID_TTS -> com.dadeyar.studio.engine.OfflineAndroidTtsEngine.synthesizeToWav(
                                                context = context,
                                                text = selectedScene.narrationText,
                                                outWavFile = wavOut
                                            )
                                            MotionVoiceSource.VOICESTUDIO_CLONE -> {
                                                val voices = voiceStudioService.listVoices(settings.voiceStudioUrl, settings.voiceStudioApiKey).getOrNull().orEmpty()
                                                val vid = voices.firstOrNull()?.id.orEmpty()
                                                voiceStudioService.synthesize(
                                                    baseUrl = settings.voiceStudioUrl,
                                                    apiKey = settings.voiceStudioApiKey,
                                                    voiceId = vid,
                                                    text = selectedScene.narrationText,
                                                    speed = 1.0f,
                                                    outWavFile = wavOut
                                                )
                                            }
                                            MotionVoiceSource.MANUAL_MIC -> com.dadeyar.studio.engine.OfflineAndroidTtsEngine.synthesizeToWav(
                                                context = context,
                                                text = selectedScene.narrationText,
                                                outWavFile = wavOut
                                            )
                                        }
                                        synthesizingVoice = false
                                        res.onSuccess { dur ->
                                            val list = project.scenes.toMutableList()
                                            list[selSceneIdx] = selectedScene.copy(
                                                audioFileName = wavOut.name,
                                                durationSec = dur.coerceIn(2.5f, 15f)
                                            )
                                            onUpdateProject(project.copy(scenes = list))
                                            onAudioUpdated()
                                            onShowMessage("صدای سکانس ساخته و روی لایه صدا تنظیم شد ✅")
                                        }.onFailure { err ->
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

                            OutlinedButton(onClick = { onOpenClassicTab(2) }) {
                                Text("ضبط میکروفون / افزودن تصویر")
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
                            TextButton(onClick = { onOpenClassicTab(3) }) { Text("زمان‌بندی اینستاگرام") }
                        }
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
                else -> {
                    ToolSectionCard {
                        Text("امضای پایانی برند (Brand Outro)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "نام برند: ${brandOutro.brandTitle} (${brandOutro.pageHandle}) — قابل ویرایش از بخش ۳ تنظیمات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
        AlertDialog(
            onDismissRequest = { showBgmDialog = false },
            title = { Text("انتخاب موسیقی پس‌زمینه (لایه موزیک)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MotionBgmStyle.entries.forEach { bgm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateProject(project.copy(bgmStyle = bgm))
                                    showBgmDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = project.bgmStyle == bgm,
                                onClick = {
                                    onUpdateProject(project.copy(bgmStyle = bgm))
                                    showBgmDialog = false
                                }
                            )
                            Text(bgm.titleFa)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBgmDialog = false }) { Text("بستن") }
            }
        )
    }
}
