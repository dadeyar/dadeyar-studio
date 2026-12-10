package com.dadeyar.studio.motion.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MediaEnterAnim
import com.dadeyar.studio.motion.model.MediaExitAnim
import com.dadeyar.studio.motion.model.MediaPlacement
import com.dadeyar.studio.motion.model.MediaVisualStyle
import com.dadeyar.studio.motion.model.SceneMediaOverlay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object MediaOverlayRenderer {

    data class OverlayTransform(
        val visible: Boolean,
        val alpha: Float,
        val scaleX: Float,
        val scaleY: Float,
        val translateX: Float,
        val translateY: Float,
        val rotationDeg: Float
    )

    private const val ENTER_DUR = 0.45f
    private const val EXIT_DUR = 0.38f

    fun computeOverlayTransform(
        overlay: SceneMediaOverlay,
        localT: Float,
        sceneDurationSec: Float
    ): OverlayTransform {
        val start = overlay.startOffsetSec.coerceAtLeast(0f)
        val end = if (overlay.displayDurationSec > 0.05f) {
            min(sceneDurationSec, start + overlay.displayDurationSec)
        } else {
            sceneDurationSec
        }
        if (localT < start || localT > end) {
            return OverlayTransform(false, 0f, 1f, 1f, 0f, 0f, 0f)
        }

        val elapsed = localT - start
        val remaining = end - localT
        val enterP = (elapsed / ENTER_DUR).coerceIn(0f, 1f)
        val enterEase = easeOutCubic(enterP)
        val enterSpring = easeOutBack(enterP)

        val exitP = if (overlay.exitAnim != MediaExitAnim.NONE && remaining < EXIT_DUR) {
            1f - (remaining / EXIT_DUR).coerceIn(0f, 1f)
        } else 0f
        val exitEase = easeOutCubic(exitP)

        val alpha = enterEase * (1f - exitEase)
        var sx = 1f
        var sy = 1f
        var tx = 0f
        var ty = 0f
        var rot = 0f

        when (overlay.enterAnim) {
            MediaEnterAnim.FADE_IN -> Unit
            MediaEnterAnim.ZOOM_IN -> {
                sx = 0.55f + 0.45f * enterEase
                sy = sx
            }
            MediaEnterAnim.SLIDE_UP -> ty += (1f - enterEase) * 260f
            MediaEnterAnim.SLIDE_RIGHT -> tx -= (1f - enterEase) * 320f
            MediaEnterAnim.SLIDE_LEFT -> tx += (1f - enterEase) * 320f
            MediaEnterAnim.BOUNCE_POP -> {
                sx = 0.72f + 0.28f * enterSpring
                sy = sx
                ty += (1f - enterSpring) * 80f
            }
            MediaEnterAnim.ROTATE_IN -> {
                sx = 0.7f + 0.3f * enterEase
                sy = sx
                rot = (1f - enterEase) * -14f
            }
        }

        if (exitEase > 0f) {
            when (overlay.exitAnim) {
                MediaExitAnim.NONE -> Unit
                MediaExitAnim.FADE_OUT -> Unit
                MediaExitAnim.ZOOM_OUT -> {
                    val s = 1f - 0.35f * exitEase
                    sx *= s
                    sy *= s
                }
                MediaExitAnim.SLIDE_DOWN -> ty += exitEase * 240f
                MediaExitAnim.SLIDE_LEFT -> tx -= exitEase * 320f
            }
        }

        return OverlayTransform(
            visible = alpha > 0.01f,
            alpha = alpha.coerceIn(0f, 1f),
            scaleX = sx,
            scaleY = sy,
            translateX = tx,
            translateY = ty,
            rotationDeg = rot
        )
    }

    fun computeTargetRect(placement: MediaPlacement, scale: Float): RectF {
        val s = scale.coerceIn(0.4f, 1.0f)
        return when (placement) {
            MediaPlacement.TOP_CARD -> {
                val w = 780f * s
                val h = 440f * s
                RectF(540f - w / 2f, 215f, 540f + w / 2f, 215f + h)
            }
            MediaPlacement.CENTER_CARD -> {
                val w = 840f * s
                val h = 520f * s
                RectF(540f - w / 2f, 780f - h / 2f, 540f + w / 2f, 780f + h / 2f)
            }
            MediaPlacement.BOTTOM_CARD -> {
                val w = 780f * s
                val h = 400f * s
                RectF(540f - w / 2f, 1330f - h, 540f + w / 2f, 1330f)
            }
            MediaPlacement.TOP_RIGHT_PIP -> {
                val w = 360f * s
                val h = 430f * s
                RectF(1016f - w, 210f, 1016f, 210f + h)
            }
            MediaPlacement.TOP_LEFT_PIP -> {
                val w = 360f * s
                val h = 430f * s
                RectF(64f, 210f, 64f + w, 210f + h)
            }
            MediaPlacement.FULL_BACKGROUND -> RectF(0f, 0f, 1080f, 1920f)
        }
    }

    fun drawOverlay(
        canvas: Canvas,
        bitmap: Bitmap,
        overlay: SceneMediaOverlay,
        theme: MotionThemeColors,
        localT: Float,
        sceneDurationSec: Float
    ) {
        if (bitmap.isRecycled) return
        val tr = computeOverlayTransform(overlay, localT, sceneDurationSec)
        if (!tr.visible) return

        val rect = computeTargetRect(overlay.placement, overlay.scale)
        val isFullBg = overlay.placement == MediaPlacement.FULL_BACKGROUND
        val isCircle = !isFullBg && overlay.style == MediaVisualStyle.CIRCLE_BADGE

        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (tr.alpha * (if (isFullBg) 200f else 255f)).toInt()
            colorFilter = when (overlay.style) {
                MediaVisualStyle.GRAYSCALE -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                MediaVisualStyle.WARM_FILTER -> ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            1.15f, 0f, 0f, 0f, 12f,
                            0f, 1.03f, 0f, 0f, 4f,
                            0f, 0f, 0.85f, 0f, -8f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                MediaVisualStyle.CYBER_TINT -> ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            0.92f, 0f, 0.12f, 0f, 0f,
                            0f, 1.05f, 0.1f, 0f, 6f,
                            0.08f, 0.08f, 1.2f, 0f, 18f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                else -> null
            }
        }

        canvas.save()
        canvas.translate(tr.translateX, tr.translateY)
        canvas.scale(tr.scaleX, tr.scaleY, rect.centerX(), rect.centerY())
        if (tr.rotationDeg != 0f) {
            canvas.rotate(tr.rotationDeg, rect.centerX(), rect.centerY())
        }

        if (!isFullBg && overlay.style == MediaVisualStyle.POLAROID_GLASS) {
            val frame = RectF(rect.left - 18f, rect.top - 18f, rect.right + 18f, rect.bottom + 54f)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((tr.alpha * 235).toInt(), 248, 250, 252)
            }
            canvas.drawRoundRect(frame, 30f, 30f, bg)
        }

        if (!isFullBg && overlay.style == MediaVisualStyle.NEON_GLOW) {
            val haloRect = RectF(rect.left - 8f, rect.top - 8f, rect.right + 8f, rect.bottom + 8f)
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (tr.alpha * 220).toInt()
                shader = LinearGradient(
                    haloRect.left, haloRect.top, haloRect.right, haloRect.bottom,
                    theme.accentPrimary.toInt(), theme.accentSecondary.toInt(), Shader.TileMode.CLAMP
                )
            }
            if (isCircle) {
                val r = min(haloRect.width(), haloRect.height()) / 2f
                canvas.drawCircle(haloRect.centerX(), haloRect.centerY(), r, haloPaint)
            } else {
                canvas.drawRoundRect(haloRect, 34f, 34f, haloPaint)
            }
        }

        canvas.save()
        val clipPath = Path()
        if (isCircle) {
            val r = min(rect.width(), rect.height()) / 2f
            clipPath.addCircle(rect.centerX(), rect.centerY(), r, Path.Direction.CW)
        } else if (isFullBg) {
            clipPath.addRect(rect, Path.Direction.CW)
        } else {
            clipPath.addRoundRect(rect, 28f, 28f, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val fitScale = max(rect.width() / bw, rect.height() / bh)
        val dw = bw * fitScale
        val dh = bh * fitScale
        val dest = RectF(
            rect.centerX() - dw / 2f,
            rect.centerY() - dh / 2f,
            rect.centerX() + dw / 2f,
            rect.centerY() + dh / 2f
        )
        canvas.drawBitmap(bitmap, null, dest, bmpPaint)

        if (overlay.style == MediaVisualStyle.CINEMATIC_VIGNETTE || isFullBg) {
            val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (tr.alpha * (if (isFullBg) 125 else 185)).toInt()
                shader = RadialGradient(
                    rect.centerX(), rect.centerY(), max(rect.width(), rect.height()) * 0.65f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(180, 4, 6, 15)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, vig)
        }
        canvas.restore()

        if (!isFullBg && (overlay.style == MediaVisualStyle.CLEAN_ROUNDED || overlay.style == MediaVisualStyle.CIRCLE_BADGE)) {
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = Color.argb((tr.alpha * 160).toInt(), 255, 255, 255)
            }
            if (isCircle) {
                val r = min(rect.width(), rect.height()) / 2f
                canvas.drawCircle(rect.centerX(), rect.centerY(), r, stroke)
            } else {
                canvas.drawRoundRect(rect, 28f, 28f, stroke)
            }
        }

        canvas.restore()
    }

    private fun easeOutCubic(x: Float): Float = 1f - (1f - x).pow(3)

    private fun easeOutBack(x: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
    }
}
