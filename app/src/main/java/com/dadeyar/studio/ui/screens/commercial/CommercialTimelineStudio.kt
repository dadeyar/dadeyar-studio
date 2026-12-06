package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.media3.common.util.UnstableApi
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.CharacterPreset
import com.dadeyar.studio.data.EnvironmentPreset
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.ProjectStage
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.data.StudioStorage
import com.dadeyar.studio.engine.BgmSynthesizer
import com.dadeyar.studio.engine.CommercialVideoMerger
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.VideoAudioMuxer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import com.dadeyar.studio.ui.components.HelpInfoButton
import com.dadeyar.studio.ui.components.HelpTopic
import com.dadeyar.studio.ui.components.StudioTimelineBoard
import com.dadeyar.studio.ui.components.VideoPreviewModal
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommercialTimelineStudio(
    settings: AppSettings,
    storage: StudioStorage,
    project: StudioProject,
    character: CharacterPreset? = null,
    environment: EnvironmentPreset? = null,
    product: ProductAsset?,
    voiceProfiles: List<SavedVoiceProfile>,
    lipSyncReplacer: LipSyncVoiceReplacer,
    onUpdate: (StudioProject) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onOpenWizardStep: (Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var playTimeSec by remember(project.id) { mutableFloatStateOf(0f) }
    var isPlaying by remember(project.id) { mutableStateOf(false) }
    var selectedBlockId by remember(project.id) { mutableStateOf<String?>(null) }
    var showBgmDialog by remember { mutableStateOf(false) }
    var shotGenTargetIdx by remember { mutableStateOf<Int?>(null) }
    var previewModalVideoPath by remember { mutableStateOf<String?>(null) }
    val bgmPreviewPlayer = remember { PreviewAudioPlayer() }
    val timelineAudioPlayer = remember { MediaPlayer() }
    var activeAudioTrackPath by remember { mutableStateOf("") }
    DisposableEffect(Unit) {
        onDispose {
            bgmPreviewPlayer.stop()
            runCatching { timelineAudioPlayer.stop() }
            runCatching { timelineAudioPlayer.release() }
        }
    }

    var clipDurations by remember(project.id) { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var blockThumbnails by remember(project.id) { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }

    var replacingVoice by remember { mutableStateOf(false) }
    var selectedProfileId by remember(voiceProfiles) { mutableStateOf(voiceProfiles.firstOrNull()?.id.orEmpty()) }
    var isMerging by remember { mutableStateOf(false) }
    var mergeProgress by remember { mutableFloatStateOf(0f) }
    var mergeMessage by remember { mutableStateOf<String?>(null) }

    // Probe video durations and extract thumbnail frames cleanly in background IO
    LaunchedEffect(project.id, project.scenes) {
        withContext(Dispatchers.IO) {
            val durMap = mutableMapOf<String, Float>()
            val thumbMap = mutableMapOf<String, Bitmap>()
            project.scenes.forEach { sc ->
                if (sc.renderedClipPath.isNotBlank()) {
                    val f = File(sc.renderedClipPath)
                    if (f.exists()) {
                        durMap[sc.id] = VideoAnalyzer.getVideoDurationSec(context, Uri.fromFile(f)).coerceAtLeast(1f)
                        val mmr = MediaMetadataRetriever()
                        runCatching {
                            mmr.setDataSource(f.absolutePath)
                            val frame = mmr.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            if (frame != null) thumbMap[sc.id] = frame
                        }
                        runCatching { mmr.release() }
                    }
                }
            }
            clipDurations = durMap
            blockThumbnails = thumbMap
        }
    }

    val snapshot = remember(project, product, clipDurations) {
        TimelineLayoutEngine.fromCommercialProject(project, product, clipDurations)
    }

    LaunchedEffect(isPlaying, snapshot.totalDurationSec) {
        if (!isPlaying) return@LaunchedEffect
        var prevNanos = 0L
        while (isPlaying) {
            withFrameNanos { nanos ->
                if (prevNanos != 0L) {
                    val dt = (nanos - prevNanos) / 1_000_000_000f
                    playTimeSec += dt.coerceIn(0f, 0.1f)
                    if (playTimeSec >= snapshot.totalDurationSec) playTimeSec = 0f
                }
                prevNanos = nanos
            }
        }
    }

    val activeBlock = snapshot.blocks.firstOrNull { it.id == selectedBlockId }
        ?: TimelineLayoutEngine.blockAtTime(snapshot, playTimeSec)
        ?: snapshot.blocks.firstOrNull()
    val playingBlock = TimelineLayoutEngine.blockAtTime(snapshot, playTimeSec) ?: activeBlock
    val selSceneIdx = activeBlock?.sceneIndex ?: -1
    val selectedScene = project.scenes.getOrNull(selSceneIdx)

    // Real synchronized Timeline audio playback: plays each shot's cloned voice or clip audio during playback
    val targetAudioInfo = remember(isPlaying, playingBlock?.id, project.scenes) {
        if (!isPlaying || playingBlock == null || playingBlock.kind != TimelineBlockKind.SCENE_CLIP) {
            null
        } else {
            val sc = project.scenes.getOrNull(playingBlock.sceneIndex)
            val path = when {
                sc == null -> ""
                (sc.audioChoice == SceneAudioChoice.CLONED_SYNCED || sc.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER) &&
                    sc.convertedVoiceWavPath.isNotBlank() && File(sc.convertedVoiceWavPath).exists() -> sc.convertedVoiceWavPath
                sc.renderedClipPath.isNotBlank() && File(sc.renderedClipPath).exists() -> sc.renderedClipPath
                else -> ""
            }
            if (path.isNotBlank()) Triple(path, playingBlock.startSec, sc?.trimStartSec ?: 0f) else null
        }
    }
    LaunchedEffect(isPlaying, targetAudioInfo?.first, targetAudioInfo?.second) {
        if (!isPlaying || targetAudioInfo == null) {
            runCatching { if (timelineAudioPlayer.isPlaying) timelineAudioPlayer.pause() }
            return@LaunchedEffect
        }
        val (path, blockStartSec, trimStart) = targetAudioInfo
        val offsetMs = ((playTimeSec - blockStartSec + trimStart).coerceAtLeast(0f) * 1000f).toInt()
        runCatching {
            if (activeAudioTrackPath != path) {
                timelineAudioPlayer.reset()
                timelineAudioPlayer.setDataSource(path)
                timelineAudioPlayer.prepare()
                activeAudioTrackPath = path
            }
            timelineAudioPlayer.seekTo(offsetMs.coerceIn(0, (timelineAudioPlayer.duration - 100).coerceAtLeast(0)))
            if (!timelineAudioPlayer.isPlaying) timelineAudioPlayer.start()
        }
    }

    val clipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null || selectedScene == null) return@rememberLauncherForActivityResult
        scope.launch {
            val dest = File(storage.mediaDir("flow_clips"), "shot_${selectedScene.id}_${System.currentTimeMillis()}.mp4")
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { inp ->
                        dest.outputStream().use { out -> inp.copyTo(out) }
                    } ?: error("بازکردن فایل ناموفق بود")
                    VideoAnalyzer.getVideoDurationSec(context, Uri.fromFile(dest)).coerceAtLeast(1f)
                }
            }
            copied.onSuccess { rawDur ->
                val list = project.scenes.toMutableList()
                list[selSceneIdx] = selectedScene.copy(
                    renderedClipPath = dest.absolutePath,
                    durationSec = rawDur.toInt().coerceAtLeast(1),
                    trimStartSec = 0f,
                    trimEndSec = 0f
                )
                onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                onShowMessage("کلیپ سکانس روی تایم‌لاین بارگذاری شد ✅")
            }.onFailure { err ->
                onShowMessage(err.localizedMessage ?: "خطا در خواندن فایل ویدئو")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Visual Monitor Stage synchronized with Playhead
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    playingBlock?.title ?: "مانیتور پیش‌نمایش پروژه تبلیغاتی",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "${"%.1f".format(playTimeSec)}s / ${"%.1f".format(snapshot.totalDurationSec)}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF38BDF8)
                )
            }

            val previewRatio = if (project.aspectRatio.height >= project.aspectRatio.width) 16f / 9f else 16f / 9f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF050A14))
                    .clickable {
                        val playingClip = playingBlock?.takeIf { it.kind == TimelineBlockKind.SCENE_CLIP }
                            ?.let { project.scenes.getOrNull(it.sceneIndex)?.renderedClipPath }
                            ?.takeIf { it.isNotBlank() && File(it).exists() }
                        if (playingClip != null) previewModalVideoPath = playingClip
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = playingBlock?.id?.let { blockThumbnails[it] }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = playingBlock?.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            playingBlock?.title ?: "تایم‌لاین خالی",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            playingBlock?.subtitleBadge ?: "از پایین سکانس اضافه کنید یا از ویزارد گام ۵ بسازید",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (project.subtitlesEnabled && !playingBlock?.subtitlePreview.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = playingBlock?.subtitlePreview.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. Unified Interactive Multi-Track Timeline Board
        StudioTimelineBoard(
            snapshot = snapshot,
            selectedBlockId = activeBlock?.id,
            playTimeSec = playTimeSec,
            isPlaying = isPlaying,
            sceneCount = project.scenes.size,
            canSplitSelected = selectedScene != null &&
                TimelineLayoutEngine.effectiveClipDurationSec(selectedScene, clipDurations[selectedScene.id]) >= 3.0f,
            canDeleteSelected = project.scenes.size > 1 && selectedScene != null,
            blockThumbnails = blockThumbnails,
            onSelectBlock = { block ->
                selectedBlockId = block.id
            },
            onTogglePlay = { isPlaying = !isPlaying },
            onSeek = { playTimeSec = it },
            onAddScene = {
                val added = SceneItem(
                    orderIndex = project.scenes.size,
                    title = "شات ${project.scenes.size + 1}",
                    durationSec = 8
                )
                val next = project.scenes + added
                onUpdate(project.copy(scenes = next))
                selectedBlockId = added.id
                onShowMessage("شات جدید اضافه شد ✅")
            },
            onMoveSelectedBackward = {
                if (selSceneIdx > 0) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, selSceneIdx, selSceneIdx - 1)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdate(project.copy(scenes = next))
                }
            },
            onMoveSelectedForward = {
                if (selSceneIdx in 0 until project.scenes.lastIndex) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, selSceneIdx, selSceneIdx + 1)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdate(project.copy(scenes = next))
                }
            },
            onDuplicateSelected = {
                if (selSceneIdx in project.scenes.indices) {
                    val next = TimelineLayoutEngine.duplicateCommercialScene(project.scenes, selSceneIdx)
                    onUpdate(project.copy(scenes = next))
                    selectedBlockId = next[(selSceneIdx + 1).coerceAtMost(next.lastIndex)].id
                    onShowMessage("شات تکثیر شد ✅")
                }
            },
            onSplitSelected = {
                if (selSceneIdx in project.scenes.indices) {
                    val sc = project.scenes[selSceneIdx]
                    val rawDur = (clipDurations[sc.id] ?: sc.durationSec.toFloat()).coerceAtLeast(1f)
                    val s = sc.trimStartSec.coerceIn(0f, (rawDur - 0.8f).coerceAtLeast(0f))
                    val e = if (sc.trimEndSec > s + 0.8f) sc.trimEndSec.coerceAtMost(rawDur) else rawDur
                    val mid = (s + e) / 2f
                    val words = sc.dialogueFaDiacritized.trim().split(Regex("""\s+""")).filter { it.isNotBlank() }
                    val midW = words.size / 2
                    val part1 = sc.copy(
                        trimStartSec = s,
                        trimEndSec = mid,
                        dialogueFaDiacritized = if (words.size >= 4) words.take(midW).joinToString(" ") else sc.dialogueFaDiacritized
                    )
                    val part2 = sc.copy(
                        id = UUID.randomUUID().toString(),
                        title = "${sc.title} (بخش ۲)",
                        trimStartSec = mid,
                        trimEndSec = e,
                        dialogueFaDiacritized = if (words.size >= 4) words.drop(midW).joinToString(" ") else sc.dialogueFaDiacritized
                    )
                    val mutable = project.scenes.toMutableList()
                    mutable[selSceneIdx] = part1
                    mutable.add(selSceneIdx + 1, part2)
                    val next = mutable.mapIndexed { i, item -> item.copy(orderIndex = i) }
                    onUpdate(project.copy(scenes = next))
                    onShowMessage("شات با برش زمانی دقیق به ۲ بخش تقسیم شد ✅")
                }
            },
            onDeleteSelected = {
                if (project.scenes.size > 1 && selSceneIdx in project.scenes.indices) {
                    val next = project.scenes.toMutableList().apply { removeAt(selSceneIdx) }
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdate(project.copy(scenes = next))
                    selectedBlockId = next.getOrNull((selSceneIdx - 1).coerceAtLeast(0))?.id
                }
            },
            onTransitionChanged = { tr ->
                onUpdate(project.copy(transitionStyle = tr))
                onShowMessage("ترنزیشن روی «${tr.titleFa}» تنظیم شد")
            },
            onClickBgmTrack = { showBgmDialog = true }
        )

        // 3. Contextual Quick Inspector (Progressive Disclosure)
        if (activeBlock != null) {
            when (activeBlock.kind) {
                TimelineBlockKind.SCENE_CLIP -> if (selectedScene != null) {
                    val rawDur = (clipDurations[selectedScene.id] ?: selectedScene.durationSec.toFloat()).coerceAtLeast(1.5f)
                    val curStart = selectedScene.trimStartSec.coerceIn(0f, (rawDur - 0.8f).coerceAtLeast(0f))
                    val curEnd = if (selectedScene.trimEndSec > curStart + 0.8f) {
                        selectedScene.trimEndSec.coerceAtMost(rawDur)
                    } else {
                        rawDur
                    }

                    ToolSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("ویرایش سریع شات ${selSceneIdx + 1}", style = MaterialTheme.typography.titleMedium)
                                HelpInfoButton(HelpTopic.VIDEO_4_METHODS)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onOpenWizardStep(5) }) { Text("گام ۶ (Flow)") }
                                TextButton(onClick = { onOpenWizardStep(6) }) { Text("گام ۷ (صدا)") }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { shotGenTargetIdx = selSceneIdx }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ساخت ویدئوی شات (بدون Flow)", color = Color.Black)
                            }
                            OutlinedButton(onClick = { clipPicker.launch(arrayOf("video/*")) }) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (selectedScene.renderedClipPath.isNotBlank()) "تعویض ویدئوی این شات" else "انتخاب ویدئو (MP4)"
                                )
                            }
                            if (curStart > 0.05f || curEnd < rawDur - 0.05f) {
                                OutlinedButton(onClick = {
                                    val list = project.scenes.toMutableList()
                                    list[selSceneIdx] = selectedScene.copy(trimStartSec = 0f, trimEndSec = 0f)
                                    onUpdate(project.copy(scenes = list))
                                }) { Text("حذف برش (طول کامل)") }
                            }
                        }

                        // Frame-accurate trim sliders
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

                        OutlinedTextField(
                            value = selectedScene.dialogueFaDiacritized,
                            onValueChange = { d ->
                                val list = project.scenes.toMutableList()
                                list[selSceneIdx] = selectedScene.copy(dialogueFaDiacritized = d)
                                onUpdate(project.copy(scenes = list))
                            },
                            label = { Text("متن دیالوگ / زیرنویس شات") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("منبع صدای این شات:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SceneAudioChoice.entries.forEach { ch ->
                                FilterChip(
                                    selected = selectedScene.audioChoice == ch,
                                    onClick = {
                                        val list = project.scenes.toMutableList()
                                        list[selSceneIdx] = selectedScene.copy(audioChoice = ch)
                                        onUpdate(project.copy(scenes = list))
                                    },
                                    label = { Text(ch.titleFa) }
                                )
                            }
                        }

                        if (voiceProfiles.isNotEmpty() && selectedScene.renderedClipPath.isNotBlank()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                voiceProfiles.forEach { vp ->
                                    FilterChip(
                                        selected = selectedProfileId == vp.id,
                                        onClick = { selectedProfileId = vp.id },
                                        label = { Text(vp.name) }
                                    )
                                }
                                OutlinedButton(
                                    enabled = !replacingVoice,
                                    onClick = {
                                        val prof = voiceProfiles.firstOrNull { it.id == selectedProfileId } ?: voiceProfiles.first()
                                        scope.launch {
                                            replacingVoice = true
                                            val outWav = File(storage.mediaDir("lip_sync_voice"), "conv_${selSceneIdx}_${System.currentTimeMillis()}.wav")
                                            val res = lipSyncReplacer.replaceClipVoice(
                                                settings = settings,
                                                flowClipFile = File(selectedScene.renderedClipPath),
                                                dialogueTextDiacritized = selectedScene.dialogueFaDiacritized,
                                                targetVoiceSampleWav = File(prof.refAudioPath),
                                                targetVoiceRefText = prof.refText,
                                                workDir = storage.mediaDir("lip_sync_work"),
                                                outWavFile = outWav
                                            )
                                            replacingVoice = false
                                            res.onSuccess { r ->
                                                val list = project.scenes.toMutableList()
                                                list[selSceneIdx] = selectedScene.copy(
                                                    convertedVoiceWavPath = r.outputWavFile.absolutePath,
                                                    convertedVoiceMethodFa = r.methodLabelFa,
                                                    selectedVoiceProfileId = prof.id,
                                                    audioChoice = SceneAudioChoice.CLONED_SYNCED
                                                )
                                                onUpdate(project.copy(scenes = list))
                                                var nextSettings = settings
                                                r.discoveredSeedVcUrl?.let { nextSettings = nextSettings.copy(seedVcSpaceUrl = it) }
                                                r.discoveredOmniVoiceUrl?.let { nextSettings = nextSettings.copy(omniVoiceSpaceUrl = it) }
                                                if (nextSettings != settings) onSettingsAutoUpdated(nextSettings)
                                                onShowMessage("صدای لب‌خوان جایگزین شد ✅")
                                            }.onFailure { err ->
                                                onShowMessage(err.localizedMessage ?: "خطا در جایگزینی صدا")
                                            }
                                        }
                                    }
                                ) {
                                    if (replacingVoice) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تبدیل صدا با حفظ لب‌خوانی")
                                }
                            }
                        }
                    }
                }
                TimelineBlockKind.INTRO -> ToolSectionCard {
                    Text("عنوان آغازین (Intro Card)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("فعال‌سازی کارت Intro")
                        Switch(
                            checked = project.introEnabled,
                            onCheckedChange = { onUpdate(project.copy(introEnabled = it)) }
                        )
                    }
                    OutlinedTextField(
                        value = project.introTextFa,
                        onValueChange = { onUpdate(project.copy(introTextFa = it)) },
                        label = { Text("متن کارت شروع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TimelineBlockKind.CTA_PACKSHOT, TimelineBlockKind.BRAND_OUTRO -> ToolSectionCard {
                    Text("کارت محصول و پایان (CTA / Outro)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = project.ctaMessageFa,
                        onValueChange = { onUpdate(project.copy(ctaMessageFa = it)) },
                        label = { Text("متن فراخوان اقدام (CTA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = project.ctaKeywordOrPhone,
                        onValueChange = { onUpdate(project.copy(ctaKeywordOrPhone = it)) },
                        label = { Text("شماره تماس / آیدی / کلمه کلیدی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = project.outroBrandName,
                        onValueChange = { onUpdate(project.copy(outroBrandName = it)) },
                        label = { Text("نام برند پایانی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4. Bottom 1-Tap Render & Save to Gallery
        ToolSectionCard(accent = Color(0xFF10B981).copy(alpha = 0.25f)) {
            val readyClips = project.scenes.count { it.renderedClipPath.isNotBlank() && File(it.renderedClipPath).exists() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("خروجی نهایی تایم‌لاین ($readyClips از ${project.scenes.size} شات آماده)", style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("زیرنویس:", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(4.dp))
                    Switch(
                        checked = project.subtitlesEnabled,
                        onCheckedChange = { onUpdate(project.copy(subtitlesEnabled = it)) }
                    )
                }
            }

            Button(
                enabled = readyClips > 0 && !isMerging,
                onClick = {
                    scope.launch {
                        isMerging = true
                        mergeProgress = 0.05f
                        mergeMessage = "شروع رندر سلسله‌مراتبی تایم‌لاین..."
                        val res = CommercialVideoMerger.mergeCommercialProject(
                            context = context,
                            project = project,
                            product = product,
                            workDir = storage.mediaDir("commercial_merge"),
                            onProgress = { p, msg ->
                                mergeProgress = p
                                mergeMessage = msg
                            }
                        )
                        isMerging = false
                        res.onSuccess { mp4 ->
                            onUpdate(project.copy(finalOutputPath = mp4.absolutePath, stage = ProjectStage.ASSEMBLED))
                            onShowMessage("ویدئوی تبلیغاتی نهایی آماده شد ✅")
                        }.onFailure { err ->
                            onShowMessage(err.localizedMessage ?: "خطا در رندر نهایی")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isMerging) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    Text(mergeMessage ?: "در حال ادغام...", color = Color.Black)
                } else {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(8.dp))
                    Text("ادغام تایم‌لاین و ساخت MP4 نهایی", color = Color.Black)
                }
            }

            if (isMerging) {
                LinearProgressIndicator(progress = { mergeProgress }, modifier = Modifier.fillMaxWidth())
            }

            val outFile = project.finalOutputPath.takeIf { it.isNotBlank() }?.let(::File)
            if (outFile != null && outFile.exists()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            val uri = VideoAudioMuxer.saveVideoToGallery(context, outFile, "DadeyarAd_${System.currentTimeMillis()}")
                            onShowMessage(if (uri != null) "در گالری ذخیره شد ✅" else "خطا در ذخیره")
                        }
                    }) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ذخیره در گالری", color = Color.Black)
                    }
                    OutlinedButton(onClick = {
                        runCatching {
                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "video/mp4"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری ویدئو"))
                        }
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ارسال به مشتری")
                    }
                }
            }
        }
    }

    if (showBgmDialog) {
        var previewingBgm by remember { mutableStateOf<BgmStyle?>(null) }
        AlertDialog(
            onDismissRequest = {
                bgmPreviewPlayer.stop()
                previewingBgm = null
                showBgmDialog = false
            },
            title = { Text("انتخاب موسیقی پس‌زمینه تبلیغات (${BgmStyle.entries.size} سبک)") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BgmStyle.entries.forEach { bgm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    bgmPreviewPlayer.stop()
                                    onUpdate(project.copy(bgmStyle = bgm))
                                    showBgmDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RadioButton(
                                selected = project.bgmStyle == bgm,
                                onClick = {
                                    bgmPreviewPlayer.stop()
                                    onUpdate(project.copy(bgmStyle = bgm))
                                    showBgmDialog = false
                                }
                            )
                            Text(bgm.titleFa, modifier = Modifier.weight(1f))
                            if (bgm != BgmStyle.NONE) {
                                androidx.compose.material3.IconButton(onClick = {
                                    if (previewingBgm == bgm) {
                                        bgmPreviewPlayer.stop()
                                        previewingBgm = null
                                    } else {
                                        previewingBgm = bgm
                                        scope.launch {
                                            val sampleWav = File(context.cacheDir, "bgm_prev_${bgm.name}.wav")
                                            withContext(Dispatchers.IO) {
                                                val pcm = BgmSynthesizer.generateMono44100(bgm, 4.5f)
                                                WavUtils.writeWav(sampleWav, WavUtils.normalizeAndSoftLimit(pcm), 44100, 1)
                                            }
                                            bgmPreviewPlayer.play(sampleWav) { previewingBgm = null }
                                        }
                                    }
                                }) {
                                    Icon(
                                        if (previewingBgm == bgm) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "پیش‌نمایش موزیک"
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    bgmPreviewPlayer.stop()
                    showBgmDialog = false
                }) { Text("بستن") }
            }
        )
    }

    previewModalVideoPath?.let { path ->
        VideoPreviewModal(
            videoPath = path,
            titleFa = playingBlock?.title ?: "پیش‌نمایش ویدئوی تایم‌لاین",
            onDismiss = { previewModalVideoPath = null }
        )
    }

    shotGenTargetIdx?.let { targetIdx ->
        project.scenes.getOrNull(targetIdx)?.let { targetScene ->
            CommercialShotGeneratorDialog(
                settings = settings,
                storage = storage,
                project = project,
                scene = targetScene,
                character = character,
                environment = environment,
                product = product,
                onDismiss = { shotGenTargetIdx = null },
                onVideoGenerated = { mp4File, methodLabelFa ->
                    val list = project.scenes.toMutableList().also {
                        it[targetIdx] = it[targetIdx].copy(
                            renderedClipPath = mp4File.absolutePath,
                            isCompletedInFlow = true
                        )
                    }
                    onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                    shotGenTargetIdx = null
                    onShowMessage("شات ${targetIdx + 1} با روش «$methodLabelFa» ساخته و روی تایم‌لاین قرار گرفت ✅")
                },
                onSettingsAutoUpdated = onSettingsAutoUpdated
            )
        }
    }
}
