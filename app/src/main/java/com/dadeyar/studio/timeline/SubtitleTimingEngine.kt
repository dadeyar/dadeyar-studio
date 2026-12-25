package com.dadeyar.studio.timeline

import com.dadeyar.studio.engine.PersianSpeechNormalizer
import kotlin.math.max

data class TimedSubtitleCue(
    val text: String,
    val startSec: Float,
    val endSec: Float
)

data class TimedWord(
    val text: String,
    val startSec: Float,
    val endSec: Float
)

data class TimedWordCue(
    val text: String,
    val startSec: Float,
    val endSec: Float,
    val words: List<TimedWord>
)

/**
 * Computes word-weighted, strictly non-overlapping subtitle cue windows so bottom captions
 * track real Persian speaking pace smoothly without stacking, clipping, or drifting ahead/behind voiceover.
 */
object SubtitleTimingEngine {

    /**
     * Builds strictly disjoint `[startSec, endSec)` cues within [sceneDurationSec].
     * Long paragraphs are split along punctuation or balanced ~6-word chunks so each card stays <=2 lines.
     */
    fun buildTimedCues(
        rawCaptions: List<String>,
        fallbackNarration: String,
        sceneDurationSec: Float,
        startOffsetSec: Float = 0.0f,
        endMarginSec: Float = 0.10f
    ): List<TimedSubtitleCue> {
        val dur = sceneDurationSec.coerceAtLeast(0.5f)
        val cleanList = rawCaptions
            .map { PersianSpeechNormalizer.normalizePersianGlyphs(it).trim() }
            .filter { it.isNotBlank() }

        val segments: List<String> = when {
            cleanList.size >= 2 -> cleanList.flatMap { splitLongPhrase(it, maxWordsPerCue = 8) }
            cleanList.size == 1 -> splitLongPhrase(cleanList.first(), maxWordsPerCue = 7)
            fallbackNarration.isNotBlank() -> splitLongPhrase(
                PersianSpeechNormalizer.normalizePersianGlyphs(fallbackNarration).trim(),
                maxWordsPerCue = 7
            )
            else -> emptyList()
        }.filter { it.isNotBlank() }

        if (segments.isEmpty()) return emptyList()

        val activeStart = startOffsetSec.coerceIn(0f, (dur - 0.35f).coerceAtLeast(0f))
        val activeEnd = (dur - endMarginSec.coerceAtLeast(0f)).coerceAtLeast(activeStart + 0.3f).coerceAtMost(dur)
        val usableDur = (activeEnd - activeStart).coerceAtLeast(0.3f)

        val weights = segments.map { seg ->
            val words = seg.split(Regex("\\s+")).count { it.isNotBlank() }
            // Base weight floor prevents single-word hooks ("سلام!") from vanishing too fast while long clauses scale naturally
            max(words, 2).toFloat() + (seg.length / 26f).coerceAtMost(2.5f)
        }
        val totalWeight = weights.sum().coerceAtLeast(1f)

        val result = mutableListOf<TimedSubtitleCue>()
        var cursor = activeStart
        segments.forEachIndexed { idx, seg ->
            val slice = if (idx == segments.lastIndex) {
                (activeEnd - cursor).coerceAtLeast(0.15f)
            } else {
                (usableDur * (weights[idx] / totalWeight)).coerceAtLeast(0.45f)
            }
            val nextCursor = (cursor + slice).coerceAtMost(activeEnd)
            // Keep strictly disjoint half-open intervals [startSec, endSec)
            if (nextCursor > cursor) {
                result += TimedSubtitleCue(
                    text = seg,
                    startSec = cursor,
                    endSec = nextCursor
                )
            }
            cursor = nextCursor
        }
        return result
    }

    /**
     * Returns at most ONE non-overlapping cue active at [localTimeSec], or null outside speech range.
     */
    fun activeCaptionAt(cues: List<TimedSubtitleCue>, localTimeSec: Float): String? {
        if (cues.isEmpty()) return null
        val first = cues.first()
        val last = cues.last()
        if (localTimeSec < first.startSec || localTimeSec > last.endSec) return null
        return cues.firstOrNull { localTimeSec >= it.startSec && localTimeSec < it.endSec }?.text
            ?: if (localTimeSec <= last.endSec) last.text else null
    }

    fun splitLongPhrase(text: String, maxWordsPerCue: Int = 7): List<String> {
        val clean = text.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return emptyList()
        // Split first at major Persian/Latin clause boundaries
        val primaryClauses = clean.split(Regex("(?<=[.!؟؛،\\n])\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(clean) }

        val out = mutableListOf<String>()
        for (clause in primaryClauses) {
            val words = clause.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size <= maxWordsPerCue) {
                out += clause
            } else {
                val chunkCount = ((words.size + maxWordsPerCue - 1) / maxWordsPerCue).coerceAtLeast(2)
                val targetChunkSize = (words.size + chunkCount - 1) / chunkCount
                var idx = 0
                while (idx < words.size) {
                    val end = (idx + targetChunkSize).coerceAtMost(words.size)
                    out += words.subList(idx, end).joinToString(" ")
                    idx = end
                }
            }
        }
        return out
    }

    /**
     * Splits a single subtitle cue into character-weighted non-overlapping word timings.
     */
    fun buildTimedWords(cue: TimedSubtitleCue): List<TimedWord> {
        val tokens = cue.text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val cueDur = (cue.endSec - cue.startSec).coerceAtLeast(0.15f)
        val weights = tokens.map { tok ->
            val punctBonus = if (tok.lastOrNull() in setOf('،', '؛', '.', '!', '؟')) 1.4f else 0f
            max(tok.length, 2).toFloat() + punctBonus
        }
        val totalW = weights.sum().coerceAtLeast(1f)
        val out = mutableListOf<TimedWord>()
        var cursor = cue.startSec
        tokens.forEachIndexed { idx, tok ->
            val slice = if (idx == tokens.lastIndex) {
                (cue.endSec - cursor).coerceAtLeast(0.05f)
            } else {
                (cueDur * (weights[idx] / totalW)).coerceAtLeast(0.08f)
            }
            val end = (cursor + slice).coerceAtMost(cue.endSec)
            out += TimedWord(text = tok, startSec = cursor, endSec = max(end, cursor + 0.01f))
            cursor = end
        }
        return out
    }

    /**
     * Compact 4-5 word cues with word-by-word highlight windows for modern vertical reels.
     */
    fun buildCompactWordCues(
        rawCaptions: List<String>,
        fallbackNarration: String,
        sceneDurationSec: Float,
        startOffsetSec: Float = 0.0f,
        endMarginSec: Float = 0.08f,
        maxWordsPerCue: Int = 5
    ): List<TimedWordCue> {
        val compactSegments = when {
            fallbackNarration.isNotBlank() -> splitLongPhrase(
                PersianSpeechNormalizer.normalizePersianGlyphs(fallbackNarration).trim(),
                maxWordsPerCue = maxWordsPerCue
            )
            rawCaptions.isNotEmpty() -> rawCaptions.flatMap {
                splitLongPhrase(
                    PersianSpeechNormalizer.normalizePersianGlyphs(it).trim(),
                    maxWordsPerCue = maxWordsPerCue
                )
            }
            else -> emptyList()
        }
        val baseCues = buildTimedCues(
            rawCaptions = compactSegments,
            fallbackNarration = fallbackNarration,
            sceneDurationSec = sceneDurationSec,
            startOffsetSec = startOffsetSec,
            endMarginSec = endMarginSec
        )
        return baseCues.map { cue ->
            TimedWordCue(
                text = cue.text,
                startSec = cue.startSec,
                endSec = cue.endSec,
                words = buildTimedWords(cue)
            )
        }
    }
}
