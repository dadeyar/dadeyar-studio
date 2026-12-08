package com.dadeyar.studio.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Constant-memory streaming audio extractor & resampler.
 * Decodes arbitrarily large (>20MB / multi-hundred MB) video or audio files directly to 44.1kHz mono PCM WAV
 * without holding decoded sample arrays in JVM heap.
 */
object AudioDecoder {

    private class StreamingMono44kResampler(
        private var srcSampleRate: Int,
        private var srcChannels: Int,
        private val outStream: BufferedOutputStream
    ) {
        private var step = srcSampleRate.coerceAtLeast(1).toDouble() / 44100.0
        private var nextOutPosInSrc = 0.0
        private var globalFrameIndex = 0L
        private var prevMono: Short = 0
        private var hasPrev = false

        var outSampleCount: Long = 0L
            private set
        var maxAbs: Int = 0
            private set

        private val outBuf = ByteArray(16384)
        private val outBb = ByteBuffer.wrap(outBuf).order(ByteOrder.LITTLE_ENDIAN)
        private var outBytePos = 0

        fun updateFormat(newSampleRate: Int, newChannels: Int) {
            if (newSampleRate > 0) {
                srcSampleRate = newSampleRate
                step = srcSampleRate.toDouble() / 44100.0
            }
            if (newChannels > 0) {
                srcChannels = newChannels
            }
        }

        fun feedLePcm16(pcmBytes: ByteArray, validBytes: Int) {
            val ch = srcChannels.coerceAtLeast(1)
            val frameBytes = ch * 2
            val frames = validBytes / frameBytes
            val bb = ByteBuffer.wrap(pcmBytes, 0, validBytes).order(ByteOrder.LITTLE_ENDIAN)

            for (f in 0 until frames) {
                val base = f * frameBytes
                val mono: Short = if (ch == 1) {
                    bb.getShort(base)
                } else {
                    var sum = 0
                    for (c in 0 until ch) {
                        sum += bb.getShort(base + c * 2).toInt()
                    }
                    (sum / ch).toShort()
                }

                if (srcSampleRate == 44100) {
                    emitSample(mono)
                } else {
                    val currDouble = globalFrameIndex.toDouble()
                    while (nextOutPosInSrc <= currDouble + 1e-9) {
                        val s = if (!hasPrev || globalFrameIndex == 0L) {
                            mono
                        } else {
                            val frac = (nextOutPosInSrc - (globalFrameIndex - 1L).toDouble()).coerceIn(0.0, 1.0)
                            val interp = prevMono * (1.0 - frac) + mono * frac
                            interp.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                        emitSample(s)
                        nextOutPosInSrc += step
                    }
                    prevMono = mono
                    hasPrev = true
                    globalFrameIndex++
                }
            }
        }

        private fun emitSample(s: Short) {
            val a = abs(s.toInt())
            if (a > maxAbs) maxAbs = a
            if (outBytePos + 2 > outBuf.size) {
                outStream.write(outBuf, 0, outBytePos)
                outBytePos = 0
            }
            outBb.putShort(outBytePos, s)
            outBytePos += 2
            outSampleCount++
        }

        fun flush() {
            if (outBytePos > 0) {
                outStream.write(outBuf, 0, outBytePos)
                outBytePos = 0
            }
            outStream.flush()
        }
    }

    suspend fun decodeUriToMono44100Wav(
        context: Context,
        uri: Uri,
        outWavFile: File
    ): Result<Float> = withContext(Dispatchers.IO) {
        var tempFile: File? = null
        try {
            // 1) Inspect only first 12 bytes to detect raw WAV inputs without copying large MP4s.
            val isRiffWave = context.contentResolver.openInputStream(uri)?.use { inp ->
                val hdr = ByteArray(12)
                var total = 0
                while (total < 12) {
                    val r = inp.read(hdr, total, 12 - total)
                    if (r <= 0) break
                    total += r
                }
                total == 12 &&
                    String(hdr, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                    String(hdr, 8, 4, Charsets.US_ASCII) == "WAVE"
            } ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن فایل ویدئو/صوتی وجود ندارد."))

            if (isRiffWave) {
                val tmp = File(context.cacheDir, "import_wav_${System.currentTimeMillis()}.wav").also { tempFile = it }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output, bufferSize = 64 * 1024) }
                } ?: return@withContext Result.failure(IllegalArgumentException("امکان خواندن فایل صوتی وجود ندارد."))
                val wavHdr = WavUtils.readWavHeader(tmp)
                if (wavHdr != null && wavHdr.bitsPerSample == 16) {
                    return@withContext streamConvertWavToMono44100(tmp, wavHdr, outWavFile)
                }
            }

            // 2) Try MediaExtractor directly on the content:// Uri — zero temp file duplication for large videos!
            val extractor = MediaExtractor()
            var directOk = false
            try {
                extractor.setDataSource(context, uri, null)
                directOk = true
            } catch (_: Exception) {
                runCatching { extractor.release() }
            }

            if (directOk) {
                return@withContext decodeExtractorToMono44100Wav(extractor, outWavFile)
            }

            // 3) Fallback for custom ContentProviders that disallow file-descriptor seeking
            val fallbackTmp = File(context.cacheDir, "import_media_${System.currentTimeMillis()}.tmp").also { tempFile = it }
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(fallbackTmp).use { output -> input.copyTo(output, bufferSize = 64 * 1024) }
            } ?: return@withContext Result.failure(IllegalArgumentException("امکان دسترسی به فایل انتخاب‌شده وجود ندارد."))
            val fbExtractor = MediaExtractor()
            fbExtractor.setDataSource(fallbackTmp.absolutePath)
            decodeExtractorToMono44100Wav(fbExtractor, outWavFile)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(RuntimeException("خطا در استخراج صوت ویدئو/صوت: ${t.localizedMessage ?: t.javaClass.simpleName}", t))
        } finally {
            tempFile?.delete()
        }
    }

    fun decodeFileToMono44100Wav(inputFile: File, outWavFile: File): Result<Float> {
        val wavHdr = WavUtils.readWavHeader(inputFile)
        if (wavHdr != null && wavHdr.bitsPerSample == 16) {
            val wavRes = streamConvertWavToMono44100(inputFile, wavHdr, outWavFile)
            if (wavRes.isSuccess) return wavRes
        }

        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(inputFile.absolutePath)
            decodeExtractorToMono44100Wav(extractor, outWavFile)
        } catch (t: Throwable) {
            runCatching { extractor.release() }
            if (t is CancellationException) throw t
            Result.failure(RuntimeException("خطا در رمزگشایی صوت: ${t.localizedMessage ?: t.javaClass.simpleName}", t))
        }
    }

    private fun streamConvertWavToMono44100(
        inWav: File,
        hdr: WavUtils.WavHeaderInfo,
        outWavFile: File
    ): Result<Float> {
        val parent = outWavFile.parentFile ?: File(".")
        parent.mkdirs()
        val rawPcm = File(parent, "wav_pcm_${System.currentTimeMillis()}.raw")
        return try {
            var sampleCount = 0L
            var maxAbs = 0
            BufferedOutputStream(FileOutputStream(rawPcm), 32 * 1024).use { bos ->
                val resampler = StreamingMono44kResampler(hdr.sampleRate, hdr.channels, bos)
                RandomAccessFile(inWav, "r").use { raf ->
                    raf.seek(hdr.dataOffset)
                    val chunkSize = 32 * 1024
                    val buf = ByteArray(chunkSize)
                    var remaining = hdr.dataSize
                    val frameBytes = (hdr.channels.coerceAtLeast(1) * 2)
                    while (remaining >= frameBytes) {
                        val maxToRead = min(buf.size.toLong(), remaining).toInt()
                        val alignedToRead = maxToRead - (maxToRead % frameBytes)
                        if (alignedToRead <= 0) break
                        val n = raf.read(buf, 0, alignedToRead)
                        if (n <= 0) break
                        val valid = n - (n % frameBytes)
                        if (valid > 0) {
                            resampler.feedLePcm16(buf, valid)
                        }
                        remaining -= n.toLong()
                    }
                }
                resampler.flush()
                sampleCount = resampler.outSampleCount
                maxAbs = resampler.maxAbs
            }
            if (sampleCount <= 0L) {
                return Result.failure(IllegalStateException("فایل صوتی خالی است."))
            }
            WavUtils.normalizeStreamingPcmFileToWav(rawPcm, sampleCount, maxAbs, outWavFile, sampleRate = 44100)
            Result.success(WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(0.5f))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(RuntimeException("خطا در تبدیل فایل WAV: ${t.localizedMessage ?: "نامشخص"}", t))
        } finally {
            rawPcm.delete()
        }
    }

    private fun decodeExtractorToMono44100Wav(
        extractor: MediaExtractor,
        outWavFile: File
    ): Result<Float> {
        var codec: MediaCodec? = null
        val parent = outWavFile.parentFile ?: File(".")
        parent.mkdirs()
        val rawPcm = File(parent, "dec_pcm_${System.currentTimeMillis()}.raw")
        try {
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
            val sampleRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(audioFormat, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var outSampleCount = 0L
            var maxAbs = 0
            var pcmCopyBuf = ByteArray(16384)

            BufferedOutputStream(FileOutputStream(rawPcm), 32 * 1024).use { bos ->
                val resampler = StreamingMono44kResampler(sampleRate, channels, bos)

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
                            val sr = if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            } else sampleRate
                            val ch = if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            } else channels
                            resampler.updateFormat(sr, ch)
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)!!
                            if (info.size > 0) {
                                if (pcmCopyBuf.size < info.size) {
                                    pcmCopyBuf = ByteArray(info.size)
                                }
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                outBuf.get(pcmCopyBuf, 0, info.size)
                                val even = info.size and 0x7FFFFFFE
                                if (even > 0) {
                                    resampler.feedLePcm16(pcmCopyBuf, even)
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }

                resampler.flush()
                outSampleCount = resampler.outSampleCount
                maxAbs = resampler.maxAbs
            }

            if (outSampleCount <= 0L) {
                return Result.failure(IllegalStateException("فایل صوتی خالی است."))
            }

            WavUtils.normalizeStreamingPcmFileToWav(rawPcm, outSampleCount, maxAbs, outWavFile, sampleRate = 44100)
            val dur = WavUtils.getWavDurationSec(outWavFile).coerceAtLeast(0.5f)
            return Result.success(dur)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            return Result.failure(RuntimeException("خطا در رمزگشایی صوت: ${t.localizedMessage ?: t.javaClass.simpleName}", t))
        } finally {
            rawPcm.delete()
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
