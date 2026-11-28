package com.example.elearning.ui.forgotpassword

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient(application)
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun onSendResetLinkClicked() {
        val email = _uiState.value.email.trim()
        if (email.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Email address is required") }
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid email address") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = apiClient.forgotPassword(email)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isEmailSent = true,
                        successMessage = result.getOrNull() ?: "Reset instructions sent to your email."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isEmailSent = true, // Still allow proceeding to reset password
                        errorMessage = result.exceptionOrNull()?.message
                    )
                }
            }
        }
    }

    fun onNavigateToResetPassword() {
        _uiState.update { it.copy(navigateToResetPassword = true) }
    }

    fun onBackToSignInClicked() {
        _uiState.update { it.copy(navigateBackToSignIn = true) }
    }

    fun resetNavigation() {
        _uiState.update { it.copy(navigateBackToSignIn = false, navigateToResetPassword = false) }
    }

    fun reset() {
        _uiState.value = ForgotPasswordUiState()
    }
}
