package com.example.elearning

import com.example.elearning.network.ApiConfig
import com.example.elearning.ui.mylearning.EnrolledCourseData
import com.example.elearning.ui.mylearning.MyLearningUiState
import com.example.elearning.ui.videolesson.VideoLessonUiState
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying dynamic video lessons, learning screen course cards,
 * playback controls, progress calculation, and lesson progression.
 */
class VideoLessonAndLearningTest {

    @Test
    fun testApiEndpointsConfiguration() {
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/enrollment/get_enrolled_courses.php",
            ApiConfig.ENROLLED_COURSES_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/lessons/get_lesson.php",
            ApiConfig.LESSON_DETAILS_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/lessons/update_progress.php",
            ApiConfig.UPDATE_VIDEO_PROGRESS_URL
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
        // In-progress course
        val inProgressCourse = EnrolledCourseData(
            id = "c1",
            title = "UX Design Foundations",
            category = "UI/UX DESIGN",
            currentLesson = "Lesson 13: Understanding user needs",
            completedLessons = 12,
            totalLessons = 20,
            isCompleted = false,
            lastAccessed = "Today",
            currentLessonId = "c1_l13"
        )

        assertEquals("UX Design Foundations", inProgressCourse.title)
        assertEquals("UI/UX DESIGN", inProgressCourse.category)
        assertEquals("Lesson 13: Understanding user needs", inProgressCourse.currentLesson)
        assertEquals(12, inProgressCourse.completedLessons)
        assertEquals(20, inProgressCourse.totalLessons)
        assertEquals(0.60f, inProgressCourse.progressPercent, 0.01f)
        assertEquals("In Progress", inProgressCourse.statusText)
        assertFalse(inProgressCourse.isCompleted)
        assertEquals("c1_l13", inProgressCourse.currentLessonId)

        // Completed course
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
        val course1 = EnrolledCourseData("c1", "UX Design Foundations", "DESIGN", "Lesson 13", 12, 20, false)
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
    fun testVideoLessonUiStateModelProperties() {
        val state = VideoLessonUiState(
            courseId = "c1",
            lessonId = "c1_l13",
            courseTitle = "UX Design Foundations",
            moduleNumber = 3,
            moduleTitle = "Synthesis & Defining User Needs",
            lessonNumber = 13,
            totalLessons = 20,
            moduleLessonInfo = "Module 3 · Lesson 13 of 20",
            videoTag = "UNDERSTAND YOUR USERS",
            lessonTitle = "Understanding user needs",
            instructorName = "Sarah Park",
            duration = "10:24",
            instructorAndDuration = "With Sarah Park · 10:24",
            videoUrl = "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/upload/videos/lesson_c1_13.mp4",
            transcriptTime = "04:18 · NOW PLAYING",
            transcriptQuote = "\"A user need is the outcome someone is trying to achieve, not the feature they ask for.\"",
            transcriptExplanation = "Ask why the problem matters. Then look for patterns across what people say, do and feel.",
            nextLessonId = "c1_l14",
            nextLessonText = "Up next: Turning needs into problem statements",
            lastPositionSeconds = 258,
            currentPositionMs = 258000L,
            durationMs = 624000L
        )

        assertEquals("UX Design Foundations", state.courseTitle)
        assertEquals("Module 3 · Lesson 13 of 20", state.moduleLessonInfo)
        assertEquals(3, state.moduleNumber)
        assertEquals(13, state.lessonNumber)
        assertEquals("Understanding user needs", state.lessonTitle)
        assertEquals("Sarah Park", state.instructorName)
        assertEquals("10:24", state.duration)
        assertTrue(state.videoUrl.contains("lesson_c1_13.mp4"))
        assertEquals("UNDERSTAND YOUR USERS", state.videoTag)
        assertEquals("04:18 · NOW PLAYING", state.transcriptTime)
        assertFalse(state.transcriptQuote.isBlank())
        assertFalse(state.transcriptExplanation.isBlank())
        assertFalse(state.notes.isBlank())
        assertFalse(state.resources.isBlank())
        assertEquals("c1_l14", state.nextLessonId)
        assertEquals(258, state.lastPositionSeconds)
        assertEquals(3, state.tabs.size)
        assertTrue(state.tabs.contains("Transcript"))
        assertTrue(state.tabs.contains("Notes"))
        assertTrue(state.tabs.contains("Resources"))
    }

    @Test
    fun testLessonProgressionAndCompletionLogic() {
        val totalLessons = 20
        var currentCompleted = 12

        // User completes lesson 13
        currentCompleted = 13
        val progressPercent = currentCompleted.toFloat() / totalLessons.toFloat()
        val isCompleted = currentCompleted >= totalLessons

        assertEquals(13, currentCompleted)
        assertEquals(0.65f, progressPercent, 0.01f)
        assertFalse("Course should still be in-progress", isCompleted)

        // User completes all lessons
        currentCompleted = 20
        val finalProgress = currentCompleted.toFloat() / totalLessons.toFloat()
        val finalCompleted = currentCompleted >= totalLessons

        assertEquals(1.0f, finalProgress, 0.01f)
        assertTrue("Course should be marked completed", finalCompleted)
    }

    @Test
    fun testPlaybackSpeedCycling() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        var speed = 1.0f

        val getNextSpeed: (Float) -> Float = { cur ->
            val idx = speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.05f }
            val nextIdx = (if (idx >= 0) idx + 1 else 1) % speeds.size
            speeds[nextIdx]
        }

        speed = getNextSpeed(speed)
        assertEquals(1.25f, speed, 0.01f)

        speed = getNextSpeed(speed)
        assertEquals(1.5f, speed, 0.01f)

        speed = getNextSpeed(speed)
        assertEquals(2.0f, speed, 0.01f)

        speed = getNextSpeed(speed)
        assertEquals(0.75f, speed, 0.01f)

        speed = getNextSpeed(speed)
        assertEquals(1.0f, speed, 0.01f)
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
                    summary = "4 lessons · In Progress",
                    isComplete = false,
                    isExpanded = true,
                    lessons = listOf(
                        com.example.elearning.ui.curriculum.LessonItem("py_l1", "Introduction to Python & Setup", "08:15", isComplete = true, isCurrent = false),
                        com.example.elearning.ui.curriculum.LessonItem("py_l2", "Python Syntax and Comments", "07:30", isComplete = true, isCurrent = false),
                        com.example.elearning.ui.curriculum.LessonItem("py_l3", "Variables, Data Types and Type Casting", "09:45", isComplete = false, isCurrent = true),
                        com.example.elearning.ui.curriculum.LessonItem("py_l4", "Strings, Numbers and Operators", "08:20", isComplete = false, isCurrent = false)
                    )
                ),
                com.example.elearning.ui.curriculum.CurriculumModule(
                    id = "2",
                    number = "02",
                    title = "Control Structures & Functions",
                    summary = "5 lessons",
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

    @Test
    fun testVideoLessonUnavailableStateHandling() {
        val stateWithNoVideo = VideoLessonUiState(
            courseId = "python1",
            lessonId = "py_l3",
            courseTitle = "Python Programming",
            lessonTitle = "Variables, Data Types and Type Casting",
            videoUrl = "",
            videoAvailable = false,
            videoErrorMessage = "Educational video lecture is being prepared for this lesson.",
            notes = "• In Python, variables do not require explicit type declaration.\n• Built-in primitive types include int, float, str, bool.",
            resources = "📄 Python Data Types Interactive Cheat Sheet\n🔗 Official Python Documentation"
        )

        assertFalse(stateWithNoVideo.videoAvailable)
        assertTrue(stateWithNoVideo.videoUrl.isBlank())
        assertNotNull(stateWithNoVideo.videoErrorMessage)
        assertTrue(stateWithNoVideo.videoErrorMessage!!.contains("Educational video lecture"))
        assertTrue(stateWithNoVideo.notes.contains("primitive types"))
        assertTrue(stateWithNoVideo.resources.contains("Python"))
    }

    @Test
    fun testSequentialCourseCompletionCelebration() {
        val completedState = VideoLessonUiState(
            courseId = "python1",
            lessonId = "py_l9",
            courseTitle = "Python Programming",
            lessonTitle = "Inheritance & Polymorphism in Python",
            nextLessonId = "",
            isCompleted = true,
            isCourseCompleted = true,
            showToastMessage = "🎉 Congratulations! You completed all lessons in this course!"
        )

        assertTrue(completedState.isCompleted)
        assertTrue(completedState.isCourseCompleted)
        assertTrue(completedState.nextLessonId.isBlank())
        assertNotNull(completedState.showToastMessage)
        assertTrue(completedState.showToastMessage!!.contains("Congratulations"))
    }
}
