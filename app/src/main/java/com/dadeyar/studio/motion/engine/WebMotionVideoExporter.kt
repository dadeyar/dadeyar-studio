package com.dadeyar.studio.motion.engine

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.resume

/**
 * Offscreen HTML/CSS/SVG frame renderer powering Motion Engine V2 on Android devices.
 * Renders deterministic `window.setTime(t)` frames inside an offline WebView (Vazirmatn bundled)
 * and feeds them directly into hardware H.264 MediaCodec + MediaMuxer.
 */
object WebMotionVideoExporter {

    private const val EOS_IDLE_TIMEOUT_MS = 2_500L
    private const val EOS_MAX_TOTAL_MS = 12_000L
    private const val WEBVIEW_LOAD_TIMEOUT_MS = 15_000L
    private const val EVAL_JS_TIMEOUT_MS = 3_000L

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun encodeAndMuxWebV2(
        context: Context,
        project: MotionProject,
        timeline: MotionTimeline,
        width: Int,
        height: Int,
        totalFrames: Int,
        fps: Int,
        audioFormat: MediaFormat,
        audioPackets: List<Pair<ByteArray, Pair<Long, Int>>>,
        rawVideoFiles: Map<String, File>,
        sceneOverlayImageFiles: Map<String, File>,
        outMp4: File,
        checkActive: () -> Unit,
        onFinalizing: () -> Unit = {},
        onVideoProgress: (Float) -> Unit
    ) {
        val safeTotalFrames = totalFrames.coerceAtLeast(1)
        val payloadJson = MotionV2PayloadBuilder.buildPayloadJson(project, timeline)

        val webView: WebView = withContext(Dispatchers.Main) {
            createAndLoadWebView(context, width, height, payloadJson, timeline, sceneOverlayImageFiles)
        }

        val frameProviders = mutableMapOf<String, RawVideoFrameProvider>()
        rawVideoFiles.forEach { (name, file) ->
            if (file.exists()) {
                runCatching { frameProviders[name] = RawVideoFrameProvider(file) }
            }
        }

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
            if (endOfStream) {
                runCatching { codec.signalEndOfInputStream() }
            }
            val startMs = System.currentTimeMillis()
            var lastActivityMs = startMs
            while (true) {
                checkActive()
                val outIdx = codec.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
                if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                    val now = System.currentTimeMillis()
                    if (now - lastActivityMs >= EOS_IDLE_TIMEOUT_MS || now - startMs >= EOS_MAX_TOTAL_MS) {
                        // Guard against Qualcomm/Android 15 encoders that never emit EOS flag on Surface input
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

        val frameBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val bitmapCanvas = Canvas(frameBitmap)
        val dstRect = Rect(0, 0, width, height)

        try {
            var lastBgKey = ""
            for (frame in 0 until safeTotalFrames) {
                checkActive()
                val t = frame.toFloat() / fps.toFloat()
                val activeEntry = timeline.entryAt(t)
                val vidKey = activeEntry?.scene?.rawVideoFileName ?: project.rawVideoFileName

                // Update talking-head raw background frame only when video is present
                if (vidKey != null && frameProviders.containsKey(vidKey)) {
                    val bgBmp = frameProviders[vidKey]?.getFrameAt(
                        timeSec = t + project.rawVideoStartSec,
                        highPrecision = false
                    )
                    if (bgBmp != null && !bgBmp.isRecycled) {
                        val b64 = bitmapToJpegDataUrl(bgBmp, maxDim = 960, quality = 74)
                        withContext(Dispatchers.Main) {
                            evalJs(webView, "window.setBgDataUrl(${JSONObject.quote(b64)});")
                        }
                        lastBgKey = vidKey
                    }
                } else if (lastBgKey.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        evalJs(webView, "window.setBgDataUrl('');")
                    }
                    lastBgKey = ""
                }

                // Advance deterministic timeline & paint frame on Main looper
                withContext(Dispatchers.Main) {
                    evalJs(webView, "window.setTime(${"%.4f".format(java.util.Locale.US, t)});")
                    waitVisualState(webView)
                    bitmapCanvas.drawColor(Color.BLACK)
                    webView.draw(bitmapCanvas)
                }

                val surfCanvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching { inputSurface.lockHardwareCanvas() }.getOrElse { inputSurface.lockCanvas(null) }
                } else {
                    inputSurface.lockCanvas(null)
                }
                try {
                    surfCanvas.drawBitmap(frameBitmap, null, dstRect, null)
                } finally {
                    inputSurface.unlockCanvasAndPost(surfCanvas)
                }

                drainEncoder(false)
                if (frame % 10 == 0 || frame == safeTotalFrames - 1) {
                    onVideoProgress((frame + 1).toFloat() / safeTotalFrames.toFloat())
                }
            }

            onFinalizing()
            drainEncoder(true)

            if (!muxerStarted || encodedFrameIdx == 0L) {
                throw IllegalStateException("کدک ویدئوی دستگاه فریمی تولید نکرد. لطفاً موتور کلاسیک (نسل ۱) را امتحان کنید.")
            }

            if (audioTrackIdx >= 0 && audioPackets.isNotEmpty()) {
                val aInfo = MediaCodec.BufferInfo()
                for ((bytes, meta) in audioPackets) {
                    checkActive()
                    val bb = ByteBuffer.wrap(bytes)
                    aInfo.set(0, bytes.size, meta.first, meta.second)
                    muxer.writeSampleData(audioTrackIdx, bb, aInfo)
                }
            }
        } finally {
            frameProviders.values.forEach { it.release() }
            runCatching { if (!frameBitmap.isRecycled) frameBitmap.recycle() }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
            withContext(Dispatchers.Main) {
                runCatching {
                    webView.stopLoading()
                    webView.destroy()
                }
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun createAndLoadWebView(
        context: Context,
        width: Int,
        height: Int,
        payloadJson: String,
        timeline: MotionTimeline,
        sceneOverlayImageFiles: Map<String, File>
    ): WebView {
        val wv = WebView(context.applicationContext)
        wv.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        wv.setBackgroundColor(Color.BLACK)
        wv.resumeTimers()
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            allowFileAccess = true
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_NO_CACHE
            useWideViewPort = false
            loadWithOverviewMode = false
            textZoom = 100
        }

        val wSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        wv.measure(wSpec, hSpec)
        wv.layout(0, 0, width, height)

        val loaded = withTimeoutOrNull(WEBVIEW_LOAD_TIMEOUT_MS) {
            suspendCancellableCoroutine<Unit> { cont ->
                wv.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val u = request?.url?.toString().orEmpty()
                        // Strictly offline renderer: block accidental external network calls
                        return if (u.startsWith("file:///android_asset/") || u.startsWith("data:") || u.startsWith("about:")) {
                            null
                        } else {
                            WebResourceResponse("text/plain", "utf-8", null)
                        }
                    }
                }
                wv.loadUrl("file:///android_asset/motion_v2/engine.html")
            }
        }
        if (loaded == null) {
            runCatching {
                wv.stopLoading()
                wv.destroy()
            }
            throw IllegalStateException("بارگذاری موتور گرافیکی آفلاین (WebView) بیش از حد طول کشید.")
        }

        // Pre-register any attached scene overlay images (AI-generated vintage illustrations or product photos)
        timeline.entries.forEachIndexed { idx, entry ->
            val ovName = entry.scene.mediaOverlay?.fileName ?: return@forEachIndexed
            val isVid = entry.scene.mediaOverlay?.isVideo == true
            if (isVid) return@forEachIndexed
            val f = sceneOverlayImageFiles[ovName] ?: return@forEachIndexed
            if (f.exists() && f.length() > 64) {
                val bmp = runCatching {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(f.absolutePath, opts)
                    var s = 1
                    while (opts.outWidth / s > 900 || opts.outHeight / s > 900) s *= 2
                    BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = s })
                }.getOrNull()
                if (bmp != null) {
                    val dataUrl = bitmapToJpegDataUrl(bmp, maxDim = 900, quality = 82)
                    bmp.recycle()
                    evalJs(wv, "window.setOverlayDataUrl($idx, ${JSONObject.quote(dataUrl)});")
                }
            }
        }

        val fallbackDensity = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val fitJs = """
            window.loadPayload(${JSONObject.quote(payloadJson)});
            (function() {
              const dpr = (window.devicePixelRatio && window.devicePixelRatio > 0) ? window.devicePixelRatio : $fallbackDensity;
              window.fitToViewport($width / dpr, $height / dpr);
              window.setTime(0);
            })();
        """.trimIndent()
        evalJs(wv, fitJs)
        // Allow fonts and initial layout to settle completely
        delay(220)
        waitVisualState(wv)
        return wv
    }

    private suspend fun evalJs(webView: WebView, script: String): String =
        withTimeoutOrNull(EVAL_JS_TIMEOUT_MS) {
            suspendCancellableCoroutine<String> { cont ->
                webView.evaluateJavascript(script) { result ->
                    if (cont.isActive) cont.resume(result ?: "")
                }
            }
        } ?: ""

    private suspend fun waitVisualState(webView: WebView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            suspendCancellableCoroutine<Unit> { cont ->
                val handler = Handler(Looper.getMainLooper())
                var done = false
                lateinit var timeoutRunnable: Runnable
                val finish = {
                    if (!done) {
                        done = true
                        handler.removeCallbacks(timeoutRunnable)
                        if (cont.isActive) cont.resume(Unit)
                    }
                }
                timeoutRunnable = Runnable { finish() }
                handler.postDelayed(timeoutRunnable, 28L)
                cont.invokeOnCancellation { handler.removeCallbacks(timeoutRunnable) }
                runCatching {
                    webView.postVisualStateCallback(System.nanoTime(), object : WebView.VisualStateCallback() {
                        override fun onComplete(requestId: Long) {
                            finish()
                        }
                    })
                }.onFailure {
                    finish()
                }
            }
        } else {
            delay(16)
        }
    }

    private fun bitmapToJpegDataUrl(src: Bitmap, maxDim: Int, quality: Int): String {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val scale = (maxDim.toFloat() / maxOf(w, h)).coerceAtMost(1f)
        val scaled = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(src, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
        } else src
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        if (scaled !== src) scaled.recycle()
        return "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }
}
