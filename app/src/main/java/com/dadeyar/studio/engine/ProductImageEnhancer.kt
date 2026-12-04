package com.dadeyar.studio.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.dadeyar.studio.data.AspectRatio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ProductImageEnhancer {

    /**
     * Generates the proven Blue-Lady multi-angle studio commercial product prompt for Google Flow.
     */
    fun buildFlowProductStudioPrompt(
        productName: String,
        angleCount: Int,
        aspectRatio: AspectRatio,
        environmentPromptEn: String = ""
    ): String {
        val cleanName = productName.trim().ifBlank { "the product" }
        val angleIntro = if (angleCount > 1) {
            "These $angleCount uploaded photos show the exact same real product ($cleanName) from different angles."
        } else {
            "This uploaded photo shows the real product ($cleanName)."
        }
        val sceneDesc = environmentPromptEn.trim().ifBlank {
            "placed cleanly on a round dark walnut table in a modern luxury bright apartment with soft sheer white curtains in the blurred background, warm golden morning sunlight coming from the left"
        }
        return "$angleIntro Keep this exact product completely unchanged — preserve its exact 3D shape, proportions, colors, logo, text, and label details 100% faithfully. Remove the home background completely and create a crisp commercial studio product photo (front three-quarter view) $sceneDesc. Format: ${aspectRatio.promptTag}, shallow depth of field, sharp legible label, ultra-high resolution."
    }

    suspend fun enhanceProductPhoto(
        context: Context,
        sourceUri: Uri,
        outFile: File,
        brightness: Float = 0.06f,
        contrast: Float = 1.14f,
        warmth: Float = 0.08f,
        saturation: Float = 1.12f,
        vignette: Float = 0.22f
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val raw = decodeScaledBitmap(context, sourceUri, maxSide = 1600)
                ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن تصویر محصول وجود ندارد."))
            val result = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)

            val satMatrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0.4f, 1.8f)) }
            val c = contrast.coerceIn(0.6f, 1.8f)
            val b = brightness.coerceIn(-0.4f, 0.4f) * 255f
            val t = (-0.5f * c + 0.5f) * 255f + b
            val rWarm = 1f + warmth.coerceIn(-0.3f, 0.3f) * 0.45f
            val bWarm = 1f - warmth.coerceIn(-0.3f, 0.3f) * 0.45f

            val toneMatrix = ColorMatrix(
                floatArrayOf(
                    c * rWarm, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c * bWarm, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            satMatrix.postConcat(toneMatrix)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(satMatrix)
            }
            canvas.drawBitmap(raw, 0f, 0f, paint)
            raw.recycle()

            if (vignette > 0.02f) {
                val cx = result.width / 2f
                val cy = result.height / 2f
                val radius = maxOf(result.width, result.height) * 0.72f
                val alpha = (vignette.coerceIn(0f, 0.7f) * 255).toInt().shl(24)
                val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, radius,
                        intArrayOf(0x00000000, 0x00000000, alpha),
                        floatArrayOf(0f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, result.width.toFloat(), result.height.toFloat(), vPaint)
            }

            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos ->
                result.compress(Bitmap.CompressFormat.JPEG, 94, fos)
            }
            result.recycle()
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در ارتقای تصویر محصول: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun copyUriToFile(context: Context, uri: Uri, outFile: File): Result<File> = withContext(Dispatchers.IO) {
        try {
            outFile.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { inp ->
                FileOutputStream(outFile).use { out -> inp.copyTo(out) }
            } ?: return@withContext Result.failure(IllegalArgumentException("فایل قابل خواندن نیست."))
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در کپی فایل: ${e.localizedMessage ?: "نامشخص"}", e))
        }
    }

    suspend fun saveImageToGallery(context: Context, imageFile: File, displayName: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!imageFile.exists()) return@withContext null
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DadeyarStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    imageFile.inputStream().use { inp -> inp.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        }

    internal fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / sample > maxSide || opts.outHeight / sample > maxSide) {
            sample *= 2
        }
        val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decOpts) }
    }
}
