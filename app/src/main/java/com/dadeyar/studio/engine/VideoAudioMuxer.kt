package com.dadeyar.studio.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlin.math.min

/**
 * Fast hardware AAC encoder + zero-reencode video stream muxer for Auto-Dub output.
 */
object VideoAudioMuxer {

    suspend fun muxVideoWithDubbedWav(
        context: Context,
        sourceVideoUri: Uri,
        dubbedWavFile: File,
        outMp4File: File
    ): Result<File> = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var audioEncoder: MediaCodec? = null
        var tempConvertedWav: File? = null
        try {
            var sourceWavForMux = dubbedWavFile
            var hdr = WavUtils.readWavHeader(sourceWavForMux)
            if (hdr == null || hdr.bitsPerSample != 16 || hdr.sampleRate != 44100 || hdr.channels != 1) {
                val conv = File(outMp4File.parentFile ?: File("."), "mux_44k_${System.currentTimeMillis()}.wav")
                tempConvertedWav = conv
                AudioDecoder.decodeFileToMono44100Wav(dubbedWavFile, conv).getOrThrow()
                sourceWavForMux = conv
                hdr = WavUtils.readWavHeader(sourceWavForMux)
                    ?: throw IllegalStateException("فرمت فایل صوتی دوبله معتبر نیست.")
            }

            extractor.setDataSource(context, sourceVideoUri, null)
            var videoTrackIndex = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    videoTrackIndex = i
                    videoFormat = fmt
                    break
                }
            }
            if (videoTrackIndex < 0 || videoFormat == null) {
                return@withContext Result.failure(IllegalArgumentException("ترک تصویری در ویدئوی انتخابی یافت نشد."))
            }

            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 44100, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            val encodedAudioPackets = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var encodedAudioFormat: MediaFormat? = null
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var totalSamplesFed = 0L
            var remainingAudioBytes = hdr.dataSize
            val streamChunk = ByteArray(16384)

            RandomAccessFile(sourceWavForMux, "r").use { raf ->
                raf.seek(hdr.dataOffset)
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = audioEncoder.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = audioEncoder.getInputBuffer(inIdx)!!
                            inBuf.clear()
                            if (remainingAudioBytes <= 1L) {
                                val ptsUs = totalSamplesFed * 1_000_000L / 44100L
                                audioEncoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val want = min(min(inBuf.remaining(), streamChunk.size).toLong(), remainingAudioBytes).toInt() and 0x7FFFFFFE
                                val read = if (want > 0) raf.read(streamChunk, 0, want) else -1
                                if (read <= 1) {
                                    val ptsUs = totalSamplesFed * 1_000_000L / 44100L
                                    audioEncoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    val even = read and 0x7FFFFFFE
                                    inBuf.put(streamChunk, 0, even)
                                    val ptsUs = totalSamplesFed * 1_000_000L / 44100L
                                    audioEncoder.queueInputBuffer(inIdx, 0, even, ptsUs, 0)
                                    remainingAudioBytes -= read.toLong()
                                    totalSamplesFed += (even / 2)
                                }
                            }
                        }
                    }
                    val outIdx = audioEncoder.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            encodedAudioFormat = audioEncoder.outputFormat
                        }
                        outIdx >= 0 -> {
                            val outBuf = audioEncoder.getOutputBuffer(outIdx)!!
                            if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                                val packet = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.get(packet)
                                val copyInfo = MediaCodec.BufferInfo().apply {
                                    set(0, info.size, info.presentationTimeUs, info.flags)
                                }
                                encodedAudioPackets.add(packet to copyInfo)
                            }
                            audioEncoder.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            }

            if (encodedAudioFormat == null) {
                return@withContext Result.failure(IllegalStateException("انکود صوت AAC تکمیل نشد."))
            }

            outMp4File.parentFile?.mkdirs()
            muxer = MediaMuxer(outMp4File.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxVideoTrack = muxer.addTrack(videoFormat)
            val muxAudioTrack = muxer.addTrack(encodedAudioFormat)
            muxer.start()

            extractor.selectTrack(videoTrackIndex)
            val maxInputHint = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 0
            val vBufSize = maxInputHint.coerceIn(2 * 1024 * 1024, 4 * 1024 * 1024)
            val vBuf = ByteBuffer.allocate(vBufSize)
            val vInfo = MediaCodec.BufferInfo()
            var maxVideoPtsUs = 0L
            var prevVideoPtsUs = -1L
            var lastVideoStepUs = 41_667L
            while (true) {
                val sampleSize = extractor.readSampleData(vBuf, 0)
                if (sampleSize < 0) break
                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                if (prevVideoPtsUs >= 0L && ptsUs > prevVideoPtsUs) {
                    lastVideoStepUs = (ptsUs - prevVideoPtsUs).coerceIn(10_000L, 120_000L)
                }
                prevVideoPtsUs = ptsUs
                if (ptsUs > maxVideoPtsUs) maxVideoPtsUs = ptsUs
                vInfo.offset = 0
                vInfo.size = sampleSize
                vInfo.presentationTimeUs = ptsUs
                vInfo.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(muxVideoTrack, vBuf, vInfo)
                extractor.advance()
            }

            val formatDurationUs = if (videoFormat.containsKey(MediaFormat.KEY_DURATION)) {
                videoFormat.getLong(MediaFormat.KEY_DURATION).takeIf { it > 0L }
            } else null
            val maxAudioEndUs = maxOf(formatDurationUs ?: 0L, maxVideoPtsUs + lastVideoStepUs)
                .takeIf { it > 0L } ?: Long.MAX_VALUE

            for ((bytes, aInfo) in encodedAudioPackets) {
                if (aInfo.presentationTimeUs > maxAudioEndUs) break
                muxer.writeSampleData(muxAudioTrack, ByteBuffer.wrap(bytes), aInfo)
            }

            muxer.stop()
            Result.success(outMp4File)
        } catch (e: Exception) {
            Result.failure(RuntimeException("خطا در ترکیب ویدئو و صدای دوبله: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            tempConvertedWav?.delete()
            runCatching { audioEncoder?.stop() }
            runCatching { audioEncoder?.release() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun saveVideoToGallery(context: Context, mp4File: File, displayName: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!mp4File.exists()) return@withContext null
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "$displayName.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DadeyarStudio")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    mp4File.inputStream().use { inp -> inp.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        }

    suspend fun saveAudioToGallery(context: Context, wavFile: File, displayName: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!wavFile.exists()) return@withContext null
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$displayName.wav")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/DadeyarStudio")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    wavFile.inputStream().use { inp -> inp.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } catch (_: Exception) {
                resolver.delete(uri, null, null)
                null
            }
        }
}
