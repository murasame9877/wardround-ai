package com.example.wardround.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.PatientEntity
import com.example.wardround.data.local.entity.TranscriptSegmentEntity
import com.example.wardround.data.local.entity.TensionLevel
import com.example.wardround.data.repository.PatientRepository
import com.example.wardround.data.repository.RoundRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CalendarUiState(
    val dates: List<String> = emptyList(),
    val selectedDate: String? = null,
    val patientGroups: List<PatientDayGroup> = emptyList(),
    val unmatchedSegments: List<TranscriptSegmentEntity> = emptyList(),
    val isLoading: Boolean = true
)

data class PatientDayGroup(
    val patient: PatientEntity,
    val segments: List<TranscriptSegmentEntity>,
    val totalDuration: Int,
    val hasConflict: Boolean,
    val audioFilePath: String,
    val roundRecordIds: Set<Long> = emptySet()
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val roundRepository: RoundRepository,
    private val patientRepository: PatientRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            roundRepository.getAllDates().collect { dates ->
                _uiState.update { it.copy(dates = dates.sortedDescending(), isLoading = false) }
            }
        }
    }

    fun selectDate(date: String) {
        _uiState.update { it.copy(selectedDate = date, patientGroups = emptyList(), unmatchedSegments = emptyList()) }
        viewModelScope.launch {
            // 获取该日期的所有分段
            val segments = roundRepository.getSegmentsByDate(date)

            // 获取该日期的所有Round（获取音频路径）
            val rounds = roundRepository.getByDateSync(date)
            val roundMap = rounds.associateBy { it.id }

            // 按patientId分组
            val matchedSegments = segments.filter { it.isMatched && it.patientId != null && it.patientId != 0L }
            val unmatched = segments.filter { !it.isMatched || it.patientId == null || it.patientId == 0L }

            val groupedByPatient = matchedSegments.groupBy { it.patientId!! }

            val groups = groupedByPatient.mapNotNull { (patientId, patientSegments) ->
                val patient = patientRepository.getById(patientId) ?: return@mapNotNull null
                val totalDuration = patientSegments.sumOf { (it.endTimeSeconds - it.beginTimeSeconds).toInt() }
                val hasConflict = patientSegments.any {
                    it.tensionLevel == TensionLevel.SUSPECTED || it.tensionLevel == TensionLevel.SEVERE
                }
                // 获取音频文件路径（从第一个segment的round中）
                val audioPath = roundMap[patientSegments.first().roundRecordId]?.audioFilePath ?: ""

                PatientDayGroup(
                    patient = patient,
                    segments = patientSegments,
                    totalDuration = totalDuration,
                    hasConflict = hasConflict,
                    audioFilePath = audioPath,
                    roundRecordIds = patientSegments.map { it.roundRecordId }.toSet()
                )
            }.sortedBy { it.patient.bedNumber }

            _uiState.update {
                it.copy(
                    patientGroups = groups,
                    unmatchedSegments = unmatched
                )
            }
        }
    }

    fun deleteRound(roundRecordId: Long) {
        viewModelScope.launch {
            val round = roundRepository.getRoundById(roundRecordId) ?: return@launch
            roundRepository.deleteRound(round)
            // 重新加载当前日期
            _uiState.value.selectedDate?.let { selectDate(it) }
        }
    }
}