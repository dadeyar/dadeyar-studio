package com.dadeyar.studio.engine

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

object WavUtils {

    data class WavHeaderInfo(
        val sampleRate: Int,
        val channels: Int,
        val bitsPerSample: Int,
        val dataOffset: Long,
        val dataSize: Long
    )

    data class WavData(
        val sampleRate: Int,
        val channels: Int,
        val samples: ShortArray
    )

    data class WavAudioStats(
        val durationSec: Float,
        val peakAbs: Int,
        val rms: Double,
        val activeRatio: Double,
        val isAudible: Boolean
    )

    fun containsPersianOrArabic(text: String): Boolean =
        Regex("[\\u0600-\\u06FF]").containsMatchIn(text)

    fun isLikelyJsonOrTextError(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return true
        val sampleLen = min(bytes.size, 64)
        val preview = String(bytes, 0, sampleLen, Charsets.UTF_8).trimStart().lowercase()
        return preview.startsWith("{") ||
            preview.startsWith("[") ||
            preview.startsWith("<!doctype") ||
            preview.startsWith("<html") ||
            preview.startsWith("error:")
    }

    fun detectAudioExtension(bytes: ByteArray, contentType: String = ""): String {
        val ct = contentType.lowercase()
        if (bytes.size >= 12 &&
            String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE"
        ) {
            return "wav"
        }
        if (bytes.size >= 3 && String(bytes, 0, 3, Charsets.US_ASCII) == "ID3") return "mp3"
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && (bytes[1].toInt() and 0xE0) == 0xE0) return "mp3"
        if (bytes.size >= 4 && String(bytes, 0, 4, Charsets.US_ASCII) == "OggS") return "ogg"
        if (bytes.size >= 4 && String(bytes, 0, 4, Charsets.US_ASCII) == "fLaC") return "flac"
        if (bytes.size >= 12 && String(bytes, 4, 4, Charsets.US_ASCII) == "ftyp") return "m4a"
        return when {
            ct.contains("mpeg") || ct.contains("mp3") -> "mp3"
            ct.contains("wav") -> "wav"
            ct.contains("ogg") -> "ogg"
            ct.contains("flac") -> "flac"
            ct.contains("mp4") || ct.contains("aac") || ct.contains("m4a") -> "m4a"
            else -> "tmp"
        }
    }

    fun analyzeWavAudio(file: File): WavAudioStats? {
        val hdr = readWavHeader(file) ?: return null
        if (hdr.bitsPerSample != 16 || hdr.dataSize <= 0L) return null
        val frameBytes = hdr.channels.coerceAtLeast(1) * 2
        val totalSamples = hdr.dataSize / 2L
        if (totalSamples <= 0L) return null
        val durationSec = (hdr.dataSize.toDouble() / (frameBytes.toDouble() * hdr.sampleRate.toDouble())).toFloat()

        return runCatching {
            var peakAbs = 0
            var sumSq = 0.0
            var activeCount = 0L
            var readSampleCount = 0L
            val chunk = ByteArray(32 * 1024)
            val bb = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)

            RandomAccessFile(file, "r").use { raf ->
                raf.seek(hdr.dataOffset)
                var remaining = hdr.dataSize
                while (remaining >= 2L) {
                    val toRead = min(chunk.size.toLong(), remaining).toInt() and 0x7FFFFFFE
                    if (toRead <= 0) break
                    val n = raf.read(chunk, 0, toRead)
                    if (n <= 1) break
                    val even = n and 0x7FFFFFFE
                    for (i in 0 until even step 2) {
                        val s = bb.getShort(i).toInt()
                        val a = abs(s)
                        if (a > peakAbs) peakAbs = a
                        sumSq += s.toDouble() * s.toDouble()
                        if (a > 200) activeCount++
                        readSampleCount++
                    }
                    remaining -= n.toLong()
                }
            }

            if (readSampleCount <= 0L) return null
            val rms = kotlin.math.sqrt(sumSq / readSampleCount.toDouble())
            val activeRatio = activeCount.toDouble() / readSampleCount.toDouble()
            val isAudible = durationSec >= 0.35f && peakAbs >= 350 && rms >= 35.0
            WavAudioStats(
                durationSec = durationSec,
                peakAbs = peakAbs,
                rms = rms,
                activeRatio = activeRatio,
                isAudible = isAudible
            )
        }.getOrNull()
    }

    fun buildWavHeaderBytes(dataSize: Long, sampleRate: Int = 44100, channels: Int = 1): ByteArray {
        val clampedSize = dataSize.coerceAtLeast(0L).coerceAtMost(0xFFFFFFFEL - 36L).toInt()
        val buf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buf.put('R'.code.toByte())
        buf.put('I'.code.toByte())
        buf.put('F'.code.toByte())
        buf.put('F'.code.toByte())
        buf.putInt(36 + clampedSize)
        buf.put('W'.code.toByte())
        buf.put('A'.code.toByte())
        buf.put('V'.code.toByte())
        buf.put('E'.code.toByte())
        buf.put('f'.code.toByte())
        buf.put('m'.code.toByte())
        buf.put('t'.code.toByte())
        buf.put(' '.code.toByte())
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * channels * 2)
        buf.putShort((channels * 2).toShort())
        buf.putShort(16)
        buf.put('d'.code.toByte())
        buf.put('a'.code.toByte())
        buf.put('t'.code.toByte())
        buf.put('a'.code.toByte())
        buf.putInt(clampedSize)
        return buf.array()
    }

    fun readDurationSec(file: File): Float {
        val hdr = readWavHeader(file) ?: return 0f
        if (hdr.dataSize <= 0L || hdr.sampleRate <= 0 || hdr.channels <= 0) return 0f
        val bytesPerSample = (hdr.bitsPerSample / 8).coerceAtLeast(1)
        val frameBytes = hdr.channels.toDouble() * bytesPerSample.toDouble()
        return (hdr.dataSize.toDouble() / (frameBytes * hdr.sampleRate.toDouble())).toFloat().coerceAtLeast(0f)
    }

    /**
     * Reads only RIFF/WAVE chunk headers in O(1) memory.
     * Immediately returns null on MP4/MP3/M4A files after inspecting the first 12 bytes.
     */
    fun readWavHeader(file: File): WavHeaderInfo? {
        if (!file.exists() || file.length() < 44L) return null
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                val intro = ByteArray(12)
                raf.readFully(intro)
                if (String(intro, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                    String(intro, 8, 4, Charsets.US_ASCII) != "WAVE"
                ) {
                    return null
                }
                var pos = 12L
                var sampleRate = 44100
                var channels = 1
                var bitsPerSample = 16
                var dataOffset = -1L
                var dataSize = 0L
                val chunkHdr = ByteArray(8)
                val fmtBuf = ByteArray(16)

                while (pos + 8L <= len) {
                    raf.seek(pos)
                    raf.readFully(chunkHdr)
                    val hdrBb = ByteBuffer.wrap(chunkHdr).order(ByteOrder.LITTLE_ENDIAN)
                    val chunkId = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                    val rawSize = hdrBb.getInt(4).toLong() and 0xFFFFFFFFL
                    val dataStart = pos + 8L
                    val safeSize = min(rawSize, (len - dataStart).coerceAtLeast(0L))

                    if (chunkId == "fmt " && safeSize >= 16L) {
                        raf.seek(dataStart)
                        raf.readFully(fmtBuf)
                        val fmtBb = ByteBuffer.wrap(fmtBuf).order(ByteOrder.LITTLE_ENDIAN)
                        channels = fmtBb.getShort(2).toInt() and 0xFFFF
                        sampleRate = fmtBb.getInt(4)
                        bitsPerSample = fmtBb.getShort(14).toInt() and 0xFFFF
                    } else if (chunkId == "data" && safeSize > 0L) {
                        dataOffset = dataStart
                        dataSize = safeSize
                        break
                    }
                    if (rawSize <= 0L) break
                    pos = dataStart + rawSize + (rawSize and 1L)
                }

                if (dataOffset < 0L || sampleRate <= 0 || channels <= 0) null
                else WavHeaderInfo(
                    sampleRate = sampleRate,
                    channels = channels,
                    bitsPerSample = bitsPerSample,
                    dataOffset = dataOffset,
                    dataSize = dataSize
                )
            }
        }.getOrNull()
    }

    fun writeWav(file: File, samples: ShortArray, sampleRate: Int = 44100, channels: Int = 1) {
        file.parentFile?.mkdirs()
        val dataSize = samples.size.toLong() * 2L
        BufferedOutputStream(FileOutputStream(file), 32 * 1024).use { bos ->
            bos.write(buildWavHeaderBytes(dataSize, sampleRate, channels))
            val chunkSamples = 8192
            val byteBuf = ByteArray(chunkSamples * 2)
            val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)
            var idx = 0
            while (idx < samples.size) {
                val count = min(chunkSamples, samples.size - idx)
                bb.clear()
                for (j in 0 until count) {
                    bb.putShort(samples[idx + j])
                }
                bos.write(byteBuf, 0, count * 2)
                idx += count
            }
        }
    }

    fun wrapPcmToWav(pcmBytes: ByteArray, outFile: File, sampleRate: Int = 24000, channels: Int = 1) {
        val count = pcmBytes.size / 2
        val shorts = ShortArray(count)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        writeWav(outFile, shorts, sampleRate = sampleRate, channels = channels)
    }

    fun readWav(file: File): WavData {
        require(file.exists() && file.length() >= 44L) { "Invalid WAV file: too small (${file.length()} bytes)" }
        val hdr = readWavHeader(file) ?: throw IllegalArgumentException("Not a valid RIFF/WAVE file")
        require(hdr.bitsPerSample == 16) { "Only 16-bit PCM WAV supported, got ${hdr.bitsPerSample}" }
        val totalShorts = (hdr.dataSize / 2L).toInt()
        val shorts = ShortArray(totalShorts)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(hdr.dataOffset)
            val chunkBytes = ByteArray(64 * 1024)
            val chunkBb = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)
            var outIdx = 0
            var remaining = (totalShorts.toLong() * 2L)
            while (remaining > 0L) {
                val toRead = min(chunkBytes.size.toLong(), remaining).toInt() and 0x7FFFFFFE
                if (toRead <= 0) break
                val read = raf.read(chunkBytes, 0, toRead)
                if (read <= 1) break
                val validBytes = read and 0x7FFFFFFE
                chunkBb.clear()
                for (i in 0 until validBytes / 2) {
                    if (outIdx < shorts.size) {
                        shorts[outIdx++] = chunkBb.getShort(i * 2)
                    }
                }
                remaining -= read.toLong()
            }
        }
        return WavData(sampleRate = hdr.sampleRate, channels = hdr.channels.coerceAtLeast(1), samples = shorts)
    }

    fun getWavDurationSec(file: File): Float {
        val hdr = readWavHeader(file) ?: return 0f
        if (hdr.bitsPerSample != 16) return 0f
        val frameCount = hdr.dataSize.toDouble() / (hdr.channels.coerceAtLeast(1) * 2.0)
        return (frameCount / hdr.sampleRate.toDouble()).toFloat()
    }

    /**
     * Streams a temporary raw LE-PCM16 mono file into [outWavFile], applying soft-limiting
     * normalization with ~32KB memory regardless of recording length.
     */
    fun normalizeStreamingPcmFileToWav(
        rawPcmFile: File,
        sampleCount: Long,
        maxAbs: Int,
        outWavFile: File,
        sampleRate: Int = 44100,
        targetPeak: Float = 0.88f
    ) {
        outWavFile.parentFile?.mkdirs()
        val outDataBytes = sampleCount * 2L
        val applyLimit = maxAbs >= 200
        val gain = if (applyLimit) ((targetPeak * 32767f) / maxAbs.toFloat()).coerceIn(0.5f, 3.0f) else 1f
        val buf = ByteArray(32 * 1024)
        val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)

        BufferedInputStream(FileInputStream(rawPcmFile), 32 * 1024).use { bis ->
            BufferedOutputStream(FileOutputStream(outWavFile), 32 * 1024).use { bos ->
                bos.write(buildWavHeaderBytes(outDataBytes, sampleRate = sampleRate, channels = 1))
                var remaining = outDataBytes
                while (remaining > 0L) {
                    val toRead = min(buf.size.toLong(), remaining).toInt()
                    val n = bis.read(buf, 0, toRead)
                    if (n <= 0) break
                    val even = n and 0x7FFFFFFE
                    if (even > 0) {
                        if (applyLimit) {
                            for (i in 0 until even step 2) {
                                val s = bb.getShort(i)
                                val norm = (s.toFloat() * gain) / 32767f
                                val limited = tanh(norm * 1.15).toFloat() / 1.15f * 1.05f
                                val clamped = (limited * 32767f).roundToInt()
                                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                bb.putShort(i, clamped)
                            }
                        }
                        bos.write(buf, 0, even)
                    }
                    remaining -= n.toLong()
                }
            }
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

    /**
     * Streams and concatenates 16-bit mono WAV files with a smooth linear crossfade at chunk
     * boundaries using O(1) RAM (only holds the overlap tail of each chunk).
     */
    fun concatWavFilesWithCrossfade(
        wavFiles: List<File>,
        outWavFile: File,
        crossfadeSec: Float = 0.20f
    ): Float {
        val valid = wavFiles.filter { it.exists() && readWavHeader(it) != null }
        if (valid.isEmpty()) return 0f
        if (valid.size == 1) {
            outWavFile.parentFile?.mkdirs()
            valid.first().copyTo(outWavFile, overwrite = true)
            return getWavDurationSec(outWavFile)
        }

        val firstHdr = readWavHeader(valid.first()) ?: return 0f
        val sampleRate = firstHdr.sampleRate.coerceAtLeast(8000)
        val crossfadeFrames = (sampleRate * crossfadeSec.coerceIn(0f, 1.0f)).toInt()
        outWavFile.parentFile?.mkdirs()

        val rawTmp = File(outWavFile.parentFile, "concat_tmp_${System.currentTimeMillis()}.pcm")
        var totalWrittenFrames = 0L
        var prevTail: ShortArray? = null
        val ioBuf = ByteArray(16 * 1024)
        val outBuf = ByteArray(16 * 1024)

        try {
            BufferedOutputStream(FileOutputStream(rawTmp), 32 * 1024).use { bos ->
                for ((idx, file) in valid.withIndex()) {
                    val hdr = readWavHeader(file) ?: continue
                    val channels = hdr.channels.coerceAtLeast(1)
                    val totalFrames = (hdr.dataSize / (2L * channels)).toInt()
                    if (totalFrames <= 0) continue

                    val overlapIn = if (prevTail != null && totalFrames > prevTail.size * 2) prevTail.size else 0
                    if (prevTail != null && overlapIn == 0) {
                        val tb = ByteBuffer.allocate(prevTail.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                        for (s in prevTail) tb.putShort(s)
                        bos.write(tb.array())
                        totalWrittenFrames += prevTail.size
                    }
                    val nextTailLen = if (idx < valid.lastIndex && totalFrames > crossfadeFrames * 2) crossfadeFrames else 0
                    val nextTail = if (nextTailLen > 0) ShortArray(nextTailLen) else null

                    BufferedInputStream(FileInputStream(file), 32 * 1024).use { bis ->
                        var skipped = 0L
                        while (skipped < hdr.dataOffset) {
                            val s = bis.skip(hdr.dataOffset - skipped)
                            if (s <= 0) break
                            skipped += s
                        }

                        var frameIdx = 0
                        var remainderBytes = 0
                        val readBuf = ByteArray(ioBuf.size + 64)
                        while (frameIdx < totalFrames) {
                            val bytesToRead = min((readBuf.size - remainderBytes).toLong(), (totalFrames - frameIdx).toLong() * 2L * channels).toInt()
                            val n = bis.read(readBuf, remainderBytes, bytesToRead)
                            if (n <= 0) break
                            val totalBytes = remainderBytes + n
                            val frameBytes = 2 * channels
                            val usableFrames = totalBytes / frameBytes
                            val usedBytes = usableFrames * frameBytes

                            val bbIn = ByteBuffer.wrap(readBuf, 0, usedBytes).order(ByteOrder.LITTLE_ENDIAN)
                            var outPos = 0

                            for (f in 0 until usableFrames) {
                                val monoSample: Int = if (channels == 1) {
                                    bbIn.getShort(f * 2).toInt()
                                } else {
                                    var sum = 0
                                    for (c in 0 until channels) {
                                        sum += bbIn.getShort(f * frameBytes + c * 2).toInt()
                                    }
                                    sum / channels
                                }
                                val gIdx = frameIdx + f
                                val prevTailRef = prevTail
                                val finalSample: Short = if (overlapIn > 0 && prevTailRef != null && gIdx < overlapIn) {
                                    val t = (gIdx + 0.5f) / overlapIn.toFloat()
                                    (prevTailRef[gIdx].toFloat() * (1f - t) + monoSample.toFloat() * t)
                                        .roundToInt()
                                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                        .toShort()
                                } else {
                                    monoSample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                }

                                val tailStart = totalFrames - nextTailLen
                                if (nextTail != null && gIdx >= tailStart) {
                                    nextTail[gIdx - tailStart] = finalSample
                                } else {
                                    if (outPos + 2 > outBuf.size) {
                                        bos.write(outBuf, 0, outPos)
                                        outPos = 0
                                    }
                                    outBuf[outPos++] = (finalSample.toInt() and 0xFF).toByte()
                                    outBuf[outPos++] = ((finalSample.toInt() ushr 8) and 0xFF).toByte()
                                    totalWrittenFrames++
                                }
                            }
                            if (outPos > 0) bos.write(outBuf, 0, outPos)
                            frameIdx += usableFrames
                            remainderBytes = totalBytes - usedBytes
                            if (remainderBytes > 0) {
                                System.arraycopy(readBuf, usedBytes, readBuf, 0, remainderBytes)
                            }
                        }
                    }
                    prevTail = nextTail
                }
                // Flush final remaining tail if last file didn't write it
                prevTail?.let { tail ->
                    val b = ByteBuffer.allocate(tail.size * 2).order(ByteOrder.LITTLE_ENDIAN)
                    for (s in tail) b.putShort(s)
                    bos.write(b.array())
                    totalWrittenFrames += tail.size
                }
            }

            val dataBytes = totalWrittenFrames * 2L
            BufferedOutputStream(FileOutputStream(outWavFile), 32 * 1024).use { bos ->
                bos.write(buildWavHeaderBytes(dataBytes, sampleRate = sampleRate, channels = 1))
                BufferedInputStream(FileInputStream(rawTmp), 32 * 1024).use { bis ->
                    var n: Int
                    while (bis.read(ioBuf).also { n = it } > 0) {
                        bos.write(ioBuf, 0, n)
                    }
                }
            }
            return totalWrittenFrames.toFloat() / sampleRate.toFloat()
        } finally {
            rawTmp.delete()
        }
    }

    /**
     * Trims excess leading and trailing digital silence from a PCM16 WAV file while preserving
     * crisp breathing room ([keepLeadSec] before first speech, [keepTailSec] after final syllable)
     * plus 10ms linear micro-fades so scene transitions start tightly aligned with spoken speech.
     */
    fun trimExcessSilence(
        wavFile: File,
        keepLeadSec: Float = 0.045f,
        keepTailSec: Float = 0.06f,
        silenceThresholdAbs: Int = 260
    ): Float {
        if (!wavFile.exists() || wavFile.length() < 44L) return 0f
        val wav = runCatching { readWav(wavFile) }.getOrNull() ?: return getWavDurationSec(wavFile)
        val mono = toMono44100(wav)
        if (mono.size < 4410) return mono.size / 44100f

        val threshold = max(silenceThresholdAbs, 180)
        var firstVoiceIdx = -1
        var lastVoiceIdx = -1
        for (i in mono.indices) {
            if (kotlin.math.abs(mono[i].toInt()) >= threshold) {
                if (firstVoiceIdx < 0) firstVoiceIdx = i
                lastVoiceIdx = i
            }
        }
        if (firstVoiceIdx < 0 || lastVoiceIdx <= firstVoiceIdx) {
            return mono.size / 44100f
        }

        val leadSamples = (keepLeadSec.coerceIn(0f, 0.25f) * 44100f).roundToInt()
        val tailSamples = (keepTailSec.coerceIn(0f, 0.35f) * 44100f).roundToInt()
        val start = max(0, firstVoiceIdx - leadSamples)
        val end = min(mono.size, lastVoiceIdx + 1 + tailSamples)
        if (end - start < 2205) return mono.size / 44100f

        val trimmed = mono.copyOfRange(start, end)
        val fadeLen = min(441, trimmed.size / 8)
        for (i in 0 until fadeLen) {
            val gIn = i.toFloat() / fadeLen.toFloat()
            trimmed[i] = (trimmed[i].toFloat() * gIn).roundToInt().toShort()
            val tIdx = trimmed.size - 1 - i
            trimmed[tIdx] = (trimmed[tIdx].toFloat() * gIn).roundToInt().toShort()
        }
        writeWav(wavFile, normalizeAndSoftLimit(trimmed), sampleRate = 44100, channels = 1)
        return trimmed.size / 44100f
    }

    /**
     * Deterministic cache signature for synthesized speech so unchanged scenes
     * in batch TTS runs do not waste daily Gemini/ElevenLabs quota.
     */
    fun computeAudioCacheKey(
        text: String,
        engineTag: String,
        voiceTag: String,
        moodTag: String = ""
    ): String {
        val raw = "tts_v2|${engineTag.trim()}|${voiceTag.trim()}|${moodTag.trim()}|${text.trim()}"
        return runCatching {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            md.digest(raw.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        }.getOrElse { raw.hashCode().toString() }
    }

    fun isAudioCacheHit(wavFile: File, expectedKey: String): Boolean {
        if (!wavFile.exists() || wavFile.length() <= 128L) return false
        val sigFile = File("${wavFile.absolutePath}.sig")
        if (!sigFile.exists()) return false
        val saved = runCatching { sigFile.readText().trim() }.getOrNull() ?: return false
        return saved == expectedKey
    }

    fun writeAudioCacheTag(wavFile: File, cacheKey: String) {
        runCatching {
            File("${wavFile.absolutePath}.sig").writeText(cacheKey)
        }
    }

    fun clearAudioCacheTag(wavFile: File) {
        runCatching {
            val sigFile = File("${wavFile.absolutePath}.sig")
            if (sigFile.exists()) sigFile.delete()
        }
    }
}
