package com.dadeyar.studio.motion.engine.templates

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.PALETTE
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.W
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.SceneTemplate
import com.dadeyar.studio.motion.model.TemplateCategory
import kotlin.math.PI
import kotlin.math.sin

/**
 * Rich animated vector renderer for all expanded industry-specific motion templates
 * (Accounting, Programming, Banking, Automotive, Real Estate, Food, Appliances, Hardware,
 * Industrial Machinery, Services, Medical, Beauty, Fashion, Travel, Fitness, Podcast, Events, Jewelry).
 * All elements stay cleanly above y = 1500f to guarantee zero collision with bottom Persian captions.
 */
class DomainShowcaseTemplates(private val p: TemplateDrawPrimitives) {

    fun render(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float): Boolean {
        if (sc.template.category.ordinal < TemplateCategory.ACCOUNTING_FINANCE.ordinal) {
            return false
        }
        val variant = sc.template.ordinal % 4
        when (variant) {
            0 -> specHeroGrid(canvas, sc, theme, lt)
            1 -> metricBenchmarkBars(canvas, sc, theme, lt)
            2 -> processMilestoneCards(canvas, sc, theme, lt)
            else -> spotlightFeaturePack(canvas, sc, theme, lt)
        }
        return true
    }

    private fun drawCategoryHeader(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float): Float {
        val hp = p.animSpring(lt, 0.05f)
        val badgeW = 460f
        val pillRect = RectF(W / 2f - badgeW / 2f, 224f + (1f - hp) * 20f, W / 2f + badgeW / 2f, 286f + (1f - hp) * 20f)
        p.drawGlassRect(canvas, pillRect, 30f, theme, borderCol = theme.accentPrimary.toInt(), strokeWidth = 2f)
        p.drawSingleText(
            canvas,
            "${sc.template.category.icon}  ${sc.template.category.titleFa}",
            pillRect.centerX(),
            pillRect.centerY() + 9f,
            24f,
            p.tfBold,
            theme.accentPrimary.toInt(),
            Paint.Align.CENTER
        )
        p.drawWrappedText(
            canvas,
            sc.headline.ifBlank { sc.template.titleFa },
            78f,
            318f + (1f - hp) * 25f,
            W - 156f,
            40f,
            p.tfBlack,
            theme.textPrimary.toInt(),
            Layout.Alignment.ALIGN_CENTER
        )
        if (sc.subheadline.isNotBlank()) {
            p.drawWrappedText(
                canvas,
                sc.subheadline,
                94f,
                442f + (1f - hp) * 20f,
                W - 188f,
                26f,
                p.tfBold,
                theme.textSecondary.toInt(),
                Layout.Alignment.ALIGN_CENTER
            )
            return 540f
        }
        return 468f
    }

    private fun specHeroGrid(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val startY = drawCategoryHeader(canvas, sc, theme, lt)
        val defaults = listOf(
            MotionSceneCardItem(title = "سرعت و دقت بالا", subtitle = "عملکرد استاندارد و مطمئن", iconText = sc.template.category.icon),
            MotionSceneCardItem(title = "صرفه‌جویی هوشمند", subtitle = "کاهش هزینه تا ۶۰٪", iconText = "⚡"),
            MotionSceneCardItem(title = "پشتیبانی و گارانتی", subtitle = "تضمین کیفیت خدمات", iconText = "✅"),
            MotionSceneCardItem(title = "نتیجه تضمینی", subtitle = "آماده بهره‌برداری فوری", iconText = "🚀")
        )
        val cards = p.safeCards(sc, 4, defaults).take(4)
        val colW = 440f
        val rowH = 340f
        cards.forEachIndexed { idx, card ->
            val cp = p.animSpring(lt, 0.35f + idx * 0.25f)
            val col = idx % 2
            val row = idx / 2
            val left = if (col == 0) W - 76f - colW else 76f
            val top = startY + row * (rowH + 34f) + (1f - cp) * 38f
            val rect = RectF(left, top, left + colW, top + rowH)
            val accent = PALETTE[(sc.template.ordinal + idx) % PALETTE.size]
            p.drawGlassRect(canvas, rect, 28f, theme, borderCol = p.withAlpha(accent, 155), strokeWidth = 2.5f)

            val iconBox = RectF(rect.right - 92f, rect.top + 28f, rect.right - 24f, rect.top + 96f)
            p.drawGradientRect(canvas, iconBox, 20f, accent, theme.accentSecondary.toInt())
            p.drawSingleText(
                canvas,
                card.iconText.ifBlank { sc.template.category.icon },
                iconBox.centerX(),
                iconBox.centerY() + 13f,
                32f,
                p.tfBold,
                p.contrastOnSolid(accent),
                Paint.Align.CENTER
            )
            if (card.badge.isNotBlank()) {
                p.drawPill(
                    canvas = canvas,
                    cx = rect.left + 88f,
                    cy = rect.top + 52f,
                    w = 136f,
                    h = 38f,
                    text = card.badge,
                    bgCol = p.withAlpha(accent, 42),
                    borderCol = accent,
                    textCol = accent,
                    textSize = 20f
                )
            }
            p.drawWrappedText(
                canvas,
                card.title,
                rect.left + 22f,
                rect.top + 116f,
                rect.width() - 44f,
                28f,
                p.tfBlack,
                theme.textPrimary.toInt(),
                Layout.Alignment.ALIGN_NORMAL
            )
            if (card.subtitle.isNotBlank()) {
                p.drawWrappedText(
                    canvas,
                    card.subtitle,
                    rect.left + 22f,
                    rect.top + 206f,
                    rect.width() - 44f,
                    22f,
                    p.tfRegular,
                    theme.textSecondary.toInt(),
                    Layout.Alignment.ALIGN_NORMAL
                )
            }
        }
    }

    private fun metricBenchmarkBars(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val startY = drawCategoryHeader(canvas, sc, theme, lt)
        val panel = RectF(74f, startY, W - 74f, 1450f)
        p.drawGlassRect(canvas, panel, 32f, theme, borderCol = p.withAlpha(theme.accentPrimary.toInt(), 140), strokeWidth = 2.5f)

        val defaults = listOf(
            MotionSceneCardItem(title = "بهره‌وری و بازده سیستم", subtitle = "۹۴٪", iconText = sc.template.category.icon),
            MotionSceneCardItem(title = "کاهش خطای انسانی", subtitle = "۸۸٪", iconText = "🎯"),
            MotionSceneCardItem(title = "سرعت پردازش سفارش", subtitle = "۹۶٪", iconText = "⚡"),
            MotionSceneCardItem(title = "رضایت و پایداری مشتری", subtitle = "۹۲٪", iconText = "⭐")
        )
        val items = p.safeCards(sc, 4, defaults).take(4)
        val fractions = listOf(0.94f, 0.86f, 0.96f, 0.89f)
        val rowSpan = ((panel.height() - 80f) / items.size.coerceAtLeast(1)).coerceAtMost(215f)

        items.forEachIndexed { i, item ->
            val rp = p.animSpring(lt, 0.30f + i * 0.28f)
            val accent = PALETTE[(sc.template.ordinal + i) % PALETTE.size]
            val rowTop = panel.top + 44f + i * rowSpan
            val metricText = item.subtitle.ifBlank { "${(fractions[i] * 100).toInt()}٪" }

            p.drawSingleText(
                canvas,
                "${item.iconText.ifBlank { "●" }}  ${item.title}",
                panel.right - 36f,
                rowTop + 42f,
                28f,
                p.tfBlack,
                theme.textPrimary.toInt(),
                Paint.Align.RIGHT
            )
            p.drawSingleText(
                canvas,
                metricText,
                panel.left + 36f,
                rowTop + 42f,
                30f,
                p.tfBlack,
                accent,
                Paint.Align.LEFT
            )
            val barRect = RectF(panel.left + 36f, rowTop + 78f, panel.right - 36f, rowTop + 124f)
            p.cardPaint.shader = null
            p.cardPaint.color = p.withAlpha(theme.textPrimary.toInt(), if (theme.isLight) 24 else 35)
            canvas.drawRoundRect(barRect, 20f, 20f, p.cardPaint)

            val fillW = (barRect.width() * fractions[i % fractions.size] * rp).coerceAtLeast(36f)
            val fillRect = RectF(barRect.right - fillW, barRect.top, barRect.right, barRect.bottom)
            p.drawGradientRect(canvas, fillRect, 20f, theme.accentSecondary.toInt(), accent)
        }
    }

    private fun processMilestoneCards(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val startY = drawCategoryHeader(canvas, sc, theme, lt)
        val defaults = listOf(
            MotionSceneCardItem(title = "تحلیل دقیق نیاز و ورود داده", subtitle = "گام اول اجرای استاندارد", badge = "۰۱"),
            MotionSceneCardItem(title = "پردازش هوشمند و بهینه‌سازی", subtitle = "گام دوم کنترل کیفیت", badge = "۰۲"),
            MotionSceneCardItem(title = "تحویل نهایی و گزارش کامل", subtitle = "گام سوم پشتیبانی ویژه", badge = "۰۳")
        )
        val steps = p.safeCards(sc, 3, defaults).take(4)
        val boxH = if (steps.size <= 3) 265f else 200f
        val gap = if (steps.size <= 3) 34f else 24f

        steps.forEachIndexed { idx, step ->
            val sp = p.animSpring(lt, 0.30f + idx * 0.32f)
            val accent = PALETTE[(sc.template.ordinal + idx) % PALETTE.size]
            val top = startY + idx * (boxH + gap) + (1f - sp) * 42f
            val card = RectF(78f, top, W - 78f, top + boxH)
            p.drawGlassRect(canvas, card, 28f, theme, borderCol = p.withAlpha(accent, 165), strokeWidth = 2.5f)

            val numCircle = RectF(card.right - 122f, card.centerY() - 44f, card.right - 34f, card.centerY() + 44f)
            p.drawGradientRect(canvas, numCircle, 44f, accent, theme.accentPrimary.toInt())
            val badgeNum = step.badge.ifBlank { "${idx + 1}" }
            p.drawSingleText(
                canvas,
                badgeNum,
                numCircle.centerX(),
                numCircle.centerY() + 13f,
                34f,
                p.tfBlack,
                p.contrastOnSolid(accent),
                Paint.Align.CENTER
            )
            p.drawWrappedText(
                canvas,
                step.title,
                card.left + 28f,
                card.top + 36f,
                numCircle.left - card.left - 54f,
                30f,
                p.tfBlack,
                theme.textPrimary.toInt(),
                Layout.Alignment.ALIGN_NORMAL
            )
            if (step.subtitle.isNotBlank()) {
                p.drawWrappedText(
                    canvas,
                    step.subtitle,
                    card.left + 28f,
                    card.top + (boxH * 0.52f),
                    numCircle.left - card.left - 54f,
                    24f,
                    p.tfRegular,
                    theme.textSecondary.toInt(),
                    Layout.Alignment.ALIGN_NORMAL
                )
            }
        }
    }

    private fun spotlightFeaturePack(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val startY = drawCategoryHeader(canvas, sc, theme, lt)
        val p1 = p.animSpring(lt, 0.25f)
        val heroCard = RectF(76f, startY + (1f - p1) * 32f, W - 76f, startY + 410f + (1f - p1) * 32f)
        p.drawGlassRect(canvas, heroCard, 34f, theme, borderCol = theme.accentPrimary.toInt(), strokeWidth = 3f)

        val emblem = RectF(heroCard.centerX() - 78f, heroCard.top + 34f, heroCard.centerX() + 78f, heroCard.top + 190f)
        val pulse = 1f + 0.05f * sin(lt * 2f * PI.toFloat())
        canvas.save()
        canvas.scale(pulse, pulse, emblem.centerX(), emblem.centerY())
        p.drawGradientRect(canvas, emblem, 44f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(
            canvas,
            sc.template.category.icon,
            emblem.centerX(),
            emblem.centerY() + 24f,
            66f,
            p.tfBold,
            p.contrastOnSolid(theme.accentPrimary.toInt()),
            Paint.Align.CENTER
        )
        canvas.restore()

        val cards = p.safeCards(
            sc,
            3,
            listOf(
                MotionSceneCardItem(title = "پیشنهاد ویژه این حوزه", subtitle = sc.template.descFa, iconText = "💎"),
                MotionSceneCardItem(title = "ضمانت اصالت و کیفیت", subtitle = "۱۰۰٪ استاندارد حرفه‌ای", iconText = "✅"),
                MotionSceneCardItem(title = "ثبت سریع درخواست", subtitle = "شروع فوری امروز", iconText = "⚡")
            )
        )
        val leadCard = cards.first()
        p.drawWrappedText(
            canvas,
            leadCard.title,
            heroCard.left + 32f,
            emblem.bottom + 26f,
            heroCard.width() - 64f,
            34f,
            p.tfBlack,
            theme.textPrimary.toInt(),
            Layout.Alignment.ALIGN_CENTER
        )
        if (leadCard.subtitle.isNotBlank()) {
            p.drawWrappedText(
                canvas,
                leadCard.subtitle,
                heroCard.left + 36f,
                emblem.bottom + 98f,
                heroCard.width() - 72f,
                24f,
                p.tfRegular,
                theme.accentPrimary.toInt(),
                Layout.Alignment.ALIGN_CENTER
            )
        }

        val subCards = cards.drop(1).take(2)
        val colW = 440f
        subCards.forEachIndexed { idx, c ->
            val cp = p.animSpring(lt, 0.55f + idx * 0.30f)
            val left = if (idx == 0) W - 76f - colW else 76f
            val top = heroCard.bottom + 36f + (1f - cp) * 32f
            val r = RectF(left, top, left + colW, top + 300f)
            val accent = PALETTE[(sc.template.ordinal + idx + 2) % PALETTE.size]
            p.drawGlassRect(canvas, r, 26f, theme, borderCol = p.withAlpha(accent, 160), strokeWidth = 2.5f)
            p.drawSingleText(
                canvas,
                c.iconText.ifBlank { "★" },
                r.centerX(),
                r.top + 86f,
                48f,
                p.tfBold,
                accent,
                Paint.Align.CENTER
            )
            p.drawWrappedText(
                canvas,
                c.title,
                r.left + 20f,
                r.top + 118f,
                r.width() - 40f,
                28f,
                p.tfBlack,
                theme.textPrimary.toInt(),
                Layout.Alignment.ALIGN_CENTER
            )
            p.drawWrappedText(
                canvas,
                c.subtitle,
                r.left + 20f,
                r.top + 196f,
                r.width() - 40f,
                22f,
                p.tfRegular,
                theme.textSecondary.toInt(),
                Layout.Alignment.ALIGN_CENTER
            )
        }
    }
}
