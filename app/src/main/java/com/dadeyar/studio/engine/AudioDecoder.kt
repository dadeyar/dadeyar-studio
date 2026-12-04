package com.dadeyar.studio.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteOrder
import kotlin.math.min

object AudioDecoder {

    suspend fun decodeUriToMono44100Wav(
        context: Context,
        uri: Uri,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "import_audio_${System.currentTimeMillis()}.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن فایل صوتی وجود ندارد."))

            decodeFileToMono44100Wav(tempFile, outWavFile)
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در وارد کردن فایل صوتی: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            tempFile.delete()
        }
    }

    fun decodeFileToMono44100Wav(inputFile: File, outWavFile: File): Result<Float> {
        runCatching {
            val wav = WavUtils.readWav(inputFile)
            val mono = WavUtils.normalizeAndSoftLimit(WavUtils.toMono44100(wav))
            WavUtils.writeWav(outWavFile, mono, sampleRate = 44100, channels = 1)
            val dur = WavUtils.getWavDurationSec(outWavFile)
            if (dur > 0.1f) return Result.success(dur)
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(inputFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return Result.failure(IllegalArgumentException("مسیر صوتی معتبری در این فایل یافت نشد."))
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = audioFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val decodedSamples = ArrayList<Short>(sampleRate * 10)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)!!
                        if (info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortCount = info.size / 2
                            val tmp = ShortArray(shortCount)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(tmp)
                            for (s in tmp) decodedSamples.add(s)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (decodedSamples.isEmpty()) {
                return Result.failure(IllegalStateException("فایل صوتی خالی است."))
            }

            val rawData = WavUtils.WavData(
                sampleRate = sampleRate,
                channels = channels.coerceAtLeast(1),
                samples = decodedSamples.toShortArray()
            )
            val mono44k = WavUtils.normalizeAndSoftLimit(WavUtils.toMono44100(rawData))
            WavUtils.writeWav(outWavFile, mono44k, sampleRate = 44100, channels = 1)
            val dur = WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(0.5f)
            return Result.success(min(dur, 180f))
        } catch (e: Exception) {
            return Result.failure(RuntimeException("خطا در رمزگشایی صوت: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
