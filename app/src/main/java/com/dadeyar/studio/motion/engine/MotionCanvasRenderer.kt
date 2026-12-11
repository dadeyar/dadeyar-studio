package com.dadeyar.studio.motion.engine

import kotlin.math.roundToInt
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import androidx.core.content.res.ResourcesCompat
import com.dadeyar.studio.R
import com.dadeyar.studio.data.SceneTransitionStyle
import com.dadeyar.studio.engine.CinematicTransitionMath
import com.dadeyar.studio.motion.engine.templates.BrandingTechTemplates
import com.dadeyar.studio.motion.engine.templates.DomainShowcaseTemplates
import com.dadeyar.studio.motion.engine.templates.EduDataTemplates
import com.dadeyar.studio.motion.engine.templates.SocialCtaTemplates
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives
import com.dadeyar.studio.motion.engine.templates.TypoCompareTemplates
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MediaPlacement
import com.dadeyar.studio.motion.model.MotionBackgroundPattern
import com.dadeyar.studio.motion.model.MotionEasingStyle
import com.dadeyar.studio.motion.model.MotionEntranceDirection
import com.dadeyar.studio.motion.model.MotionProject
import com.dadeyar.studio.motion.model.MotionShapeMotif
import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.MotionTimelineEntry
import com.dadeyar.studio.motion.model.SkillMotionProfile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

class MotionCanvasRenderer(context: Context) {

    private val tfRegular: Typeface =
        ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
    private val tfBold: Typeface =
        ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
    private val tfBlack: Typeface =
        ResourcesCompat.getFont(context, R.font.vazirmatn_black) ?: Typeface.DEFAULT_BOLD

    private val p = TemplateDrawPrimitives(tfRegular, tfBold, tfBlack)
    private val brandingTech = BrandingTechTemplates(p)
    private val eduData = EduDataTemplates(p)
    private val typoCompare = TypoCompareTemplates(p)
    private val socialCta = SocialCtaTemplates(p)
    private val domainShowcase = DomainShowcaseTemplates(p)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.5f }
    private val decorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val emblemBitmapCache = mutableMapOf<String, Bitmap?>()

    private fun resolveEmblemBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        emblemBitmapCache[path]?.takeIf { !it.isRecycled }?.let { return it }
        val f = java.io.File(path)
        if (!f.exists() || f.length() <= 64L) return null
        val decoded = runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
        emblemBitmapCache[path] = decoded
        return decoded
    }
    private var cachedCaptionKey: String = ""
    private var cachedCaptionLayout: StaticLayout? = null

    private data class Particle(
        val x: Float,
        val y: Float,
        val r: Float,
        val speed: Float,
        val baseAlpha: Float,
        val colorIdx: Int
    )

    private val particles = List(34) { i ->
        val s = (i + 1) * 9301f + 49297f
        val r1 = abs((sin(s) * 10000f) % 1f)
        val r2 = abs((sin(s * 1.7f) * 10000f) % 1f)
        val r3 = abs((sin(s * 2.3f) * 10000f) % 1f)
        Particle(
            x = r1 * LOGICAL_W,
            y = r2 * LOGICAL_H,
            r = 2.5f + r3 * 4.5f,
            speed = 24f + r1 * 42f,
            baseAlpha = 0.20f + r2 * 0.45f,
            colorIdx = i % 3
        )
    }

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: MotionProject,
        timeline: MotionTimeline,
        timeSec: Float,
        backgroundFrame: Bitmap? = null,
        rawVideoDim: Float = 0.45f,
        brandLogoBitmap: Bitmap? = null,
        sceneOverlayBitmap: Bitmap? = null
    ) {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val theme = project.resolvedTheme()
        val motionProfile = project.resolvedMotionProfile()
        p.configureMotionProfile(motionProfile)

        // 1. Draw edge-to-edge full canvas background (fits both 9:16 and 16:9 cleanly without black bars)
        if (backgroundFrame != null && !backgroundFrame.isRecycled) {
            drawRawVideoBackgroundFull(canvas, w, h, backgroundFrame, theme, rawVideoDim)
        } else {
            drawFullPatternBackground(canvas, w, h, theme, timeSec)
        }

        // 2. Fit logical 1080x1920 safe composition stage proportionally centered
        val uniformScale = min(w / LOGICAL_W, h / LOGICAL_H)
        val stageW = LOGICAL_W * uniformScale
        val stageH = LOGICAL_H * uniformScale
        val offsetX = (w - stageW) / 2f
        val offsetY = (h - stageH) / 2f

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(uniformScale, uniformScale)

        if (backgroundFrame == null &&
            (theme.pattern == MotionBackgroundPattern.CYBER_GRID ||
                theme.pattern == MotionBackgroundPattern.LUXURY_ART_DECO ||
                theme.pattern == MotionBackgroundPattern.CINEMA_SPOTLIGHT)
        ) {
            drawParticles(canvas, theme, timeSec)
        }

        val progress = (timeSec / timeline.totalDurationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val active = timeline.entryAt(timeSec)
        val sceneIndex = if (active != null) timeline.entries.indexOf(active) else 0
        drawTopBar(canvas, project, theme, progress, sceneIndex + 1, timeline.entries.size.coerceAtLeast(1))

        if (active != null) {
            val lt = (timeSec - active.startSec).coerceAtLeast(0f)
            val sceneDur = (active.endSec - active.startSec).coerceAtLeast(0.5f)
            val signedT = CinematicTransitionMath.computeSignedTransition(
                style = project.transitionStyle,
                timeSec = lt,
                durationSec = sceneDur,
                hasIntroTransition = sceneIndex > 0,
                hasOutroTransition = sceneIndex < timeline.entries.lastIndex
            )
            val strength = abs(signedT)

            val fadeIn = p.easeOutCubic((lt / 0.35f).coerceIn(0f, 1f))
            val isLast = sceneIndex == timeline.entries.lastIndex
            val timeLeft = (active.endSec - timeSec).coerceAtLeast(0f)
            val fadeOut = if (isLast) 1f else p.easeOutCubic((timeLeft / 0.28f).coerceIn(0f, 1f))
            val sceneAlpha = if (project.transitionStyle == SceneTransitionStyle.CUT) 1f else min(fadeIn, fadeOut)

            val sc = active.scene
            val overlay = sc.mediaOverlay
            val overlayIsFullBg = overlay?.placement == MediaPlacement.FULL_BACKGROUND

            if (overlay != null && sceneOverlayBitmap != null && overlayIsFullBg) {
                MediaOverlayRenderer.drawOverlay(canvas, sceneOverlayBitmap, overlay, theme, lt, sc.durationSec)
            }

            canvas.save()
            if (motionProfile != null) {
                drawSkillMotifAtmosphere(canvas, motionProfile, theme, lt)
                val enterP = p.animSpring(lt, 0.0f, 0.50f).coerceIn(0f, 1.12f)
                when (motionProfile.entranceDirection) {
                    MotionEntranceDirection.RIGHT_SLIDE -> canvas.translate((1f - enterP) * 240f, 0f)
                    MotionEntranceDirection.LEFT_SLIDE -> canvas.translate(-(1f - enterP) * 240f, 0f)
                    MotionEntranceDirection.BOTTOM_RISE -> canvas.translate(0f, (1f - enterP) * 160f)
                    MotionEntranceDirection.CENTER_ZOOM -> {
                        val s = 0.88f + 0.12f * enterP
                        canvas.scale(s, s, LOGICAL_W / 2f, 860f)
                    }
                }
            }
            // Apply scene transition transform
            when (project.transitionStyle) {
                SceneTransitionStyle.WHIP_PAN_LEFT -> {
                    canvas.translate(signedT * LOGICAL_W * 0.92f, 0f)
                }
                SceneTransitionStyle.ZOOM_PUSH -> {
                    val zs = if (signedT >= 0f) 1f + 0.24f * signedT else 1f - 0.16f * (-signedT)
                    canvas.scale(zs, zs, LOGICAL_W / 2f, 860f)
                }
                SceneTransitionStyle.CURTAIN_WIPE -> {
                    if (strength > 0.01f) {
                        val insetY = (LOGICAL_H * 0.45f) * strength
                        canvas.clipRect(0f, insetY, LOGICAL_W, LOGICAL_H - insetY)
                    }
                }
                else -> {
                    val scale = 0.96f + 0.04f * fadeIn
                    canvas.scale(scale, scale, LOGICAL_W / 2f, 860f)
                }
            }

            canvas.saveLayerAlpha(0f, 180f, LOGICAL_W, 1520f, (sceneAlpha * 255).toInt())
            val handled = brandingTech.render(canvas, sc, theme, lt) ||
                eduData.render(canvas, sc, theme, lt) ||
                typoCompare.render(canvas, sc, theme, lt) ||
                socialCta.render(canvas, sc, theme, lt, brandLogoBitmap) ||
                domainShowcase.render(canvas, sc, theme, lt)
            if (!handled) {
                brandingTech.render(canvas, sc, theme, lt)
            }
            if (overlay != null && sceneOverlayBitmap != null && !overlayIsFullBg) {
                MediaOverlayRenderer.drawOverlay(canvas, sceneOverlayBitmap, overlay, theme, lt, sc.durationSec)
            }
            motionProfile?.extractedEmblemPath?.let { emp ->
                resolveEmblemBitmap(emp)?.let { embBmp ->
                    val badgeRect = RectF(66f, 206f, 168f, 308f)
                    val path = Path().apply { addRoundRect(badgeRect, 22f, 22f, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(path)
                    canvas.drawBitmap(embBmp, null, badgeRect, bitmapPaint)
                    canvas.restore()
                    p.strokePaint.color = p.withAlpha(theme.accentPrimary.toInt(), 180)
                    p.strokePaint.strokeWidth = 3f
                    canvas.drawRoundRect(badgeRect, 22f, 22f, p.strokePaint)
                }
            }
            canvas.restore()
            canvas.restore()

            if (project.showCaptions) {
                drawCaptionBar(canvas, active, theme, lt)
            }

            // Full-stage transition optical flash / dip / light-leak veil
            if (strength > 0.01f) {
                drawSceneTransitionVeil(canvas, project.transitionStyle, signedT, strength)
            }
        }

        canvas.restore()
    }

    private fun drawSceneTransitionVeil(
        canvas: Canvas,
        style: SceneTransitionStyle,
        signedT: Float,
        strength: Float
    ) {
        when (style) {
            SceneTransitionStyle.DIP_TO_BLACK -> {
                bgPaint.shader = null
                bgPaint.color = Color.argb((strength * 235f).toInt().coerceIn(0, 255), 0, 0, 0)
                canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, bgPaint)
            }
            SceneTransitionStyle.FLASH_WHITE -> {
                bgPaint.shader = null
                bgPaint.color = Color.argb((strength.pow(1.4f) * 235f).toInt().coerceIn(0, 255), 255, 252, 245)
                canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, bgPaint)
            }
            SceneTransitionStyle.LIGHT_LEAK -> {
                val fx = if (signedT > 0f) LOGICAL_W * (1f - strength) else LOGICAL_W * strength
                orbPaint.shader = RadialGradient(
                    fx, LOGICAL_H * 0.4f, 820f,
                    intArrayOf(
                        Color.argb((strength * 225f).toInt().coerceIn(0, 255), 254, 240, 138),
                        Color.argb((strength * 175f).toInt().coerceIn(0, 255), 245, 158, 11),
                        Color.argb((strength * 95f).toInt().coerceIn(0, 255), 251, 113, 133),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.35f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, LOGICAL_W, LOGICAL_H, orbPaint)
                orbPaint.shader = null
            }
            SceneTransitionStyle.CURTAIN_WIPE -> {
                val barH = (LOGICAL_H * 0.5f) * strength
                bgPaint.shader = null
                bgPaint.color = Color.argb(240, 8, 10, 18)
                canvas.drawRect(0f, 0f, LOGICAL_W, barH, bgPaint)
                canvas.drawRect(0f, LOGICAL_H - barH, LOGICAL_W, LOGICAL_H, bgPaint)
            }
            else -> Unit
        }
    }

    private fun drawRawVideoBackgroundFull(
        canvas: Canvas,
        w: Float,
        h: Float,
        bmp: Bitmap,
        theme: MotionThemeColors,
        dim: Float
    ) {
        val bw = bmp.width.toFloat().coerceAtLeast(1f)
        val bh = bmp.height.toFloat().coerceAtLeast(1f)
        val scale = max(w / bw, h / bh)
        val drawW = bw * scale
        val drawH = bh * scale
        val left = (w - drawW) / 2f
        val top = (h - drawH) / 2f
        canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), bitmapPaint)

        val alpha = (dim.coerceIn(0f, 0.85f) * 255).toInt()
        bgPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                p.withAlpha(theme.bgTop.toInt(), alpha),
                p.withAlpha(theme.bgMid.toInt(), (alpha * 0.78f).toInt()),
                p.withAlpha(theme.bgBottom.toInt(), (alpha * 1.1f).coerceAtMost(235f).toInt())
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        bgPaint.shader = null
    }

    private fun drawFullPatternBackground(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: MotionThemeColors,
        t: Float
    ) {
        bgPaint.shader = LinearGradient(
            0f, 0f, w * 0.35f, h,
            intArrayOf(theme.bgTop.toInt(), theme.bgMid.toInt(), theme.bgBottom.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        bgPaint.shader = null

        when (theme.pattern) {
            MotionBackgroundPattern.EDITORIAL_FRAME -> {
                // Magazine cream glow + crisp fine hairline editorial border + corner accents
                orbPaint.shader = RadialGradient(
                    w * 0.5f, h * 0.25f, max(w, h) * 0.55f,
                    intArrayOf(p.withAlpha(theme.orb1.toInt(), 38), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, orbPaint)
                orbPaint.shader = null

                decorPaint.style = Paint.Style.STROKE
                decorPaint.strokeWidth = 2.5f
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 90)
                canvas.drawRect(36f, 36f, w - 36f, h - 36f, decorPaint)
                decorPaint.strokeWidth = 1.2f
                decorPaint.color = p.withAlpha(theme.textPrimary.toInt(), 45)
                canvas.drawRect(48f, 48f, w - 48f, h - 48f, decorPaint)
                decorPaint.style = Paint.Style.FILL
            }

            MotionBackgroundPattern.MINIMAL_CLEAN -> {
                // Soft architectural light band + crisp hairline dividers (clean Apple look)
                orbPaint.shader = RadialGradient(
                    w * 0.8f, h * 0.15f, max(w, h) * 0.45f,
                    intArrayOf(p.withAlpha(theme.orb1.toInt(), 65), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, orbPaint)
                orbPaint.shader = null
            }

            MotionBackgroundPattern.PASTEL_BLOBS -> {
                val b1x = w * 0.2f + sin(t * 0.45f) * 55f
                val b1y = h * 0.22f + cos(t * 0.35f) * 45f
                orbPaint.shader = RadialGradient(b1x, b1y, 460f, intArrayOf(p.withAlpha(theme.orb1.toInt(), 145), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(b1x, b1y, 460f, orbPaint)

                val b2x = w * 0.82f + cos(t * 0.4f) * 60f
                val b2y = h * 0.78f + sin(t * 0.5f) * 50f
                orbPaint.shader = RadialGradient(b2x, b2y, 480f, intArrayOf(p.withAlpha(theme.orb2.toInt(), 155), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(b2x, b2y, 480f, orbPaint)
                orbPaint.shader = null
            }

            MotionBackgroundPattern.AQUA_DOTS -> {
                orbPaint.shader = RadialGradient(w * 0.25f, h * 0.2f, 440f, intArrayOf(p.withAlpha(theme.orb1.toInt(), 120), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(w * 0.25f, h * 0.2f, 440f, orbPaint)
                orbPaint.shader = null

                decorPaint.style = Paint.Style.FILL
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 38)
                val step = 64f
                var y = 40f
                while (y < h) {
                    var x = 40f
                    while (x < w) {
                        canvas.drawCircle(x, y, 3.2f, decorPaint)
                        x += step
                    }
                    y += step
                }
            }

            MotionBackgroundPattern.LUXURY_ART_DECO -> {
                // Soft warm spotlight + golden geometric Art-Deco corner sunburst lines
                orbPaint.shader = RadialGradient(w * 0.5f, h * 0.35f, max(w, h) * 0.5f, intArrayOf(p.withAlpha(theme.orb1.toInt(), 58), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, orbPaint)
                orbPaint.shader = null

                decorPaint.style = Paint.Style.STROKE
                decorPaint.strokeWidth = 2.5f
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 110)
                canvas.drawRect(40f, 40f, w - 40f, h - 40f, decorPaint)
                // Diamond motifs top & bottom center
                val path = Path().apply {
                    moveTo(w / 2f, 18f)
                    lineTo(w / 2f + 22f, 40f)
                    lineTo(w / 2f, 62f)
                    lineTo(w / 2f - 22f, 40f)
                    close()
                }
                canvas.drawPath(path, decorPaint)
                decorPaint.style = Paint.Style.FILL
            }

            MotionBackgroundPattern.ORGANIC_WAVES -> {
                val path = Path()
                val base1 = h * 0.72f
                path.moveTo(0f, h)
                for (i in 0..24) {
                    val x = w * i / 24f
                    val y = base1 + sin(t * 1.1f + i * 0.38f) * 48f
                    path.lineTo(x, y)
                }
                path.lineTo(w, h)
                path.close()
                decorPaint.style = Paint.Style.FILL
                decorPaint.color = p.withAlpha(theme.orb1.toInt(), 46)
                canvas.drawPath(path, decorPaint)

                val topWave = Path()
                topWave.moveTo(0f, 0f)
                for (i in 0..24) {
                    val x = w * i / 24f
                    val y = h * 0.22f + cos(t * 0.9f + i * 0.32f) * 42f
                    topWave.lineTo(x, y)
                }
                topWave.lineTo(w, 0f)
                topWave.close()
                decorPaint.color = p.withAlpha(theme.orb2.toInt(), 36)
                canvas.drawPath(topWave, decorPaint)
            }

            MotionBackgroundPattern.SUNSET_HORIZON -> {
                val sunY = h * 0.42f + sin(t * 0.5f) * 18f
                orbPaint.shader = RadialGradient(
                    w * 0.5f, sunY, max(w, h) * 0.45f,
                    intArrayOf(
                        p.withAlpha(theme.accentPrimary.toInt(), 140),
                        p.withAlpha(theme.orb1.toInt(), 75),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(w * 0.5f, sunY, max(w, h) * 0.45f, orbPaint)
                orbPaint.shader = null

                decorPaint.style = Paint.Style.STROKE
                decorPaint.strokeWidth = 2f
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 55)
                for (k in 0..4) {
                    val yLine = h * 0.62f + k * 56f
                    canvas.drawLine(0f, yLine, w, yLine, decorPaint)
                }
                decorPaint.style = Paint.Style.FILL
            }

            MotionBackgroundPattern.BRUTALIST_DIAGONAL -> {
                decorPaint.style = Paint.Style.STROKE
                decorPaint.strokeWidth = 3f
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 34)
                val gap = 90f
                var offset = -h
                while (offset < w + h) {
                    canvas.drawLine(offset, 0f, offset + h * 0.6f, h, decorPaint)
                    offset += gap
                }
                // Sharp accent corner blocks
                decorPaint.style = Paint.Style.FILL
                decorPaint.color = p.withAlpha(theme.accentPrimary.toInt(), 160)
                canvas.drawRect(0f, 0f, 22f, 140f, decorPaint)
                canvas.drawRect(0f, 0f, 140f, 22f, decorPaint)
                canvas.drawRect(w - 22f, h - 140f, w, h, decorPaint)
                canvas.drawRect(w - 140f, h - 22f, w, h, decorPaint)
            }

            MotionBackgroundPattern.CINEMA_SPOTLIGHT -> {
                val beamX = w * 0.5f + sin(t * 0.7f) * 120f
                orbPaint.shader = RadialGradient(
                    beamX, h * 0.12f, h * 0.85f,
                    intArrayOf(
                        p.withAlpha(theme.accentPrimary.toInt(), 105),
                        p.withAlpha(theme.orb2.toInt(), 45),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, orbPaint)
                orbPaint.shader = null
            }

            MotionBackgroundPattern.CYBER_GRID -> {
                val o1x = w * 0.18f + sin(t * 0.5f) * 70f
                val o1y = h * 0.14f + cos(t * 0.4f) * 60f
                orbPaint.shader = RadialGradient(
                    o1x, o1y, 480f,
                    intArrayOf(p.withAlpha(theme.orb1.toInt(), 110), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawCircle(o1x, o1y, 480f, orbPaint)

                val o2x = w * 0.82f + cos(t * 0.45f) * 75f
                val o2y = h * 0.74f + sin(t * 0.55f) * 65f
                orbPaint.shader = RadialGradient(
                    o2x, o2y, 450f,
                    intArrayOf(p.withAlpha(theme.orb2.toInt(), 100), Color.TRANSPARENT),
                    null, Shader.TileMode.CLAMP
                )
                canvas.drawCircle(o2x, o2y, 450f, orbPaint)
                orbPaint.shader = null

                gridPaint.color = Color.argb(18, 148, 163, 184)
                var x = 64f
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, gridPaint)
                    x += 72f
                }
                var y = 64f
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, gridPaint)
                    y += 72f
                }
            }
        }
    }

    private fun drawParticles(canvas: Canvas, theme: MotionThemeColors, t: Float) {
        val colors = intArrayOf(theme.accentPrimary.toInt(), theme.accentSecondary.toInt(), theme.orb1.toInt())
        for (pt in particles) {
            val y = ((pt.y - t * pt.speed) % LOGICAL_H + LOGICAL_H) % LOGICAL_H
            val x = pt.x + sin(t * 0.8f + pt.r) * 18f
            val alpha = pt.baseAlpha * (0.65f + 0.35f * sin(t * 2.4f + pt.x))
            particlePaint.color = p.withAlpha(colors[pt.colorIdx], (alpha * 255).toInt())
            canvas.drawCircle(x, y, pt.r, particlePaint)
        }
    }

    private fun drawTopBar(
        canvas: Canvas,
        project: MotionProject,
        theme: MotionThemeColors,
        progress: Float,
        index: Int,
        total: Int
    ) {
        val trackRect = RectF(64f, 76f, LOGICAL_W - 64f, 84f)
        p.cardPaint.shader = null
        p.cardPaint.color = if (theme.isLight) Color.argb(38, 15, 23, 42) else Color.argb(38, 255, 255, 255)
        canvas.drawRoundRect(trackRect, 4f, 4f, p.cardPaint)

        val fillW = (trackRect.width() * progress).coerceAtLeast(10f)
        val fillRect = RectF(trackRect.left, trackRect.top, trackRect.left + fillW, trackRect.bottom)
        p.drawGradientRect(canvas, fillRect, 4f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())

        p.drawSingleText(
            canvas,
            String.format("%02d / %02d", index, total),
            64f, 128f,
            26f, tfBold,
            p.withAlpha(theme.textSecondary.toInt(), 215),
            Paint.Align.LEFT
        )

        if (project.showHeaderPill && project.headerLabel.isNotBlank()) {
            val pillW = 420f
            val pillRect = RectF(LOGICAL_W - 64f - pillW, 102f, LOGICAL_W - 64f, 158f)
            p.drawGlassRect(canvas, pillRect, 28f, theme)
            p.accentPaint.color = 0xFF10B981.toInt()
            canvas.drawCircle(pillRect.right - 30f, pillRect.centerY(), 7f, p.accentPaint)
            p.drawSingleText(
                canvas,
                project.headerLabel,
                pillRect.right - 52f,
                pillRect.centerY() + 9f,
                25f, tfBold,
                theme.textPrimary.toInt(),
                Paint.Align.RIGHT
            )
        }
    }

    private fun drawCaptionBar(canvas: Canvas, entry: MotionTimelineEntry, theme: MotionThemeColors, lt: Float) {
        val vDur = (entry.voiceEndSec - entry.startSec).coerceAtLeast(entry.scene.durationSec).coerceAtLeast(1f)
        if (lt > vDur + 0.08f) return

        val cues = com.dadeyar.studio.timeline.SubtitleTimingEngine.buildTimedCues(
            rawCaptions = entry.scene.captions,
            fallbackNarration = entry.scene.narrationText,
            sceneDurationSec = vDur,
            startOffsetSec = entry.scene.voiceStartOffsetSec.coerceAtLeast(0f),
            endMarginSec = 0.08f
        )
        if (cues.isEmpty()) return
        val activeCue = cues.firstOrNull { lt >= it.startSec && lt < it.endSec }
            ?: if (lt <= cues.last().endSec && lt >= cues.last().startSec) cues.last() else return

        val segT = (lt - activeCue.startSec).coerceAtLeast(0f)
        val segRemaining = (activeCue.endSec - lt).coerceAtLeast(0f)
        val enterScale = 0.94f + 0.06f * p.easeOutBack((segT / 0.20f).coerceIn(0f, 1f))
        val edgeAlpha = (min(1f, segT / 0.08f) * min(1f, segRemaining / 0.08f)).coerceIn(0f, 1f)
        if (edgeAlpha <= 0.02f) return

        val captionText = activeCue.text
        p.textPaint.typeface = tfBlack
        p.textPaint.color = Color.WHITE
        p.textPaint.setShadowLayer(4f, 0f, 2f, Color.argb(170, 0, 0, 0))
        val maxW = 860

        var layout: StaticLayout? = null
        for (sz in listOf(36f, 32f, 28f, 25f)) {
            p.textPaint.textSize = sz
            val candidate = StaticLayout.Builder.obtain(captionText, 0, captionText.length, p.textPaint, maxW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(5f, 1.12f)
                .build()
            layout = candidate
            if (candidate.lineCount <= 2) break
        }
        val finalLayout = layout ?: return

        val padY = 18f
        val boxH = (finalLayout.height + padY * 2f).coerceAtMost(156f)
        val boxW = (0 until finalLayout.lineCount).maxOfOrNull { finalLayout.getLineWidth(it) }?.plus(78f)?.coerceIn(300f, 956f) ?: 560f
        val cx = LOGICAL_W / 2f
        val bottomY = 1790f
        val boxRect = RectF(cx - boxW / 2f, bottomY - boxH, cx + boxW / 2f, bottomY)

        canvas.save()
        canvas.scale(enterScale, enterScale, cx, boxRect.centerY())
        p.cardPaint.shader = null
        val bgAlpha = (232 * edgeAlpha).roundToInt().coerceIn(0, 235)
        p.cardPaint.color = if (theme.isLight) Color.argb(bgAlpha, 12, 18, 36) else Color.argb(bgAlpha, 5, 8, 20)
        canvas.drawRoundRect(boxRect, 26f, 26f, p.cardPaint)
        p.strokePaint.color = p.withAlpha(theme.accentPrimary.toInt(), (190 * edgeAlpha).roundToInt())
        p.strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(boxRect, 26f, 26f, p.strokePaint)

        p.textPaint.alpha = (255 * edgeAlpha).roundToInt().coerceIn(0, 255)
        canvas.translate(cx - maxW / 2f, boxRect.top + padY)
        finalLayout.draw(canvas)
        p.textPaint.alpha = 255
        p.textPaint.clearShadowLayer()
        canvas.restore()
    }

    companion object {
        const val LOGICAL_W = 1080f
        const val LOGICAL_H = 1920f
    }

    private fun drawSkillMotifAtmosphere(
        canvas: Canvas,
        profile: SkillMotionProfile,
        theme: MotionThemeColors,
        lt: Float
    ) {
        val col1 = p.withAlpha(theme.accentPrimary.toInt(), 58)
        val col2 = p.withAlpha(theme.accentSecondary.toInt(), 46)
        when (profile.shapeMotif) {
            MotionShapeMotif.HEXAGON_TECH -> {
                gridPaint.color = col1
                gridPaint.strokeWidth = 2.5f
                val drift = sin(lt * 1.4f * profile.kineticTempo) * 18f
                val cx = 920f
                val cy = 360f + drift
                val r = 74f
                val hex = Path()
                for (i in 0..5) {
                    val ang = Math.toRadians((i * 60).toDouble() + lt * 12f)
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                canvas.drawPath(hex, gridPaint)
            }
            MotionShapeMotif.NEON_RINGS -> {
                gridPaint.color = col2
                gridPaint.strokeWidth = 3f
                val pulse = 1f + 0.10f * sin(lt * 2.2f * profile.kineticTempo)
                canvas.drawCircle(930f, 350f, 68f * pulse, gridPaint)
                gridPaint.color = col1
                canvas.drawCircle(150f, 1420f, 92f * pulse, gridPaint)
            }
            MotionShapeMotif.EDITORIAL_LINES -> {
                gridPaint.color = col1
                gridPaint.strokeWidth = 2f
                val lineW = 240f + 60f * p.easeOutCubic((lt / 0.5f).coerceIn(0f, 1f))
                canvas.drawLine(64f, 198f, 64f + lineW, 198f, gridPaint)
                canvas.drawLine(LOGICAL_W - 64f - lineW, 1525f, LOGICAL_W - 64f, 1525f, gridPaint)
            }
            MotionShapeMotif.ROUNDED_GLASS -> Unit
        }
    }
}
