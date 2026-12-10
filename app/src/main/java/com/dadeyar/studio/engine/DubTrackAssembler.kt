package com.dadeyar.studio.engine

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure JVM audio timeline assembler for Auto-Dub.
 * Places dubbed segments at target timestamps (avoiding overlap) and optionally mixes
 * an Auto-Ducked original ambient bed (14% during speech, 45% in silent gaps).
 */
object DubTrackAssembler {

    const val SAMPLE_RATE = 44100

    /**
     * Calibrates initial TTS speed ratio from spoken Persian word count vs available video window.
     * Spoken Iranian Persian naturally flows at ~2.25 words/sec.
     */
    fun computeCalibratedSpeechSpeed(
        text: String,
        targetSlotSec: Float,
        isEdgeTts: Boolean
    ): Float {
        val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val safeSlot = targetSlotSec.coerceAtLeast(0.8f)
        val expectedNaturalSec = wordCount.toFloat() / 2.25f
        val idealRatio = expectedNaturalSec / (safeSlot * 0.94f)
        return if (isEdgeTts) {
            idealRatio.coerceIn(1.03f, 1.24f)
        } else {
            idealRatio.coerceIn(0.95f, 1.18f)
        }
    }

    /**
     * Closed-loop correction speed when pass-1 Edge-TTS audio exceeded the available video slot.
     */
    fun computeClosedLoopCorrectionSpeed(
        currentSpeed: Float,
        measuredAudioSec: Float,
        targetSlotSec: Float
    ): Float {
        val safeSlot = (targetSlotSec * 0.95f).coerceAtLeast(0.8f)
        val raw = currentSpeed * (measuredAudioSec / safeSlot)
        return raw.coerceIn(1.06f, 1.32f)
    }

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

    /**
     * Streaming Auto-Dub track assembler using ~1 second chunks (~176KB) instead of loading the entire
     * ambient recording + dubbed clips into RAM at once.
     */
    fun assembleDubTrackFromFile(
        totalDurationSec: Float,
        segments: List<Pair<Float, File>>,
        originalWavFile: File?,
        keepAmbientBed: Boolean,
        outWavFile: File,
        strictFitToTotalDuration: Boolean = false
    ): Float {
        val totalTargetSamples = (totalDurationSec.coerceAtLeast(0.5f).toDouble() * SAMPLE_RATE).roundToLong()
        var requiredSamples = totalTargetSamples

        data class PlacedFile(val start: Long, val end: Long, val samples: ShortArray)
        val sorted = segments.sortedBy { it.first }
        val loadedSegments = sorted.mapNotNull { (startSec, file) ->
            if (!file.exists()) return@mapNotNull null
            val rawMono = WavUtils.toMono44100(WavUtils.readWav(file))
            if (rawMono.isEmpty()) return@mapNotNull null
            val trimmed = TimeSyncAudioEngine.trimSilenceWithMicroFades(rawMono)
            if (trimmed.isEmpty()) null else startSec to trimmed
        }

        val placements = mutableListOf<PlacedFile>()
        var cursorSample = 0L
        val gapSamples = (if (strictFitToTotalDuration) 0.045 * SAMPLE_RATE else 0.08 * SAMPLE_RATE).roundToLong()

        for ((idx, pair) in loadedSegments.withIndex()) {
            val (startSec, rawMono) = pair
            val desiredStart = (startSec.coerceAtLeast(0f).toDouble() * SAMPLE_RATE).roundToLong()
            var actualStart = max(desiredStart, cursorSample)

            val mono = if (strictFitToTotalDuration) {
                // Leave natural room inside the video so later segments never overflow past total video duration.
                val remainingClips = (loadedSegments.size - 1 - idx).coerceAtLeast(0)
                val reservedTailSamples = remainingClips * ((0.85 * SAMPLE_RATE).roundToLong() + gapSamples)
                val maxEndForCurrent = (totalTargetSamples - reservedTailSamples - (0.16 * SAMPLE_RATE).roundToLong())
                    .coerceAtLeast(actualStart + (SAMPLE_RATE / 2))
                    .coerceAtMost(totalTargetSamples)
                if (actualStart + rawMono.size > maxEndForCurrent) {
                    // Pull slightly earlier into free gap (even to startSec slightly earlier) so tail syllable isn't compressed.
                    val overflow = (actualStart + rawMono.size) - maxEndForCurrent
                    actualStart = max(cursorSample, actualStart - overflow)
                }
                val budgetSamples = (maxEndForCurrent - actualStart).coerceAtLeast((SAMPLE_RATE * 0.45).roundToLong()).toInt()
                if (rawMono.size > budgetSamples) {
                    TimeSyncAudioEngine.fitSpeechSamplesToBudget(mono44k = rawMono, maxAllowedSamples = budgetSamples, maxSpeedupRatio = 1.38f)
                } else {
                    rawMono
                }
            } else {
                rawMono
            }

            if (strictFitToTotalDuration && actualStart >= totalTargetSamples - (SAMPLE_RATE / 10)) {
                continue
            }
            val clampedMono = if (strictFitToTotalDuration && actualStart + mono.size > totalTargetSamples) {
                val fitCount = (totalTargetSamples - actualStart).toInt().coerceAtLeast(1)
                TimeSyncAudioEngine.fitSpeechSamplesToBudget(mono, fitCount, maxSpeedupRatio = 1.65f)
                    .let { fitted ->
                        if (fitted.size > fitCount) fitted.copyOfRange(0, fitCount) else fitted
                    }
            } else {
                mono
            }

            val actualEnd = actualStart + clampedMono.size.toLong()
            placements.add(PlacedFile(actualStart, actualEnd, clampedMono))
            cursorSample = actualEnd + gapSamples
            if (!strictFitToTotalDuration) {
                requiredSamples = max(requiredSamples, actualEnd)
            }
        }

        val origHdr = if (keepAmbientBed && originalWavFile != null) {
            WavUtils.readWavHeader(originalWavFile)?.takeIf { it.bitsPerSample == 16 && it.sampleRate == SAMPLE_RATE }
        } else null
        val origSamples = if (origHdr != null) {
            origHdr.dataSize / (origHdr.channels.coerceAtLeast(1) * 2L)
        } else 0L

        val finalLen = if (strictFitToTotalDuration) {
            totalTargetSamples.coerceAtLeast(SAMPLE_RATE / 2L)
        } else {
            max(requiredSamples, max(origSamples, SAMPLE_RATE.toLong()))
        }
        val rawPcm = File(outWavFile.parentFile ?: File("."), "dub_raw_${System.currentTimeMillis()}.raw")
        rawPcm.parentFile?.mkdirs()

        try {
            var maxAbs = 0
            var duckGain = 0.45f
            val attackStep = 0.004f
            val releaseStep = 0.0008f
            val chunkFrames = SAMPLE_RATE // 1 second chunk
            val speechChunk = FloatArray(chunkFrames)
            val activeChunk = BooleanArray(chunkFrames)
            val byteChunk = ByteArray(chunkFrames * 2)
            val byteBb = ByteBuffer.wrap(byteChunk).order(ByteOrder.LITTLE_ENDIAN)

            val origRaf = if (origHdr != null && originalWavFile != null) {
                RandomAccessFile(originalWavFile, "r").apply { seek(origHdr.dataOffset) }
            } else null
            val origCh = origHdr?.channels?.coerceAtLeast(1) ?: 1
            val origBuf = ByteArray(chunkFrames * origCh * 2)
            val origBb = ByteBuffer.wrap(origBuf).order(ByteOrder.LITTLE_ENDIAN)

            try {
                BufferedOutputStream(FileOutputStream(rawPcm), 32 * 1024).use { bos ->
                    var framePos = 0L
                    while (framePos < finalLen) {
                        val n = min(chunkFrames.toLong(), finalLen - framePos).toInt()
                        speechChunk.fill(0f, 0, n)
                        activeChunk.fill(false, 0, n)

                        val chunkEnd = framePos + n
                        for (pl in placements) {
                            if (pl.end <= framePos || pl.start >= chunkEnd) continue
                            val overlapStart = max(framePos, pl.start)
                            val overlapEnd = min(chunkEnd, pl.end)
                            for (pos in overlapStart until overlapEnd) {
                                val localIdx = (pos - framePos).toInt()
                                val segIdx = (pos - pl.start).toInt()
                                speechChunk[localIdx] += pl.samples[segIdx].toFloat()
                                activeChunk[localIdx] = true
                            }
                        }

                        var origReadFrames = 0
                        if (origRaf != null && framePos < origSamples) {
                            val toReadFrames = min(n.toLong(), origSamples - framePos).toInt()
                            val toReadBytes = toReadFrames * origCh * 2
                            var got = 0
                            while (got < toReadBytes) {
                                val r = origRaf.read(origBuf, got, toReadBytes - got)
                                if (r <= 0) break
                                got += r
                            }
                            origReadFrames = got / (origCh * 2)
                        }

                        for (i in 0 until n) {
                            val targetDuck = if (activeChunk[i]) 0.06f else 0.22f
                            duckGain = if (duckGain > targetDuck) {
                                max(targetDuck, duckGain - attackStep)
                            } else {
                                min(targetDuck, duckGain + releaseStep)
                            }
                            val amb: Float = if (origRaf != null && i < origReadFrames) {
                                val base = i * origCh * 2
                                if (origCh == 1) {
                                    origBb.getShort(base).toFloat() * duckGain
                                } else {
                                    var s = 0
                                    for (c in 0 until origCh) s += origBb.getShort(base + c * 2).toInt()
                                    (s / origCh).toFloat() * duckGain
                                }
                            } else 0f

                            val mixed = (speechChunk[i] + amb)
                                .roundToInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort()
                            val fadeTailSamples = min(4000L, finalLen / 10L)
                            val globalIdx = framePos + i
                            val tailEnv = if (strictFitToTotalDuration && globalIdx >= finalLen - fadeTailSamples && fadeTailSamples > 0L) {
                                ((finalLen - 1L - globalIdx).coerceAtLeast(0L).toFloat() / fadeTailSamples.toFloat())
                            } else 1f
                            val finalSample = (mixed * tailEnv).roundToInt().toShort()
                            val a = abs(finalSample.toInt())
                            if (a > maxAbs) maxAbs = a
                            byteBb.putShort(i * 2, finalSample)
                        }
                        bos.write(byteChunk, 0, n * 2)
                        framePos += n
                    }
                }
            } finally {
                runCatching { origRaf?.close() }
            }

            WavUtils.normalizeStreamingPcmFileToWav(rawPcm, finalLen, maxAbs, outWavFile, sampleRate = SAMPLE_RATE)
            return finalLen.toFloat() / SAMPLE_RATE.toFloat()
        } finally {
            rawPcm.delete()
        }
    }
}
