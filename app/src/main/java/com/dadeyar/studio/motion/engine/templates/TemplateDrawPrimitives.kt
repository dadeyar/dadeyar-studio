package com.dadeyar.studio.motion.engine.templates

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MotionBackgroundPattern
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import kotlin.math.pow

class TemplateDrawPrimitives(
    val tfRegular: Typeface,
    val tfBold: Typeface,
    val tfBlack: Typeface
) {
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
    }
    val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

    private var profileEasing: com.dadeyar.studio.motion.model.MotionEasingStyle =
        com.dadeyar.studio.motion.model.MotionEasingStyle.SNAP_BOUNCE
    private var profileTempo: Float = 1.0f
    private var profileCornerRadius: Float? = null

    fun configureMotionProfile(profile: com.dadeyar.studio.motion.model.SkillMotionProfile?) {
        if (profile == null) {
            profileEasing = com.dadeyar.studio.motion.model.MotionEasingStyle.SNAP_BOUNCE
            profileTempo = 1.0f
            profileCornerRadius = null
        } else {
            profileEasing = profile.easingStyle
            profileTempo = profile.kineticTempo.coerceIn(0.65f, 1.45f)
            profileCornerRadius = profile.cornerRadiusPx.coerceIn(6f, 44f)
        }
    }

    fun drawGlassRect(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        theme: MotionThemeColors,
        borderCol: Int? = null,
        strokeWidth: Float = 2f
    ) {
        val baseRadius = if (radius >= 18f && profileCornerRadius != null) {
            profileCornerRadius!!
        } else {
            radius
        }
        val effectiveRadius = if (theme.pattern == MotionBackgroundPattern.BRUTALIST_DIAGONAL) {
            baseRadius.coerceAtMost(10f)
        } else {
            baseRadius
        }

        // Soft elevation shadow on light themes so cards pop crisply
        if (theme.isLight) {
            cardPaint.shader = null
            cardPaint.color = withAlpha(theme.accentPrimary.toInt(), 28)
            val shadowRect = RectF(rect.left + 4f, rect.top + 8f, rect.right + 4f, rect.bottom + 8f)
            canvas.drawRoundRect(shadowRect, effectiveRadius, effectiveRadius, cardPaint)
        }

        val endAlpha = if (theme.isLight) 242 else 195
        cardPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            theme.cardBg.toInt(),
            withAlpha(theme.cardBg.toInt(), endAlpha),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, effectiveRadius, effectiveRadius, cardPaint)
        cardPaint.shader = null

        val defaultBorder = when {
            theme.pattern == MotionBackgroundPattern.BRUTALIST_DIAGONAL -> withAlpha(theme.accentPrimary.toInt(), 220)
            theme.pattern == MotionBackgroundPattern.LUXURY_ART_DECO -> withAlpha(theme.accentPrimary.toInt(), 150)
            theme.isLight -> withAlpha(theme.textPrimary.toInt(), 42)
            else -> withAlpha(theme.textPrimary.toInt(), 52)
        }
        val finalStroke = if (theme.pattern == MotionBackgroundPattern.BRUTALIST_DIAGONAL) {
            strokeWidth.coerceAtLeast(3.5f)
        } else {
            strokeWidth
        }

        strokePaint.color = borderCol ?: defaultBorder
        strokePaint.strokeWidth = finalStroke
        canvas.drawRoundRect(rect, effectiveRadius, effectiveRadius, strokePaint)

        // Subtle inner hairline for Luxury Art-Deco theme
        if (theme.pattern == MotionBackgroundPattern.LUXURY_ART_DECO && rect.width() > 140f && rect.height() > 120f) {
            strokePaint.color = withAlpha(theme.accentPrimary.toInt(), 65)
            strokePaint.strokeWidth = 1.2f
            val inner = RectF(rect.left + 8f, rect.top + 8f, rect.right - 8f, rect.bottom - 8f)
            canvas.drawRoundRect(inner, (effectiveRadius - 6f).coerceAtLeast(4f), (effectiveRadius - 6f).coerceAtLeast(4f), strokePaint)
        }
    }

    fun drawGradientRect(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        c1: Int,
        c2: Int,
        c3: Int? = null
    ) {
        val colors = if (c3 != null) intArrayOf(c1, c2, c3) else intArrayOf(c1, c2)
        accentPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            colors, null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, accentPaint)
        accentPaint.shader = null
    }

    fun drawPill(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        text: String,
        bgCol: Int,
        borderCol: Int,
        textCol: Int,
        textSize: Float = 28f
    ) {
        val rect = RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
        accentPaint.shader = null
        accentPaint.color = bgCol
        canvas.drawRoundRect(rect, h / 2f, h / 2f, accentPaint)
        strokePaint.color = borderCol
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(rect, h / 2f, h / 2f, strokePaint)
        drawSingleText(canvas, text, cx, cy + textSize * 0.34f, textSize, tfBlack, textCol, Paint.Align.CENTER)
    }

    fun drawCheckCircle(canvas: Canvas, cx: Float, cy: Float, r: Float, col: Int = 0xFF10B981.toInt(), symbol: String = "✓") {
        accentPaint.shader = null
        accentPaint.color = withAlpha(col, 55)
        canvas.drawCircle(cx, cy, r, accentPaint)
        strokePaint.color = col
        strokePaint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, r, strokePaint)
        drawSingleText(canvas, symbol, cx, cy + r * 0.36f, r * 1.05f, tfBlack, col, Paint.Align.CENTER)
    }

    fun drawSingleText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        tf: Typeface,
        color: Int,
        align: Paint.Align
    ) {
        textPaint.typeface = tf
        textPaint.textSize = size
        textPaint.color = color
        textPaint.textAlign = align
        canvas.drawText(text, x, y, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        size: Float,
        tf: Typeface,
        color: Int,
        align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER
    ) {
        if (text.isBlank() || width <= 12f) return
        textPaint.typeface = tf
        textPaint.textSize = size
        textPaint.color = color
        textPaint.textAlign = Paint.Align.LEFT
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, width.toInt())
            .setAlignment(align)
            .setLineSpacing(5f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    fun safeCards(sc: MotionSceneItem, minCount: Int, defaults: List<MotionSceneCardItem>): List<MotionSceneCardItem> {
        val list = sc.cards.toMutableList()
        var idx = 0
        while (list.size < minCount) {
            list.add(defaults[idx % defaults.size])
            idx++
        }
        return list
    }

    fun animSpring(localT: Float, delay: Float, dur: Float = 0.48f): Float {
        val scaledDur = (dur / profileTempo).coerceIn(0.18f, 0.95f)
        val p = ((localT - (delay / profileTempo)) / scaledDur).coerceIn(0f, 1f)
        return when (profileEasing) {
            com.dadeyar.studio.motion.model.MotionEasingStyle.SMOOTH_CINEMATIC -> easeOutCubic(p)
            com.dadeyar.studio.motion.model.MotionEasingStyle.LINEAR_TECH -> (p * p * (3f - 2f * p))
            com.dadeyar.studio.motion.model.MotionEasingStyle.SNAP_BOUNCE -> easeOutBack(p)
            com.dadeyar.studio.motion.model.MotionEasingStyle.SPRING_POP -> {
                val c1 = 2.25f
                val c3 = c1 + 1f
                1f + c3 * (p - 1f).pow(3) + c1 * (p - 1f).pow(2)
            }
        }
    }

    fun animLinear(localT: Float, delay: Float, dur: Float = 0.5f): Float =
        ((localT - delay) / dur).coerceIn(0f, 1f)

    fun easeOutCubic(x: Float): Float = 1f - (1f - x).pow(3)

    fun easeOutBack(x: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
    }

    fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun contrastOnSolid(color: Int): Int {
        val r = Color.red(color) / 255.0
        val g = Color.green(color) / 255.0
        val b = Color.blue(color) / 255.0
        val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return if (lum > 0.56) 0xFF0F172A.toInt() else Color.WHITE
    }

    fun drawDashedArrow(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, col: Int, phase: Float) {
        wirePaint.color = col
        wirePaint.pathEffect = DashPathEffect(floatArrayOf(18f, 12f), phase)
        canvas.drawLine(x1, y1, x2, y2, wirePaint)
        wirePaint.pathEffect = null
    }

    companion object {
        const val W = 1080f
        const val H = 1920f
        val PALETTE = intArrayOf(
            0xFF06B6D4.toInt(),
            0xFF8B5CF6.toInt(),
            0xFFEC4899.toInt(),
            0xFF10B981.toInt(),
            0xFFF59E0B.toInt()
        )
    }
}
