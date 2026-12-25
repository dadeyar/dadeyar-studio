package com.dadeyar.studio.ui.screens.motion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.dadeyar.studio.data.AiTtsMode
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.SavedVoiceProfile
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.ui.components.TtsEngineAndVoiceSelector
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.engine.OfflineAndroidTtsEngine
import com.dadeyar.studio.engine.OfflineTtsStatus
import com.dadeyar.studio.engine.PreviewAudioPlayer
import com.dadeyar.studio.engine.ProductImageEnhancer
import com.dadeyar.studio.engine.TimelinePreviewAudioController
import com.dadeyar.studio.engine.VoiceRecorder
import com.dadeyar.studio.motion.engine.MotionCanvasRenderer
import com.dadeyar.studio.motion.engine.MotionVideoExporter
import com.dadeyar.studio.motion.engine.MotionVoiceSynthesizer
import com.dadeyar.studio.motion.engine.ProjectSceneAssembler
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.MediaEnterAnim
import com.dadeyar.studio.motion.model.MediaExitAnim
import com.dadeyar.studio.motion.model.MediaPlacement
import com.dadeyar.studio.motion.model.MediaVisualStyle
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SampleMotionProjects
import com.dadeyar.studio.motion.model.SceneMediaOverlay
import com.dadeyar.studio.motion.network.MotionAiGenerator
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.AiProviderService
import com.dadeyar.studio.network.ElevenLabsService
import com.dadeyar.studio.network.GeminiTtsService
import com.dadeyar.studio.ui.components.StudioTooltip
import com.dadeyar.studio.ui.components.StudioTooltipIconButton
import com.dadeyar.studio.ui.screens.tools.ImageUpscaleReframeDialog
import com.dadeyar.studio.ui.screens.tools.ToolSectionCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun MotionStudioScreen(
    settings: AppSettings,
    motionStorage: MotionStorage,
    projects: List<MotionProject>,
    activeProject: MotionProject,
    onSelectProject: (MotionProject) -> Unit,
    onProjectsChanged: (List<MotionProject>) -> Unit,
    aiService: AiProviderService,
    elevenLabsService: ElevenLabsService,
    geminiTtsService: GeminiTtsService,
    voiceProfiles: List<SavedVoiceProfile>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val aiGenerator = remember(aiService) { MotionAiGenerator(aiService) }
    val renderer = remember(context) { MotionCanvasRenderer(context) }
    val exporter = remember(context) { MotionVideoExporter(context) }
    val recorder = remember { VoiceRecorder() }
    val audioPlayer = remember { PreviewAudioPlayer() }
    val timelineAudioController = remember(context) { TimelinePreviewAudioController(context) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopRecording()
            audioPlayer.stop()
            timelineAudioController.release()
        }
    }

    var scheduledPosts by remember { mutableStateOf(motionStorage.loadScheduledPosts()) }

    var selectedSceneIdx by remember(activeProject.id) { mutableIntStateOf(0) }
    var editorTab by remember(activeProject.id) { mutableIntStateOf(0) }
    var timelineMode by remember(activeProject.id) { mutableStateOf(true) }

    // Playback state (keyed per project so switching/creating projects opens a fresh timeline at 0s)
    var isPlaying by remember(activeProject.id) { mutableStateOf(false) }
    var isMuted by remember(activeProject.id) { mutableStateOf(false) }
    var playTimeSec by remember(activeProject.id) { mutableFloatStateOf(0f) }
    var seekNonce by remember(activeProject.id) { mutableIntStateOf(0) }
    var audioRefreshTick by remember(activeProject.id) { mutableIntStateOf(0) }
    var preparedBgmFile by remember(activeProject.id) { mutableStateOf<File?>(null) }

    // Export state with instant Job cancel support
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportMsg by remember { mutableStateOf<String?>(null) }
    var lastExportedFile by remember(activeProject.id) { mutableStateOf<File?>(null) }

    DisposableEffect(activeProject.id) {
        timelineAudioController.reset()
        onDispose {
            timelineAudioController.pauseAll()
        }
    }

    LaunchedEffect(activeProject.id, activeProject.bgmStyle, activeProject.customMusicRecipe) {
        preparedBgmFile = if (activeProject.customMusicRecipe != null) {
            timelineAudioController.ensureCustomRecipeBgmWav(activeProject.customMusicRecipe)
        } else {
            timelineAudioController.ensureMotionBgmWav(activeProject.bgmStyle)
        }
    }

    val fallbackBrandOutro = remember(settings) {
        BrandOutroConfig(
            enabled = false,
            brandTitle = settings.defaultBrandName.ifBlank { "راهکار های داده یار" },
            pageHandle = settings.defaultBrandHandle.ifBlank { "www.dadeyarsolutions.ir" },
            customImagePath = settings.defaultBrandLogoPath
        )
    }
    val brandOutro = remember(activeProject, fallbackBrandOutro) {
        activeProject.resolveBrandOutro(fallbackBrandOutro)
    }
    val brandLogoBitmap = remember(brandOutro) { motionStorage.loadBrandLogoBitmap(brandOutro) }
    val renderScenes = remember(activeProject, brandOutro) {
        ProjectSceneAssembler.assembleRenderScenes(activeProject, brandOutro)
    }
    val audioDurations = remember(activeProject.id, activeProject.scenes, activeProject.commentCta.enabled, brandOutro.enabled, audioRefreshTick) {
        motionStorage.collectAudioDurationMap(activeProject)
    }
    val timeline = remember(renderScenes, audioDurations, settings.scenePostAudioPadSec) {
        MotionTimeline.build(renderScenes, audioDurations, postAudioPadSec = settings.scenePostAudioPadSec)
    }

    val overlayImageCache = remember(activeProject.id, activeProject.scenes) {
        val map = mutableMapOf<String, Bitmap>()
        motionStorage.collectSceneOverlayImageFiles(activeProject).forEach { (name, file) ->
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()?.let { map[name] = it }
        }
        map
    }

    LaunchedEffect(isPlaying, timeline.totalDurationSec) {
        if (!isPlaying) return@LaunchedEffect
        var prevNanos = 0L
        while (isPlaying) {
            withFrameNanos { nanos ->
                if (prevNanos != 0L) {
                    val dt = (nanos - prevNanos) / 1_000_000_000f
                    playTimeSec += dt.coerceIn(0f, 0.1f)
                    if (playTimeSec >= timeline.totalDurationSec) {
                        playTimeSec = 0f
                        seekNonce++
                    }
                }
                prevNanos = nanos
            }
        }
    }

    val persistProject: (MotionProject) -> Unit = { updated ->
        onProjectsChanged(motionStorage.upsertProject(updated))
    }

    val showMsg: (String) -> Unit = { m -> scope.launch { snackbar.showSnackbar(m) } }

    // Synchronized Motion Studio Voice + BGM live preview during play
    val playingEntry = remember(playTimeSec, timeline) { timeline.entryAt(playTimeSec) }
    val playingSceneAudioPath = remember(playingEntry?.scene?.id, activeProject.id, audioRefreshTick) {
        if (playingEntry == null) null
        else {
            val f = if (playingEntry.scene.id == ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID) {
                motionStorage.brandOutroAudioFile(activeProject.id)
            } else {
                motionStorage.sceneAudioFile(activeProject.id, playingEntry.scene.id)
            }
            f.takeIf { it.exists() && it.length() > 44 }?.absolutePath
        }
    }
    LaunchedEffect(
        isPlaying,
        isMuted,
        playingEntry?.scene?.id,
        playingSceneAudioPath,
        seekNonce,
        preparedBgmFile,
        activeProject.bgmStyle,
        activeProject.bgmVolume,
        activeProject.id,
        audioRefreshTick
    ) {
        val entryStart = playingEntry?.startSec ?: 0f
        val sceneVoiceShift = (playingEntry?.scene?.voiceStartOffsetSec ?: 0f) + settings.audioSceneLeadOffsetSec
        timelineAudioController.syncPlayback(
            isPlaying = isPlaying,
            isMuted = isMuted,
            playTimeSec = playTimeSec,
            seekNonce = seekNonce,
            voiceFilePath = playingSceneAudioPath,
            voiceBlockKey = "${playingEntry?.scene?.id.orEmpty()}|${playingSceneAudioPath.orEmpty()}|$audioRefreshTick",
            voiceOffsetSec = (playTimeSec - entryStart - sceneVoiceShift).coerceAtLeast(0f),
            bgmFile = preparedBgmFile,
            bgmKey = when {
                activeProject.customMusicRecipe != null -> "custom_${activeProject.customMusicRecipe.id}"
                activeProject.bgmStyle != com.dadeyar.studio.motion.model.MotionBgmStyle.NONE -> activeProject.bgmStyle.name
                else -> ""
            },
            baseBgmVolume = activeProject.bgmVolume.coerceIn(0.15f, 0.65f)
        )
    }

    val startMotionExport: () -> Unit = {
        exportJob?.cancel()
        exportJob = scope.launch {
            exportProgress = 0.04f
            exportMsg = "آماده‌سازی رندر..."
            val audioMap = activeProject.scenes.associate {
                it.id to motionStorage.sceneAudioFile(activeProject.id, it.id)
            }.toMutableMap()
            audioMap[ProjectSceneAssembler.CTA_SCENE_ID] =
                motionStorage.sceneAudioFile(activeProject.id, ProjectSceneAssembler.CTA_SCENE_ID)
            audioMap[ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID] =
                motionStorage.brandOutroAudioFile(activeProject.id)

            val outCopy = File(
                motionStorage.scheduledExportFile("manual_${System.currentTimeMillis()}").parentFile,
                "DadeyarMotion_${System.currentTimeMillis()}.mp4"
            )
            val res = exporter.exportToGallery(
                project = activeProject,
                sceneAudioFiles = audioMap,
                rawVideoFiles = motionStorage.collectRawVideoFiles(activeProject),
                sceneOverlayImageFiles = motionStorage.collectSceneOverlayImageFiles(activeProject),
                brandOutro = brandOutro,
                brandLogoBitmap = brandLogoBitmap,
                alsoSaveLocalCopy = outCopy,
                audioSceneLeadOffsetSec = settings.audioSceneLeadOffsetSec,
                postAudioPadSec = settings.scenePostAudioPadSec,
                onProgress = { p, msg ->
                    exportProgress = p
                    exportMsg = msg
                }
            )
            exportJob = null
            res.onSuccess {
                exportProgress = 1.0f
                exportMsg = null
                lastExportedFile = outCopy
                showMsg("ویدئو در گالری (Movies/DadeyarStudio) ذخیره شد ✅")
            }.onFailure { err ->
                exportMsg = null
                showMsg(err.localizedMessage ?: "خطا در رندر ویدئو")
            }
        }
    }

    val cancelMotionExport: () -> Unit = {
        exportJob?.cancel()
        exportJob = null
        exportMsg = null
        showMsg("رندر متوقف شد.")
    }

    val shareMotionExported: (File) -> Unit = { f ->
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری موشن‌گرافیک"))
        }.onFailure { showMsg("خطا در اشتراک‌گذاری") }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val isWide = maxWidth >= 820.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    MotionPreviewColumn(
                        project = activeProject,
                        timeline = timeline,
                        renderer = renderer,
                        brandLogoBitmap = brandLogoBitmap,
                        overlayImageCache = overlayImageCache,
                        playTimeSec = playTimeSec,
                        isPlaying = isPlaying,
                        isMuted = isMuted,
                        isExporting = exportJob != null,
                        exportProgress = exportProgress,
                        exportMsg = exportMsg,
                        lastExportedFile = lastExportedFile,
                        onTogglePlay = { isPlaying = !isPlaying },
                        onToggleMute = { isMuted = !isMuted },
                        onRestart = { playTimeSec = 0f; seekNonce++; isPlaying = true },
                        onSeek = { playTimeSec = it; seekNonce++ },
                        onToggleRatio = { nextRatio -> persistProject(activeProject.copy(aspectRatio = nextRatio)) },
                        onUpdateProject = persistProject,
                        onStartExport = startMotionExport,
                        onCancelExport = cancelMotionExport,
                        onShareExported = shareMotionExported,
                        modifier = Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                    )

                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudioTooltip("ویرایش سکانس‌ها، زیرنویس و صدا روی محور زمان چهارلایه") {
                                FilterChip(
                                    selected = timelineMode,
                                    onClick = { timelineMode = true },
                                    label = { Text("نمای تایم‌لاین (Timeline Studio)") }
                                )
                            }
                            StudioTooltip("تنظیمات AI، ۲۸ تم رنگی، ۱۰۲ قالب و زمان‌بندی اینستاگرام") {
                                FilterChip(
                                    selected = !timelineMode,
                                    onClick = { timelineMode = false },
                                    label = { Text("نمای کلاسیک (تب‌ها)") }
                                )
                            }
                        }
                        if (timelineMode) {
                            MotionTimelineStudioPanel(
                                project = activeProject,
                                brandOutro = brandOutro,
                                settings = settings,
                                motionStorage = motionStorage,
                                geminiTtsService = geminiTtsService,
                                elevenLabsService = elevenLabsService,
                                voiceProfiles = voiceProfiles,
                                audioPlayer = audioPlayer,
                                playTimeSec = playTimeSec,
                                isPlaying = isPlaying,
                                isMuted = isMuted,
                                onToggleMute = { isMuted = !isMuted },
                                selectedSceneIdx = selectedSceneIdx,
                                audioRefreshTick = audioRefreshTick,
                                onAudioUpdated = { audioRefreshTick++ },
                                isExporting = exportJob != null,
                                exportProgress = exportProgress,
                                exportMsg = exportMsg,
                                lastExportedFile = lastExportedFile,
                                onStartExport = startMotionExport,
                                onCancelExport = cancelMotionExport,
                                onShareExported = shareMotionExported,
                                onSelectScene = { selectedSceneIdx = it },
                                onTogglePlay = { isPlaying = !isPlaying },
                                onSeek = { playTimeSec = it; seekNonce++ },
                                onUpdateProject = persistProject,
                                onOpenClassicTab = { tabIdx ->
                                    editorTab = tabIdx
                                    timelineMode = false
                                },
                                onShowMessage = showMsg,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                        } else {
                            MotionEditorColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                editorTab = editorTab,
                                onSelectTab = { editorTab = it },
                                projects = projects,
                                activeProject = activeProject,
                                selectedSceneIdx = selectedSceneIdx,
                                onSelectScene = { selectedSceneIdx = it },
                                onSelectProject = {
                                    onSelectProject(it)
                                    selectedSceneIdx = 0
                                    playTimeSec = 0f
                                    seekNonce++
                                },
                                onCreateBlankProject = {
                                    val fresh = SampleMotionProjects.createBlankMotionProject(
                                        title = "پروژه موشن ${projects.size + 1}",
                                        ratio = settings.defaultAspectRatio,
                                        transition = settings.defaultTransitionStyle
                                    )
                                    onProjectsChanged(motionStorage.upsertProject(fresh))
                                    onSelectProject(fresh)
                                    selectedSceneIdx = 0
                                    playTimeSec = 0f
                                    seekNonce++
                                    showMsg("پروژه جدید کاملاً خام ساخته شد ✅")
                                },
                                onDeleteProject = { id ->
                                    val next = motionStorage.deleteProject(id)
                                    onProjectsChanged(next)
                                    onSelectProject(next.first())
                                    selectedSceneIdx = 0
                                    playTimeSec = 0f
                                },
                                onUpdateProject = persistProject,
                                onAudioUpdated = { audioRefreshTick++ },
                                settings = settings,
                                motionStorage = motionStorage,
                                aiGenerator = aiGenerator,
                                geminiTtsService = geminiTtsService,
                                elevenLabsService = elevenLabsService,
                                voiceProfiles = voiceProfiles,
                                recorder = recorder,
                                audioPlayer = audioPlayer,
                                scheduledPosts = scheduledPosts,
                                onSchedulesChanged = { scheduledPosts = it },
                                isExporting = exportJob != null,
                                exportProgress = exportProgress,
                                exportMsg = exportMsg,
                                lastExportedFile = lastExportedFile,
                                onStartExport = startMotionExport,
                                onCancelExport = cancelMotionExport,
                                onShareExported = shareMotionExported,
                                onShowMessage = showMsg
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MotionPreviewColumn(
                        project = activeProject,
                        timeline = timeline,
                        renderer = renderer,
                        brandLogoBitmap = brandLogoBitmap,
                        overlayImageCache = overlayImageCache,
                        playTimeSec = playTimeSec,
                        isPlaying = isPlaying,
                        isMuted = isMuted,
                        isExporting = exportJob != null,
                        exportProgress = exportProgress,
                        exportMsg = exportMsg,
                        lastExportedFile = lastExportedFile,
                        onTogglePlay = { isPlaying = !isPlaying },
                        onToggleMute = { isMuted = !isMuted },
                        onRestart = { playTimeSec = 0f; seekNonce++; isPlaying = true },
                        onSeek = { playTimeSec = it; seekNonce++ },
                        onToggleRatio = { nextRatio -> persistProject(activeProject.copy(aspectRatio = nextRatio)) },
                        onUpdateProject = persistProject,
                        onStartExport = startMotionExport,
                        onCancelExport = cancelMotionExport,
                        onShareExported = shareMotionExported,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioTooltip("ویرایش سکانس‌ها، زیرنویس و صدا روی محور زمان") {
                            FilterChip(
                                selected = timelineMode,
                                onClick = { timelineMode = true },
                                label = { Text("نمای تایم‌لاین") }
                            )
                        }
                        StudioTooltip("تنظیمات AI، ۲۸ تم رنگی، ۱۰۲ قالب و زمان‌بندی اینستاگرام") {
                            FilterChip(
                                selected = !timelineMode,
                                onClick = { timelineMode = false },
                                label = { Text("نمای کلاسیک (تب‌ها)") }
                            )
                        }
                    }
                    if (timelineMode) {
                        MotionTimelineStudioPanel(
                            project = activeProject,
                            brandOutro = brandOutro,
                            settings = settings,
                            motionStorage = motionStorage,
                            geminiTtsService = geminiTtsService,
                            elevenLabsService = elevenLabsService,
                            voiceProfiles = voiceProfiles,
                            audioPlayer = audioPlayer,
                            playTimeSec = playTimeSec,
                            isPlaying = isPlaying,
                            isMuted = isMuted,
                            onToggleMute = { isMuted = !isMuted },
                            selectedSceneIdx = selectedSceneIdx,
                            audioRefreshTick = audioRefreshTick,
                            onAudioUpdated = { audioRefreshTick++ },
                            isExporting = exportJob != null,
                            exportProgress = exportProgress,
                            exportMsg = exportMsg,
                            lastExportedFile = lastExportedFile,
                            onStartExport = startMotionExport,
                            onCancelExport = cancelMotionExport,
                            onShareExported = shareMotionExported,
                            onSelectScene = { selectedSceneIdx = it },
                            onTogglePlay = { isPlaying = !isPlaying },
                            onSeek = { playTimeSec = it; seekNonce++ },
                            onUpdateProject = persistProject,
                            onOpenClassicTab = { tabIdx ->
                                editorTab = tabIdx
                                timelineMode = false
                            },
                            onShowMessage = showMsg,
                            modifier = Modifier.fillMaxWidth().height(640.dp)
                        )
                    } else {
                        MotionEditorColumn(
                            modifier = Modifier.fillMaxWidth().height(640.dp),
                            editorTab = editorTab,
                            onSelectTab = { editorTab = it },
                            projects = projects,
                            activeProject = activeProject,
                            selectedSceneIdx = selectedSceneIdx,
                            onSelectScene = { selectedSceneIdx = it },
                            onSelectProject = {
                                onSelectProject(it)
                                selectedSceneIdx = 0
                                playTimeSec = 0f
                                seekNonce++
                            },
                            onCreateBlankProject = {
                                val fresh = SampleMotionProjects.createBlankMotionProject(
                                    title = "پروژه موشن ${projects.size + 1}",
                                    ratio = settings.defaultAspectRatio,
                                    transition = settings.defaultTransitionStyle
                                )
                                onProjectsChanged(motionStorage.upsertProject(fresh))
                                onSelectProject(fresh)
                                selectedSceneIdx = 0
                                playTimeSec = 0f
                                seekNonce++
                            },
                            onDeleteProject = { id ->
                                val next = motionStorage.deleteProject(id)
                                onProjectsChanged(next)
                                onSelectProject(next.first())
                                selectedSceneIdx = 0
                                playTimeSec = 0f
                            },
                            onUpdateProject = persistProject,
                            onAudioUpdated = { audioRefreshTick++ },
                            settings = settings,
                            motionStorage = motionStorage,
                            aiGenerator = aiGenerator,
                            geminiTtsService = geminiTtsService,
                            elevenLabsService = elevenLabsService,
                            voiceProfiles = voiceProfiles,
                            recorder = recorder,
                            audioPlayer = audioPlayer,
                            scheduledPosts = scheduledPosts,
                            onSchedulesChanged = { scheduledPosts = it },
                            isExporting = exportJob != null,
                            exportProgress = exportProgress,
                            exportMsg = exportMsg,
                            lastExportedFile = lastExportedFile,
                            onStartExport = startMotionExport,
                            onCancelExport = cancelMotionExport,
                            onShareExported = shareMotionExported,
                            onShowMessage = showMsg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MotionPreviewColumn(
    project: MotionProject,
    timeline: MotionTimeline,
    renderer: MotionCanvasRenderer,
    brandLogoBitmap: Bitmap?,
    overlayImageCache: Map<String, Bitmap>,
    playTimeSec: Float,
    isPlaying: Boolean,
    isMuted: Boolean,
    isExporting: Boolean,
    exportProgress: Float,
    exportMsg: String?,
    lastExportedFile: File?,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleRatio: (AspectRatio) -> Unit,
    onUpdateProject: (MotionProject) -> Unit = {},
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onShareExported: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeEntry = timeline.entryAt(playTimeSec)
    val overlayBmp = activeEntry?.scene?.mediaOverlay?.fileName?.let { overlayImageCache[it] }
    val previewAspect = if (project.aspectRatio == AspectRatio.PORTRAIT_9_16) 9f / 16f else 16f / 9f
    val isWebV2 = project.renderEngine == com.dadeyar.studio.motion.model.MotionRenderEngine.MODERN_WEB_V2

    ToolSectionCard(modifier = modifier, accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isWebV2) "پیش‌نمایش مدرن نسل ۲" else "پیش‌نمایش کلاسیک", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    selected = project.aspectRatio == AspectRatio.PORTRAIT_9_16,
                    onClick = { onToggleRatio(AspectRatio.PORTRAIT_9_16) },
                    label = { Text("۹:۱۶") }
                )
                FilterChip(
                    selected = project.aspectRatio == AspectRatio.LANDSCAPE_16_9,
                    onClick = { onToggleRatio(AspectRatio.LANDSCAPE_16_9) },
                    label = { Text("۱۶:۹") }
                )
            }
        }

        // Engine switcher & SFX toggle
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = isWebV2,
                onClick = { onUpdateProject(project.copy(renderEngine = com.dadeyar.studio.motion.model.MotionRenderEngine.MODERN_WEB_V2)) },
                label = { Text("موتور مدرن (۸ سبک)") }
            )
            FilterChip(
                selected = !isWebV2,
                onClick = { onUpdateProject(project.copy(renderEngine = com.dadeyar.studio.motion.model.MotionRenderEngine.CLASSIC_NATIVE)) },
                label = { Text("کلاسیک") }
            )
            FilterChip(
                selected = project.enableSfx,
                onClick = { onUpdateProject(project.copy(enableSfx = !project.enableSfx)) },
                label = { Text(if (project.enableSfx) "افکت صوتی ✓" else "افکت صوتی") }
            )
        }

        if (isWebV2) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = project.v2AutoMixStyles,
                    onClick = { onUpdateProject(project.copy(v2AutoMixStyles = !project.v2AutoMixStyles)) },
                    label = { Text("تنوع خودکار سبک") }
                )
                com.dadeyar.studio.motion.model.MotionV2Style.entries.forEach { st ->
                    FilterChip(
                        selected = project.v2Style == st,
                        onClick = { onUpdateProject(project.copy(v2Style = st)) },
                        label = { Text(st.titleFa) }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp)
                .aspectRatio(previewAspect)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            if (isWebV2) {
                com.dadeyar.studio.ui.components.WebMotionPreviewBox(
                    project = project,
                    timeline = timeline,
                    playTimeSec = playTimeSec,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        renderer.renderFrame(
                            canvas = canvas.nativeCanvas,
                            width = size.width.toInt().coerceAtLeast(1),
                            height = size.height.toInt().coerceAtLeast(1),
                            project = project,
                            timeline = timeline,
                            timeSec = playTimeSec,
                            brandLogoBitmap = brandLogoBitmap,
                            sceneOverlayBitmap = overlayBmp
                        )
                    }
                }
            }
        }

        Slider(
            value = playTimeSec.coerceIn(0f, timeline.totalDurationSec.coerceAtLeast(1f)),
            onValueChange = onSeek,
            valueRange = 0f..timeline.totalDurationSec.coerceAtLeast(1f),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioTooltipIconButton(
                    tooltipFa = if (isPlaying) "توقف پخش پیش‌نمایش" else "پخش زنده پیش‌نمایش با صدا و موسیقی",
                    onClick = onTogglePlay
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "پخش/توقف")
                }
                StudioTooltipIconButton(
                    tooltipFa = "بازگشت به ابتدای تایم‌لاین",
                    onClick = onRestart
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = "از ابتدا")
                }
                StudioTooltipIconButton(
                    tooltipFa = if (isMuted) "وصل صدای پیش‌نمایش" else "قطع موقت صدای پیش‌نمایش",
                    onClick = onToggleMute
                ) {
                    Icon(
                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "کنترل صدا",
                        tint = if (isMuted) Color(0xFFF87171) else Color(0xFF34D399)
                    )
                }
            }
            Text(
                "${"%.1f".format(playTimeSec)}s / ${"%.1f".format(timeline.totalDurationSec)}s",
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (isExporting) {
            LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth())
            Text(exportMsg ?: "در حال رندر...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(onClick = onCancelExport, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Cancel, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("لغو فوری رندر")
            }
        } else {
            Button(onClick = onStartExport, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("خروجی نهایی MP4 (${project.aspectRatio.width}×${project.aspectRatio.height})", color = Color.Black)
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
                Text("اشتراک‌گذاری خروجی اخیر")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionEditorColumn(
    modifier: Modifier,
    editorTab: Int,
    onSelectTab: (Int) -> Unit,
    projects: List<MotionProject>,
    activeProject: MotionProject,
    selectedSceneIdx: Int,
    onSelectScene: (Int) -> Unit,
    onSelectProject: (MotionProject) -> Unit,
    onCreateBlankProject: () -> Unit,
    onDeleteProject: (String) -> Unit,
    onUpdateProject: (MotionProject) -> Unit,
    onAudioUpdated: () -> Unit = {},
    settings: AppSettings,
    motionStorage: MotionStorage,
    aiGenerator: MotionAiGenerator,
    geminiTtsService: GeminiTtsService,
    elevenLabsService: ElevenLabsService,
    voiceProfiles: List<SavedVoiceProfile>,
    recorder: VoiceRecorder,
    audioPlayer: PreviewAudioPlayer,
    scheduledPosts: List<ScheduledPostItemAlias>,
    onSchedulesChanged: (List<ScheduledPostItemAlias>) -> Unit,
    isExporting: Boolean = false,
    exportProgress: Float = 0f,
    exportMsg: String? = null,
    lastExportedFile: File? = null,
    onStartExport: () -> Unit = {},
    onCancelExport: () -> Unit = {},
    onShareExported: (File) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val tabTitles = listOf("پروژه و AI", "۲۸ تم و ترنزیشن", "سکانس و ۱۰۲ قالب", "CTA و زمان‌بندی")

    Column(modifier = modifier) {
        TabRow(selectedTabIndex = editorTab, containerColor = MaterialTheme.colorScheme.surface) {
            tabTitles.forEachIndexed { idx, t ->
                Tab(
                    selected = editorTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = { Text(t, maxLines = 1) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (editorTab) {
                0 -> MotionProjectAndAiTab(
                    projects = projects,
                    activeProject = activeProject,
                    settings = settings,
                    aiGenerator = aiGenerator,
                    onSelectProject = onSelectProject,
                    onCreateBlankProject = onCreateBlankProject,
                    onDeleteProject = onDeleteProject,
                    onUpdateProject = onUpdateProject,
                    onShowMessage = onShowMessage
                )
                1 -> MotionThemesAndTransitionsTab(
                    project = activeProject,
                    onUpdateProject = onUpdateProject
                )
                2 -> MotionScenesAndTemplatesTab(
                    project = activeProject,
                    selectedSceneIdx = selectedSceneIdx,
                    settings = settings,
                    motionStorage = motionStorage,
                    geminiTtsService = geminiTtsService,
                    elevenLabsService = elevenLabsService,
                    voiceProfiles = voiceProfiles,
                    recorder = recorder,
                    audioPlayer = audioPlayer,
                    onSelectScene = onSelectScene,
                    onUpdateProject = onUpdateProject,
                    onAudioUpdated = onAudioUpdated,
                    onShowMessage = onShowMessage
                )
                3 -> MotionCtaAndScheduleTab(
                    project = activeProject,
                    settings = settings,
                    motionStorage = motionStorage,
                    scheduledPosts = scheduledPosts,
                    onUpdateProject = onUpdateProject,
                    onSchedulesChanged = onSchedulesChanged,
                    isExporting = isExporting,
                    exportProgress = exportProgress,
                    exportMsg = exportMsg,
                    lastExportedFile = lastExportedFile,
                    onStartExport = onStartExport,
                    onCancelExport = onCancelExport,
                    onShareExported = onShareExported,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}

private typealias ScheduledPostItemAlias = com.dadeyar.studio.motion.model.ScheduledPost

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionProjectAndAiTab(
    projects: List<MotionProject>,
    activeProject: MotionProject,
    settings: AppSettings,
    aiGenerator: MotionAiGenerator,
    onSelectProject: (MotionProject) -> Unit,
    onCreateBlankProject: () -> Unit,
    onDeleteProject: (String) -> Unit,
    onUpdateProject: (MotionProject) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var topicInput by remember(activeProject.id) { mutableStateOf(activeProject.topic) }
    var generatingAi by remember { mutableStateOf(false) }

    var projectSearch by remember { mutableStateOf("") }
    val filteredProjects = remember(projects, projectSearch) {
        val q = projectSearch.trim().lowercase()
        if (q.isBlank()) projects else projects.filter { it.title.lowercase().contains(q) || it.topic.lowercase().contains(q) }
    }

    ToolSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("پروژه‌های موشن‌گرافیک (${projects.size})", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCreateBlankProject) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("پروژه جدید")
                }
                if (projects.size > 1) {
                    IconButton(onClick = { onDeleteProject(activeProject.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف پروژه", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (projects.size > 2) {
            OutlinedTextField(
                value = projectSearch,
                onValueChange = { projectSearch = it },
                placeholder = { Text("جستجوی زنده پروژه‌های موشن...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredProjects, key = { it.id }) { p ->
                FilterChip(
                    selected = p.id == activeProject.id,
                    onClick = { onSelectProject(p) },
                    label = { Text(p.title) }
                )
            }
        }

        OutlinedTextField(
            value = activeProject.title,
            onValueChange = { onUpdateProject(activeProject.copy(title = it)) },
            label = { Text("عنوان پروژه") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Text("ساخت خودکار سناریو، قالب و زیرنویس با هوش مصنوعی", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = topicInput,
            onValueChange = { topicInput = it },
            label = { Text("موضوع ویدئو (مثلاً: معرفی ۳ ترفند هوش مصنوعی برای افزایش فروش)") },
            modifier = Modifier.fillMaxWidth()
        )
        val curSceneCount = activeProject.requestedSceneCount.coerceIn(2, 15)
        var sceneCountText by remember(activeProject.id, curSceneCount) { mutableStateOf(curSceneCount.toString()) }
        Text("تعداد شات / سکانس‌های ویدئو (۲ تا ۱۵):", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                enabled = curSceneCount > 2,
                onClick = {
                    val next = (curSceneCount - 1).coerceIn(2, 15)
                    sceneCountText = next.toString()
                    onUpdateProject(activeProject.copy(requestedSceneCount = next))
                }
            ) { Text("−") }
            OutlinedTextField(
                value = sceneCountText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(2)
                    sceneCountText = digits
                    digits.toIntOrNull()?.let { n ->
                        if (n in 2..15) onUpdateProject(activeProject.copy(requestedSceneCount = n))
                    }
                },
                label = { Text("تعداد شات") },
                singleLine = true,
                modifier = Modifier.width(108.dp)
            )
            OutlinedButton(
                enabled = curSceneCount < 15,
                onClick = {
                    val next = (curSceneCount + 1).coerceIn(2, 15)
                    sceneCountText = next.toString()
                    onUpdateProject(activeProject.copy(requestedSceneCount = next))
                }
            ) { Text("+") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(3, 4, 5, 6, 8, 10).forEach { cnt ->
                FilterChip(
                    selected = curSceneCount == cnt,
                    onClick = {
                        sceneCountText = cnt.toString()
                        onUpdateProject(activeProject.copy(requestedSceneCount = cnt))
                    },
                    label = { Text("$cnt شات") }
                )
            }
        }
        Button(
            enabled = !generatingAi && topicInput.isNotBlank(),
            onClick = {
                scope.launch {
                    generatingAi = true
                    val reqCount = sceneCountText.toIntOrNull()?.coerceIn(2, 15) ?: curSceneCount
                    val res = aiGenerator.generateMotionScript(
                        settings = settings,
                        currentProject = activeProject,
                        topic = topicInput,
                        requestedSceneCount = reqCount
                    )
                    generatingAi = false
                    res.onSuccess { updated ->
                        onUpdateProject(updated)
                        onShowMessage("سناریوی کامل با ${updated.scenes.size} سکانس و تم پیشنهادی ساخته شد ✅")
                    }.onFailure { err ->
                        onShowMessage(err.localizedMessage ?: "خطا در تولید سناریو")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            if (generatingAi) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text("در حال نوشتن سناریو و انتخاب قالب‌ها...", color = Color.Black)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("تولید خودکار موشن‌گرافیک ($curSceneCount شات) با ${settings.aiModelName}", color = Color.Black)
            }
        }
        if (activeProject.scenes.isNotEmpty() && activeProject.scenes.size != curSceneCount) {
            OutlinedButton(
                onClick = {
                    val existing = activeProject.scenes
                    val resized = if (existing.size > curSceneCount) {
                        existing.take(curSceneCount).mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    } else {
                        val list = existing.toMutableList()
                        val templates = com.dadeyar.studio.motion.model.SceneTemplate.entries
                        while (list.size < curSceneCount) {
                            val idx = list.size
                            list.add(
                                com.dadeyar.studio.motion.model.MotionSceneItem(
                                    orderIndex = idx,
                                    template = templates[(idx * 3) % templates.size],
                                    headline = "سکانس ${idx + 1}",
                                    subheadline = activeProject.topic.take(36),
                                    narrationText = "",
                                    durationSec = 5.0f
                                )
                            )
                        }
                        list.mapIndexed { i, sc -> sc.copy(orderIndex = i) }
                    }
                    onUpdateProject(activeProject.copy(scenes = resized))
                    onShowMessage("تعداد سکانس‌های فعلی به $curSceneCount شات تنظیم شد ✅")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("تنظیم تعداد سکانس‌های فعلی تایم‌لاین به $curSceneCount شات")
            }
        }
    }

    ToolSectionCard {
        Text("تنظیمات نمایش، هدر و موسیقی پس‌زمینه", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("نمایش زیرنویس متحرک فارسی")
            Switch(checked = activeProject.showCaptions, onCheckedChange = { onUpdateProject(activeProject.copy(showCaptions = it)) })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("نمایش بج بالای صفحه")
            Switch(checked = activeProject.showHeaderPill, onCheckedChange = { onUpdateProject(activeProject.copy(showHeaderPill = it)) })
        }
        if (activeProject.showHeaderPill) {
            OutlinedTextField(
                value = activeProject.headerLabel,
                onValueChange = { onUpdateProject(activeProject.copy(headerLabel = it)) },
                label = { Text("متن بج بالا") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        var showMotionBgmLibDialog by remember { mutableStateOf(false) }
        val libTracks = remember(context) { com.dadeyar.studio.motion.storage.CreativeLibraryStorage(context).loadCustomMusicLibrary() }
        Text("سبک موسیقی پس‌زمینه (و ${libTracks.size}+ آهنگ مخزن):", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionBgmStyle.entries.forEach { b ->
                FilterChip(
                    selected = activeProject.customMusicRecipe == null && activeProject.bgmStyle == b,
                    onClick = { onUpdateProject(activeProject.copy(bgmStyle = b, customMusicRecipe = null)) },
                    label = { Text(b.titleFa) }
                )
            }
            OutlinedButton(onClick = { showMotionBgmLibDialog = true }) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    activeProject.customMusicRecipe?.let { "مخزن: ${it.titleFa}" }
                        ?: "انتخاب از ${libTracks.size} آهنگ مخزن"
                )
            }
        }
        if (showMotionBgmLibDialog) {
            com.dadeyar.studio.ui.components.MusicLibraryPickerDialog(
                quickOptions = MotionBgmStyle.entries.toList(),
                selectedQuickOption = activeProject.bgmStyle,
                selectedCustomRecipeId = activeProject.customMusicRecipe?.id,
                optionLabel = { it.titleFa },
                isMuteOption = { it == MotionBgmStyle.NONE },
                synthesizeQuickPreview = { bgm ->
                    val out = File(context.cacheDir, "mbgm_prev_${bgm.name}.wav")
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
                    onUpdateProject(activeProject.copy(bgmStyle = bgm, customMusicRecipe = null))
                },
                onSelectCustomRecipe = { track ->
                    onUpdateProject(
                        activeProject.copy(
                            bgmStyle = if (activeProject.bgmStyle == MotionBgmStyle.NONE) MotionBgmStyle.UPBEAT_REELS else activeProject.bgmStyle,
                            customMusicRecipe = track
                        )
                    )
                },
                onDismiss = { showMotionBgmLibDialog = false }
            )
        }
        Text("حجم صدای موسیقی (${(activeProject.bgmVolume * 100).toInt()}٪):")
        Slider(
            value = activeProject.bgmVolume,
            onValueChange = { onUpdateProject(activeProject.copy(bgmVolume = it)) },
            valueRange = 0f..0.6f
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionThemesAndTransitionsTab(
    project: MotionProject,
    onUpdateProject: (MotionProject) -> Unit
) {
    val context = LocalContext.current
    val customThemes = remember(context) { com.dadeyar.studio.motion.storage.CreativeLibraryStorage(context).loadCustomThemes() }
    var themeSearch by remember { mutableStateOf("") }
    val filteredBuiltInThemes = remember(themeSearch) {
        val q = themeSearch.trim().lowercase()
        if (q.isBlank()) ColorTheme.entries
        else ColorTheme.entries.filter {
            it.titleFa.lowercase().contains(q) ||
                it.styleBadgeFa.lowercase().contains(q) ||
                it.pattern.titleFa.lowercase().contains(q) ||
                it.name.lowercase().contains(q)
        }
    }
    val filteredCustomThemes = remember(customThemes, themeSearch) {
        val q = themeSearch.trim().lowercase()
        if (q.isBlank()) customThemes
        else customThemes.filter { it.titleFa.lowercase().contains(q) || it.styleBadgeFa.lowercase().contains(q) }
    }
    OutlinedTextField(
        value = themeSearch,
        onValueChange = { themeSearch = it },
        placeholder = { Text("جستجوی زنده بین ${ColorTheme.entries.size} تم رنگی و تم‌های سفارشی...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    if (filteredCustomThemes.isNotEmpty()) {
        ToolSectionCard(accent = Color(0xFF06B6D4).copy(alpha = 0.4f)) {
            Text("تم‌های سفارشی ساخته‌شده در کارگاه مهارت و ایجنت (${filteredCustomThemes.size})", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filteredCustomThemes.forEach { ct ->
                    val selected = project.customTheme?.id == ct.id
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .width(195.dp)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onUpdateProject(project.copy(customTheme = ct)) }
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(Color(ct.bgTop), Color(ct.bgMid), Color(ct.bgBottom))))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(ct.accentPrimary)))
                                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(ct.accentSecondary)))
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(ct.accentPrimary), modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(ct.titleFa, style = MaterialTheme.typography.labelLarge, color = Color(ct.textPrimary), maxLines = 1)
                            Text("${ct.styleBadgeFa} • ${ct.pattern.titleFa}", style = MaterialTheme.typography.bodySmall, color = Color(ct.textSecondary), maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("۲۸ تم متنوع و متمایز (روشن، لوکس، ارگانیک، بروتالیست، سینمایی، صنعتی و تخصصی)", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            "هر تم دارای پالت رنگی مستقل و الگوی پس‌زمینه اختصاصی است تا خروجی‌ها کاملاً متفاوت و متناسب با برند باشند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            filteredBuiltInThemes.forEach { t ->
                val selected = project.customTheme == null && project.theme == t
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .width(195.dp)
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onUpdateProject(project.copy(theme = t, customTheme = null)) }
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(t.bgTop), Color(t.bgMid), Color(t.bgBottom))
                                )
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(t.accentPrimary)))
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(t.accentSecondary)))
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(t.accentPrimary), modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(t.titleFa, style = MaterialTheme.typography.labelLarge, color = Color(t.textPrimary), maxLines = 1)
                        Text("${t.styleBadgeFa} • ${t.pattern.titleFa}", style = MaterialTheme.typography.bodySmall, color = Color(t.textSecondary), maxLines = 1)
                    }
                }
            }
        }
    }

    ToolSectionCard {
        Text("افکت سینمایی تغییر سکانس (Scene Transition)", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SceneTransitionStyle.entries.forEach { st ->
                FilterChip(
                    selected = project.transitionStyle == st,
                    onClick = { onUpdateProject(project.copy(transitionStyle = st)) },
                    label = { Text(st.titleFa) }
                )
            }
        }
        Text(project.transitionStyle.descFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionScenesAndTemplatesTab(
    project: MotionProject,
    selectedSceneIdx: Int,
    settings: AppSettings,
    motionStorage: MotionStorage,
    geminiTtsService: GeminiTtsService,
    elevenLabsService: ElevenLabsService,
    voiceProfiles: List<SavedVoiceProfile>,
    recorder: VoiceRecorder,
    audioPlayer: PreviewAudioPlayer,
    onSelectScene: (Int) -> Unit,
    onUpdateProject: (MotionProject) -> Unit,
    onAudioUpdated: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeIdx = selectedSceneIdx.coerceIn(0, (project.scenes.size - 1).coerceAtLeast(0))
    val scene = project.scenes.getOrNull(safeIdx)

    var showTemplatePicker by remember { mutableStateOf(false) }
    var showOverlayUpscaleDialog by remember { mutableStateOf(false) }
    var fetchingWebImage by remember { mutableStateOf(false) }
    var generatingAiImage by remember { mutableStateOf(false) }
    var synthesizingVoice by remember { mutableStateOf(false) }
    var synthesizingAll by remember { mutableStateOf(false) }
    var isRecordingMic by remember { mutableStateOf(false) }
    var playingSceneAudio by remember { mutableStateOf(false) }
    val selectedCloneProfileId = project.selectedVoiceProfileId.ifBlank { voiceProfiles.firstOrNull()?.id.orEmpty() }

    val overlayImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null || scene == null) return@rememberLauncherForActivityResult
        scope.launch {
            val fileName = "ov_${scene.id}_${System.currentTimeMillis()}.jpg"
            val dest = motionStorage.overlayFile(fileName)
            ProductImageEnhancer.copyUriToFile(context, uri, dest).onSuccess {
                val updatedList = project.scenes.toMutableList()
                val curOv = scene.mediaOverlay ?: SceneMediaOverlay()
                updatedList[safeIdx] = scene.copy(mediaOverlay = curOv.copy(fileName = fileName, isVideo = false))
                onUpdateProject(project.copy(scenes = updatedList))
                onShowMessage("تصویر به سکانس اضافه شد ✅")
            }.onFailure { onShowMessage("خطا در بارگذاری تصویر") }
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null || scene == null) return@rememberLauncherForActivityResult
        scope.launch {
            val outWav = motionStorage.sceneAudioFile(project.id, scene.id)
            AudioDecoder.decodeUriToMono44100Wav(context, uri, outWav).onSuccess { dur ->
                com.dadeyar.studio.engine.WavUtils.clearAudioCacheTag(outWav)
                val list = project.scenes.toMutableList()
                list[safeIdx] = scene.copy(
                    audioFileName = outWav.name,
                    durationSec = (dur + settings.scenePostAudioPadSec.coerceIn(0.05f, 1.0f)).coerceIn(2.5f, 180f)
                )
                onUpdateProject(project.copy(scenes = list))
                onAudioUpdated()
                onShowMessage("فایل صوتی برای سکانس جایگزین شد ✅ (${"%.1f".format(dur)}s)")
            }.onFailure { onShowMessage("خطا در تبدیل فایل صوتی") }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted || scene == null) {
            onShowMessage("مجوز میکروفون لازم است.")
            return@rememberLauncherForActivityResult
        }
        val outWav = motionStorage.sceneAudioFile(project.id, scene.id)
        isRecordingMic = true
        recorder.startRecording(
            outFile = outWav,
            onAmplitude = {},
            onError = { err ->
                isRecordingMic = false
                onShowMessage(err)
            }
        )
    }

    ToolSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("سکانس‌های پروژه (${project.scenes.size})", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = {
                    val blank = MotionSceneItem(
                        orderIndex = project.scenes.size,
                        template = com.dadeyar.studio.motion.model.SceneTemplate.HERO_LOGO,
                        headline = "",
                        subheadline = "",
                        narrationText = "",
                        durationSec = 5.0f
                    )
                    val nextList = project.scenes + blank
                    onUpdateProject(project.copy(scenes = nextList))
                    onSelectScene(nextList.lastIndex)
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("سکانس خام")
                }
                OutlinedButton(onClick = {
                    val sample = TemplatePreviewCatalog.sampleSceneFor(com.dadeyar.studio.motion.model.SceneTemplate.FEATURE_GRID)
                        .copy(id = UUID.randomUUID().toString(), orderIndex = project.scenes.size, durationSec = 5.5f)
                    val nextList = project.scenes + sample
                    onUpdateProject(project.copy(scenes = nextList))
                    onSelectScene(nextList.lastIndex)
                }) {
                    Text("با قالب آماده")
                }
                if (project.scenes.size > 1 && scene != null) {
                    IconButton(onClick = {
                        val nextList = project.scenes.toMutableList().also { it.removeAt(safeIdx) }
                        onUpdateProject(project.copy(scenes = nextList))
                        onSelectScene((safeIdx - 1).coerceAtLeast(0))
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف سکانس", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(project.scenes) { idx, sc ->
                FilterChip(
                    selected = idx == safeIdx,
                    onClick = { onSelectScene(idx) },
                    label = { Text("سکانس ${idx + 1}: ${sc.template.titleFa}") }
                )
            }
        }
    }

    if (scene == null) return

    ToolSectionCard(accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("قالب فعال: ${scene.template.titleFa}", style = MaterialTheme.typography.titleMedium)
                Text(scene.template.descFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { showTemplatePicker = true }) {
                Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تغییر از ۱۰۲ قالب", color = Color.Black)
            }
        }

        val updateScene: (MotionSceneItem) -> Unit = { updatedScene ->
            val list = project.scenes.toMutableList()
            list[safeIdx] = updatedScene
            onUpdateProject(project.copy(scenes = list))
        }

        OutlinedTextField(
            value = scene.headline,
            onValueChange = { updateScene(scene.copy(headline = it)) },
            label = { Text("تیتر اصلی سکانس") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = scene.subheadline,
            onValueChange = { updateScene(scene.copy(subheadline = it)) },
            label = { Text("زیرعنوان / عدد شاخص") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = scene.narrationText,
            onValueChange = { updateScene(scene.copy(narrationText = it)) },
            label = { Text("متن نریشن / گویندگی فارسی") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = scene.captions.joinToString("\n"),
            onValueChange = { raw ->
                updateScene(scene.copy(captions = raw.lines().filter { it.isNotBlank() }))
            },
            label = { Text("خطوط زیرنویس (هر خط در یک سطر)") },
            modifier = Modifier.fillMaxWidth()
        )
        Text("مدت‌زمان سکانس: ${"%.1f".format(scene.durationSec)} ثانیه")
        Slider(
            value = scene.durationSec.coerceIn(2f, 60f),
            onValueChange = { updateScene(scene.copy(durationSec = it)) },
            valueRange = 2f..20f
        )

        if (scene.cards.isNotEmpty()) {
            Text("آیتم‌ها / کارت‌های قالب (${scene.cards.size}):", style = MaterialTheme.typography.labelLarge)
            scene.cards.forEachIndexed { cIdx, cItem ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = cItem.title,
                        onValueChange = { txt ->
                            val nextCards = scene.cards.toMutableList()
                            nextCards[cIdx] = cItem.copy(title = txt)
                            updateScene(scene.copy(cards = nextCards))
                        },
                        label = { Text("عنوان ${cIdx + 1}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cItem.subtitle,
                        onValueChange = { txt ->
                            val nextCards = scene.cards.toMutableList()
                            nextCards[cIdx] = cItem.copy(subtitle = txt)
                            updateScene(scene.copy(cards = nextCards))
                        },
                        label = { Text("توضیح") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Voice Generation Card for Scene
    ToolSectionCard {
        Text("صداگذاری این سکانس", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Text("انتخاب صدای کلون‌شده از خزانه (ElevenLabs):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    voiceProfiles.forEach { vp ->
                        FilterChip(
                            selected = selectedCloneProfileId == vp.id,
                            onClick = { onUpdateProject(project.copy(selectedVoiceProfileId = vp.id)) },
                            label = { Text(vp.name) }
                        )
                    }
                }
            }
            if (!ElevenLabsService.isConfigured(settings)) {
                Text(
                    "کلید ElevenLabs ثبت نشده؛ هنگام ساخت، خودکار با گوینده ایرانی (edge-tts) تولید می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        if (project.voiceSource == MotionVoiceSource.OFFLINE_ANDROID_TTS &&
            (showMissingOfflinePrompt || (offlinePackStatus != null && offlinePackStatus != OfflineTtsStatus.READY))
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "بسته زبان فارسی گوینده آفلاین روی دستگاه نصب نیست.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { OfflineAndroidTtsEngine.openAndroidTtsSettings(context) }) {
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
            if (project.voiceSource == MotionVoiceSource.EDGE_TTS_IRANIAN) {
                Text(
                    "پیشنهاد: صدای دلارا/فرید کمی رباتیک است. برای لحن گرم‌تر و طبیعی‌تر، گزینه «گوینده حرفه‌ای Gemini Audio» را انتخاب کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        val sceneWav = motionStorage.sceneAudioFile(project.id, scene.id)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (project.voiceSource == MotionVoiceSource.MANUAL_MIC) {
                Button(onClick = {
                    if (isRecordingMic) {
                        recorder.stopRecording()
                        isRecordingMic = false
                        val list = project.scenes.toMutableList()
                        list[safeIdx] = scene.copy(audioFileName = sceneWav.name)
                        onUpdateProject(project.copy(scenes = list))
                        onAudioUpdated()
                        onShowMessage("ضبط صدا ذخیره شد ✅")
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            isRecordingMic = true
                            recorder.startRecording(sceneWav, {}, { err -> isRecordingMic = false; onShowMessage(err) })
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }) {
                    Icon(if (isRecordingMic) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, tint = Color.Black)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRecordingMic) "توقف ضبط" else "ضبط با میکروفون", color = Color.Black)
                }
            } else {
                Button(
                    enabled = !synthesizingVoice && !synthesizingAll && scene.narrationText.isNotBlank(),
                    onClick = {
                        scope.launch {
                            synthesizingVoice = true
                            val result = MotionVoiceSynthesizer.synthesizeSceneVoice(
                                context = context,
                                project = project,
                                narrationText = scene.narrationText,
                                outWavFile = sceneWav,
                                settings = settings,
                                voiceProfiles = voiceProfiles,
                                geminiTtsService = geminiTtsService,
                                elevenLabsService = elevenLabsService,
                                selectedProfileIdOverride = selectedCloneProfileId
                            )
                            synthesizingVoice = false
                            result.onSuccess { vRes ->
                                showMissingOfflinePrompt = false
                                val list = project.scenes.toMutableList()
                                list[safeIdx] = scene.copy(
                                    audioFileName = sceneWav.name,
                                    durationSec = (vRes.durationSec + settings.scenePostAudioPadSec.coerceIn(0.05f, 1.0f)).coerceIn(2.5f, 180f)
                                )
                                onUpdateProject(project.copy(scenes = list))
                                onAudioUpdated()
                                onShowMessage(vRes.statusMessageFa)
                            }.onFailure { err ->
                                if (OfflineAndroidTtsEngine.isMissingPersianPackError(err)) {
                                    showMissingOfflinePrompt = true
                                }
                                onShowMessage(err.localizedMessage ?: "خطا در تولید صدا")
                            }
                        }
                    }
                ) {
                    if (synthesizingVoice) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
                    } else {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.Black)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("تولید صدای سکانس", color = Color.Black)
                }

                OutlinedButton(
                    enabled = !synthesizingVoice && !synthesizingAll && project.scenes.any { it.narrationText.isNotBlank() },
                    onClick = {
                        scope.launch {
                            synthesizingAll = true
                            val list = project.scenes.toMutableList()
                            var okCount = 0
                            var usedFallbackAny = false
                            var firstErr: String? = null
                            for (i in list.indices) {
                                val sc = list[i]
                                if (sc.narrationText.isBlank()) continue
                                val outF = motionStorage.sceneAudioFile(project.id, sc.id)
                                val r = MotionVoiceSynthesizer.synthesizeSceneVoice(
                                    context = context,
                                    project = project,
                                    narrationText = sc.narrationText,
                                    outWavFile = outF,
                                    settings = settings,
                                    voiceProfiles = voiceProfiles,
                                    geminiTtsService = geminiTtsService,
                                    elevenLabsService = elevenLabsService,
                                    selectedProfileIdOverride = selectedCloneProfileId,
                                    skipIfCached = true
                                )
                                if (r.isSuccess) {
                                    val vr = r.getOrThrow()
                                    list[i] = sc.copy(
                                        audioFileName = outF.name,
                                        durationSec = (vr.durationSec + settings.scenePostAudioPadSec.coerceIn(0.05f, 1.0f)).coerceIn(2.5f, 180f)
                                    )
                                    okCount++
                                    if (!vr.usedCache && project.voiceSource == MotionVoiceSource.GEMINI_AUDIO_TTS && i < list.lastIndex) {
                                        kotlinx.coroutines.delay(750L)
                                    }
                                } else {
                                    val e = r.exceptionOrNull()
                                    if (OfflineAndroidTtsEngine.isMissingPersianPackError(e)) {
                                        showMissingOfflinePrompt = true
                                    }
                                    if (firstErr == null) firstErr = e?.localizedMessage
                                }
                            }
                            synthesizingAll = false
                            if (okCount > 0) {
                                onUpdateProject(project.copy(scenes = list))
                                onAudioUpdated()
                                onShowMessage("صدای $okCount سکانس ساخته شد ✅")
                            } else {
                                onShowMessage(firstErr ?: "خطا در تولید صدای سکانس‌ها")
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
            }

            OutlinedButton(
                enabled = !synthesizingVoice && !synthesizingAll,
                onClick = { audioFilePicker.launch(arrayOf("audio/*")) }
            ) {
                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("جایگزینی صدا با فایل ضبط‌شده از دستگاه")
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
                    Icon(if (playingSceneAudio) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("پخش")
                }
            }
        }
    }

    // Per-scene Media Overlay Card
    ToolSectionCard {
        Text("تصویر اختصاصی روی این سکانس (Overlay)", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { overlayImagePicker.launch(arrayOf("image/*")) }) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (scene.mediaOverlay?.fileName != null) "تغییر تصویر" else "افزودن تصویر به سکانس")
            }
            OutlinedButton(
                enabled = !generatingAiImage && !fetchingWebImage,
                onClick = {
                    scope.launch {
                        generatingAiImage = true
                        val topicHint = com.dadeyar.studio.motion.network.MotionTopicImageFetcher.buildSearchQuery(
                            headline = scene.headline,
                            narration = scene.narrationText,
                            highlightWord = scene.highlightWord
                        )
                        val promptEn = "Clean modern flat editorial vector illustration about $topicHint, bold vibrant colors, high contrast, minimal clean composition, centered subject, NO text, NO letters, NO watermark"
                        val fileName = "ov_ai_${scene.id}_${System.currentTimeMillis()}.png"
                        val dest = motionStorage.overlayFile(fileName)
                        com.dadeyar.studio.network.AiImageGeneratorService()
                            .generateImage(
                                settings = settings,
                                promptEn = promptEn,
                                aspectRatio = project.aspectRatio,
                                outImageFile = dest
                            )
                            .onSuccess {
                                val list = project.scenes.toMutableList()
                                val curOv = scene.mediaOverlay ?: SceneMediaOverlay()
                                list[safeIdx] = scene.copy(mediaOverlay = curOv.copy(fileName = fileName, isVideo = false))
                                onUpdateProject(project.copy(scenes = list))
                                onShowMessage("تصویر هوشمند اختصاصی سکانس ساخته شد ✅")
                            }
                            .onFailure { err ->
                                onShowMessage(err.message ?: "ساخت تصویر هوشمند ناموفق بود")
                            }
                        generatingAiImage = false
                    }
                }
            ) {
                if (generatingAiImage) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (generatingAiImage) "در حال ساخت..." else "ساخت تصویر هوشمند AI")
            }
            OutlinedButton(
                enabled = !fetchingWebImage && !generatingAiImage,
                onClick = {
                    scope.launch {
                        fetchingWebImage = true
                        val query = com.dadeyar.studio.motion.network.MotionTopicImageFetcher.buildSearchQuery(
                            headline = scene.headline,
                            narration = scene.narrationText,
                            highlightWord = scene.highlightWord
                        )
                        val fileName = "ov_web_${scene.id}_${System.currentTimeMillis()}.png"
                        val dest = motionStorage.overlayFile(fileName)
                        com.dadeyar.studio.motion.network.MotionTopicImageFetcher
                            .fetchAndSaveTopicImage(query, dest)
                            .onSuccess { usedQuery ->
                                val list = project.scenes.toMutableList()
                                val curOv = scene.mediaOverlay ?: SceneMediaOverlay()
                                list[safeIdx] = scene.copy(mediaOverlay = curOv.copy(fileName = fileName, isVideo = false))
                                onUpdateProject(project.copy(scenes = list))
                                onShowMessage("تصویر مرتبط برای «$usedQuery» دریافت و به سکانس اضافه شد ✅")
                            }
                            .onFailure { err ->
                                onShowMessage(err.message ?: "خطا در دریافت تصویر موضوعی از اینترنت")
                            }
                        fetchingWebImage = false
                    }
                }
            ) {
                if (fetchingWebImage) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (fetchingWebImage) "در حال جستجو..." else "دریافت تصویر/لوگو از وب")
            }
            OutlinedButton(onClick = { showOverlayUpscaleDialog = true }) {
                Icon(Icons.Rounded.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ارتقای کیفیت و تنظیم ابعاد")
            }
            if (scene.mediaOverlay != null) {
                OutlinedButton(onClick = {
                    val list = project.scenes.toMutableList()
                    list[safeIdx] = scene.copy(mediaOverlay = null)
                    onUpdateProject(project.copy(scenes = list))
                }) {
                    Text("حذف تصویر")
                }
            }
        }

        val ov = scene.mediaOverlay
        if (ov != null) {
            val updateOv: (SceneMediaOverlay) -> Unit = { nextOv ->
                val list = project.scenes.toMutableList()
                list[safeIdx] = scene.copy(mediaOverlay = nextOv)
                onUpdateProject(project.copy(scenes = list))
            }
            Text("جایگاه نمایش:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaPlacement.entries.forEach { pl ->
                    FilterChip(selected = ov.placement == pl, onClick = { updateOv(ov.copy(placement = pl)) }, label = { Text(pl.titleFa) })
                }
            }
            Text("سبک قاب تصویر:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaVisualStyle.entries.forEach { st ->
                    FilterChip(selected = ov.style == st, onClick = { updateOv(ov.copy(style = st)) }, label = { Text(st.titleFa) })
                }
            }
            Text("انیمیشن ورود:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaEnterAnim.entries.forEach { ea ->
                    FilterChip(selected = ov.enterAnim == ea, onClick = { updateOv(ov.copy(enterAnim = ea)) }, label = { Text(ea.titleFa) })
                }
            }
            Text("انیمیشن خروج:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaExitAnim.entries.forEach { ex ->
                    FilterChip(selected = ov.exitAnim == ex, onClick = { updateOv(ov.copy(exitAnim = ex)) }, label = { Text(ex.titleFa) })
                }
            }
            Text("مقیاس تصویر (${(ov.scale * 100).toInt()}٪):")
            Slider(value = ov.scale, onValueChange = { updateOv(ov.copy(scale = it)) }, valueRange = 0.45f..1.0f)
        }
    }

    if (showTemplatePicker) {
        MotionTemplatePickerDialog(
            currentTemplate = scene.template,
            theme = project.theme,
            onDismiss = { showTemplatePicker = false },
            onSelect = { chosenTpl, replaceTitles ->
                showTemplatePicker = false
                val list = project.scenes.toMutableList()
                list[safeIdx] = TemplatePreviewCatalog.applyTemplate(scene, chosenTpl, replaceTitles)
                onUpdateProject(project.copy(scenes = list))
            }
        )
    }

    if (showOverlayUpscaleDialog) {
        val curFile = scene.mediaOverlay?.fileName?.let { motionStorage.overlayFile(it) }?.takeIf { it.exists() }
        ImageUpscaleReframeDialog(
            titleFa = "ارتقای کیفیت و تنظیم ابعاد تصویر سکانس",
            initialImageFile = curFile,
            initialPreset = ImageTargetPreset.fromAspectRatio(project.aspectRatio),
            workDir = motionStorage.overlayFile("tmp_dir").parentFile ?: context.cacheDir,
            onDismiss = { showOverlayUpscaleDialog = false },
            onApplied = { res ->
                showOverlayUpscaleDialog = false
                val destName = "ov_up_${scene.id}_${System.currentTimeMillis()}.jpg"
                val destFile = motionStorage.overlayFile(destName)
                res.outFile.copyTo(destFile, overwrite = true)
                val curOv = scene.mediaOverlay ?: SceneMediaOverlay()
                val list = project.scenes.toMutableList()
                list[safeIdx] = scene.copy(mediaOverlay = curOv.copy(fileName = destName, isVideo = false))
                onUpdateProject(project.copy(scenes = list))
                onShowMessage("تصویر (${res.outWidth}×${res.outHeight}) ارتقا و در سکانس قرار گرفت ✅")
            }
        )
    }
}
