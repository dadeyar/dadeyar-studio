package com.dadeyar.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.dadeyar.studio.R
import com.dadeyar.studio.data.AspectRatio
import java.io.File
import java.io.FileOutputStream

/**
 * Renders Intro, real-product Packshot/CTA, Brand Outro, and minimal Persian subtitle bitmaps
 * at exact 9:16 (1080x1920) or 16:9 (1920x1080) resolutions using Vazirmatn font.
 */
object CardBitmapRenderer {

    private fun loadTypeface(context: Context, bold: Boolean): Typeface {
        val resId = if (bold) R.font.vazirmatn_bold else R.font.vazirmatn_regular
        return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    fun renderIntroCard(
        context: Context,
        ratio: AspectRatio,
        titleFa: String,
        subtitleFa: String,
        outPng: File
    ): File {
        val w = ratio.width
        val h = ratio.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStudioBackground(canvas, w, h)

        val bold = loadTypeface(context, bold = true)
        val regular = loadTypeface(context, bold = false)
        drawCenteredTextBlock(canvas, titleFa, w * 0.84f, w * 0.08f, h * 0.42f, 56f, Color.WHITE, bold)
        if (subtitleFa.isNotBlank()) {
            drawCenteredTextBlock(canvas, subtitleFa, w * 0.80f, w * 0.10f, h * 0.54f, 34f, Color.parseColor("#67E8F9"), regular)
        }
        savePng(bmp, outPng)
        bmp.recycle()
        return outPng
    }

    fun renderPackshotCtaCard(
        context: Context,
        ratio: AspectRatio,
        productPhotoPath: String,
        ctaMessageFa: String,
        ctaContactFa: String,
        outPng: File
    ): File {
        val w = ratio.width
        val h = ratio.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStudioBackground(canvas, w, h)

        val prodBmp = if (productPhotoPath.isNotBlank() && File(productPhotoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(productPhotoPath) }.getOrNull()
        } else null

        if (prodBmp != null) {
            val boxW = if (ratio == AspectRatio.PORTRAIT_9_16) w * 0.68f else h * 0.56f
            val boxH = if (ratio == AspectRatio.PORTRAIT_9_16) h * 0.44f else h * 0.56f
            val left = if (ratio == AspectRatio.PORTRAIT_9_16) (w - boxW) / 2f else w * 0.08f
            val top = if (ratio == AspectRatio.PORTRAIT_9_16) h * 0.14f else (h - boxH) / 2f
            val dst = fitRect(prodBmp.width, prodBmp.height, RectF(left, top, left + boxW, top + boxH))
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#22D3EE")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawBitmap(prodBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.drawRoundRect(dst, 24f, 24f, framePaint)
            prodBmp.recycle()
        }

        val bold = loadTypeface(context, bold = true)
        val textW = if (ratio == AspectRatio.PORTRAIT_9_16) w * 0.84f else w * 0.46f
        val textX = if (ratio == AspectRatio.PORTRAIT_9_16) w * 0.08f else w * 0.48f
        val msgY = if (ratio == AspectRatio.PORTRAIT_9_16) h * 0.65f else h * 0.34f
        val contactY = if (ratio == AspectRatio.PORTRAIT_9_16) h * 0.77f else h * 0.54f

        val finalMsg = ctaMessageFa.ifBlank { "برای سفارش و مشاوره همین الان پیام بدهید" }
        drawCenteredTextBlock(canvas, finalMsg, textW, textX, msgY, 40f, Color.WHITE, bold)

        if (ctaContactFa.isNotBlank()) {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22D3EE") }
            val pillRect = RectF(textX + textW * 0.08f, contactY - 12f, textX + textW * 0.92f, contactY + 96f)
            canvas.drawRoundRect(pillRect, 36f, 36f, pillPaint)
            drawCenteredTextBlock(canvas, ctaContactFa, textW * 0.8f, textX + textW * 0.1f, contactY + 12f, 38f, Color.parseColor("#04141F"), bold)
        }

        savePng(bmp, outPng)
        bmp.recycle()
        return outPng
    }

    fun renderBrandOutroCard(
        context: Context,
        ratio: AspectRatio,
        brandName: String,
        brandHandle: String,
        logoPath: String,
        outPng: File
    ): File {
        val w = ratio.width
        val h = ratio.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStudioBackground(canvas, w, h)

        val logoBmp = if (logoPath.isNotBlank() && File(logoPath).exists()) {
            runCatching { BitmapFactory.decodeFile(logoPath) }.getOrNull()
        } else {
            runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.splash_brand_logo) }.getOrNull()
        }

        if (logoBmp != null) {
            val side = minOf(w, h) * 0.28f
            val cx = w / 2f
            val cy = h * 0.36f
            val dst = RectF(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
            canvas.drawBitmap(logoBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            logoBmp.recycle()
        }

        val bold = loadTypeface(context, bold = true)
        val regular = loadTypeface(context, bold = false)
        drawCenteredTextBlock(
            canvas,
            brandName.ifBlank { "راهکار های داده یار" },
            w * 0.84f,
            w * 0.08f,
            h * 0.56f,
            48f,
            Color.WHITE,
            bold
        )
        if (brandHandle.isNotBlank()) {
            drawCenteredTextBlock(
                canvas,
                brandHandle,
                w * 0.80f,
                w * 0.10f,
                h * 0.65f,
                34f,
                Color.parseColor("#22D3EE"),
                regular
            )
        }
        savePng(bmp, outPng)
        bmp.recycle()
        return outPng
    }

    /**
     * Minimal, clean translucent Persian subtitle pill anchored in the bottom safe zone
     * so it never obscures the actor's face or the product.
     */
    fun renderMinimalSubtitleOverlay(
        context: Context,
        width: Int,
        height: Int,
        text: String
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (text.isBlank()) return bmp
        val canvas = Canvas(bmp)

        val cleanText = com.dadeyar.studio.timeline.SubtitleTimingEngine.splitLongPhrase(
            com.dadeyar.studio.engine.PersianSpeechNormalizer.normalizePersianGlyphs(text.trim()),
            maxWordsPerCue = 10
        ).take(2).joinToString("\n").ifBlank { text.trim() }

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (width < height) 34f else 32f
            typeface = loadTypeface(context, bold = true)
            setShadowLayer(4f, 0f, 2f, Color.argb(170, 0, 0, 0))
        }
        val maxTextW = (width * 0.80f).toInt().coerceAtLeast(200)
        var layout: StaticLayout? = null
        for (sz in listOf(if (width < height) 34f else 32f, 28f, 24f)) {
            tp.textSize = sz
            val cand = StaticLayout.Builder.obtain(cleanText, 0, cleanText.length, tp, maxTextW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(5f, 1.0f)
                .build()
            layout = cand
            if (cand.lineCount <= 2) break
        }
        val finalLayout = layout ?: return bmp

        val padX = 28f
        val padY = 14f
        val boxW = (0 until finalLayout.lineCount).maxOfOrNull { finalLayout.getLineWidth(it) } ?: maxTextW.toFloat()
        val totalW = (boxW + padX * 2f).coerceAtMost(width * 0.88f)
        val totalH = (finalLayout.height + padY * 2f).coerceAtMost(height * 0.16f)
        val bottomMargin = if (width < height) height * 0.08f else height * 0.06f
        val top = height - bottomMargin - totalH
        val left = (width - totalW) / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(214, 7, 12, 27)
        }
        canvas.drawRoundRect(RectF(left, top, left + totalW, top + totalH), 22f, 22f, bgPaint)

        canvas.save()
        canvas.translate((width - maxTextW) / 2f, top + padY)
        finalLayout.draw(canvas)
        canvas.restore()
        return bmp
    }

    private fun drawStudioBackground(canvas: Canvas, w: Int, h: Int) {
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0A1530"), Color.parseColor("#070C1B"), Color.parseColor("#03060E")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun drawCenteredTextBlock(
        canvas: Canvas,
        text: String,
        maxWidth: Float,
        x: Float,
        y: Float,
        textSizePx: Float,
        colorInt: Int,
        tf: Typeface
    ) {
        if (text.isBlank()) return
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = textSizePx
            typeface = tf
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, maxWidth.toInt().coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.08f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun fitRect(srcW: Int, srcH: Int, bounds: RectF): RectF {
        if (srcW <= 0 || srcH <= 0) return bounds
        val ratio = minOf(bounds.width() / srcW, bounds.height() / srcH)
        val w = srcW * ratio
        val h = srcH * ratio
        val cx = bounds.centerX()
        val cy = bounds.centerY()
        return RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
    }

    private fun savePng(bmp: Bitmap, outPng: File) {
        outPng.parentFile?.mkdirs()
        FileOutputStream(outPng).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
    }
}
