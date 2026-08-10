package com.example.wardround.ui.conflict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.data.repository.ConflictRepository
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.data.repository.RoundRepository
import com.example.wardround.util.AudioPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConflictDetailUiState(
    val event: ConflictEventEntity? = null,
    val segment: TranscriptSegmentEntity? = null,
    val patientName: String = "",
    val isLoading: Boolean = true,
    val isAudioPlaying: Boolean = false,
    val audioProgress: Float = 0f,
    val audioCurrentTime: String = "00:00",
    val audioTotalTime: String = "00:00"
)

@HiltViewModel
class ConflictDetailViewModel @Inject constructor(
    private val conflictRepository: ConflictRepository,
    private val roundRepository: RoundRepository,
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConflictDetailUiState())
    val uiState: StateFlow<ConflictDetailUiState> = _uiState.asStateFlow()

    private val _statusMessage = MutableSharedFlow<String>()
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    private val audioPlayer = AudioPlayerManager.getInstance()

    init {
        observeAudioState()
    }

    private fun observeAudioState() {
        viewModelScope.launch {
            audioPlayer.state.collect { playerState ->
                _uiState.update {
                    it.copy(
                        isAudioPlaying = playerState.isPlaying,
                        audioProgress = playerState.progress,
                        audioCurrentTime = playerState.currentTime,
                        audioTotalTime = playerState.totalTime
                    )
                }
            }
        }
    }

    fun loadEvent(eventId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val event = conflictRepository.getById(eventId)
            if (event == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            val segment = roundRepository.getSegmentsByRound(event.roundRecordId)
                .find { it.id == event.segmentId }

            var patientName = ""
            event.patientId?.let { pid ->
                patientName = patientRepository.getById(pid)?.name ?: ""
            }

            // 加载音频文件（从冲突片段开始播放）
            val round = roundRepository.getRoundById(event.roundRecordId)
            val audioPath = round?.audioFilePath ?: ""
            val startTime = segment?.beginTimeSeconds ?: 0f
            if (audioPath.isNotBlank()) {
                audioPlayer.load(audioPath, startTime)
            }

            _uiState.update {
                it.copy(
                    event = event,
                    segment = segment,
                    patientName = patientName,
                    isLoading = false
                )
            }
        }
    }

    fun confirmConflict() {
        val event = _uiState.value.event ?: return
        if (event.conflictStatus == ConflictStatus.CONFIRMED) return
        viewModelScope.launch {
            conflictRepository.updateStatus(event.id, ConflictStatus.CONFIRMED)
            _uiState.update { it.copy(event = event.copy(conflictStatus = ConflictStatus.CONFIRMED)) }
            _statusMessage.emit("已归档为已确认冲突")
        }
    }

    fun ignoreConflict() {
        val event = _uiState.value.event ?: return
        if (event.conflictStatus == ConflictStatus.IGNORED) return
        viewModelScope.launch {
            conflictRepository.updateStatus(event.id, ConflictStatus.IGNORED)
            _uiState.update { it.copy(event = event.copy(conflictStatus = ConflictStatus.IGNORED)) }
            _statusMessage.emit("已标记为误报忽略")
        }
    }

    fun togglePlayPause() {
        audioPlayer.toggle()
    }

    fun seekTo(progress: Float) {
        audioPlayer.seekTo(progress)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}