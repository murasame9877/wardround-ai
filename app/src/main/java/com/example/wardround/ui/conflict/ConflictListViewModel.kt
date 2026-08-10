package com.example.wardround.ui.conflict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.ConflictEventEntity
import com.example.wardround.data.local.entity.ConflictStatus
import com.example.wardround.data.repository.ConflictRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConflictListUiState(
    val events: List<ConflictEventEntity> = emptyList(),
    val filterStatus: ConflictStatus? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class ConflictListViewModel @Inject constructor(
    private val conflictRepository: ConflictRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConflictListUiState())
    val uiState: StateFlow<ConflictListUiState> = _uiState.asStateFlow()

    private val _filterStatus = MutableStateFlow<ConflictStatus?>(null)

    init {
        viewModelScope.launch {
            _filterStatus
                .flatMapLatest { status ->
                    if (status == null) {
                        conflictRepository.getAll()
                    } else {
                        conflictRepository.getByStatus(status)
                    }
                }
                .collect { events ->
                    _uiState.update { it.copy(events = events, isLoading = false) }
                }
        }
    }

    fun setFilter(status: ConflictStatus?) {
        _filterStatus.value = status
        _uiState.update { it.copy(filterStatus = status, isLoading = true) }
    }
}