







package com.example.elearning.ui.explore

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ExploreViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var masterCourseList: List<CourseExploreItem> = _uiState.value.courses
    private var searchJob: Job? = null

    init {
        loadCourses()
    }

    fun loadCourses() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val uid = client.getLoggedInUserId()

                // 1. Fetch user-specific personalized recommendations from MySQL engine
                val recResult = client.fetchPersonalizedExploreCourses(uid)
                val personalized = recResult.getOrNull().orEmpty()

                // 2. Fetch full catalog
                val result = client.fetchCourses("All", "")
                if (result.isSuccess) {
                    val list = result.getOrNull()
                    if (!list.isNullOrEmpty()) {
                        val personalizedMap = personalized.associateBy { it.id }
                        val updatedList = list.map { course ->
                            val matched = personalizedMap[course.id]
                            if (matched != null) {
                                course.copy(
                                    isRecommended = true,
                                    matchReason = matched.matchReason,
                                    imageUrl = matched.imageUrl.ifEmpty { course.imageUrl }
                                )
                            } else {
                                course
                            }
                        }.sortedByDescending { if (it.isRecommended) 1 else 0 }

                        masterCourseList = updatedList
                        _uiState.update { state ->
                            state.copy(
                                courses = updatedList,
                                personalizedCourses = personalized
                            )
                        }
                    }
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }

        searchJob?.cancel()
        apiClient?.let { client ->
            searchJob = viewModelScope.launch {
                delay(300)
                val result = client.fetchCourses(_uiState.value.selectedCategory, query)
                if (result.isSuccess) {
                    val list = result.getOrNull()
                    if (!list.isNullOrEmpty()) {
                        val existingIds = masterCourseList.map { it.id }.toSet()
                        val newItems = list.filter { it.id !in existingIds }
                        if (newItems.isNotEmpty()) {
                            masterCourseList = masterCourseList + newItems
                            _uiState.update { it.copy(courses = masterCourseList) }
                        }
                    }
                }
            }
        }
    }

    fun onClearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "") }
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }

        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchCourses(category, _uiState.value.searchQuery)
                if (result.isSuccess) {
                    val list = result.getOrNull()
                    if (!list.isNullOrEmpty()) {
                        val existingIds = masterCourseList.map { it.id }.toSet()
                        val newItems = list.filter { it.id !in existingIds }
                        if (newItems.isNotEmpty()) {
                            masterCourseList = masterCourseList + newItems
                            _uiState.update { it.copy(courses = masterCourseList) }
                        }
                    }
                }
            }
        }
    }

    fun onCourseBookmarkToggled(courseId: String) {
        val course = _uiState.value.courses.find { it.id == courseId }
        val newBookmarked = !(course?.isBookmarked ?: false)

        _uiState.update { state ->
            val updated = state.courses.map { c ->
                if (c.id == courseId) c.copy(isBookmarked = newBookmarked) else c
            }
            masterCourseList = updated
            state.copy(courses = updated)
        }

        apiClient?.let { client ->
            viewModelScope.launch {
                client.bookmarkCourse(courseId, newBookmarked)
            }
        }
    }

    fun onEnrollClicked(courseId: String) {
        _uiState.update { state ->
            val newEnrolled = state.enrolledCourseIds + courseId
            val updated = state.courses.map { c ->
                if (c.id == courseId) c.copy(isEnrolled = true) else c
            }
            masterCourseList = updated
            state.copy(courses = updated, enrolledCourseIds = newEnrolled)
        }

        apiClient?.let { client ->
            viewModelScope.launch {
                client.enrollInCourse(courseId)
            }
        }
    }
}
