package com.example.elearning.ui.home

data class WeeklyActivity(
    val day: String,
    val minutes: Int,
    val heightRatio: Float
)

data class CourseCardData(
    val id: String,
    val title: String,
    val category: String,
    val rating: Float,
    val duration: String,
    val level: String,
    val learnersCount: String = "",
    val progressPercent: Float = 0f,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val nextLesson: String = "",
    val matchText: String = "",
    val isEnrolled: Boolean = false,
    val isBookmarked: Boolean = false,
    val description: String = "",
    val imageUrl: String = ""
)

data class HomeUiState(
    val userName: String = "",
    val userPhoto: String = "",
    val dateString: String = "TODAY'S OVERVIEW",
    val searchQuery: String = "",
    
    // Overall Progress Metrics (User-specific, initialized cleanly at 0 for new accounts)
    val overallProgressPercent: Float = 0f,
    val completedCoursesCount: Int = 0,
    val ongoingCoursesCount: Int = 0,
    val totalLearningHours: Float = 0f,
    val streakDays: Int = 0,
    val dailyMinutesDone: Int = 0,
    val dailyGoalMinutes: Int = 35,

    // Weekly Learning Activity (User-specific)
    val weeklyActivity: List<WeeklyActivity> = listOf(
        WeeklyActivity("Mon", 0, 0f),
        WeeklyActivity("Tue", 0, 0f),
        WeeklyActivity("Wed", 0, 0f),
        WeeklyActivity("Thu", 0, 0f),
        WeeklyActivity("Fri", 0, 0f),
        WeeklyActivity("Sat", 0, 0f),
        WeeklyActivity("Sun", 0, 0f)
    ),

    // Continue Learning (Null when user has not started any course yet)
    val continueLearningCourse: CourseCardData? = null,

    // AI-Based Recommendations
    val aiRecommendations: List<CourseCardData> = listOf(
        CourseCardData(
            id = "ai1",
            title = "Generative AI for Product Designers",
            category = "96% AI MATCH · BASED ON YOUR GOALS",
            rating = 4.9f,
            duration = "4h 45m",
            level = "Intermediate",
            learnersCount = "3.2k learners",
            matchText = "Top recommendation for your career goal"
        ),
        CourseCardData(
            id = "ai2",
            title = "Modern Design Systems in Figma",
            category = "92% AI MATCH · UI/UX SPECIALIZATION",
            rating = 4.8f,
            duration = "6h 15m",
            level = "All Levels",
            learnersCount = "5.1k learners",
            matchText = "Accelerates UI workflow"
        )
    ),

    // Popular Courses
    val popularCourses: List<CourseCardData> = listOf(
        CourseCardData(
            id = "p1",
            title = "Full-Stack Web Development Bootcamp",
            category = "WEB DEV · TRENDING #1",
            rating = 4.8f,
            duration = "14h 30m",
            level = "Beginner",
            learnersCount = "12.4k learners"
        ),
        CourseCardData(
            id = "p2",
            title = "Data Science with Python & Pandas",
            category = "DATA SCIENCE · HIGH RATED",
            rating = 4.9f,
            duration = "9h 20m",
            level = "Intermediate",
            learnersCount = "8.7k learners"
        )
    ),

    // Recently Viewed Courses
    val recentlyViewedCourses: List<CourseCardData> = listOf(
        CourseCardData(
            id = "r1",
            title = "Mobile App Architecture with Kotlin",
            category = "APP DEV",
            rating = 4.7f,
            duration = "7h 10m",
            level = "Advanced",
            learnersCount = "4.3k learners"
        ),
        CourseCardData(
            id = "r2",
            title = "Machine Learning Algorithms A-Z",
            category = "AI & ML",
            rating = 4.8f,
            duration = "11h 00m",
            level = "Intermediate",
            learnersCount = "9.5k learners"
        )
    ),

    val selectedTab: Int = 0
) {
    val dailyProgressPercent: Float get() = (dailyMinutesDone.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
}
