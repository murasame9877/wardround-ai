package com.example.wardround.domain.recording

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.PhoneMicRecorder
import com.example.wardround.sdk.RecordingService
import com.example.wardround.sdk.SystemSpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class RecordingState {
    IDLE, RECORDING
}

enum class AudioSource(val displayName: String) {
    PHONE_MIC("讯飞转写"),
    HEADSET("耳机"),
    SYSTEM_SPEECH("系统语音")
}

interface RecordingCoordinator {
    val recordingState: StateFlow<RecordingState>
    val durationSeconds: StateFlow<Int>
    val currentPcmFilePath: String?

    fun startRecording(audioSource: AudioSource = AudioSource.PHONE_MIC): Result<String>
    fun stopRecording()
    fun releaseForScreen()
    fun destroy()
}

@Singleton
class RecordingCoordinatorImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val headsetManager: HeadsetManager,
    private val phoneMicRecorder: PhoneMicRecorder,
    private val systemSpeechRecognizer: SystemSpeechRecognizer,
    private val fileService: FileService,
    private val asrProcessor: AsrProcessor
) : RecordingCoordinator {

    private val _recordingState = MutableStateFlow(RecordingState.IDLE)
    override val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0)
    override val durationSeconds: StateFlow<Int> = _durationSeconds.asStateFlow()

    override var currentPcmFilePath: String? = null
        private set

    private var timerJob: Job? = null
    private val timerScope = CoroutineScope(Dispatchers.Default)
    private var currentSource: AudioSource = AudioSource.PHONE_MIC

    override fun startRecording(audioSource: AudioSource): Result<String> {
        currentSource = audioSource
        val result = when (audioSource) {
            AudioSource.PHONE_MIC -> startPhoneMic()
            AudioSource.HEADSET -> startHeadset()
            AudioSource.SYSTEM_SPEECH -> startSystemSpeech()
        }
        if (result.isSuccess) {
            startRecordingService()
        }
        return result
    }

    private fun startPhoneMic(): Result<String> {
        val pcmPath = fileService.createPcmFilePath()
        currentPcmFilePath = pcmPath

        asrProcessor.reset()

        phoneMicRecorder.setAsrListener { result ->
            asrProcessor.processAsrResult(result)
        }

        val success = phoneMicRecorder.startRecording(pcmPath)
        if (!success) {
            return Result.failure(Exception("内置麦克风录音启动失败"))
        }

        _recordingState.value = RecordingState.RECORDING
        _durationSeconds.value = 0

        timerJob = timerScope.launch {
            while (_recordingState.value == RecordingState.RECORDING) {
                delay(1000)
                _durationSeconds.value++
            }
        }

        return Result.success(pcmPath)
    }

    private fun startHeadset(): Result<String> {
        if (!headsetManager.isSppConnected()) {
            return Result.failure(Exception("请先连接耳机"))
        }

        val pcmPath = fileService.createPcmFilePath()
        currentPcmFilePath = pcmPath

        asrProcessor.reset()

        headsetManager.setAsrListener { result ->
            asrProcessor.processAsrResult(result)
        }

        headsetManager.startRecording(pcmPath)
        _recordingState.value = RecordingState.RECORDING
        _durationSeconds.value = 0

        timerJob = timerScope.launch {
            while (_recordingState.value == RecordingState.RECORDING) {
                delay(1000)
                _durationSeconds.value++
            }
        }

        return Result.success(pcmPath)
    }

    private fun startSystemSpeech(): Result<String> {
        val pcmPath = fileService.createPcmFilePath()
        currentPcmFilePath = pcmPath

        asrProcessor.reset()

        systemSpeechRecognizer.setAsrListener { result ->
            asrProcessor.processAsrResult(result)
        }

        val success = systemSpeechRecognizer.connect()
        if (!success) {
            return Result.failure(Exception("系统语音识别启动失败"))
        }

        _recordingState.value = RecordingState.RECORDING
        _durationSeconds.value = 0

        timerJob = timerScope.launch {
            while (_recordingState.value == RecordingState.RECORDING) {
                delay(1000)
                _durationSeconds.value++
            }
        }

        return Result.success(pcmPath)
    }

    override fun stopRecording() {
        when (currentSource) {
            AudioSource.PHONE_MIC -> phoneMicRecorder.stopRecording()
            AudioSource.HEADSET -> headsetManager.stopRecording()
            AudioSource.SYSTEM_SPEECH -> systemSpeechRecognizer.disconnect()
        }
        _recordingState.value = RecordingState.IDLE
        timerJob?.cancel()
        timerJob = null
        stopRecordingService()
    }

    override fun releaseForScreen() {
        if (_recordingState.value == RecordingState.RECORDING) {
            stopRecording()
        }
        headsetManager.releaseForScreen()
        phoneMicRecorder.release()
        systemSpeechRecognizer.disconnect()
        timerJob?.cancel()
        timerJob = null
    }

    override fun destroy() {
        releaseForScreen()
        headsetManager.destroy()
        systemSpeechRecognizer.destroy()
    }

    private fun startRecordingService() {
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, RecordingService::class.java)
            )
        }.onFailure {
            Log.w("RecordingCoordinator", "start foreground service failed: ${it.message}")
        }
    }

    private fun stopRecordingService() {
        runCatching { context.stopService(Intent(context, RecordingService::class.java)) }
    }
}