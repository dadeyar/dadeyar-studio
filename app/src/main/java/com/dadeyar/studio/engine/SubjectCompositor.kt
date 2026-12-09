package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Offline on-device human subject segmentation & perspective background compositor
 * using bundled ML Kit Selfie Segmentation (with safe buffer snapshot before close +
 * automatic clean edge matte fallback if no human silhouette is detected).
 */
object SubjectCompositor {

    private data class MaskSnapshot(
        val width: Int,
        val height: Int,
        val confidences: FloatArray
    )

    suspend fun segmentAndComposite(
        context: Context,
        subjectUri: Uri,
        backgroundUri: Uri,
        outFile: File,
        offsetXFrac: Float = 0.5f,
        offsetYFrac: Float = 0.58f,
        scale: Float = 0.78f,
        tiltDegrees: Float = 0f,
        featherThreshold: Float = 0.45f
    ): Result<File> = withContext(Dispatchers.IO) {
        val cacheSubj = File(context.cacheDir, "cutout_subj_${System.currentTimeMillis()}.tmp")
        val cacheBg = File(context.cacheDir, "cutout_bg_${System.currentTimeMillis()}.tmp")
        try {
            // Copy URIs to local cache once so Android 15 scoped URI grants never expire on 2nd stream open
            context.contentResolver.openInputStream(subjectUri)?.use { inp ->
                FileOutputStream(cacheSubj).use { out -> inp.copyTo(out) }
            } ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر سوژه وجود ندارد."))

            context.contentResolver.openInputStream(backgroundUri)?.use { inp ->
                FileOutputStream(cacheBg).use { out -> inp.copyTo(out) }
            } ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر پس‌زمینه وجود ندارد."))

            val subjectRaw = decodeScaledFileBitmap(cacheSubj, maxSide = 1280)
                ?: return@withContext Result.failure(IllegalArgumentException("فایل تصویر سوژه قابل رمزگشایی نیست."))
            val bgRaw = decodeScaledFileBitmap(cacheBg, maxSide = 1440)
                ?: run {
                    subjectRaw.recycle()
                    return@withContext Result.failure(IllegalArgumentException("فایل تصویر پس‌زمینه قابل رمزگشایی نیست."))
                }

            val subjectArgb = subjectRaw.copy(Bitmap.Config.ARGB_8888, true)
            if (subjectRaw !== subjectArgb) subjectRaw.recycle()

            val cutout = runCatching {
                val mask = runMlKitSegmentationSnapshot(subjectArgb)
                val fgRatio = mask.confidences.count { it >= featherThreshold }.toFloat() / max(1, mask.confidences.size)
                if (fgRatio >= 0.03f) {
                    applySegmentationMask(subjectArgb, mask, featherThreshold)
                } else {
                    // Non-human object / tight shot: apply soft border background matte
                    applySoftBorderRemoval(subjectArgb)
                }
            }.getOrElse {
                applySoftBorderRemoval(subjectArgb)
            }

            val outW = bgRaw.width.coerceAtLeast(720)
            val outH = bgRaw.height.coerceAtLeast(720)
            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            canvas.drawBitmap(bgRaw, null, Rect(0, 0, outW, outH), paint)
            bgRaw.recycle()

            val fitScale = (outH.toFloat() / max(1, cutout.height).toFloat()) * scale.coerceIn(0.25f, 1.6f)
            val drawW = cutout.width * fitScale
            val drawH = cutout.height * fitScale
            val centerX = outW * offsetXFrac.coerceIn(0.05f, 0.95f)
            val centerY = outH * offsetYFrac.coerceIn(0.05f, 0.95f)

            val matrix = Matrix()
            if (tiltDegrees != 0f) {
                val cam = Camera()
                cam.save()
                cam.rotateY(tiltDegrees.coerceIn(-25f, 25f))
                cam.getMatrix(matrix)
                cam.restore()
                matrix.preTranslate(-cutout.width / 2f, -cutout.height / 2f)
                matrix.postScale(fitScale, fitScale)
                matrix.postTranslate(centerX, centerY)
            } else {
                matrix.postScale(fitScale, fitScale)
                matrix.postTranslate(centerX - drawW / 2f, centerY - drawH / 2f)
            }

            // Soft ambient grounding shadow under isolated subject
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(65, 0, 0, 0)
            }
            val shadowR = android.graphics.RectF(
                centerX - drawW * 0.36f,
                centerY + drawH * 0.41f,
                centerX + drawW * 0.36f,
                centerY + drawH * 0.50f
            )
            canvas.drawOval(shadowR, shadowPaint)

            canvas.drawBitmap(cutout, matrix, paint)
            if (cutout !== subjectArgb) cutout.recycle()
            subjectArgb.recycle()

            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            output.recycle()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در جداسازی و ترکیب سوژه: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            cacheSubj.delete()
            cacheBg.delete()
        }
    }

    private fun decodeScaledFileBitmap(file: File, maxSide: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var sample = 1
        while (opts.outWidth / sample > maxSide || opts.outHeight / sample > maxSide) {
            sample *= 2
        }
        val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, decOpts)
    }

    /**
     * Reads the ML Kit SegmentationMask width, height, and float confidence array
     * BEFORE calling `segmenter.close()` — prevents native buffer UAF crash.
     */
    private suspend fun runMlKitSegmentationSnapshot(bitmap: Bitmap): MaskSnapshot =
        suspendCancellableCoroutine { cont ->
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()
            val segmenter = Segmentation.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)
            segmenter.process(image)
                .addOnSuccessListener { mask ->
                    val snap = runCatching {
                        val mw = mask.width
                        val mh = mask.height
                        val buf = mask.buffer
                        buf.rewind()
                        val arr = FloatArray(mw * mh)
                        for (i in arr.indices) arr[i] = buf.float
                        MaskSnapshot(mw, mh, arr)
                    }
                    runCatching { segmenter.close() }
                    if (cont.isActive) {
                        snap.onSuccess { cont.resume(it) }
                            .onFailure { cont.resumeWithException(it) }
                    }
                }
                .addOnFailureListener { err ->
                    runCatching { segmenter.close() }
                    if (cont.isActive) cont.resumeWithException(err)
                }
        }

    private fun applySegmentationMask(source: Bitmap, mask: MaskSnapshot, threshold: Float): Bitmap {
        val w = source.width
        val h = source.height
        val mw = mask.width
        val mh = mask.height
        val confidences = mask.confidences

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val low = (threshold - 0.14f).coerceIn(0.05f, 0.8f)
        val high = (threshold + 0.14f).coerceIn(low + 0.05f, 0.98f)
        val span = high - low

        for (y in 0 until h) {
            val my = (y.toFloat() * mh / h).toInt().coerceIn(0, mh - 1)
            val rowOff = y * w
            val maskRowOff = my * mw
            for (x in 0 until w) {
                val mx = (x.toFloat() * mw / w).toInt().coerceIn(0, mw - 1)
                val conf = confidences[maskRowOff + mx]
                val alphaFactor = when {
                    conf <= low -> 0f
                    conf >= high -> 1f
                    else -> (conf - low) / span
                }
                val orig = pixels[rowOff + x]
                val origAlpha = (orig ushr 24) and 0xFF
                val newAlpha = (origAlpha * alphaFactor).roundToInt().coerceIn(0, 255)
                pixels[rowOff + x] = (newAlpha shl 24) or (orig and 0x00FFFFFF)
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Border-color distance matte fallback when ML Kit finds no human selfie subject
     * (useful for objects/products on a uniform backdrop).
     */
    private fun applySoftBorderRemoval(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val matted = SubjectMatteMath.applyEdgeConnectedBackgroundRemoval(pixels, w, h)
        val feathered = SubjectMatteMath.featherAlphaEdges3x3(matted, w, h)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(feathered, 0, w, 0, 0, w, h)
        return out
    }
}

/**
 * Pure JVM flood-fill background remover + 3x3 edge alpha feathering.
 * Removes ONLY background pixels connected to image borders so interior highlights
 * inside white/bright products stay 100% opaque and solid.
 */
object SubjectMatteMath {

    fun applyEdgeConnectedBackgroundRemoval(
        pixels: IntArray,
        w: Int,
        h: Int,
        lowThreshold: Double = 26.0,
        highThreshold: Double = 60.0
    ): IntArray {
        val out = pixels.copyOf()
        if (w <= 2 || h <= 2 || pixels.size != w * h) return out

        val corners = listOf(pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[h * w - 1])
        val bgR = corners.map { (it ushr 16) and 0xFF }.average()
        val bgG = corners.map { (it ushr 8) and 0xFF }.average()
        val bgB = corners.map { it and 0xFF }.average()

        fun colorDist(p: Int): Double {
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            return sqrt((r - bgR) * (r - bgR) + (g - bgG) * (g - bgG) + (b - bgB) * (b - bgB))
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun tryEnqueue(idx: Int) {
            if (!visited[idx]) {
                visited[idx] = true
                if (colorDist(pixels[idx]) <= highThreshold) {
                    queue[tail++] = idx
                }
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 1 until h - 1) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val dist = colorDist(pixels[idx])
            val alpha = if (dist <= lowThreshold) {
                0
            } else {
                (((dist - lowThreshold) / max(1.0, highThreshold - lowThreshold)) * 255.0).roundToInt().coerceIn(0, 255)
            }
            out[idx] = (alpha shl 24) or (pixels[idx] and 0x00FFFFFF)

            val x = idx % w
            val y = idx / w
            if (x > 0) tryEnqueue(idx - 1)
            if (x + 1 < w) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - w)
            if (y + 1 < h) tryEnqueue(idx + w)
        }
        return out
    }

    fun featherAlphaEdges3x3(pixels: IntArray, w: Int, h: Int): IntArray {
        val out = pixels.copyOf()
        if (w <= 2 || h <= 2 || pixels.size != w * h) return out
        for (y in 1 until h - 1) {
            val rowOff = y * w
            for (x in 1 until w - 1) {
                val p = pixels[rowOff + x]
                val aC = (p ushr 24) and 0xFF
                if (aC == 0 || aC == 255) {
                    // Check if on alpha boundary before averaging
                    val aL = (pixels[rowOff + x - 1] ushr 24) and 0xFF
                    val aR = (pixels[rowOff + x + 1] ushr 24) and 0xFF
                    val aU = (pixels[rowOff - w + x] ushr 24) and 0xFF
                    val aD = (pixels[rowOff + w + x] ushr 24) and 0xFF
                    if (aL == aC && aR == aC && aU == aC && aD == aC) continue
                    val avg = (aC * 4 + aL + aR + aU + aD) ushr 3
                    out[rowOff + x] = (avg shl 24) or (p and 0x00FFFFFF)
                }
            }
        }
        return out
    }
}
