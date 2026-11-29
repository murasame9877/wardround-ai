package com.example.wardround.ui.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.domain.recording.AsrProcessingEvent
import com.example.wardround.domain.recording.AsrProcessor
import com.example.wardround.domain.recording.AudioSource
import com.example.wardround.domain.recording.PersistenceService
import com.example.wardround.domain.recording.RecordingCoordinator
import com.example.wardround.domain.recording.RecordingState
import com.example.wardround.domain.recording.TranscriptLine
import com.example.wardround.domain.recording.VoiceCommand
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.PhoneMicRecorder
import com.example.wardround.sdk.SystemSpeechRecognizer
import com.example.wardround.sdk.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecordingUiState(
    val headsetState: HeadsetState = HeadsetState(),
    val isRecording: Boolean = false,
    val durationSeconds: Int = 0,
    val segmentCount: Int = 0,
    val transcriptLines: List<TranscriptLine> = emptyList(),
    val partialText: String = "",
    val partialSpeakerId: String? = null,
    val tensionScore: Int = 0,
    val tensionLevel: TensionLevel = TensionLevel.NORMAL,
    val isRecordingEnded: Boolean = false,
    val roundRecordId: Long = 0,
    val isHeadsetReady: Boolean = false,
    val asrStatus: String = "等待连接",
    val asrErrorMessage: String? = null,
    val errorMessage: String? = null,
    val audioSource: AudioSource = AudioSource.PHONE_MIC,
    val hasHeadset: Boolean = false
)

@HiltViewModel
class RecordingViewModel @Inject constructor(
    private val headsetManager: HeadsetManager,
    private val phoneMicRecorder: PhoneMicRecorder,
    private val systemSpeechRecognizer: SystemSpeechRecognizer,
    private val recordingCoordinator: RecordingCoordinator,
    private val asrProcessor: AsrProcessor,
    private val persistenceService: PersistenceService,
    private val ttsManager: TtsManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    private var segmentCount = 0
    private var stopping = false
    private var audioSourceTouched = false
    private var conflictPromptedForSegment = false
    private var lastConflictPromptAt = 0L

    init {
        // 订阅耳机状态
        viewModelScope.launch {
            headsetManager.headsetState.collect { state ->
                val hasHeadset = state.isSppConnected || headsetManager.hasWiredHeadset()
                _uiState.update {
                    it.copy(
                        headsetState = state,
                        isHeadsetReady = state.isSppConnected,
                        hasHeadset = hasHeadset
                    )
                }
                // 耳机断开时自动切回手机麦克风
                if (!hasHeadset && _uiState.value.audioSource == AudioSource.HEADSET) {
                    _uiState.update { it.copy(audioSource = AudioSource.PHONE_MIC) }
                }
                // 已连接耳机时默认使用耳机；用户手动选择过则尊重用户选择
                if (state.isSppConnected && !audioSourceTouched &&
                    _uiState.value.audioSource == AudioSource.PHONE_MIC
                ) {
                    _uiState.update { it.copy(audioSource = AudioSource.HEADSET) }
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

        // 订阅说话人事件，交给 AsrProcessor 绑定到具体句子
        viewModelScope.launch {
            headsetManager.speakerAssignments.collect { assignment ->
                asrProcessor.assignSpeaker(assignment.speakerId, assignment.switched)
            }
        }

        // SDK 语音情绪 / 韵律信号，用于冲突检测评分
        viewModelScope.launch {
            headsetManager.voiceEmotion.collect { emotion ->
                asrProcessor.updateVoiceEmotion(emotion)
            }
        }
        viewModelScope.launch {
            headsetManager.prosody.collect { signal ->
                asrProcessor.updateProsody(signal.speechRate, signal.volume)
            }
        }

        // 订阅 ASR 连接状态
        viewModelScope.launch {
            combine(
                headsetManager.asrStatus,
                phoneMicRecorder.asrStatus,
                systemSpeechRecognizer.asrStatus,
                _uiState.map { it.audioSource }
            ) { headsetAsr, phoneAsr, systemAsr, source ->
                when (source) {
                    AudioSource.HEADSET -> headsetAsr
                    AudioSource.PHONE_MIC -> phoneAsr
                    AudioSource.SYSTEM_SPEECH -> systemAsr
                }
            }.collect { status ->
                _uiState.update { it.copy(asrStatus = status) }
            }
        }

        // 订阅 ASR 错误信息
        viewModelScope.launch {
            combine(
                headsetManager.asrErrorMessage,
                phoneMicRecorder.asrErrorMessage,
                systemSpeechRecognizer.asrErrorMessage,
                _uiState.map { it.audioSource }
            ) { headsetErr, phoneErr, systemErr, source ->
                when (source) {
                    AudioSource.HEADSET -> headsetErr
                    AudioSource.PHONE_MIC -> phoneErr
                    AudioSource.SYSTEM_SPEECH -> systemErr
                }
            }.collect { error ->
                _uiState.update { it.copy(asrErrorMessage = error) }
            }
        }

        // 订阅 ASR 处理事件
        viewModelScope.launch {
            asrProcessor.processingEvents.collect { event ->
                when (event) {
                    is AsrProcessingEvent.TranscriptionUpdate -> {
                        if (event.isFinal) {
                            _uiState.update {
                                it.copy(partialText = "", partialSpeakerId = null)
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    partialText = event.text,
                                    partialSpeakerId = event.speakerId
                                )
                            }
                        }
                    }
                    is AsrProcessingEvent.VoiceCommandDetected -> {
                        handleVoiceCommand(event.command)
                    }
                    is AsrProcessingEvent.ConflictUpdated -> {
                        val result = event.result
                        _uiState.update {
                            it.copy(
                                tensionScore = result.tensionScore,
                                tensionLevel = result.tensionLevel
                            )
                        }
                        if (result.tensionLevel.ordinal >= TensionLevel.SUSPECTED.ordinal) {
                            val now = System.currentTimeMillis()
                            if (!conflictPromptedForSegment && now - lastConflictPromptAt >= 30_000L) {
                                conflictPromptedForSegment = true
                                lastConflictPromptAt = now
                                asrProcessor.muteFor(6_000L)
                                ttsManager.speak(
                                    "注意，检测到患者情绪可能升高，建议先安抚。本次录音仅用于医疗记录。"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectAudioSource(source: AudioSource) {
        audioSourceTouched = true
        _uiState.update { it.copy(audioSource = source) }
    }

    fun startRecording() {
        val result = recordingCoordinator.startRecording(_uiState.value.audioSource)

        if (result.isFailure) {
            _uiState.update { it.copy(errorMessage = result.exceptionOrNull()?.message) }
            return
        }

        segmentCount = 0
        conflictPromptedForSegment = false
        lastConflictPromptAt = 0L

        _uiState.update {
            it.copy(
                isRecording = true,
                segmentCount = 0,
                transcriptLines = emptyList(),
                partialText = "",
                partialSpeakerId = null,
                tensionScore = 0,
                tensionLevel = TensionLevel.NORMAL,
                errorMessage = null
            )
        }
    }

    fun stopRecording() {
        if (stopping || !_uiState.value.isRecording) return
        stopping = true
        recordingCoordinator.stopRecording()

        viewModelScope.launch {
            // 等待 SDK 的最终 ASR 回调，避免停止瞬间丢失最后一句
            delay(900)
            asrProcessor.completeSegment()
            val segments = asrProcessor.currentSegments
            val result = persistenceService.saveRecordingSession(
                pcmFilePath = recordingCoordinator.currentPcmFilePath ?: "",
                durationSeconds = _uiState.value.durationSeconds,
                segments = segments
            )

            if (result.isSuccess) {
                val needReview = segments.size
                if (needReview > 0) {
                    ttsManager.speak("本次查房有 $needReview 位患者信息需要核实。")
                }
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
            stopping = false
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun connectHeadset() {
        headsetManager.scanAndConnect()
    }

    private fun handleVoiceCommand(command: VoiceCommand) {
        android.util.Log.i("RecordingViewModel", "voice command detected: $command")
        when (command) {
            VoiceCommand.NEXT_PATIENT -> {
                asrProcessor.completeSegment()
                segmentCount++
                conflictPromptedForSegment = false
                lastConflictPromptAt = 0L
                _uiState.update { it.copy(segmentCount = segmentCount) }
            }
            VoiceCommand.END_RECORDING -> {
                stopRecording()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingCoordinator.releaseForScreen()
    }
}