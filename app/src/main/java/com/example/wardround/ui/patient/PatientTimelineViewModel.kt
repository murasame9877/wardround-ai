package com.example.wardround.ui.patient

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.MedicalRecordEntity
import com.example.wardround.data.local.entity.PatientEntity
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

data class PatientTimelineUiState(
    // 患者基本信息
    val patientName: String = "",
    val gender: String = "",
    val birthDate: String = "",
    val medicalRecordNumber: String = "",
    val admissionDiagnosis: String = "",
    val diseaseType: DiseaseType = DiseaseType.CEREBRAL_INFARCTION,
    val bedNumber: String = "",
    val attendingPhysician: String = "",
    val admissionCondition: String = "",
    val medicalRecordFilePath: String = "",
    val medicalRecordFileName: String = "",
    // 编辑模式
    val isEditingPatient: Boolean = false,
    val saveMessage: String? = null,
    // 病程记录
    val records: List<MedicalRecordEntity> = emptyList(),
    val isLoading: Boolean = true,
    // 音频
    val isAudioPlaying: Boolean = false,
    val audioProgress: Float = 0f,
    val audioCurrentTime: String = "00:00",
    val audioTotalTime: String = "00:00"
)

@HiltViewModel
class PatientTimelineViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val patientRepository: PatientRepository,
    private val roundRepository: RoundRepository
) : ViewModel() {

    private val patientId: Long = savedStateHandle.get<Long>("patientId") ?: 0L

    private val _uiState = MutableStateFlow(PatientTimelineUiState())
    val uiState: StateFlow<PatientTimelineUiState> = _uiState.asStateFlow()

    private val audioPlayer = AudioPlayerManager.getInstance()

    private var currentPatient: PatientEntity? = null

    init {
        loadPatientData()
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

    private fun loadPatientData() {
        viewModelScope.launch {
            val patient = patientRepository.getById(patientId)
            currentPatient = patient
            patient?.let {
                val fileName = if (it.medicalRecordFilePath.isNotBlank()) {
                    it.medicalRecordFilePath.substringAfterLast("/")
                } else ""
                _uiState.update { state ->
                    state.copy(
                        patientName = it.name,
                        gender = it.gender,
                        birthDate = it.birthDate,
                        medicalRecordNumber = it.medicalRecordNumber,
                        admissionDiagnosis = it.admissionDiagnosis,
                        diseaseType = it.diseaseType,
                        bedNumber = it.bedNumber,
                        attendingPhysician = it.attendingPhysician,
                        admissionCondition = it.admissionCondition,
                        medicalRecordFilePath = it.medicalRecordFilePath,
                        medicalRecordFileName = fileName
                    )
                }
            }
        }

        viewModelScope.launch {
            roundRepository.getMedicalRecordsByPatient(patientId).collect { records ->
                val sorted = records.sortedByDescending { it.date }
                _uiState.update {
                    it.copy(
                        records = sorted,
                        isLoading = false
                    )
                }
            }
        }
    }

    // ---- 编辑患者信息 ----

    fun toggleEditPatient() {
        val isEditing = !_uiState.value.isEditingPatient
        if (!isEditing) {
            // 退出编辑模式时，重置为原始数据
            currentPatient?.let {
                _uiState.update { state ->
                    state.copy(
                        patientName = it.name,
                        gender = it.gender,
                        birthDate = it.birthDate,
                        medicalRecordNumber = it.medicalRecordNumber,
                        admissionDiagnosis = it.admissionDiagnosis,
                        diseaseType = it.diseaseType,
                        bedNumber = it.bedNumber,
                        attendingPhysician = it.attendingPhysician,
                        admissionCondition = it.admissionCondition,
                        medicalRecordFilePath = it.medicalRecordFilePath,
                        medicalRecordFileName = if (it.medicalRecordFilePath.isNotBlank())
                            it.medicalRecordFilePath.substringAfterLast("/") else ""
                    )
                }
            }
        }
        _uiState.update { it.copy(isEditingPatient = isEditing) }
    }

    fun updatePatientName(value: String) {
        _uiState.update { it.copy(patientName = value) }
    }

    fun updateGender(value: String) {
        _uiState.update { it.copy(gender = value) }
    }

    fun updateBirthDate(value: String) {
        _uiState.update { it.copy(birthDate = value) }
    }

    fun updateMedicalRecordNumber(value: String) {
        _uiState.update { it.copy(medicalRecordNumber = value) }
    }

    fun updateAdmissionDiagnosis(value: String) {
        _uiState.update { it.copy(admissionDiagnosis = value) }
    }

    fun updateDiseaseType(value: DiseaseType) {
        _uiState.update { it.copy(diseaseType = value) }
    }

    fun updateBedNumber(value: String) {
        _uiState.update { it.copy(bedNumber = value) }
    }

    fun updateAttendingPhysician(value: String) {
        _uiState.update { it.copy(attendingPhysician = value) }
    }

    fun updateAdmissionCondition(value: String) {
        _uiState.update { it.copy(admissionCondition = value) }
    }

    fun updateMedicalRecordFilePath(filePath: String, fileName: String) {
        _uiState.update {
            it.copy(
                medicalRecordFilePath = filePath,
                medicalRecordFileName = fileName
            )
        }
    }

    fun savePatient() {
        viewModelScope.launch {
            val patient = currentPatient ?: return@launch
            val state = _uiState.value
            val updated = patient.copy(
                name = state.patientName,
                gender = state.gender,
                birthDate = state.birthDate,
                medicalRecordNumber = state.medicalRecordNumber,
                admissionDiagnosis = state.admissionDiagnosis,
                diseaseType = state.diseaseType,
                bedNumber = state.bedNumber,
                attendingPhysician = state.attendingPhysician,
                admissionCondition = state.admissionCondition,
                medicalRecordFilePath = state.medicalRecordFilePath
            )
            patientRepository.updatePatient(updated)
            currentPatient = updated
            _uiState.update {
                it.copy(
                    isEditingPatient = false,
                    saveMessage = "患者信息已保存"
                )
            }
        }
    }

    fun clearSaveMessage() {
        _uiState.update { it.copy(saveMessage = null) }
    }

    fun deleteMedicalRecord(recordId: Long) {
        viewModelScope.launch {
            roundRepository.deleteMedicalRecord(recordId)
            _uiState.update {
                it.copy(saveMessage = "记录已删除")
            }
        }
    }

    // ---- 音频播放 ----

    fun playAudioForRecord(record: MedicalRecordEntity) {
        viewModelScope.launch {
            val round = roundRepository.getRoundById(record.roundRecordId)
            val audioPath = round?.audioFilePath ?: ""
            if (audioPath.isNotBlank()) {
                audioPlayer.load(audioPath)
                audioPlayer.play()
            }
        }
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