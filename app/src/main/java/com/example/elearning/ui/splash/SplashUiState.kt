package com.example.elearning.ui.splash

data class SplashUiState(
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
    val isAuthenticated: Boolean = false,
    val showSignIn: Boolean = false
)
