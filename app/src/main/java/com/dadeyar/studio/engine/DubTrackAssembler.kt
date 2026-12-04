package com.dadeyar.studio.engine

import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure JVM audio timeline assembler for Auto-Dub.
 * Places dubbed segments at target timestamps (avoiding overlap) and optionally mixes
 * an Auto-Ducked original ambient bed (14% during speech, 45% in silent gaps).
 */
object DubTrackAssembler {

    const val SAMPLE_RATE = 44100

    fun assembleDubTrack(
        totalDurationSec: Float,
        segments: List<Pair<Float, WavUtils.WavData>>,
        originalMono44100: ShortArray?,
        keepAmbientBed: Boolean,
        outWavFile: File
    ): Float {
        val sorted = segments.sortedBy { it.first }
        var requiredSamples = (totalDurationSec.coerceAtLeast(1f) * SAMPLE_RATE).roundToInt()

        val placements = mutableListOf<Pair<Int, ShortArray>>()
        var cursorSample = 0
        val gapSamples = (0.08f * SAMPLE_RATE).roundToInt()

        for ((startSec, wav) in sorted) {
            val mono = WavUtils.toMono44100(wav)
            if (mono.isEmpty()) continue
            val desiredStart = (startSec.coerceAtLeast(0f) * SAMPLE_RATE).roundToInt()
            val actualStart = max(desiredStart, cursorSample)
            placements.add(actualStart to mono)
            cursorSample = actualStart + mono.size + gapSamples
            requiredSamples = max(requiredSamples, actualStart + mono.size)
        }

        val finalLen = max(requiredSamples, originalMono44100?.size ?: SAMPLE_RATE)
        val speechMix = FloatArray(finalLen)
        val speechActive = BooleanArray(finalLen)

        for ((startIdx, mono) in placements) {
            val endIdx = min(finalLen, startIdx + mono.size)
            for (i in startIdx until endIdx) {
                speechMix[i] += mono[i - startIdx].toFloat()
                speechActive[i] = true
            }
        }

        val outSamples = ShortArray(finalLen)
        var duckGain = 0.45f
        val attackStep = 0.004f
        val releaseStep = 0.0008f

        for (i in 0 until finalLen) {
            val targetDuck = if (speechActive[i]) 0.14f else 0.45f
            duckGain = if (duckGain > targetDuck) {
                max(targetDuck, duckGain - attackStep)
            } else {
                min(targetDuck, duckGain + releaseStep)
            }

            val ambient = if (keepAmbientBed && originalMono44100 != null && i < originalMono44100.size) {
                originalMono44100[i].toFloat() * duckGain
            } else {
                0f
            }
            val mixed = (speechMix[i] + ambient)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            outSamples[i] = mixed
        }

        val normalized = WavUtils.normalizeAndSoftLimit(outSamples)
        WavUtils.writeWav(outWavFile, normalized, sampleRate = SAMPLE_RATE, channels = 1)
        return finalLen.toFloat() / SAMPLE_RATE.toFloat()
    }
}
