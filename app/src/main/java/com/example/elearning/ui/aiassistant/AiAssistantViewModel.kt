package com.example.elearning.ui.aiassistant

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AiAssistantViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    fun onInputMessageChanged(text: String) {
        _uiState.update { it.copy(inputMessage = text) }
    }

    fun onSendMessage() {
        val msg = _uiState.value.inputMessage.trim()
        if (msg.isNotBlank()) {
            val userMsg = ChatMessage.User(System.currentTimeMillis().toString(), msg)
            _uiState.update { it.copy(messages = it.messages + userMsg, inputMessage = "") }

            apiClient?.let { client ->
                viewModelScope.launch {
                    val result = client.sendAiChat(msg)
                    val reply = result.getOrNull() ?: "Focus on the core learning objective and break problems into structured steps."
                    val aiMsg = ChatMessage.Assistant(
                        id = (System.currentTimeMillis() + 1).toString(),
                        textParagraph1 = reply,
                        featureCallout = "Key Takeaway",
                        needCallout = "Apply this concept in your next practice quiz.",
                        textParagraph2 = "Feel free to ask follow-up questions to explore deeper.",
                        footerInfo = "LearnAI Assistant"
                    )
                    _uiState.update { it.copy(messages = it.messages + aiMsg) }
                }
            }
        }
    }

    fun onQuickPromptClicked(prompt: String) {
        val userMsg = ChatMessage.User(System.currentTimeMillis().toString(), prompt)
        _uiState.update { it.copy(messages = it.messages + userMsg) }

        apiClient?.let { client ->
            viewModelScope.launch {
                val result = client.sendAiChat(prompt)
                val reply = result.getOrNull() ?: "Here is a hint based on your curriculum: relate the problem to user outcomes."
                val aiMsg = ChatMessage.Assistant(
                    id = (System.currentTimeMillis() + 1).toString(),
                    textParagraph1 = reply,
                    featureCallout = "Study Tip",
                    needCallout = "Review lesson notes and summary takeaways.",
                    textParagraph2 = "Would you like another practice drill?",
                    footerInfo = "LearnAI Assistant"
                )
                _uiState.update { it.copy(messages = it.messages + aiMsg) }
            }
        }
    }

    fun askAboutLesson(courseTitle: String, lessonTitle: String) {
        val prompt = "Can you explain the key concepts and practical applications of '$lessonTitle' from the course '$courseTitle'?"
        onQuickPromptClicked(prompt)
    }

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
