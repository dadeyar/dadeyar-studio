package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import com.dadeyar.studio.data.AspectRatio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ImageTargetPreset(
    val titleFa: String,
    val badgeFa: String,
    val fixedWidth: Int?,
    val fixedHeight: Int?,
    val scaleFactor: Float
) {
    REELS_9_16("ریلز و استوری ۹:۱۶", "۱۰۸۰×۱۹۲۰", 1080, 1920, 1f),
    YOUTUBE_16_9("افقی یوتیوب ۱۶:۹", "۱۹۲۰×۱۰۸۰", 1920, 1080, 1f),
    POST_1_1("پست مربعی ۱:۱", "۱۰۸۰×۱۰۸۰", 1080, 1080, 1f),
    PORTRAIT_4_5("پست عمودی ۴:۵", "۱۰۸۰×۱۳۵۰", 1080, 1350, 1f),
    KEEP_RATIO_2X("ارتقای ۲ برابر (حفظ نسبت اصلی)", "۲× HD", null, null, 2f),
    KEEP_RATIO_4X("ارتقای ۴ برابر (حداکثر ۴K)", "۴× UHD", null, null, 4f);

    companion object {
        fun fromAspectRatio(ratio: AspectRatio): ImageTargetPreset = when (ratio) {
            AspectRatio.PORTRAIT_9_16 -> REELS_9_16
            AspectRatio.LANDSCAPE_16_9 -> YOUTUBE_16_9
        }
    }
}

enum class ImageFitMode(val titleFa: String, val descFa: String) {
    BLUR_BACKDROP("پس‌زمینه محو سینمایی", "حفظ ۱۰۰٪ عکس بدون برش + حاشیه محو هماهنگ"),
    SMART_CROP("برش هوشمند تمام‌صفحه", "پر کردن کامل کادر استاندارد بدون کشیدگی تصویر"),
    STUDIO_DARK_PAD("کادر استودیویی تیره", "حفظ ۱۰۰٪ عکس روی پس‌زمینه تیره لوکس"),
    CLEAN_WHITE_PAD("کادر سفید فروشگاهی", "حفظ ۱۰۰٪ محصول روی پس‌زمینه سفید تمیز")
}

data class ImageEnhanceConfig(
    val preset: ImageTargetPreset = ImageTargetPreset.REELS_9_16,
    val fitMode: ImageFitMode = ImageFitMode.BLUR_BACKDROP,
    val sharpness: Float = 0.55f,
    val denoiseBeforeSharpen: Boolean = true,
    val contrast: Float = 1.08f,
    val brightness: Float = 0.02f,
    val saturation: Float = 1.08f,
    val warmth: Float = 0.0f,
    val focusX: Float = 0.5f,
    val focusY: Float = 0.5f
)

data class ImageProcessResult(
    val outFile: File,
    val srcWidth: Int,
    val srcHeight: Int,
    val outWidth: Int,
    val outHeight: Int
)

/**
 * Pure JVM geometry & pixel enhancement math so image upscaling/reframing is unit-testable without device graphics.
 */
object ImageUpscaleMath {

    fun computeTargetDimensions(
        srcW: Int,
        srcH: Int,
        preset: ImageTargetPreset,
        maxEdge: Int = 3840
    ): Pair<Int, Int> {
        val safeW = srcW.coerceAtLeast(1)
        val safeH = srcH.coerceAtLeast(1)
        if (preset.fixedWidth != null && preset.fixedHeight != null) {
            return preset.fixedWidth to preset.fixedHeight
        }
        val rawW = (safeW * preset.scaleFactor).roundToInt().coerceAtLeast(1)
        val rawH = (safeH * preset.scaleFactor).roundToInt().coerceAtLeast(1)
        val longest = max(rawW, rawH)
        return if (longest > maxEdge) {
            val factor = maxEdge.toFloat() / longest.toFloat()
            (rawW * factor).roundToInt().coerceAtLeast(1) to (rawH * factor).roundToInt().coerceAtLeast(1)
        } else {
            rawW to rawH
        }
    }

    /**
     * Computes exact [left, top, right, bottom] source crop bounds inside srcW x srcH
     * matching dstW/dstH aspect ratio with zero stretching.
     */
    fun computeCropSourceRect(
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
        focusX: Float = 0.5f,
        focusY: Float = 0.5f
    ): FloatArray {
        val sw = srcW.coerceAtLeast(1).toFloat()
        val sh = srcH.coerceAtLeast(1).toFloat()
        val targetAspect = dstW.coerceAtLeast(1).toFloat() / dstH.coerceAtLeast(1).toFloat()
        val srcAspect = sw / sh

        return if (srcAspect > targetAspect) {
            // Source is wider -> crop width
            val cropW = (sh * targetAspect).coerceIn(1f, sw)
            val maxShift = sw - cropW
            val left = maxShift * focusX.coerceIn(0f, 1f)
            floatArrayOf(left, 0f, left + cropW, sh)
        } else {
            // Source is taller -> crop height
            val cropH = (sw / targetAspect).coerceIn(1f, sh)
            val maxShift = sh - cropH
            val top = maxShift * focusY.coerceIn(0f, 1f)
            floatArrayOf(0f, top, sw, top + cropH)
        }
    }

    /**
     * Computes centered destination [left, top, right, bottom] inside dstW x dstH
     * preserving exact source aspect ratio without cropping.
     */
    fun computeFitDestRect(
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int
    ): FloatArray {
        val sw = srcW.coerceAtLeast(1).toFloat()
        val sh = srcH.coerceAtLeast(1).toFloat()
        val dw = dstW.coerceAtLeast(1).toFloat()
        val dh = dstH.coerceAtLeast(1).toFloat()
        val scale = min(dw / sw, dh / sh)
        val drawW = sw * scale
        val drawH = sh * scale
        val left = (dw - drawW) / 2f
        val top = (dh - drawH) / 2f
        return floatArrayOf(left, top, left + drawW, top + drawH)
    }

    /**
     * Fast 3x3 separable blur + unsharp mask in ARGB_8888 space.
     * Enhances micro-contrast and edge crispness while preserving alpha and clamping 0..255.
     */
    fun applyUnsharpMaskPixels(
        pixels: IntArray,
        width: Int,
        height: Int,
        amount: Float,
        denoiseFirst: Boolean
    ): IntArray {
        if (width <= 2 || height <= 2 || pixels.size != width * height) return pixels.copyOf()

        val working = if (denoiseFirst) separableBox3x3(pixels, width, height, weightOriginal = 0.55f) else pixels.copyOf()
        val safeAmt = amount.coerceIn(0f, 1.8f)
        if (safeAmt < 0.02f) return working

        val blurred = separableBox3x3(working, width, height, weightOriginal = 0f)
        val out = IntArray(pixels.size)

        for (i in working.indices) {
            val orig = working[i]
            val blur = blurred[i]
            val a = (orig ushr 24) and 0xFF
            val rO = (orig ushr 16) and 0xFF
            val gO = (orig ushr 8) and 0xFF
            val bO = orig and 0xFF

            val rB = (blur ushr 16) and 0xFF
            val gB = (blur ushr 8) and 0xFF
            val bB = blur and 0xFF

            // Luminance-adaptive weight damps shadow noise amplification (<36 luma) while keeping edges razor sharp
            val luma = (rO * 77 + gO * 150 + bO * 29) ushr 8
            val shadowDamp = if (luma < 36) (0.35f + 0.65f * (luma / 36f)) else 1.0f
            val gain = safeAmt * shadowDamp

            val rOut = (rO + (rO - rB) * gain).roundToInt().coerceIn(0, 255)
            val gOut = (gO + (gO - gB) * gain).roundToInt().coerceIn(0, 255)
            val bOut = (bO + (bO - bB) * gain).roundToInt().coerceIn(0, 255)

            out[i] = (a shl 24) or (rOut shl 16) or (gOut shl 8) or bOut
        }
        return out
    }

    private fun separableBox3x3(src: IntArray, w: Int, h: Int, weightOriginal: Float): IntArray {
        val temp = IntArray(src.size)
        val dst = IntArray(src.size)

        // Horizontal pass
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val x0 = max(0, x - 1)
                val x2 = min(w - 1, x + 1)
                val c0 = src[rowOff + x0]
                val c1 = src[rowOff + x]
                val c2 = src[rowOff + x2]
                val a = (c1 ushr 24) and 0xFF
                val r = (((c0 ushr 16) and 0xFF) + ((c1 ushr 16) and 0xFF) * 2 + ((c2 ushr 16) and 0xFF)) ushr 2
                val g = (((c0 ushr 8) and 0xFF) + ((c1 ushr 8) and 0xFF) * 2 + ((c2 ushr 8) and 0xFF)) ushr 2
                val b = ((c0 and 0xFF) + (c1 and 0xFF) * 2 + (c2 and 0xFF)) ushr 2
                temp[rowOff + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        // Vertical pass
        for (y in 0 until h) {
            val y0 = max(0, y - 1) * w
            val y1 = y * w
            val y2 = min(h - 1, y + 1) * w
            for (x in 0 until w) {
                val c0 = temp[y0 + x]
                val c1 = temp[y1 + x]
                val c2 = temp[y2 + x]
                val orig = src[y1 + x]
                val a = (orig ushr 24) and 0xFF
                val rAvg = (((c0 ushr 16) and 0xFF) + ((c1 ushr 16) and 0xFF) * 2 + ((c2 ushr 16) and 0xFF)) ushr 2
                val gAvg = (((c0 ushr 8) and 0xFF) + ((c1 ushr 8) and 0xFF) * 2 + ((c2 ushr 8) and 0xFF)) ushr 2
                val bAvg = ((c0 and 0xFF) + (c1 and 0xFF) * 2 + (c2 and 0xFF)) ushr 2

                val r = if (weightOriginal > 0f) {
                    (((orig ushr 16) and 0xFF) * weightOriginal + rAvg * (1f - weightOriginal)).roundToInt().coerceIn(0, 255)
                } else rAvg
                val g = if (weightOriginal > 0f) {
                    (((orig ushr 8) and 0xFF) * weightOriginal + gAvg * (1f - weightOriginal)).roundToInt().coerceIn(0, 255)
                } else gAvg
                val b = if (weightOriginal > 0f) {
                    ((orig and 0xFF) * weightOriginal + bAvg * (1f - weightOriginal)).roundToInt().coerceIn(0, 255)
                } else bAvg

                dst[y1 + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return dst
    }
}

object ImageUpscaleAndReframeEngine {

    suspend fun processImage(
        context: Context,
        sourceUri: Uri? = null,
        sourceFile: File? = null,
        config: ImageEnhanceConfig,
        outFile: File
    ): Result<ImageProcessResult> = withContext(Dispatchers.IO) {
        try {
            val decoded = decodeOrientedBitmap(context, sourceUri, sourceFile)
                ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر ورودی وجود ندارد."))

            val srcW = decoded.width
            val srcH = decoded.height
            val (outW, outH) = ImageUpscaleMath.computeTargetDimensions(srcW, srcH, config.preset)

            // 1. Progressive multi-step scaling so upscaling stays crisp
            val toned = applyColorMatrix(decoded, config)
            if (toned !== decoded) decoded.recycle()

            val resultBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(resultBmp)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            if (config.preset.fixedWidth != null && config.preset.fixedHeight != null) {
                when (config.fitMode) {
                    ImageFitMode.SMART_CROP -> {
                        val crop = ImageUpscaleMath.computeCropSourceRect(srcW, srcH, outW, outH, config.focusX, config.focusY)
                        val srcRect = Rect(crop[0].roundToInt(), crop[1].roundToInt(), crop[2].roundToInt(), crop[3].roundToInt())
                        val dstRect = Rect(0, 0, outW, outH)
                        val cropped = Bitmap.createBitmap(
                            toned,
                            srcRect.left.coerceIn(0, srcW - 1),
                            srcRect.top.coerceIn(0, srcH - 1),
                            srcRect.width().coerceIn(1, srcW - srcRect.left.coerceIn(0, srcW - 1)),
                            srcRect.height().coerceIn(1, srcH - srcRect.top.coerceIn(0, srcH - 1))
                        )
                        val scaled = progressiveScale(cropped, outW, outH)
                        if (scaled !== cropped) cropped.recycle()
                        canvas.drawBitmap(scaled, null, dstRect, bmpPaint)
                        scaled.recycle()
                    }
                    ImageFitMode.BLUR_BACKDROP -> {
                        drawBlurredBackdrop(canvas, toned, outW, outH)
                        drawCenteredForegound(canvas, toned, outW, outH, withShadow = true, bmpPaint = bmpPaint)
                    }
                    ImageFitMode.STUDIO_DARK_PAD -> {
                        val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, outH.toFloat(),
                                intArrayOf(0xFF0F172A.toInt(), 0xFF070C1B.toInt(), 0xFF020617.toInt()),
                                null, Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), gradPaint)
                        drawCenteredForegound(canvas, toned, outW, outH, withShadow = true, bmpPaint = bmpPaint)
                    }
                    ImageFitMode.CLEAN_WHITE_PAD -> {
                        canvas.drawColor(0xFFFAFBFD.toInt())
                        drawCenteredForegound(canvas, toned, outW, outH, withShadow = false, bmpPaint = bmpPaint)
                    }
                }
            } else {
                val scaled = progressiveScale(toned, outW, outH)
                canvas.drawBitmap(scaled, 0f, 0f, bmpPaint)
                if (scaled !== toned) scaled.recycle()
            }
            toned.recycle()

            // 2. Unsharp mask / edge sharpening + optional gentle denoise
            val finalBmp = if (config.sharpness > 0.02f || config.denoiseBeforeSharpen) {
                val pixels = IntArray(outW * outH)
                resultBmp.getPixels(pixels, 0, outW, 0, 0, outW, outH)
                val enhancedPixels = ImageUpscaleMath.applyUnsharpMaskPixels(
                    pixels = pixels,
                    width = outW,
                    height = outH,
                    amount = config.sharpness,
                    denoiseFirst = config.denoiseBeforeSharpen
                )
                val outBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                outBmp.setPixels(enhancedPixels, 0, outW, 0, 0, outW, outH)
                resultBmp.recycle()
                outBmp
            } else {
                resultBmp
            }

            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 96, fos)
            }
            finalBmp.recycle()

            Result.success(
                ImageProcessResult(
                    outFile = outFile,
                    srcWidth = srcW,
                    srcHeight = srcH,
                    outWidth = outW,
                    outHeight = outH
                )
            )
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در ارتقای تصویر: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    private fun progressiveScale(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        var current = src
        var w = current.width
        var h = current.height
        while (w * 2 < targetW && h * 2 < targetH) {
            val nextW = min(targetW, w * 2)
            val nextH = min(targetH, h * 2)
            val step = Bitmap.createScaledBitmap(current, nextW, nextH, true)
            if (current !== src) current.recycle()
            current = step
            w = nextW
            h = nextH
        }
        return if (w != targetW || h != targetH) {
            val finalBmp = Bitmap.createScaledBitmap(current, targetW, targetH, true)
            if (current !== src) current.recycle()
            finalBmp
        } else {
            current
        }
    }

    private fun drawCenteredForegound(
        canvas: Canvas,
        toned: Bitmap,
        outW: Int,
        outH: Int,
        withShadow: Boolean,
        bmpPaint: Paint
    ) {
        val fit = ImageUpscaleMath.computeFitDestRect(toned.width, toned.height, outW, outH)
        val destRectF = RectF(fit[0], fit[1], fit[2], fit[3])
        val fgScaled = progressiveScale(
            toned,
            destRectF.width().roundToInt().coerceAtLeast(1),
            destRectF.height().roundToInt().coerceAtLeast(1)
        )
        if (withShadow) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 0, 0, 0) }
            canvas.drawRoundRect(
                RectF(destRectF.left - 4f, destRectF.top + 8f, destRectF.right + 4f, destRectF.bottom + 14f),
                12f, 12f, shadowPaint
            )
        }
        canvas.drawBitmap(fgScaled, null, destRectF, bmpPaint)
        if (fgScaled !== toned) fgScaled.recycle()
    }

    private fun drawBlurredBackdrop(canvas: Canvas, src: Bitmap, outW: Int, outH: Int) {
        val tinyW = 64
        val tinyH = max(64, (tinyW * outH.toFloat() / outW.toFloat()).roundToInt())
        val crop = ImageUpscaleMath.computeCropSourceRect(src.width, src.height, outW, outH, 0.5f, 0.5f)
        val tiny = Bitmap.createBitmap(tinyW, tinyH, Bitmap.Config.ARGB_8888)
        val tCanvas = Canvas(tiny)
        tCanvas.drawBitmap(
            src,
            Rect(crop[0].roundToInt(), crop[1].roundToInt(), crop[2].roundToInt(), crop[3].roundToInt()),
            Rect(0, 0, tinyW, tinyH),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        val px = IntArray(tinyW * tinyH)
        tiny.getPixels(px, 0, tinyW, 0, 0, tinyW, tinyH)
        var smoothed = px
        repeat(4) {
            smoothed = ImageUpscaleMath.applyUnsharpMaskPixels(smoothed, tinyW, tinyH, amount = 0f, denoiseFirst = true)
        }
        tiny.setPixels(smoothed, 0, tinyW, 0, 0, tinyW, tinyH)
        canvas.drawBitmap(tiny, null, Rect(0, 0, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
        tiny.recycle()
        canvas.drawColor(Color.argb(95, 6, 10, 22))
    }

    private fun applyColorMatrix(src: Bitmap, config: ImageEnhanceConfig): Bitmap {
        val sat = ColorMatrix().apply { setSaturation(config.saturation.coerceIn(0.4f, 1.7f)) }
        val c = config.contrast.coerceIn(0.6f, 1.7f)
        val b = config.brightness.coerceIn(-0.35f, 0.35f) * 255f
        val t = (-0.5f * c + 0.5f) * 255f + b
        val rWarm = 1f + config.warmth.coerceIn(-0.3f, 0.3f) * 0.4f
        val bWarm = 1f - config.warmth.coerceIn(-0.3f, 0.3f) * 0.4f
        val tone = ColorMatrix(
            floatArrayOf(
                c * rWarm, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c * bWarm, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(tone)
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(sat)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri?, file: File?): Bitmap? {
        val raw = when {
            file != null && file.exists() -> BitmapFactory.decodeFile(file.absolutePath)
            uri != null -> ProductImageEnhancer.decodeScaledBitmap(context, uri, maxSide = 2200)
            else -> null
        } ?: return null

        val orientation = runCatching {
            when {
                file != null && file.exists() -> ExifInterface(file.absolutePath)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                uri != null -> context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
                else -> ExifInterface.ORIENTATION_NORMAL
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val deg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return raw
        val matrix = Matrix().apply { postRotate(deg) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }
}
