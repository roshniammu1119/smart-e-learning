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
        val client = apiClient ?: return
        if (client.getLoggedInUserId() <= 0 || !client.hasActiveSession()) {
            _uiState.value = MyLearningUiState()
            return
        }

        viewModelScope.launch {
            val result = client.fetchEnrolledCourses("All")
            if (result.isSuccess) {
                val list = result.getOrNull().orEmpty()
                val inProg = list.count { !it.isCompleted }
                val comp = list.count { it.isCompleted }
                val total = list.size
                val avgProgress = if (total > 0) list.map { it.progressPercent }.average().toFloat() else 0f
                val tabs = listOf("All ($total)", "Currently Learning ($inProg)", "Completed ($comp)")
                val curSel = _uiState.value.selectedFilter
                val matchedTab = when {
                    curSel.startsWith("Currently") -> tabs[1]
                    curSel.startsWith("Completed") -> tabs[2]
                    else -> tabs[0]
                }

                _uiState.update {
                    it.copy(
                        filterTabs = tabs,
                        selectedFilter = matchedTab,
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

    fun onFilterSelected(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onContinueLessonClicked(courseId: String) {
        // Handled via navigation
    }
}
