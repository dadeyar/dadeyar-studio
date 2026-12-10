package com.dadeyar.studio.engine

import android.content.Context
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.data.ProductAsset
import com.dadeyar.studio.data.SceneAudioChoice
import com.dadeyar.studio.data.SceneItem
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.data.StudioProject
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure JVM audio stitcher + Auto-Ducked BGM mixer for multi-scene commercial ads.
 */
object CommercialAudioAssembler {

    const val SAMPLE_RATE = 44100

    fun assembleCommercialMasterWav(
        segmentClips: List<Pair<Float, ShortArray?>>, // (durationSec, optional mono 44.1kHz speech)
        bgmStyle: BgmStyle,
        outWavFile: File,
        customMusicRecipe: com.dadeyar.studio.motion.model.CustomMusicRecipe? = null,
        segmentVoiceOffsetsSec: List<Float> = emptyList(),
        audioSceneLeadOffsetSec: Float = 0.0f
    ): Float {
        val totalSec = segmentClips.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
        val totalSamples = (totalSec * SAMPLE_RATE).roundToInt().coerceAtLeast(SAMPLE_RATE)
        val speechMix = FloatArray(totalSamples)
        val speechActive = BooleanArray(totalSamples)

        var cursor = 0
        for ((idx, pair) in segmentClips.withIndex()) {
            val (durSec, monoOpt) = pair
            val segLen = (durSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
            if (monoOpt != null && monoOpt.isNotEmpty()) {
                val shiftSamples = ((segmentVoiceOffsetsSec.getOrElse(idx) { 0f } + audioSceneLeadOffsetSec) * SAMPLE_RATE).roundToInt()
                val placeStart = (cursor + shiftSamples).coerceIn(0, totalSamples - 1)
                val maxAvailable = min(segLen, totalSamples - placeStart)
                val copyLen = min(maxAvailable, monoOpt.size)
                val ramp = min(1543, copyLen / 6) // ~35ms smooth fade-in/fade-out edge ramp
                for (i in 0 until copyLen) {
                    val env = when {
                        ramp > 0 && i < ramp -> i.toFloat() / ramp.toFloat()
                        ramp > 0 && i >= copyLen - ramp -> (copyLen - 1 - i).toFloat().coerceAtLeast(0f) / ramp.toFloat()
                        else -> 1f
                    }
                    speechMix[placeStart + i] += monoOpt[i].toFloat() * env
                    speechActive[placeStart + i] = true
                }
            }
            cursor += segLen
        }

        val bgmSamples = when {
            customMusicRecipe != null -> ParametricMusicEngine.generateMono44100(customMusicRecipe, totalSec)
            bgmStyle != BgmStyle.NONE -> BgmSynthesizer.generateMono44100(bgmStyle, totalSec)
            else -> null
        }

        val out = ShortArray(totalSamples)
        var duck = 0.50f
        for (i in 0 until totalSamples) {
            val targetDuck = if (speechActive[i]) 0.16f else 0.50f
            duck = if (duck > targetDuck) max(targetDuck, duck - 0.004f) else min(targetDuck, duck + 0.0008f)
            val bgm = if (bgmSamples != null && i < bgmSamples.size) bgmSamples[i] * duck else 0f
            out[i] = (speechMix[i] + bgm)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        WavUtils.writeWav(outWavFile, WavUtils.normalizeAndSoftLimit(out), SAMPLE_RATE, 1)
        return totalSamples.toFloat() / SAMPLE_RATE.toFloat()
    }
}

/**
 * Hardware-accelerated multi-scene commercial video merger powered by AndroidX Media3 Transformer.
 */
@UnstableApi
object CommercialVideoMerger {

    suspend fun mergeCommercialProject(
        context: Context,
        project: StudioProject,
        product: ProductAsset?,
        workDir: File,
        audioSceneLeadOffsetSec: Float = 0.0f,
        onProgress: (Float, String) -> Unit
    ): Result<File> {
        val validScenes = project.scenes.filter { it.renderedClipPath.isNotBlank() && File(it.renderedClipPath).exists() }
        if (validScenes.isEmpty()) {
            return Result.failure(IllegalArgumentException("حداقل یک سکانس باید دارای کلیپ ویدئویی از Google Flow باشد."))
        }

        workDir.mkdirs()
        val ratio = project.aspectRatio
        val transitionStyle = project.transitionStyle
        val isPortrait = ratio.height >= ratio.width
        val editedItems = mutableListOf<EditedMediaItem>()
        val audioSegments = mutableListOf<Pair<Float, ShortArray?>>()
        val segmentVoiceOffsets = mutableListOf<Float>()

        val hasIntro = project.introEnabled && project.introTextFa.isNotBlank()
        val prodImgPath = product?.enhancedPhotoPath?.ifBlank { product.rawPhotoPaths.firstOrNull().orEmpty() }.orEmpty()
        val hasCta = project.resolveCtaEnabled(prodImgPath)
        val hasOutro = project.resolveOutroEnabled()
        val totalSeqCount = (if (hasIntro) 1 else 0) + validScenes.size + (if (hasCta) 1 else 0) + (if (hasOutro) 1 else 0)
        var seqIndex = 0

        try {
            withContext(Dispatchers.IO) {
                onProgress(0.08f, "آماده‌سازی کارت‌های برند، زیرنویس، ترنزیشن و صداها...")

                // 1. Optional Intro Card
                if (hasIntro) {
                    val introPng = CardBitmapRenderer.renderIntroCard(
                        context = context,
                        ratio = ratio,
                        titleFa = project.introTextFa,
                        subtitleFa = project.clientName.ifBlank { project.name },
                        outPng = File(workDir, "intro_${System.currentTimeMillis()}.png")
                    )
                    val curIdx = seqIndex++
                    editedItems.add(
                        buildImageMediaItem(
                            pngFile = introPng,
                            durationSec = 2.5f,
                            width = ratio.width,
                            height = ratio.height,
                            transitionStyle = transitionStyle,
                            isPortrait = isPortrait,
                            hasIntroTransition = curIdx > 0,
                            hasOutroTransition = curIdx < totalSeqCount - 1
                        )
                    )
                    audioSegments.add(2.5f to null)
                    segmentVoiceOffsets.add(0f)
                }

                // 2. Main Commercial Scene Clips
                for ((idx, scene) in validScenes.withIndex()) {
                    val clipFile = File(scene.renderedClipPath)
                    val rawClipDur = VideoAnalyzer.getVideoDurationSec(context, Uri.fromFile(clipFile)).coerceAtLeast(1f)
                    val effStart = scene.trimStartSec.coerceIn(0f, (rawClipDur - 0.8f).coerceAtLeast(0f))
                    val effEnd = if (scene.trimEndSec > effStart + 0.8f) {
                        scene.trimEndSec.coerceAtMost(rawClipDur)
                    } else {
                        rawClipDur
                    }
                    val clipDur = (effEnd - effStart).coerceAtLeast(0.8f)
                    val isTrimmed = effStart > 0.05f || effEnd < rawClipDur - 0.05f
                    val clipDurUs = (clipDur * 1_000_000L).toLong()
                    val curIdx = seqIndex++
                    val hasIntroT = curIdx > 0
                    val hasOutroT = curIdx < totalSeqCount - 1

                    val rawMono = resolveSceneAudioMono(scene, clipFile, workDir)
                    val chosenAudioMono = if (rawMono != null && isTrimmed && scene.audioChoice == SceneAudioChoice.FLOW_ORIGINAL) {
                        val sr = CommercialAudioAssembler.SAMPLE_RATE
                        val sIdx = (effStart * sr).roundToInt().coerceIn(0, rawMono.size)
                        val eIdx = (effEnd * sr).roundToInt().coerceIn(sIdx, rawMono.size)
                        if (eIdx > sIdx) rawMono.copyOfRange(sIdx, eIdx) else ShortArray(0)
                    } else {
                        rawMono
                    }
                    val voiceDurSec = if (chosenAudioMono != null && chosenAudioMono.isNotEmpty() && scene.audioChoice != SceneAudioChoice.FLOW_ORIGINAL) {
                        chosenAudioMono.size.toFloat() / CommercialAudioAssembler.SAMPLE_RATE.toFloat()
                    } else {
                        0f
                    }
                    val voiceSpanSec = if (voiceDurSec > 0f) {
                        voiceDurSec + scene.voiceStartOffsetSec.coerceAtLeast(0f)
                    } else {
                        0f
                    }
                    val extraHoldSec = if (voiceSpanSec > clipDur + 0.08f) {
                        (voiceSpanSec + 0.25f) - clipDur
                    } else {
                        0f
                    }
                    val clipHasOutroTransition = hasOutroT && extraHoldSec <= 0.01f

                    val subtitleBitmap = if (project.subtitlesEnabled && scene.dialogueFaDiacritized.isNotBlank()) {
                        CardBitmapRenderer.renderMinimalSubtitleOverlay(
                            context = context,
                            width = ratio.width,
                            height = ratio.height,
                            text = scene.dialogueFaDiacritized
                        )
                    } else {
                        null
                    }

                    val effects = mutableListOf<Effect>(
                        Presentation.createForWidthAndHeight(
                            ratio.width,
                            ratio.height,
                            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                        )
                    )

                    if (transitionStyle == SceneTransitionStyle.ZOOM_PUSH ||
                        transitionStyle == SceneTransitionStyle.WHIP_PAN_LEFT
                    ) {
                        effects.add(CinematicTransitionMatrix(transitionStyle, clipDurUs, hasIntroT, clipHasOutroTransition))
                    }

                    val overlays = mutableListOf<androidx.media3.effect.TextureOverlay>()
                    if (subtitleBitmap != null) {
                        overlays.add(BitmapOverlay.createStaticBitmapOverlay(subtitleBitmap))
                    }
                    if (transitionStyle != SceneTransitionStyle.CUT && (hasIntroT || clipHasOutroTransition)) {
                        overlays.add(CinematicTransitionOverlay(transitionStyle, clipDurUs, isPortrait, hasIntroT, clipHasOutroTransition))
                    }
                    if (overlays.isNotEmpty()) {
                        effects.add(OverlayEffect(ImmutableList.copyOf(overlays)))
                    }

                    val mediaItemBuilder = MediaItem.Builder().setUri(Uri.fromFile(clipFile))
                    if (isTrimmed) {
                        mediaItemBuilder.setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs((effStart * 1000.0).toLong())
                                .setEndPositionMs((effEnd * 1000.0).toLong())
                                .build()
                        )
                    }

                    val item = EditedMediaItem.Builder(mediaItemBuilder.build())
                        .setRemoveAudio(true)
                        .setEffects(Effects(emptyList(), effects))
                        .build()
                    editedItems.add(item)

                    if (extraHoldSec > 0.01f) {
                        val lastFramePng = extractLastFramePng(
                            clipFile = clipFile,
                            atTimeUs = ((effEnd - 0.08f).coerceAtLeast(effStart) * 1_000_000.0).toLong(),
                            outPng = File(workDir, "hold_${idx}_${System.currentTimeMillis()}.png")
                        )
                        if (lastFramePng != null && lastFramePng.exists()) {
                            editedItems.add(
                                buildImageMediaItem(
                                    pngFile = lastFramePng,
                                    durationSec = extraHoldSec,
                                    width = ratio.width,
                                    height = ratio.height,
                                    transitionStyle = transitionStyle,
                                    isPortrait = isPortrait,
                                    hasIntroTransition = false,
                                    hasOutroTransition = hasOutroT,
                                    extraBitmapOverlay = subtitleBitmap
                                )
                            )
                        }
                    }

                    val finalSegmentDur = clipDur + extraHoldSec
                    audioSegments.add(finalSegmentDur to chosenAudioMono)
                    segmentVoiceOffsets.add(if (scene.audioChoice == SceneAudioChoice.FLOW_ORIGINAL) 0f else scene.voiceStartOffsetSec)
                    onProgress(0.10f + 0.15f * (idx + 1) / validScenes.size, "آماده‌سازی شات ${idx + 1}...")
                }

                // 3. Packshot + CTA Card (real studio product photo -> Rule #5)
                if (hasCta) {
                    val ctaPng = CardBitmapRenderer.renderPackshotCtaCard(
                        context = context,
                        ratio = ratio,
                        productPhotoPath = prodImgPath,
                        ctaMessageFa = project.ctaMessageFa,
                        ctaContactFa = project.ctaKeywordOrPhone,
                        outPng = File(workDir, "cta_${System.currentTimeMillis()}.png")
                    )
                    val curIdx = seqIndex++
                    editedItems.add(
                        buildImageMediaItem(
                            pngFile = ctaPng,
                            durationSec = 3.5f,
                            width = ratio.width,
                            height = ratio.height,
                            transitionStyle = transitionStyle,
                            isPortrait = isPortrait,
                            hasIntroTransition = curIdx > 0,
                            hasOutroTransition = curIdx < totalSeqCount - 1
                        )
                    )
                    audioSegments.add(3.5f to null)
                    segmentVoiceOffsets.add(0f)
                }

                // 4. Brand Outro Card
                if (hasOutro) {
                    val outroPng = CardBitmapRenderer.renderBrandOutroCard(
                        context = context,
                        ratio = ratio,
                        brandName = project.outroBrandName,
                        brandHandle = project.outroBrandHandle,
                        logoPath = project.outroLogoPath,
                        outPng = File(workDir, "outro_${System.currentTimeMillis()}.png")
                    )
                    val curIdx = seqIndex++
                    editedItems.add(
                        buildImageMediaItem(
                            pngFile = outroPng,
                            durationSec = 3.0f,
                            width = ratio.width,
                            height = ratio.height,
                            transitionStyle = transitionStyle,
                            isPortrait = isPortrait,
                            hasIntroTransition = curIdx > 0,
                            hasOutroTransition = curIdx < totalSeqCount - 1
                        )
                    )
                    audioSegments.add(3.0f to null)
                    segmentVoiceOffsets.add(0f)
                }
            }

            // 5. Render silent video sequence via Media3 Transformer on Main Looper
            onProgress(0.30f, "رندر سخت‌افزاری تصویر (Media3 Transformer)...")
            val silentMp4 = File(workDir, "merged_silent_${System.currentTimeMillis()}.mp4")
            runTransformerSequence(context, editedItems, silentMp4) { p ->
                onProgress(0.30f + p * 0.50f, "ادغام ویدئوی سکانس‌ها (${(p * 100).roundToInt()}%)...")
            }

            // 6. Stitch Master Audio + Auto-Ducking BGM
            onProgress(0.84f, "میکس صداگذاری‌ها و موسیقی پس‌زمینه...")
            val masterWav = File(workDir, "master_audio_${System.currentTimeMillis()}.wav")
            withContext(Dispatchers.IO) {
                CommercialAudioAssembler.assembleCommercialMasterWav(
                    segmentClips = audioSegments,
                    bgmStyle = project.bgmStyle,
                    outWavFile = masterWav,
                    customMusicRecipe = project.customBgmRecipe,
                    segmentVoiceOffsetsSec = segmentVoiceOffsets,
                    audioSceneLeadOffsetSec = audioSceneLeadOffsetSec
                )
            }

            // 7. Mux Final Video + Master AAC Audio
            onProgress(0.92f, "ترکیب نهایی و ذخیره‌سازی MP4...")
            val finalMp4 = File(workDir, "DadeyarAd_${System.currentTimeMillis()}.mp4")
            val muxRes = VideoAudioMuxer.muxVideoWithDubbedWav(context, Uri.fromFile(silentMp4), masterWav, finalMp4)
            silentMp4.delete()
            masterWav.delete()

            muxRes.onSuccess { onProgress(1.0f, "تکمیل شد ✅") }
                .onFailure { err ->
                    com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                        category = com.dadeyar.studio.quality.QualityReportCategory.MEDIA_RENDER,
                        component = "CommercialVideoMerger(Muxer)",
                        title = "خطا در ترکیب صدا و تصویر ویدئوی تبلیغاتی",
                        throwable = err
                    )
                }
            return muxRes
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                    category = com.dadeyar.studio.quality.QualityReportCategory.MEDIA_RENDER,
                    component = "CommercialVideoMerger",
                    title = "خطا در ادغام و رندر سکانس‌های تبلیغاتی",
                    throwable = e
                )
            }
            return Result.failure(RuntimeException("خطا در ادغام ویدئوی تبلیغاتی: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun buildImageMediaItem(
        pngFile: File,
        durationSec: Float,
        width: Int,
        height: Int,
        transitionStyle: SceneTransitionStyle,
        isPortrait: Boolean,
        hasIntroTransition: Boolean,
        hasOutroTransition: Boolean,
        extraBitmapOverlay: android.graphics.Bitmap? = null
    ): EditedMediaItem {
        val durUs = (durationSec * 1_000_000L).toLong()
        val effects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
        )
        if (transitionStyle == SceneTransitionStyle.ZOOM_PUSH ||
            transitionStyle == SceneTransitionStyle.WHIP_PAN_LEFT
        ) {
            effects.add(CinematicTransitionMatrix(transitionStyle, durUs, hasIntroTransition, hasOutroTransition))
        }
        val overlays = mutableListOf<androidx.media3.effect.TextureOverlay>()
        if (extraBitmapOverlay != null) {
            overlays.add(BitmapOverlay.createStaticBitmapOverlay(extraBitmapOverlay))
        }
        if (transitionStyle != SceneTransitionStyle.CUT && (hasIntroTransition || hasOutroTransition)) {
            overlays.add(CinematicTransitionOverlay(transitionStyle, durUs, isPortrait, hasIntroTransition, hasOutroTransition))
        }
        if (overlays.isNotEmpty()) {
            effects.add(OverlayEffect(ImmutableList.copyOf(overlays)))
        }
        return EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(pngFile)))
            .setDurationUs(durUs)
            .setFrameRate(30)
            .setEffects(Effects(emptyList(), effects))
            .build()
    }

    private fun extractLastFramePng(clipFile: File, atTimeUs: Long, outPng: File): File? {
        val mmr = android.media.MediaMetadataRetriever()
        return runCatching {
            mmr.setDataSource(clipFile.absolutePath)
            val bmp = mmr.getFrameAtTime(atTimeUs.coerceAtLeast(0L), android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            outPng.outputStream().use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 96, out)
            }
            bmp.recycle()
            outPng
        }.getOrNull().also {
            runCatching { mmr.release() }
        }
    }

    private fun resolveSceneAudioMono(scene: SceneItem, clipFile: File, workDir: File): ShortArray? {
        val chosenFile: File? = when (scene.audioChoice) {
            SceneAudioChoice.CLONED_SYNCED -> scene.convertedVoiceWavPath.takeIf { it.isNotBlank() }?.let(::File)
            SceneAudioChoice.CUSTOM_VOICEOVER -> scene.narrationAudioPath.takeIf { it.isNotBlank() }?.let(::File)
            SceneAudioChoice.FLOW_ORIGINAL -> null
        }

        if (chosenFile != null && chosenFile.exists()) {
            val wav = runCatching { WavUtils.readWav(chosenFile) }.getOrNull()
            if (wav != null) return WavUtils.toMono44100(wav)
        }

        // Default to extracting Flow original clip audio
        val tempWav = File(workDir, "scene_flow_aud_${System.currentTimeMillis()}.wav")
        val res = AudioDecoder.decodeFileToMono44100Wav(clipFile, tempWav)
        val mono = if (res.isSuccess) runCatching { WavUtils.toMono44100(WavUtils.readWav(tempWav)) }.getOrNull() else null
        tempWav.delete()
        return mono
    }

    internal suspend fun runTransformerSequence(
        context: Context,
        items: List<EditedMediaItem>,
        outFile: File,
        onProgress: (Float) -> Unit
    ) = withContext(Dispatchers.Main) {
        val seq = EditedMediaItemSequence(items)
        val composition = Composition.Builder(seq).build()
        val holder = ProgressHolder()
        var finished = false

        suspendCancellableCoroutine { cont ->
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        finished = true
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        finished = true
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()

            transformer.start(composition, outFile.absolutePath)

            val poller = CoroutineScope(Dispatchers.Main).launch {
                while (!finished) {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((holder.progress / 100f).coerceIn(0f, 1f))
                    }
                    delay(350L)
                }
            }
            cont.invokeOnCancellation {
                poller.cancel()
                runCatching { transformer.cancel() }
            }
        }
    }
}
