package com.dadeyar.studio.motion.engine.templates

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.dadeyar.studio.motion.engine.ProjectSceneAssembler
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.PALETTE
import com.dadeyar.studio.motion.engine.templates.TemplateDrawPrimitives.Companion.W
import com.dadeyar.studio.motion.model.MotionThemeColors
import com.dadeyar.studio.motion.model.MotionSceneCardItem
import com.dadeyar.studio.motion.model.MotionSceneItem
import com.dadeyar.studio.motion.model.SceneTemplate
import kotlin.math.max
import kotlin.math.sin

class SocialCtaTemplates(private val p: TemplateDrawPrimitives) {

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun render(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float, brandLogo: Bitmap? = null): Boolean {
        when (sc.template) {
            SceneTemplate.NOTIFICATION_POPUPS -> notificationPopups(canvas, sc, theme, lt)
            SceneTemplate.SOCIAL_COMMENT_CARD -> socialCommentCard(canvas, sc, theme, lt)
            SceneTemplate.PRODUCT_SHOWCASE_TAG -> productShowcaseTag(canvas, sc, theme, lt)
            SceneTemplate.STORY_POLL_INTERACTIVE -> storyPollInteractive(canvas, sc, theme, lt)
            SceneTemplate.APP_MOCKUP_HIGHLIGHT -> appMockupHighlight(canvas, sc, theme, lt)
            SceneTemplate.TESTIMONIAL_BUBBLE -> testimonialBubble(canvas, sc, theme, lt)
            SceneTemplate.FLASH_OFFER_COUNTDOWN -> flashOfferCountdown(canvas, sc, theme, lt)
            SceneTemplate.BOLD_CTA -> boldCta(canvas, sc, theme, lt)
            SceneTemplate.COMMENT_KEYWORD_PULSE -> commentKeywordPulse(canvas, sc, theme, lt)
            SceneTemplate.SAVE_SHARE_REMINDER -> saveShareReminder(canvas, sc, theme, lt)
            SceneTemplate.FOLLOW_PROFILE_CARD -> followProfileCard(canvas, sc, theme, lt)
            SceneTemplate.LINK_IN_BIO_ARROW -> linkInBioArrow(canvas, sc, theme, lt)
            SceneTemplate.PART_TWO_TEASER -> partTwoTeaser(canvas, sc, theme, lt)
            SceneTemplate.OUTRO_BRAND_SIGN_OFF -> outroBrandSignOff(canvas, sc, theme, lt, brandLogo)
            else -> return false
        }
        return true
    }

    private fun notificationPopups(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 270f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val items = p.safeCards(sc, 3, listOf(
            MotionSceneCardItem(title = "پیام جدید", subtitle = "سفارش جدید ثبت شد! 🎉", badge = "الان", iconText = "🔔"),
            MotionSceneCardItem(title = "هوش مصنوعی", subtitle = "تدوین ویدئو آماده شد ✓", badge = "۱د پیش", iconText = "🤖"),
            MotionSceneCardItem(title = "اینستاگرام", subtitle = "ریلز شما ترند شد 🔥", badge = "۲د پیش", iconText = "📱")
        )).take(3)
        items.forEachIndexed { i, item ->
            val sp = p.animSpring(lt, 0.25f + i * 0.45f)
            val top = 440f + i * 230f + (1f - sp) * 45f
            val box = RectF(84f, top, W - 84f, top + 188f)
            p.drawGlassRect(canvas, box, 34f, theme, borderCol = PALETTE[i % 5])
            p.drawSingleText(canvas, item.iconText, box.right - 68f, box.centerY() + 16f, 48f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
            p.drawSingleText(canvas, item.badge, box.left + 36f, box.top + 64f, 22f, p.tfBold, theme.textSecondary.toInt(), Paint.Align.LEFT)
            p.drawSingleText(canvas, item.title, box.right - 125f, box.top + 74f, 32f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, item.subtitle, box.right - 125f, box.top + 128f, 25f, p.tfRegular, theme.textSecondary.toInt(), Paint.Align.RIGHT)
        }
    }

    private fun socialCommentCard(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val sp = p.animSpring(lt, 0.1f)
        val box = RectF(84f, 410f + (1f - sp) * 45f, W - 84f, 1080f + (1f - sp) * 45f)
        p.drawGlassRect(canvas, box, 36f, theme)
        p.drawSingleText(canvas, "پاسخ به کامنت شما 💬", box.centerX(), box.top + 74f, 28f, p.tfBold, theme.accentPrimary.toInt(), Paint.Align.CENTER)
        val inner = RectF(box.left + 44f, box.top + 130f, box.right - 44f, box.top + 430f)
        p.drawGlassRect(canvas, inner, 28f, theme, borderCol = p.withAlpha(theme.accentSecondary.toInt(), 150))
        p.drawWrappedText(canvas, sc.headline, inner.left + 30f, inner.top + 64f, inner.width() - 60f, 40f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, box.left + 44f, box.top + 485f, box.width() - 88f, 34f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun productShowcaseTag(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val card = RectF(100f, 350f, W - 100f, 1150f)
        p.drawGlassRect(canvas, card, 42f, theme, borderCol = theme.accentPrimary.toInt())
        val hero = RectF(card.left + 40f, card.top + 40f, card.right - 40f, card.top + 440f)
        p.drawGradientRect(canvas, hero, 32f, theme.orb1.toInt(), theme.accentPrimary.toInt())
        p.drawSingleText(canvas, sc.cards.firstOrNull()?.iconText ?: "🛍️", hero.centerX(), hero.centerY() + 36f, 120f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, card.left + 44f, hero.bottom + 46f, card.width() - 88f, 44f, p.tfBlack, theme.textPrimary.toInt())
        val pillBg = theme.accentSecondary.toInt()
        p.drawPill(canvas, card.centerX(), card.bottom - 95f, card.width() - 120f, 88f, sc.subheadline.ifBlank { "ویژه و باکیفیت ⭐" }, pillBg, p.contrastOnSolid(pillBg), p.contrastOnSolid(pillBg), 32f)
    }

    private fun storyPollInteractive(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 390f, W - 90f, 1100f)
        p.drawGlassRect(canvas, box, 40f, theme)
        p.drawWrappedText(canvas, sc.headline, box.left + 44f, box.top + 74f, box.width() - 88f, 44f, p.tfBlack, theme.textPrimary.toInt())
        val opts = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "عالیه، حتماً! 👍", subtitle = "۸۴٪"), MotionSceneCardItem(title = "بعداً می‌بینم 👀", subtitle = "۱۶٪"))).take(2)
        val ratios = floatArrayOf(0.84f, 0.24f)
        opts.forEachIndexed { i, opt ->
            val y = box.top + 320f + i * 175f
            val track = RectF(box.left + 44f, y, box.right - 44f, y + 115f)
            p.drawGlassRect(canvas, track, 26f, theme)
            val fill = p.easeOutCubic(p.animLinear(lt, 0.35f, 1.0f)) * ratios[i]
            p.drawGradientRect(canvas, RectF(track.left, track.top, track.left + (track.width() * fill).coerceAtLeast(40f), track.bottom), 26f, PALETTE[i], theme.accentPrimary.toInt())
            p.drawSingleText(canvas, opt.title, track.right - 28f, track.centerY() + 10f, 30f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.RIGHT)
            p.drawSingleText(canvas, opt.subtitle.ifBlank { "${(ratios[i] * 100).toInt()}٪" }, track.left + 28f, track.centerY() + 10f, 30f, p.tfBlack, p.contrastOnSolid(PALETTE[i]), Paint.Align.LEFT)
        }
    }

    private fun appMockupHighlight(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val phone = RectF(230f, 290f, W - 230f, 1210f)
        p.drawGlassRect(canvas, phone, 52f, theme, borderCol = p.withAlpha(theme.textPrimary.toInt(), 110), strokeWidth = 4f)
        p.drawGradientRect(canvas, RectF(phone.centerX() - 90f, phone.top + 22f, phone.centerX() + 90f, phone.top + 42f), 10f, 0xFF1E293B.toInt(), 0xFF334155.toInt())
        p.drawWrappedText(canvas, sc.headline, phone.left + 36f, phone.top + 110f, phone.width() - 72f, 40f, p.tfBlack, theme.textPrimary.toInt())
        val cards = p.safeCards(sc, 2, listOf(MotionSceneCardItem(title = "بخش اول", iconText = "✨"), MotionSceneCardItem(title = "بخش دوم", iconText = "🚀"))).take(2)
        cards.forEachIndexed { i, c ->
            val r = RectF(phone.left + 34f, phone.top + 340f + i * 210f, phone.right - 34f, phone.top + 510f + i * 210f)
            p.drawGlassRect(canvas, r, 26f, theme, borderCol = PALETTE[i])
            p.drawSingleText(canvas, "${c.iconText} ${c.title}", r.centerX(), r.centerY() + 12f, 30f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
        }
    }

    private fun testimonialBubble(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 410f, W - 90f, 1100f)
        p.drawGlassRect(canvas, box, 40f, theme, borderCol = theme.accentPrimary.toInt())
        p.drawSingleText(canvas, "★★★★★  تجربه واقعی کاربر", box.centerX(), box.top + 96f, 32f, p.tfBlack, 0xFFF59E0B.toInt(), Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, box.left + 48f, box.top + 200f, box.width() - 96f, 44f, p.tfBlack, theme.textPrimary.toInt())
        p.drawPill(canvas, box.centerX(), box.bottom - 100f, 460f, 74f, sc.subheadline.ifBlank { "✓ تایید شده" }, p.withAlpha(theme.accentPrimary.toInt(), 45), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 28f)
    }

    private fun flashOfferCountdown(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 380f, W - 90f, 1140f)
        p.drawGradientRect(canvas, box, 42f, 0xFF7C3AED.toInt(), 0xFFEC4899.toInt())
        p.drawSingleText(canvas, "⏳ فرصت محدود", box.centerX(), box.top + 96f, 34f, p.tfBlack, 0xFFFDE047.toInt(), Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, box.left + 44f, box.top + 170f, box.width() - 88f, 52f, p.tfBlack, Color.WHITE)
        val secs = (24 - (lt * 2).toInt()).coerceAtLeast(1)
        p.drawPill(canvas, box.centerX(), box.bottom - 150f, 560f, 110f, sc.subheadline.ifBlank { "فقط $secs ساعت باقی‌مانده!" }, Color.argb(95, 0, 0, 0), Color.WHITE, Color.WHITE, 34f)
    }

    private fun boldCta(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val ctaP = p.animSpring(lt, 0.2f, 0.55f)
        val rect = RectF(90f, 450f + (1f - ctaP) * 50f, W - 90f, 1080f + (1f - ctaP) * 50f)
        p.drawGlassRect(canvas, rect, 42f, theme, borderCol = theme.accentSecondary.toInt(), strokeWidth = 3f)
        p.drawWrappedText(canvas, sc.headline, rect.left + 44f, rect.top + 95f, rect.width() - 88f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val pulse = 1f + 0.05f * sin(lt * 7f)
        canvas.save()
        canvas.scale(pulse, pulse, rect.centerX(), rect.bottom - 150f)
        val btn = RectF(rect.centerX() - 320f, rect.bottom - 210f, rect.centerX() + 320f, rect.bottom - 90f)
        p.drawGradientRect(canvas, btn, 60f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(canvas, sc.subheadline.ifBlank { "کامنت بذار 👇" }, btn.centerX(), btn.centerY() + 14f, 40f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)
        canvas.restore()
    }

    private fun commentKeywordPulse(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 340f, W - 160f, 46f, p.tfBlack, theme.textPrimary.toInt())
        val pulse = 1f + 0.06f * sin(lt * 6f)
        canvas.save()
        canvas.scale(pulse, pulse, W / 2f, 760f)
        val kw = RectF(150f, 610f, W - 150f, 910f)
        p.drawGradientRect(canvas, kw, 48f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(canvas, sc.subheadline.ifBlank { "ربات" }, kw.centerX(), kw.centerY() + 32f, 96f, p.tfBlack, p.contrastOnSolid(theme.accentPrimary.toInt()), Paint.Align.CENTER)
        canvas.restore()
        p.drawSingleText(canvas, "👇 همین کلمه رو توی کامنت بنویس 👇", W / 2f, 1020f, 30f, p.tfBold, theme.textSecondary.toInt(), Paint.Align.CENTER)
    }

    private fun saveShareReminder(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        p.drawWrappedText(canvas, sc.headline, 80f, 340f, W - 160f, 48f, p.tfBlack, theme.textPrimary.toInt())
        val icons = listOf("❤️" to "لایک", "🔖" to "ذخیره", "✈️" to "ارسال")
        icons.forEachIndexed { i, (ic, lbl) ->
            val sp = p.animSpring(lt, 0.2f + i * 0.25f)
            val cx = 820f - i * 280f
            val box = RectF(cx - 115f, 600f + (1f - sp) * 40f, cx + 115f, 890f + (1f - sp) * 40f)
            p.drawGlassRect(canvas, box, 34f, theme, borderCol = PALETTE[i])
            p.drawSingleText(canvas, ic, cx, box.top + 130f, 78f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
            p.drawSingleText(canvas, lbl, cx, box.top + 225f, 30f, p.tfBlack, theme.textPrimary.toInt(), Paint.Align.CENTER)
        }
    }

    private fun followProfileCard(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(100f, 400f, W - 100f, 1120f)
        p.drawGlassRect(canvas, box, 42f, theme)
        p.drawGradientRect(canvas, RectF(W / 2f - 85f, box.top + 60f, W / 2f + 85f, box.top + 230f), 85f, theme.accentPrimary.toInt(), theme.accentSecondary.toInt())
        p.drawSingleText(canvas, "🎬", W / 2f, box.top + 170f, 74f, p.tfBold, Color.WHITE, Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, box.left + 40f, box.top + 275f, box.width() - 80f, 44f, p.tfBlack, theme.textPrimary.toInt())
        val btnBg = theme.accentPrimary.toInt()
        p.drawPill(canvas, W / 2f, box.bottom - 120f, 460f, 92f, sc.subheadline.ifBlank { "فالو کن + 🔔" }, btnBg, theme.textPrimary.toInt(), p.contrastOnSolid(btnBg), 34f)
    }

    private fun linkInBioArrow(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val bounce = sin(lt * 6f) * 24f
        p.drawSingleText(canvas, "☝️", W / 2f, 480f + bounce, 140f, p.tfBold, theme.textPrimary.toInt(), Paint.Align.CENTER)
        p.drawWrappedText(canvas, sc.headline, 84f, 600f, W - 168f, 52f, p.tfBlack, theme.textPrimary.toInt())
        p.drawPill(canvas, W / 2f, 940f, 520f, 90f, sc.subheadline.ifBlank { "لینک در بیو 🔗" }, p.withAlpha(theme.accentPrimary.toInt(), 50), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 34f)
    }

    private fun partTwoTeaser(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float) {
        val box = RectF(90f, 410f, W - 90f, 1100f)
        p.drawGlassRect(canvas, box, 40f, theme, borderCol = theme.accentSecondary.toInt())
        p.drawPill(canvas, W / 2f, box.top + 86f, 360f, 64f, "ادامه دارد... ⏭️", p.withAlpha(theme.accentPrimary.toInt(), 48), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 28f)
        p.drawWrappedText(canvas, sc.headline, box.left + 44f, box.top + 195f, box.width() - 88f, 48f, p.tfBlack, theme.textPrimary.toInt())
        p.drawWrappedText(canvas, sc.subheadline, box.left + 44f, box.top + 430f, box.width() - 88f, 34f, p.tfBold, theme.accentPrimary.toInt())
    }

    private fun outroBrandSignOff(canvas: Canvas, sc: MotionSceneItem, theme: MotionThemeColors, lt: Float, brandLogo: Bitmap?) {
        val sp = p.animSpring(lt, 0.1f)
        canvas.save()
        canvas.scale(0.9f + 0.1f * sp, 0.9f + 0.1f * sp, W / 2f, 760f)

        val showLogo = brandLogo != null && !brandLogo.isRecycled &&
            (sc.id == ProjectSceneAssembler.BRAND_OUTRO_SCENE_ID || sc.template == SceneTemplate.OUTRO_BRAND_SIGN_OFF)

        if (showLogo && brandLogo != null) {
            val box = RectF(90f, 340f, W - 90f, 1180f)
            p.drawGlassRect(canvas, box, 46f, theme, borderCol = p.withAlpha(theme.accentPrimary.toInt(), 160), strokeWidth = 3f)

            val cx = W / 2f
            val cy = 545f
            val size = 310f
            val logoRect = RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f)

            val frameRect = RectF(logoRect.left - 8f, logoRect.top - 8f, logoRect.right + 8f, logoRect.bottom + 8f)
            p.drawGradientRect(canvas, frameRect, 64f, theme.accentPrimary.toInt(), theme.orb1.toInt(), theme.accentSecondary.toInt())

            canvas.save()
            val clipPath = Path().apply { addRoundRect(logoRect, 58f, 58f, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            val bw = brandLogo.width.toFloat().coerceAtLeast(1f)
            val bh = brandLogo.height.toFloat().coerceAtLeast(1f)
            val scale = max(logoRect.width() / bw, logoRect.height() / bh)
            val dw = bw * scale
            val dh = bh * scale
            val dest = RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)
            canvas.drawBitmap(brandLogo, null, dest, bmpPaint)
            canvas.restore()

            p.drawWrappedText(canvas, sc.headline, box.left + 44f, 745f, box.width() - 88f, 52f, p.tfBlack, theme.textPrimary.toInt())
            p.drawPill(canvas, cx, 955f, 560f, 88f, sc.subheadline.ifBlank { "www.dadeyarsolutions.ir" }, p.withAlpha(theme.accentPrimary.toInt(), 48), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 32f)
            val tagline = sc.captions.firstOrNull().orEmpty()
            if (tagline.isNotBlank()) {
                p.drawWrappedText(canvas, tagline, box.left + 50f, 1045f, box.width() - 100f, 28f, p.tfBold, theme.textSecondary.toInt())
            }
        } else {
            p.drawWrappedText(canvas, sc.headline, 90f, 540f, W - 180f, 62f, p.tfBlack, theme.textPrimary.toInt())
            p.drawPill(canvas, W / 2f, 880f, 540f, 96f, sc.subheadline.ifBlank { "تا ویدئوی بعدی 👋" }, p.withAlpha(theme.accentPrimary.toInt(), 48), theme.accentPrimary.toInt(), theme.textPrimary.toInt(), 34f)
        }
        canvas.restore()
    }
}
