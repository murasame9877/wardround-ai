package com.example.wardround.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.sdk.HeadsetManager
import com.example.wardround.sdk.HeadsetState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val patients: List<PatientEntity> = emptyList(),
    val headsetState: HeadsetState = HeadsetState(),
    val isLoading: Boolean = true,
    val showAddPatientDialog: Boolean = false,
    val addPatientSuccess: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val patientRepository: PatientRepository,
    private val headsetManager: HeadsetManager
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