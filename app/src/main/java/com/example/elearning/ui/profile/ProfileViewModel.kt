package com.example.elearning.ui.profile

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import com.example.elearning.data.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient(application)
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        val currentUserId = apiClient.getLoggedInUserId()
        if (currentUserId <= 0 && !apiClient.isGuestMode()) {
            _uiState.update { ProfileUiState(userId = -1) }
            return
        }

        apiClient.getCachedProfile(currentUserId)?.let { cached ->
            _uiState.update { it.copy(
                userId = cached.userId,
                fullName = cached.fullName,
                email = cached.email,
                profileDescription = cached.profileDescription,
                learningGoals = cached.learningGoals,
                interests = cached.interests,
                weeklyCommitment = cached.weeklyCommitment,
                personalizationSettings = cached.personalizationSettings,
                learningReminders = cached.learningReminders,
                profilePhoto = cached.profilePhoto
            ) }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = apiClient.fetchProfile(currentUserId)
            result.onSuccess { profile ->
                _uiState.update {
                    it.copy(
                        userId = profile.userId,
                        fullName = profile.fullName,
                        email = profile.email,
                        profileDescription = profile.profileDescription,
                        learningGoals = profile.learningGoals,
                        interests = profile.interests,
                        weeklyCommitment = profile.weeklyCommitment,
                        personalizationSettings = profile.personalizationSettings,
                        learningReminders = profile.learningReminders,
                        profilePhoto = profile.profilePhoto,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage
                    )
                }
            }
        }
    }

    fun onOpenEditProfile() {
        _uiState.update { it.copy(isEditScreenOpen = true, isPicturePickerOpen = false, errorMessage = null, showSuccessSnackbar = null) }
    }

    fun onCloseEditProfile() {
        _uiState.update { it.copy(isEditScreenOpen = false, showDiscardChangesDialog = false, errorMessage = null) }
    }

    fun onOpenPicturePicker() {
        _uiState.update { it.copy(isPicturePickerOpen = true, selectedLocalImageUri = null) }
    }

    fun onClosePicturePicker() {
        _uiState.update { it.copy(isPicturePickerOpen = false, selectedLocalImageUri = null) }
    }

    fun onLocalImageSelected(uri: Uri) {
        _uiState.update { it.copy(selectedLocalImageUri = uri) }
    }

    fun onSaveSelectedImage() {
        val uri = _uiState.value.selectedLocalImageUri ?: return
        val activeUserId = _uiState.value.userId.takeIf { it > 0 } ?: apiClient.getLoggedInUserId()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = apiClient.uploadProfilePhoto(activeUserId, uri)
            result.onSuccess { newPhotoPath ->
                _uiState.update {
                    it.copy(
                        userId = activeUserId,
                        profilePhoto = newPhotoPath,
                        isLoading = false,
                        isPicturePickerOpen = false,
                        selectedLocalImageUri = null,
                        showSuccessSnackbar = "Profile photo updated!"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPicturePickerOpen = false,
                        selectedLocalImageUri = null,
                        errorMessage = err.localizedMessage ?: "Failed to upload photo"
                    )
                }
            }
        }
    }

    fun onRemovePhoto() {
        val activeUserId = _uiState.value.userId.takeIf { it > 0 } ?: apiClient.getLoggedInUserId()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            apiClient.removeProfilePhoto(activeUserId)
            _uiState.update {
                it.copy(
                    userId = activeUserId,
                    profilePhoto = "",
                    isLoading = false,
                    isPicturePickerOpen = false,
                    selectedLocalImageUri = null,
                    showSuccessSnackbar = "Profile photo removed!"
                )
            }
        }
    }

    fun onPromptDiscardChanges() {
        _uiState.update { it.copy(showDiscardChangesDialog = true) }
    }

    fun onDismissDiscardChangesDialog() {
        _uiState.update { it.copy(showDiscardChangesDialog = false) }
    }

    fun onConfirmDiscardChanges() {
        _uiState.update { it.copy(showDiscardChangesDialog = false, isEditScreenOpen = false) }
    }

    fun onSaveProfile(
        fullName: String,
        email: String,
        profileDescription: String,
        learningGoals: String,
        interests: String,
        weeklyCommitment: String,
        personalizationSettings: String,
        learningReminders: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val activeUserId = _uiState.value.userId.takeIf { it > 0 } ?: apiClient.getLoggedInUserId()

            val profileToUpdate = UserProfile(
                userId = activeUserId,
                fullName = fullName,
                email = email,
                profileDescription = profileDescription,
                learningGoals = learningGoals,
                interests = interests,
                weeklyCommitment = weeklyCommitment,
                personalizationSettings = personalizationSettings,
                learningReminders = learningReminders,
                profilePhoto = _uiState.value.profilePhoto
            )

            val result = apiClient.updateProfile(profileToUpdate)
            result.onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        userId = activeUserId,
                        fullName = saved.fullName,
                        email = saved.email,
                        profileDescription = saved.profileDescription,
                        learningGoals = saved.learningGoals,
                        interests = saved.interests,
                        weeklyCommitment = saved.weeklyCommitment,
                        personalizationSettings = saved.personalizationSettings,
                        learningReminders = saved.learningReminders,
                        isLoading = false,
                        isEditScreenOpen = false,
                        showSuccessSnackbar = "Profile updated successfully!",
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        userId = activeUserId,
                        fullName = profileToUpdate.fullName,
                        email = profileToUpdate.email,
                        profileDescription = profileToUpdate.profileDescription,
                        learningGoals = profileToUpdate.learningGoals,
                        interests = profileToUpdate.interests,
                        weeklyCommitment = profileToUpdate.weeklyCommitment,
                        personalizationSettings = profileToUpdate.personalizationSettings,
                        learningReminders = profileToUpdate.learningReminders,
                        isLoading = false,
                        isEditScreenOpen = false,
                        showSuccessSnackbar = "Saved (${error.localizedMessage ?: "Offline"})",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onToggleReminders(enabled: Boolean) {
        _uiState.update { it.copy(learningReminders = enabled) }
        viewModelScope.launch {
            val current = _uiState.value
            val activeUserId = current.userId.takeIf { it > 0 } ?: apiClient.getLoggedInUserId()
            val profile = UserProfile(
                userId = activeUserId,
                fullName = current.fullName,
                email = current.email,
                profileDescription = current.profileDescription,
                learningGoals = current.learningGoals,
                interests = current.interests,
                weeklyCommitment = current.weeklyCommitment,
                personalizationSettings = current.personalizationSettings,
                learningReminders = enabled,
                profilePhoto = current.profilePhoto
            )
            apiClient.updateProfile(profile)
        }
    }

    fun onSignOutClicked() {
        _uiState.update { it.copy(showSignOutDialog = true) }
    }

    fun onDismissSignOutDialog() {
        _uiState.update { it.copy(showSignOutDialog = false) }
    }

    fun onHelpCenterClicked() {
        _uiState.update { it.copy(showHelpCenterDialog = true) }
    }

    fun onDismissHelpCenter() {
        _uiState.update { it.copy(showHelpCenterDialog = false) }
    }

    fun onPrivacyPolicyClicked() {
        _uiState.update { it.copy(showPrivacyPolicyDialog = true) }
    }

    fun onDismissPrivacyPolicy() {
        _uiState.update { it.copy(showPrivacyPolicyDialog = false) }
    }

    fun onAboutClicked() {
        _uiState.update { it.copy(showAboutDialog = true) }
    }

    fun onDismissAbout() {
        _uiState.update { it.copy(showAboutDialog = false) }
    }

    fun onDismissSnackbar() {
        _uiState.update { it.copy(showSuccessSnackbar = null, errorMessage = null) }
    }
}
