package com.dadeyar.studio.engine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File
import kotlin.math.sqrt

class VoiceRecorder {
    private var recorder: AudioRecord? = null
    private var recordingThread: Thread? = null
    @Volatile private var isRecording = false
    private val sampleRate = 44100

    @SuppressLint("MissingPermission")
    fun startRecording(outFile: File, onAmplitude: (Float) -> Unit, onError: (String) -> Unit) {
        stopRecording()
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioRecord = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            onError("خطا در دسترسی به میکروفون: ${e.localizedMessage ?: "نامشخص"}")
            return
        }

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            onError("میکروفون دستگاه آماده نشد.")
            audioRecord.release()
            return
        }

        recorder = audioRecord
        isRecording = true
        val chunks = mutableListOf<Short>()
        audioRecord.startRecording()

        recordingThread = Thread {
            val buf = ShortArray(2048)
            while (isRecording) {
                val read = audioRecord.read(buf, 0, buf.size)
                if (read > 0) {
                    var sumSq = 0.0
                    for (i in 0 until read) {
                        chunks.add(buf[i])
                        val norm = buf[i] / 32768.0
                        sumSq += norm * norm
                    }
                    val rms = sqrt(sumSq / read).toFloat().coerceIn(0f, 1f)
                    onAmplitude(rms)
                }
            }
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }

            val recorded = chunks.toShortArray()
            if (recorded.isNotEmpty()) {
                val normalized = WavUtils.normalizeAndSoftLimit(recorded)
                WavUtils.writeWav(outFile, normalized, sampleRate = sampleRate, channels = 1)
            }
        }.apply { start() }
    }

    fun stopRecording() {
        isRecording = false
        runCatching { recordingThread?.join(1500) }
        recordingThread = null
        recorder = null
    }
}

class PreviewAudioPlayer {
    private var player: MediaPlayer? = null

    fun play(audioFile: File, onComplete: () -> Unit) {
        stop()
        if (!audioFile.exists()) {
            onComplete()
            return
        }
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                setOnCompletionListener { onComplete() }
                prepare()
                start()
            }
        }.onFailure {
            onComplete()
        }
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}
