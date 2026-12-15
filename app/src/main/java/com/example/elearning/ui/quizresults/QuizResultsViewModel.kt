package com.example.elearning.ui.quizresults

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class QuizResultsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(QuizResultsUiState())
    val uiState: StateFlow<QuizResultsUiState> = _uiState.asStateFlow()

    fun setResult(courseId: String, score: Int) {
        val passed = score >= 70
        _uiState.update {
            it.copy(
                scorePercentage = score,
                headline = if (passed) "You're connecting the dots!" else "Review & keep practicing!",
                quizSubtitle = "$courseId · Dynamic Knowledge Check",
                correctCount = if (passed) 4 else 2,
                revisitCount = if (passed) 1 else 3,
                isFinished = false
            )
        }
    }

    fun onContinueLearningClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }

    fun onReviewAllAnswersClicked() {
        // Handle review all answers
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
