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
        loadLoopedRealAudioStereo(recipe.wavFilePath, frameCount)?.let { return it }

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

    private fun loadLoopedRealAudioStereo(wavPath: String, targetFrames: Int): ShortArray? {
        val clean = wavPath.trim()
        if (clean.isBlank()) return null
        val file = File(clean)
        if (!file.exists() || file.length() <= 44L) return null
        val wav = runCatching { WavUtils.readWav(file) }.getOrNull() ?: return null
        if (wav.samples.size < 4096) return null

        val out = ShortArray(targetFrames * 2)
        val startFade = min(SAMPLE_RATE / 2, targetFrames / 10)
        val endFade = min(SAMPLE_RATE, targetFrames / 8)

        if (wav.channels == 2 && wav.sampleRate == SAMPLE_RATE) {
            val srcFrames = wav.samples.size / 2
            if (srcFrames < 2048) return null
            val crossFade = min(SAMPLE_RATE / 5, srcFrames / 10)
            for (i in 0 until targetFrames) {
                val srcIdx = i % srcFrames
                var l = wav.samples[srcIdx * 2].toFloat()
                var r = wav.samples[srcIdx * 2 + 1].toFloat()
                if (i >= srcFrames && srcIdx < crossFade && crossFade > 0) {
                    val tailIdx = srcFrames - crossFade + srcIdx
                    val blend = srcIdx.toFloat() / crossFade.toFloat()
                    l = wav.samples[tailIdx * 2] * (1f - blend) + l * blend
                    r = wav.samples[tailIdx * 2 + 1] * (1f - blend) + r * blend
                }
                var env = 1f
                if (startFade > 0 && i < startFade) env = i.toFloat() / startFade.toFloat()
                if (endFade > 0 && i >= targetFrames - endFade) {
                    env *= (targetFrames - 1 - i).toFloat().coerceAtLeast(0f) / endFade.toFloat()
                }
                out[i * 2] = (l * env).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                out[i * 2 + 1] = (r * env).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return out
        }

        val mono = WavUtils.toMono44100(wav)
        if (mono.size < 2048) return null
        val crossFade = min(SAMPLE_RATE / 5, mono.size / 10)
        for (i in 0 until targetFrames) {
            val srcIdx = i % mono.size
            var s = mono[srcIdx].toFloat()
            if (i >= mono.size && srcIdx < crossFade && crossFade > 0) {
                val tailIdx = mono.size - crossFade + srcIdx
                val blend = srcIdx.toFloat() / crossFade.toFloat()
                s = mono[tailIdx] * (1f - blend) + s * blend
            }
            var env = 1f
            if (startFade > 0 && i < startFade) env = i.toFloat() / startFade.toFloat()
            if (endFade > 0 && i >= targetFrames - endFade) {
                env *= (targetFrames - 1 - i).toFloat().coerceAtLeast(0f) / endFade.toFloat()
            }
            val finalSample = (s * env).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            out[i * 2] = finalSample
            out[i * 2 + 1] = finalSample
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

/**
 * 18 distinct built-in instrumental music styles stored cleanly in the app's Creative Library repository
 * so every module (Motion Studio, Commercial Studio, Agent Studio) has rich musical variety out of the box.
 */
object BuiltInMusicCatalog {

    val CURATED_TRACKS: List<CustomMusicRecipe> = listOf(
        CustomMusicRecipe(
            id = "curated_bgm_01_pop_reels",
            titleFa = "ریلز پرانرژی مدرن",
            moodTagFa = "پاپ و وایرال",
            scaleName = "C Major",
            bpm = 118.0,
            chordFrequencies = listOf(listOf(261.63, 329.63, 392.00, 493.88), listOf(220.00, 261.63, 329.63, 392.00), listOf(174.61, 220.00, 261.63, 329.63), listOf(196.00, 246.94, 293.66, 392.00)),
            arpFrequencies = listOf(listOf(523.25, 659.25, 783.99, 659.25), listOf(440.00, 523.25, 659.25, 523.25), listOf(349.23, 440.00, 523.25, 440.00), listOf(392.00, 493.88, 587.33, 493.88)),
            drumEnergy = 0.28f, hatEnergy = 0.06f, padWarmth = 0.24f, bassPresence = 0.26f, arpDecaySpeed = 8.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_02_cyber_ai",
            titleFa = "تکنو هوش مصنوعی و آینده",
            moodTagFa = "الکترونیک AI",
            scaleName = "A Minor",
            bpm = 124.0,
            chordFrequencies = listOf(listOf(220.00, 261.63, 329.63, 440.00), listOf(196.00, 246.94, 293.66, 392.00), listOf(164.81, 196.00, 246.94, 329.63), listOf(174.61, 220.00, 261.63, 349.23)),
            arpFrequencies = listOf(listOf(440.00, 523.25, 659.25, 880.00), listOf(392.00, 587.33, 783.99, 587.33), listOf(329.63, 493.88, 659.25, 493.88), listOf(349.23, 523.25, 698.46, 523.25)),
            drumEnergy = 0.30f, hatEnergy = 0.08f, padWarmth = 0.20f, bassPresence = 0.30f, arpDecaySpeed = 10.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_03_luxury_gold",
            titleFa = "مینیمال لوکس و جواهرات",
            moodTagFa = "شیک و اشرافی",
            scaleName = "F Major",
            bpm = 82.0,
            chordFrequencies = listOf(listOf(174.61, 220.00, 261.63, 329.63), listOf(196.00, 246.94, 293.66, 392.00), listOf(164.81, 196.00, 246.94, 293.66), listOf(220.00, 261.63, 329.63, 440.00)),
            arpFrequencies = listOf(listOf(349.23, 440.00, 523.25, 659.25), listOf(392.00, 493.88, 587.33, 493.88), listOf(329.63, 392.00, 493.88, 392.00), listOf(440.00, 523.25, 659.25, 523.25)),
            drumEnergy = 0.09f, hatEnergy = 0.02f, padWarmth = 0.36f, bassPresence = 0.18f, arpDecaySpeed = 4.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_04_persian_trad",
            titleFa = "سنتی ایرانی و سنتور مدرن",
            moodTagFa = "اصیل ایرانی",
            scaleName = "Persian Esfahan",
            bpm = 96.0,
            chordFrequencies = listOf(listOf(220.00, 233.08, 277.18, 329.63), listOf(196.00, 233.08, 293.66, 392.00), listOf(174.61, 220.00, 261.63, 349.23), listOf(164.81, 207.65, 246.94, 329.63)),
            arpFrequencies = listOf(listOf(440.00, 466.16, 554.37, 659.25), listOf(392.00, 466.16, 587.33, 466.16), listOf(349.23, 440.00, 523.25, 440.00), listOf(329.63, 415.30, 493.88, 440.00)),
            drumEnergy = 0.22f, hatEnergy = 0.04f, padWarmth = 0.28f, bassPresence = 0.20f, arpDecaySpeed = 9.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_05_corporate_trust",
            titleFa = "شرکتی، بانکی و اعتمادساز",
            moodTagFa = "حرفه‌ای و رسمی",
            scaleName = "G Major",
            bpm = 104.0,
            chordFrequencies = listOf(listOf(196.00, 246.94, 293.66, 369.99), listOf(164.81, 196.00, 246.94, 329.63), listOf(220.00, 261.63, 329.63, 392.00), listOf(146.83, 220.00, 293.66, 369.99)),
            arpFrequencies = listOf(listOf(392.00, 493.88, 587.33, 739.99), listOf(329.63, 392.00, 493.88, 659.25), listOf(440.00, 523.25, 659.25, 523.25), listOf(293.66, 440.00, 587.33, 440.00)),
            drumEnergy = 0.18f, hatEnergy = 0.05f, padWarmth = 0.30f, bassPresence = 0.22f, arpDecaySpeed = 7.2
        ),
        CustomMusicRecipe(
            id = "curated_bgm_06_study_lofi",
            titleFa = "آموزشی آرام و لوفای (Lo-Fi)",
            moodTagFa = "تمرکز و آموزش",
            scaleName = "D Minor 9",
            bpm = 78.0,
            chordFrequencies = listOf(listOf(146.83, 174.61, 220.00, 261.63), listOf(130.81, 164.81, 196.00, 246.94), listOf(116.54, 146.83, 174.61, 220.00), listOf(130.81, 164.81, 220.00, 261.63)),
            arpFrequencies = listOf(listOf(293.66, 349.23, 440.00, 523.25), listOf(261.63, 329.63, 392.00, 329.63), listOf(233.08, 293.66, 349.23, 293.66), listOf(261.63, 329.63, 440.00, 392.00)),
            drumEnergy = 0.13f, hatEnergy = 0.03f, padWarmth = 0.38f, bassPresence = 0.19f, arpDecaySpeed = 5.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_07_epic_cinematic",
            titleFa = "حماسی و سینمایی انگیزشی",
            moodTagFa = "پرقدرت و تریلر",
            scaleName = "D Minor",
            bpm = 110.0,
            chordFrequencies = listOf(listOf(146.83, 220.00, 293.66, 349.23), listOf(116.54, 174.61, 233.08, 293.66), listOf(130.81, 196.00, 261.63, 329.63), listOf(146.83, 220.00, 277.18, 349.23)),
            arpFrequencies = listOf(listOf(293.66, 440.00, 587.33, 698.46), listOf(233.08, 349.23, 466.16, 587.33), listOf(261.63, 392.00, 523.25, 659.25), listOf(293.66, 440.00, 554.37, 698.46)),
            drumEnergy = 0.34f, hatEnergy = 0.04f, padWarmth = 0.32f, bassPresence = 0.34f, arpDecaySpeed = 6.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_08_flash_sale",
            titleFa = "فروش ویژه و تخفیف سریع",
            moodTagFa = "هیجانی و فروشگاهی",
            scaleName = "E Minor",
            bpm = 128.0,
            chordFrequencies = listOf(listOf(164.81, 196.00, 246.94, 329.63), listOf(130.81, 164.81, 196.00, 261.63), listOf(146.83, 185.00, 220.00, 293.66), listOf(123.47, 164.81, 196.00, 246.94)),
            arpFrequencies = listOf(listOf(659.25, 783.99, 987.77, 783.99), listOf(523.25, 659.25, 783.99, 659.25), listOf(587.33, 739.99, 880.00, 739.99), listOf(493.88, 659.25, 783.99, 659.25)),
            drumEnergy = 0.36f, hatEnergy = 0.11f, padWarmth = 0.18f, bassPresence = 0.32f, arpDecaySpeed = 11.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_09_cafe_acoustic",
            titleFa = "کافه، رستوران و آشپزی",
            moodTagFa = "صمیمی و آکوستیک",
            scaleName = "Bb Major",
            bpm = 92.0,
            chordFrequencies = listOf(listOf(233.08, 293.66, 349.23, 440.00), listOf(196.00, 233.08, 293.66, 349.23), listOf(155.56, 196.00, 233.08, 293.66), listOf(174.61, 220.00, 261.63, 349.23)),
            arpFrequencies = listOf(listOf(466.16, 587.33, 698.46, 587.33), listOf(392.00, 466.16, 587.33, 466.16), listOf(311.13, 392.00, 466.16, 392.00), listOf(349.23, 440.00, 523.25, 440.00)),
            drumEnergy = 0.14f, hatEnergy = 0.05f, padWarmth = 0.34f, bassPresence = 0.18f, arpDecaySpeed = 6.2
        ),
        CustomMusicRecipe(
            id = "curated_bgm_10_wellness_clinic",
            titleFa = "پزشکی، کلینیک و آرامش",
            moodTagFa = "سبک و سلامت",
            scaleName = "C Lydian",
            bpm = 72.0,
            chordFrequencies = listOf(listOf(261.63, 329.63, 392.00, 493.88), listOf(293.66, 369.99, 440.00, 523.25), listOf(220.00, 261.63, 329.63, 392.00), listOf(174.61, 220.00, 261.63, 369.99)),
            arpFrequencies = listOf(listOf(523.25, 659.25, 783.99, 987.77), listOf(587.33, 739.99, 880.00, 739.99), listOf(440.00, 523.25, 659.25, 523.25), listOf(349.23, 440.00, 523.25, 739.99)),
            drumEnergy = 0.05f, hatEnergy = 0.01f, padWarmth = 0.42f, bassPresence = 0.14f, arpDecaySpeed = 3.8
        ),
        CustomMusicRecipe(
            id = "curated_bgm_11_auto_power",
            titleFa = "خودرو و قدرت صنعتی",
            moodTagFa = "ضربی و کوبنده",
            scaleName = "C Minor",
            bpm = 114.0,
            chordFrequencies = listOf(listOf(130.81, 155.56, 196.00, 261.63), listOf(103.83, 130.81, 155.56, 207.65), listOf(116.54, 146.83, 174.61, 233.08), listOf(98.00, 123.47, 146.83, 196.00)),
            arpFrequencies = listOf(listOf(261.63, 311.13, 392.00, 523.25), listOf(207.65, 261.63, 311.13, 415.30), listOf(233.08, 293.66, 349.23, 466.16), listOf(196.00, 246.94, 293.66, 392.00)),
            drumEnergy = 0.38f, hatEnergy = 0.09f, padWarmth = 0.16f, bassPresence = 0.38f, arpDecaySpeed = 11.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_12_podcast_jazz",
            titleFa = "پادکست، مصاحبه و گفتگو",
            moodTagFa = "جز ملایم",
            scaleName = "Eb Major 7",
            bpm = 88.0,
            chordFrequencies = listOf(listOf(155.56, 196.00, 233.08, 293.66), listOf(174.61, 207.65, 261.63, 311.13), listOf(116.54, 146.83, 174.61, 207.65), listOf(155.56, 196.00, 233.08, 261.63)),
            arpFrequencies = listOf(listOf(311.13, 392.00, 466.16, 587.33), listOf(349.23, 415.30, 523.25, 415.30), listOf(233.08, 293.66, 349.23, 415.30), listOf(311.13, 392.00, 466.16, 392.00)),
            drumEnergy = 0.12f, hatEnergy = 0.06f, padWarmth = 0.32f, bassPresence = 0.24f, arpDecaySpeed = 6.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_13_fashion_house",
            titleFa = "مد، پوشاک و زیبایی",
            moodTagFa = "دیپ هاوس شیک",
            scaleName = "B Minor",
            bpm = 120.0,
            chordFrequencies = listOf(listOf(246.94, 293.66, 369.99, 440.00), listOf(220.00, 261.63, 329.63, 392.00), listOf(196.00, 246.94, 293.66, 369.99), listOf(185.00, 220.00, 277.18, 369.99)),
            arpFrequencies = listOf(listOf(493.88, 587.33, 739.99, 587.33), listOf(440.00, 523.25, 659.25, 523.25), listOf(392.00, 493.88, 587.33, 493.88), listOf(369.99, 440.00, 554.37, 440.00)),
            drumEnergy = 0.32f, hatEnergy = 0.10f, padWarmth = 0.26f, bassPresence = 0.34f, arpDecaySpeed = 9.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_14_real_estate",
            titleFa = "مسکن، دکوراسیون و معماری",
            moodTagFa = "مدرن و باوقار",
            scaleName = "A Major",
            bpm = 86.0,
            chordFrequencies = listOf(listOf(220.00, 277.18, 329.63, 415.30), listOf(185.00, 220.00, 277.18, 329.63), listOf(146.83, 185.00, 220.00, 277.18), listOf(164.81, 207.65, 246.94, 329.63)),
            arpFrequencies = listOf(listOf(440.00, 554.37, 659.25, 830.61), listOf(369.99, 440.00, 554.37, 440.00), listOf(293.66, 369.99, 440.00, 369.99), listOf(329.63, 415.30, 493.88, 415.30)),
            drumEnergy = 0.15f, hatEnergy = 0.04f, padWarmth = 0.35f, bassPresence = 0.20f, arpDecaySpeed = 5.5
        ),
        CustomMusicRecipe(
            id = "curated_bgm_15_synthwave",
            titleFa = "سخت‌افزار، گیم و رترو",
            moodTagFa = "سینث‌ویو ۸۰s",
            scaleName = "F# Minor",
            bpm = 122.0,
            chordFrequencies = listOf(listOf(185.00, 220.00, 277.18, 369.99), listOf(146.83, 185.00, 220.00, 293.66), listOf(164.81, 207.65, 246.94, 329.63), listOf(138.59, 164.81, 207.65, 277.18)),
            arpFrequencies = listOf(listOf(369.99, 440.00, 554.37, 739.99), listOf(293.66, 369.99, 440.00, 587.33), listOf(329.63, 415.30, 493.88, 659.25), listOf(277.18, 329.63, 415.30, 554.37)),
            drumEnergy = 0.31f, hatEnergy = 0.08f, padWarmth = 0.24f, bassPresence = 0.33f, arpDecaySpeed = 10.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_16_workout_trap",
            titleFa = "ورزش، فیتنس و انرژی بالا",
            moodTagFa = "تند و ورزشی",
            scaleName = "G Minor",
            bpm = 130.0,
            chordFrequencies = listOf(listOf(196.00, 233.08, 293.66, 392.00), listOf(155.56, 196.00, 233.08, 311.13), listOf(174.61, 220.00, 261.63, 349.23), listOf(146.83, 185.00, 220.00, 293.66)),
            arpFrequencies = listOf(listOf(392.00, 466.16, 587.33, 783.99), listOf(311.13, 392.00, 466.16, 622.25), listOf(349.23, 440.00, 523.25, 698.46), listOf(293.66, 369.99, 440.00, 587.33)),
            drumEnergy = 0.39f, hatEnergy = 0.12f, padWarmth = 0.15f, bassPresence = 0.36f, arpDecaySpeed = 12.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_17_accounting_focus",
            titleFa = "حسابداری، برنامه‌نویسی و تمرکز",
            moodTagFa = "تک مینیمال",
            scaleName = "E Dorian",
            bpm = 100.0,
            chordFrequencies = listOf(listOf(164.81, 196.00, 246.94, 293.66), listOf(185.00, 220.00, 277.18, 329.63), listOf(146.83, 196.00, 246.94, 293.66), listOf(164.81, 220.00, 246.94, 329.63)),
            arpFrequencies = listOf(listOf(329.63, 392.00, 493.88, 587.33), listOf(369.99, 440.00, 554.37, 440.00), listOf(293.66, 392.00, 493.88, 392.00), listOf(329.63, 440.00, 493.88, 440.00)),
            drumEnergy = 0.16f, hatEnergy = 0.05f, padWarmth = 0.28f, bassPresence = 0.22f, arpDecaySpeed = 8.0
        ),
        CustomMusicRecipe(
            id = "curated_bgm_18_travel_adventure",
            titleFa = "سفر، گردشگری و رویداد",
            moodTagFa = "روشن و الهام‌بخش",
            scaleName = "D Major",
            bpm = 108.0,
            chordFrequencies = listOf(listOf(146.83, 185.00, 220.00, 293.66), listOf(220.00, 277.18, 329.63, 440.00), listOf(246.94, 293.66, 369.99, 493.88), listOf(196.00, 246.94, 293.66, 392.00)),
            arpFrequencies = listOf(listOf(587.33, 739.99, 880.00, 739.99), listOf(440.00, 554.37, 659.25, 554.37), listOf(493.88, 587.33, 739.99, 587.33), listOf(392.00, 493.88, 587.33, 493.88)),
            drumEnergy = 0.24f, hatEnergy = 0.06f, padWarmth = 0.30f, bassPresence = 0.25f, arpDecaySpeed = 7.8
        )
    )
}
