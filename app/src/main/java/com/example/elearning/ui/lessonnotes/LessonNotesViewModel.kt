package com.example.elearning.ui.lessonnotes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LessonNotesViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(LessonNotesUiState())
    val uiState: StateFlow<LessonNotesUiState> = _uiState.asStateFlow()

    init {
        loadNotes()
    }

    fun loadNotes() {
        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.fetchNotes("c1")
                if (result.isSuccess) {
                    val list = result.getOrNull()
                    if (!list.isNullOrEmpty()) {
                        _uiState.update { it.copy(notes = list) }
                    }
                }
            }
        }
    }

    fun onFilterSelected(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun onNewNoteChanged(text: String) {
        _uiState.update { it.copy(newNoteText = text) }
    }

    fun onAddNoteClicked() {
        val text = _uiState.value.newNoteText.trim()
        if (text.isNotBlank()) {
            val newItem = NoteItem(
                id = System.currentTimeMillis().toString(),
                timestamp = "05:00",
                title = "Lesson Insight",
                content = text
            )
            _uiState.update { it.copy(notes = listOf(newItem) + it.notes, newNoteText = "") }

            apiClient?.let { client ->
                viewModelScope.launch {
                    client.addNote("c1", "Lesson Insight", text)
                }
            }
        }
    }

    fun onNoteClicked(id: String) {
        _uiState.update { it.copy(isFinished = true) }
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
