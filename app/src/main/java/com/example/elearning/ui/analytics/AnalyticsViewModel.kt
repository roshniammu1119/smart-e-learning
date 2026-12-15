package com.example.elearning.ui.analytics

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AnalyticsViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        loadAnalytics()
    }

    fun loadAnalytics() {
        val client = apiClient ?: return
        if (client.getLoggedInUserId() <= 0 || !client.hasActiveSession()) {
            _uiState.value = AnalyticsUiState(selectedFilter = _uiState.value.selectedFilter)
            return
        }
        viewModelScope.launch {
            val result = client.fetchAnalytics(_uiState.value.selectedFilter)
            if (result.isSuccess) {
                val an = result.getOrNull()
                if (an != null) {
                    _uiState.value = an
                }
            }
        }
    }

    fun onFilterSelected(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
        loadAnalytics()
    }

    fun onSkillPerformanceClicked() {
        // Handle skill performance click
    }
}
