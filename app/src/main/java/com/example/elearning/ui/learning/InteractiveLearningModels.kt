package com.example.elearning.ui.learning

data class LearningTopicItem(
    val id: String,
    val courseId: String,
    val subject: String,
    val topicName: String,
    val subtopicName: String,
    val difficultyLevel: String,
    val orderIndex: Int,
    val masteryStatus: String = "not_started",
    val latestQuizScore: Int? = null,
    val flashcardsKnown: Int = 0,
    val flashcardsNeedReview: Int = 0
)

data class FlashcardItem(
    val id: Int,
    val courseId: String,
    val topicId: String,
    val difficultyLevel: String,
    val frontQuestion: String,
    val conceptTag: String,
    val backAnswer: String,
    val explanation: String,
    val importantPoints: List<String> = emptyList(),
    val exampleText: String = "",
    val userStatus: String = "unseen",
    val isBookmarked: Boolean = false
)

data class StructuredNoteData(
    val id: Int = 0,
    val title: String = "",
    val difficultyLevel: String = "Beginner",
    val introduction: String = "",
    val objectives: List<String> = emptyList(),
    val concepts: List<Pair<String, String>> = emptyList(),
    val detailedExplanation: String = "",
    val definitions: List<Triple<String, String, String>> = emptyList(),
    val examples: List<Triple<String, String, String>> = emptyList(),
    val importantPoints: List<String> = emptyList(),
    val summary: String = "",
    val practiceQuestions: List<Pair<String, String>> = emptyList(),
    val isSaved: Boolean = false,
    val isBookmarked: Boolean = false,
    val datasetSource: String = ""
)

data class SavedNoteSummary(
    val id: Int,
    val courseId: String,
    val courseTitle: String,
    val topicId: String,
    val subtopicName: String,
    val difficultyLevel: String,
    val title: String
)

data class DynamicQuizQuestionItem(
    val id: Int,
    val questionType: String,
    val difficultyLevel: String,
    val questionText: String,
    val options: List<String> = emptyList(),
    val explanation: String = ""
)

data class TopicQuizEvaluationItem(
    val questionId: Int,
    val questionType: String,
    val questionText: String,
    val userAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val explanation: String
)

data class TopicQuizResultData(
    val score: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val passed: Boolean,
    val message: String,
    val recommendedDifficulty: String,
    val evaluations: List<TopicQuizEvaluationItem> = emptyList(),
    val nextRecommendation: TopicRecommendationUi? = null
)

data class TopicRecommendationUi(
    val courseId: String,
    val courseTitle: String,
    val topicId: String,
    val topicName: String,
    val recommendationType: String,
    val recommendedAction: String,
    val recommendedDifficulty: String,
    val reason: String
)

data class CourseTopicsFetchResult(
    val courseTitle: String,
    val recommendedDifficulty: String,
    val masteryPercent: Int,
    val recommendedNextTopicId: String? = null,
    val topics: List<LearningTopicItem> = emptyList()
)

data class FlashcardsFetchResult(
    val flashcards: List<FlashcardItem>,
    val slmConfigured: Boolean = false,
    val slmModel: String = "",
    val datasetSource: String = ""
)

data class QuizFetchResult(
    val questions: List<DynamicQuizQuestionItem>,
    val slmConfigured: Boolean = false,
    val slmModel: String = "",
    val datasetSource: String = ""
)

data class InteractiveLearningUiState(
    val courseId: String = "c1",
    val courseTitle: String = "Course Learning",
    val recommendedDifficulty: String = "Beginner",
    val completedTopics: Int = 0,
    val totalTopics: Int = 0,
    val masteryPercent: Int = 0,
    val topics: List<LearningTopicItem> = emptyList(),
    val selectedTopicId: String = "",
    val selectedDifficulty: String = "Beginner",
    val selectedTab: String = "Flashcards",
    val isBookmarked: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val slmConfigured: Boolean = false,
    val slmModel: String = "",
    val datasetSource: String = "",
    // Flashcards
    val flashcards: List<FlashcardItem> = emptyList(),
    val currentCardIndex: Int = 0,
    val isCardFlipped: Boolean = false,
    val cardFilter: String = "all",
    // Notes
    val structuredNote: StructuredNoteData? = null,
    val savedNotes: List<SavedNoteSummary> = emptyList(),
    val showSavedNotes: Boolean = false,
    val revealedPracticeIndices: Set<Int> = emptySet(),
    // Quiz
    val quizQuestions: List<DynamicQuizQuestionItem> = emptyList(),
    val currentQuizIndex: Int = 0,
    val selectedQuizAnswers: Map<Int, String> = emptyMap(),
    val quizResult: TopicQuizResultData? = null,
    val isSubmittingQuiz: Boolean = false,
    // Coach & Recommendations
    val recommendations: List<TopicRecommendationUi> = emptyList(),
    val coachInput: String = "",
    val coachReply: String? = null,
    val coachError: String? = null,
    val isCoachLoading: Boolean = false,
    val toastMessage: String? = null
)
