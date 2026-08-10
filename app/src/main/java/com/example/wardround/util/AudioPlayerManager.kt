package com.example.wardround.util

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class AudioPlayerState(
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentTime: String = "00:00",
    val totalTime: String = "00:00",
    val audioFilePath: String = ""
)

/**
 * 音频播放管理器，封装 MediaPlayer，支持播放/暂停/跳转/进度回调
 * 用于回听查房原录音片段
 */
class AudioPlayerManager {

    companion object {
        private const val TAG = "AudioPlayerManager"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        @Volatile
        private var instance: AudioPlayerManager? = null

        fun getInstance(): AudioPlayerManager {
            return instance ?: synchronized(this) {
                instance ?: AudioPlayerManager().also { instance = it }
            }
        }
    }

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    /**
     * 加载音频文件
     * @param filePath WAV文件路径
     * @param startTimeSeconds 起始播放位置（秒），用于片段定位
     */
    fun load(filePath: String, startTimeSeconds: Float = 0f) {
        release()

        // 自动回退：如果传入 .pcm 文件，尝试寻找对应的 .wav 文件
        var resolvedPath = filePath
        if (filePath.endsWith(".pcm", ignoreCase = true)) {
            val wavPath = filePath.replace(".pcm", ".wav", ignoreCase = true)
            if (File(wavPath).exists()) {
                resolvedPath = wavPath
                Log.d(TAG, "Auto-resolved WAV: $wavPath")
            }
        }

        if (resolvedPath.isBlank() || !File(resolvedPath).exists()) {
            Log.w(TAG, "Audio file not found: $resolvedPath")
            return
        }

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(resolvedPath)
                prepare()
                if (startTimeSeconds > 0) {
                    seekTo((startTimeSeconds * 1000).toInt())
                }
            }

            val totalMs = mediaPlayer?.duration ?: 0
            val currentMs = if (startTimeSeconds > 0) (startTimeSeconds * 1000).toInt() else 0

            _state.value = AudioPlayerState(
                audioFilePath = resolvedPath,
                currentTime = formatTime(currentMs),
                totalTime = formatTime(totalMs),
                progress = if (totalMs > 0) currentMs.toFloat() / totalMs else 0f
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load audio: ${e.message}")
        }
    }

    fun play() {
        try {
            mediaPlayer?.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressUpdates()
        } catch (e: Exception) {
            Log.e(TAG, "Play failed: ${e.message}")
        }
    }

    fun pause() {
        try {
            mediaPlayer?.pause()
            _state.value = _state.value.copy(isPlaying = false)
            stopProgressUpdates()
        } catch (e: Exception) {
            Log.e(TAG, "Pause failed: ${e.message}")
        }
    }

    fun toggle() {
        if (_state.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(progress: Float) {
        try {
            val totalMs = mediaPlayer?.duration ?: return
            val targetMs = (progress * totalMs).toInt()
            mediaPlayer?.seekTo(targetMs)
            _state.value = _state.value.copy(
                progress = progress,
                currentTime = formatTime(targetMs)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Seek failed: ${e.message}")
        }
    }

    fun release() {
        stopProgressUpdates()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        _state.value = AudioPlayerState()
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                try {
                    val mp = mediaPlayer ?: break
                    if (!mp.isPlaying) {
                        _state.value = _state.value.copy(isPlaying = false)
                        break
                    }
                    val currentMs = mp.currentPosition
                    val totalMs = mp.duration
                    _state.value = _state.value.copy(
                        currentTime = formatTime(currentMs),
                        progress = if (totalMs > 0) currentMs.toFloat() / totalMs else 0f
                    )
                } catch (_: Exception) {
                    break
                }
                delay(250)
            }
            _state.value = _state.value.copy(isPlaying = false)
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun formatTime(ms: Int): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }
}