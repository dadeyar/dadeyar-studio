package com.dadeyar.studio.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.dadeyar.studio.motion.engine.MotionV2PayloadBuilder
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionTimeline
import org.json.JSONObject
import java.util.Locale

/**
 * Live offline HTML/CSS/SVG preview widget rendering the exact same Motion Engine V2
 * templates that `WebMotionVideoExporter` encodes into MP4.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebMotionPreviewBox(
    project: MotionProject,
    timeline: MotionTimeline,
    playTimeSec: Float,
    modifier: Modifier = Modifier
) {
    val payloadJson = remember(project, timeline) {
        MotionV2PayloadBuilder.buildPayloadJson(project, timeline)
    }
    var pageReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    LaunchedEffect(pageReady, payloadJson) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady) return@LaunchedEffect
        val js = """
            window.loadPayload(${JSONObject.quote(payloadJson)});
            window.fitToViewport(window.innerWidth, window.innerHeight);
            window.setTime(${"%.3f".format(Locale.US, playTimeSec)});
        """.trimIndent()
        wv.evaluateJavascript(js, null)
    }

    LaunchedEffect(pageReady, playTimeSec) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!pageReady) return@LaunchedEffect
        wv.evaluateJavascript(
            "window.setTime(${"%.3f".format(Locale.US, playTimeSec)});",
            null
        )
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    allowFileAccess = true
                    allowContentAccess = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    textZoom = 100
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                        view?.evaluateJavascript(
                            "window.loadPayload(${JSONObject.quote(payloadJson)}); window.fitToViewport(window.innerWidth, window.innerHeight);",
                            null
                        )
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val u = request?.url?.toString().orEmpty()
                        return if (u.startsWith("file:///android_asset/") || u.startsWith("data:") || u.startsWith("about:")) {
                            null
                        } else {
                            WebResourceResponse("text/plain", "utf-8", null)
                        }
                    }
                }
                loadUrl("file:///android_asset/motion_v2/engine.html")
                webViewRef = this
            }
        },
        update = { wv ->
            if (pageReady && wv.width > 0 && wv.height > 0) {
                wv.evaluateJavascript("window.fitToViewport(window.innerWidth, window.innerHeight);", null)
            }
        }
    )
}
