package com.example.elearning.ui.quiz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QuizViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()
    private var currentCourseId: String = "c1"

    fun loadQuiz(courseId: String = "c1") {
        currentCourseId = courseId
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchQuiz(courseId)
                if (result.isSuccess) {
                    val q = result.getOrNull()
                    if (q != null) {
                        _uiState.value = q
                    }
                }
            }
        }
    }

    fun onOptionSelected(id: String) {
        _uiState.update { it.copy(selectedOptionId = id) }
    }

    fun onSubmitAnswerClicked(onComplete: (score: Int) -> Unit = {}) {
        val selected = _uiState.value.selectedOptionId
        if (selected != null) {
            val score = if (selected == "B") 100 else 75
            _uiState.update { it.copy(isFinished = true) }
            apiClient?.let { client ->
                viewModelScope.launch {
                    client.submitQuiz(currentCourseId, score)
                }
            }
            onComplete(score)
        }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
