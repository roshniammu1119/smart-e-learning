package com.example.elearning.ui.profile

import android.net.Uri

data class ProfileUiState(
    val userId: Int = -1,
    val fullName: String = "",
    val email: String = "",
    val profileDescription: String = "",
    val learningGoals: String = "",
    val interests: String = "",
    val weeklyCommitment: String = "4 hours / week",
    val personalizationSettings: String = "Adaptive recommendations on",
    val learningReminders: Boolean = true,
    val profilePhoto: String = "",
    val milestoneTitle: String = "Curious Learner",
    val milestoneSubtitle: String = "Keep learning to earn badges and complete courses",
    val isLoading: Boolean = false,
    val isEditScreenOpen: Boolean = false,
    val isPicturePickerOpen: Boolean = false,
    val selectedLocalImageUri: Uri? = null,
    val showDiscardChangesDialog: Boolean = false,
    val showSignOutDialog: Boolean = false,
    val showHelpCenterDialog: Boolean = false,
    val showPrivacyPolicyDialog: Boolean = false,
    val showAboutDialog: Boolean = false,
    val showSuccessSnackbar: String? = null,
    val errorMessage: String? = null
)
