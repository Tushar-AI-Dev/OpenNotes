package com.opennotes.app.engine

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Manages AAC (.m4a) voice memo recording and playback inside app-private storage,
 * including playback position tracking, seek, and variable playback speed.
 */
class AudioEngine(private val context: Context) {

    private val memosDir: File
        get() = File(context.filesDir, VOICE_MEMOS_SUBDIR).apply { if (!exists()) mkdirs() }

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var amplitudeJob: Job? = null
    private var positionJob: Job? = null

    private var recorder: MediaRecorder? = null
    private var currentRecordingPath: String? = null
    private var recordingStartTimeMs: Long = 0L

    private var player: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentlyPlayingId = MutableStateFlow<String?>(null)
    val currentlyPlayingId: StateFlow<String?> = _currentlyPlayingId.asStateFlow()

    private val _amplitude = MutableStateFlow(0)
    val amplitude: StateFlow<Int> = _amplitude.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    /**
     * Starts recording a new `.m4a` AAC voice memo under `filesDir/voice_memos/`.
     * Returns the absolute output file path if started successfully, or `null` otherwise.
     */
    fun startRecording(): String? {
        if (_isRecording.value) return currentRecordingPath
        stopPlayback()

        val outputFile = File(memosDir, "memo_${System.currentTimeMillis()}.m4a")
        return try {
            val newRecorder = createMediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = newRecorder
            currentRecordingPath = outputFile.absolutePath
            recordingStartTimeMs = System.currentTimeMillis()
            _isRecording.value = true
            _amplitude.value = 0
            startAmplitudePolling()
            outputFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            cleanupRecorder()
            if (outputFile.exists()) outputFile.delete()
            null
        }
    }

    /**
     * Stops the active recording and returns `(filePath, durationMs)`, or `null` if no valid
     * recording was produced.
     */
    fun stopRecording(): Pair<String, Long>? {
        val activeRecorder = recorder ?: return null
        val path = currentRecordingPath ?: return null
        val durationMs = (System.currentTimeMillis() - recordingStartTimeMs).coerceAtLeast(0L)

        stopAmplitudePolling()
        return try {
            activeRecorder.stop()
            val outFile = File(path)
            if (outFile.exists() && outFile.length() > 0L) {
                Pair(path, durationMs)
            } else {
                outFile.delete()
                null
            }
        } catch (e: RuntimeException) {
            Log.e(TAG, "Recording stopped prematurely or failed", e)
            File(path).delete()
            null
        } finally {
            cleanupRecorder()
        }
    }

    /**
     * Cancels any active recording and deletes its partial audio file.
     */
    fun cancelRecording() {
        val activeRecorder = recorder
        val path = currentRecordingPath
        stopAmplitudePolling()
        try {
            activeRecorder?.stop()
        } catch (_: Exception) {
        }
        cleanupRecorder()
        if (!path.isNullOrBlank()) {
            File(path).delete()
        }
    }

    /**
     * Plays the audio file at [filePath] associated with [memoId].
     */
    fun playMemo(memoId: String, filePath: String, onComplete: () -> Unit = {}) {
        val file = File(filePath)
        if (!file.exists()) {
            Log.w(TAG, "Voice memo file not found: $filePath")
            stopPlayback()
            return
        }

        stopPlayback()
        if (_isRecording.value) cancelRecording()

        try {
            val mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    stopPlayback()
                    onComplete()
                    true
                }
                prepare()
                applyPlaybackSpeed(this, _playbackSpeed.value)
                start()
            }
            player = mediaPlayer
            _currentlyPlayingId.value = memoId
            _durationMs.value = mediaPlayer.duration.toLong().coerceAtLeast(0L)
            _currentPositionMs.value = 0L
            _isPlaying.value = true
            startPositionPolling()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play voice memo: $filePath", e)
            stopPlayback()
        }
    }

    /**
     * Sets playback speed clamped to `0.5f..2.5f` and applies it to the active player.
     */
    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        _playbackSpeed.value = clamped
        player?.let { mp ->
            applyPlaybackSpeed(mp, clamped)
        }
    }

    /**
     * Seeks the currently playing memo to [positionMs].
     */
    fun seekTo(positionMs: Long) {
        val activePlayer = player ?: return
        val maxDur = _durationMs.value.takeIf { it > 0L } ?: activePlayer.duration.toLong().coerceAtLeast(0L)
        val target = positionMs.coerceIn(0L, maxDur)
        try {
            activePlayer.seekTo(target.toInt())
            _currentPositionMs.value = target
        } catch (e: Exception) {
            Log.e(TAG, "Failed to seek to $target ms", e)
        }
    }

    /**
     * Stops active voice memo playback and releases the [MediaPlayer].
     */
    fun stopPlayback() {
        stopPositionPolling()
        val activePlayer = player
        player = null
        _isPlaying.value = false
        _currentlyPlayingId.value = null
        _currentPositionMs.value = 0L
        _durationMs.value = 0L
        if (activePlayer != null) {
            try {
                if (activePlayer.isPlaying) activePlayer.stop()
            } catch (_: Exception) {
            }
            try {
                activePlayer.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Deletes the audio file at [filePath] if it exists.
     */
    fun deleteMemoFile(filePath: String) {
        try {
            val file = File(filePath)
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete voice memo file: $filePath", e)
        }
    }

    /**
     * Releases all active recording, playback, and coroutine resources.
     */
    fun release() {
        cancelRecording()
        stopPlayback()
        engineScope.cancel()
    }

    private fun applyPlaybackSpeed(mediaPlayer: MediaPlayer, speed: Float) {
        try {
            val params: PlaybackParams = mediaPlayer.playbackParams
            params.speed = speed
            mediaPlayer.playbackParams = params
        } catch (e: Exception) {
            Log.w(TAG, "Unable to apply playback speed $speed", e)
        }
    }

    private fun startAmplitudePolling() {
        amplitudeJob?.cancel()
        amplitudeJob = engineScope.launch {
            while (isActive && _isRecording.value) {
                val amp = try {
                    recorder?.maxAmplitude ?: 0
                } catch (_: Exception) {
                    0
                }
                _amplitude.value = amp
                delay(AMPLITUDE_POLL_MS)
            }
        }
    }

    private fun stopAmplitudePolling() {
        amplitudeJob?.cancel()
        amplitudeJob = null
        _amplitude.value = 0
    }

    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = engineScope.launch {
            while (isActive && _isPlaying.value) {
                val pos = try {
                    player?.currentPosition?.toLong()?.coerceAtLeast(0L) ?: 0L
                } catch (_: Exception) {
                    0L
                }
                _currentPositionMs.value = pos
                delay(POSITION_POLL_MS)
            }
        }
    }

    private fun stopPositionPolling() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun cleanupRecorder() {
        val activeRecorder = recorder
        recorder = null
        currentRecordingPath = null
        recordingStartTimeMs = 0L
        _isRecording.value = false
        _amplitude.value = 0
        if (activeRecorder != null) {
            try {
                activeRecorder.reset()
            } catch (_: Exception) {
            }
            try {
                activeRecorder.release()
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
    }

    companion object {
        private const val TAG = "AudioEngine"
        private const val VOICE_MEMOS_SUBDIR = "voice_memos"
        private const val AMPLITUDE_POLL_MS = 100L
        private const val POSITION_POLL_MS = 200L
    }
}
