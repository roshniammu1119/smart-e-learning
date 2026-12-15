package com.example.elearning.ui.mylearning

data class EnrolledCourseData(
    val id: String,
    val title: String,
    val category: String,
    val currentLesson: String,
    val completedLessons: Int,
    val totalLessons: Int,
    val isCompleted: Boolean = false,
    val lastAccessed: String = "2 hours ago",
    val currentLessonId: String = "",
    val thumbnailUrl: String = "",
    val statusText: String = if (isCompleted) "Completed" else "In Progress"
) {
    val progressPercent: Float get() = if (totalLessons > 0) (completedLessons.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f) else 0f
}

data class MyLearningUiState(
    val filterTabs: List<String> = listOf("All (0)", "Currently Learning (0)", "Completed (0)"),
    val selectedFilter: String = "All (0)",
    val courses: List<EnrolledCourseData> = emptyList(),
    val overallCompletionPercent: Float = 0f,
    val totalEnrolledCount: Int = 0,
    val inProgressCount: Int = 0,
    val completedCount: Int = 0
) {
    val filteredCourses: List<EnrolledCourseData>
        get() = when {
            selectedFilter.startsWith("Currently") -> courses.filter { !it.isCompleted }
            selectedFilter.startsWith("Completed") -> courses.filter { it.isCompleted }
            else -> courses
        }
}
