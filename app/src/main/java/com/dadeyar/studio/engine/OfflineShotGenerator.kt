package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.Presentation
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import com.dadeyar.studio.data.AspectRatio
import com.dadeyar.studio.data.KenBurnsStyle
import com.dadeyar.studio.motion.engine.MotionVideoExporter
import com.dadeyar.studio.motion.engine.templates.TemplatePreviewCatalog
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.ColorTheme
import com.dadeyar.studio.motion.model.CommentCtaConfig
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionVoiceSource
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.quality.QualityReportCategory
import com.dadeyar.studio.quality.StudioQualityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 100% offline shot creation & reference-image compressor:
 * 1) Compresses uploaded images <=1024px to cut Dadeyar Relay traffic ~80%.
 * 2) Renders smooth Ken Burns (zoom/pan) MP4 clips from any product/environment/character photo.
 * 3) Renders any of the 56 motion templates as an MP4 shot ready for Commercial timelines.
 */
object OfflineShotGenerator {

    fun prepareCompressedReferenceJpeg(
        sourceFile: File,
        outFile: File,
        maxEdgePx: Int = 1024,
        quality: Int = 82
    ): File {
        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, optsBounds)
        val rawW = optsBounds.outWidth
        val rawH = optsBounds.outHeight
        if (rawW <= 0 || rawH <= 0) {
            sourceFile.copyTo(outFile, overwrite = true)
            return outFile
        }
        val maxRaw = max(rawW, rawH)
        var sampleSize = 1
        while (maxRaw / sampleSize > maxEdgePx * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, opts)
            ?: run {
                sourceFile.copyTo(outFile, overwrite = true)
                return outFile
            }
        val curMax = max(decoded.width, decoded.height)
        val finalBmp = if (curMax > maxEdgePx) {
            val scale = maxEdgePx.toFloat() / curMax.toFloat()
            val nw = (decoded.width * scale).roundToInt().coerceAtLeast(64)
            val nh = (decoded.height * scale).roundToInt().coerceAtLeast(64)
            Bitmap.createScaledBitmap(decoded, nw, nh, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(60, 95), fos)
        }
        finalBmp.recycle()
        return outFile
    }

    @UnstableApi
    suspend fun renderKenBurnsShotMp4(
        context: Context,
        sourceImageFile: File,
        ratio: AspectRatio,
        durationSec: Float,
        style: KenBurnsStyle,
        outMp4File: File,
        workDir: File,
        onProgress: (Float, String) -> Unit
    ): Result<File> {
        if (!sourceImageFile.exists()) {
            return Result.failure(IllegalArgumentException("تصویر مرجع یافت نشد."))
        }
        workDir.mkdirs()
        outMp4File.parentFile?.mkdirs()
        val safeDur = durationSec.coerceIn(3f, 12f)
        val durUs = (safeDur * 1_000_000L).toLong()
        val prepJpg = File(workDir, "kb_src_${System.currentTimeMillis()}.jpg")
        val silentMp4 = File(workDir, "kb_silent_${System.currentTimeMillis()}.mp4")
        val silentWav = File(workDir, "kb_silence_${System.currentTimeMillis()}.wav")

        return try {
            withContext(Dispatchers.IO) {
                onProgress(0.10f, "آماده‌سازی تصویر با کیفیت بالا...")
                val upscaled = ImageUpscaleAndReframeEngine.processImage(
                    context = context,
                    sourceFile = sourceImageFile,
                    config = ImageEnhanceConfig(
                        preset = ImageTargetPreset.fromAspectRatio(ratio),
                        fitMode = ImageFitMode.SMART_CROP,
                        sharpness = 0.34f,
                        denoiseBeforeSharpen = true
                    ),
                    outFile = prepJpg
                )
                if (upscaled.isFailure) {
                    prepareCompressedReferenceJpeg(sourceImageFile, prepJpg, maxEdgePx = ratio.width.coerceAtLeast(1080), quality = 92)
                }
            }

            onProgress(0.25f, "ساخت حرکت دوربین سینمایی روی تبلت...")
            val effects = listOf<Effect>(
                Presentation.createForWidthAndHeight(ratio.width, ratio.height, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP),
                KenBurnsMatrix(style, durUs)
            )
            val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(prepJpg)))
                .setDurationUs(durUs)
                .setFrameRate(30)
                .setEffects(Effects(emptyList(), effects))
                .build()

            CommercialVideoMerger.runTransformerSequence(context, listOf(edited), silentMp4) { p ->
                onProgress(0.25f + p * 0.60f, "رندر حرکت سینمایی (${(p * 100).roundToInt()}%)...")
            }

            withContext(Dispatchers.IO) {
                onProgress(0.88f, "افزودن ترک صوتی همگام...")
                val sampleCount = (safeDur * 44100f).roundToInt().coerceAtLeast(44100)
                WavUtils.writeWav(silentWav, ShortArray(sampleCount), 44100, 1)
            }

            val muxRes = VideoAudioMuxer.muxVideoWithDubbedWav(context, Uri.fromFile(silentMp4), silentWav, outMp4File)
            muxRes.onSuccess { onProgress(1.0f, "کلیپ آفلاین آماده شد ✅") }
        } catch (e: Exception) {
            if (e !is kotlinx.coroutines.CancellationException) {
                StudioQualityMonitor.reportError(
                    category = QualityReportCategory.MEDIA_RENDER,
                    component = "OfflineShotGenerator(KenBurns)",
                    title = "خطا در رندر آفلاین شات از عکس",
                    throwable = e
                )
            }
            Result.failure(RuntimeException("خطا در ساخت ویدئوی آفلاین از عکس: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            prepJpg.delete()
            silentMp4.delete()
            silentWav.delete()
        }
    }

    suspend fun renderMotionTemplateShotMp4(
        context: Context,
        template: SceneTemplate,
        headline: String,
        subheadline: String,
        theme: ColorTheme,
        ratio: AspectRatio,
        durationSec: Float,
        outMp4File: File,
        onProgress: (Float, String) -> Unit
    ): Result<File> {
        val sample = TemplatePreviewCatalog.sampleSceneFor(template).copy(
            headline = headline.ifBlank { template.titleFa },
            subheadline = subheadline,
            durationSec = durationSec.coerceIn(3f, 12f),
            narrationText = ""
        )
        val tempProject = MotionProject(
            title = sample.headline,
            aspectRatio = ratio,
            theme = theme,
            bgmStyle = MotionBgmStyle.NONE,
            showCaptions = false,
            showHeaderPill = false,
            voiceSource = MotionVoiceSource.MANUAL_MIC,
            renderEngine = com.dadeyar.studio.motion.model.MotionRenderEngine.CLASSIC_NATIVE,
            enableSfx = false,
            scenes = listOf(sample),
            commentCta = CommentCtaConfig(enabled = false)
        )
        val exporter = MotionVideoExporter(context)
        return exporter.exportToGallery(
            project = tempProject,
            sceneAudioFiles = emptyMap(),
            brandOutro = BrandOutroConfig(enabled = false),
            alsoSaveLocalCopy = outMp4File,
            saveToGallery = false,
            onProgress = onProgress
        ).map { outMp4File }
    }
}

@UnstableApi
class KenBurnsMatrix(
    private val style: KenBurnsStyle,
    private val clipDurationUs: Long
) : MatrixTransformation {

    private val matrix = Matrix()
    private val durSec = (clipDurationUs / 1_000_000f).coerceAtLeast(1.0f)

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        matrix.reset()
        val rawT = ((presentationTimeUs / 1_000_000f) / durSec).coerceIn(0f, 1f)
        // Smooth ease-in-out cubic curve
        val t = if (rawT < 0.5f) 4f * rawT * rawT * rawT else 1f - (-2f * rawT + 2f).let { it * it * it / 2f }
        when (style) {
            KenBurnsStyle.ZOOM_IN -> {
                val s = 1.0f + 0.18f * t
                matrix.setScale(s, s)
            }
            KenBurnsStyle.ZOOM_OUT -> {
                val s = 1.18f - 0.18f * t
                matrix.setScale(s, s)
            }
            KenBurnsStyle.PAN_LEFT_TO_RIGHT -> {
                matrix.setScale(1.18f, 1.18f)
                matrix.postTranslate(-0.08f + 0.16f * t, 0f)
            }
            KenBurnsStyle.PAN_RIGHT_TO_LEFT -> {
                matrix.setScale(1.18f, 1.18f)
                matrix.postTranslate(0.08f - 0.16f * t, 0f)
            }
            KenBurnsStyle.DIAGONAL_DRIFT -> {
                val s = 1.12f + 0.08f * t
                matrix.setScale(s, s)
                matrix.postTranslate(-0.05f + 0.10f * t, 0.04f - 0.08f * t)
            }
            KenBurnsStyle.HERO_BREATH -> {
                val pulse = kotlin.math.sin(t * kotlin.math.PI.toFloat())
                val s = 1.04f + 0.10f * t + 0.03f * pulse
                matrix.setScale(s, s)
            }
        }
        return matrix
    }
}
