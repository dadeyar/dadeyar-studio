package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SegmentationMask
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Offline on-device human subject segmentation & perspective background compositor
 * using bundled ML Kit Selfie Segmentation (zero Google Play Services needed).
 */
object SubjectCompositor {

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
        try {
            val subjectRaw = ProductImageEnhancer.decodeScaledBitmap(context, subjectUri, maxSide = 1280)
                ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر سوژه وجود ندارد."))
            val bgRaw = ProductImageEnhancer.decodeScaledBitmap(context, backgroundUri, maxSide = 1440)
                ?: run {
                    subjectRaw.recycle()
                    return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر پس‌زمینه وجود ندارد."))
                }

            val subjectArgb = subjectRaw.copy(Bitmap.Config.ARGB_8888, true)
            if (subjectRaw !== subjectArgb) subjectRaw.recycle()

            val cutout = runCatching {
                val mask = runMlKitSegmentation(subjectArgb)
                applySegmentationMask(subjectArgb, mask, featherThreshold)
            }.getOrElse {
                subjectArgb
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
        }
    }

    private suspend fun runMlKitSegmentation(bitmap: Bitmap): SegmentationMask =
        suspendCancellableCoroutine { cont ->
            val options = SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build()
            val segmenter = Segmentation.getClient(options)
            val image = InputImage.fromBitmap(bitmap, 0)
            segmenter.process(image)
                .addOnSuccessListener { mask ->
                    runCatching { segmenter.close() }
                    if (cont.isActive) cont.resume(mask)
                }
                .addOnFailureListener { err ->
                    runCatching { segmenter.close() }
                    if (cont.isActive) cont.resumeWithException(err)
                }
        }

    private fun applySegmentationMask(source: Bitmap, mask: SegmentationMask, threshold: Float): Bitmap {
        val w = source.width
        val h = source.height
        val mw = mask.width
        val mh = mask.height
        val buf = mask.buffer
        buf.rewind()
        val confidences = FloatArray(mw * mh)
        for (i in confidences.indices) {
            confidences[i] = buf.float
        }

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
}
