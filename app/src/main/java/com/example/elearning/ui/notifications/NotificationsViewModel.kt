package com.example.elearning.ui.notifications

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NotificationsViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchNotifications(_uiState.value.selectedFilter)
                if (result.isSuccess) {
                    val notifs = result.getOrNull()
                    if (notifs != null && notifs.sections.isNotEmpty()) {
                        _uiState.value = notifs
                    }
                }
            }
        }
    }

    fun onFilterSelected(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
        loadNotifications()
    }

    fun onMarkAllReadClicked() {
        _uiState.update { state ->
            val updatedSections = state.sections.map { section ->
                section.copy(items = section.items.map { it.copy(isUnread = false) })
            }
            state.copy(sections = updatedSections)
        }
        apiClient?.let { client ->
            viewModelScope.launch {
                client.markAllNotificationsRead()
            }
        }
    }

    fun onNotificationClicked(id: String) {
        _uiState.update { state ->
            val updatedSections = state.sections.map { section ->
                section.copy(items = section.items.map { if (it.id == id) it.copy(isUnread = false) else it })
            }
            state.copy(sections = updatedSections)
        }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
