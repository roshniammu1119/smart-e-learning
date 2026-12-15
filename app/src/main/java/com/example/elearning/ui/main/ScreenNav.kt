package com.example.elearning.ui.main

sealed class ScreenNav {
    object Main : ScreenNav()
    data class CourseDetails(val courseId: String) : ScreenNav()
    data class TopicLearning(
        val courseId: String,
        val topicId: String = "",
        val initialTab: String = "Flashcards"
    ) : ScreenNav()
    data class Quiz(val courseId: String, val quizId: String = "1") : ScreenNav()
    object Notifications : ScreenNav()
    object Settings : ScreenNav()
    object HelpSupport : ScreenNav()
    object Search : ScreenNav()
    object Achievements : ScreenNav()
    object AiAssistant : ScreenNav()
    object AiRecommendations : ScreenNav()
    object Analytics : ScreenNav()
    object StudyPlanner : ScreenNav()
    object LearningPath : ScreenNav()
    object Skills : ScreenNav()
    data class Curriculum(val courseId: String = "1") : ScreenNav()
    data class LessonNotes(val courseId: String = "1") : ScreenNav()
    data class QuizResults(val courseId: String = "1", val score: Int = 100) : ScreenNav()
}
