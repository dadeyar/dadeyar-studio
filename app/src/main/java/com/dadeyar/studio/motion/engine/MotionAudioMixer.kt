package com.dadeyar.studio.motion.engine

import com.dadeyar.studio.engine.ParametricMusicEngine
import com.dadeyar.studio.engine.WavUtils
import com.dadeyar.studio.motion.model.CustomMusicRecipe
import com.dadeyar.studio.motion.model.MotionBgmStyle
import com.dadeyar.studio.motion.model.MotionTimeline
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

object MotionBgmSynthesizer {

    fun generateStereo44100(style: MotionBgmStyle, durationSec: Float): ShortArray {
        val sampleRate = 44100
        val frameCount = (sampleRate * durationSec).roundToInt().coerceAtLeast(1)
        val out = ShortArray(frameCount * 2)
        if (style == MotionBgmStyle.NONE) return out

        val bpm = when (style) {
            MotionBgmStyle.UPBEAT_REELS -> 116.0
            MotionBgmStyle.MODERN_TECH -> 108.0
            MotionBgmStyle.CALM_EDU -> 84.0
            MotionBgmStyle.NONE -> 100.0
        }
        val beatLen = 60.0 / bpm

        val chords = when (style) {
            MotionBgmStyle.UPBEAT_REELS -> arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 392.00)
            )
            MotionBgmStyle.MODERN_TECH -> arrayOf(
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
            MotionBgmStyle.UPBEAT_REELS -> arrayOf(
                doubleArrayOf(523.25, 659.25, 783.99, 659.25),
                doubleArrayOf(440.00, 523.25, 659.25, 523.25),
                doubleArrayOf(349.23, 440.00, 523.25, 440.00),
                doubleArrayOf(392.00, 493.88, 587.33, 493.88)
            )
            MotionBgmStyle.MODERN_TECH -> arrayOf(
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

            val sidechain = 0.60 + 0.40 * min(1.0, subBeat * 3.5)
            var padL = 0.0
            var padR = 0.0
            val chord = chords[barIdx]
            for (cIdx in chord.indices) {
                val freq = chord[cIdx]
                val v = sin(2.0 * PI * freq * t) * 0.11 + sin(2.0 * PI * (freq * 0.5) * t) * 0.06
                val pan = if (cIdx % 2 == 0) 0.55 else 0.45
                padL += v * pan * 2.0
                padR += v * (1.0 - pan) * 2.0
            }
            padL *= sidechain
            padR *= sidechain

            val arpFreq = arpNotes[barIdx][eighthIdx]
            val arpDecay = if (style == MotionBgmStyle.CALM_EDU) 5.5 else 8.0
            val arpAmp = (if (style == MotionBgmStyle.CALM_EDU) 0.08 else 0.14) * exp(-eighthFrac * arpDecay)
            val arp = (sin(2.0 * PI * arpFreq * t) + 0.28 * sin(2.0 * PI * arpFreq * 2.0 * t)) * arpAmp

            val kickStrength = when (style) {
                MotionBgmStyle.UPBEAT_REELS -> 0.28
                MotionBgmStyle.MODERN_TECH -> 0.22
                else -> 0.08
            }
            val kickEnv = exp(-subBeat * 18.0)
            val kickFreq = 48.0 + 90.0 * exp(-subBeat * 34.0)
            val kick = sin(2.0 * PI * kickFreq * subBeat * beatLen) * kickEnv * kickStrength

            val offbeat = (beatPos + 0.5) % 1.0
            val hatStrength = if (style == MotionBgmStyle.CALM_EDU) 0.0 else 0.05
            val hat = sin(2.0 * PI * 6311.0 * t) * sin(2.0 * PI * 9127.0 * t) * exp(-offbeat * 44.0) * hatStrength

            val fade = when {
                t < 0.7 -> t / 0.7
                t > durationSec - 1.4 -> ((durationSec - t) / 1.4).coerceAtLeast(0.0)
                else -> 1.0
            }

            val l = ((padL + arp * 0.92 + kick + hat) * fade * 0.75).coerceIn(-0.95, 0.95)
            val r = ((padR + arp * 1.08 + kick + hat) * fade * 0.75).coerceIn(-0.95, 0.95)
            out[i * 2] = (l * 32767.0).roundToInt().toShort()
            out[i * 2 + 1] = (r * 32767.0).roundToInt().toShort()
        }
        return out
    }
}

object MotionAudioMixer {

    fun mixTimelineToStereo44100(
        timeline: MotionTimeline,
        bgmStyle: MotionBgmStyle,
        bgmVolume: Float,
        sceneAudioFiles: Map<String, File>,
        rawVideoAudioFile: File? = null,
        rawVideoAudioVolume: Float = 0.25f,
        customMusicRecipe: CustomMusicRecipe? = null,
        audioSceneLeadOffsetSec: Float = 0.0f,
        enableSfx: Boolean = false,
        defaultV2Style: com.dadeyar.studio.motion.model.MotionV2Style = com.dadeyar.studio.motion.model.MotionV2Style.PRODUCT_SAAS
    ): ShortArray {
        val sampleRate = 44100
        val totalFrames = (timeline.totalDurationSec * sampleRate).roundToInt().coerceAtLeast(sampleRate)
        val voiceBuffer = FloatArray(totalFrames)
        val voiceActive = BooleanArray(totalFrames)

        for (entry in timeline.entries) {
            val file = sceneAudioFiles[entry.scene.id] ?: continue
            if (!file.exists() || file.length() < 44) continue
            val wav = runCatching { WavUtils.readWav(file) }.getOrNull() ?: continue
            val normalizedMono = WavUtils.normalizeAndSoftLimit(WavUtils.toMono44100(wav))
            val offsetSec = entry.scene.voiceStartOffsetSec + audioSceneLeadOffsetSec
            val startFrame = ((entry.startSec + offsetSec) * sampleRate).roundToInt().coerceIn(0, totalFrames - 1)
            val maxCopy = min(normalizedMono.size, totalFrames - startFrame)
            val edgeFadeSamples = min(528, maxCopy / 4)
            for (i in 0 until maxCopy) {
                var env = 1.0f
                if (edgeFadeSamples > 0) {
                    if (i < edgeFadeSamples) env = i.toFloat() / edgeFadeSamples.toFloat()
                    else if (i >= maxCopy - edgeFadeSamples) env = (maxCopy - 1 - i).toFloat() / edgeFadeSamples.toFloat()
                }
                val sampleFloat = (normalizedMono[i] / 32767f) * env
                voiceBuffer[startFrame + i] += sampleFloat
                if (abs(sampleFloat) > 0.015f) {
                    voiceActive[startFrame + i] = true
                }
            }
        }

        val rawAudioMono: ShortArray? = if (rawVideoAudioFile != null && rawVideoAudioFile.exists() && rawVideoAudioVolume > 0.01f) {
            runCatching { WavUtils.toMono44100(WavUtils.readWav(rawVideoAudioFile)) }.getOrNull()
        } else null

        val bgmStereo = if (customMusicRecipe != null) {
            ParametricMusicEngine.generateStereo44100(customMusicRecipe, timeline.totalDurationSec)
        } else {
            MotionBgmSynthesizer.generateStereo44100(bgmStyle, timeline.totalDurationSec)
        }

        val sfxL = if (enableSfx) FloatArray(totalFrames) else null
        val sfxR = if (enableSfx) FloatArray(totalFrames) else null
        if (sfxL != null && sfxR != null) {
            MotionSfxSynthesizer.mixTimelineSfxInto(timeline, defaultV2Style, sfxL, sfxR)
        }

        val out = ShortArray(totalFrames * 2)
        val safeBgmVol = bgmVolume.coerceIn(0f, 1f)
        val safeRawVol = rawVideoAudioVolume.coerceIn(0f, 1f)
        var duckEnvelope = 1.0f

        val masterEndFade = min(660, totalFrames / 8)
        for (i in 0 until totalFrames) {
            val targetDuck = if (voiceActive[i]) 0.42f else 1.0f
            duckEnvelope += (targetDuck - duckEnvelope) * 0.004f

            var masterEnv = 1.0f
            if (masterEndFade > 0) {
                if (i < 220) masterEnv = i / 220f
                else if (i >= totalFrames - masterEndFade) masterEnv = (totalFrames - 1 - i).toFloat() / masterEndFade.toFloat()
            }

            val v = voiceBuffer[i] * 1.12f
            val rawSample = if (rawAudioMono != null && rawAudioMono.isNotEmpty()) {
                (rawAudioMono[i % rawAudioMono.size] / 32767f) * safeRawVol * duckEnvelope
            } else 0f
            val bgmL = if (i * 2 < bgmStereo.size) (bgmStereo[i * 2] / 32767f) * safeBgmVol * duckEnvelope else 0f
            val bgmR = if (i * 2 + 1 < bgmStereo.size) (bgmStereo[i * 2 + 1] / 32767f) * safeBgmVol * duckEnvelope else 0f
            val sl = sfxL?.get(i) ?: 0f
            val sr = sfxR?.get(i) ?: 0f

            val mixL = tanh((v + rawSample + bgmL + sl).toDouble()).toFloat() * masterEnv
            val mixR = tanh((v + rawSample + bgmR + sr).toDouble()).toFloat() * masterEnv

            out[i * 2] = (mixL * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            out[i * 2 + 1] = (mixR * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
