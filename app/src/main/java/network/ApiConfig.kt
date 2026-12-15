package com.example.elearning.network

object ApiConfig {

    // =========================================================================
    // DYNAMIC BASE URL: Configurable with fallback support
    // - Active ngrok HTTPS forwarding URL for Device & Emulator
    // - Fallback LAN IP for direct local Wi-Fi testing
    // - Fallback 10.0.2.2 for standard Android Studio Emulator
    // =========================================================================
    const val DEFAULT_NGROK_URL = "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/"
    const val FALLBACK_LAN_URL = "http://172.23.49.230/E_LEARNING_BE/"
    const val FALLBACK_EMULATOR_URL = "http://10.0.2.2/E_LEARNING_BE/"

    @Volatile
    private var customBaseUrl: String? = null

    var BASE_URL: String
        get() {
            val url = customBaseUrl ?: DEFAULT_NGROK_URL
            return if (url.endsWith("/")) url else "$url/"
        }
        set(value) {
            val sanitized = value.trim()
            customBaseUrl = if (sanitized.endsWith("/")) sanitized else "$sanitized/"
        }

    fun setBaseUrl(url: String) {
        BASE_URL = url
    }

    fun resetToDefault() {
        customBaseUrl = null
    }

    fun isCustomUrlConfigured(): Boolean = customBaseUrl != null

    /**
     * Resolves an image path or API relative path to a full URL using the active BASE_URL.
     */
    fun getFullUrl(path: String?): String {
        if (path.isNullOrBlank()) return ""
        val trimmed = path.trim()
        if (trimmed.startsWith("http://") ||
            trimmed.startsWith("https://") ||
            trimmed.startsWith("content://") ||
            trimmed.startsWith("file://")
        ) {
            return trimmed
        }
        return BASE_URL + trimmed.trimStart('/')
    }

    // Auth endpoints
    val SIGNUP_URL: String get() = BASE_URL + "auth/signup.php"
    val LOGIN_URL: String get() = BASE_URL + "auth/login.php"
    val LOGOUT_URL: String get() = BASE_URL + "auth/logout.php"
    val VALIDATE_SESSION_URL: String get() = BASE_URL + "auth/validate_session.php"
    val FORGOT_PASSWORD_URL: String get() = BASE_URL + "auth/forgot_password.php"
    val RESET_PASSWORD_URL: String get() = BASE_URL + "auth/reset_password.php"

    // Profile endpoints
    val PROFILE_FETCH_URL: String get() = BASE_URL + "profile/get_profile.php"
    val PROFILE_EDIT_URL: String get() = BASE_URL + "profile/update_profile.php"
    val PROFILE_UPLOAD_URL: String get() = BASE_URL + "profile/profile_upload.php"

    // Courses & Explore endpoints
    val COURSES_URL: String get() = BASE_URL + "courses/get_courses.php"
    val COURSE_DETAILS_URL: String get() = BASE_URL + "courses/get_course_details.php"
    val BOOKMARK_COURSE_URL: String get() = BASE_URL + "courses/bookmark_course.php"

    // Enrolled Learning endpoints
    val ENROLLED_COURSES_URL: String get() = BASE_URL + "enrollment/get_enrolled_courses.php"
    val ENROLL_COURSE_URL: String get() = BASE_URL + "enrollment/enroll_course.php"
    val UPDATE_PROGRESS_URL: String get() = BASE_URL + "enrollment/update_lesson_progress.php"

    // Interactive AI Learning Module endpoints (Flashcards, Notes, Quizzes, Recommendations)
    val LEARNING_DASHBOARD_URL: String get() = BASE_URL + "learning/dashboard.php"
    val LEARNING_TOPICS_URL: String get() = BASE_URL + "learning/get_topics.php"
    val LEARNING_FLASHCARDS_URL: String get() = BASE_URL + "learning/flashcards.php"
    val LEARNING_NOTES_URL: String get() = BASE_URL + "learning/notes.php"
    val LEARNING_QUIZ_URL: String get() = BASE_URL + "learning/quiz.php"
    val LEARNING_RECOMMENDATIONS_URL: String get() = BASE_URL + "learning/recommendations.php"

    // Lessons endpoints
    val COMPLETE_LESSON_URL: String get() = BASE_URL + "lessons/complete_lesson.php"
    val COURSE_LESSONS_URL: String get() = BASE_URL + "lessons/get_course_lessons.php"

    // Quiz endpoints
    val QUIZ_URL: String get() = BASE_URL + "quiz/get_quiz.php"
    val SUBMIT_QUIZ_URL: String get() = BASE_URL + "quiz/submit_quiz.php"

    // Notifications endpoints
    val NOTIFICATIONS_URL: String get() = BASE_URL + "notifications/get_notifications.php"
    val MARK_NOTIFICATIONS_READ_URL: String get() = BASE_URL + "notifications/mark_read.php"

    // Achievements endpoints
    val ACHIEVEMENTS_URL: String get() = BASE_URL + "achievements/get_achievements.php"

    // Analytics endpoints
    val ANALYTICS_URL: String get() = BASE_URL + "analytics/get_analytics.php"

    // Study Planner endpoints
    val PLANNER_URL: String get() = BASE_URL + "planner/get_planner.php"
    val SCHEDULE_SESSION_URL: String get() = BASE_URL + "planner/schedule_session.php"

    // Lesson Notes endpoints
    val NOTES_URL: String get() = BASE_URL + "notes/get_notes.php"
    val ADD_NOTE_URL: String get() = BASE_URL + "notes/add_note.php"
    val DELETE_NOTE_URL: String get() = BASE_URL + "notes/delete_note.php"

    // Recommendations endpoints
    val RECOMMENDATIONS_URL: String get() = BASE_URL + "recommendations/recommendations.php"
    val GET_RECOMMENDATIONS_URL: String get() = BASE_URL + "recommendations/get_recommendations.php"

    // AI Assistant endpoint
    val AI_CHAT_URL: String get() = BASE_URL + "ai/chat.php"
}
