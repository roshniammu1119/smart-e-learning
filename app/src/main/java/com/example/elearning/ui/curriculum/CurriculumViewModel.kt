package com.example.elearning.ui.curriculum

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CurriculumViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(CurriculumUiState())
    val uiState: StateFlow<CurriculumUiState> = _uiState.asStateFlow()

    fun loadCurriculum(courseId: String) {
        val targetCourse = courseId.ifEmpty { "c1" }
        _uiState.update { it.copy(isLoading = true, courseId = targetCourse) }

        viewModelScope.launch {
            val result = apiClient?.fetchCurriculum(targetCourse)
            if (result != null && result.isSuccess) {
                val data = result.getOrNull()
                if (data != null && data.modules.isNotEmpty()) {
                    _uiState.value = data.copy(isLoading = false)
                    return@launch
                }
            }

            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun toggleModuleExpansion(moduleId: String) {
        _uiState.update { state ->
            val updated = state.modules.map { m ->
                if (m.id == moduleId) m.copy(isExpanded = !m.isExpanded) else m
            }
            state.copy(modules = updated)
        }
    }

    fun onContinueClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
