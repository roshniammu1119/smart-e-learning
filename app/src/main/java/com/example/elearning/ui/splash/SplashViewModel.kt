package com.example.elearning.ui.splash

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SplashViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient(application)
    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        checkSessionAndNavigate()
    }

    fun checkSessionAndNavigate() {
        viewModelScope.launch {
            val startTime = System.currentTimeMillis()

            if (apiClient.hasActiveSession()) {
                val result = apiClient.validateSession()
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed < 1200L) {
                    delay(1200L - elapsed)
                }

                if (result.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            showSignIn = false,
                            isFinished = true
                        )
                    }
                } else {
                    // Saved session expired or could not be validated
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = false,
                            showSignIn = true,
                            isFinished = true
                        )
                    }
                }
            } else {
                // No saved session: display splash for standard interval then show SignIn directly
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed < 1400L) {
                    delay(1400L - elapsed)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        showSignIn = true,
                        isFinished = true
                    )
                }
            }
        }
    }

    fun showSignInScreen() {
        _uiState.update {
            it.copy(
                isLoading = false,
                isAuthenticated = false,
                showSignIn = true,
                isFinished = true
            )
        }
    }

    fun onGetStartedClicked() {
        if (!_uiState.value.isFinished) {
            _uiState.update { it.copy(isFinished = true) }
        }
    }
}
