package com.dadeyar.studio.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.util.Log
import com.dadeyar.studio.data.BgmStyle
import com.dadeyar.studio.motion.engine.MotionBgmSynthesizer
import com.dadeyar.studio.motion.model.MotionBgmStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Synchronized live preview audio controller for both Commercial and Motion timelines.
 * Plays scene voiceover / clip audio alongside looping synthesized BGM with automatic ducking.
 */
class TimelinePreviewAudioController(private val context: Context) {

    companion object {
        private const val TAG = "TimelineAudioCtrl"
        private const val BGM_PREVIEW_DURATION_SEC = 24f
    }

    private val voicePlayer = MediaPlayer().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
    }

    private val bgmPlayer = MediaPlayer().apply {
        setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
    }

    private var activeVoicePath: String = ""
    private var voicePrepared: Boolean = false
    private var activeBgmKey: String = ""
    private var bgmPrepared: Boolean = false
    private var bgmDurationMs: Int = 0
    private var lastAppliedSeekNonce: Int = -1
    private var lastVoiceBlockKey: String = ""

    private val audioTrackCache = ConcurrentHashMap<String, Boolean>()

    fun hasPlayableAudioTrack(filePath: String): Boolean {
        if (filePath.isBlank()) return false
        val file = File(filePath)
        if (!file.exists() || file.length() < 44) return false

        val ext = file.extension.lowercase()
        if (ext == "wav" || ext == "mp3" || ext == "aac" || ext == "m4a" || ext == "ogg" || ext == "flac") {
            return true
        }

        val cacheKey = "${file.absolutePath}|${file.length()}|${file.lastModified()}"
        audioTrackCache[cacheKey]?.let { return it }

        val extractor = MediaExtractor()
        val found = runCatching {
            extractor.setDataSource(file.absolutePath)
            var hasAudio = false
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    hasAudio = true
                    break
                }
            }
            hasAudio
        }.getOrDefault(false)
        runCatching { extractor.release() }
        audioTrackCache[cacheKey] = found
        return found
    }

    suspend fun ensureCustomRecipeBgmWav(recipe: com.dadeyar.studio.motion.model.CustomMusicRecipe?): File? {
        if (recipe == null) return null
        val existing = recipe.wavFilePath.takeIf { it.isNotBlank() }?.let(::File)
        if (existing != null && existing.exists() && existing.length() > 44) return existing
        val out = File(context.cacheDir, "tl_preview_custom_bgm_${recipe.id}.wav")
        if (out.exists() && out.length() > 44) return out
        return withContext(Dispatchers.IO) {
            runCatching {
                ParametricMusicEngine.renderRecipeToWavFile(recipe, out, BGM_PREVIEW_DURATION_SEC, stereo = true)
            }.onFailure {
                Log.w(TAG, "Failed generating custom recipe BGM preview for ${recipe.id}", it)
            }.getOrNull()
        }
    }

    suspend fun ensureCommercialBgmWav(style: BgmStyle): File? {
        if (style == BgmStyle.NONE) return null
        val out = File(context.cacheDir, "tl_preview_comm_bgm_${style.name}.wav")
        if (out.exists() && out.length() > 44) return out
        return withContext(Dispatchers.IO) {
            runCatching {
                val pcm = BgmSynthesizer.generateMono44100(style, BGM_PREVIEW_DURATION_SEC)
                WavUtils.writeWav(out, WavUtils.normalizeAndSoftLimit(pcm), 44100, 1)
                out
            }.onFailure {
                Log.w(TAG, "Failed generating commercial BGM preview for ${style.name}", it)
            }.getOrNull()
        }
    }

    suspend fun ensureMotionBgmWav(style: MotionBgmStyle): File? {
        if (style == MotionBgmStyle.NONE) return null
        val out = File(context.cacheDir, "tl_preview_motion_bgm_${style.name}.wav")
        if (out.exists() && out.length() > 44) return out
        return withContext(Dispatchers.IO) {
            runCatching {
                val pcm = MotionBgmSynthesizer.generateStereo44100(style, BGM_PREVIEW_DURATION_SEC)
                WavUtils.writeWav(out, pcm, 44100, 2)
                out
            }.onFailure {
                Log.w(TAG, "Failed generating motion BGM preview for ${style.name}", it)
            }.getOrNull()
        }
    }

    fun syncPlayback(
        isPlaying: Boolean,
        isMuted: Boolean,
        playTimeSec: Float,
        seekNonce: Int,
        voiceFilePath: String?,
        voiceBlockKey: String,
        voiceOffsetSec: Float,
        bgmFile: File?,
        bgmKey: String,
        baseBgmVolume: Float
    ) {
        val seekTriggered = seekNonce != lastAppliedSeekNonce
        lastAppliedSeekNonce = seekNonce

        if (!isPlaying || isMuted) {
            pauseAll()
            if (seekTriggered) {
                lastVoiceBlockKey = ""
            }
            return
        }

        // 1. Voice / Clip audio synchronization
        var voiceCurrentlyPlaying = false
        val validVoicePath = voiceFilePath?.takeIf { hasPlayableAudioTrack(it) }
        if (validVoicePath != null) {
            val offsetMs = (voiceOffsetSec.coerceAtLeast(0f) * 1000f).toInt()
            val needsReload = activeVoicePath != validVoicePath || !voicePrepared
            val blockChanged = lastVoiceBlockKey != voiceBlockKey
            runCatching {
                if (needsReload) {
                    voicePlayer.reset()
                    voicePlayer.setDataSource(validVoicePath)
                    voicePlayer.prepare()
                    voicePlayer.isLooping = false
                    activeVoicePath = validVoicePath
                    voicePrepared = true
                }
                val dur = voicePlayer.duration.coerceAtLeast(0)
                if (dur == 0 || offsetMs < dur - 80) {
                    if (needsReload || blockChanged || seekTriggered || !voicePlayer.isPlaying) {
                        val safeMs = if (dur > 100) offsetMs.coerceIn(0, dur - 80) else offsetMs.coerceAtLeast(0)
                        voicePlayer.seekTo(safeMs)
                    }
                    voicePlayer.setVolume(1.0f, 1.0f)
                    if (!voicePlayer.isPlaying) {
                        voicePlayer.start()
                        Log.d(TAG, "Voice started: ${File(validVoicePath).name} @ ${offsetMs}ms")
                    }
                    voiceCurrentlyPlaying = true
                } else {
                    if (voicePlayer.isPlaying) voicePlayer.pause()
                }
                lastVoiceBlockKey = voiceBlockKey
            }.onFailure { err ->
                Log.w(TAG, "Voice playback error for $validVoicePath", err)
                voicePrepared = false
                activeVoicePath = ""
            }
        } else {
            runCatching { if (voicePrepared && voicePlayer.isPlaying) voicePlayer.pause() }
            lastVoiceBlockKey = voiceBlockKey
        }

        // 2. Looping BGM synchronization with automatic ducking when voice is active
        if (bgmFile != null && bgmFile.exists() && bgmFile.length() > 44 && bgmKey.isNotBlank()) {
            val needsBgmReload = activeBgmKey != bgmKey || !bgmPrepared
            runCatching {
                if (needsBgmReload) {
                    bgmPlayer.reset()
                    bgmPlayer.setDataSource(bgmFile.absolutePath)
                    bgmPlayer.prepare()
                    bgmPlayer.isLooping = true
                    bgmDurationMs = bgmPlayer.duration.coerceAtLeast(1000)
                    activeBgmKey = bgmKey
                    bgmPrepared = true
                }
                val bgmVol = if (voiceCurrentlyPlaying) {
                    (baseBgmVolume * 0.50f).coerceIn(0.16f, 0.28f)
                } else {
                    baseBgmVolume.coerceIn(0.32f, 0.72f)
                }
                bgmPlayer.setVolume(bgmVol, bgmVol)

                if (needsBgmReload || seekTriggered) {
                    val targetMs = ((playTimeSec.coerceAtLeast(0f) * 1000f).toLong() % bgmDurationMs.toLong()).toInt()
                    bgmPlayer.seekTo(targetMs.coerceIn(0, (bgmDurationMs - 80).coerceAtLeast(0)))
                }
                if (!bgmPlayer.isPlaying) {
                    bgmPlayer.start()
                    Log.d(TAG, "BGM started: $bgmKey vol=$bgmVol")
                }
            }.onFailure { err ->
                Log.w(TAG, "BGM playback error for $bgmKey", err)
                bgmPrepared = false
                activeBgmKey = ""
            }
        } else {
            runCatching { if (bgmPrepared && bgmPlayer.isPlaying) bgmPlayer.pause() }
        }
    }

    fun pauseAll() {
        runCatching { if (voicePrepared && voicePlayer.isPlaying) voicePlayer.pause() }
        runCatching { if (bgmPrepared && bgmPlayer.isPlaying) bgmPlayer.pause() }
    }

    fun reset() {
        pauseAll()
        runCatching { voicePlayer.reset() }
        runCatching { bgmPlayer.reset() }
        activeVoicePath = ""
        voicePrepared = false
        activeBgmKey = ""
        bgmPrepared = false
        lastVoiceBlockKey = ""
    }

    fun release() {
        runCatching { voicePlayer.stop() }
        runCatching { voicePlayer.release() }
        runCatching { bgmPlayer.stop() }
        runCatching { bgmPlayer.release() }
    }
}
