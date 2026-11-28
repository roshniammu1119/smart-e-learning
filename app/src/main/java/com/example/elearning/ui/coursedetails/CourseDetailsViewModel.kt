package com.example.elearning.ui.coursedetails

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CourseDetailsViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(CourseDetailsUiState())
    val uiState: StateFlow<CourseDetailsUiState> = _uiState.asStateFlow()
    private var currentCourseId: String = "c1"

    fun loadCourseDetails(courseId: String = "c1") {
        currentCourseId = courseId
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchCourseDetails(courseId)
                if (result.isSuccess) {
                    val details = result.getOrNull()
                    if (details != null) {
                        _uiState.value = details
                    }
                }
            }
        }
    }

    fun onEnrollClicked() {
        _uiState.update { it.copy(isEnrolled = true) }
        apiClient?.let { client ->
            viewModelScope.launch {
                client.enrollInCourse(currentCourseId)
            }
        }
    }

    fun onBookmarkToggled() {
        val newStatus = !_uiState.value.isBookmarked
        _uiState.update { it.copy(isBookmarked = newStatus) }
        apiClient?.let { client ->
            viewModelScope.launch {
                client.bookmarkCourse(currentCourseId, newStatus)
            }
        }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
