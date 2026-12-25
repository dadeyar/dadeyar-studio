package com.dadeyar.studio.motion.engine

import com.dadeyar.studio.motion.model.MotionTimeline
import com.dadeyar.studio.motion.model.MotionV2Style
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure-Kotlin offline studio SFX synthesizer (44.1 kHz).
 * Generates crisp transition whooshes, UI pops, mouse clicks, marker scratches,
 * paper flips, red stamp thuds, and approval chimes with zero external audio assets.
 */
object MotionSfxSynthesizer {

    const val SAMPLE_RATE = 44100

    fun mixTimelineSfxInto(
        timeline: MotionTimeline,
        defaultStyle: MotionV2Style,
        leftBuf: FloatArray,
        rightBuf: FloatArray
    ) {
        val total = min(leftBuf.size, rightBuf.size)
        if (total <= 0) return

        timeline.entries.forEachIndexed { idx, entry ->
            val start = entry.startSec
            val style = entry.scene.v2Style ?: defaultStyle
            val cue = entry.scene.sfxCue.trim().lowercase()

            // 1. Transition cue at scene start
            when {
                style == MotionV2Style.PAPER_COLLAGE || style == MotionV2Style.VINTAGE_EDITORIAL || cue == "paper" ->
                    addPaperFlip(leftBuf, rightBuf, (start - 0.08f).coerceAtLeast(0f), 0.21f)
                idx == 0 ->
                    addWhoosh(leftBuf, rightBuf, 0f, 0.36f, 0.16f, upward = true)
                else ->
                    addWhoosh(leftBuf, rightBuf, (start - 0.10f).coerceAtLeast(0f), 0.42f, 0.20f, upward = idx % 2 == 1)
            }

            // 2. Highlight marker / oval scratch cue
            if (entry.scene.highlightWord.isNotBlank() || style == MotionV2Style.MINIMAL_BLUEPRINT || style == MotionV2Style.CREAM_GRID_EDU) {
                addMarkerScratch(leftBuf, rightBuf, start + 0.65f, 0.58f, 0.085f)
            }

            // 3. Staggered crisp UI card pops
            val popCount = entry.scene.cards.size.coerceIn(1, 3)
            for (c in 0 until popCount) {
                addPop(leftBuf, rightBuf, start + 0.32f + c * 0.28f, 480f + c * 90f, 0.12f)
            }

            // 3b. Dynamic kinetic beat pops aligned with v3.0.0 visual action cadence (~every 1.6s)
            val sceneDur = (entry.endSec - entry.startSec).coerceAtLeast(0f)
            val layoutName = entry.scene.v2Layout.name
            if (sceneDur >= 4.5f) {
                var beatT = 1.4f
                var beatIdx = 0
                while (beatT < sceneDur - 0.9f && beatIdx < 6) {
                    addPop(leftBuf, rightBuf, start + beatT, 490f + (beatIdx % 4) * 75f, 0.095f)
                    beatT += 1.65f
                    beatIdx++
                }
            }

            // 4. Optional signature cue & v3.0.0 mid-shot stage transitions
            val isLast = idx == timeline.entries.lastIndex
            when {
                layoutName == "HERO_HOOK" && sceneDur >= 6.5f ->
                    addWhoosh(leftBuf, rightBuf, start + sceneDur * 0.59f, 0.36f, 0.17f, upward = true)
                layoutName == "NODE_CONNECTOR" && sceneDur >= 5.5f -> {
                    addMarkerScratch(leftBuf, rightBuf, start + sceneDur * 0.51f, 0.45f, 0.085f)
                    addWhoosh(leftBuf, rightBuf, start + sceneDur * 0.61f, 0.38f, 0.18f, upward = true)
                }
                (layoutName == "TIMELINE_STEPS" || layoutName == "CHECKLIST_NOTE") && sceneDur >= 5.2f ->
                    addWhoosh(leftBuf, rightBuf, start + sceneDur * 0.31f, 0.34f, 0.16f, upward = false)
                cue == "stamp" || layoutName == "QUOTE_STAMP" || style == MotionV2Style.VINTAGE_EDITORIAL ->
                    addStampThud(leftBuf, rightBuf, start + (sceneDur * 0.34f).coerceIn(0.8f, 1.9f), 0.21f)
                layoutName == "SPLIT_TABLET_DIFF" -> {
                    val clickAt = (sceneDur * 0.64f).coerceIn(2.4f, (sceneDur - 0.85f).coerceAtLeast(2.4f))
                    addClick(leftBuf, rightBuf, start + clickAt, 0.23f)
                    addChime(leftBuf, rightBuf, start + clickAt + 0.08f, floatArrayOf(587.33f, 880.0f), 0.16f, 0.65f)
                }
                isLast -> {
                    val clickAt = if (sceneDur >= 4.4f) sceneDur * 0.78f else (sceneDur * 0.60f).coerceAtLeast(1.3f)
                    val safeClick = clickAt.coerceAtMost((sceneDur - 0.75f).coerceAtLeast(0.4f))
                    if (sceneDur >= 4.4f) {
                        addWhoosh(leftBuf, rightBuf, start + sceneDur * 0.45f, 0.40f, 0.19f, upward = false)
                    }
                    addClick(leftBuf, rightBuf, start + safeClick, 0.23f)
                    addChime(leftBuf, rightBuf, start + safeClick + 0.06f, floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f), 0.17f, 0.95f)
                }
                cue == "click" ->
                    addClick(leftBuf, rightBuf, start + 1.45f, 0.22f)
                cue == "chime" ->
                    addChime(leftBuf, rightBuf, start + 1.15f, floatArrayOf(587.33f, 880.0f), 0.15f, 0.60f)
            }
        }
    }

    private fun addSample(lBuf: FloatArray, rBuf: FloatArray, idx: Int, l: Float, r: Float) {
        if (idx in lBuf.indices && idx in rBuf.indices) {
            lBuf[idx] += l
            rBuf[idx] += r
        }
    }

    fun addWhoosh(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, durSec: Float, amp: Float, upward: Boolean) {
        val rng = Random((timeSec * 1000).toInt())
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        var prev = 0f
        for (j in 0 until m) {
            val p = j.toFloat() / m
            val env = sin(PI * p).toFloat().pow(1.4f)
            val noise = rng.nextFloat() * 2f - 1f
            val cutoff = if (upward) (0.04f + 0.28f * p) else (0.30f - 0.25f * p)
            prev += cutoff * (noise - prev)
            val pan = (p * 2f - 1f) * 0.45f
            val s = prev * amp * env
            addSample(lBuf, rBuf, s0 + j, s * (1f - pan * 0.5f), s * (1f + pan * 0.5f))
        }
    }

    fun addPop(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, pitchHz: Float, amp: Float) {
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (0.10f * SAMPLE_RATE).toInt()
        for (j in 0 until m) {
            val t = j.toFloat() / SAMPLE_RATE
            val freq = pitchHz * (1f + 0.75f * exp(-t * 45f))
            val env = exp(-t * 34f)
            val s = sin(2.0 * PI * freq * t).toFloat() * amp * env
            addSample(lBuf, rBuf, s0 + j, s, s)
        }
    }

    fun addClick(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, amp: Float) {
        val rng = Random(42 + (timeSec * 1000).toInt())
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (0.055f * SAMPLE_RATE).toInt()
        for (j in 0 until m) {
            val t = j.toFloat() / SAMPLE_RATE
            val env = exp(-t * 95f)
            val s = (sin(2.0 * PI * 1650.0 * t).toFloat() * 0.65f + (rng.nextFloat() * 0.7f - 0.35f)) * amp * env
            addSample(lBuf, rBuf, s0 + j, s, s)
        }
    }

    fun addMarkerScratch(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, durSec: Float, amp: Float) {
        val rng = Random(777 + (timeSec * 100).toInt())
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        var lp = 0f
        for (j in 0 until m) {
            val p = j.toFloat() / m
            val env = sin(PI * p).toFloat() * (0.7f + 0.3f * sin(p * 18f))
            val n = rng.nextFloat() * 2f - 1f
            lp += 0.22f * (n - lp)
            val hp = (n - lp) * amp * env
            addSample(lBuf, rBuf, s0 + j, hp, hp)
        }
    }

    fun addPaperFlip(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, amp: Float) {
        val rng = Random(919 + (timeSec * 100).toInt())
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (0.24f * SAMPLE_RATE).toInt()
        var lp = 0f
        for (j in 0 until m) {
            val p = j.toFloat() / m
            val env = sin(PI * p).toFloat().pow(0.9f) * exp(-p * 2.2f)
            val n = rng.nextFloat() * 2f - 1f
            lp += 0.35f * (n - lp)
            val crisp = (n - lp * 0.7f) * amp * env
            addSample(lBuf, rBuf, s0 + j, crisp * 0.9f, crisp * 1.1f)
        }
    }

    fun addStampThud(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, amp: Float) {
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (0.16f * SAMPLE_RATE).toInt()
        for (j in 0 until m) {
            val t = j.toFloat() / SAMPLE_RATE
            val freq = 115f * exp(-t * 28f) + 42f
            val env = exp(-t * 22f)
            val s = sin(2.0 * PI * freq * t).toFloat() * amp * env
            addSample(lBuf, rBuf, s0 + j, s, s)
        }
    }

    fun addChime(lBuf: FloatArray, rBuf: FloatArray, timeSec: Float, freqs: FloatArray, amp: Float, durSec: Float) {
        val s0 = (timeSec * SAMPLE_RATE).toInt()
        val m = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        for (j in 0 until m) {
            val t = j.toFloat() / SAMPLE_RATE
            val env = exp(-t * 3.8f) * min(1f, t / 0.01f)
            var sum = 0f
            for (f in freqs) sum += sin(2.0 * PI * f * t).toFloat()
            val s = (sum / freqs.size.coerceAtLeast(1)) * amp * env
            addSample(lBuf, rBuf, s0 + j, s, s)
        }
    }
}
