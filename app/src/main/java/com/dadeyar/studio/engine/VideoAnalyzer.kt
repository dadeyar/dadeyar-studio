package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

object VideoAnalyzer {

    data class KeyframesResult(
        val durationSec: Float,
        val base64Jpegs: List<String>,
        val thumbnailPath: String
    )

    suspend fun extractKeyframesForAnalysis(
        context: Context,
        videoUri: Uri,
        count: Int = 4,
        thumbnailOutFile: File? = null
    ): Result<KeyframesResult> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
            val durSec = (durMs / 1000f).coerceAtLeast(1f)
            val frames = mutableListOf<String>()
            var savedThumbPath = ""

            for (i in 0 until count) {
                val frac = (i + 0.5f) / count.toFloat()
                val timeUs = (durMs * frac * 1000f).toLong().coerceAtLeast(0L)
                val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                val scaled = scaleBitmapMaxWidth(bmp, 480)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
                frames.add(Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP))

                if (thumbnailOutFile != null && savedThumbPath.isBlank() && i == count / 2) {
                    thumbnailOutFile.parentFile?.mkdirs()
                    FileOutputStream(thumbnailOutFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    savedThumbPath = thumbnailOutFile.absolutePath
                }

                if (scaled !== bmp) scaled.recycle()
                bmp.recycle()
            }

            if (frames.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("امکان استخراج فریم از این ویدئوی نمونه وجود ندارد."))
            }
            Result.success(KeyframesResult(durationSec = durSec, base64Jpegs = frames, thumbnailPath = savedThumbPath))
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در خواندن ویدئوی نمونه: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun getVideoDurationSec(context: Context, videoUri: Uri): Float = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (durMs / 1000f).coerceAtLeast(0f)
        } catch (_: Exception) {
            0f
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun trimWavFile(inWav: File, outWav: File, startSec: Float, durationSec: Float): Result<Float> {
        return runCatching {
            val wav = WavUtils.readWav(inWav)
            val mono = WavUtils.toMono44100(wav)
            val startIdx = (startSec.coerceAtLeast(0f) * 44100f).roundToInt().coerceIn(0, mono.size)
            val len = (durationSec.coerceAtLeast(1f) * 44100f).roundToInt()
            val endIdx = min(mono.size, startIdx + len)
            require(endIdx > startIdx) { "بازه زمانی انتخابی برای برش صدا نامعتبر است." }
            val slice = mono.copyOfRange(startIdx, endIdx)
            WavUtils.writeWav(outWav, WavUtils.normalizeAndSoftLimit(slice), sampleRate = 44100, channels = 1)
            slice.size / 44100f
        }
    }

    /**
     * Downsamples a WAV file to compact 16kHz mono WAV for fast Gemini multimodal upload.
     */
    fun downsampleWavTo16k(inWav: File, outWav: File, maxSeconds: Float = 120f): Result<File> {
        return runCatching {
            val wav = WavUtils.readWav(inWav)
            val mono44k = WavUtils.toMono44100(wav)
            val maxSamples44k = min(mono44k.size, (maxSeconds * 44100f).roundToInt())
            val ratio = 44100.0 / 16000.0
            val outLen = (maxSamples44k / ratio).roundToInt().coerceAtLeast(1)
            val out = ShortArray(outLen) { i ->
                val srcIdx = (i * ratio).roundToInt().coerceIn(0, maxSamples44k - 1)
                mono44k[srcIdx]
            }
            WavUtils.writeWav(outWav, out, sampleRate = 16000, channels = 1)
            outWav
        }
    }

    private fun scaleBitmapMaxWidth(src: Bitmap, maxW: Int): Bitmap {
        if (src.width <= maxW) return src
        val ratio = maxW.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxW, h, true)
    }
}
