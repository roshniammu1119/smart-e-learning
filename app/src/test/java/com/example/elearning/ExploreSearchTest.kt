package com.example.elearning

import com.example.elearning.ui.explore.CourseExploreItem
import com.example.elearning.ui.explore.ExploreUiState
import org.junit.Assert.*
import org.junit.Test

class ExploreSearchTest {

    @Test
    fun testDefaultStateShowsAllCoursesWhenSearchIsBlank() {
        val state = ExploreUiState()
        assertEquals("All", state.selectedCategory)
        assertEquals("", state.searchQuery)
        assertEquals(state.courses.size, state.filteredCourses.size)
        assertTrue(state.filteredCourses.isNotEmpty())
    }

    @Test
    fun testSearchByCourseName() {
        val state = ExploreUiState(searchQuery = "Figma")
        val filtered = state.filteredCourses
        assertTrue("Should find Figma course by title", filtered.any { it.title.contains("Figma", ignoreCase = true) })
        assertTrue("All returned courses must match 'Figma'", filtered.all {
            it.title.contains("Figma", ignoreCase = true) ||
            it.description.contains("Figma", ignoreCase = true) ||
            it.skills.any { s -> s.contains("Figma", ignoreCase = true) }
        })
    }

    @Test
    fun testSearchByCourseDescription() {
        val state = ExploreUiState(searchQuery = "enterprise AI")
        val filtered = state.filteredCourses
        assertEquals(1, filtered.size)
        assertEquals("exp1", filtered[0].id)
        assertTrue(filtered[0].description.contains("enterprise AI", ignoreCase = true))
    }

    @Test
    fun testSearchBySkills() {
        // Search by skill: 'Auto Layout' (belongs to UI/UX Figma course)
        val state1 = ExploreUiState(searchQuery = "Auto Layout")
        val filtered1 = state1.filteredCourses
        assertTrue("Should find course with skill 'Auto Layout'", filtered1.any { it.id == "exp2" })

        // Search by skill: 'Prompt Engineering'
        val state2 = ExploreUiState(searchQuery = "Prompt Engineering")
        val filtered2 = state2.filteredCourses
        assertTrue("Should find courses with skill 'Prompt Engineering'", filtered2.any { it.skills.any { s -> s.equals("Prompt Engineering", ignoreCase = true) } })

        // Search by skill: 'MVVM' (belongs to Jetpack Compose course)
        val state3 = ExploreUiState(searchQuery = "MVVM")
        val filtered3 = state3.filteredCourses
        assertTrue("Should find course with skill 'MVVM'", filtered3.any { it.id == "exp4" })
    }

    @Test
    fun testSearchByCategoryName() {
        val state = ExploreUiState(searchQuery = "Web Development")
        val filtered = state.filteredCourses
        assertTrue("Should match courses in Web Development category", filtered.all { it.category == "Web Development" })
        assertEquals(1, filtered.size)
    }

    @Test
    fun testSearchTogetherWithCategoryFilters() {
        // UI/UX Design category selected, searching for "design"
        val state1 = ExploreUiState(selectedCategory = "UI/UX Design", searchQuery = "Design")
        val filtered1 = state1.filteredCourses
        assertTrue(filtered1.isNotEmpty())
        assertTrue("All courses must belong to UI/UX Design category", filtered1.all { it.category == "UI/UX Design" })

        // Artificial Intelligence category selected, searching for "Python"
        val state2 = ExploreUiState(selectedCategory = "Artificial Intelligence", searchQuery = "Python")
        val filtered2 = state2.filteredCourses
        assertTrue(filtered2.isNotEmpty())
        assertTrue("Should only return AI courses that mention Python", filtered2.all { it.category == "Artificial Intelligence" })
        assertTrue("Found course should have Python in skills or description", filtered2.any { it.id == "exp1" })

        // Artificial Intelligence category selected, searching for "React" (which is Web, not AI)
        val state3 = ExploreUiState(selectedCategory = "Artificial Intelligence", searchQuery = "React")
        val filtered3 = state3.filteredCourses
        assertEquals("Should find 0 courses for React under Artificial Intelligence", 0, filtered3.size)
    }

    @Test
    fun testClearingSearchTextRestoresCoursesForSelectedCategory() {
        // Step 1: Filter by category and search
        val stateWithSearch = ExploreUiState(selectedCategory = "UI/UX Design", searchQuery = "Foundations")
        assertEquals(1, stateWithSearch.filteredCourses.size)

        // Step 2: Delete/Clear search text
        val stateCleared = stateWithSearch.copy(searchQuery = "")
        val allUiUxCourses = stateCleared.courses.filter { it.category == "UI/UX Design" }
        assertEquals(allUiUxCourses.size, stateCleared.filteredCourses.size)
        assertTrue(stateCleared.filteredCourses.size > 1)
    }

    @Test
    fun testNoMatchingCoursesFound() {
        val state = ExploreUiState(searchQuery = "xyznonexistentcourse12345")
        val filtered = state.filteredCourses
        assertEquals(0, filtered.size)
    }

    @Test
    fun testCaseInsensitiveAndWhitespaceTolerance() {
        val stateUpper = ExploreUiState(searchQuery = "  FIGMA  ")
        val stateLower = ExploreUiState(searchQuery = "figma")
        assertEquals(stateLower.filteredCourses.size, stateUpper.filteredCourses.size)
        assertTrue(stateUpper.filteredCourses.isNotEmpty())
    }

    @Test
    fun testMultiWordSearch() {
        val state = ExploreUiState(searchQuery = "python pandas")
        val filtered = state.filteredCourses
        assertTrue("Should match Data Science with Python & Pandas", filtered.any { it.id == "exp5" })
    }

    @Test
    fun testCustomDynamicCoursesFromBackend() {
        val backendCourses = listOf(
            CourseExploreItem(
                id = "custom1",
                title = "Quantum Computing Essentials",
                description = "Introduction to qubits, quantum gates and Qiskit.",
                category = "Artificial Intelligence",
                rating = 4.9f,
                duration = "5h 00m",
                level = "Advanced",
                learnersCount = "1.2k learners",
                skills = listOf("Quantum Computing", "Qiskit", "Physics", "Python")
            )
        )

        val state = ExploreUiState(courses = backendCourses, searchQuery = "Qiskit")
        assertEquals(1, state.filteredCourses.size)
        assertEquals("custom1", state.filteredCourses[0].id)
    }

    @Test
    fun testNlpCategoryAndBackendSearchDeduplication() {
        val stateWithCategory = ExploreUiState()
        assertTrue(
            "Explore categories must include Natural Language Processing",
            stateWithCategory.categories.contains("Natural Language Processing")
        )

        val nlpCourse = CourseExploreItem(
            id = "nlp1",
            title = "Natural Language Processing (NLP) Complete Track",
            description = "Tokenization, Stemming, Lemmatization, Sentiment Analysis and Transformers.",
            category = "Natural Language Processing",
            rating = 4.9f,
            duration = "14h 30m",
            level = "Beginner to Advanced",
            learnersCount = "9.4k learners"
        )
        val state = ExploreUiState(
            courses = stateWithCategory.courses + nlpCourse,
            searchQuery = "NLP Sentiment",
            backendSearchCourses = listOf(nlpCourse, nlpCourse)
        )
        assertEquals(1, state.filteredCourses.size)
        assertEquals("nlp1", state.filteredCourses[0].id)
    }
}
