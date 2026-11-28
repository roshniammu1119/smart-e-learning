package com.example.elearning.ui.planner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudyPlannerViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(StudyPlannerUiState())
    val uiState: StateFlow<StudyPlannerUiState> = _uiState.asStateFlow()

    init {
        loadPlanner()
    }

    fun loadPlanner() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchStudyPlanner()
                if (result.isSuccess) {
                    val p = result.getOrNull()
                    if (p != null) {
                        _uiState.value = p
                    }
                }
            }
        }
    }

    fun onDateSelected(dayNumber: String) {
        _uiState.update { state ->
            val updated = state.dates.map { d ->
                d.copy(isSelected = d.dayNumber == dayNumber)
            }
            state.copy(dates = updated)
        }
    }

    fun onToggleReminder(enabled: Boolean) {
        _uiState.update { it.copy(reminderEnabled = enabled) }
    }

    fun onScheduleSessionClicked() {
        val newSession = StudySession(
            id = System.currentTimeMillis().toString(),
            time = "7:00 PM",
            tag = "UPCOMING",
            title = "Focused Practice Session",
            details = "Course module review · 30 min"
        )
        _uiState.update { it.copy(sessions = it.sessions + newSession) }

        apiClient?.let { client ->
            viewModelScope.launch {
                client.scheduleSession("Today", "7:00 PM", "Focused Practice Session", "Course module review · 30 min")
            }
        }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
