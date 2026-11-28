package com.example.elearning.ui.curriculum

data class LessonItem(
    val id: String,
    val title: String,
    val duration: String,
    val isComplete: Boolean,
    val isCurrent: Boolean
)

data class CurriculumModule(
    val id: String,
    val number: String,
    val title: String,
    val summary: String,
    val isComplete: Boolean,
    val isLocked: Boolean = false,
    val isExpanded: Boolean = false,
    val lessons: List<LessonItem> = emptyList()
)

data class CurriculumUiState(
    val courseId: String = "c1",
    val courseTitle: String = "UI Design Foundations",
    val lessonsComplete: Int = 0,
    val totalLessons: Int = 8,
    val modulesCount: Int = 2,
    val totalDuration: String = "4h 30m total",
    val modules: List<CurriculumModule> = emptyList(),
    val currentLessonTitle: String = "Continue Learning",
    val currentLessonId: String = "",
    val isLoading: Boolean = false,
    val isFinished: Boolean = false
) {
    val progressPercent: Float get() = if (totalLessons > 0) (lessonsComplete.toFloat() / totalLessons.toFloat()).coerceIn(0f, 1f) else 0f
}
