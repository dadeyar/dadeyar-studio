package com.dadeyar.studio.engine

import com.dadeyar.studio.data.VoiceEffectPreset
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Pure JVM voice speed adjuster (pitch-preserving WSOLA) and audio effects processor
 * for cloned / dubbed / AI voices (no external FFmpeg or server needed).
 */
object VoiceEffectsProcessor {

    fun applySpeedAndEffect(
        inputWav: File,
        outWav: File,
        speed: Float = 1.0f,
        effect: VoiceEffectPreset = VoiceEffectPreset.NATURAL
    ): Result<Float> = runCatching {
        require(inputWav.exists() && inputWav.length() >= 44) { "فایل صوتی ورودی یافت نشد." }
        val wav = WavUtils.readWav(inputWav)
        var mono = WavUtils.toMono44100(wav)
        if (mono.isEmpty()) error("داده صوتی خالی است.")

        val safeSpeed = speed.coerceIn(0.75f, 1.50f)
        if (abs(safeSpeed - 1.0f) >= 0.02f) {
            val targetLen = (mono.size.toDouble() / safeSpeed.toDouble()).roundToInt().coerceAtLeast(4410)
            mono = TimeSyncAudioEngine.timeStretchWsola(mono, targetLen)
        }

        val effected = applyEffectSamples(mono, effect)
        val normalized = WavUtils.normalizeAndSoftLimit(effected, targetPeak = 0.90f)
        WavUtils.writeWav(outWav, normalized, sampleRate = 44100, channels = 1)
        normalized.size.toFloat() / 44100f
    }

    internal fun applyEffectSamples(mono: ShortArray, effect: VoiceEffectPreset): ShortArray {
        if (mono.isEmpty() || effect == VoiceEffectPreset.NATURAL) return mono.copyOf()
        val f = FloatArray(mono.size) { mono[it] / 32768f }
        when (effect) {
            VoiceEffectPreset.NATURAL -> Unit
            VoiceEffectPreset.STUDIO_CRISP -> {
                // High-pass ~95Hz rumble removal + gentle high-frequency brilliance lift + presence boost
                var lp = 0f
                var prev = 0f
                for (i in f.indices) {
                    val x = f[i]
                    lp += 0.013f * (x - lp) // low-frequency estimate
                    val hp = x - lp
                    val bright = hp - prev
                    prev = hp
                    val boosted = hp + 0.26f * bright
                    f[i] = tanh(boosted * 1.25f) * 0.88f
                }
            }
            VoiceEffectPreset.RADIO_WARM -> {
                // Warm low-mid body + gentle de-harshing + broadcast saturation
                var low = 0f
                var smooth = 0f
                for (i in f.indices) {
                    val x = f[i]
                    low += 0.045f * (x - low)
                    smooth += 0.35f * (x - smooth)
                    val warm = smooth * 0.85f + low * 0.38f
                    f[i] = tanh(warm * 1.45f) * 0.86f
                }
            }
            VoiceEffectPreset.SOFT_HALL_ECHO -> {
                // Dual-tap clean room reverb (95ms and 165ms @ 44.1kHz)
                val d1 = (44100 * 0.095f).toInt()
                val d2 = (44100 * 0.165f).toInt()
                val out = FloatArray(f.size)
                for (i in f.indices) {
                    var s = f[i] * 0.90f
                    if (i >= d1) s += f[i - d1] * 0.23f
                    if (i >= d2) s += f[i - d2] * 0.13f
                    out[i] = s
                }
                for (i in out.indices) f[i] = out[i]
            }
            VoiceEffectPreset.ENERGETIC_AD -> {
                // Bright commercial punch + presence + crisp transient curve
                var lp = 0f
                var prev = 0f
                for (i in f.indices) {
                    val x = f[i]
                    lp += 0.018f * (x - lp)
                    val hp = x - lp
                    val edge = hp - prev
                    prev = hp
                    val punch = hp * 1.15f + edge * 0.35f
                    f[i] = tanh(punch * 1.45f) * 0.90f
                }
            }
        }
        return ShortArray(f.size) { i ->
            (f[i] * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
