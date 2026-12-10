package com.dadeyar.studio.timeline

import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.dadeyar.studio.motion.engine.ProjectSceneAssembler
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.MotionVoiceSource
import java.io.File
import java.util.UUID

enum class TimelineBlockKind {
    INTRO,
    SCENE_CLIP,
    CTA_PACKSHOT,
    BRAND_OUTRO
}

enum class TimelineTrackType {
    VIDEO_MAIN,
    VOICE_AUDIO,
    SUBTITLE_OVERLAY,
    BGM
}

data class TimelineClipBlock(
    val id: String,
    val kind: TimelineBlockKind,
    val sceneIndex: Int, // -1 for Intro/CTA/Outro
    val title: String,
    val subtitleBadge: String,
    val startSec: Float,
    val endSec: Float,
    val durationSec: Float,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 0f,
    val voiceStartOffsetSec: Float = 0f,
    val isReady: Boolean = true,
    val hasVoice: Boolean = false,
    val voiceBadge: String = "",
    val hasSubtitle: Boolean = false,
    val subtitlePreview: String = "",
    val hasOverlay: Boolean = false,
    val overlayBadge: String = "",
    val thumbnailPath: String = "",
    val accentColorHex: Long = 0xFF38BDF8L
)

data class TimelineSnapshot(
    val blocks: List<TimelineClipBlock>,
    val totalDurationSec: Float,
    val transitionStyle: SceneTransitionStyle,
    val bgmLabelFa: String,
    val hasBgm: Boolean,
    val bgmVolume: Float = 0.2f,
    val subtitlesEnabled: Boolean = true
)

/**
 * Pure-Kotlin layout, timing, trimming, playhead mapping, and non-destructive editing operations
 * shared across both Motion Graphics Studio and Commercial Ad Studio.
 */
object TimelineLayoutEngine {

    fun effectiveClipDurationSec(scene: SceneItem, measuredClipSec: Float? = null): Float {
        val rawDur = (measuredClipSec ?: scene.durationSec.toFloat()).coerceAtLeast(1.0f)
        val effStart = scene.trimStartSec.coerceIn(0f, (rawDur - 0.8f).coerceAtLeast(0f))
        val effEnd = if (scene.trimEndSec > effStart + 0.8f) {
            scene.trimEndSec.coerceAtMost(rawDur)
        } else {
            rawDur
        }
        return (effEnd - effStart).coerceAtLeast(0.8f)
    }

    fun fromMotionProject(
        project: MotionProject,
        brandOutro: BrandOutroConfig,
        existingAudioIds: Set<String> = emptySet(),
        audioDurationsSec: Map<String, Float> = emptyMap(),
        postAudioPadSec: Float = 0.30f
    ): TimelineSnapshot {
        val effectiveOutro = project.resolveBrandOutro(brandOutro)
        val assembled = ProjectSceneAssembler.assembleRenderScenes(project, effectiveOutro)
        val motionTl = MotionTimeline.build(assembled, audioDurationsSec, postAudioPadSec = postAudioPadSec)
        val mainSceneCount = project.scenes.size

        val blocks = motionTl.entries.mapIndexed { idx, entry ->
            val sc = entry.scene
            val kind = when {
                sc.id == ProjectSceneAssembler.CTA_SCENE_ID -> TimelineBlockKind.CTA_PACKSHOT
                sc.id == ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID -> TimelineBlockKind.BRAND_OUTRO
                idx < mainSceneCount -> TimelineBlockKind.SCENE_CLIP
                else -> TimelineBlockKind.SCENE_CLIP
            }
            val sceneIndex = if (kind == TimelineBlockKind.SCENE_CLIP && idx < mainSceneCount) idx else -1
            val blockDur = (entry.endSec - entry.startSec).coerceAtLeast(1.0f)
            val hasAudioFile = sc.id in existingAudioIds || !sc.audioFileName.isNullOrBlank()
            val hasSpeechText = sc.narrationText.isNotBlank()
            val voiceLabel = when {
                hasAudioFile -> "صوت آماده ✅"
                !hasSpeechText -> "بی‌صدا"
                project.voiceSource == MotionVoiceSource.ELEVENLABS_CLONE -> "آماده کلون صدا"
                project.voiceSource == MotionVoiceSource.EDGE_TTS_IRANIAN ||
                    project.voiceSource == MotionVoiceSource.GEMINI_AUDIO_TTS -> "نیازمند تولید صوت"
                else -> "ضبط/تولید نشده"
            }
            val subText = sc.captions.firstOrNull { it.isNotBlank() }
                ?: sc.narrationText.takeIf { it.isNotBlank() }.orEmpty()
            val hasOverlay = sc.mediaOverlay?.fileName?.isNotBlank() == true || !sc.rawVideoFileName.isNullOrBlank()
            val overlayText = when {
                sc.mediaOverlay?.isVideo == true -> "🎬 ویدئو"
                !sc.mediaOverlay?.fileName.isNullOrBlank() -> "🖼️ تصویر"
                !sc.rawVideoFileName.isNullOrBlank() -> "🎥 بک‌گراند"
                else -> ""
            }
            val accent = when (kind) {
                TimelineBlockKind.CTA_PACKSHOT -> 0xFFF59E0BL
                TimelineBlockKind.BRAND_OUTRO -> 0xFFA855F7L
                else -> 0xFF38BDF8L
            }
            TimelineClipBlock(
                id = sc.id,
                kind = kind,
                sceneIndex = sceneIndex,
                title = when (kind) {
                    TimelineBlockKind.CTA_PACKSHOT -> "فراخوان کامنت (CTA)"
                    TimelineBlockKind.BRAND_OUTRO -> "امضای برند (Outro)"
                    else -> sc.headline.ifBlank { sc.template.titleFa }
                },
                subtitleBadge = when (kind) {
                    TimelineBlockKind.CTA_PACKSHOT -> "کلمه: ${project.commentCta.keyword}"
                    TimelineBlockKind.BRAND_OUTRO -> effectiveOutro.brandTitle.ifBlank { "برند" }
                    else -> sc.template.titleFa
                },
                startSec = entry.startSec,
                endSec = entry.endSec,
                durationSec = blockDur,
                voiceStartOffsetSec = sc.voiceStartOffsetSec,
                isReady = true,
                hasVoice = hasAudioFile,
                voiceBadge = voiceLabel,
                hasSubtitle = project.showCaptions && subText.isNotBlank(),
                subtitlePreview = subText.take(28),
                hasOverlay = hasOverlay,
                overlayBadge = overlayText,
                accentColorHex = accent
            )
        }

        return TimelineSnapshot(
            blocks = blocks,
            totalDurationSec = motionTl.totalDurationSec.coerceAtLeast(1.0f),
            transitionStyle = project.transitionStyle,
            bgmLabelFa = project.customMusicRecipe?.titleFa ?: project.bgmStyle.titleFa,
            hasBgm = project.customMusicRecipe != null || project.bgmStyle != MotionBgmStyle.NONE,
            bgmVolume = project.bgmVolume,
            subtitlesEnabled = project.showCaptions
        )
    }

    fun fromCommercialProject(
        project: StudioProject,
        product: ProductAsset?,
        clipDurationsSec: Map<String, Float> = emptyMap(),
        existingFilePaths: Set<String>? = null,
        voiceDurationsSec: Map<String, Float> = emptyMap()
    ): TimelineSnapshot {
        fun fileExists(path: String): Boolean {
            if (path.isBlank()) return false
            if (existingFilePaths != null) return path in existingFilePaths
            return File(path).exists()
        }

        val blocks = mutableListOf<TimelineClipBlock>()
        var cursor = 0f

        val hasIntro = project.introEnabled && project.introTextFa.isNotBlank()
        if (hasIntro) {
            val dur = 2.5f
            blocks += TimelineClipBlock(
                id = "commercial_intro",
                kind = TimelineBlockKind.INTRO,
                sceneIndex = -1,
                title = "عنوان آغازین (Intro)",
                subtitleBadge = project.introTextFa.take(26),
                startSec = cursor,
                endSec = cursor + dur,
                durationSec = dur,
                isReady = true,
                hasVoice = false,
                voiceBadge = "بی‌صدا",
                hasSubtitle = true,
                subtitlePreview = project.introTextFa.take(24),
                accentColorHex = 0xFF818CF8L
            )
            cursor += dur
        }

        project.scenes.forEachIndexed { idx, scene ->
            val measured = clipDurationsSec[scene.id]
            val baseDur = effectiveClipDurationSec(scene, measured)
            val voiceDur = voiceDurationsSec[scene.id]?.takeIf { it > 0.25f } ?: 0f
            val voiceSpan = if (voiceDur > 0f) voiceDur + scene.voiceStartOffsetSec.coerceAtLeast(0f) else 0f
            val effDur = if (scene.audioChoice != SceneAudioChoice.FLOW_ORIGINAL && voiceSpan > 0f) {
                maxOf(baseDur, voiceSpan + 0.25f)
            } else {
                baseDur
            }
            val clipReady = fileExists(scene.renderedClipPath)
            val hasCloned = fileExists(scene.convertedVoiceWavPath)
            val hasCustom = fileExists(scene.narrationAudioPath)
            val hasVoice = when (scene.audioChoice) {
                SceneAudioChoice.FLOW_ORIGINAL -> clipReady
                SceneAudioChoice.CLONED_SYNCED -> hasCloned || clipReady
                SceneAudioChoice.CUSTOM_VOICEOVER -> hasCustom || clipReady
            }
            val voiceLabel = when {
                scene.audioChoice == SceneAudioChoice.CLONED_SYNCED && hasCloned -> "کلون همگام لب ✅"
                scene.audioChoice == SceneAudioChoice.CUSTOM_VOICEOVER && hasCustom -> "نریشن جداگانه ✅"
                clipReady -> "صدای اصلی Flow ✅"
                else -> "منتظر کلیپ/صوت"
            }
            val start = cursor
            val end = cursor + effDur
            blocks += TimelineClipBlock(
                id = scene.id,
                kind = TimelineBlockKind.SCENE_CLIP,
                sceneIndex = idx,
                title = scene.title.ifBlank { "سکانس ${idx + 1}" },
                subtitleBadge = if (clipReady) "کلیپ آماده ✅" else "نیازمند کلیپ Flow",
                startSec = start,
                endSec = end,
                durationSec = effDur,
                trimStartSec = scene.trimStartSec,
                trimEndSec = scene.trimEndSec,
                voiceStartOffsetSec = scene.voiceStartOffsetSec,
                isReady = clipReady,
                hasVoice = hasVoice,
                voiceBadge = voiceLabel,
                hasSubtitle = project.subtitlesEnabled && scene.dialogueFaDiacritized.isNotBlank(),
                subtitlePreview = scene.dialogueFaDiacritized.take(28),
                hasOverlay = scene.overlayProductOnClip,
                overlayBadge = if (scene.overlayProductOnClip) "🛍️ پک‌شات" else "",
                thumbnailPath = scene.renderedClipPath.takeIf { clipReady }.orEmpty(),
                accentColorHex = if (clipReady) 0xFF38BDF8L else 0xFF64748BL
            )
            cursor = end
        }

        val prodImgPath = product?.enhancedPhotoPath?.ifBlank { product.rawPhotoPaths.firstOrNull().orEmpty() }.orEmpty()
        val hasCta = project.resolveCtaEnabled(prodImgPath)
        if (hasCta) {
            val dur = 3.5f
            blocks += TimelineClipBlock(
                id = "commercial_cta",
                kind = TimelineBlockKind.CTA_PACKSHOT,
                sceneIndex = -1,
                title = "کارت محصول (Packshot CTA)",
                subtitleBadge = project.ctaKeywordOrPhone.ifBlank { "دعوت به اقدام" },
                startSec = cursor,
                endSec = cursor + dur,
                durationSec = dur,
                isReady = true,
                hasVoice = false,
                voiceBadge = "موسیقی متن",
                hasSubtitle = project.ctaMessageFa.isNotBlank(),
                subtitlePreview = project.ctaMessageFa.take(24),
                hasOverlay = prodImgPath.isNotBlank(),
                overlayBadge = if (prodImgPath.isNotBlank()) "📦 محصول" else "",
                thumbnailPath = prodImgPath,
                accentColorHex = 0xFFF59E0BL
            )
            cursor += dur
        }

        val hasOutro = project.resolveOutroEnabled()
        if (hasOutro) {
            val dur = 3.0f
            blocks += TimelineClipBlock(
                id = "commercial_outro",
                kind = TimelineBlockKind.BRAND_OUTRO,
                sceneIndex = -1,
                title = "امضای برند (Outro)",
                subtitleBadge = project.outroBrandName.ifBlank { project.outroBrandHandle },
                startSec = cursor,
                endSec = cursor + dur,
                durationSec = dur,
                isReady = true,
                hasVoice = false,
                voiceBadge = "پایان‌بندی",
                hasSubtitle = project.outroBrandHandle.isNotBlank(),
                subtitlePreview = project.outroBrandHandle,
                thumbnailPath = project.outroLogoPath,
                accentColorHex = 0xFFA855F7L
            )
            cursor += dur
        }

        return TimelineSnapshot(
            blocks = blocks,
            totalDurationSec = cursor.coerceAtLeast(1.0f),
            transitionStyle = project.transitionStyle,
            bgmLabelFa = project.customBgmRecipe?.titleFa ?: project.bgmStyle.titleFa,
            hasBgm = project.customBgmRecipe != null || project.bgmStyle != BgmStyle.NONE,
            bgmVolume = if (project.bgmStyle == BgmStyle.NONE && project.customBgmRecipe == null) 0f else 0.20f,
            subtitlesEnabled = project.subtitlesEnabled
        )
    }

    fun blockAtTime(snapshot: TimelineSnapshot, timeSec: Float): TimelineClipBlock? {
        if (snapshot.blocks.isEmpty()) return null
        val t = timeSec.coerceIn(0f, snapshot.totalDurationSec)
        return snapshot.blocks.firstOrNull { t >= it.startSec && t < it.endSec } ?: snapshot.blocks.last()
    }

    fun computeBlockWidthDp(
        durationSec: Float,
        zoomDpPerSec: Float,
        minWidthDp: Float = 92f
    ): Float = (durationSec * zoomDpPerSec).coerceAtLeast(minWidthDp)

    fun computeTotalTrackWidthDp(
        snapshot: TimelineSnapshot,
        zoomDpPerSec: Float,
        transitionPillWidthDp: Float = 30f,
        minBlockWidthDp: Float = 92f
    ): Float {
        if (snapshot.blocks.isEmpty()) return minBlockWidthDp
        val blocksSum = snapshot.blocks.sumOf { computeBlockWidthDp(it.durationSec, zoomDpPerSec, minBlockWidthDp).toDouble() }.toFloat()
        val gapsSum = ((snapshot.blocks.size - 1).coerceAtLeast(0)) * transitionPillWidthDp
        return blocksSum + gapsSum
    }

    fun computePlayheadOffsetDp(
        timeSec: Float,
        snapshot: TimelineSnapshot,
        zoomDpPerSec: Float,
        transitionPillWidthDp: Float = 30f,
        minBlockWidthDp: Float = 92f
    ): Float {
        if (snapshot.blocks.isEmpty()) return 0f
        val t = timeSec.coerceIn(0f, snapshot.totalDurationSec)
        var x = 0f
        for ((idx, block) in snapshot.blocks.withIndex()) {
            val w = computeBlockWidthDp(block.durationSec, zoomDpPerSec, minBlockWidthDp)
            if (t <= block.startSec) return x
            if (t < block.endSec) {
                val frac = ((t - block.startSec) / block.durationSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                return x + (frac * w)
            }
            x += w
            if (idx < snapshot.blocks.lastIndex) {
                x += transitionPillWidthDp
            }
        }
        return x
    }

    fun timeAtOffsetDp(
        offsetDp: Float,
        snapshot: TimelineSnapshot,
        zoomDpPerSec: Float,
        transitionPillWidthDp: Float = 30f,
        minBlockWidthDp: Float = 92f
    ): Float {
        if (snapshot.blocks.isEmpty()) return 0f
        val targetX = offsetDp.coerceAtLeast(0f)
        var x = 0f
        for ((idx, block) in snapshot.blocks.withIndex()) {
            val w = computeBlockWidthDp(block.durationSec, zoomDpPerSec, minBlockWidthDp)
            if (targetX <= x + w) {
                val frac = ((targetX - x) / w.coerceAtLeast(1f)).coerceIn(0f, 1f)
                return (block.startSec + frac * block.durationSec).coerceIn(0f, snapshot.totalDurationSec)
            }
            x += w
            if (idx < snapshot.blocks.lastIndex) {
                if (targetX <= x + transitionPillWidthDp) return block.endSec
                x += transitionPillWidthDp
            }
        }
        return snapshot.totalDurationSec
    }

    fun <T> reorderList(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return items
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun splitMotionScene(scenes: List<MotionSceneItem>, index: Int): List<MotionSceneItem> {
        if (index !in scenes.indices) return scenes
        val target = scenes[index]
        val halfDur = (target.durationSec / 2f).coerceAtLeast(2.0f)
        val (part1Narration, part2Narration) = splitTextNaturally(target.narrationText)
        val halfCap = (target.captions.size / 2).coerceAtLeast(1)
        val cap1 = target.captions.take(halfCap)
        val cap2 = target.captions.drop(halfCap).ifEmpty { cap1 }

        val first = target.copy(
            durationSec = halfDur,
            narrationText = part1Narration,
            captions = cap1
        )
        val second = target.copy(
            id = UUID.randomUUID().toString(),
            headline = if (target.headline.isNotBlank()) "${target.headline} (ادامه)" else target.headline,
            durationSec = halfDur,
            narrationText = part2Narration,
            captions = cap2,
            audioFileName = null
        )
        val mutable = scenes.toMutableList()
        mutable[index] = first
        mutable.add(index + 1, second)
        return mutable.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
    }

    fun duplicateMotionScene(scenes: List<MotionSceneItem>, index: Int): List<MotionSceneItem> {
        if (index !in scenes.indices) return scenes
        val copy = scenes[index].copy(
            id = UUID.randomUUID().toString(),
            headline = if (scenes[index].headline.isNotBlank()) "${scenes[index].headline} (کپی)" else "",
            audioFileName = null
        )
        val mutable = scenes.toMutableList()
        mutable.add(index + 1, copy)
        return mutable.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
    }

    fun duplicateCommercialScene(scenes: List<SceneItem>, index: Int): List<SceneItem> {
        if (index !in scenes.indices) return scenes
        val copy = scenes[index].copy(
            id = UUID.randomUUID().toString(),
            title = "${scenes[index].title} (کپی)"
        )
        val mutable = scenes.toMutableList()
        mutable.add(index + 1, copy)
        return mutable.mapIndexed { idx, s -> s.copy(orderIndex = idx) }
    }

    private fun splitTextNaturally(text: String): Pair<String, String> {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return "" to ""
        val words = trimmed.split(Regex("""\s+"""))
        if (words.size < 4) return trimmed to trimmed
        val mid = words.size / 2
        return words.take(mid).joinToString(" ") to words.drop(mid).joinToString(" ")
    }
}
