package com.dadeyar.studio.motion.engine.templates

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.W
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate
import kotlin.math.cos
import kotlin.math.sin

class BrandingTechTemplates(private val p: TemplateDrawPrimitives) {

    fun render(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float): Boolean {
        when (sc.template) {
            SceneTemplate.HERO_LOGO -> heroLogo(canvas, sc, theme, lt)
            SceneTemplate.CINEMATIC_TITLE -> cinematicTitle(canvas, sc, theme, lt)
            SceneTemplate.NEON_GLITCH_REVEAL -> neonGlitchReveal(canvas, sc, theme, lt)
            SceneTemplate.MINIMAL_BADGE_INTRO -> minimalBadgeIntro(canvas, sc, theme, lt)
            SceneTemplate.SPLIT_CURTAIN_REVEAL -> splitCurtainReveal(canvas, sc, theme, lt)
            SceneTemplate.GRADIENT_WAVE_TITLE -> gradientWaveTitle(canvas, sc, theme, lt)
            SceneTemplate.SPOTLIGHT_EMBLEM -> spotlightEmblem(canvas, sc, theme, lt)
            SceneTemplate.CHAT_BOTS -> chatBots(canvas, sc, theme, lt)
            SceneTemplate.HUB_CONNECT -> hubConnect(canvas, sc, theme, lt)
            SceneTemplate.DUAL_SYNC -> dualSync(canvas, sc, theme, lt)
            SceneTemplate.CODE_TERMINAL_TYPING -> codeTerminalTyping(canvas, sc, theme, lt)
            SceneTemplate.NEURAL_NODES_FLOW -> neuralNodesFlow(canvas, sc, theme, lt)
            SceneTemplate.API_PIPELINE_STEPS -> apiPipelineSteps(canvas, sc, theme, lt)
            SceneTemplate.HUD_SCANNER_CARD -> hudScannerCard(canvas, sc, theme, lt)
            else -> return false
        }
        return true
    }

    private fun heroLogo(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val logoP = p.animSpring(lt, 0.05f, 0.55f)
        val cx = W / 2f
        val cy = 530f + (1f - logoP) * 45f

        for (idx in 0..1) {
            val phase = ((lt * 0.75f) + idx * 0.5f) % 1f
            val r = 135f + phase * 145f
            p.strokePaint.color = p.withAlpha(theme.accentPrimary.toInt(), ((1f - phase) * 180).toInt())
            p.strokePaint.strokeWidth = 3.5f
            canvas.drawCircle(cx, cy, r, p.strokePaint)
        }

        val coreRect = RectF(cx - 125f, cy - 125f, cx + 125f, cy + 125f)
        p.drawGradientRect(canvas, coreRect, 62f, theme.accentPrimary.toInt(), theme.orb1.toInt(), theme.accentSecondary.toInt())

        val onCore = p.contrastOnSolid(theme.accentPrimary.toInt())
        p.strokePaint.color = onCore
        p.strokePaint.strokeWidth = 7f
        canvas.drawRoundRect(RectF(cx - 56f, cy - 46f, cx + 56f, cy + 46f), 26f, 26f, p.strokePaint)
        p.accentPaint.color = onCore
        canvas.drawCircle(cx - 22f, cy - 6f, 10f, p.accentPaint)
        canvas.drawCircle(cx + 22f, cy - 6f, 10f, p.accentPaint)
        canvas.drawArc(RectF(cx - 24f, cy + 2f, cx + 24f, cy + 28f), 15f, 150f, false, p.strokePaint)

        val titleP = p.animSpring(lt, 0.35f, 0.5f)
        canvas.save()
        canvas.translate(0f, (1f - titleP) * 40f)
        p.drawWrappedText(canvas, sc.headline, 84f, 725f, W - 168f, 68f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, 100f, 845f, W - 200f, 38f, p.tfBold, theme.textSecondary.toInt())
        canvas.restore()

        val pills = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "سریع و هوشمند", iconText = "⚡"), MotionSceneCardItem(title = "آماده انتشار", iconText = "✨"))).take(2)
        pills.forEachIndexed { idx, card ->
            val pp = p.animSpring(lt, 0.9f + idx * 0.4f, 0.45f)
            val y = 1030f + (1f - pp) * 40f
            val cxPill = if (idx == 0) W / 2f + 225f else W / 2f - 225f
            val col = if (idx == 0) theme.accentPrimary.toInt() else theme.accentSecondary.toInt()
            p.drawPill(canvas, cxPill, y, 405f, 92f, "${card.iconText}  ${card.title}", p.withAlpha(col, if (theme.isLight) 34 else 48), p.withAlpha(col, 175), theme.textPrimary.toInt(), 28f)
        }
    }

    private fun cinematicTitle(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val barP = p.easeOutCubic(p.animLinear(lt, 0.1f, 0.7f))
        val lineW = 780f * barP
        val cy = 760f

        p.drawGradientRect(canvas, RectF(W / 2f - lineW / 2f, cy, W / 2f + lineW / 2f, cy + 6f), 3f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        val topP = p.animSpring(lt, 0.25f, 0.55f)
        p.drawWrappedText(canvas, sc.headline, 90f, 540f + (1f - topP) * 50f, W - 180f, 74f, p.tfBlack, theme.textPrimary.toInt())
        val subP = p.animSpring(lt, 0.6f, 0.5f)
        p.drawWrappedText(canvas, sc.subheadline.ifBlank { "معرفی ویژه" }, 110f, 815f + (1f - subP) * 35f, W - 220f, 38f, p.tfBold, theme.accentPrimary.toInt())

        val badges = sc.cards.take(3)
        badges.forEachIndexed { i, c ->
            val bp = p.animSpring(lt, 1.0f + i * 0.25f)
            p.drawPill(canvas, W / 2f, 990f + i * 96f + (1f - bp) * 30f, 620f, 74f, "${c.iconText}  ${c.title}", p.withAlpha(theme.cardBg.toInt(), 220), p.withAlpha(theme.accentPrimary.toInt(), 140), theme.textPrimary.toInt(), 27f)
        }
    }

    private fun neonGlitchReveal(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val jitter = if ((lt * 10f).toInt() % 7 == 0) sin(lt * 70f) * 14f else 2f
        val box = RectF(84f, 440f, W - 84f, 940f)
        p.drawGlassRect(canvas, box, 34f, theme, borderCol = theme.accentSecondary.toInt(), strokeWidth = 3f)

        p.drawWrappedText(canvas, sc.headline, 110f - jitter, 545f, W - 220f, 66f, p.tfBlack, theme.accentPrimary.toInt())
        p.drawWrappedText(canvas, sc.headline, 110f + jitter, 549f, W - 220f, 66f, p.tfBlack, theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, sc.headline, 110f, 547f, W - 220f, 66f, p.tfBlack, theme.textPrimary.toInt())

        p.drawPill(canvas, W / 2f, 830f, 540f, 82f, sc.subheadline.ifBlank { "نسل جدید ⚡" }, p.withAlpha(theme.accentPrimary.toInt(), if (theme.isLight) 36 else 55), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 30f)
    }

    private fun minimalBadgeIntro(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sp = p.animSpring(lt, 0.1f, 0.55f)
        val rect = RectF(100f, 410f + (1f - sp) * 50f, W - 100f, 1120f + (1f - sp) * 50f)
        p.drawGlassRect(canvas, rect, 44f, theme)

        val icon = sc.cards.firstOrNull()?.iconText?.ifBlank { "✨" } ?: "✨"
        val emblem = RectF(W / 2f - 85f, rect.top + 60f, W / 2f + 85f, rect.top + 230f)
        p.drawGradientRect(canvas, emblem, 46f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(canvas, icon, emblem.centerX(), emblem.centerY() + 26f, 72f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)

        p.drawWrappedText(canvas, sc.headline, rect.left + 44f, rect.top + 275f, rect.width() - 88f, 56f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, rect.left + 56f, rect.top + 435f, rect.width() - 112f, 32f, p.tfBold, theme.textSecondary.toInt())
    }

    private fun splitCurtainReveal(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val openP = p.easeOutCubic(p.animLinear(lt, 0.1f, 0.75f))
        val cx = W / 2f
        val gap = openP * 410f
        p.drawGlassRect(canvas, RectF(64f, 380f, cx - gap + 120f, 1180f), 32f, theme, borderCol = theme.accentPrimary.toInt())
        p.drawGlassRect(canvas, RectF(cx + gap - 120f, 380f, W - 64f, 1180f), 32f, theme, borderCol = theme.accentSecondary.toInt())

        val textP = p.animSpring(lt, 0.45f, 0.5f)
        val centerBox = RectF(130f, 540f + (1f - textP) * 40f, W - 130f, 1020f + (1f - textP) * 40f)
        p.drawGlassRect(canvas, centerBox, 38f, theme, borderCol = theme.accentPrimary.toInt(), strokeWidth = 3f)
        p.drawWrappedText(canvas, sc.headline, centerBox.left + 36f, centerBox.top + 70f, centerBox.width() - 72f, 58f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, centerBox.left + 36f, centerBox.top + 260f, centerBox.width() - 72f, 34f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun gradientWaveTitle(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val waveRect = RectF(72f, 430f, W - 72f, 1080f)
        p.drawGradientRect(canvas, waveRect, 48f, theme.orb1.toInt(), theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        val onGrad = p.contrastOnSolid(theme.accentPrimary.toInt())
        p.strokePaint.color = p.withAlpha(onGrad, 95)
        p.strokePaint.strokeWidth = 3f
        val path = Path()
        for (i in 0..24) {
            val x = waveRect.left + (waveRect.width() * i / 24f)
            val y = waveRect.bottom - 140f + sin(lt * 4f + i * 0.45f) * 28f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, p.strokePaint)

        val tp = p.animSpring(lt, 0.15f)
        p.drawWrappedText(canvas, sc.headline, waveRect.left + 44f, waveRect.top + 110f + (1f - tp) * 40f, waveRect.width() - 88f, 64f, p.tfBlack, onGrad)
        p.drawWrappedText(canvas, sc.subheadline, waveRect.left + 44f, waveRect.top + 320f, waveRect.width() - 88f, 34f, p.tfBold, p.withAlpha(onGrad, 230))
    }

    private fun spotlightEmblem(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sx = W / 2f + cos(lt * 1.5f) * 180f
        val sy = 620f + sin(lt * 1.2f) * 90f
        p.accentPaint.shader = RadialGradient(sx, sy, 360f, intArrayOf(p.withAlpha(theme.accentPrimary.toInt(), 130), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(sx, sy, 360f, p.accentPaint)
        p.accentPaint.shader = null

        val sp = p.animSpring(lt, 0.15f)
        p.drawGlassRect(canvas, RectF(110f, 430f + (1f - sp) * 40f, W - 110f, 1080f + (1f - sp) * 40f), 42f, theme)
        p.drawWrappedText(canvas, sc.headline, 150f, 560f, W - 300f, 64f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, 160f, 800f, W - 320f, 34f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun chatBots(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val hookP = p.animSpring(lt, 0.05f, 0.45f)
        if (sc.headline.isNotBlank()) {
            val y = 290f + (1f - hookP) * 34f
            p.drawPill(canvas, W / 2f, y, W - 260f, 86f, sc.headline, p.withAlpha(theme.accentPrimary.toInt(), if (theme.isLight) 42 else 115), p.withAlpha(theme.textPrimary.toInt(), 90), theme.textPrimary.toInt(), 30f)
        }
        val winP = p.animSpring(lt, 0.22f, 0.50f)
        val winRect = RectF(76f, 390f + (1f - winP) * 50f, W - 76f, 1210f + (1f - winP) * 50f)
        p.drawGlassRect(canvas, winRect, 40f, theme)
        p.drawSingleText(canvas, sc.subheadline.ifBlank { "تیم دستیارهای هوشمند" }, winRect.right - 40f, winRect.top + 74f, 36f, p.tfBlack, theme.accentPrimary.toInt(), Paint.Align.RIGHT)
        p.drawPill(canvas, winRect.left + 150f, winRect.top + 64f, 220f, 52f, "● آنلاین و آماده", Color.argb(46, 16, 185, 129), 0xFF10B981.toInt(), if (theme.isLight) 0xFF047857.toInt() else 0xFF34D399.toInt(), 22f)

        val cards = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "دستیار اول", subtitle = "وظیفه با موفقیت انجام شد ✓", iconText = "🤖"),
            MotionSceneCardItem(title = "تحلیل‌گر", subtitle = "گزارش آماده بررسی است ✓", iconText = "🔍"),
            MotionSceneCardItem(title = "پاسخگو", subtitle = "پیام‌ها مدیریت شدند ✓", iconText = "⚡")
        )).take(3)

        val gradients = listOf(intArrayOf(0xFF6366F1.toInt(), 0xFF3B82F6.toInt()), intArrayOf(0xFFEC4899.toInt(), 0xFF8B5CF6.toInt()), intArrayOf(0xFF10B981.toInt(), 0xFF06B6D4.toInt()))
        cards.forEachIndexed { i, card ->
            val rp = p.animSpring(lt, 0.5f + i * 0.5f)
            val top = winRect.top + 155f + i * 214f + (1f - rp) * 40f
            val row = RectF(winRect.left + 34f, top, winRect.right - 34f, top + 188f)
            p.drawGlassRect(canvas, row, 28f, theme)
            val av = RectF(row.right - 122f, row.centerY() - 46f, row.right - 30f, row.centerY() + 46f)
            p.drawGradientRect(canvas, av, 24f, gradients[i][0], gradients[i][1])
            p.drawSingleText(canvas, card.iconText.ifBlank { "🤖" }, av.centerX(), av.centerY() + 14f, 40f, p.tfBold, Color.WHITE, Paint.Align.CENTER)
            p.drawPill(canvas, row.left + 74f, row.centerY(), 100f, 46f, card.badge.ifBlank { "فعال" }, p.withAlpha(theme.accentPrimary.toInt(), 45), p.withAlpha(theme.accentPrimary.toInt(), 120), theme.accentPrimary.toInt(), 22f)
            p.drawSingleText(canvas, card.title, av.left - 24f, row.top + 76f, 32f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawWrappedText(canvas, card.subtitle, row.left + 140f, row.top + 96f, av.left - row.left - 164f, 24f, p.tfRegular, theme.textSecondary.toInt(), Layout.Alignment.ALIGN_NORMAL)
        }
    }

    private fun hubConnect(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val titleP = p.animSpring(lt, 0.05f)
        p.drawWrappedText(canvas, sc.headline, 80f, 265f + (1f - titleP) * 35f, W - 160f, 46f, p.tfBlack, theme.accentPrimary.toInt())

        val hubP = p.animSpring(lt, 0.25f)
        val hubRect = RectF(260f, 440f + (1f - hubP) * 40f, W - 260f, 610f + (1f - hubP) * 40f)
        p.drawGradientRect(canvas, hubRect, 34f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.strokePaint.color = theme.accentPrimary.toInt()
        p.strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(hubRect, 34f, 34f, p.strokePaint)
        p.drawSingleText(canvas, sc.subheadline.ifBlank { "هسته مرکزی" }, hubRect.centerX(), hubRect.centerY() + 12f, 40f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)

        val cards = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "ابزار ۱", subtitle = "متصل ✓", iconText = "C"),
            MotionSceneCardItem(title = "ابزار ۲", subtitle = "متصل ✓", iconText = "X"),
            MotionSceneCardItem(title = "ابزار ۳", subtitle = "متصل ✓", iconText = "G")
        )).take(3)
        val targets = listOf(210f, 540f, 870f)
        val cols = intArrayOf(0xFFF59E0B.toInt(), 0xFF10B981.toInt(), 0xFF8B5CF6.toInt())

        cards.forEachIndexed { idx, card ->
            val tx = targets[idx]
            p.drawDashedArrow(canvas, W / 2f, hubRect.bottom, tx, 890f, cols[idx], -(lt * 95f))
            val cp = p.animSpring(lt, 0.7f + idx * 0.4f)
            val cTop = 890f + (1f - cp) * 45f
            val cRect = RectF(tx - 143f, cTop, tx + 143f, cTop + 340f)
            p.drawGlassRect(canvas, cRect, 32f, theme, borderCol = p.withAlpha(cols[idx], 160))
            p.drawGradientRect(canvas, RectF(tx - 46f, cTop + 36f, tx + 46f, cTop + 128f), 24f, cols[idx], p.withAlpha(cols[idx], 200))
            p.drawSingleText(canvas, card.iconText.ifBlank { "★" }, tx, cTop + 96f, 38f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
            p.drawWrappedText(canvas, card.title, cRect.left + 16f, cTop + 160f, cRect.width() - 32f, 28f, p.tfBlack, theme.textPrimary.toInt())
            p.drawPill(canvas, tx, cTop + 274f, 168f, 48f, card.subtitle.ifBlank { "متصل ✓" }, Color.argb(52, 16, 185, 129), 0xFF10B981.toInt(), if (theme.isLight) 0xFF047857.toInt() else 0xFF34D399.toInt(), 22f)
        }
    }

    private fun dualSync(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val cards = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "موبایل", subtitle = "دستور ارسال شد", iconText = "📱"), MotionSceneCardItem(title = "تبلت/سیستم", subtitle = "اجرا شد ✅", iconText = "💻")))
        val p1 = p.animSpring(lt, 0.1f)
        val p2 = p.animSpring(lt, 0.4f)
        val rRect = RectF(W - 440f, 390f + (1f - p1) * 40f, W - 80f, 730f + (1f - p1) * 40f)
        val lRect = RectF(80f, 390f + (1f - p2) * 40f, 440f, 730f + (1f - p2) * 40f)

        p.drawGlassRect(canvas, rRect, 32f, theme)
        p.drawSingleText(canvas, cards[0].iconText, rRect.centerX(), rRect.top + 100f, 62f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
        p.drawSingleText(canvas, cards[0].title, rRect.centerX(), rRect.top + 175f, 30f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
        p.drawPill(canvas, rRect.centerX(), rRect.top + 258f, 300f, 68f, cards[0].subtitle, p.withAlpha(theme.accentPrimary.toInt(), 50), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 22f)

        p.drawGlassRect(canvas, lRect, 32f, theme)
        p.drawSingleText(canvas, cards[1].iconText, lRect.centerX(), lRect.top + 100f, 62f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
        p.drawSingleText(canvas, cards[1].title, lRect.centerX(), lRect.top + 175f, 30f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
        p.drawPill(canvas, lRect.centerX(), lRect.top + 258f, 300f, 68f, cards[1].subtitle, Color.argb(50, 16, 185, 129), 0xFF10B981.toInt(), theme.textPrimary.toInt(), 22f)

        p.drawDashedArrow(canvas, rRect.left - 14f, 560f, lRect.right + 14f, 560f, theme.accentPrimary.toInt(), lt * 110f)

        val bp = p.animSpring(lt, 0.9f)
        val card = RectF(100f, 860f + (1f - bp) * 45f, W - 100f, 1180f + (1f - bp) * 45f)
        p.drawGlassRect(canvas, card, 38f, theme, borderCol = p.withAlpha(theme.accentPrimary.toInt(), 160))
        p.drawWrappedText(canvas, sc.headline, card.left + 40f, card.top + 60f, card.width() - 80f, 44f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, card.left + 40f, card.top + 185f, card.width() - 80f, 32f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun codeTerminalTyping(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val term = RectF(76f, 340f, W - 76f, 1120f)
        p.cardPaint.shader = null
        p.cardPaint.color = 0xEE0B1020.toInt()
        canvas.drawRoundRect(term, 32f, 32f, p.cardPaint)
        p.strokePaint.color = p.withAlpha(theme.accentPrimary.toInt(), 150)
        p.strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(term, 32f, 32f, p.strokePaint)

        p.accentPaint.color = 0xFFEF4444.toInt(); canvas.drawCircle(term.left + 44f, term.top + 42f, 11f, p.accentPaint)
        p.accentPaint.color = 0xFFF59E0B.toInt(); canvas.drawCircle(term.left + 80f, term.top + 42f, 11f, p.accentPaint)
        p.accentPaint.color = 0xFF10B981.toInt(); canvas.drawCircle(term.left + 116f, term.top + 42f, 11f, p.accentPaint)
        p.drawSingleText(canvas, "dadeyar-ai-terminal", term.right - 36f, term.top + 50f, 24f, p.tfBold, 0xFF64748B.toInt(), Paint.Align.RIGHT)

        p.drawWrappedText(canvas, sc.headline, term.left + 40f, term.top + 110f, term.width() - 80f, 42f, p.tfBlack, 0xFF67E8F9.toInt())
        val lines = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "> Initializing AI agent pipeline..."),
            MotionSceneCardItem(title = "> Connecting Persian TTS engine..."),
            MotionSceneCardItem(title = "✓ Build complete: 1080x1920 Ready!")
        )).take(4)

        lines.forEachIndexed { idx, line ->
            val appear = p.animLinear(lt, 0.35f + idx * 0.65f, 0.55f)
            if (appear > 0.02f) {
                val txt = line.title.take((line.title.length * appear).toInt().coerceAtLeast(1))
                val col = if (idx == lines.lastIndex) 0xFF34D399.toInt() else 0xFFE2E8F0.toInt()
                p.drawWrappedText(canvas, txt, term.left + 44f, term.top + 280f + idx * 105f, term.width() - 88f, 29f, p.tfBold, col, Layout.Alignment.ALIGN_NORMAL)
            }
        }
    }

    private fun neuralNodesFlow(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val nodes = listOf(280f to 560f, 800f to 560f, 540f to 800f, 260f to 1050f, 820f to 1050f)
        val edges = listOf(0 to 2, 1 to 2, 2 to 3, 2 to 4, 0 to 1, 3 to 4)
        edges.forEachIndexed { idx, (a, b) ->
            p.drawDashedArrow(canvas, nodes[a].first, nodes[a].second, nodes[b].first, nodes[b].second, theme.accentPrimary.toInt(), -(lt * 70f + idx * 15f))
        }
        val cards = p.safeCards(sc, 5, List(5) { MotionSceneCardItem(title = "نود ${it + 1}", iconText = "🧠") })
        nodes.forEachIndexed { i, (nx, ny) ->
            val pulse = 1f + 0.06f * sin(lt * 4f + i)
            val r = 74f * pulse
            p.drawGradientRect(canvas, RectF(nx - r, ny - r, nx + r, ny + r), r, TemplateDrawPrimitives.PALETTE[i % 5], theme.accentPrimary.toInt())
            p.drawSingleText(canvas, cards[i].iconText.ifBlank { "⚡" }, nx, ny + 16f, 42f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
            p.drawSingleText(canvas, cards[i].title, nx, ny + r + 42f, 26f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
        }
    }

    private fun apiPipelineSteps(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 280f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val steps = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "ورودی ایده", subtitle = "دریافت موضوع و پرامپت", iconText = "۱"),
            MotionSceneCardItem(title = "پردازش هوشمند", subtitle = "تولید سکانس و صدا", iconText = "۲"),
            MotionSceneCardItem(title = "خروجی نهایی", subtitle = "فایل آماده ریلز", iconText = "۳")
        )).take(3)
        steps.forEachIndexed { i, st ->
            val sp = p.animSpring(lt, 0.25f + i * 0.55f)
            val top = 460f + i * 260f + (1f - sp) * 40f
            val box = RectF(100f, top, W - 100f, top + 190f)
            p.drawGlassRect(canvas, box, 30f, theme, borderCol = TemplateDrawPrimitives.PALETTE[i])
            p.drawGradientRect(canvas, RectF(box.right - 130f, box.centerY() - 45f, box.right - 36f, box.centerY() + 45f), 26f, TemplateDrawPrimitives.PALETTE[i], theme.accentPrimary.toInt())
            p.drawSingleText(canvas, st.iconText.ifBlank { "${i + 1}" }, box.right - 83f, box.centerY() + 14f, 36f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
            p.drawSingleText(canvas, st.title, box.right - 160f, box.top + 82f, 34f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, st.subtitle, box.right - 160f, box.top + 136f, 25f, p.tfRegular, theme.textSecondary.toInt(), Paint.Align.RIGHT)
            if (i < 2) {
                p.drawDashedArrow(canvas, W / 2f, box.bottom + 4f, W / 2f, box.bottom + 66f, theme.accentPrimary.toInt(), -(lt * 80f))
            }
        }
    }

    private fun hudScannerCard(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 380f, W - 90f, 1140f)
        p.drawGlassRect(canvas, box, 36f, theme, borderCol = theme.accentPrimary.toInt(), strokeWidth = 3f)
        val scanY = box.top + 60f + ((sin(lt * 2.5f) * 0.5f + 0.5f) * (box.height() - 120f))
        p.drawGradientRect(canvas, RectF(box.left + 20f, scanY, box.right - 20f, scanY + 6f), 3f, Color.TRANSPARENT, theme.accentPrimary.toInt(), Color.TRANSPARENT)

        p.drawSingleText(canvas, "SYSTEM SCAN // ACTIVE", box.centerX(), box.top + 66f, 24f, p.tfBold, theme.accentPrimary.toInt(), Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, box.left + 44f, box.top + 160f, box.width() - 88f, 54f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, box.left + 44f, box.top + 420f, box.width() - 88f, 32f, p.tfBold, theme.textSecondary.toInt())
    }
}
