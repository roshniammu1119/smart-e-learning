package com.example.elearning.ui.achievements

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AchievementsViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(AchievementsUiState())
    val uiState: StateFlow<AchievementsUiState> = _uiState.asStateFlow()

    init {
        loadAchievements()
    }

    fun loadAchievements() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchAchievements()
                if (result.isSuccess) {
                    val ach = result.getOrNull()
                    if (ach != null) {
                        _uiState.value = ach
                    }
                }
            }
        }
    }

    fun updateRecipientName(name: String) {
        if (name.isNotBlank()) {
            _uiState.update { it.copy(recipientName = name) }
        }
    }

    fun onDownloadPdfClicked() {
        // Handle download PDF
    }

    fun onShareClicked() {
        // Handle share
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
