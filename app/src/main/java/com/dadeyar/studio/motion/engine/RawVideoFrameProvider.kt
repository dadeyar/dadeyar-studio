package com.dadeyar.studio.motion.engine

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import java.io.File
import kotlin.math.abs

class RawVideoFrameProvider(videoFile: File) {
    private val retriever = MediaMetadataRetriever()
    val durationSec: Float
    private var lastQueriedUs: Long = -1L
    private var cachedBitmap: Bitmap? = null

    init {
        retriever.setDataSource(videoFile.absolutePath)
        val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
        durationSec = (durMs / 1000f).coerceAtLeast(0.5f)
    }

    fun getFrameAt(timeSec: Float, highPrecision: Boolean): Bitmap? {
        val loopedSec = ((timeSec % durationSec) + durationSec) % durationSec
        val targetUs = (loopedSec * 1_000_000f).toLong().coerceAtLeast(0L)
        val minStepUs = if (highPrecision) 30_000L else 120_000L

        if (cachedBitmap != null && lastQueriedUs >= 0L && abs(targetUs - lastQueriedUs) < minStepUs) {
            return cachedBitmap
        }
        val opt = if (highPrecision) {
            MediaMetadataRetriever.OPTION_CLOSEST
        } else {
            MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        }
        val fresh = runCatching { retriever.getFrameAtTime(targetUs, opt) }.getOrNull()
        if (fresh != null) {
            val prev = cachedBitmap
            cachedBitmap = fresh
            lastQueriedUs = targetUs
            if (prev != null && prev !== fresh && !prev.isRecycled) {
                prev.recycle()
            }
        }
        return cachedBitmap
    }

    fun release() {
        runCatching { cachedBitmap?.recycle() }
        cachedBitmap = null
        runCatching { retriever.release() }
    }
}
