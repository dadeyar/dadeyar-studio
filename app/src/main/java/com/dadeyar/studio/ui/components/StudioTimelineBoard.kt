package com.dadeyar.studio.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.timeline.TimelineBlockKind
import com.dadeyar.studio.timeline.TimelineClipBlock
import com.dadeyar.studio.timeline.TimelineLayoutEngine
import com.dadeyar.studio.timeline.TimelineSnapshot
import kotlin.math.roundToInt

private const val TRANSITION_PILL_WIDTH_DP = 30f
private const val MIN_BLOCK_WIDTH_DP = 96f

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun StudioTimelineBoard(
    snapshot: TimelineSnapshot,
    selectedBlockId: String?,
    playTimeSec: Float,
    isPlaying: Boolean,
    sceneCount: Int,
    canSplitSelected: Boolean,
    canDeleteSelected: Boolean,
    timelineKey: String = "",
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    blockThumbnails: Map<String, Bitmap> = emptyMap(),
    onSelectBlock: (TimelineClipBlock) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onAddScene: () -> Unit,
    onMoveSelectedBackward: () -> Unit,
    onMoveSelectedForward: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onSplitSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onTransitionChanged: (SceneTransitionStyle) -> Unit,
    onClickBgmTrack: () -> Unit,
    onLongPressBlock: (TimelineClipBlock, com.dadeyar.studio.timeline.TimelineTrackType) -> Unit = { _, _ -> },
    onLongPressBgm: () -> Unit = onClickBgmTrack,
    onResizeBlockDuration: (TimelineClipBlock, Float) -> Unit = { _, _ -> },
    onReorderScene: (fromSceneIdx: Int, toSceneIdx: Int) -> Unit = { _, _ -> },
    onShiftVoiceOffset: (TimelineClipBlock, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var zoomDpPerSec by remember(timelineKey) { mutableFloatStateOf(24f) }
    var multiTrackMode by remember(timelineKey) { mutableStateOf(true) }
    var showTransitionDialog by remember { mutableStateOf(false) }

    val selectedBlock = snapshot.blocks.firstOrNull { it.id == selectedBlockId }
        ?: snapshot.blocks.firstOrNull()
    val selSceneIdx = selectedBlock?.sceneIndex ?: -1
    val isSceneSelected = selectedBlock?.kind == TimelineBlockKind.SCENE_CLIP && selSceneIdx >= 0

    val horizontalScroll = remember(timelineKey) { androidx.compose.foundation.ScrollState(0) }
    val scrollScope = androidx.compose.runtime.rememberCoroutineScope()
    var viewportWidthPx by remember(timelineKey) { androidx.compose.runtime.mutableIntStateOf(0) }
    var scrollbarTrackWidthPx by remember(timelineKey) { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(timelineKey) {
        horizontalScroll.scrollTo(0)
    }
    val density = LocalDensity.current

    val totalTrackWidthDp = remember(snapshot, zoomDpPerSec) {
        TimelineLayoutEngine.computeTotalTrackWidthDp(
            snapshot = snapshot,
            zoomDpPerSec = zoomDpPerSec,
            transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
            minBlockWidthDp = MIN_BLOCK_WIDTH_DP
        )
    }
    val playheadOffsetDp = TimelineLayoutEngine.computePlayheadOffsetDp(
        timeSec = playTimeSec,
        snapshot = snapshot,
        zoomDpPerSec = zoomDpPerSec,
        transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
        minBlockWidthDp = MIN_BLOCK_WIDTH_DP
    )

    val imageBitmapCache = remember(blockThumbnails) {
        blockThumbnails.mapValues { (_, bmp) -> bmp.asImageBitmap() }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0A1220),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Top Transport & Zoom & Mode Bar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioTooltip(if (isPlaying) "توقف پخش پیش‌نمایش (تصویر، صدا و موزیک)" else "شروع پخش پیش‌نمایش هم‌زمان با صدا و موسیقی") {
                        FilledTonalButton(onClick = onTogglePlay) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "پخش/توقف",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlaying) "توقف" else "پخش")
                        }
                    }
                    StudioTooltipIconButton(
                        tooltipFa = "بازگشت Playhead به ابتدای تایم‌لاین (ثانیه صفر)",
                        onClick = { onSeek(0f) }
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = "ابتدا")
                    }
                    if (onToggleMute != null) {
                        StudioTooltipIconButton(
                            tooltipFa = if (isMuted) "وصل صدای پیش‌نمایش (گوینده + موسیقی)" else "قطع صدای پیش‌نمایش",
                            onClick = onToggleMute
                        ) {
                            Icon(
                                if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = "صدا",
                                tint = if (isMuted) Color(0xFFF87171) else Color(0xFF34D399)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF111C30)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatSec(playTimeSec)} / ${formatSec(snapshot.totalDurationSec)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudioTooltipIconButton(
                        tooltipFa = "کوچک‌نمایی تایم‌لاین برای دیدن کل پروژه",
                        onClick = { zoomDpPerSec = (zoomDpPerSec - 6f).coerceIn(12f, 56f) }
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "کوچک‌نمایی")
                    }
                    Text("${zoomDpPerSec.toInt()}x", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                    StudioTooltipIconButton(
                        tooltipFa = "بزرگ‌نمایی تایم‌لاین برای برش و تنظیم دقیق‌تر",
                        onClick = { zoomDpPerSec = (zoomDpPerSec + 6f).coerceIn(12f, 56f) }
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "بزرگ‌نمایی")
                    }
                    Spacer(Modifier.width(4.dp))
                    StudioTooltip("نمایش فشرده فقط ردیف اصلی سکانس‌ها") {
                        FilterChip(
                            selected = !multiTrackMode,
                            onClick = { multiTrackMode = false },
                            label = { Text("نمای ساده") }
                        )
                    }
                    StudioTooltip("نمایش هم‌تراز هر ۴ لایه: ویدئو، صدا، زیرنویس و موسیقی") {
                        FilterChip(
                            selected = multiTrackMode,
                            onClick = { multiTrackMode = true },
                            leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text("چندلایه") }
                        )
                    }
                    HelpInfoButton(HelpTopic.TIMELINE_BEGINNER)
                }
            }

            // 2. Main Interactive Timeline Canvas (Fixed LTR time axis + fixed left track labels)
            Row(modifier = Modifier.fillMaxWidth()) {
                if (multiTrackMode) {
                    Column(
                        modifier = Modifier.width(64.dp).padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.height(26.dp), contentAlignment = Alignment.CenterStart) {
                            Text("زمان", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                        }
                        TrackHeaderPill(emoji = "🎬", label = "ویدیو", heightDp = 76, color = Color(0xFF38BDF8))
                        TrackHeaderPill(emoji = "🎙️", label = "صدا", heightDp = 36, color = Color(0xFF10B981))
                        TrackHeaderPill(emoji = "💬", label = "متن", heightDp = 34, color = Color(0xFFFBBF24))
                        TrackHeaderPill(emoji = "🎵", label = "موزیک", heightDp = 32, color = Color(0xFFF43F5E))
                    }
                }

                // LTR Time Axis container so timeline flows naturally Left -> Right like Premiere/CapCut/InShot
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF060B14))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                            .onSizeChanged { viewportWidthPx = it.width }
                            .horizontalScroll(horizontalScroll)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        val contentWidthDp = (totalTrackWidthDp + 96f).dp
                        val trackHeightSum = if (multiTrackMode) 26 + 76 + 36 + 34 + 32 + 24 else 26 + 76 + 6

                        Box(modifier = Modifier.width(contentWidthDp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // A. Interactive Time Ruler
                                Box(
                                    modifier = Modifier
                                        .width(totalTrackWidthDp.dp)
                                        .height(26.dp)
                                        .pointerInput(snapshot, zoomDpPerSec) {
                                            detectTapGestures { offset ->
                                                val dpVal = with(density) { offset.x.toDp().value }
                                                onSeek(
                                                    TimelineLayoutEngine.timeAtOffsetDp(
                                                        offsetDp = dpVal,
                                                        snapshot = snapshot,
                                                        zoomDpPerSec = zoomDpPerSec,
                                                        transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
                                                        minBlockWidthDp = MIN_BLOCK_WIDTH_DP
                                                    )
                                                )
                                            }
                                        }
                                        .pointerInput(snapshot, zoomDpPerSec) {
                                            detectHorizontalDragGestures { change, _ ->
                                                change.consume()
                                                val dpVal = with(density) { change.position.x.toDp().value }
                                                onSeek(
                                                    TimelineLayoutEngine.timeAtOffsetDp(
                                                        offsetDp = dpVal,
                                                        snapshot = snapshot,
                                                        zoomDpPerSec = zoomDpPerSec,
                                                        transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
                                                        minBlockWidthDp = MIN_BLOCK_WIDTH_DP
                                                    )
                                                )
                                            }
                                        }
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stepSec = if (zoomDpPerSec >= 30f) 1 else 2
                                        val total = snapshot.totalDurationSec
                                        var sec = 0f
                                        while (sec <= total + 0.1f) {
                                            val offDp = TimelineLayoutEngine.computePlayheadOffsetDp(
                                                timeSec = sec,
                                                snapshot = snapshot,
                                                zoomDpPerSec = zoomDpPerSec,
                                                transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
                                                minBlockWidthDp = MIN_BLOCK_WIDTH_DP
                                            )
                                            val xPx = offDp.dp.toPx()
                                            drawLine(
                                                color = Color(0xFF475569),
                                                start = Offset(xPx, size.height - 10.dp.toPx()),
                                                end = Offset(xPx, size.height),
                                                strokeWidth = 1.5f
                                            )
                                            sec += stepSec
                                        }
                                        drawLine(
                                            color = Color(0xFF1E293B),
                                            start = Offset(0f, size.height - 1f),
                                            end = Offset(size.width, size.height - 1f),
                                            strokeWidth = 1.5f
                                        )
                                    }
                                    // Crisp numeric labels along ruler
                                    val stepSec = if (zoomDpPerSec >= 30f) 2 else 4
                                    var s = 0
                                    while (s <= snapshot.totalDurationSec.toInt()) {
                                        val offDp = TimelineLayoutEngine.computePlayheadOffsetDp(
                                            timeSec = s.toFloat(),
                                            snapshot = snapshot,
                                            zoomDpPerSec = zoomDpPerSec,
                                            transitionPillWidthDp = TRANSITION_PILL_WIDTH_DP,
                                            minBlockWidthDp = MIN_BLOCK_WIDTH_DP
                                        )
                                        Text(
                                            text = "${s}s",
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8),
                                            modifier = Modifier.offset(x = (offDp + 2f).dp, y = 2.dp)
                                        )
                                        s += stepSec
                                    }
                                }

                                // B. Track 1: Main Magnetic Video / Scene Clips + Transition Pills + Add Button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(76.dp)
                                ) {
                                    snapshot.blocks.forEachIndexed { idx, block ->
                                        val wDp = TimelineLayoutEngine.computeBlockWidthDp(
                                            durationSec = block.durationSec,
                                            zoomDpPerSec = zoomDpPerSec,
                                            minWidthDp = MIN_BLOCK_WIDTH_DP
                                        )
                                        val isSelected = block.id == selectedBlock?.id
                                        TimelineMainClipCard(
                                            block = block,
                                            widthDp = wDp,
                                            zoomDpPerSec = zoomDpPerSec,
                                            sceneCount = sceneCount,
                                            isSelected = isSelected,
                                            thumbnail = imageBitmapCache[block.id],
                                            onClick = {
                                                onSelectBlock(block)
                                                onSeek(block.startSec + 0.05f)
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSelectBlock(block)
                                                onLongPressBlock(block, com.dadeyar.studio.timeline.TimelineTrackType.VIDEO_MAIN)
                                            },
                                            onResizeDurationDelta = { deltaSec ->
                                                onResizeBlockDuration(block, deltaSec)
                                            },
                                            onDragMoveStep = { dir ->
                                                if (block.sceneIndex >= 0) {
                                                    val target = (block.sceneIndex + dir).coerceIn(0, (sceneCount - 1).coerceAtLeast(0))
                                                    if (target != block.sceneIndex) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onReorderScene(block.sceneIndex, target)
                                                    }
                                                }
                                            }
                                        )
                                        if (idx < snapshot.blocks.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .width(TRANSITION_PILL_WIDTH_DP.dp)
                                                    .height(76.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                StudioTooltip("تغییر افکت سینمایی بین سکانس‌ها") {
                                                    Surface(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .clickable { showTransitionDialog = true },
                                                        shape = CircleShape,
                                                        color = Color(0xFF1E293B),
                                                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f))
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                Icons.Rounded.SwapHoriz,
                                                                contentDescription = "تغییر افکت بین سکانس",
                                                                tint = Color(0xFF38BDF8),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(8.dp))
                                    StudioTooltip("افزودن یک شات یا سکانس جدید به انتهای تایم‌لاین") {
                                        Surface(
                                            modifier = Modifier
                                                .width(78.dp)
                                                .height(64.dp)
                                                .clickable(onClick = onAddScene),
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF0F2740),
                                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f))
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF38BDF8))
                                                    Text("سکانس", fontSize = 11.sp, color = Color(0xFF38BDF8))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (multiTrackMode) {
                                    // C. Track 2: Voice / Lip-Sync Track
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        snapshot.blocks.forEachIndexed { idx, block ->
                                            val wDp = TimelineLayoutEngine.computeBlockWidthDp(
                                                block.durationSec,
                                                zoomDpPerSec,
                                                MIN_BLOCK_WIDTH_DP
                                            )
                                            VoiceTrackCell(
                                                block = block,
                                                widthDp = wDp,
                                                zoomDpPerSec = zoomDpPerSec,
                                                isSelected = block.id == selectedBlock?.id,
                                                onClick = { onSelectBlock(block) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectBlock(block)
                                                    onLongPressBlock(block, com.dadeyar.studio.timeline.TimelineTrackType.VOICE_AUDIO)
                                                },
                                                onShiftOffsetDelta = { deltaSec ->
                                                    onShiftVoiceOffset(block, deltaSec)
                                                }
                                            )
                                            if (idx < snapshot.blocks.lastIndex) {
                                                Spacer(Modifier.width(TRANSITION_PILL_WIDTH_DP.dp))
                                            }
                                        }
                                    }

                                    // D. Track 3: Subtitle & Media Overlay Track
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        snapshot.blocks.forEachIndexed { idx, block ->
                                            val wDp = TimelineLayoutEngine.computeBlockWidthDp(
                                                block.durationSec,
                                                zoomDpPerSec,
                                                MIN_BLOCK_WIDTH_DP
                                            )
                                            SubtitleOverlayTrackCell(
                                                block = block,
                                                widthDp = wDp,
                                                isSelected = block.id == selectedBlock?.id,
                                                onClick = { onSelectBlock(block) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectBlock(block)
                                                    onLongPressBlock(block, com.dadeyar.studio.timeline.TimelineTrackType.SUBTITLE_OVERLAY)
                                                }
                                            )
                                            if (idx < snapshot.blocks.lastIndex) {
                                                Spacer(Modifier.width(TRANSITION_PILL_WIDTH_DP.dp))
                                            }
                                        }
                                    }

                                    // E. Track 4: Continuous BGM + Auto-Ducking Track
                                    Surface(
                                        modifier = Modifier
                                            .width(totalTrackWidthDp.dp)
                                            .height(32.dp)
                                            .combinedClickable(
                                                onClick = onClickBgmTrack,
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onLongPressBgm()
                                                }
                                            ),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (snapshot.hasBgm) Color(0xFF3B1228) else Color(0xFF151C2C),
                                        border = BorderStroke(
                                            1.dp,
                                            if (snapshot.hasBgm) Color(0xFFF43F5E).copy(alpha = 0.7f) else Color(0xFF334155)
                                        )
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.MusicNote,
                                                    contentDescription = null,
                                                    tint = if (snapshot.hasBgm) Color(0xFFF43F5E) else Color(0xFF64748B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (snapshot.hasBgm) {
                                                        "موسیقی متن: ${snapshot.bgmLabelFa} • کاهش خودکار هنگام صحبت (Auto-Ducking)"
                                                    } else {
                                                        "بدون موسیقی پس‌زمینه (برای انتخاب موسیقی ضربه بزنید)"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = if (snapshot.hasBgm) Color(0xFFFDA4AF) else Color(0xFF94A3B8),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // F. Live Cyan Vertical Playhead Across All Tracks
                            val playheadPx = with(density) { playheadOffsetDp.dp.roundToPx() }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .offset { IntOffset(playheadPx - 6, 0) }
                                    .width(12.dp)
                                    .height(trackHeightSum.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22D3EE))
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight()
                                        .background(Color(0xFF22D3EE))
                                )
                            }
                        }
                    }
                }
            }

            // 2b. Interactive Horizontal Timeline Scrollbar (Thumb draggable + tap-to-scroll synced with horizontalScroll)
            if (horizontalScroll.maxValue > 0) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val maxScroll = horizontalScroll.maxValue.coerceAtLeast(1)
                    val totalSpanPx = (viewportWidthPx + maxScroll).coerceAtLeast(1)
                    val visibleFraction = (viewportWidthPx.toFloat() / totalSpanPx.toFloat()).coerceIn(0.14f, 0.85f)
                    val scrollFraction = (horizontalScroll.value.toFloat() / maxScroll.toFloat()).coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (multiTrackMode) {
                            Spacer(modifier = Modifier.width(64.dp))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0D1729))
                                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                .onSizeChanged { scrollbarTrackWidthPx = it.width }
                                .pointerInput(maxScroll, visibleFraction, scrollbarTrackWidthPx) {
                                    detectTapGestures { offset ->
                                        val trackW = scrollbarTrackWidthPx.toFloat().coerceAtLeast(1f)
                                        val thumbW = (trackW * visibleFraction).coerceAtLeast(36f)
                                        val usableW = (trackW - thumbW).coerceAtLeast(1f)
                                        val frac = ((offset.x - thumbW / 2f) / usableW).coerceIn(0f, 1f)
                                        val target = (frac * maxScroll).roundToInt()
                                        scrollScope.launch { horizontalScroll.scrollTo(target) }
                                    }
                                }
                                .pointerInput(maxScroll, visibleFraction, scrollbarTrackWidthPx) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        val trackW = scrollbarTrackWidthPx.toFloat().coerceAtLeast(1f)
                                        val thumbW = (trackW * visibleFraction).coerceAtLeast(36f)
                                        val usableW = (trackW - thumbW).coerceAtLeast(1f)
                                        val frac = ((change.position.x - thumbW / 2f) / usableW).coerceIn(0f, 1f)
                                        val target = (frac * maxScroll).roundToInt()
                                        scrollScope.launch { horizontalScroll.scrollTo(target) }
                                    }
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val trackW = scrollbarTrackWidthPx.toFloat().coerceAtLeast(1f)
                            val thumbW = (trackW * visibleFraction).coerceAtLeast(with(density) { 36.dp.toPx() }).coerceAtMost(trackW)
                            val maxOffset = (trackW - thumbW).coerceAtLeast(0f)
                            val thumbX = (maxOffset * scrollFraction).roundToInt()
                            val thumbWidthDp = with(density) { thumbW.toDp() }
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(thumbX, 0) }
                                    .width(thumbWidthDp)
                                    .height(12.dp)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF38BDF8).copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }

            // 3. InShot-Style Contextual Bottom Toolbar
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioTooltip("انتقال سکانس انتخاب‌شده یک مرحله به جلوتر") {
                    OutlinedButton(
                        enabled = isSceneSelected && selSceneIdx > 0,
                        onClick = onMoveSelectedBackward
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("جلوتر")
                    }
                }

                StudioTooltip("انتقال سکانس انتخاب‌شده یک مرحله به عقب‌تر") {
                    OutlinedButton(
                        enabled = isSceneSelected && selSceneIdx in 0 until (sceneCount - 1),
                        onClick = onMoveSelectedForward
                    ) {
                        Text("عقب‌تر")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                StudioTooltip("تقسیم سکانس انتخاب‌شده به دو بخش مجزا با حفظ زمان‌بندی") {
                    OutlinedButton(
                        enabled = isSceneSelected && canSplitSelected,
                        onClick = onSplitSelected
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تقسیم سکانس")
                    }
                }

                StudioTooltip("ساخت یک کپی دقیق از سکانس انتخاب‌شده در ادامه آن") {
                    OutlinedButton(
                        enabled = isSceneSelected,
                        onClick = onDuplicateSelected
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تکثیر")
                    }
                }

                StudioTooltip("انتخاب افکت سینمایی تغییر صحنه بین کلیپ‌ها") {
                    OutlinedButton(onClick = { showTransitionDialog = true }) {
                        Icon(Icons.Rounded.AutoAwesomeMotion, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ترنزیشن: ${snapshot.transitionStyle.titleFa}")
                    }
                }

                StudioTooltip("حذف سکانس انتخاب‌شده از تایم‌لاین") {
                    OutlinedButton(
                        enabled = isSceneSelected && canDeleteSelected,
                        onClick = onDeleteSelected
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("حذف سکانس", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Text(
                "💡 نگه داشتن انگشت (تپ طولانی) روی هر قطعه ویدئو، صدا، زیرنویس یا موزیک = ورود مستقیم به ویزارد تنظیمات همان بخش • کشیدن دستگیره‌های کناری قطعه انتخابی = جابه‌جایی (Move) و تغییر مدت (Resize)",
                fontSize = 10.sp,
                color = Color(0xFF94A3B8)
            )
        }
    }

    if (showTransitionDialog) {
        TransitionPickerDialog(
            currentStyle = snapshot.transitionStyle,
            onSelect = {
                onTransitionChanged(it)
                showTransitionDialog = false
            },
            onDismiss = { showTransitionDialog = false }
        )
    }
}

@Composable
private fun TrackHeaderPill(emoji: String, label: String, heightDp: Int, color: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(heightDp.dp),
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        if (heightDp <= 42) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 11.sp)
                Spacer(Modifier.width(3.dp))
                Text(label, fontSize = 10.sp, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(emoji, fontSize = 12.sp)
                Text(label, fontSize = 10.sp, color = color, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineMainClipCard(
    block: TimelineClipBlock,
    widthDp: Float,
    zoomDpPerSec: Float,
    sceneCount: Int,
    isSelected: Boolean,
    thumbnail: ImageBitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onResizeDurationDelta: (Float) -> Unit,
    onDragMoveStep: (Int) -> Unit
) {
    val accent = Color(block.accentColorHex)
    val density = LocalDensity.current
    val pxPerSec = with(density) { zoomDpPerSec.dp.toPx() }.coerceAtLeast(10f)
    val moveThresholdPx = with(density) { 44.dp.toPx() }
    Surface(
        modifier = Modifier
            .width(widthDp.dp)
            .height(74.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) Color(0xFF152945) else Color(0xFF10192A),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) Color(0xFF22D3EE) else accent.copy(alpha = 0.45f)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = block.title,
                    contentScale = ContentScale.Crop,
                    alpha = 0.25f,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = if (isSelected && block.sceneIndex >= 0) 20.dp else 8.dp,
                            end = if (isSelected && block.sceneIndex >= 0 && sceneCount > 1) 20.dp else 10.dp,
                            top = 6.dp,
                            bottom = 6.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = block.subtitleBadge,
                        fontSize = 10.sp,
                        color = if (block.isReady) Color(0xFFCBD5E1) else Color(0xFFFBBF24),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${"%.1f".format(block.durationSec)}s",
                            fontSize = 10.sp,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        if (block.trimStartSec > 0.05f || block.trimEndSec > 0.05f) {
                            Text("✂️ برش", fontSize = 9.sp, color = Color(0xFF34D399))
                        }
                    }
                }
            }
            if (isSelected && block.sceneIndex >= 0 && sceneCount > 1) {
                // Left drag grip: horizontal Move / Reorder scene
                var moveAccumPx by remember(block.id) { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(18.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF0E7490).copy(alpha = 0.85f))
                        .pointerInput(block.id, block.sceneIndex) {
                            detectHorizontalDragGestures(
                                onDragEnd = { moveAccumPx = 0f },
                                onDragCancel = { moveAccumPx = 0f }
                            ) { change, dragAmount ->
                                change.consume()
                                moveAccumPx += dragAmount
                                if (moveAccumPx >= moveThresholdPx) {
                                    onDragMoveStep(1)
                                    moveAccumPx = 0f
                                } else if (moveAccumPx <= -moveThresholdPx) {
                                    onDragMoveStep(-1)
                                    moveAccumPx = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✥", fontSize = 11.sp, color = Color.White)
                }
            }
            if (isSelected && block.sceneIndex >= 0) {
                // Right drag grip: live duration / trim Resize handle
                var resizeAccumPx by remember(block.id) { mutableFloatStateOf(0f) }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(18.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF22D3EE).copy(alpha = 0.88f))
                        .pointerInput(block.id, pxPerSec) {
                            detectHorizontalDragGestures(
                                onDragEnd = { resizeAccumPx = 0f },
                                onDragCancel = { resizeAccumPx = 0f }
                            ) { change, dragAmount ->
                                change.consume()
                                resizeAccumPx += dragAmount
                                val deltaSec = resizeAccumPx / pxPerSec
                                if (kotlin.math.abs(deltaSec) >= 0.1f) {
                                    onResizeDurationDelta(deltaSec)
                                    resizeAccumPx = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↔", fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VoiceTrackCell(
    block: TimelineClipBlock,
    widthDp: Float,
    zoomDpPerSec: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShiftOffsetDelta: (Float) -> Unit
) {
    val active = block.hasVoice
    val density = LocalDensity.current
    val pxPerSec = with(density) { zoomDpPerSec.dp.toPx() }.coerceAtLeast(10f)
    var voiceDragPx by remember(block.id) { mutableFloatStateOf(0f) }
    val borderCol = when {
        isSelected -> Color(0xFF22D3EE)
        active -> Color(0xFF10B981).copy(alpha = 0.7f)
        else -> Color(0xFF334155)
    }
    Surface(
        modifier = Modifier
            .width(widthDp.dp)
            .height(34.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(
                if (isSelected && block.sceneIndex >= 0) {
                    Modifier.pointerInput(block.id, pxPerSec) {
                        detectHorizontalDragGestures(
                            onDragEnd = { voiceDragPx = 0f },
                            onDragCancel = { voiceDragPx = 0f }
                        ) { change, dragAmount ->
                            change.consume()
                            voiceDragPx += dragAmount
                            val deltaSec = voiceDragPx / pxPerSec
                            if (kotlin.math.abs(deltaSec) >= 0.05f) {
                                onShiftOffsetDelta(deltaSec)
                                voiceDragPx = 0f
                            }
                        }
                    }
                } else Modifier
            ),
        shape = RoundedCornerShape(8.dp),
        color = if (active) Color(0xFF0A2E25) else Color(0xFF0F172A),
        border = BorderStroke(1.dp, borderCol)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (active) {
                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    val bars = (widthDp / 6f).toInt().coerceIn(6, 36)
                    val step = size.width / bars
                    for (i in 0 until bars) {
                        val hFrac = 0.25f + 0.65f * ((i * 37 % 10) / 10f)
                        val barH = size.height * hFrac
                        val x = i * step + step * 0.25f
                        drawLine(
                            color = Color(0xFF34D399).copy(alpha = 0.35f),
                            start = Offset(x, size.height / 2f - barH / 2f),
                            end = Offset(x, size.height / 2f + barH / 2f),
                            strokeWidth = 2f
                        )
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = block.voiceBadge.ifBlank { "بی‌صدا" },
                        fontSize = 10.sp,
                        color = if (active) Color(0xFF6EE7B7) else Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (kotlin.math.abs(block.voiceStartOffsetSec) >= 0.03f) {
                        val sign = if (block.voiceStartOffsetSec > 0f) "+" else ""
                        Text(
                            text = "${sign}${"%.2f".format(block.voiceStartOffsetSec)}s",
                            fontSize = 9.sp,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubtitleOverlayTrackCell(
    block: TimelineClipBlock,
    widthDp: Float,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val active = block.hasSubtitle || block.hasOverlay
    Surface(
        modifier = Modifier
            .width(widthDp.dp)
            .height(32.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(8.dp),
        color = when {
            block.hasOverlay -> Color(0xFF281742)
            block.hasSubtitle -> Color(0xFF2C220D)
            else -> Color(0xFF0F172A)
        },
        border = BorderStroke(
            1.dp,
            when {
                isSelected -> Color(0xFF22D3EE)
                block.hasOverlay -> Color(0xFFA855F7).copy(alpha = 0.65f)
                block.hasSubtitle -> Color(0xFFFBBF24).copy(alpha = 0.55f)
                else -> Color(0xFF334155)
            }
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (block.hasOverlay) {
                    Text(
                        text = block.overlayBadge,
                        fontSize = 9.sp,
                        color = Color(0xFFD8B4FE),
                        maxLines = 1
                    )
                }
                Text(
                    text = if (block.hasSubtitle) block.subtitlePreview else if (!active) "بدون زیرنویس" else "",
                    fontSize = 10.sp,
                    color = if (block.hasSubtitle) Color(0xFFFDE68A) else Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TransitionPickerDialog(
    currentStyle: SceneTransitionStyle,
    onSelect: (SceneTransitionStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب افکت سینمایی تغییر سکانس") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SceneTransitionStyle.entries.forEach { st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(st) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RadioButton(selected = currentStyle == st, onClick = { onSelect(st) })
                        Column {
                            Text(st.titleFa, style = MaterialTheme.typography.titleSmall)
                            Text(
                                st.descFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

private fun formatSec(sec: Float): String {
    val safe = sec.coerceAtLeast(0f)
    val mins = (safe / 60f).toInt()
    val rem = safe - mins * 60f
    return "%02d:%04.1f".format(mins, rem)
}
