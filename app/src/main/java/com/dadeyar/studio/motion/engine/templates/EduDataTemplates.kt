package com.dadeyar.studio.motion.engine.templates

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.PALETTE
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.W
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate
import kotlin.math.min

class EduDataTemplates(private val p: TemplateDrawPrimitives) {

    fun render(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float): Boolean {
        when (sc.template) {
            SceneTemplate.FEATURE_GRID -> featureGrid(canvas, sc, theme, lt)
            SceneTemplate.NUMBERED_STEPS_3 -> numberedSteps(canvas, sc, theme, lt, 3)
            SceneTemplate.NUMBERED_STEPS_5 -> numberedSteps(canvas, sc, theme, lt, 5)
            SceneTemplate.CHECKLIST_ANIMATED -> checklistAnimated(canvas, sc, theme, lt)
            SceneTemplate.MINDMAP_BRANCHES -> mindmapBranches(canvas, sc, theme, lt)
            SceneTemplate.PROS_CONS_SPLIT -> prosConsSplit(canvas, sc, theme, lt)
            SceneTemplate.TIMELINE_VERTICAL -> timelineVertical(canvas, sc, theme, lt)
            SceneTemplate.BIG_STAT_COUNTER -> bigStatCounter(canvas, sc, theme, lt)
            SceneTemplate.BAR_CHART_RISING -> barChartRising(canvas, sc, theme, lt)
            SceneTemplate.DONUT_PERCENT_RING -> donutPercentRing(canvas, sc, theme, lt)
            SceneTemplate.GROWTH_LINE_GRAPH -> growthLineGraph(canvas, sc, theme, lt)
            SceneTemplate.THREE_METRICS_ROW -> threeMetricsRow(canvas, sc, theme, lt)
            SceneTemplate.PRICE_TIER_COMPARE -> priceTierCompare(canvas, sc, theme, lt)
            SceneTemplate.KPI_DASHBOARD_MINI -> kpiDashboardMini(canvas, sc, theme, lt)
            else -> return false
        }
        return true
    }

    private fun featureGrid(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val bp = p.animSpring(lt, 0.1f)
        val banner = RectF(84f, 330f + (1f - bp) * 45f, W - 84f, 520f + (1f - bp) * 45f)
        p.drawGlassRect(canvas, banner, 34f, theme, borderCol = theme.accentPrimary.toInt(), strokeWidth = 2.5f)

        val sh = RectF(banner.right - 144f, banner.centerY() - 54f, banner.right - 36f, banner.centerY() + 54f)
        p.drawGradientRect(canvas, sh, 28f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(canvas, "✨", sh.centerX(), sh.centerY() + 16f, 48f, p.tfBold, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)
        p.drawSingleText(canvas, sc.headline, sh.left - 24f, banner.top + 82f, 34f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
        p.drawWrappedText(canvas, sc.subheadline, banner.left + 26f, banner.top + 104f, sh.left - banner.left - 50f, 24f, p.tfBold, theme.accentPrimary.toInt(), Layout.Alignment.ALIGN_NORMAL)

        val cards = p.safeCards(sc, 4, List(4) { MotionSceneCardItem(title = "ویژگی ${it + 1}", subtitle = "آماده استفاده", iconText = "★") }).take(4)
        val colW = 436f
        val rowH = 220f
        cards.forEachIndexed { i, card ->
            val cp = p.animSpring(lt, 0.65f + i * 0.35f)
            val col = i % 2
            val row = i / 2
            val left = if (col == 0) W - 84f - colW else 84f
            val top = 580f + row * (rowH + 32f) + (1f - cp) * 40f
            val rect = RectF(left, top, left + colW, top + rowH)
            p.drawGlassRect(canvas, rect, 30f, theme)
            val iconR = RectF(rect.right - 112f, rect.centerY() - 42f, rect.right - 28f, rect.centerY() + 42f)
            p.drawGradientRect(canvas, iconR, 22f, PALETTE[i % PALETTE.size], PALETTE[(i + 1) % PALETTE.size])
            p.drawSingleText(canvas, card.iconText.ifBlank { "★" }, iconR.centerX(), iconR.centerY() + 13f, 34f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
            p.drawCheckCircle(canvas, rect.left + 44f, rect.centerY(), 22f)
            p.drawSingleText(canvas, card.title, iconR.left - 18f, rect.centerY() - 6f, 28f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, card.subtitle, iconR.left - 18f, rect.centerY() + 34f, 22f, p.tfRegular, theme.textSecondary.toInt(), Paint.Align.RIGHT)
        }
    }

    private fun numberedSteps(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float, count: Int) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val items = p.safeCards(sc, count, List(count) { MotionSceneCardItem(title = "نکته مهم شماره ${it + 1}", subtitle = "توضیح کوتاه آموزشی") }).take(count)
        val rowH = if (count <= 3) 200f else 138f
        val gap = if (count <= 3) 34f else 20f
        val startY = 430f

        items.forEachIndexed { i, item ->
            val sp = p.animSpring(lt, 0.25f + i * 0.35f)
            val top = startY + i * (rowH + gap) + (1f - sp) * 40f
            val box = RectF(84f, top, W - 84f, top + rowH)
            p.drawGlassRect(canvas, box, 28f, theme, borderCol = p.withAlpha(PALETTE[i % 5], 120))
            val badgeR = if (count <= 3) 42f else 32f
            val cx = box.right - 64f
            val cy = box.centerY()
            p.drawGradientRect(canvas, RectF(cx - badgeR, cy - badgeR, cx + badgeR, cy + badgeR), badgeR, PALETTE[i % 5], theme.accentPrimary.toInt())
            p.drawSingleText(canvas, "${i + 1}", cx, cy + 12f, if (count <= 3) 34f else 28f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
            p.drawSingleText(canvas, item.title, cx - badgeR - 22f, box.centerY() + if (item.subtitle.isBlank()) 10f else -8f, if (count <= 3) 34f else 28f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            if (item.subtitle.isNotBlank()) {
                p.drawSingleText(canvas, item.subtitle, cx - badgeR - 22f, box.centerY() + 34f, 22f, p.tfRegular, theme.textSecondary.toInt(), Paint.Align.RIGHT)
            }
        }
    }

    private fun checklistAnimated(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val items = p.safeCards(sc, 4, List(4) { MotionSceneCardItem(title = "مورد چک‌لیست ${it + 1}") }).take(4)
        items.forEachIndexed { i, item ->
            val sp = p.animSpring(lt, 0.2f + i * 0.4f)
            val box = RectF(90f, 440f + i * 195f + (1f - sp) * 35f, W - 90f, 595f + i * 195f + (1f - sp) * 35f)
            p.drawGlassRect(canvas, box, 28f, theme)
            val checked = lt > (0.6f + i * 0.55f)
            p.drawCheckCircle(canvas, box.right - 64f, box.centerY(), 28f, if (checked) 0xFF10B981.toInt() else 0xFF64748B.toInt(), if (checked) "✓" else "•")
            p.drawSingleText(canvas, item.title, box.right - 115f, box.centerY() + 11f, 32f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
        }
    }

    private fun mindmapBranches(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val cx = W / 2f
        val cy = 760f
        val branches = p.safeCards(sc, 4, List(4) { MotionSceneCardItem(title = "شاخه ${it + 1}", iconText = "💡") }).take(4)
        val targets = listOf(260f to 450f, 820f to 450f, 260f to 1080f, 820f to 1080f)

        targets.forEachIndexed { i, (tx, ty) ->
            p.drawDashedArrow(canvas, cx, cy, tx, ty, PALETTE[i % 5], -(lt * 80f))
            val bp = p.animSpring(lt, 0.4f + i * 0.25f)
            val card = RectF(tx - 175f, ty - 85f + (1f - bp) * 30f, tx + 175f, ty + 85f + (1f - bp) * 30f)
            p.drawGlassRect(canvas, card, 28f, theme, borderCol = PALETTE[i % 5])
            p.drawSingleText(canvas, "${branches[i].iconText} ${branches[i].title}", card.centerX(), card.centerY() + 10f, 26f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
        }
        val cp = p.animSpring(lt, 0.1f)
        val hub = RectF(cx - 210f, cy - 95f + (1f - cp) * 30f, cx + 210f, cy + 95f + (1f - cp) * 30f)
        p.drawGradientRect(canvas, hub, 44f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, sc.headline, hub.left + 20f, hub.top + 52f, hub.width() - 40f, 32f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()))
    }

    private fun prosConsSplit(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val rightCol = RectF(W / 2f + 16f, 420f, W - 64f, 1180f)
        val leftCol = RectF(64f, 420f, W / 2f - 16f, 1180f)
        p.drawGlassRect(canvas, rightCol, 32f, theme, borderCol = 0xFF10B981.toInt())
        p.drawGlassRect(canvas, leftCol, 32f, theme, borderCol = 0xFFF43F5E.toInt())

        val greenTxt = if (theme.isLight) 0xFF047857.toInt() else 0xFF34D399.toInt()
        val redTxt = if (theme.isLight) 0xFFBE123C.toInt() else 0xFFFB7185.toInt()
        p.drawPill(canvas, rightCol.centerX(), rightCol.top + 60f, 260f, 58f, "مزایا ✓", Color.argb(48, 16, 185, 129), 0xFF10B981.toInt(), greenTxt, 28f)
        p.drawPill(canvas, leftCol.centerX(), leftCol.top + 60f, 260f, 58f, "معایب ✕", Color.argb(48, 244, 63, 94), 0xFFF43F5E.toInt(), redTxt, 28f)

        val cards = p.safeCards(sc, 4, listOf(
            MotionSceneCardItem(title = "سرعت بالا"),
            MotionSceneCardItem(title = "هزینه اولیه"),
            MotionSceneCardItem(title = "کاربری ساده"),
            MotionSceneCardItem(title = "نیاز به اینترنت")
        )).take(4)
        cards.forEachIndexed { idx, c ->
            val col = if (idx % 2 == 0) rightCol else leftCol
            val rowIdx = idx / 2
            val cp = p.animSpring(lt, 0.4f + idx * 0.3f)
            val y = col.top + 180f + rowIdx * 220f + (1f - cp) * 30f
            p.drawWrappedText(canvas, "• ${c.title}", col.left + 24f, y, col.width() - 48f, 28f, p.tfBold, theme.textPrimary.toInt())
        }
    }

    private fun timelineVertical(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val lineX = W - 140f
        p.drawDashedArrow(canvas, lineX, 440f, lineX, 1140f, theme.accentPrimary.toInt(), -(lt * 70f))
        val items = p.safeCards(sc, 3, List(3) { MotionSceneCardItem(title = "مرحله ${it + 1}", subtitle = "توضیح گام") }).take(3)
        items.forEachIndexed { i, item ->
            val sp = p.animSpring(lt, 0.3f + i * 0.45f)
            val cy = 500f + i * 280f + (1f - sp) * 35f
            p.accentPaint.color = PALETTE[i % 5]
            canvas.drawCircle(lineX, cy, 24f, p.accentPaint)
            val card = RectF(84f, cy - 90f, lineX - 50f, cy + 90f)
            p.drawGlassRect(canvas, card, 28f, theme)
            p.drawSingleText(canvas, item.title, card.right - 28f, card.top + 72f, 32f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, item.subtitle, card.right - 28f, card.top + 124f, 24f, p.tfRegular, theme.textSecondary.toInt(), Paint.Align.RIGHT)
        }
    }

    private fun bigStatCounter(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(100f, 400f, W - 100f, 1120f)
        p.drawGlassRect(canvas, box, 42f, theme, borderCol = theme.accentPrimary.toInt())
        val progress = p.easeOutCubic(p.animLinear(lt, 0.15f, 1.4f))
        val bigNum = sc.subheadline.ifBlank { "۳۰۰٪+" }
        p.drawWrappedText(canvas, sc.headline, box.left + 40f, box.top + 90f, box.width() - 80f, 42f, p.tfBlack, theme.textSecondary.toInt())
        canvas.save()
        val scFactor = 0.6f + 0.4f * progress
        canvas.scale(scFactor, scFactor, box.centerX(), box.centerY() + 30f)
        p.drawSingleText(canvas, bigNum, box.centerX(), box.centerY() + 70f, 132f, p.tfBlack, theme.accentPrimary.toInt(), Paint.Align.CENTER)
        canvas.restore()
    }

    private fun barChartRising(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val baseLineY = 1100f
        val bars = p.safeCards(sc, 4, listOf(
            MotionSceneCardItem(title = "بهار", subtitle = "۳۵٪"),
            MotionSceneCardItem(title = "تابستان", subtitle = "۵۵٪"),
            MotionSceneCardItem(title = "پاییز", subtitle = "۷۸٪"),
            MotionSceneCardItem(title = "زمستان", subtitle = "۹۵٪")
        )).take(4)
        val heights = floatArrayOf(220f, 340f, 470f, 600f)
        bars.forEachIndexed { i, b ->
            val grow = p.easeOutCubic(p.animLinear(lt, 0.25f + i * 0.25f, 0.8f))
            val h = heights[i] * grow
            val cx = 200f + i * 225f
            val rect = RectF(cx - 60f, baseLineY - h, cx + 60f, baseLineY)
            p.drawGradientRect(canvas, rect, 22f, PALETTE[i % 5], theme.accentPrimary.toInt())
            p.drawSingleText(canvas, b.subtitle.ifBlank { "${(heights[i] / 6).toInt()}٪" }, cx, rect.top - 18f, 28f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
            p.drawSingleText(canvas, b.title, cx, baseLineY + 46f, 25f, p.tfBold, theme.textSecondary.toInt(), Paint.Align.CENTER)
        }
    }

    private fun donutPercentRing(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 280f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val cx = W / 2f
        val cy = 780f
        val r = 240f
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        p.strokePaint.color = p.withAlpha(theme.textPrimary.toInt(), 35)
        p.strokePaint.strokeWidth = 38f
        canvas.drawCircle(cx, cy, r, p.strokePaint)

        val sweep = 295f * p.easeOutCubic(p.animLinear(lt, 0.2f, 1.3f))
        p.strokePaint.color = theme.accentPrimary.toInt()
        p.strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(oval, -90f, sweep, false, p.strokePaint)
        p.strokePaint.strokeCap = Paint.Cap.BUTT

        p.drawSingleText(canvas, sc.subheadline.ifBlank { "۸۲٪" }, cx, cy + 32f, 92f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
    }

    private fun growthLineGraph(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val frame = RectF(84f, 440f, W - 84f, 1120f)
        p.drawGlassRect(canvas, frame, 36f, theme)
        val pts = listOf(160f to 1020f, 360f to 930f, 560f to 840f, 750f to 640f, 920f to 520f)
        val prog = p.easeOutCubic(p.animLinear(lt, 0.2f, 1.4f))
        val path = Path().apply { moveTo(pts[0].first, pts[0].second) }
        val maxIdx = min(pts.lastIndex, (prog * pts.lastIndex).toInt() + 1)
        for (i in 1..maxIdx) {
            path.lineTo(pts[i].first, pts[i].second)
        }
        p.wirePaint.color = 0xFF10B981.toInt()
        p.wirePaint.strokeWidth = 10f
        canvas.drawPath(path, p.wirePaint)
        p.wirePaint.strokeWidth = 7f
        val endCol = if (theme.isLight) 0xFF047857.toInt() else 0xFF34D399.toInt()
        p.accentPaint.color = endCol
        canvas.drawCircle(pts[maxIdx].first, pts[maxIdx].second, 18f, p.accentPaint)
        p.drawSingleText(canvas, sc.subheadline.ifBlank { "رشد مستمر 📈" }, frame.centerX(), frame.top + 88f, 34f, p.tfBlack, endCol, Paint.Align.CENTER)
    }

    private fun threeMetricsRow(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 310f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val items = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "۱۰x", subtitle = "سرعت بیشتر", iconText = "⚡"),
            MotionSceneCardItem(title = "۱۰۰٪", subtitle = "رایگان", iconText = "💎"),
            MotionSceneCardItem(title = "۲۴/۷", subtitle = "فعال", iconText = "🚀")
        )).take(3)
        items.forEachIndexed { i, m ->
            val sp = p.animSpring(lt, 0.3f + i * 0.3f)
            val cx = 860f - i * 320f
            val card = RectF(cx - 140f, 550f + (1f - sp) * 45f, cx + 140f, 960f + (1f - sp) * 45f)
            p.drawGlassRect(canvas, card, 32f, theme, borderCol = PALETTE[i])
            p.drawSingleText(canvas, m.iconText, cx, card.top + 95f, 56f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
            p.drawSingleText(canvas, m.title, cx, card.top + 205f, 52f, p.tfBlack, PALETTE[i], Paint.Align.CENTER)
            p.drawWrappedText(canvas, m.subtitle, card.left + 16f, card.top + 275f, card.width() - 32f, 26f, p.tfBold, theme.textSecondary.toInt())
        }
    }

    private fun priceTierCompare(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val plans = p.safeCards(sc, 2, listOf(
            MotionSceneCardItem(title = "نسخه رایگان", subtitle = "امکانات پایه و شروع سریع", badge = "۰ تومان"),
            MotionSceneCardItem(title = "نسخه حرفه‌ای", subtitle = "تمام قابلیت‌های هوشمند", badge = "پیشنهادی ⭐")
        )).take(2)
        plans.forEachIndexed { i, plan ->
            val sp = p.animSpring(lt, 0.25f + i * 0.35f)
            val left = if (i == 0) W / 2f + 18f else 72f
            val right = if (i == 0) W - 72f else W / 2f - 18f
            val rect = RectF(left, 440f + (1f - sp) * 40f, right, 1140f + (1f - sp) * 40f)
            p.drawGlassRect(canvas, rect, 34f, theme, borderCol = if (i == 1) theme.accentPrimary.toInt() else null, strokeWidth = if (i == 1) 3.5f else 2f)
            p.drawPill(canvas, rect.centerX(), rect.top + 74f, rect.width() - 70f, 56f, plan.badge, p.withAlpha(PALETTE[i], 55), PALETTE[i], theme.textPrimary.toInt(), 24f)
            p.drawWrappedText(canvas, plan.title, rect.left + 26f, rect.top + 170f, rect.width() - 52f, 38f, p.tfBlack, theme.textPrimary.toInt())
            p.drawWrappedText(canvas, plan.subtitle, rect.left + 26f, rect.top + 330f, rect.width() - 52f, 28f, p.tfRegular, theme.textSecondary.toInt())
        }
    }

    private fun kpiDashboardMini(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val board = RectF(80f, 340f, W - 80f, 1160f)
        p.drawGlassRect(canvas, board, 38f, theme)
        p.drawSingleText(canvas, sc.headline, board.right - 36f, board.top + 78f, 36f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
        val items = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "بازدید ارگانیک", subtitle = "۸۸٪"),
            MotionSceneCardItem(title = "نرخ ذخیره (Save)", subtitle = "۷۴٪"),
            MotionSceneCardItem(title = "تعامل مخاطب", subtitle = "۹۲٪")
        )).take(3)
        val pcts = floatArrayOf(0.88f, 0.74f, 0.92f)
        items.forEachIndexed { i, kpi ->
            val y = board.top + 190f + i * 210f
            p.drawSingleText(canvas, kpi.title, board.right - 40f, y, 30f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, kpi.subtitle.ifBlank { "${(pcts[i] * 100).toInt()}٪" }, board.left + 40f, y, 30f, p.tfBlack, PALETTE[i], Paint.Align.LEFT)
            val track = RectF(board.left + 40f, y + 36f, board.right - 40f, y + 72f)
            p.cardPaint.color = p.withAlpha(theme.textPrimary.toInt(), 30)
            canvas.drawRoundRect(track, 18f, 18f, p.cardPaint)
            val animW = track.width() * pcts[i] * p.easeOutCubic(p.animLinear(lt, 0.3f + i * 0.25f, 1.0f))
            p.drawGradientRect(canvas, RectF(track.left, track.top, track.left + animW.coerceAtLeast(24f), track.bottom), 18f, PALETTE[i], theme.accentPrimary.toInt())
        }
    }
}
