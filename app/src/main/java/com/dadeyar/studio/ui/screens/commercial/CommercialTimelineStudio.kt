package com.dadeyar.studio.ui.screens.commercial

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.dadeyar.studio.data.VideoGenSource
import com.dadeyar.studio.engine.CommercialVideoMerger
import com.dadeyar.studio.engine.LipSyncVoiceReplacer
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.TimelinePreviewAudioController
import com.dadeyar.studio.engine.VideoAnalyzer
import com.dadeyar.studio.engine.VideoAudioMuxer
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.engine.BgmSynthesizer
import com.dadeyar.studio.network.CommercialScenarioEngine
import com.dadeyar.studio.network.StudioAiWorkflows
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import com.dadeyar.studio.ui.components.StudioTimelineBoard
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import com.dadeyar.studio.ui.components.TransitionPickerDialog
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
    scenarioEngine: CommercialScenarioEngine,
    workflows: StudioAiWorkflows,
    lipSyncReplacer: LipSyncVoiceReplacer,
    onUpdate: (StudioProject) -> Unit,
    onVoiceProfilesChanged: (List<SavedVoiceProfile>) -> Unit,
    onSettingsAutoUpdated: (AppSettings) -> Unit,
    onOpenBriefTemplates: () -> Unit,
    onGenerateAiScenario: () -> Unit,
    isGeneratingScenario: Boolean = false,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var playTimeSec by remember(project.id) { mutableFloatStateOf(0f) }
    var isPlaying by remember(project.id) { mutableStateOf(false) }
    var isMuted by remember(project.id) { mutableStateOf(false) }
    var seekNonce by remember(project.id) { mutableIntStateOf(0) }
    var audioVersion by remember(project.id) { mutableIntStateOf(0) }
    var selectedBlockId by remember(project.id) { mutableStateOf<String?>(null) }

    var showBgmDialog by remember { mutableStateOf(false) }
    var showTransitionDialog by remember { mutableStateOf(false) }
    var shotGenTarget by remember { mutableStateOf<Pair<Int, VideoGenSource>?>(null) }
    var previewModalVideoPath by remember { mutableStateOf<String?>(null) }
    var requestedTabOverride by remember(project.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var inspectorJumpNonce by remember { mutableIntStateOf(0) }

    val bgmPreviewPlayer = remember { PreviewAudioPlayer() }
    val audioController = remember(context) { TimelinePreviewAudioController(context) }

    DisposableEffect(project.id) {
        audioController.reset()
        onDispose {
            audioController.pauseAll()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            bgmPreviewPlayer.stop()
            audioController.release()
        }
    }

    var clipDurations by remember(project.id) { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var voiceDurations by remember(project.id) { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var blockThumbnails by remember(project.id) { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var preparedBgmFile by remember(project.id) { mutableStateOf<File?>(null) }

    var isMerging by remember { mutableStateOf(false) }
    var mergeProgress by remember { mutableFloatStateOf(0f) }
    var mergeMessage by remember { mutableStateOf<String?>(null) }

    // Pre-synthesize preview BGM whenever BgmStyle or customBgmRecipe changes
    LaunchedEffect(project.id, project.bgmStyle, project.customBgmRecipe) {
        preparedBgmFile = if (project.customBgmRecipe != null) {
            audioController.ensureCustomRecipeBgmWav(project.customBgmRecipe)
        } else {
            audioController.ensureCommercialBgmWav(project.bgmStyle)
        }
    }

    // Probe video & voiceover durations and extract thumbnail frames cleanly in background IO
    LaunchedEffect(project.id, project.scenes, audioVersion) {
        withContext(Dispatchers.IO) {
            val durMap = mutableMapOf<String, Float>()
            val voiceMap = mutableMapOf<String, Float>()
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
                val chosenVoicePath = when (sc.audioChoice) {
                    SceneAudioChoice.CLONED_SYNCED -> sc.convertedVoiceWavPath
                    SceneAudioChoice.CUSTOM_VOICEOVER -> sc.convertedVoiceWavPath.ifBlank { sc.narrationAudioPath }
                    SceneAudioChoice.FLOW_ORIGINAL -> ""
                }
                if (chosenVoicePath.isNotBlank()) {
                    val vf = File(chosenVoicePath)
                    if (vf.exists()) {
                        val vDur = WavUtils.readDurationSec(vf)
                        if (vDur > 0.25f) voiceMap[sc.id] = vDur
                    }
                }
            }
            clipDurations = durMap
            voiceDurations = voiceMap
            blockThumbnails = thumbMap
        }
    }

    val snapshot = remember(project, product, clipDurations, voiceDurations) {
        TimelineLayoutEngine.fromCommercialProject(
            project = project,
            product = product,
            clipDurationsSec = clipDurations,
            voiceDurationsSec = voiceDurations
        )
    }

    LaunchedEffect(isPlaying, snapshot.totalDurationSec) {
        if (!isPlaying) return@LaunchedEffect
        var prevNanos = 0L
        while (isPlaying) {
            withFrameNanos { nanos ->
                if (prevNanos != 0L) {
                    val dt = (nanos - prevNanos) / 1_000_000_000f
                    playTimeSec += dt.coerceIn(0f, 0.1f)
                    if (playTimeSec >= snapshot.totalDurationSec) {
                        playTimeSec = 0f
                        seekNonce++
                    }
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

    // Synchronized Voice + BGM live preview playback
    val playingScene = playingBlock?.takeIf { it.kind == TimelineBlockKind.SCENE_CLIP }
        ?.let { project.scenes.getOrNull(it.sceneIndex) }

    val resolvedVoicePath = remember(playingScene, audioVersion) {
        if (playingScene == null) null
        else {
            val clipFile = playingScene.renderedClipPath.takeIf { it.isNotBlank() && File(it).exists() }
            val clonedFile = playingScene.convertedVoiceWavPath.takeIf { it.isNotBlank() && File(it).exists() }
            val customFile = playingScene.narrationAudioPath.takeIf { it.isNotBlank() && File(it).exists() }
            when (playingScene.audioChoice) {
                SceneAudioChoice.CLONED_SYNCED -> clonedFile ?: customFile ?: clipFile
                SceneAudioChoice.CUSTOM_VOICEOVER -> customFile ?: clonedFile ?: clipFile
                SceneAudioChoice.FLOW_ORIGINAL -> clipFile ?: clonedFile ?: customFile
            }
        }
    }

    LaunchedEffect(
        isPlaying,
        isMuted,
        playingBlock?.id,
        resolvedVoicePath,
        seekNonce,
        preparedBgmFile,
        project.bgmStyle,
        audioVersion
    ) {
        val blockStart = playingBlock?.startSec ?: 0f
        val trimStart = playingScene?.trimStartSec ?: 0f
        val sceneVoiceShift = (playingScene?.voiceStartOffsetSec ?: 0f) + settings.audioSceneLeadOffsetSec
        audioController.syncPlayback(
            isPlaying = isPlaying,
            isMuted = isMuted,
            playTimeSec = playTimeSec,
            seekNonce = seekNonce,
            voiceFilePath = resolvedVoicePath,
            voiceBlockKey = "${playingBlock?.id.orEmpty()}|${resolvedVoicePath.orEmpty()}|$audioVersion",
            voiceOffsetSec = (playTimeSec - blockStart + trimStart - sceneVoiceShift).coerceAtLeast(0f),
            bgmFile = preparedBgmFile,
            bgmKey = when {
                project.customBgmRecipe != null -> "custom_${project.customBgmRecipe.id}"
                project.bgmStyle != BgmStyle.NONE -> project.bgmStyle.name
                else -> ""
            },
            baseBgmVolume = 0.42f
        )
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
                audioVersion++
                onShowMessage("کلیپ سکانس روی تایم‌لاین بارگذاری شد ✅")
            }.onFailure { err ->
                onShowMessage(err.localizedMessage ?: "خطا در خواندن فایل ویدئو")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Smart Empty State when a brand-new project has no scenes yet
        if (project.scenes.isEmpty()) {
            ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                Text("شروع سریع پروژه جدید: «${project.name}»", style = MaterialTheme.typography.titleLarge)
                Text(
                    "هنوز سکانسی در تایم‌لاین این پروژه ساخته نشده است. یکی از ۳ مسیر سریع زیر را انتخاب کنید:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTooltip("انتخاب از ۳۲ قالب آماده صنفی با شات‌ها و دیالوگ‌های از پیش تنظیم‌شده") {
                        Button(onClick = onOpenBriefTemplates) {
                            Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("انتخاب از ۳۲ قالب آماده", color = Color.Black)
                        }
                    }
                    StudioTooltip("تولید خودکار شات‌ها و دیالوگ‌های استاندارد بر اساس بریف، کاراکتر و محصول") {
                        OutlinedButton(enabled = !isGeneratingScenario, onClick = onGenerateAiScenario) {
                            if (isGeneratingScenario) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("تولید سناریوی هوشمند AI")
                        }
                    }
                    StudioTooltip("افزودن یک شات خالی و شروع چیدمان دستی روی تایم‌لاین") {
                        OutlinedButton(onClick = {
                            val added = SceneItem(orderIndex = 0, title = "شات ۱", durationSec = 8)
                            onUpdate(project.copy(scenes = listOf(added)))
                            selectedBlockId = added.id
                            onShowMessage("شات ۱ به تایم‌لاین اضافه شد ✅")
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("افزودن دستی شات")
                        }
                    }
                }
            }
        }

        // 1. Visual Monitor Stage synchronized with Playhead
        ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    playingBlock?.title ?: "مانیتور پیش‌نمایش پروژه تبلیغاتی",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val audioBadge = when {
                        isMuted -> "🔇 بی‌صدا"
                        project.bgmStyle != BgmStyle.NONE && resolvedVoicePath != null -> "🔊 صدا + موزیک"
                        project.bgmStyle != BgmStyle.NONE -> "🎵 موزیک فعال"
                        resolvedVoicePath != null -> "🎙️ صدا آماده"
                        else -> "بدون صوت"
                    }
                    Text(audioBadge, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    StudioTooltipIconButton(
                        tooltipFa = if (isMuted) "وصل صدای پیش‌نمایش (گوینده + موسیقی)" else "قطع موقت صدای پیش‌نمایش",
                        onClick = { isMuted = !isMuted }
                    ) {
                        Icon(
                            if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "کنترل صدا",
                            tint = if (isMuted) Color(0xFFF87171) else Color(0xFF34D399)
                        )
                    }
                    Text(
                        "${"%.1f".format(playTimeSec)}s / ${"%.1f".format(snapshot.totalDurationSec)}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF38BDF8)
                    )
                }
            }

            StudioTooltip("برای پخش ویدئوی کامل شات با قابلیت زوم روی تصویر ضربه بزنید") {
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
                                playingBlock?.subtitleBadge ?: "از بالا سناریو یا قالب بسازید یا دکمه + سکانس را بزنید",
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
            timelineKey = project.id,
            isMuted = isMuted,
            onToggleMute = { isMuted = !isMuted },
            blockThumbnails = blockThumbnails,
            onSelectBlock = { block ->
                selectedBlockId = block.id
            },
            onTogglePlay = { isPlaying = !isPlaying },
            onSeek = { targetSec ->
                playTimeSec = targetSec
                seekNonce++
            },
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
            onClickBgmTrack = { showBgmDialog = true },
            onLongPressBgm = { showBgmDialog = true },
            onLongPressBlock = { block, track ->
                selectedBlockId = block.id
                when (track) {
                    com.dadeyar.studio.timeline.TimelineTrackType.VIDEO_MAIN -> {
                        requestedTabOverride = 0 to ++inspectorJumpNonce
                        onShowMessage("ویزارد تنظیم ویدئو/برش شات «${block.title}» باز شد ✅")
                    }
                    com.dadeyar.studio.timeline.TimelineTrackType.SUBTITLE_OVERLAY -> {
                        requestedTabOverride = 1 to ++inspectorJumpNonce
                        onShowMessage("ویزارد متن و زیرنویس شات «${block.title}» باز شد ✅")
                    }
                    com.dadeyar.studio.timeline.TimelineTrackType.VOICE_AUDIO -> {
                        requestedTabOverride = 2 to ++inspectorJumpNonce
                        onShowMessage("ویزارد صدای شات «${block.title}» باز شد ✅")
                    }
                    com.dadeyar.studio.timeline.TimelineTrackType.BGM -> {
                        showBgmDialog = true
                    }
                }
            },
            onResizeBlockDuration = { block, deltaSec ->
                val idx = block.sceneIndex
                if (idx in project.scenes.indices) {
                    val sc = project.scenes[idx]
                    val measured = clipDurations[sc.id]
                    val maxDur = measured ?: 60f
                    val curDur = TimelineLayoutEngine.effectiveClipDurationSec(sc, measured)
                    val newDur = (curDur + deltaSec).coerceIn(1.2f, maxDur)
                    val list = project.scenes.toMutableList()
                    if (measured != null && sc.renderedClipPath.isNotBlank()) {
                        val s = sc.trimStartSec.coerceIn(0f, (measured - 0.8f).coerceAtLeast(0f))
                        val nextEnd = (s + newDur).coerceIn(s + 0.8f, measured)
                        list[idx] = sc.copy(trimEndSec = nextEnd)
                    } else {
                        list[idx] = sc.copy(durationSec = newDur.toInt().coerceIn(2, 60))
                    }
                    onUpdate(project.copy(scenes = list))
                }
            },
            onReorderScene = { fromIdx, toIdx ->
                if (fromIdx in project.scenes.indices && toIdx in project.scenes.indices && fromIdx != toIdx) {
                    val next = TimelineLayoutEngine.reorderList(project.scenes, fromIdx, toIdx)
                        .mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    onUpdate(project.copy(scenes = next))
                }
            },
            onShiftVoiceOffset = { block, deltaSec ->
                val idx = block.sceneIndex
                if (idx in project.scenes.indices) {
                    val sc = project.scenes[idx]
                    val nextOff = (sc.voiceStartOffsetSec + deltaSec).coerceIn(-0.40f, 1.50f)
                    val list = project.scenes.toMutableList()
                    list[idx] = sc.copy(voiceStartOffsetSec = nextOff)
                    onUpdate(project.copy(scenes = list))
                }
            }
        )

        // 3. Contextual 3-Tab Inspector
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

                    CommercialShotInspector(
                        settings = settings,
                        storage = storage,
                        project = project,
                        selectedScene = selectedScene,
                        selSceneIdx = selSceneIdx,
                        rawDur = rawDur,
                        curStart = curStart,
                        curEnd = curEnd,
                        character = character,
                        environment = environment,
                        product = product,
                        voiceProfiles = voiceProfiles,
                        scenarioEngine = scenarioEngine,
                        workflows = workflows,
                        lipSyncReplacer = lipSyncReplacer,
                        onUpdate = onUpdate,
                        onVoiceProfilesChanged = onVoiceProfilesChanged,
                        onSettingsAutoUpdated = onSettingsAutoUpdated,
                        onPickVideoClip = { clipPicker.launch(arrayOf("video/*")) },
                        onOpenShotGenerator = { source -> shotGenTarget = selSceneIdx to source },
                        onVoiceUpdated = { audioVersion++ },
                        onShowMessage = onShowMessage,
                        requestedTabOverride = requestedTabOverride
                    )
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
                    val prodImgPath = product?.enhancedPhotoPath?.ifBlank { product.rawPhotoPaths.firstOrNull().orEmpty() }.orEmpty()
                    val ctaActive = project.resolveCtaEnabled(prodImgPath)
                    val outroActive = project.resolveOutroEnabled()
                    Text("کارت فراخوان کامنت و امضای پایان برند (CTA / Outro)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("درج فراخوان کامنت و کارت محصول (CTA):")
                        Switch(
                            checked = ctaActive,
                            onCheckedChange = { enabled ->
                                onUpdate(project.copy(ctaEnabled = enabled))
                            }
                        )
                    }
                    if (ctaActive) {
                        OutlinedTextField(
                            value = project.ctaMessageFa,
                            onValueChange = { onUpdate(project.copy(ctaEnabled = true, ctaMessageFa = it)) },
                            label = { Text("متن فراخوان اقدام / کامنت (CTA)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = project.ctaKeywordOrPhone,
                            onValueChange = { onUpdate(project.copy(ctaEnabled = true, ctaKeywordOrPhone = it)) },
                            label = { Text("شماره تماس / آیدی / کلمه کلیدی کامنت") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("درج امضای پایانی برند (Brand Outro):")
                        Switch(
                            checked = outroActive,
                            onCheckedChange = { enabled ->
                                onUpdate(
                                    project.copy(
                                        outroEnabled = enabled,
                                        outroBrandName = if (enabled && project.outroBrandName.isBlank()) settings.defaultBrandName else project.outroBrandName,
                                        outroBrandHandle = if (enabled && project.outroBrandHandle.isBlank()) settings.defaultBrandHandle else project.outroBrandHandle
                                    )
                                )
                            }
                        )
                    }
                    if (outroActive) {
                        OutlinedTextField(
                            value = project.outroBrandName,
                            onValueChange = { onUpdate(project.copy(outroEnabled = true, outroBrandName = it)) },
                            label = { Text("نام برند پایانی (Outro)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = project.outroBrandHandle,
                            onValueChange = { onUpdate(project.copy(outroEnabled = true, outroBrandHandle = it)) },
                            label = { Text("آدرس پیج / وب‌سایت برند") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 4. Bottom 1-Tap Render, Optional Brand/CTA/BGM/Transition Shortcuts & Save to Gallery
        ToolSectionCard(accent = Color(0xFF10B981).copy(alpha = 0.25f)) {
            val readyClips = project.scenes.count { it.renderedClipPath.isNotBlank() && File(it.renderedClipPath).exists() }
            val prodImgPath = product?.enhancedPhotoPath?.ifBlank { product.rawPhotoPaths.firstOrNull().orEmpty() }.orEmpty()
            val ctaActive = project.resolveCtaEnabled(prodImgPath)
            val outroActive = project.resolveOutroEnabled()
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = ctaActive,
                    onClick = { onUpdate(project.copy(ctaEnabled = !ctaActive)) },
                    label = { Text(if (ctaActive) "فراخوان کامنت: فعال ✓" else "فراخوان کامنت (خاموش)") }
                )
                FilterChip(
                    selected = outroActive,
                    onClick = {
                        val nextOn = !outroActive
                        onUpdate(
                            project.copy(
                                outroEnabled = nextOn,
                                outroBrandName = if (nextOn && project.outroBrandName.isBlank()) settings.defaultBrandName else project.outroBrandName,
                                outroBrandHandle = if (nextOn && project.outroBrandHandle.isBlank()) settings.defaultBrandHandle else project.outroBrandHandle
                            )
                        )
                    },
                    label = { Text(if (outroActive) "امضای برند: فعال ✓" else "امضای برند (خاموش)") }
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioTooltip("انتخاب و پیش‌نمایش ۱۲ سبک موسیقی پس‌زمینه تبلیغاتی با کاهش خودکار هنگام صحبت") {
                    OutlinedButton(onClick = { showBgmDialog = true }) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("موزیک: ${project.bgmStyle.titleFa}")
                    }
                }
                StudioTooltip("تغییر افکت سینمایی بین سکانس‌ها") {
                    OutlinedButton(onClick = { showTransitionDialog = true }) {
                        Icon(Icons.Rounded.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ترنزیشن: ${project.transitionStyle.titleFa}")
                    }
                }
            }

            StudioTooltip("ادغام سخت‌افزاری تمام شات‌ها، صدای کلون‌شده، موزیک و زیرنویس در یک فایل MP4 استاندارد") {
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
                                audioSceneLeadOffsetSec = settings.audioSceneLeadOffsetSec,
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
            }

            if (isMerging) {
                LinearProgressIndicator(progress = { mergeProgress }, modifier = Modifier.fillMaxWidth())
            }

            val outFile = project.finalOutputPath.takeIf { it.isNotBlank() }?.let(::File)
            if (outFile != null && outFile.exists()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioTooltip("ذخیره فایل MP4 نهایی در گالری (Movies/DadeyarStudio)") {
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
                    }
                    StudioTooltip("اشتراک‌گذاری مستقیم ویدئو در پیام‌رسان‌ها یا ارسال برای مشتری") {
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
    }

    if (showBgmDialog) {
        bgmPreviewPlayer.stop()
        com.dadeyar.studio.ui.components.MusicLibraryPickerDialog(
            quickOptions = BgmStyle.entries.toList(),
            selectedQuickOption = project.bgmStyle,
            selectedCustomRecipeId = project.customBgmRecipe?.id,
            optionLabel = { it.titleFa },
            isMuteOption = { it == BgmStyle.NONE },
            synthesizeQuickPreview = { bgm ->
                val sampleWav = File(context.cacheDir, "bgm_prev_${bgm.name}.wav")
                val pcm = BgmSynthesizer.generateMono44100(bgm, 4.5f)
                WavUtils.writeWav(sampleWav, WavUtils.normalizeAndSoftLimit(pcm), 44100, 1)
                sampleWav
            },
            onSelectQuickOption = { bgm ->
                onUpdate(project.copy(bgmStyle = bgm, customBgmRecipe = null))
            },
            onSelectCustomRecipe = { track ->
                onUpdate(
                    project.copy(
                        bgmStyle = if (project.bgmStyle == BgmStyle.NONE) BgmStyle.UPBEAT_COMMERCIAL else project.bgmStyle,
                        customBgmRecipe = track
                    )
                )
            },
            onDismiss = { showBgmDialog = false }
        )
    }

    if (showTransitionDialog) {
        TransitionPickerDialog(
            currentStyle = project.transitionStyle,
            onSelect = { tr ->
                onUpdate(project.copy(transitionStyle = tr))
                showTransitionDialog = false
                onShowMessage("ترنزیشن روی «${tr.titleFa}» تنظیم شد")
            },
            onDismiss = { showTransitionDialog = false }
        )
    }

    previewModalVideoPath?.let { path ->
        VideoPreviewModal(
            videoPath = path,
            titleFa = playingBlock?.title ?: "پیش‌نمایش ویدئوی تایم‌لاین",
            onDismiss = { previewModalVideoPath = null }
        )
    }

    shotGenTarget?.let { (targetIdx, initialSrc) ->
        project.scenes.getOrNull(targetIdx)?.let { targetScene ->
            CommercialShotGeneratorDialog(
                settings = settings,
                storage = storage,
                project = project,
                scene = targetScene,
                character = character,
                environment = environment,
                product = product,
                initialSource = initialSrc,
                onDismiss = { shotGenTarget = null },
                onVideoGenerated = { mp4File, methodLabelFa ->
                    val list = project.scenes.toMutableList().also {
                        it[targetIdx] = it[targetIdx].copy(
                            renderedClipPath = mp4File.absolutePath,
                            isCompletedInFlow = true,
                            trimStartSec = 0f,
                            trimEndSec = 0f
                        )
                    }
                    onUpdate(project.copy(scenes = list, stage = ProjectStage.FLOW_IN_PROGRESS))
                    shotGenTarget = null
                    audioVersion++
                    onShowMessage("شات ${targetIdx + 1} با روش «$methodLabelFa» ساخته و روی تایم‌لاین قرار گرفت ✅")
                },
                onSettingsAutoUpdated = onSettingsAutoUpdated
            )
        }
    }
}
