package com.example.elearning.ui.settings

data class SettingsUiState(
    val fullName: String = "Learner",
    val email: String = "",
    val profilePhoto: String = "",
    val aiRecommendationsEnabled: Boolean = true,
    val offlineModeEnabled: Boolean = false,
    val learningRemindersEnabled: Boolean = true,
    val streakAlertsEnabled: Boolean = true,
    val difficultyLevel: String = "Intermediate",
    val showSignOutDialog: Boolean = false,
    val showClearCacheDialog: Boolean = false,
    val showPasswordDialog: Boolean = false,
    val infoMessage: String? = null
)
