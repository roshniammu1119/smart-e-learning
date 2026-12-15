package com.example.elearning

import com.example.elearning.network.ApiConfig
import com.example.elearning.ui.learning.CourseTopicsFetchResult
import com.example.elearning.ui.learning.DynamicQuizQuestionItem
import com.example.elearning.ui.learning.FlashcardItem
import com.example.elearning.ui.learning.InteractiveLearningUiState
import com.example.elearning.ui.learning.InteractiveLearningViewModel
import com.example.elearning.ui.learning.LearningTopicItem
import com.example.elearning.ui.learning.SavedNoteSummary
import com.example.elearning.ui.learning.StructuredNoteData
import com.example.elearning.ui.learning.TopicQuizEvaluationItem
import com.example.elearning.ui.learning.TopicQuizResultData
import com.example.elearning.ui.learning.TopicRecommendationUi
import com.example.elearning.ui.mylearning.EnrolledCourseData
import com.example.elearning.ui.mylearning.MyLearningUiState
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying dynamic AI learning endpoints, topic/flashcard/notes/quiz models,
 * ViewModel state transitions, and curriculum/progress calculations (zero video dependencies).
 */
class InteractiveLearningTest {

    @Test
    fun testApiEndpointsConfiguration() {
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/enrollment/get_enrolled_courses.php",
            ApiConfig.ENROLLED_COURSES_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/learning/get_topics.php",
            ApiConfig.LEARNING_TOPICS_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/learning/flashcards.php",
            ApiConfig.LEARNING_FLASHCARDS_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/learning/notes.php",
            ApiConfig.LEARNING_NOTES_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/learning/quiz.php",
            ApiConfig.LEARNING_QUIZ_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/learning/recommendations.php",
            ApiConfig.LEARNING_RECOMMENDATIONS_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/lessons/complete_lesson.php",
            ApiConfig.COMPLETE_LESSON_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/lessons/get_course_lessons.php",
            ApiConfig.COURSE_LESSONS_URL
        )
    }

    @Test
    fun testEnrolledCourseDataProgressAndStatus() {
        val inProgressCourse = EnrolledCourseData(
            id = "c1",
            title = "UX Design Foundations",
            category = "UI/UX DESIGN",
            currentLesson = "Topic 3: Understanding user needs",
            completedLessons = 12,
            totalLessons = 20,
            isCompleted = false,
            lastAccessed = "Today",
            currentLessonId = "c1_l13"
        )

        assertEquals("UX Design Foundations", inProgressCourse.title)
        assertEquals(0.60f, inProgressCourse.progressPercent, 0.01f)
        assertEquals("In Progress", inProgressCourse.statusText)
        assertFalse(inProgressCourse.isCompleted)

        val completedCourse = EnrolledCourseData(
            id = "exp2",
            title = "UI/UX Design Systems in Figma",
            category = "UI/UX DESIGN",
            currentLesson = "Completed All Modules",
            completedLessons = 16,
            totalLessons = 16,
            isCompleted = true,
            lastAccessed = "Oct 20, 2026",
            currentLessonId = "exp2_l16"
        )

        assertEquals(1.0f, completedCourse.progressPercent, 0.01f)
        assertEquals("Completed", completedCourse.statusText)
        assertTrue(completedCourse.isCompleted)
    }

    @Test
    fun testMyLearningUiStateFiltering() {
        val course1 = EnrolledCourseData("c1", "UX Design Foundations", "DESIGN", "Topic 1", 12, 20, false)
        val course2 = EnrolledCourseData("exp2", "UI/UX Design Systems", "DESIGN", "Completed", 16, 16, true)

        val state = MyLearningUiState(
            courses = listOf(course1, course2),
            totalEnrolledCount = 2,
            inProgressCount = 1,
            completedCount = 1,
            selectedFilter = "Currently Learning"
        )

        val inProgressFiltered = state.courses.filter { !it.isCompleted }
        assertEquals(1, inProgressFiltered.size)
        assertEquals("c1", inProgressFiltered.first().id)

        val completedFiltered = state.courses.filter { it.isCompleted }
        assertEquals(1, completedFiltered.size)
        assertEquals("exp2", completedFiltered.first().id)
    }

    @Test
    fun testInteractiveLearningUiStateAndFlashcards() {
        val topic = LearningTopicItem(
            id = "python1_t1",
            courseId = "python1",
            subject = "Python Programming",
            topicName = "Variables & Data Types",
            subtopicName = "Primitives and Dynamic Typing",
            difficultyLevel = "Beginner",
            orderIndex = 1,
            masteryStatus = "in_progress",
            latestQuizScore = 80,
            flashcardsKnown = 3,
            flashcardsNeedReview = 1
        )

        val card = FlashcardItem(
            id = 101,
            courseId = "python1",
            topicId = "python1_t1",
            difficultyLevel = "Beginner",
            frontQuestion = "How does dynamic typing work in Python?",
            conceptTag = "Dynamic Typing",
            backAnswer = "Variables bind to objects at runtime without explicit type declarations.",
            explanation = "Type checking happens on the underlying object during execution.",
            importantPoints = listOf("Use type(x) to inspect runtime types", "Names can rebind to new objects"),
            exampleText = "x = 42\nx = 'LearnAI'",
            userStatus = "known",
            isBookmarked = true
        )

        val state = InteractiveLearningUiState(
            courseId = "python1",
            courseTitle = "Python Programming",
            recommendedDifficulty = "Beginner",
            completedTopics = 1,
            totalTopics = 11,
            masteryPercent = 25,
            topics = listOf(topic),
            selectedTopicId = topic.id,
            selectedDifficulty = "Beginner",
            selectedTab = "Flashcards",
            flashcards = listOf(card)
        )

        assertEquals("Python Programming", state.courseTitle)
        assertEquals("python1_t1", state.selectedTopicId)
        assertEquals(1, state.flashcards.size)
        assertTrue(state.flashcards.first().isBookmarked)
        assertEquals("known", state.flashcards.first().userStatus)
        assertEquals(2, state.flashcards.first().importantPoints.size)
    }

    @Test
    fun testStructuredNotesNineSectionsAndQuizResult() {
        val note = StructuredNoteData(
            id = 5,
            title = "Python Loops",
            difficultyLevel = "Beginner",
            introduction = "Loops repeat a block of statements cleanly.",
            objectives = listOf("Write for loops", "Prevent infinite while loops"),
            concepts = listOf("for loop" to "Iterates over sequences", "while loop" to "Repeats while condition holds"),
            detailedExplanation = "Python provides for-in iteration over iterables and condition-controlled while loops.",
            definitions = listOf(Triple("Iterable", "Object returning elements one by one", "list, tuple, range")),
            examples = listOf(Triple("Counting loop", "for i in range(3): print(i)", "Prints 0, 1, 2")),
            importantPoints = listOf("Use break to exit early", "Use continue to skip to next iteration"),
            summary = "Choose for loops for known iterables and while loops for open-ended conditions.",
            practiceQuestions = listOf("What does range(3) produce?" to "0, 1, 2"),
            isSaved = true,
            isBookmarked = false,
            datasetSource = "LearnAI Python Dataset (CC BY 4.0)"
        )

        assertEquals("Python Loops", note.title)
        assertEquals(2, note.objectives.size)
        assertEquals(2, note.concepts.size)
        assertEquals(1, note.definitions.size)
        assertEquals(1, note.examples.size)
        assertEquals(1, note.practiceQuestions.size)
        assertTrue(note.isSaved)

        val question = DynamicQuizQuestionItem(
            id = 12,
            questionType = "FILL_BLANK",
            difficultyLevel = "Beginner",
            questionText = "The ____ keyword exits a Python loop immediately.",
            options = emptyList(),
            explanation = "break terminates the innermost enclosing loop."
        )

        val result = TopicQuizResultData(
            score = 100,
            correctCount = 1,
            totalQuestions = 1,
            passed = true,
            message = "Great mastery!",
            recommendedDifficulty = "Intermediate",
            evaluations = listOf(
                TopicQuizEvaluationItem(
                    questionId = question.id,
                    questionType = question.questionType,
                    questionText = question.questionText,
                    userAnswer = "break",
                    correctAnswer = "break",
                    isCorrect = true,
                    explanation = question.explanation
                )
            )
        )

        val rec = TopicRecommendationUi(
            courseId = "python1",
            courseTitle = "Python Programming",
            topicId = "python1_t3",
            topicName = "Functions",
            recommendationType = "next_topic",
            recommendedAction = "Advance to Functions",
            recommendedDifficulty = "Intermediate",
            reason = "You scored 100% on Python Loops."
        )

        assertTrue(result.passed)
        assertEquals("Intermediate", result.recommendedDifficulty)
        assertEquals("next_topic", rec.recommendationType)
    }

    @Test
    fun testInteractiveLearningViewModelTransitions() {
        val vm = InteractiveLearningViewModel(application = null)
        assertEquals("Flashcards", vm.uiState.value.selectedTab)
        assertFalse(vm.uiState.value.isCardFlipped)

        vm.toggleFlipCard()
        assertTrue(vm.uiState.value.isCardFlipped)

        vm.onTabSelected("AI Notes")
        assertEquals("AI Notes", vm.uiState.value.selectedTab)

        vm.setCardFilter("need_review")
        assertEquals("need_review", vm.uiState.value.cardFilter)

        vm.selectQuizAnswer(10, "True")
        assertEquals("True", vm.uiState.value.selectedQuizAnswers[10])

        vm.onCoachInputChanged("   ")
        vm.askConceptCoach()
        assertNotNull(vm.uiState.value.coachError)

        vm.onCoachInputChanged("Explain recursion")
        assertEquals("Explain recursion", vm.uiState.value.coachInput)
        assertNull(vm.uiState.value.coachError)

        vm.togglePracticeReveal(0)
        assertTrue(0 in vm.uiState.value.revealedPracticeIndices)
        vm.togglePracticeReveal(0)
        assertFalse(0 in vm.uiState.value.revealedPracticeIndices)

        val savedNote = SavedNoteSummary(
            id = 5,
            courseId = "exp1",
            courseTitle = "Artificial Intelligence Foundations",
            topicId = "exp1_t3",
            subtopicName = "Tokenization, Stemming, Lemmatization & Sentiment Analysis",
            difficultyLevel = "Intermediate",
            title = "Natural Language Processing (NLP)"
        )
        assertEquals("exp1_t3", savedNote.topicId)

        val collection = CourseTopicsFetchResult(
            courseTitle = "Artificial Intelligence Foundations",
            recommendedDifficulty = "Intermediate",
            masteryPercent = 33,
            recommendedNextTopicId = "exp1_t3",
            topics = emptyList()
        )
        assertEquals("exp1_t3", collection.recommendedNextTopicId)

        vm.clearToast()
        assertNull(vm.uiState.value.toastMessage)
    }

    @Test
    fun testEducationalCoursesCurriculumStructure() {
        val pythonCourse = com.example.elearning.ui.curriculum.CurriculumUiState(
            courseId = "python1",
            courseTitle = "Python Programming",
            lessonsComplete = 2,
            totalLessons = 9,
            modulesCount = 2,
            modules = listOf(
                com.example.elearning.ui.curriculum.CurriculumModule(
                    id = "1",
                    number = "01",
                    title = "Python Basics & Syntax",
                    summary = "4 topics · In Progress",
                    isComplete = false,
                    isExpanded = true,
                    lessons = listOf(
                        com.example.elearning.ui.curriculum.LessonItem("py_l1", "Introduction to Python & Setup", "Beginner", isComplete = true, isCurrent = false),
                        com.example.elearning.ui.curriculum.LessonItem("py_l2", "Python Syntax and Comments", "Beginner", isComplete = true, isCurrent = false),
                        com.example.elearning.ui.curriculum.LessonItem("py_l3", "Variables, Data Types and Type Casting", "Beginner", isComplete = false, isCurrent = true),
                        com.example.elearning.ui.curriculum.LessonItem("py_l4", "Strings, Numbers and Operators", "Beginner", isComplete = false, isCurrent = false)
                    )
                ),
                com.example.elearning.ui.curriculum.CurriculumModule(
                    id = "2",
                    number = "02",
                    title = "Control Structures & Functions",
                    summary = "5 topics",
                    isComplete = false,
                    isLocked = false
                )
            ),
            currentLessonTitle = "Continue: Variables, Data Types and Type Casting",
            currentLessonId = "py_l3"
        )

        assertEquals("Python Programming", pythonCourse.courseTitle)
        assertEquals("py_l3", pythonCourse.currentLessonId)
        assertEquals(2, pythonCourse.modulesCount)
        assertEquals(9, pythonCourse.totalLessons)
        assertEquals(0.22f, pythonCourse.progressPercent, 0.01f)
        assertEquals(4, pythonCourse.modules.first().lessons.size)
        assertTrue(pythonCourse.modules.first().lessons[0].isComplete)
        assertFalse(pythonCourse.modules.first().lessons[2].isComplete)
        assertTrue(pythonCourse.modules.first().lessons[2].isCurrent)
    }
}
