package com.example.wardround.ui.template

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wardround.data.local.entity.DiseaseType
import com.example.wardround.data.local.entity.MedicalTemplateEntity
import com.example.wardround.data.repository.MedicalTemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TemplateManagerUiState(
    val templates: List<MedicalTemplateEntity> = emptyList(),
    val isLoading: Boolean = true,
    val showEditDialog: Boolean = false,
    val editingTemplate: MedicalTemplateEntity? = null,
    val snackbarMessage: String? = null
)

@HiltViewModel
class TemplateManagerViewModel @Inject constructor(
    private val repository: MedicalTemplateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TemplateManagerUiState())
    val uiState: StateFlow<TemplateManagerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initPresetTemplates()
            repository.getAll().collect { templates ->
                _uiState.update { it.copy(templates = templates, isLoading = false) }
            }
        }
    }

    // ---- 导入预置模板 ----

    fun importPresets() {
        viewModelScope.launch {
            repository.initPresetTemplates()
            _uiState.update { it.copy(snackbarMessage = "预置模板已导入") }
        }
    }

    // ---- 新建/编辑模板 ----

    fun showCreateDialog() {
        _uiState.update { it.copy(showEditDialog = true, editingTemplate = null) }
    }

    fun showEditDialog(template: MedicalTemplateEntity) {
        _uiState.update { it.copy(showEditDialog = true, editingTemplate = template) }
    }

    fun dismissEditDialog() {
        _uiState.update { it.copy(showEditDialog = false, editingTemplate = null) }
    }

    fun saveTemplate(name: String, diseaseType: DiseaseType, content: String) {
        viewModelScope.launch {
            val existingFields = _uiState.value.editingTemplate?.fieldNames ?: ""
            val template = MedicalTemplateEntity(
                id = _uiState.value.editingTemplate?.id ?: 0,
                name = name,
                diseaseType = diseaseType,
                fieldNames = existingFields,
                templateContent = content,
                isPreset = false
            )
            if (template.id == 0L) {
                repository.save(template)
            } else {
                repository.update(template)
            }
            _uiState.update { it.copy(showEditDialog = false, editingTemplate = null, snackbarMessage = "模板已保存") }
        }
    }

    // ---- 删除模板 ----

    fun deleteTemplate(template: MedicalTemplateEntity) {
        viewModelScope.launch {
            if (template.isPreset) {
                _uiState.update { it.copy(snackbarMessage = "预置模板不可删除") }
                return@launch
            }
            repository.delete(template)
            _uiState.update { it.copy(snackbarMessage = "模板已删除") }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}