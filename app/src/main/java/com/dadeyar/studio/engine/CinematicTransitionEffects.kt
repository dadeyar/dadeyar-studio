package com.dadeyar.studio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlaySettings
import com.dadeyar.studio.data.SceneTransitionStyle
import kotlin.math.max
import kotlin.math.pow

/**
 * Pure JVM transition timing & intensity helpers shared between Media3 CommercialVideoMerger
 * and MotionCanvasRenderer, also directly unit-tested.
 */
object CinematicTransitionMath {
    const val TRANSITION_DUR_SEC = 0.45f

    /**
     * Returns transition intensity in [0f..1f] where 1f = peak transition right at clip cut,
     * 0f = normal clean frame in mid-clip or CUT style.
     */
    fun computeTransitionStrength(
        style: SceneTransitionStyle,
        timeSec: Float,
        durationSec: Float,
        hasIntroTransition: Boolean,
        hasOutroTransition: Boolean
    ): Float {
        if (style == SceneTransitionStyle.CUT || durationSec <= 0.1f) return 0f
        val d = TRANSITION_DUR_SEC.coerceAtMost(durationSec * 0.4f)
        val inStrength = if (hasIntroTransition && timeSec < d) {
            1f - easeOutCubic((timeSec / d).coerceIn(0f, 1f))
        } else 0f

        val timeLeft = (durationSec - timeSec).coerceAtLeast(0f)
        val outStrength = if (hasOutroTransition && timeLeft < d) {
            1f - easeOutCubic((timeLeft / d).coerceIn(0f, 1f))
        } else 0f

        return max(inStrength, outStrength).coerceIn(0f, 1f)
    }

    /**
     * Returns signed progress: positive during entry (1 -> 0), negative during exit (0 -> -1), 0 otherwise.
     */
    fun computeSignedTransition(
        style: SceneTransitionStyle,
        timeSec: Float,
        durationSec: Float,
        hasIntroTransition: Boolean,
        hasOutroTransition: Boolean
    ): Float {
        if (style == SceneTransitionStyle.CUT || durationSec <= 0.1f) return 0f
        val d = TRANSITION_DUR_SEC.coerceAtMost(durationSec * 0.4f)
        if (hasIntroTransition && timeSec < d) {
            return (1f - easeOutCubic((timeSec / d).coerceIn(0f, 1f))).coerceIn(0f, 1f)
        }
        val timeLeft = (durationSec - timeSec).coerceAtLeast(0f)
        if (hasOutroTransition && timeLeft < d) {
            return -(1f - easeOutCubic((timeLeft / d).coerceIn(0f, 1f))).coerceIn(0f, 1f)
        }
        return 0f
    }

    fun easeOutCubic(x: Float): Float = 1f - (1f - x).coerceIn(0f, 1f).pow(3)
}

/**
 * Hardware GL MatrixTransformation for ZOOM_PUSH and WHIP_PAN_LEFT clip boundary motion.
 */
@UnstableApi
class CinematicTransitionMatrix(
    private val style: SceneTransitionStyle,
    private val clipDurationUs: Long,
    private val hasIntroTransition: Boolean,
    private val hasOutroTransition: Boolean
) : MatrixTransformation {

    private val matrix = Matrix()
    private val durationSec = (clipDurationUs / 1_000_000f).coerceAtLeast(0.5f)

    override fun getMatrix(presentationTimeUs: Long): Matrix {
        matrix.reset()
        val timeSec = (presentationTimeUs / 1_000_000f).coerceAtLeast(0f)
        val signed = CinematicTransitionMath.computeSignedTransition(
            style = style,
            timeSec = timeSec,
            durationSec = durationSec,
            hasIntroTransition = hasIntroTransition,
            hasOutroTransition = hasOutroTransition
        )
        if (signed == 0f) return matrix

        when (style) {
            SceneTransitionStyle.ZOOM_PUSH -> {
                val scale = if (signed > 0f) {
                    1f + 0.24f * signed
                } else {
                    1f + 0.20f * (-signed)
                }
                matrix.setScale(scale, scale)
            }
            SceneTransitionStyle.WHIP_PAN_LEFT -> {
                // Normalized OpenGL coordinates span [-1, 1] => width is 2f
                val tx = signed * 1.45f
                matrix.setTranslate(tx, 0f)
            }
            else -> Unit
        }
        return matrix
    }
}

/**
 * Lightweight full-screen GL BitmapOverlay for cinematic fades, white flashes, light leaks, and curtain wipes.
 */
@UnstableApi
class CinematicTransitionOverlay(
    private val style: SceneTransitionStyle,
    private val clipDurationUs: Long,
    isPortrait: Boolean,
    private val hasIntroTransition: Boolean,
    private val hasOutroTransition: Boolean
) : BitmapOverlay() {

    private val overlayW = if (isPortrait) 240 else 426
    private val overlayH = if (isPortrait) 426 else 240
    private val durationSec = (clipDurationUs / 1_000_000f).coerceAtLeast(0.5f)

    private val drawBitmap = Bitmap.createBitmap(overlayW, overlayH, Bitmap.Config.ARGB_8888)
    private val idleBitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(drawBitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var videoWidth = if (isPortrait) 1080 else 1920
    private var videoHeight = if (isPortrait) 1920 else 1080
    private var lastWasIdle = true

    override fun configure(videoSize: Size) {
        videoWidth = videoSize.width.coerceAtLeast(1)
        videoHeight = videoSize.height.coerceAtLeast(1)
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        if (lastWasIdle) {
            return OverlaySettings.Builder().setAlphaScale(0f).build()
        }
        val sx = videoWidth.toFloat() / overlayW.toFloat()
        val sy = videoHeight.toFloat() / overlayH.toFloat()
        return OverlaySettings.Builder().setScale(sx, sy).build()
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeSec = (presentationTimeUs / 1_000_000f).coerceAtLeast(0f)
        val signed = CinematicTransitionMath.computeSignedTransition(
            style = style,
            timeSec = timeSec,
            durationSec = durationSec,
            hasIntroTransition = hasIntroTransition,
            hasOutroTransition = hasOutroTransition
        )
        val strength = kotlin.math.abs(signed)
        if (strength < 0.01f) {
            lastWasIdle = true
            return idleBitmap
        }

        lastWasIdle = false
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        paint.shader = null

        when (style) {
            SceneTransitionStyle.CUT -> {
                lastWasIdle = true
                return idleBitmap
            }
            SceneTransitionStyle.CROSS_FADE -> {
                paint.color = Color.argb((strength * 185f).toInt().coerceIn(0, 255), 8, 12, 24)
                canvas.drawRect(0f, 0f, overlayW.toFloat(), overlayH.toFloat(), paint)
            }
            SceneTransitionStyle.DIP_TO_BLACK -> {
                paint.color = Color.argb((strength * 245f).toInt().coerceIn(0, 255), 0, 0, 0)
                canvas.drawRect(0f, 0f, overlayW.toFloat(), overlayH.toFloat(), paint)
            }
            SceneTransitionStyle.FLASH_WHITE -> {
                val boost = strength.pow(1.4f)
                paint.color = Color.argb((boost * 245f).toInt().coerceIn(0, 255), 255, 252, 244)
                canvas.drawRect(0f, 0f, overlayW.toFloat(), overlayH.toFloat(), paint)
            }
            SceneTransitionStyle.LIGHT_LEAK -> {
                val cx = if (signed > 0f) overlayW * (1f - strength) else overlayW * strength
                val cy = overlayH * 0.38f
                paint.shader = RadialGradient(
                    cx, cy, max(overlayW, overlayH) * 0.85f,
                    intArrayOf(
                        Color.argb((strength * 235f).toInt().coerceIn(0, 255), 254, 240, 138),
                        Color.argb((strength * 195f).toInt().coerceIn(0, 255), 245, 158, 11),
                        Color.argb((strength * 120f).toInt().coerceIn(0, 255), 251, 113, 133),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.35f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, overlayW.toFloat(), overlayH.toFloat(), paint)
                paint.shader = null
            }
            SceneTransitionStyle.CURTAIN_WIPE -> {
                val barH = (overlayH * 0.52f) * strength
                paint.color = Color.argb(245, 6, 9, 19)
                canvas.drawRect(0f, 0f, overlayW.toFloat(), barH, paint)
                canvas.drawRect(0f, overlayH - barH, overlayW.toFloat(), overlayH.toFloat(), paint)
                paint.color = Color.argb((strength * 200f).toInt().coerceIn(0, 255), 245, 158, 11)
                canvas.drawRect(0f, barH - 2f, overlayW.toFloat(), barH + 2f, paint)
                canvas.drawRect(0f, overlayH - barH - 2f, overlayW.toFloat(), overlayH - barH + 2f, paint)
            }
            SceneTransitionStyle.WHIP_PAN_LEFT,
            SceneTransitionStyle.ZOOM_PUSH -> {
                paint.shader = LinearGradient(
                    0f, 0f, overlayW.toFloat(), 0f,
                    intArrayOf(
                        Color.argb((strength * 140f).toInt().coerceIn(0, 255), 8, 12, 24),
                        Color.TRANSPARENT,
                        Color.argb((strength * 140f).toInt().coerceIn(0, 255), 8, 12, 24)
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, overlayW.toFloat(), overlayH.toFloat(), paint)
                paint.shader = null
            }
        }
        return drawBitmap
    }

    override fun release() {
        super.release()
        if (!drawBitmap.isRecycled) drawBitmap.recycle()
        if (!idleBitmap.isRecycled) idleBitmap.recycle()
    }
}
