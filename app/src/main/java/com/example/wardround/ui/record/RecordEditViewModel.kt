package com.example.wardround.ui.record

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.MedicalRecordEntity
import com.example.wardround.data.local.entity.RecordStatus
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.data.repository.RoundRepository
import com.example.wardround.util.AudioPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecordEditUiState(
    val recordId: Long = 0,
    val date: String = "",
    val patientName: String = "",
    val diseaseType: String = "",
    val status: RecordStatus = RecordStatus.DRAFT,
    val generalCondition: String = "",
    val chiefComplaintChange: String = "",
    val physicalExam: String = "",
    val auxiliaryExam: String = "",
    val locationDiagnosis: String = "",
    val qualitativeDiagnosis: String = "",
    val differentialDiagnosis: String = "",
    val rehabGoal: String = "",
    val superiorOpinion: String = "",
    val isLoading: Boolean = true,
    val isAudioPlaying: Boolean = false,
    val audioProgress: Float = 0f,
    val audioCurrentTime: String = "00:00",
    val audioTotalTime: String = "00:00",
    val hasAudioFile: Boolean = false,
    val saveMessage: String? = null  // 保存/归档反馈消息
)

@HiltViewModel
class RecordEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val roundRepository: RoundRepository,
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val medicalRecordId: Long = savedStateHandle.get<Long>("medicalRecordId") ?: 0L

    private val _uiState = MutableStateFlow(RecordEditUiState())
    val uiState: StateFlow<RecordEditUiState> = _uiState.asStateFlow()

    private var currentRecord: MedicalRecordEntity? = null
    private val audioPlayer = AudioPlayerManager.getInstance()

    init {
        loadRecord()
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

    private fun loadRecord() {
        viewModelScope.launch {
            val record = roundRepository.getMedicalRecordById(medicalRecordId)
            if (record == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            currentRecord = record

            val patient = patientRepository.getById(record.patientId)

            // 加载音频文件路径
            val round = roundRepository.getRoundById(record.roundRecordId)
            val audioPath = round?.audioFilePath ?: ""
            if (audioPath.isNotBlank()) {
                audioPlayer.load(audioPath)
            }

            _uiState.update {
                it.copy(
                    recordId = record.id,
                    date = record.date,
                    patientName = patient?.name ?: "",
                    diseaseType = record.diseaseType.displayName,
                    status = record.status,
                    generalCondition = record.generalCondition,
                    chiefComplaintChange = record.chiefComplaintChange,
                    physicalExam = record.physicalExam,
                    auxiliaryExam = record.auxiliaryExam,
                    locationDiagnosis = record.locationDiagnosis,
                    qualitativeDiagnosis = record.qualitativeDiagnosis,
                    differentialDiagnosis = record.differentialDiagnosis,
                    rehabGoal = record.rehabGoal,
                    superiorOpinion = record.superiorOpinion,
                    isLoading = false,
                    hasAudioFile = audioPath.isNotBlank()
                )
            }
        }
    }

    fun onGeneralConditionChange(value: String) {
        _uiState.update { it.copy(generalCondition = value) }
    }

    fun onChiefComplaintChange(value: String) {
        _uiState.update { it.copy(chiefComplaintChange = value) }
    }

    fun onPhysicalExamChange(value: String) {
        _uiState.update { it.copy(physicalExam = value) }
    }

    fun onAuxiliaryExamChange(value: String) {
        _uiState.update { it.copy(auxiliaryExam = value) }
    }

    fun onLocationDiagnosisChange(value: String) {
        _uiState.update { it.copy(locationDiagnosis = value) }
    }

    fun onQualitativeDiagnosisChange(value: String) {
        _uiState.update { it.copy(qualitativeDiagnosis = value) }
    }

    fun onDifferentialDiagnosisChange(value: String) {
        _uiState.update { it.copy(differentialDiagnosis = value) }
    }

    fun onRehabGoalChange(value: String) {
        _uiState.update { it.copy(rehabGoal = value) }
    }

    fun onSuperiorOpinionChange(value: String) {
        _uiState.update { it.copy(superiorOpinion = value) }
    }

    fun saveDraft() {
        viewModelScope.launch {
            val record = currentRecord ?: run {
                _uiState.update { it.copy(saveMessage = "记录数据异常，请返回重试") }
                return@launch
            }
            val updated = record.copy(
                generalCondition = _uiState.value.generalCondition,
                chiefComplaintChange = _uiState.value.chiefComplaintChange,
                physicalExam = _uiState.value.physicalExam,
                auxiliaryExam = _uiState.value.auxiliaryExam,
                locationDiagnosis = _uiState.value.locationDiagnosis,
                qualitativeDiagnosis = _uiState.value.qualitativeDiagnosis,
                differentialDiagnosis = _uiState.value.differentialDiagnosis,
                rehabGoal = _uiState.value.rehabGoal,
                superiorOpinion = _uiState.value.superiorOpinion,
                status = RecordStatus.EDITED
            )
            roundRepository.updateMedicalRecord(updated)
            currentRecord = updated
            _uiState.update {
                it.copy(
                    status = RecordStatus.EDITED,
                    saveMessage = "草稿已保存"
                )
            }
        }
    }

    fun confirmAndArchive() {
        viewModelScope.launch {
            val record = currentRecord ?: run {
                _uiState.update { it.copy(saveMessage = "记录数据异常，请返回重试") }
                return@launch
            }
            val updated = record.copy(
                generalCondition = _uiState.value.generalCondition,
                chiefComplaintChange = _uiState.value.chiefComplaintChange,
                physicalExam = _uiState.value.physicalExam,
                auxiliaryExam = _uiState.value.auxiliaryExam,
                locationDiagnosis = _uiState.value.locationDiagnosis,
                qualitativeDiagnosis = _uiState.value.qualitativeDiagnosis,
                differentialDiagnosis = _uiState.value.differentialDiagnosis,
                rehabGoal = _uiState.value.rehabGoal,
                superiorOpinion = _uiState.value.superiorOpinion,
                status = RecordStatus.CONFIRMED
            )
            roundRepository.updateMedicalRecord(updated)
            currentRecord = updated
            _uiState.update {
                it.copy(
                    status = RecordStatus.CONFIRMED,
                    saveMessage = "已确认归档"
                )
            }
        }
    }

    fun clearSaveMessage() {
        _uiState.update { it.copy(saveMessage = null) }
    }

    fun toggleAudioPlayback() {
        audioPlayer.toggle()
    }

    fun seekAudio(progress: Float) {
        audioPlayer.seekTo(progress)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}