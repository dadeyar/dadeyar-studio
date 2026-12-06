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
            BgmStyle.UPBEAT_COMMERCIAL -> 118.0
            BgmStyle.MODERN_TECH -> 110.0
            BgmStyle.LUXURY_WARM -> 84.0
            BgmStyle.LOFI_CHILL -> 76.0
            BgmStyle.EPIC_CINEMATIC -> 92.0
            BgmStyle.ACOUSTIC_CAFE -> 96.0
            BgmStyle.HIPHOP_URBAN -> 94.0
            BgmStyle.PERSIAN_MODERN -> 100.0
            BgmStyle.PIANO_EMOTIONAL -> 72.0
            BgmStyle.ENERGETIC_FITNESS -> 128.0
            BgmStyle.PODCAST_SOFT -> 82.0
            BgmStyle.NONE -> 100.0
        }
        val beatLen = 60.0 / bpm

        val chords = when (style) {
            BgmStyle.UPBEAT_COMMERCIAL, BgmStyle.ENERGETIC_FITNESS -> arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00)
            )
            BgmStyle.MODERN_TECH, BgmStyle.HIPHOP_URBAN -> arrayOf(
                doubleArrayOf(220.00, 261.63, 329.63, 440.00),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00),
                doubleArrayOf(164.81, 196.00, 246.94, 329.63),
                doubleArrayOf(174.61, 220.00, 261.63, 349.23)
            )
            BgmStyle.EPIC_CINEMATIC -> arrayOf(
                doubleArrayOf(146.83, 220.00, 293.66, 349.23),
                doubleArrayOf(130.81, 196.00, 261.63, 329.63),
                doubleArrayOf(116.54, 174.61, 233.08, 293.66),
                doubleArrayOf(130.81, 196.00, 261.63, 392.00)
            )
            BgmStyle.PERSIAN_MODERN -> arrayOf(
                // Hijaz / Esfahan flavor intervals
                doubleArrayOf(220.00, 233.08, 277.18, 329.63),
                doubleArrayOf(196.00, 233.08, 293.66, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 349.23),
                doubleArrayOf(164.81, 207.65, 246.94, 329.63)
            )
            BgmStyle.PIANO_EMOTIONAL, BgmStyle.LOFI_CHILL, BgmStyle.PODCAST_SOFT -> arrayOf(
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 349.23),
                doubleArrayOf(164.81, 196.00, 246.94, 293.66),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00)
            )
            else -> arrayOf(
                doubleArrayOf(196.00, 246.94, 293.66, 392.00),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)
            )
        }

        val arpNotes = when (style) {
            BgmStyle.UPBEAT_COMMERCIAL, BgmStyle.ENERGETIC_FITNESS -> arrayOf(
                doubleArrayOf(523.25, 659.25, 783.99, 659.25),
                doubleArrayOf(440.00, 523.25, 659.25, 523.25),
                doubleArrayOf(349.23, 440.00, 523.25, 440.00),
                doubleArrayOf(392.00, 493.88, 587.33, 493.88)
            )
            BgmStyle.MODERN_TECH, BgmStyle.HIPHOP_URBAN -> arrayOf(
                doubleArrayOf(440.00, 523.25, 659.25, 880.00),
                doubleArrayOf(392.00, 493.88, 587.33, 783.99),
                doubleArrayOf(329.63, 392.00, 493.88, 659.25),
                doubleArrayOf(349.23, 440.00, 523.25, 698.46)
            )
            BgmStyle.PERSIAN_MODERN -> arrayOf(
                doubleArrayOf(440.00, 466.16, 554.37, 659.25),
                doubleArrayOf(392.00, 466.16, 587.33, 466.16),
                doubleArrayOf(349.23, 440.00, 523.25, 440.00),
                doubleArrayOf(329.63, 415.30, 493.88, 440.00)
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
            val isSoftMood = style in setOf(BgmStyle.LUXURY_WARM, BgmStyle.LOFI_CHILL, BgmStyle.PIANO_EMOTIONAL, BgmStyle.PODCAST_SOFT)
            val arpDecay = if (isSoftMood) 5.0 else 8.0
            val arpAmp = (if (isSoftMood) 0.075 else 0.145) * exp(-eighthFrac * arpDecay)
            val arp = (sin(2.0 * PI * arpFreq * t) + 0.25 * sin(2.0 * PI * arpFreq * 2.0 * t)) * arpAmp

            val kickStrength = when (style) {
                BgmStyle.ENERGETIC_FITNESS -> 0.32
                BgmStyle.UPBEAT_COMMERCIAL -> 0.26
                BgmStyle.HIPHOP_URBAN -> 0.28
                BgmStyle.MODERN_TECH -> 0.20
                BgmStyle.EPIC_CINEMATIC -> 0.22
                BgmStyle.PERSIAN_MODERN, BgmStyle.ACOUSTIC_CAFE -> 0.13
                else -> 0.05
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
