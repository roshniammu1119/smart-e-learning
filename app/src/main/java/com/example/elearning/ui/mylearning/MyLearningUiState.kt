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
    val filterTabs: List<String> = listOf("All (5)", "Currently Learning (3)", "Completed (2)"),
    val selectedFilter: String = "All (5)",
    val courses: List<EnrolledCourseData> = listOf(
        EnrolledCourseData(
            id = "en1",
            title = "UX Design Foundations",
            category = "UI/UX DESIGN",
            currentLesson = "Lesson 13: Empathy Mapping & Personas",
            completedLessons = 12,
            totalLessons = 20,
            isCompleted = false,
            lastAccessed = "Today"
        ),
        EnrolledCourseData(
            id = "en2",
            title = "Python Essentials & Automation",
            category = "PROGRAMMING",
            currentLesson = "Lesson 4: Dictionaries and Set Operations",
            completedLessons = 3,
            totalLessons = 12,
            isCompleted = false,
            lastAccessed = "Yesterday"
        ),
        EnrolledCourseData(
            id = "en3",
            title = "Generative AI for Product Designers",
            category = "ARTIFICIAL INTELLIGENCE",
            currentLesson = "Lesson 2: Prompt Engineering & Tooling",
            completedLessons = 1,
            totalLessons = 10,
            isCompleted = false,
            lastAccessed = "3 days ago"
        ),
        EnrolledCourseData(
            id = "en4",
            title = "HTML5 & Modern CSS3 Masterclass",
            category = "WEB DEVELOPMENT",
            currentLesson = "Completed All Modules",
            completedLessons = 15,
            totalLessons = 15,
            isCompleted = true,
            lastAccessed = "Oct 20, 2026"
        ),
        EnrolledCourseData(
            id = "en5",
            title = "Introduction to Graphic Design",
            category = "DESIGN",
            currentLesson = "Completed All Modules",
            completedLessons = 8,
            totalLessons = 8,
            isCompleted = true,
            lastAccessed = "Oct 12, 2026"
        )
    ),
    val overallCompletionPercent: Float = 0.65f,
    val totalEnrolledCount: Int = 5,
    val inProgressCount: Int = 3,
    val completedCount: Int = 2
) {
    val filteredCourses: List<EnrolledCourseData>
        get() = when {
            selectedFilter.startsWith("Currently") -> courses.filter { !it.isCompleted }
            selectedFilter.startsWith("Completed") -> courses.filter { it.isCompleted }
            else -> courses
        }
}
