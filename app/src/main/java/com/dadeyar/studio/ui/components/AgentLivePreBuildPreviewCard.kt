package com.dadeyar.studio.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dadeyar.studio.data.AppSettings
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.engine.TimelinePreviewAudioController
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.engine.MotionCanvasRenderer
import com.dadeyar.studio.motion.model.AgentMusicMode
import com.dadeyar.studio.motion.model.AgentSession
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.storage.AgentStorage
import com.dadeyar.studio.motion.storage.MotionStorage
import com.dadeyar.studio.network.AgentOrchestrator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Interactive 60-FPS pre-build canvas + synchronized audio preview for [AgentSession]
 * before committing to a final MP4 export.
 */
@Composable
fun AgentLivePreBuildPreviewCard(
    session: AgentSession,
    settings: AppSettings,
    orchestrator: AgentOrchestrator,
    agentStorage: AgentStorage,
    motionStorage: MotionStorage,
    onSessionUpdated: (AgentSession) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val renderer = remember(context) { MotionCanvasRenderer(context) }
    val audioController = remember(context) { TimelinePreviewAudioController(context) }

    var isPlaying by remember(session.id) { mutableStateOf(false) }
    var isMuted by remember(session.id) { mutableStateOf(false) }
    var playTimeSec by remember(session.id) { mutableFloatStateOf(0f) }
    var seekNonce by remember(session.id) { mutableIntStateOf(0) }
    var audioRefreshTick by remember { mutableIntStateOf(0) }
    var preparedBgmFile by remember(session.id) { mutableStateOf<File?>(null) }
    var synthesizingPreviewVoice by remember { mutableStateOf(false) }
    var synthMsg by remember { mutableStateOf<String?>(null) }

    val previewProject = remember(session) { orchestrator.toMotionProject(session) }
    val audioDurationMap = remember(session.id, session.scenes, audioRefreshTick) {
        buildMap {
            session.scenes.forEach { sc ->
                val f = agentStorage.sessionAudioFile(session.id, sc.id)
                if (f.exists() && f.length() > 44L) {
                    val dur = WavUtils.readDurationSec(f)
                    if (dur > 0.2f) put(sc.id, dur)
                }
            }
        }
    }
    val timeline = remember(previewProject, audioDurationMap, settings.scenePostAudioPadSec) {
        MotionTimeline.build(
            scenes = previewProject.scenes,
            audioDurationBySceneIdSec = audioDurationMap,
            postAudioPadSec = settings.scenePostAudioPadSec
        )
    }

    val overlayImageCache = remember(session.id, session.scenes) {
        buildMap {
            session.scenes.forEach { sc ->
                val path = sc.mediaPath?.takeIf { it.isNotBlank() } ?: return@forEach
                val file = File(path)
                if (file.exists() && !path.endsWith(".mp4", ignoreCase = true)) {
                    runCatching { BitmapFactory.decodeFile(file.absolutePath) }
                        .getOrNull()
                        ?.let { put(file.name, it) }
                }
            }
        }
    }
    val brandLogoBitmap: Bitmap? = remember(session.brandOutro.customImagePath) {
        motionStorage.loadBrandLogoBitmap(session.brandOutro)
    }

    LaunchedEffect(
        session.id,
        session.musicMode,
        session.builtInBgmStyle,
        session.customMusicRecipe
    ) {
        preparedBgmFile = when (session.musicMode) {
            AgentMusicMode.NONE -> null
            AgentMusicMode.CUSTOM_COMPOSED -> {
                val recipe = session.customMusicRecipe
                if (recipe != null) audioController.ensureCustomRecipeBgmWav(recipe)
                else audioController.ensureMotionBgmWav(session.builtInBgmStyle)
            }
            AgentMusicMode.LIBRARY_PRESET -> {
                val recipe = session.customMusicRecipe
                if (recipe != null) audioController.ensureCustomRecipeBgmWav(recipe)
                else audioController.ensureMotionBgmWav(session.builtInBgmStyle)
            }
        }
    }

    LaunchedEffect(isPlaying, timeline.totalDurationSec) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (isActive && isPlaying) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    val next = playTimeSec + dt
                    if (next >= timeline.totalDurationSec) {
                        playTimeSec = 0f
                        isPlaying = false
                        seekNonce++
                    } else {
                        playTimeSec = next
                    }
                }
                lastNs = now
            }
        }
    }

    val playingEntry = timeline.entryAt(playTimeSec)
    LaunchedEffect(
        isPlaying,
        isMuted,
        playingEntry?.scene?.id,
        seekNonce,
        preparedBgmFile,
        session.bgmVolume,
        audioRefreshTick
    ) {
        val voiceFile = playingEntry?.let { entry ->
            agentStorage.sessionAudioFile(session.id, entry.scene.id).takeIf { it.exists() && it.length() > 44L }
        }
        val bgmKey = when {
            session.musicMode == AgentMusicMode.NONE -> "none"
            session.customMusicRecipe != null -> "custom_${session.customMusicRecipe.id}"
            else -> "bgm_${session.builtInBgmStyle.name}"
        }
        audioController.syncPlayback(
            isPlaying = isPlaying,
            isMuted = isMuted,
            playTimeSec = playTimeSec,
            seekNonce = seekNonce,
            voiceFilePath = voiceFile?.absolutePath,
            voiceBlockKey = playingEntry?.scene?.id.orEmpty(),
            voiceOffsetSec = playingEntry?.let {
                (playTimeSec - it.startSec - settings.audioSceneLeadOffsetSec).coerceAtLeast(0f)
            } ?: 0f,
            bgmFile = preparedBgmFile,
            bgmKey = bgmKey,
            baseBgmVolume = if (session.musicMode == AgentMusicMode.NONE) 0f else session.bgmVolume
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            audioController.release()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "پیش‌نمایش تعاملی قبل از ساخت ویدئوی نهایی",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val readyVoices = audioDurationMap.size
                    Text(
                        "${session.scenes.size} سکانس • صدای آماده: $readyVoices/${session.scenes.size} • جمع: ${"%.1f".format(timeline.totalDurationSec)} ثانیه",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    enabled = !synthesizingPreviewVoice && session.scenes.isNotEmpty(),
                    onClick = {
                        scope.launch {
                            synthesizingPreviewVoice = true
                            synthMsg = "تولید صدا برای پیش‌شنوایی..."
                            val res = orchestrator.synthesizeAllScenesAndSyncDurations(
                                session = session,
                                settings = settings,
                                agentStorage = agentStorage
                            ) { msg -> synthMsg = msg }
                            synthesizingPreviewVoice = false
                            synthMsg = null
                            res.onSuccess { updated ->
                                onSessionUpdated(updated)
                                audioRefreshTick++
                                onShowMessage("صداهای پیش‌نمایش آماده شدند ✅ الان دکمه پخش را بزنید.")
                            }.onFailure { err ->
                                onShowMessage(err.localizedMessage ?: "خطا در آماده‌سازی صدا")
                            }
                        }
                    }
                ) {
                    if (synthesizingPreviewVoice) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(synthMsg ?: "آماده‌سازی صدا برای پخش")
                }
            }

            val previewAspect = if (session.aspectRatio == AspectRatio.PORTRAIT_9_16) 9f / 16f else 16f / 9f
            val overlayBmp = playingEntry?.scene?.mediaOverlay?.fileName?.let { overlayImageCache[it] }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .aspectRatio(previewAspect)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .align(Alignment.CenterHorizontally)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        renderer.renderFrame(
                            canvas = canvas.nativeCanvas,
                            width = size.width.toInt().coerceAtLeast(1),
                            height = size.height.toInt().coerceAtLeast(1),
                            project = previewProject,
                            timeline = timeline,
                            timeSec = playTimeSec.coerceIn(0f, timeline.totalDurationSec),
                            brandLogoBitmap = brandLogoBitmap,
                            sceneOverlayBitmap = overlayBmp
                        )
                    }
                }
            }

            Slider(
                value = playTimeSec.coerceIn(0f, timeline.totalDurationSec.coerceAtLeast(1f)),
                onValueChange = { nextT ->
                    playTimeSec = nextT
                    seekNonce++
                },
                valueRange = 0f..timeline.totalDurationSec.coerceAtLeast(1f),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StudioTooltipIconButton(
                        tooltipFa = if (isPlaying) "توقف پیش‌نمایش" else "پخش زنده پیش‌نمایش (تصویر، زیرنویس، صدا و موزیک)",
                        onClick = { isPlaying = !isPlaying }
                    ) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "پخش")
                    }
                    StudioTooltipIconButton(
                        tooltipFa = "بازگشت به ابتدا",
                        onClick = {
                            playTimeSec = 0f
                            seekNonce++
                        }
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = "از ابتدا")
                    }
                    StudioTooltipIconButton(
                        tooltipFa = if (isMuted) "وصل صدا" else "قطع صدا",
                        onClick = { isMuted = !isMuted }
                    ) {
                        Icon(
                            if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = "صدا",
                            tint = if (isMuted) Color(0xFFF87171) else Color(0xFF34D399)
                        )
                    }
                }
                val activeLabel = playingEntry?.scene?.headline?.take(20).orEmpty()
                Text(
                    "${"%.1f".format(playTimeSec)}s / ${"%.1f".format(timeline.totalDurationSec)}s" +
                        if (activeLabel.isNotBlank()) " • $activeLabel" else "",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
