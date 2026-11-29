package com.example.wardround.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.dao.MedicalRecordDao
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.data.remote.DeepSeekService
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.domain.collab.PatientMatcher
import com.example.wardround.domain.collab.PatientSummaryBuilder
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.HeadsetState
import com.example.wardround.sdk.TtsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val patients: List<PatientEntity> = emptyList(),
    val headsetState: HeadsetState = HeadsetState(),
    val isLoading: Boolean = true,
    val showAddPatientDialog: Boolean = false,
    val addPatientSuccess: Boolean = false,
    val isVoiceQuerying: Boolean = false,
    val voiceStatus: String? = null,
    val navigateToPatientId: Long? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    private val headsetManager: HeadsetManager,
    private val medicalRecordDao: MedicalRecordDao,
    private val deepSeekService: DeepSeekService,
    private val ttsManager: TtsManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            patientRepository.getAllActive().collect { patients ->
                _uiState.update { it.copy(patients = patients, isLoading = false) }
            }
        }
        viewModelScope.launch {
            headsetManager.headsetState.collect { state ->
                _uiState.update { it.copy(headsetState = state) }
            }
        }
        // 必须在主线程调用SDK初始化，但回调中不能做阻塞操作
        headsetManager.initialize()
    }

    fun connectHeadset() {
        viewModelScope.launch {
            headsetManager.scanAndConnect()
        }
    }

    fun showAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = true, addPatientSuccess = false) }
    }

    fun dismissAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = false, addPatientSuccess = false) }
    }

    fun startVoiceQuery() {
        if (_uiState.value.isVoiceQuerying) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isVoiceQuerying = true,
                    voiceStatus = "正在聆听…请对着耳机说出床号或姓名",
                    navigateToPatientId = null
                )
            }
            val heard = headsetManager.listenForQuestion()
            if (heard.isFailure) {
                _uiState.update {
                    it.copy(
                        isVoiceQuerying = false,
                        voiceStatus = heard.exceptionOrNull()?.message ?: "没有听清，请重试"
                    )
                }
                return@launch
            }

            val question = heard.getOrThrow()
            _uiState.update { it.copy(voiceStatus = "正在查病历…") }
            val patients = patientRepository.getAllActiveSync()
            val patient = PatientMatcher.match(question, patients)
            if (patient == null) {
                val msg = "没有找到对应患者，请说出床号或姓名"
                ttsManager.speak(msg)
                _uiState.update { it.copy(isVoiceQuerying = false, voiceStatus = msg) }
                return@launch
            }

            val records = medicalRecordDao.getAllSync()
                .filter { it.patientId == patient.id }
                .sortedByDescending { it.date }
                .take(3)
            val context = PatientSummaryBuilder.buildContext(patient, records)
            val answer = deepSeekService.answerPatientQuestion(question, context)
            val spoken = if (answer.success) answer.content else "查询失败，请稍后再试"
            ttsManager.speak(spoken)
            _uiState.update {
                it.copy(
                    isVoiceQuerying = false,
                    voiceStatus = "已找到 ${patient.bedNumber.ifBlank { "—" }}床 ${patient.name}",
                    navigateToPatientId = patient.id
                )
            }
        }
    }

    fun consumePatientNavigation() {
        _uiState.update { it.copy(navigateToPatientId = null) }
    }

    fun deletePatient(patientId: Long) {
        viewModelScope.launch {
            patientRepository.deactivatePatient(patientId)
        }
    }

    fun addPatient(
        name: String,
        gender: String,
        birthDate: String,
        medicalRecordNumber: String,
        admissionDiagnosis: String,
        diseaseType: DiseaseType,
        bedNumber: String,
        attendingPhysician: String,
        admissionCondition: String,
        medicalRecordFilePath: String = ""
    ) {
        viewModelScope.launch {
            try {
                patientRepository.addPatient(
                    name = name,
                    gender = gender,
                    birthDate = birthDate,
                    medicalRecordNumber = medicalRecordNumber,
                    admissionDiagnosis = admissionDiagnosis,
                    diseaseType = diseaseType,
                    bedNumber = bedNumber,
                    attendingPhysician = attendingPhysician,
                    admissionCondition = admissionCondition,
                    medicalRecordFilePath = medicalRecordFilePath
                )
                _uiState.update { it.copy(addPatientSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(showAddPatientDialog = false) }
            }
        }
    }
}