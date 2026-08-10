package com.example.wardround.domain.recording

import com.example.wardround.sdk.HeadsetManager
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

interface RecordingCoordinator {
    val recordingState: StateFlow<RecordingState>
    val durationSeconds: StateFlow<Int>
    val currentPcmFilePath: String?

    fun startRecording(): Result<String>
    fun stopRecording()
    fun release()
}

@Singleton
class RecordingCoordinatorImpl @Inject constructor(
    private val headsetManager: HeadsetManager,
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

    override fun startRecording(): Result<String> {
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

    override fun stopRecording() {
        // 完成当前片段
        asrProcessor.completeSegment()

        headsetManager.stopRecording()
        _recordingState.value = RecordingState.IDLE
        timerJob?.cancel()
        timerJob = null
    }

    override fun release() {
        if (_recordingState.value == RecordingState.RECORDING) {
            headsetManager.stopRecording()
        }
        headsetManager.release()
        timerJob?.cancel()
    }
}