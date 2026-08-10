package com.example.wardround.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.domain.recording.AsrProcessingEvent
import com.example.wardround.domain.recording.AsrProcessor
import com.example.wardround.domain.recording.PersistenceService
import com.example.wardround.domain.recording.RecordingCoordinator
import com.example.wardround.domain.recording.RecordingState
import com.example.wardround.domain.recording.VoiceCommand
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.sdk.HeadsetManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecordingUiState(
    val headsetState: HeadsetState = HeadsetState(),
    val isRecording: Boolean = false,
    val durationSeconds: Int = 0,
    val segmentCount: Int = 0,
    val transcriptLines: List<String> = emptyList(),
    val partialText: String = "",
    val tensionScore: Int = 0,
    val tensionLevel: TensionLevel = TensionLevel.NORMAL,
    val isRecordingEnded: Boolean = false,
    val roundRecordId: Long = 0,
    val isHeadsetReady: Boolean = false,
    val asrStatus: String = "等待连接",
    val asrErrorMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val headsetManager: HeadsetManager,
    private val recordingCoordinator: RecordingCoordinator,
    private val asrProcessor: AsrProcessor,
    private val persistenceService: PersistenceService
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private var segmentCount = 0

    init {
        // 订阅耳机状态
        viewModelScope.launch {
            headsetManager.headsetState.collect { state ->
                _uiState.update {
                    it.copy(
                        headsetState = state,
                        isHeadsetReady = state.isSppConnected
                    )
                }
            }
        }

        // 订阅录音状态
        viewModelScope.launch {
            recordingCoordinator.recordingState.collect { state ->
                _uiState.update { it.copy(isRecording = state == RecordingState.RECORDING) }
            }
        }

        // 订阅计时器
        viewModelScope.launch {
            recordingCoordinator.durationSeconds.collect { seconds ->
                _uiState.update { it.copy(durationSeconds = seconds) }
            }
        }

        // 订阅转写文本
        viewModelScope.launch {
            asrProcessor.transcriptLines.collect { lines ->
                _uiState.update { it.copy(transcriptLines = lines) }
            }
        }

        // 订阅 ASR 连接状态
        viewModelScope.launch {
            headsetManager.asrStatus.collect { status ->
                _uiState.update { it.copy(asrStatus = status) }
            }
        }

        // 订阅 ASR 错误信息
        viewModelScope.launch {
            headsetManager.asrErrorMessage.collect { error ->
                _uiState.update { it.copy(asrErrorMessage = error) }
            }
        }

        // 订阅 ASR 处理事件
        viewModelScope.launch {
            asrProcessor.processingEvents.collect { event ->
                when (event) {
                    is AsrProcessingEvent.TranscriptionUpdate -> {
                        if (event.isFinal) {
                            _uiState.update { it.copy(partialText = "") }
                        } else {
                            _uiState.update { it.copy(partialText = event.text) }
                        }
                    }
                    is AsrProcessingEvent.VoiceCommandDetected -> {
                        handleVoiceCommand(event.command)
                    }
                    is AsrProcessingEvent.ConflictUpdated -> {
                        _uiState.update {
                            it.copy(
                                tensionScore = event.result.tensionScore,
                                tensionLevel = event.result.tensionLevel
                            )
                        }
                    }
                }
            }
        }
    }

    fun startRecording() {
        val result = recordingCoordinator.startRecording()

        if (result.isFailure) {
            _uiState.update { it.copy(errorMessage = result.exceptionOrNull()?.message) }
            return
        }

        segmentCount = 0

        _uiState.update {
            it.copy(
                isRecording = true,
                segmentCount = 0,
                transcriptLines = emptyList(),
                partialText = "",
                tensionScore = 0,
                tensionLevel = TensionLevel.NORMAL,
                errorMessage = null
            )
        }
    }

    fun stopRecording() {
        recordingCoordinator.stopRecording()

        viewModelScope.launch {
            val result = persistenceService.saveRecordingSession(
                pcmFilePath = recordingCoordinator.currentPcmFilePath ?: "",
                durationSeconds = _uiState.value.durationSeconds,
                segments = asrProcessor.currentSegments
            )

            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        isRecordingEnded = true,
                        roundRecordId = result.getOrNull() ?: 0
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        errorMessage = "保存失败: ${result.exceptionOrNull()?.message}"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun connectHeadset() {
        headsetManager.scanAndConnect()
    }

    private fun handleVoiceCommand(command: VoiceCommand) {
        when (command) {
            VoiceCommand.NEXT_PATIENT -> {
                asrProcessor.completeSegment()
                segmentCount++
                _uiState.update { it.copy(segmentCount = segmentCount) }
            }
            VoiceCommand.END_RECORDING -> {
                stopRecording()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingCoordinator.release()
    }
}