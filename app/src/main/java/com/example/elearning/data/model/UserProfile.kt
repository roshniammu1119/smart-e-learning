package com.example.elearning.data.model

data class UserProfile(
    val userId: Int = -1,
    val fullName: String = "",
    val email: String = "",
    val profileDescription: String = "",
    val learningGoals: String = "",
    val interests: String = "",
    val weeklyCommitment: String = "4 hours / week",
    val personalizationSettings: String = "Adaptive recommendations on",
    val learningReminders: Boolean = true,
    val profilePhoto: String = ""
)
