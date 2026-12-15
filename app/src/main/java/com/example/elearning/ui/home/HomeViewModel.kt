package com.example.elearning.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient(application)
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadUserData()
    }

    fun loadUserData() {
        val userId = apiClient.getLoggedInUserId()
        if (userId <= 0 || !apiClient.hasActiveSession()) {
            _uiState.update {
                HomeUiState(
                    userName = if (apiClient.isGuestMode()) "Guest" else "",
                    userPhoto = "",
                    selectedTab = it.selectedTab
                )
            }
            return
        }

        apiClient.getCachedProfile(userId)?.let { cached ->
            _uiState.update {
                it.copy(
                    userName = cached.fullName.split(" ").firstOrNull() ?: cached.fullName,
                    userPhoto = cached.profilePhoto
                )
            }
        }

        viewModelScope.launch {
            apiClient.fetchProfile(userId).onSuccess { profile ->
                _uiState.update {
                    it.copy(
                        userName = profile.fullName.split(" ").firstOrNull() ?: profile.fullName,
                        userPhoto = profile.profilePhoto
                    )
                }
            }

            // Load strict per-user progress, streaks, daily minutes, weekly activity, and Continue Learning
            apiClient.fetchHomeDashboard().onSuccess { dash ->
                _uiState.update {
                    it.copy(
                        overallProgressPercent = dash.overallProgressPercent,
                        completedCoursesCount = dash.completedCoursesCount,
                        ongoingCoursesCount = dash.ongoingCoursesCount,
                        totalLearningHours = dash.totalLearningHours,
                        streakDays = dash.streakDays,
                        dailyMinutesDone = dash.dailyMinutesDone,
                        dailyGoalMinutes = dash.dailyGoalMinutes,
                        weeklyActivity = dash.weeklyActivity,
                        continueLearningCourse = dash.continueLearningCourse
                    )
                }
            }

            // Load personalized AI recommendations for this specific user
            apiClient.fetchRecommendations(userId).onSuccess { recs ->
                if (recs.isNotEmpty()) {
                    _uiState.update { it.copy(aiRecommendations = recs) }
                }
            }
        }
    }

    fun updateUser(name: String, photo: String) {
        _uiState.update {
            it.copy(
                userName = name.split(" ").firstOrNull() ?: name,
                userPhoto = photo
            )
        }
    }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}
