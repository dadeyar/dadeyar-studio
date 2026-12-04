package com.dadeyar.studio.engine

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

object WavUtils {

    data class WavData(
        val sampleRate: Int,
        val channels: Int,
        val samples: ShortArray
    )

    fun writeWav(file: File, samples: ShortArray, sampleRate: Int = 44100, channels: Int = 1) {
        file.parentFile?.mkdirs()
        val dataSize = samples.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(36 + dataSize)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * channels * 2)
        buffer.putShort((channels * 2).toShort())
        buffer.putShort(16)
        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(dataSize)
        for (s in samples) {
            buffer.putShort(s)
        }
        file.writeBytes(buffer.array())
    }

    fun wrapPcmToWav(pcmBytes: ByteArray, outFile: File, sampleRate: Int = 24000, channels: Int = 1) {
        val count = pcmBytes.size / 2
        val shorts = ShortArray(count)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        writeWav(outFile, shorts, sampleRate = sampleRate, channels = channels)
    }

    fun readWav(file: File): WavData {
        val bytes = file.readBytes()
        require(bytes.size >= 44) { "Invalid WAV file: too small (${bytes.size} bytes)" }
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        require(riff == "RIFF" && wave == "WAVE") { "Not a valid RIFF/WAVE file" }

        var pos = 12
        var sampleRate = 44100
        var channels = 1
        var bitsPerSample = 16
        val pcmOut = ByteArrayOutputStream()

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4)
            val dataStart = pos + 8
            val safeSize = min(chunkSize.coerceAtLeast(0), bytes.size - dataStart)
            if (chunkId == "fmt " && safeSize >= 16) {
                channels = bb.getShort(dataStart + 2).toInt() and 0xFFFF
                sampleRate = bb.getInt(dataStart + 4)
                bitsPerSample = bb.getShort(dataStart + 14).toInt() and 0xFFFF
            } else if (chunkId == "data" && safeSize > 0) {
                pcmOut.write(bytes, dataStart, safeSize)
            }
            pos = dataStart + chunkSize + (chunkSize and 1)
            if (chunkSize <= 0) break
        }

        val pcmBytes = pcmOut.toByteArray()
        require(bitsPerSample == 16) { "Only 16-bit PCM WAV supported, got $bitsPerSample" }
        val shorts = ShortArray(pcmBytes.size / 2)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        return WavData(sampleRate = sampleRate, channels = channels.coerceAtLeast(1), samples = shorts)
    }

    fun getWavDurationSec(file: File): Float {
        if (!file.exists() || file.length() < 44) return 0f
        return try {
            val wav = readWav(file)
            val frameCount = wav.samples.size.toFloat() / wav.channels
            frameCount / wav.sampleRate.toFloat()
        } catch (_: Exception) {
            0f
        }
    }

    fun toMono44100(wav: WavData): ShortArray {
        val monoSrc: ShortArray = if (wav.channels == 1) {
            wav.samples
        } else {
            val frames = wav.samples.size / wav.channels
            ShortArray(frames) { i ->
                var sum = 0
                for (c in 0 until wav.channels) {
                    sum += wav.samples[i * wav.channels + c].toInt()
                }
                (sum / wav.channels).toShort()
            }
        }
        if (wav.sampleRate == 44100 || monoSrc.isEmpty()) return monoSrc

        val targetLen = max(1, (monoSrc.size.toLong() * 44100L / wav.sampleRate.toLong()).toInt())
        val ratio = (monoSrc.size - 1).toDouble() / max(1, targetLen - 1).toDouble()
        return ShortArray(targetLen) { i ->
            val srcPos = i * ratio
            val idx = srcPos.toInt().coerceIn(0, monoSrc.size - 1)
            val next = (idx + 1).coerceIn(0, monoSrc.size - 1)
            val frac = srcPos - idx
            val sample = monoSrc[idx] * (1.0 - frac) + monoSrc[next] * frac
            sample.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun normalizeAndSoftLimit(samples: ShortArray, targetPeak: Float = 0.88f): ShortArray {
        if (samples.isEmpty()) return samples
        var maxAbs = 0
        for (s in samples) {
            val a = abs(s.toInt())
            if (a > maxAbs) maxAbs = a
        }
        if (maxAbs < 200) return samples
        val gain = ((targetPeak * 32767f) / maxAbs.toFloat()).coerceIn(0.5f, 3.0f)
        return ShortArray(samples.size) { i ->
            val norm = (samples[i].toFloat() * gain) / 32767f
            val limited = tanh(norm * 1.15).toFloat() / 1.15f * 1.05f
            (limited * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
