package com.dadeyar.studio.engine

import com.dadeyar.studio.data.BgmStyle
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object BgmSynthesizer {

    fun generateMono44100(style: BgmStyle, durationSec: Float): ShortArray {
        val sampleRate = 44100
        val frameCount = (sampleRate * durationSec).roundToInt().coerceAtLeast(1)
        val out = ShortArray(frameCount)
        if (style == BgmStyle.NONE) return out

        val bpm = when (style) {
            BgmStyle.UPBEAT_COMMERCIAL -> 116.0
            BgmStyle.MODERN_TECH -> 108.0
            BgmStyle.LUXURY_WARM -> 86.0
            BgmStyle.NONE -> 100.0
        }
        val beatLen = 60.0 / bpm

        val chords = when (style) {
            BgmStyle.UPBEAT_COMMERCIAL -> arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00)
            )
            BgmStyle.MODERN_TECH -> arrayOf(
                doubleArrayOf(220.00, 261.63, 329.63, 440.00),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00),
                doubleArrayOf(164.81, 196.00, 246.94, 329.63),
                doubleArrayOf(174.61, 220.00, 261.63, 349.23)
            )
            else -> arrayOf(
                doubleArrayOf(196.00, 246.94, 293.66, 392.00),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)
            )
        }

        val arpNotes = when (style) {
            BgmStyle.UPBEAT_COMMERCIAL -> arrayOf(
                doubleArrayOf(523.25, 659.25, 783.99, 659.25),
                doubleArrayOf(440.00, 523.25, 659.25, 523.25),
                doubleArrayOf(349.23, 440.00, 523.25, 440.00),
                doubleArrayOf(392.00, 493.88, 587.33, 493.88)
            )
            BgmStyle.MODERN_TECH -> arrayOf(
                doubleArrayOf(440.00, 523.25, 659.25, 880.00),
                doubleArrayOf(392.00, 493.88, 587.33, 783.99),
                doubleArrayOf(329.63, 392.00, 493.88, 659.25),
                doubleArrayOf(349.23, 440.00, 523.25, 698.46)
            )
            else -> arrayOf(
                doubleArrayOf(392.00, 493.88, 587.33, 493.88),
                doubleArrayOf(440.00, 523.25, 659.25, 523.25),
                doubleArrayOf(349.23, 440.00, 523.25, 440.00),
                doubleArrayOf(392.00, 493.88, 587.33, 440.00)
            )
        }

        for (i in 0 until frameCount) {
            val t = i / sampleRate.toDouble()
            val beatPos = t / beatLen
            val barIdx = (beatPos / 4.0).toInt() % chords.size
            val subBeat = beatPos % 1.0
            val eighthIdx = ((beatPos * 2.0) % 4.0).toInt()
            val eighthFrac = (beatPos * 2.0) % 1.0

            val sidechain = 0.62 + 0.38 * min(1.0, subBeat * 3.5)
            var pad = 0.0
            val chord = chords[barIdx]
            for (freq in chord) {
                pad += sin(2.0 * PI * freq * t) * 0.11 + sin(2.0 * PI * (freq * 0.5) * t) * 0.06
            }
            pad *= sidechain

            val arpFreq = arpNotes[barIdx][eighthIdx]
            val arpDecay = if (style == BgmStyle.LUXURY_WARM) 5.5 else 8.0
            val arpAmp = (if (style == BgmStyle.LUXURY_WARM) 0.08 else 0.14) * exp(-eighthFrac * arpDecay)
            val arp = (sin(2.0 * PI * arpFreq * t) + 0.25 * sin(2.0 * PI * arpFreq * 2.0 * t)) * arpAmp

            val kickStrength = when (style) {
                BgmStyle.UPBEAT_COMMERCIAL -> 0.26
                BgmStyle.MODERN_TECH -> 0.20
                else -> 0.07
            }
            val kick = sin(2.0 * PI * (48.0 + 85.0 * exp(-subBeat * 34.0)) * subBeat * beatLen) *
                exp(-subBeat * 18.0) * kickStrength

            val fade = when {
                t < 0.7 -> t / 0.7
                t > durationSec - 1.4 -> ((durationSec - t) / 1.4).coerceAtLeast(0.0)
                else -> 1.0
            }
            val sample = (pad + arp + kick) * fade * 0.62
            out[i] = (sample * 32767.0).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
