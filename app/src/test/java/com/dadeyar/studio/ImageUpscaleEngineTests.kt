package com.dadeyar.studio

import com.dadeyar.studio.engine.ImageTargetPreset
import com.dadeyar.studio.engine.ImageUpscaleMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageUpscaleEngineTests {

    @Test
    fun targetDimensionsCoverAll6StandardPresetsAndCap4K() {
        assertEquals(6, ImageTargetPreset.entries.size)
        assertEquals(1080 to 1920, ImageUpscaleMath.computeTargetDimensions(640, 480, ImageTargetPreset.REELS_9_16))
        assertEquals(1920 to 1080, ImageUpscaleMath.computeTargetDimensions(640, 480, ImageTargetPreset.YOUTUBE_16_9))
        assertEquals(1080 to 1080, ImageUpscaleMath.computeTargetDimensions(640, 480, ImageTargetPreset.POST_1_1))
        assertEquals(1080 to 1350, ImageUpscaleMath.computeTargetDimensions(640, 480, ImageTargetPreset.PORTRAIT_4_5))
        assertEquals(1280 to 960, ImageUpscaleMath.computeTargetDimensions(640, 480, ImageTargetPreset.KEEP_RATIO_2X))

        // Large 4x upscale is capped at 3840 longest edge while preserving aspect ratio
        val (w4k, h4k) = ImageUpscaleMath.computeTargetDimensions(1600, 900, ImageTargetPreset.KEEP_RATIO_4X)
        assertEquals(3840, w4k)
        assertEquals(2160, h4k)
    }

    @Test
    fun cropAndFitRectsPreserveAspectRatioWithoutDistortion() {
        // Landscape source 1600x900 cropped into 9:16 portrait 1080x1920
        val crop = ImageUpscaleMath.computeCropSourceRect(1600, 900, 1080, 1920, focusX = 0.5f, focusY = 0.5f)
        val cropW = crop[2] - crop[0]
        val cropH = crop[3] - crop[1]
        assertEquals(900f, cropH, 0.5f)
        assertEquals(1080f / 1920f, cropW / cropH, 0.005f)
        assertTrue(crop[0] >= 0f && crop[2] <= 1600f)

        // Portrait source 900x1600 fitted into 16:9 landscape 1920x1080 without cropping
        val fit = ImageUpscaleMath.computeFitDestRect(900, 1600, 1920, 1080)
        val drawW = fit[2] - fit[0]
        val drawH = fit[3] - fit[1]
        assertEquals(1080f, drawH, 0.5f)
        assertEquals(900f / 1600f, drawW / drawH, 0.005f)
    }

    @Test
    fun unsharpMaskEnhancesEdgeContrastAndClampsRgbSafely() {
        val w = 8
        val h = 8
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            val v = if (x < 4) 60 else 190
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = ImageUpscaleMath.applyUnsharpMaskPixels(pixels, w, h, amount = 0.9f, denoiseFirst = false)
        assertEquals(pixels.size, out.size)

        // Right on the bright side of the edge (x=4), unsharp mask boosts brightness above 190
        val brightEdgePixel = out[3 * w + 4]
        val brightR = (brightEdgePixel ushr 16) and 0xFF
        val brightAlpha = (brightEdgePixel ushr 24) and 0xFF
        assertEquals(255, brightAlpha)
        assertTrue("Expected edge boost > 190, got $brightR", brightR > 190)

        // Dark side of the edge (x=3) is deepened below 60
        val darkEdgePixel = out[3 * w + 3]
        val darkR = (darkEdgePixel ushr 16) and 0xFF
        assertTrue("Expected dark edge < 60, got $darkR", darkR < 60)
    }
}
