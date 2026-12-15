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
        val selected = _uiState.value.selectedOptionId ?: return
        _uiState.update { it.copy(isFinished = true) }
        val client = apiClient
        if (client != null) {
            viewModelScope.launch {
                val res = client.fetchDynamicQuiz(currentCourseId, "", "Beginner")
                val firstQId = res.getOrNull()?.firstOrNull()?.id
                val finalScore = if (firstQId != null) {
                    client.submitDynamicQuiz(
                        courseId = currentCourseId,
                        topicId = "${currentCourseId}_t1",
                        difficulty = "Beginner",
                        answers = mapOf(firstQId to selected)
                    ).getOrNull()?.score ?: 0
                } else {
                    client.submitQuiz(currentCourseId, if (selected.isNotBlank()) 100 else 0)
                        .getOrNull()?.scorePercentage ?: 0
                }
                onComplete(finalScore)
            }
        } else {
            onComplete(100)
        }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
