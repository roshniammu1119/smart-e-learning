package com.example.elearning

import com.example.elearning.ui.analytics.AnalyticsUiState
import com.example.elearning.ui.home.HomeUiState
import com.example.elearning.ui.mylearning.MyLearningUiState
import org.junit.Assert.*
import org.junit.Test

class AccountIsolationTest {

    @Test
    fun freshHomeUiStateStartsCompletelyZeroed() {
        val state = HomeUiState()
        assertEquals(0f, state.overallProgressPercent, 0.001f)
        assertEquals(0, state.completedCoursesCount)
        assertEquals(0, state.ongoingCoursesCount)
        assertEquals(0f, state.totalLearningHours, 0.001f)
        assertEquals(0, state.streakDays)
        assertEquals(0, state.dailyMinutesDone)
        assertEquals(7, state.weeklyActivity.size)
        assertTrue(state.weeklyActivity.all { it.minutes == 0 && it.heightRatio == 0f })
        assertNull(state.continueLearningCourse)
    }

    @Test
    fun freshMyLearningUiStateHasNoFakeCourses() {
        val state = MyLearningUiState()
        assertTrue(state.courses.isEmpty())
        assertTrue(state.filteredCourses.isEmpty())
        assertEquals(0, state.totalEnrolledCount)
        assertEquals(0, state.inProgressCount)
        assertEquals(0, state.completedCount)
        assertEquals(0f, state.overallCompletionPercent, 0.001f)
    }

    @Test
    fun freshAnalyticsUiStateStartsCompletelyZeroed() {
        val state = AnalyticsUiState()
        assertEquals("0h 0m", state.studyTimeText)
        assertEquals("0 days", state.streakDaysText)
        assertEquals("0", state.coursesCompletedText)
        assertEquals("0%", state.accuracyText)
        assertEquals(0, state.weeklyGoalPercent)
        assertEquals(7, state.chartBars.size)
        assertTrue(state.chartBars.all { it.minutes == 0 && it.heightRatio == 0f })
    }
}
