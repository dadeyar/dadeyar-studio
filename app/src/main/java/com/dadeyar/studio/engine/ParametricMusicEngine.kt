package com.dadeyar.studio.engine

import com.dadeyar.studio.motion.model.CustomMusicRecipe
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Parametric offline stereo/mono music synthesizer that turns any AI-composed or Skill-extracted
 * [CustomMusicRecipe] into a rich multi-layered instrumental WAV track.
 */
object ParametricMusicEngine {

    const val SAMPLE_RATE = 44100

    fun generateStereo44100(recipe: CustomMusicRecipe, durationSec: Float): ShortArray {
        val dur = durationSec.coerceAtLeast(1.0f)
        val frameCount = (SAMPLE_RATE * dur).roundToInt().coerceAtLeast(1)
        val out = ShortArray(frameCount * 2)
        val bpm = recipe.bpm.coerceIn(58.0, 155.0)
        val beatLen = 60.0 / bpm

        val safeChords = recipe.chordFrequencies.ifEmpty {
            listOf(
                listOf(220.0, 261.63, 329.63, 392.0),
                listOf(174.61, 220.0, 261.63, 329.63)
            )
        }
        val safeArps = recipe.arpFrequencies.ifEmpty {
            safeChords.map { c ->
                listOf(
                    c.getOrElse(0) { 220.0 } * 2.0,
                    c.getOrElse(1) { 261.63 } * 2.0,
                    c.getOrElse(2) { 329.63 } * 2.0,
                    c.getOrElse(1) { 261.63 } * 2.0
                )
            }
        }
        val drumStrength = recipe.drumEnergy.coerceIn(0f, 0.42f).toDouble()
        val hatStrength = recipe.hatEnergy.coerceIn(0f, 0.14f).toDouble()
        val padWarmth = recipe.padWarmth.coerceIn(0.05f, 0.45f).toDouble()
        val bassPresence = recipe.bassPresence.coerceIn(0f, 0.42f).toDouble()
        val arpDecay = recipe.arpDecaySpeed.coerceIn(3.0, 14.0)

        for (i in 0 until frameCount) {
            val t = i / SAMPLE_RATE.toDouble()
            val beatPos = t / beatLen
            val barIdx = (beatPos / 4.0).toInt() % safeChords.size
            val subBeat = beatPos % 1.0
            val eighthIdx = ((beatPos * 2.0) % 4.0).toInt()
            val eighthFrac = (beatPos * 2.0) % 1.0

            val sidechain = 0.58 + 0.42 * min(1.0, subBeat * 3.4)
            val chord = safeChords[barIdx]
            var padL = 0.0
            var padR = 0.0
            for (cIdx in chord.indices) {
                val freq = chord[cIdx].coerceIn(60.0, 1200.0)
                val v = sin(2.0 * PI * freq * t) * 0.46 +
                    sin(2.0 * PI * (freq * 1.004) * t) * 0.24 +
                    sin(2.0 * PI * (freq * 0.5) * t) * 0.30
                val pan = if (cIdx % 2 == 0) 0.58 else 0.42
                padL += v * pan
                padR += v * (1.0 - pan)
            }
            val chordDiv = chord.size.coerceAtLeast(1).toDouble()
            padL = (padL / chordDiv) * padWarmth * sidechain
            padR = (padR / chordDiv) * padWarmth * sidechain

            val bassRoot = (chord.firstOrNull() ?: 220.0) * 0.5
            val bass = sin(2.0 * PI * bassRoot.coerceIn(45.0, 180.0) * t) *
                (0.55 + 0.45 * exp(-subBeat * 4.5)) * bassPresence

            val arpRow = safeArps[barIdx % safeArps.size]
            val arpFreq = arpRow[eighthIdx % arpRow.size].coerceIn(160.0, 1800.0)
            val arpAmp = 0.14 * exp(-eighthFrac * arpDecay)
            val arp = (sin(2.0 * PI * arpFreq * t) + 0.26 * sin(2.0 * PI * arpFreq * 2.0 * t)) * arpAmp

            val kickEnv = exp(-subBeat * 17.0)
            val kickFreq = 46.0 + 88.0 * exp(-subBeat * 32.0)
            val kick = sin(2.0 * PI * kickFreq * subBeat * beatLen) * kickEnv * drumStrength

            val offbeat = (beatPos + 0.5) % 1.0
            val hat = sin(2.0 * PI * 6137.0 * t) * sin(2.0 * PI * 8941.0 * t) * exp(-offbeat * 42.0) * hatStrength

            val fade = when {
                t < 0.7 -> t / 0.7
                t > dur - 1.3 -> ((dur - t) / 1.3).coerceAtLeast(0.0)
                else -> 1.0
            }

            val l = tanh(((padL + bass + arp * 0.90 + kick + hat) * fade * 0.85)).coerceIn(-0.95, 0.95)
            val r = tanh(((padR + bass + arp * 1.10 + kick + hat) * fade * 0.85)).coerceIn(-0.95, 0.95)
            out[i * 2] = (l * 32767.0).roundToInt().toShort()
            out[i * 2 + 1] = (r * 32767.0).roundToInt().toShort()
        }
        return out
    }

    fun generateMono44100(recipe: CustomMusicRecipe, durationSec: Float): ShortArray {
        val stereo = generateStereo44100(recipe, durationSec)
        val frames = stereo.size / 2
        return ShortArray(frames) { idx ->
            ((stereo[idx * 2].toInt() + stereo[idx * 2 + 1].toInt()) / 2)
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    fun renderRecipeToWavFile(
        recipe: CustomMusicRecipe,
        outWavFile: File,
        durationSec: Float = 24f,
        stereo: Boolean = true
    ): File {
        if (stereo) {
            WavUtils.writeWav(outWavFile, generateStereo44100(recipe, durationSec), SAMPLE_RATE, 2)
        } else {
            WavUtils.writeWav(outWavFile, generateMono44100(recipe, durationSec), SAMPLE_RATE, 1)
        }
        return outWavFile
    }
}
