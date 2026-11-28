package com.example.elearning.ui.mylearning

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MyLearningViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(MyLearningUiState())
    val uiState: StateFlow<MyLearningUiState> = _uiState.asStateFlow()

    init {
        loadEnrolledCourses()
    }

    fun loadEnrolledCourses() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchEnrolledCourses(_uiState.value.selectedFilter)
                if (result.isSuccess) {
                    val list = result.getOrNull()
                    if (!list.isNullOrEmpty()) {
                        val inProg = list.count { !it.isCompleted }
                        val comp = list.count { it.isCompleted }
                        val total = list.size
                        val avgProgress = if (total > 0) list.map { it.progressPercent }.average().toFloat() else 0.65f

                        _uiState.update {
                            it.copy(
                                courses = list,
                                totalEnrolledCount = total,
                                inProgressCount = inProg,
                                completedCount = comp,
                                overallCompletionPercent = avgProgress
                            )
                        }
                    }
                }
            }
        }
    }

    fun onFilterSelected(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
        loadEnrolledCourses()
    }

    fun onContinueLessonClicked(courseId: String) {
        // Handled via navigation
    }
}
