package com.example.elearning.ui.analytics

data class ChartBar(
    val day: String,
    val minutes: Int,
    val heightRatio: Float
)

data class AnalyticsUiState(
    val timeFilters: List<String> = listOf("This week", "This month", "All time"),
    val selectedFilter: String = "This week",
    val studyTimeText: String = "0h 0m",
    val studyTimeSubtext: String = "Study time this week\nNo activity recorded yet",
    val streakDaysText: String = "0 days",
    val streakSubtext: String = "Current learning streak\nStart today to begin",
    val chartTitle: String = "Your week in minutes",
    val chartDateRange: String = "THIS WEEK",
    val chartBars: List<ChartBar> = listOf(
        ChartBar("M", 0, 0f),
        ChartBar("T", 0, 0f),
        ChartBar("W", 0, 0f),
        ChartBar("T", 0, 0f),
        ChartBar("F", 0, 0f),
        ChartBar("S", 0, 0f),
        ChartBar("S", 0, 0f)
    ),
    val weeklyGoalText: String = "Weekly goal · 0.0h / 4.0h",
    val weeklyGoalPercent: Int = 0,
    val coursesCompletedText: String = "0",
    val coursesCompletedSubtext: String = "Courses completed\nAcross your learning journey",
    val accuracyText: String = "0%",
    val accuracySubtext: String = "Average quiz accuracy\nNo quizzes taken yet",
    val insightTitle: String = "Ready when you are.",
    val insightBody: String = "Complete flashcards, notes, or quizzes to track your personal progress.",
    val skillPerformanceText: String = "See your skill performance →"
) {
    val goalProgress: Float get() = (weeklyGoalPercent.toFloat() / 100f).coerceIn(0f, 1f)
}
