package com.dadeyar.studio.motion.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.dadeyar.studio.engine.AudioDecoder
import com.dadeyar.studio.motion.model.BrandOutroConfig
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

class MotionVideoExporter(private val context: Context) {

    data class ExportResult(
        val fileName: String,
        val mediaUri: Uri?,
        val filePath: String,
        val durationSec: Float,
        val sizeBytes: Long
    )

    private data class EncodedPacket(
        val data: ByteArray,
        val presentationTimeUs: Long,
        val flags: Int
    )

    suspend fun exportToGallery(
        project: MotionProject,
        sceneAudioFiles: Map<String, File>,
        rawVideoFiles: Map<String, File> = emptyMap(),
        sceneOverlayImageFiles: Map<String, File> = emptyMap(),
        brandOutro: BrandOutroConfig = BrandOutroConfig(enabled = false),
        brandLogoBitmap: Bitmap? = null,
        alsoSaveLocalCopy: File? = null,
        saveToGallery: Boolean = true,
        audioSceneLeadOffsetSec: Float = 0.0f,
        postAudioPadSec: Float = 0.30f,
        onProgress: (Float, String) -> Unit
    ): Result<ExportResult> = withContext(Dispatchers.Default) {
        val tempFile = File(context.cacheDir, "motion_export_${System.currentTimeMillis()}.mp4")
        val rawAudioTemp = File(context.cacheDir, "raw_vid_audio_${System.currentTimeMillis()}.wav")
        try {
            val effectiveOutro = project.resolveBrandOutro(brandOutro)
            val renderScenes = ProjectSceneAssembler.assembleRenderScenes(project, effectiveOutro)
            if (renderScenes.isEmpty()) {
                tempFile.delete()
                return@withContext Result.failure(IllegalArgumentException("ابتدا حداقل یک سکانس به پروژه اضافه کنید."))
            }
            val audioDurations = sceneAudioFiles
                .mapValues { (_, file) -> com.dadeyar.studio.engine.WavUtils.readDurationSec(file) }
                .filterValues { it > 0.25f }
            val timeline = MotionTimeline.build(renderScenes, audioDurations, postAudioPadSec = postAudioPadSec)
            val totalDuration = timeline.totalDurationSec.coerceAtLeast(2.0f)
            val fps = 30
            val totalFrames = (totalDuration * fps).roundToInt().coerceAtLeast(30)

            val projectRawFile = project.rawVideoFileName?.let { rawVideoFiles[it] }
            val decodedRawAudio = if (projectRawFile != null && projectRawFile.exists() && project.rawVideoAudioVolume > 0.01f) {
                val dec = AudioDecoder.decodeFileToMono44100Wav(projectRawFile, rawAudioTemp)
                if (dec.isSuccess) rawAudioTemp else null
            } else null

            onProgress(0.05f, "میکس صدا و موسیقی پس‌زمینه...")
            coroutineContext.ensureActive()
            val mixedPcm = MotionAudioMixer.mixTimelineToStereo44100(
                timeline = timeline,
                bgmStyle = project.bgmStyle,
                bgmVolume = project.bgmVolume,
                sceneAudioFiles = sceneAudioFiles,
                rawVideoAudioFile = decodedRawAudio,
                rawVideoAudioVolume = project.rawVideoAudioVolume,
                customMusicRecipe = project.customMusicRecipe,
                audioSceneLeadOffsetSec = audioSceneLeadOffsetSec,
                enableSfx = project.enableSfx,
                defaultV2Style = project.v2Style
            )

            onProgress(0.15f, "فشرده‌سازی صوت AAC...")
            coroutineContext.ensureActive()
            val (audioFormat, audioPackets) = encodeAacAudio(mixedPcm) { coroutineContext.ensureActive() }

            val outW = project.aspectRatio.width
            val outH = project.aspectRatio.height
            coroutineContext.ensureActive()
            if (project.renderEngine == com.dadeyar.studio.motion.model.MotionRenderEngine.MODERN_WEB_V2) {
                onProgress(0.20f, "رندر مدرن نسل ۲ (${outW}×${outH})...")
                WebMotionVideoExporter.encodeAndMuxWebV2(
                    context = context,
                    project = project,
                    timeline = timeline,
                    width = outW,
                    height = outH,
                    totalFrames = totalFrames,
                    fps = fps,
                    audioFormat = audioFormat,
                    audioPackets = audioPackets.map { it.data to (it.presentationTimeUs to it.flags) },
                    rawVideoFiles = rawVideoFiles,
                    sceneOverlayImageFiles = sceneOverlayImageFiles,
                    outMp4 = tempFile,
                    checkActive = { coroutineContext.ensureActive() },
                    onFinalizing = { onProgress(0.94f, "نهایی‌سازی فایل MP4...") }
                ) { videoProg ->
                    val pct = (videoProg * 100).toInt().coerceIn(0, 99)
                    onProgress(0.20f + videoProg * 0.72f, "رندر مدرن $pct٪")
                }
            } else {
                onProgress(0.22f, "رندر سخت‌افزاری ویدئو (${outW}×${outH})...")
                encodeAndMuxVideo(
                    project = project,
                    timeline = timeline,
                    width = outW,
                    height = outH,
                    totalFrames = totalFrames,
                    fps = fps,
                    audioFormat = audioFormat,
                    audioPackets = audioPackets,
                    rawVideoFiles = rawVideoFiles,
                    sceneOverlayImageFiles = sceneOverlayImageFiles,
                    brandLogoBitmap = brandLogoBitmap,
                    outMp4 = tempFile,
                    checkActive = { coroutineContext.ensureActive() },
                    onFinalizing = { onProgress(0.94f, "نهایی‌سازی فایل MP4...") }
                ) { videoProg ->
                    val pct = (videoProg * 100).toInt().coerceIn(0, 99)
                    onProgress(0.22f + videoProg * 0.70f, "رندر فریم‌ها $pct٪")
                }
            }

            if (!tempFile.exists() || tempFile.length() < 1024L) {
                throw IllegalStateException("فایل MP4 خروجی خالی یا ناقص ساخته شد؛ لطفاً دوباره تلاش کنید یا موتور کلاسیک را انتخاب کنید.")
            }

            coroutineContext.ensureActive()
            onProgress(0.97f, "ذخیره در گالری تبلت...")
            val safeTitle = project.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifBlank { "DadeyarMotion" }
            val fileName = "${safeTitle}_${System.currentTimeMillis() / 1000}.mp4"
            val savedUri = if (saveToGallery) saveMp4ToGallery(tempFile, fileName) else null
            if (alsoSaveLocalCopy != null) {
                alsoSaveLocalCopy.parentFile?.mkdirs()
                tempFile.copyTo(alsoSaveLocalCopy, overwrite = true)
            }
            val size = tempFile.length()
            tempFile.delete()

            onProgress(1.0f, "تکمیل شد!")
            Result.success(
                ExportResult(
                    fileName = fileName,
                    mediaUri = savedUri,
                    filePath = alsoSaveLocalCopy?.absolutePath ?: "Movies/DadeyarStudio/$fileName",
                    durationSec = totalDuration,
                    sizeBytes = size
                )
            )
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (e: Exception) {
            tempFile.delete()
            com.dadeyar.studio.quality.StudioQualityMonitor.reportError(
                category = com.dadeyar.studio.quality.QualityReportCategory.MEDIA_RENDER,
                component = "MotionVideoExporter",
                title = "خطا در ساخت ویدئوی موشن‌گرافیک",
                throwable = e
            )
            Result.failure(RuntimeException("خطا در ساخت ویدئو: ${e.localizedMessage ?: "نامشخص"}", e))
        } finally {
            rawAudioTemp.delete()
        }
    }

    private fun encodeAacAudio(
        stereoSamples: ShortArray,
        checkActive: () -> Unit
    ): Pair<MediaFormat, List<EncodedPacket>> {
        val sampleRate = 44100
        val channels = 2
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val pcmBytes = ByteArray(stereoSamples.size * 2)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(stereoSamples)

        val packets = mutableListOf<EncodedPacket>()
        var outputFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        var offset = 0
        var eosSent = false
        var eosDone = false
        var totalSamplesFed = 0L

        while (!eosDone) {
            checkActive()
            if (!eosSent) {
                val inIdx = codec.dequeueInputBuffer(10_000)
                if (inIdx >= 0) {
                    val inBuf = codec.getInputBuffer(inIdx)!!
                    inBuf.clear()
                    if (offset >= pcmBytes.size) {
                        val ptsUs = totalSamplesFed * 1_000_000L / sampleRate
                        codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eosSent = true
                    } else {
                        val toWrite = minOf(inBuf.remaining(), pcmBytes.size - offset)
                        inBuf.put(pcmBytes, offset, toWrite)
                        val ptsUs = totalSamplesFed * 1_000_000L / sampleRate
                        codec.queueInputBuffer(inIdx, 0, toWrite, ptsUs, 0)
                        offset += toWrite
                        totalSamplesFed += (toWrite / (channels * 2)).toLong()
                    }
                }
            }

            val outIdx = codec.dequeueOutputBuffer(info, 10_000)
            when {
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> outputFormat = codec.outputFormat
                outIdx >= 0 -> {
                    val outBuf = codec.getOutputBuffer(outIdx)!!
                    if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                        val copy = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(copy)
                        packets.add(EncodedPacket(copy, info.presentationTimeUs, info.flags))
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eosDone = true
                }
            }
        }

        codec.stop()
        codec.release()
        return (outputFormat ?: format) to packets
    }

    private fun encodeAndMuxVideo(
        project: MotionProject,
        timeline: MotionTimeline,
        width: Int,
        height: Int,
        totalFrames: Int,
        fps: Int,
        audioFormat: MediaFormat,
        audioPackets: List<EncodedPacket>,
        rawVideoFiles: Map<String, File>,
        sceneOverlayImageFiles: Map<String, File>,
        brandLogoBitmap: Bitmap?,
        outMp4: File,
        checkActive: () -> Unit,
        onFinalizing: () -> Unit = {},
        onVideoProgress: (Float) -> Unit
    ) {
        val vFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 10_000_000)
            setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
            }
        }

        val renderer = MotionCanvasRenderer(context)
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(vFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackIdx = -1
        var audioTrackIdx = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        var encodedFrameIdx = 0L

        fun ensureMuxerStarted(format: MediaFormat) {
            if (!muxerStarted) {
                videoTrackIdx = muxer.addTrack(format)
                if (audioPackets.isNotEmpty()) {
                    audioTrackIdx = muxer.addTrack(audioFormat)
                }
                muxer.start()
                muxerStarted = true
            }
        }

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) runCatching { codec.signalEndOfInputStream() }
            val startMs = System.currentTimeMillis()
            var lastActivityMs = startMs
            while (true) {
                checkActive()
                val outIdx = codec.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                    val now = System.currentTimeMillis()
                    if (now - lastActivityMs >= 2_500L || now - startMs >= 12_000L) {
                        break
                    }
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    lastActivityMs = System.currentTimeMillis()
                    ensureMuxerStarted(codec.outputFormat)
                } else if (outIdx >= 0) {
                    lastActivityMs = System.currentTimeMillis()
                    val buf = codec.getOutputBuffer(outIdx)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                    if (buf != null && info.size > 0) {
                        if (!muxerStarted) {
                            runCatching { ensureMuxerStarted(codec.outputFormat) }
                        }
                        if (muxerStarted) {
                            buf.position(info.offset)
                            buf.limit(info.offset + info.size)
                            val frameInfo = MediaCodec.BufferInfo().apply {
                                set(0, info.size, encodedFrameIdx * 1_000_000L / fps, info.flags)
                            }
                            muxer.writeSampleData(videoTrackIdx, buf, frameInfo)
                            encodedFrameIdx++
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        val frameProviders = mutableMapOf<String, RawVideoFrameProvider>()
        rawVideoFiles.forEach { (name, file) ->
            if (file.exists()) {
                runCatching { frameProviders[name] = RawVideoFrameProvider(file) }
            }
        }
        val overlayBitmaps = mutableMapOf<String, Bitmap>()
        sceneOverlayImageFiles.forEach { (name, file) ->
            if (file.exists()) {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                    var s = 1
                    while (opts.outWidth / s > 1080 || opts.outHeight / s > 1080) s *= 2
                    BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = s })
                }.getOrNull()?.let { overlayBitmaps[name] = it }
            }
        }

        try {
            for (frame in 0 until totalFrames) {
                checkActive()
                val t = frame.toFloat() / fps.toFloat()
                val activeEntry = timeline.entryAt(t)
                val vidKey = activeEntry?.scene?.rawVideoFileName ?: project.rawVideoFileName
                val bgBmp = vidKey?.let { frameProviders[it] }?.getFrameAt(
                    timeSec = t + project.rawVideoStartSec,
                    highPrecision = true
                )
                val ov = activeEntry?.scene?.mediaOverlay
                val ovBmp = if (ov?.fileName != null && activeEntry != null) {
                    val localT = (t - activeEntry.startSec - ov.startOffsetSec).coerceAtLeast(0f)
                    if (ov.isVideo) {
                        frameProviders[ov.fileName]?.getFrameAt(localT, highPrecision = true)
                    } else {
                        overlayBitmaps[ov.fileName]
                    }
                } else null

                val canvas = inputSurface.lockHardwareCanvas()
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        project = project,
                        timeline = timeline,
                        timeSec = t,
                        backgroundFrame = bgBmp,
                        rawVideoDim = project.rawVideoDim,
                        brandLogoBitmap = brandLogoBitmap,
                        sceneOverlayBitmap = ovBmp
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(false)
                if (frame % 15 == 0 || frame == totalFrames - 1) {
                    onVideoProgress((frame + 1).toFloat() / totalFrames.toFloat())
                }
            }
            onFinalizing()
            drainEncoder(true)

            if (!muxerStarted || encodedFrameIdx == 0L) {
                throw IllegalStateException("کدک ویدئوی دستگاه فریمی تولید نکرد.")
            }

            if (audioTrackIdx >= 0 && audioPackets.isNotEmpty()) {
                val aInfo = MediaCodec.BufferInfo()
                for (pkt in audioPackets) {
                    checkActive()
                    val bb = ByteBuffer.wrap(pkt.data)
                    aInfo.set(0, pkt.data.size, pkt.presentationTimeUs, pkt.flags)
                    muxer.writeSampleData(audioTrackIdx, bb, aInfo)
                }
            }
        } finally {
            frameProviders.values.forEach { it.release() }
            overlayBitmaps.values.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun saveMp4ToGallery(sourceMp4: File, displayName: String): Uri? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DadeyarStudio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            sourceMp4.inputStream().use { inp -> inp.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
