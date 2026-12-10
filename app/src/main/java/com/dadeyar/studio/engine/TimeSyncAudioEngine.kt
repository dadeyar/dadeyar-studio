package com.dadeyar.studio.engine

import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure JVM audio timing & pitch-preserving WSOLA time-stretcher.
 * Fits ElevenLabs / Iranian Edge-TTS / Gemini Audio speech cleanly inside the exact
 * speech window of a Google Flow video clip while preserving non-speech SFX (like perfume
 * spray or cap opening) before and after speech.
 */
object TimeSyncAudioEngine {

    const val SAMPLE_RATE = 44100

    fun hasSpeech(mono44k: ShortArray): Boolean {
        if (mono44k.isEmpty()) return false
        val frameSize = SAMPLE_RATE / 40
        val frameCount = mono44k.size / frameSize
        if (frameCount <= 0) return false
        var peakRms = 0f
        for (f in 0 until frameCount) {
            val base = f * frameSize
            var sum = 0.0
            for (i in 0 until frameSize) {
                val v = mono44k[base + i] / 32768.0
                sum += v * v
            }
            val rms = sqrt(sum / frameSize).toFloat()
            if (rms > peakRms) peakRms = rms
        }
        return peakRms >= 0.01f
    }

    fun detectSpeechWindow(mono44k: ShortArray): Pair<Float, Float> {
        if (mono44k.isEmpty()) return 0f to 0f
        val frameSize = SAMPLE_RATE / 40 // 25ms
        val frameCount = mono44k.size / frameSize
        if (frameCount <= 0) return 0f to (mono44k.size.toFloat() / SAMPLE_RATE)

        val rmsList = FloatArray(frameCount)
        var peakRms = 0f
        for (f in 0 until frameCount) {
            val base = f * frameSize
            var sum = 0.0
            for (i in 0 until frameSize) {
                val v = mono44k[base + i] / 32768.0
                sum += v * v
            }
            val rms = sqrt(sum / frameSize).toFloat()
            rmsList[f] = rms
            if (rms > peakRms) peakRms = rms
        }

        if (peakRms < 0.01f) return 0f to (mono44k.size.toFloat() / SAMPLE_RATE)
        val threshold = max(0.015f, peakRms * 0.18f)

        val firstSpeechFrame = rmsList.indexOfFirst { it >= threshold }.let { if (it < 0) 0 else it }
        val lastSpeechFrame = rmsList.indexOfLast { it >= threshold }.let { if (it < 0) frameCount - 1 else it }

        val startSec = (firstSpeechFrame * frameSize).toFloat() / SAMPLE_RATE
        val endSec = ((lastSpeechFrame + 1) * frameSize).toFloat() / SAMPLE_RATE
        return startSec to endSec.coerceAtLeast(startSec + 0.4f)
    }

    fun trimSilence(mono44k: ShortArray): ShortArray {
        if (mono44k.isEmpty()) return mono44k
        val (sSec, eSec) = detectSpeechWindow(mono44k)
        val sIdx = (sSec * SAMPLE_RATE).roundToInt().coerceIn(0, mono44k.size - 1)
        val eIdx = (eSec * SAMPLE_RATE).roundToInt().coerceIn(sIdx + 1, mono44k.size)
        return mono44k.copyOfRange(sIdx, eIdx)
    }

    /**
     * Trims leading/trailing dead silence while preserving smooth breathing cushion (`padMs`)
     * and linear edge micro-fades (`fadeMs`) so concatenated segments never click or cut sharply.
     */
    fun trimSilenceWithMicroFades(
        mono44k: ShortArray,
        padMs: Int = 35,
        fadeMs: Int = 14
    ): ShortArray {
        if (mono44k.isEmpty()) return mono44k
        val (sSec, eSec) = detectSpeechWindow(mono44k)
        val padSamples = (padMs * SAMPLE_RATE) / 1000
        val sIdx = ((sSec * SAMPLE_RATE).roundToInt() - padSamples).coerceIn(0, mono44k.size - 1)
        val eIdx = ((eSec * SAMPLE_RATE).roundToInt() + padSamples).coerceIn(sIdx + 1, mono44k.size)
        val trimmed = mono44k.copyOfRange(sIdx, eIdx)
        val fadeSamples = min((fadeMs * SAMPLE_RATE) / 1000, trimmed.size / 6)
        if (fadeSamples > 0) {
            for (i in 0 until fadeSamples) {
                val gainIn = i.toFloat() / fadeSamples
                trimmed[i] = (trimmed[i] * gainIn).roundToInt().toShort()
                val tailIdx = trimmed.size - 1 - i
                trimmed[tailIdx] = (trimmed[tailIdx] * gainIn).roundToInt().toShort()
            }
        }
        return trimmed
    }

    /**
     * Fits spoken WAV samples cleanly inside [maxAllowedSamples] using pitch-preserving WSOLA
     * up to [maxSpeedupRatio] without rushing past natural human intelligibility.
     */
    fun fitSpeechSamplesToBudget(
        mono44k: ShortArray,
        maxAllowedSamples: Int,
        maxSpeedupRatio: Float = 1.45f
    ): ShortArray {
        val clean = trimSilenceWithMicroFades(mono44k)
        if (clean.isEmpty() || maxAllowedSamples <= 0) return clean
        if (clean.size <= maxAllowedSamples) return clean
        val minAllowedByRatio = (clean.size / maxSpeedupRatio.coerceIn(1.05f, 1.8f)).roundToInt().coerceAtLeast(SAMPLE_RATE / 4)
        val targetLen = max(maxAllowedSamples, minAllowedByRatio).coerceAtLeast(1)
        val stretched = timeStretchWsola(clean, targetLen)
        val fadeSamples = min((12 * SAMPLE_RATE) / 1000, stretched.size / 6)
        if (fadeSamples > 0) {
            for (i in 0 until fadeSamples) {
                val g = i.toFloat() / fadeSamples
                stretched[i] = (stretched[i] * g).roundToInt().toShort()
                val tailIdx = stretched.size - 1 - i
                stretched[tailIdx] = (stretched[tailIdx] * g).roundToInt().toShort()
            }
        }
        return stretched
    }

    /**
     * Pitch-preserving WSOLA (Waveform Similarity Overlap-Add) time-scale modification.
     */
    fun timeStretchWsola(samples: ShortArray, targetLength: Int): ShortArray {
        if (samples.isEmpty() || targetLength <= 0) return ShortArray(max(1, targetLength))
        if (abs(samples.size - targetLength) < 256) {
            return ShortArray(targetLength) { i -> if (i < samples.size) samples[i] else 0 }
        }

        val winLen = 1320 // ~30ms at 44.1kHz
        val synHop = winLen / 2
        val searchRadius = 220
        if (samples.size < winLen * 2 || targetLength < winLen * 2) {
            // Simple linear interpolation for ultra-short buffers
            val ratio = (samples.size - 1).toDouble() / max(1, targetLength - 1)
            return ShortArray(targetLength) { i ->
                val p = i * ratio
                val idx = p.toInt().coerceIn(0, samples.size - 1)
                val nxt = (idx + 1).coerceIn(0, samples.size - 1)
                val frac = p - idx
                (samples[idx] * (1.0 - frac) + samples[nxt] * frac).roundToInt().toShort()
            }
        }

        val hann = DoubleArray(winLen) { i -> 0.5 * (1.0 - cos(2.0 * PI * i / (winLen - 1))) }
        val outAccum = DoubleArray(targetLength)
        val normAccum = DoubleArray(targetLength)
        val anaScale = (samples.size - winLen).toDouble() / max(1, targetLength - winLen).toDouble()

        var synPos = 0
        var prevBestAna = 0

        while (synPos < targetLength) {
            val expectedAna = (synPos * anaScale).roundToInt().coerceIn(0, samples.size - winLen)
            var bestAna = expectedAna
            if (synPos > 0) {
                val refStart = (prevBestAna + synHop).coerceIn(0, samples.size - winLen)
                var bestCorr = Double.NEGATIVE_INFINITY
                val minCand = max(0, expectedAna - searchRadius)
                val maxCand = min(samples.size - winLen, expectedAna + searchRadius)
                for (cand in minCand..maxCand step 8) {
                    var corr = 0.0
                    for (k in 0 until synHop step 4) {
                        corr += samples[refStart + k].toDouble() * samples[cand + k].toDouble()
                    }
                    if (corr > bestCorr) {
                        bestCorr = corr
                        bestAna = cand
                    }
                }
            }

            val copyLen = min(winLen, targetLength - synPos)
            for (k in 0 until copyLen) {
                val w = hann[k]
                outAccum[synPos + k] += samples[bestAna + k].toDouble() * w
                normAccum[synPos + k] += w
            }
            prevBestAna = bestAna
            synPos += synHop
        }

        return ShortArray(targetLength) { i ->
            val v = if (normAccum[i] > 1e-6) outAccum[i] / normAccum[i] else 0.0
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun replaceSpeechWindowKeepingSfx(
        originalFlowMono: ShortArray,
        newSpeechMono: ShortArray,
        outWav: File
    ): Float {
        if (originalFlowMono.isEmpty()) {
            WavUtils.writeWav(outWav, WavUtils.normalizeAndSoftLimit(newSpeechMono), SAMPLE_RATE, 1)
            return newSpeechMono.size.toFloat() / SAMPLE_RATE
        }

        val trimmedNew = trimSilence(newSpeechMono)

        // When the source clip has no spoken voice (e.g. silent offline or image-to-video clip),
        // NEVER time-stretch short speech across the full 8s clip — play it cleanly at natural 1.0x pace!
        if (!hasSpeech(originalFlowMono)) {
            val outLen = max(originalFlowMono.size, trimmedNew.size + (SAMPLE_RATE / 2))
            val result = ShortArray(outLen)
            val startOffset = min((SAMPLE_RATE * 0.25f).roundToInt(), max(0, outLen - trimmedNew.size))
            val fadeLen = min(880, trimmedNew.size / 8)
            for (i in trimmedNew.indices) {
                val env = when {
                    fadeLen > 0 && i < fadeLen -> i.toFloat() / fadeLen
                    fadeLen > 0 && i >= trimmedNew.size - fadeLen -> (trimmedNew.size - 1 - i).toFloat().coerceAtLeast(0f) / fadeLen
                    else -> 1f
                }
                val bgBed = if (startOffset + i < originalFlowMono.size) originalFlowMono[startOffset + i] * 0.35f else 0f
                if (startOffset + i < result.size) {
                    result[startOffset + i] = (trimmedNew[i] * env + bgBed)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }
            WavUtils.writeWav(outWav, WavUtils.normalizeAndSoftLimit(result), SAMPLE_RATE, 1)
            return result.size.toFloat() / SAMPLE_RATE
        }

        val (startSec, endSec) = detectSpeechWindow(originalFlowMono)
        val rawStartIdx = (startSec * SAMPLE_RATE).roundToInt().coerceIn(0, originalFlowMono.size - 1)
        val rawEndIdx = (endSec * SAMPLE_RATE).roundToInt().coerceIn(rawStartIdx + 1, originalFlowMono.size)
        val rawWindowLen = rawEndIdx - rawStartIdx

        // Clamp WSOLA time-stretch strictly within 0.82x..1.28x of natural speech so voices never sound slow-motion
        val minNaturalLen = (trimmedNew.size * 0.78f).roundToInt().coerceAtLeast(4410)
        val maxNaturalLen = (trimmedNew.size * 1.22f).roundToInt().coerceAtLeast(minNaturalLen)
        val windowLen = rawWindowLen.coerceIn(minNaturalLen, maxNaturalLen)
            .coerceAtMost(originalFlowMono.size - rawStartIdx)
            .coerceAtLeast(1)
        val endIdx = (rawStartIdx + windowLen).coerceAtMost(originalFlowMono.size)
        val startIdx = rawStartIdx

        val stretchedNew = timeStretchWsola(trimmedNew, windowLen)

        val result = ShortArray(originalFlowMono.size)
        val fadeLen = min(1320, windowLen / 6)

        for (i in result.indices) {
            result[i] = when {
                i < startIdx -> originalFlowMono[i]
                i >= endIdx -> originalFlowMono[i]
                else -> {
                    val local = i - startIdx
                    val env = when {
                        local < fadeLen -> local.toFloat() / fadeLen
                        local >= windowLen - fadeLen -> (windowLen - 1 - local).toFloat() / fadeLen
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val sfxBed = originalFlowMono[i] * (1f - env) * 0.5f
                    (stretchedNew[local] * env + sfxBed)
                        .roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }
        }

        WavUtils.writeWav(outWav, WavUtils.normalizeAndSoftLimit(result), SAMPLE_RATE, 1)
        return result.size.toFloat() / SAMPLE_RATE
    }
}
