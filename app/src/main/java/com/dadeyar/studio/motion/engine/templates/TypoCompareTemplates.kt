package com.dadeyar.studio.motion.engine.templates

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.PALETTE
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.W
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate
import kotlin.math.sin

class TypoCompareTemplates(private val p: TemplateDrawPrimitives) {

    fun render(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float): Boolean {
        when (sc.template) {
            SceneTemplate.KINETIC_BIG_HOOK -> kineticBigHook(canvas, sc, theme, lt)
            SceneTemplate.WORD_BY_WORD_POP -> wordByWordPop(canvas, sc, theme, lt)
            SceneTemplate.WARNING_MYTH_BUSTER -> warningMythBuster(canvas, sc, theme, lt)
            SceneTemplate.QUESTION_MARK_HOOK -> questionMarkHook(canvas, sc, theme, lt)
            SceneTemplate.QUOTE_EDITORIAL -> quoteEditorial(canvas, sc, theme, lt)
            SceneTemplate.HIGHLIGHT_MARKER_TEXT -> highlightMarkerText(canvas, sc, theme, lt)
            SceneTemplate.BOLD_STATEMENT_STACK -> boldStatementStack(canvas, sc, theme, lt)
            SceneTemplate.BEFORE_AFTER_SPLIT -> beforeAfterSplit(canvas, sc, theme, lt)
            SceneTemplate.VS_BATTLE_CARDS -> vsBattleCards(canvas, sc, theme, lt)
            SceneTemplate.OLD_VS_NEW_WAY -> oldVsNewWay(canvas, sc, theme, lt)
            SceneTemplate.RATING_STARS_REVIEW -> ratingStarsReview(canvas, sc, theme, lt)
            SceneTemplate.SWIPE_CARDS_STACK -> swipeCardsStack(canvas, sc, theme, lt)
            SceneTemplate.MATRIX_QUADRANT -> matrixQuadrant(canvas, sc, theme, lt)
            SceneTemplate.WINNER_BADGE_COMPARE -> winnerBadgeCompare(canvas, sc, theme, lt)
            else -> return false
        }
        return true
    }

    private fun kineticBigHook(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sp = p.animSpring(lt, 0.05f, 0.5f)
        canvas.save()
        canvas.scale(0.85f + 0.15f * sp, 0.85f + 0.15f * sp, W / 2f, 750f)
        p.drawWrappedText(canvas, sc.headline, 76f, 520f, W - 152f, 82f, p.tfBlack, theme.textPrimary.toInt())
        canvas.restore()
        if (sc.subheadline.isNotBlank()) {
            p.drawPill(canvas, W / 2f, 1020f, W - 220f, 92f, sc.subheadline, p.withAlpha(theme.accentSecondary.toInt(), if (theme.isLight) 42 else 68), theme.accentSecondary.toInt(), theme.textPrimary.toInt(), 32f)
        }
    }

    private fun wordByWordPop(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val words = sc.headline.split(" ").filter { it.isNotBlank() }.take(6)
        val startY = 420f
        words.forEachIndexed { idx, w ->
            val wp = p.animSpring(lt, idx * 0.25f, 0.4f)
            val col = if (idx % 2 == 0) theme.textPrimary.toInt() else theme.accentPrimary.toInt()
            p.drawSingleText(canvas, w, W / 2f, startY + idx * 120f + (1f - wp) * 35f, 68f, p.tfBlack, col, Paint.Align.CENTER)
        }
    }

    private fun warningMythBuster(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sp = p.animSpring(lt, 0.1f)
        val box = RectF(84f, 380f + (1f - sp) * 40f, W - 84f, 1140f + (1f - sp) * 40f)
        p.drawGlassRect(canvas, box, 38f, theme, borderCol = 0xFFF43F5E.toInt(), strokeWidth = 3.5f)
        val warnTxt = if (theme.isLight) 0xFF9F1239.toInt() else 0xFFFDA4AF.toInt()
        val okTxt = if (theme.isLight) 0xFF065F46.toInt() else 0xFF6EE7B7.toInt()
        p.drawPill(canvas, box.centerX(), box.top + 86f, 360f, 70f, "⚠️ اشتباه رایج!", Color.argb(55, 244, 63, 94), 0xFFF43F5E.toInt(), warnTxt, 30f)
        p.drawWrappedText(canvas, sc.headline, box.left + 44f, box.top + 190f, box.width() - 88f, 52f, p.tfBlack, theme.textPrimary.toInt())
        p.drawPill(canvas, box.centerX(), box.bottom - 140f, box.width() - 90f, 110f, sc.subheadline.ifBlank { "راه‌حل درستش اینه ✓" }, Color.argb(55, 16, 185, 129), 0xFF10B981.toInt(), okTxt, 30f)
    }

    private fun questionMarkHook(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val pulse = 1f + 0.08f * sin(lt * 5f)
        canvas.save()
        canvas.scale(pulse, pulse, W / 2f, 680f)
        p.drawSingleText(canvas, "؟", W / 2f, 830f, 440f, p.tfBlack, p.withAlpha(theme.accentPrimary.toInt(), 75), Paint.Align.CENTER)
        canvas.restore()
        p.drawWrappedText(canvas, sc.headline, 84f, 520f, W - 168f, 62f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, 100f, 940f, W - 200f, 34f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun quoteEditorial(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 400f, W - 90f, 1120f)
        p.drawGlassRect(canvas, box, 40f, theme)
        p.drawSingleText(canvas, "«", box.right - 56f, box.top + 135f, 140f, p.tfBlack, theme.accentPrimary.toInt(), Paint.Align.RIGHT)
        p.drawWrappedText(canvas, sc.headline, box.left + 56f, box.top + 195f, box.width() - 112f, 48f, p.tfBlack, theme.textPrimary.toInt())
        p.drawSingleText(canvas, "»", box.left + 56f, box.bottom - 120f, 140f, p.tfBlack, theme.accentSecondary.toInt(), Paint.Align.LEFT)
        p.drawSingleText(canvas, sc.subheadline, box.centerX(), box.bottom - 52f, 28f, p.tfBold, theme.textSecondary.toInt(), Paint.Align.CENTER)
    }

    private fun highlightMarkerText(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sweep = p.easeOutCubic(p.animLinear(lt, 0.25f, 0.9f))
        val mark = RectF(130f, 630f, 130f + (W - 260f) * sweep, 760f)
        p.drawGradientRect(canvas, mark, 20f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, sc.headline, 90f, 440f, W - 180f, 58f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, 110f, 650f, W - 220f, 46f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()))
    }

    private fun boldStatementStack(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val lines = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = sc.headline.ifBlank { "عبارت اول" }),
            MotionSceneCardItem(title = sc.subheadline.ifBlank { "عبارت دوم" }),
            MotionSceneCardItem(title = "نتیجه شگفت‌انگیز!")
        )).take(3)
        lines.forEachIndexed { i, item ->
            val sp = p.animSpring(lt, 0.15f + i * 0.35f)
            val r = RectF(84f, 410f + i * 240f + (1f - sp) * 40f, W - 84f, 590f + i * 240f + (1f - sp) * 40f)
            p.drawGradientRect(canvas, r, 32f, PALETTE[i % 5], theme.accentPrimary.toInt())
            p.drawWrappedText(canvas, item.title, r.left + 28f, r.top + 48f, r.width() - 56f, 42f, p.tfBlack, Color.WHITE)
        }
    }

    private fun beforeAfterSplit(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val cards = p.safeCards(sc, 2, listOf(
            MotionSceneCardItem(title = "قبل", subtitle = "روش زمان‌بر و سخت", iconText = "😓"),
            MotionSceneCardItem(title = "بعد", subtitle = "سریع، تمیز و خودکار", iconText = "🚀")
        ))
        val topBox = RectF(90f, 410f, W - 90f, 750f)
        val botBox = RectF(90f, 820f, W - 90f, 1160f)
        p.drawGlassRect(canvas, topBox, 32f, theme, borderCol = 0xFFF43F5E.toInt())
        p.drawGlassRect(canvas, botBox, 32f, theme, borderCol = 0xFF10B981.toInt())
        val befCol = if (theme.isLight) 0xFFBE123C.toInt() else 0xFFFB7185.toInt()
        val aftCol = if (theme.isLight) 0xFF047857.toInt() else 0xFF34D399.toInt()
        p.drawSingleText(canvas, "${cards[0].iconText} قبل: ${cards[0].title}", topBox.centerX(), topBox.top + 95f, 36f, p.tfBlack, befCol, Paint.Align.CENTER)
        p.drawWrappedText(canvas, cards[0].subtitle, topBox.left + 40f, topBox.top + 160f, topBox.width() - 80f, 30f, p.tfBold, theme.textPrimary.toInt())
        p.drawSingleText(canvas, "${cards[1].iconText} بعد: ${cards[1].title}", botBox.centerX(), botBox.top + 95f, 36f, p.tfBlack, aftCol, Paint.Align.CENTER)
        p.drawWrappedText(canvas, cards[1].subtitle, botBox.left + 40f, botBox.top + 160f, botBox.width() - 80f, 30f, p.tfBold, theme.textPrimary.toInt())
    }

    private fun vsBattleCards(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val c = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "گزینه A", subtitle = "ویژگی اول"), MotionSceneCardItem(title = "گزینه B", subtitle = "ویژگی دوم")))
        val rCard = RectF(W / 2f + 28f, 450f, W - 70f, 1080f)
        val lCard = RectF(70f, 450f, W / 2f - 28f, 1080f)
        p.drawGlassRect(canvas, rCard, 34f, theme, borderCol = theme.accentPrimary.toInt())
        p.drawGlassRect(canvas, lCard, 34f, theme, borderCol = theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, c[0].title, rCard.left + 20f, rCard.top + 150f, rCard.width() - 40f, 38f, p.tfBlack, theme.accentPrimary.toInt())
        p.drawWrappedText(canvas, c[0].subtitle, rCard.left + 20f, rCard.top + 290f, rCard.width() - 40f, 28f, p.tfRegular, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, c[1].title, lCard.left + 20f, lCard.top + 150f, lCard.width() - 40f, 38f, p.tfBlack, theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, c[1].subtitle, lCard.left + 20f, lCard.top + 290f, lCard.width() - 40f, 28f, p.tfRegular, theme.textPrimary.toInt())
        p.drawPill(canvas, W / 2f, 765f, 110f, 110f, "VS", 0xFFF59E0B.toInt(), Color.WHITE, Color.BLACK, 34f)
    }

    private fun oldVsNewWay(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val oldRect = RectF(96f, 430f, W - 96f, 700f)
        p.drawGlassRect(canvas, oldRect, 30f, theme, borderCol = 0xFF64748B.toInt())
        p.drawSingleText(canvas, "✕ روش قدیمی: ${sc.cards.getOrNull(0)?.title ?: "دستی و کند"}", oldRect.centerX(), oldRect.centerY() + 12f, 34f, p.tfBold, theme.textSecondary.toInt(), Paint.Align.CENTER)
        p.accentPaint.color = 0xFFF43F5E.toInt()
        canvas.drawLine(oldRect.left + 60f, oldRect.centerY(), oldRect.right - 60f, oldRect.centerY(), p.accentPaint)

        val newRect = RectF(96f, 780f, W - 96f, 1100f)
        p.drawGradientRect(canvas, newRect, 34f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawWrappedText(canvas, "✓ روش هوشمند:\n${sc.cards.getOrNull(1)?.title ?: sc.subheadline.ifBlank { "خودکار با هوش مصنوعی" }}", newRect.left + 36f, newRect.top + 82f, newRect.width() - 72f, 38f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()))
    }

    private fun ratingStarsReview(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 400f, W - 90f, 1120f)
        p.drawGlassRect(canvas, box, 40f, theme)
        p.drawWrappedText(canvas, sc.headline, box.left + 40f, box.top + 90f, box.width() - 80f, 48f, p.tfBlack, theme.textPrimary.toInt())
        for (i in 0..4) {
            val lit = lt > 0.3f + i * 0.22f
            val x = W / 2f - 240f + i * 120f
            p.drawSingleText(canvas, "★", x, 790f, 92f, p.tfBlack, if (lit) 0xFFF59E0B.toInt() else p.withAlpha(theme.textSecondary.toInt(), 90), Paint.Align.CENTER)
        }
        p.drawWrappedText(canvas, sc.subheadline.ifBlank { "امتیاز ۵ از ۵" }, box.left + 40f, 920f, box.width() - 80f, 36f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun swipeCardsStack(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        for (layer in 2 downTo 0) {
            val offset = layer * 28f
            val card = RectF(120f + offset, 440f + offset, W - 120f + offset, 1100f + offset)
            p.drawGlassRect(canvas, card, 38f, theme, borderCol = PALETTE[layer])
            if (layer == 0) {
                val c = sc.cards.firstOrNull()
                p.drawSingleText(canvas, c?.iconText ?: "🔥", card.centerX(), card.top + 160f, 84f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
                p.drawWrappedText(canvas, c?.title ?: sc.subheadline, card.left + 40f, card.top + 280f, card.width() - 80f, 46f, p.tfBlack, theme.textPrimary.toInt())
                p.drawWrappedText(canvas, c?.subtitle ?: "", card.left + 40f, card.top + 430f, card.width() - 80f, 30f, p.tfRegular, theme.textSecondary.toInt())
            }
        }
    }

    private fun matrixQuadrant(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 265f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val items = p.safeCards(sc, 4, List(4) { MotionSceneCardItem(title = "بخش ${it + 1}", iconText = "◆") }).take(4)
        val size = 420f
        items.forEachIndexed { i, item ->
            val col = i % 2
            val row = i / 2
            val left = if (col == 0) W / 2f + 16f else W / 2f - 16f - size
            val top = 430f + row * (size * 0.85f + 28f)
            val rect = RectF(left, top, left + size, top + size * 0.85f)
            p.drawGlassRect(canvas, rect, 28f, theme, borderCol = PALETTE[i])
            p.drawSingleText(canvas, item.iconText, rect.centerX(), rect.top + 96f, 54f, p.tfBold, PALETTE[i], Paint.Align.CENTER)
            p.drawWrappedText(canvas, item.title, rect.left + 20f, rect.top + 160f, rect.width() - 40f, 30f, p.tfBlack, theme.textPrimary.toInt())
        }
    }

    private fun winnerBadgeCompare(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val c = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "برنده: انتخاب هوشمند"), MotionSceneCardItem(title = "جایگزین معمولی")))
        val winBox = RectF(90f, 430f, W - 90f, 800f)
        p.drawGradientRect(canvas, winBox, 36f, 0xFFF59E0B.toInt(), 0xFFEA580C.toInt())
        p.drawSingleText(canvas, "👑 برنده قطعی", winBox.centerX(), winBox.top + 82f, 34f, p.tfBlack, Color.WHITE, Paint.Align.CENTER)
        p.drawWrappedText(canvas, c[0].title, winBox.left + 40f, winBox.top + 150f, winBox.width() - 80f, 46f, p.tfBlack, Color.WHITE)

        val otherBox = RectF(120f, 860f, W - 120f, 1120f)
        p.drawGlassRect(canvas, otherBox, 30f, theme)
        p.drawWrappedText(canvas, c[1].title, otherBox.left + 36f, otherBox.top + 85f, otherBox.width() - 72f, 34f, p.tfBold, theme.textSecondary.toInt())
    }
}
