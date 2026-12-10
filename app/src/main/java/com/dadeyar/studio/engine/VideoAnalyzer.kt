package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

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
                val scaled = scaleBitmapMaxWidth(bmp, 720)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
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
            val hdr = WavUtils.readWavHeader(inWav)
                ?: throw IllegalArgumentException("فایل WAV معتبر نیست.")
            val ch = hdr.channels.coerceAtLeast(1)
            val frameBytes = ch * 2
            val totalFrames = hdr.dataSize / frameBytes.toLong()
            val startFrame = (startSec.coerceAtLeast(0f).toDouble() * hdr.sampleRate)
                .roundToLong().coerceIn(0L, totalFrames)
            val desiredFrames = (durationSec.coerceAtLeast(1f).toDouble() * hdr.sampleRate).roundToLong()
            val framesToRead = min(totalFrames - startFrame, desiredFrames).toInt()
            require(framesToRead > 0) { "بازه زمانی انتخابی برای برش صدا نامعتبر است." }

            val bytesToRead = framesToRead * frameBytes
            val rawBytes = ByteArray(bytesToRead)
            RandomAccessFile(inWav, "r").use { raf ->
                raf.seek(hdr.dataOffset + startFrame * frameBytes.toLong())
                raf.readFully(rawBytes)
            }
            val shorts = ShortArray(bytesToRead / 2)
            ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
            val mono44k = WavUtils.toMono44100(WavUtils.WavData(hdr.sampleRate, ch, shorts))
            WavUtils.writeWav(outWav, WavUtils.normalizeAndSoftLimit(mono44k), sampleRate = 44100, channels = 1)
            mono44k.size / 44100f
        }
    }

    /**
     * Streams & downsamples a WAV file to compact 16kHz mono WAV for fast STT / multimodal upload.
     */
    fun downsampleWavTo16k(inWav: File, outWav: File, maxSeconds: Float = 300f): Result<File> {
        return runCatching {
            val hdr = WavUtils.readWavHeader(inWav)
                ?: throw IllegalArgumentException("فایل WAV معتبر نیست.")
            val ch = hdr.channels.coerceAtLeast(1)
            val frameBytes = ch * 2
            val totalFrames = hdr.dataSize / frameBytes.toLong()
            val maxFrames = min(totalFrames, (maxSeconds.coerceAtLeast(1f).toDouble() * hdr.sampleRate).roundToLong())
            require(maxFrames > 0L) { "فایل صوتی خالی است." }

            outWav.parentFile?.mkdirs()
            val ratio = hdr.sampleRate.toDouble() / 16000.0
            var nextOutPos = 0.0
            var globalIdx = 0L
            var prevMono: Short = 0
            var hasPrev = false
            var outSampleCount = 0L

            BufferedOutputStream(FileOutputStream(outWav), 32 * 1024).use { bos ->
                bos.write(WavUtils.buildWavHeaderBytes(0L, sampleRate = 16000, channels = 1))
                val outBuf = ByteArray(16384)
                val outBb = ByteBuffer.wrap(outBuf).order(ByteOrder.LITTLE_ENDIAN)
                var outPos = 0

                RandomAccessFile(inWav, "r").use { raf ->
                    raf.seek(hdr.dataOffset)
                    val readBuf = ByteArray(32 * 1024)
                    val readBb = ByteBuffer.wrap(readBuf).order(ByteOrder.LITTLE_ENDIAN)
                    var remainingBytes = maxFrames * frameBytes.toLong()

                    while (remainingBytes >= frameBytes) {
                        val maxToRead = min(readBuf.size.toLong(), remainingBytes).toInt()
                        val aligned = maxToRead - (maxToRead % frameBytes)
                        if (aligned <= 0) break
                        val n = raf.read(readBuf, 0, aligned)
                        if (n <= 0) break
                        val validFrames = n / frameBytes
                        for (f in 0 until validFrames) {
                            val base = f * frameBytes
                            val mono: Short = if (ch == 1) {
                                readBb.getShort(base)
                            } else {
                                var sum = 0
                                for (c in 0 until ch) sum += readBb.getShort(base + c * 2).toInt()
                                (sum / ch).toShort()
                            }
                            while (nextOutPos <= globalIdx.toDouble() + 1e-9) {
                                val s = if (!hasPrev || globalIdx == 0L) {
                                    mono
                                } else {
                                    val frac = (nextOutPos - (globalIdx - 1L).toDouble()).coerceIn(0.0, 1.0)
                                    (prevMono * (1.0 - frac) + mono * frac)
                                        .roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                }
                                if (outPos + 2 > outBuf.size) {
                                    bos.write(outBuf, 0, outPos)
                                    outPos = 0
                                }
                                outBb.putShort(outPos, s)
                                outPos += 2
                                outSampleCount++
                                nextOutPos += ratio
                            }
                            prevMono = mono
                            hasPrev = true
                            globalIdx++
                        }
                        remainingBytes -= (validFrames * frameBytes).toLong()
                    }
                }
                if (outPos > 0) bos.write(outBuf, 0, outPos)
            }

            // Patch exact data size in WAV header
            val actualDataBytes = (outSampleCount * 2L).coerceAtMost(0xFFFFFFFEL - 36L).toInt()
            val patch = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            RandomAccessFile(outWav, "rw").use { raf ->
                raf.seek(4L)
                patch.clear(); patch.putInt(36 + actualDataBytes)
                raf.write(patch.array())
                raf.seek(40L)
                patch.clear(); patch.putInt(actualDataBytes)
                raf.write(patch.array())
            }
            outWav
        }
    }

    suspend fun encodeImageFileForVision(file: File, maxWidth: Int = 720): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 64) { "فایل تصویر یافت نشد." }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val sampleSize = computeSampleSize(opts.outWidth, opts.outHeight, maxWidth)
            val decOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, decOpts)
                ?: error("فایل تصویر قابل خواندن نیست.")
            val scaled = scaleBitmapMaxWidth(bmp, maxWidth)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
            if (scaled !== bmp) scaled.recycle()
            bmp.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        }
    }

    private fun computeSampleSize(srcW: Int, srcH: Int, targetW: Int): Int {
        var sample = 1
        val maxSide = maxOf(srcW, srcH)
        while (maxSide / (sample * 2) >= targetW) {
            sample *= 2
        }
        return sample
    }

    private fun scaleBitmapMaxWidth(src: Bitmap, maxW: Int): Bitmap {
        if (src.width <= maxW) return src
        val ratio = maxW.toFloat() / src.width.toFloat()
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, maxW, h, true)
    }
}
