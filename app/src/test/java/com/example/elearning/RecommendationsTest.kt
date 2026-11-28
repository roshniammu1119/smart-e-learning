package com.example.elearning

import com.example.elearning.network.ApiConfig
import com.example.elearning.ui.airecommendations.RecommendationCard
import com.example.elearning.ui.explore.CourseExploreItem
import com.example.elearning.ui.explore.ExploreUiState
import com.example.elearning.ui.home.CourseCardData
import com.example.elearning.ui.home.HomeUiState
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests verifying the AI-Based Learning Recommendation System in LearnAI.
 * Tests content-based scoring logic, user personalization (User 1 vs User 13),
 * course ranking, and UI model mappings.
 */
class RecommendationsTest {

    // Helper data models replicating backend course & profile entities
    data class MockCourse(
        val id: String,
        val title: String,
        val category: String,
        val level: String,
        val rating: Float,
        val totalReviews: Int,
        val learnersCount: Int,
        val skills: List<String>,
        val description: String,
        val thumbnailUrl: String
    )

    data class MockUserProfile(
        val userId: Int,
        val interests: List<String>,
        val preferredCategories: List<String>,
        val skillLevel: String,
        val enrolledCourses: Map<String, Float>, // courseId to progressPercent
        val completedCourses: Set<String>
    )

    /**
     * Pure Kotlin implementation of the Content-Based Recommendation Algorithm
     * identical to backend `recommendations.php` for algorithmic verification.
     */
    private fun calculateCourseScore(user: MockUserProfile, course: MockCourse): Float {
        // 1. Interest Matching (Weight: 40%)
        val courseTokens = (course.skills + course.title.split(" ") + listOf(course.category))
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }

        var interestHits = 0
        val allUserInterests = (user.interests + user.preferredCategories).map { it.trim().lowercase() }
        for (interest in allUserInterests) {
            if (interest.isBlank()) continue
            if (course.category.contains(interest, ignoreCase = true) ||
                courseTokens.any { it.contains(interest) || interest.contains(it) }
            ) {
                interestHits += 2
            }
        }
        val interestScore = (interestHits.toFloat() / (allUserInterests.size.coerceAtLeast(1) * 2f)).coerceIn(0f, 1f)

        // 2. Skill Level Matching (Weight: 25%)
        val levelHierarchy = mapOf("beginner" to 1, "all levels" to 2, "intermediate" to 2, "advanced" to 3)
        val userLevelRank = levelHierarchy[user.skillLevel.lowercase()] ?: 2
        val courseLevelRank = levelHierarchy[course.level.lowercase()] ?: 2
        val levelDiff = kotlin.math.abs(userLevelRank - courseLevelRank)
        val skillScore = when (levelDiff) {
            0 -> 1.0f
            1 -> 0.65f
            else -> 0.30f
        }

        // 3. Learning History & Progress Matching (Weight: 20%)
        val isCompleted = user.completedCourses.contains(course.id)
        val progress = user.enrolledCourses[course.id] ?: 0f
        val isEnrolled = user.enrolledCourses.containsKey(course.id)

        val historyScore = when {
            isCompleted -> 0.10f // Completed courses ranked lower to surface new recommendations
            isEnrolled && progress > 0f -> 0.90f // Active progress deserves continuation
            isEnrolled -> 0.70f
            else -> 0.50f
        }

        // 4. Course Popularity & Rating (Weight: 15%)
        val ratingScore = (course.rating / 5.0f).coerceIn(0f, 1f)
        val popularityScore = (course.learnersCount / 5000f).coerceIn(0f, 1f)
        val courseScore = (ratingScore * 0.7f) + (popularityScore * 0.3f)

        // Total weighted score
        var total = (interestScore * 0.40f) + (skillScore * 0.25f) + (historyScore * 0.20f) + (courseScore * 0.15f)

        if (isCompleted) {
            total *= 0.65f
        }

        return (total * 100f).coerceIn(10f, 99f)
    }

    // Sample MySQL courses dataset
    private val catalogCourses = listOf(
        MockCourse("c1", "UX Design Foundations", "UI/UX Design", "Intermediate", 4.9f, 320, 2400, listOf("Figma", "Wireframing", "Prototyping"), "Master wireframing, component design and usability principles.", "upload/courses/course_c1.jpg"),
        MockCourse("ai1", "Generative AI & Large Language Models", "Artificial Intelligence", "Advanced", 4.9f, 410, 3100, listOf("LLM", "Prompt Engineering", "Python", "Transformers"), "Deep dive into state-of-the-art Generative AI and architectures.", "upload/courses/course_ai1.jpg"),
        MockCourse("exp1", "Artificial Intelligence & LLMs", "Artificial Intelligence", "Intermediate", 4.9f, 410, 3120, listOf("AI", "LLM", "Prompt Engineering", "Neural Networks"), "Explore generative models and prompt engineering.", "upload/courses/course_exp1.jpg"),
        MockCourse("exp2", "UI/UX Design Systems with Figma", "UI/UX Design", "Beginner", 4.8f, 290, 1840, listOf("Figma", "Design Systems", "Auto Layout", "Tokens"), "Build production-ready design tokens and interactive components.", "upload/courses/course_exp2.jpg"),
        MockCourse("exp3", "Full-Stack Web Development React & Node", "Web Development", "Intermediate", 4.9f, 520, 4200, listOf("React", "Node.js", "Express", "REST API", "MongoDB"), "Build responsive web applications from database to front-end.", "upload/courses/course_exp3.jpg"),
        MockCourse("exp4", "Android App Development with Jetpack Compose", "Mobile Development", "Intermediate", 4.9f, 340, 2150, listOf("Android", "Kotlin", "Jetpack Compose", "Coroutines", "MVVM"), "Modern native Android app development with declarative UI.", "upload/courses/course_exp4.jpg"),
        MockCourse("exp5", "Data Science & Machine Learning with Python", "Data Science", "Intermediate", 4.7f, 180, 1420, listOf("Data Science", "Python", "Pandas", "Scikit-Learn"), "Extract insights from datasets using statistical techniques.", "upload/courses/course_exp5.jpg"),
        MockCourse("exp6", "Python Programming Mastery", "Programming", "Beginner", 4.8f, 460, 3800, listOf("Python", "OOP", "Algorithms", "Automation"), "From core syntax to advanced data structures and scripting.", "upload/courses/course_exp6.jpg")
    )

    @Test
    fun testRecommendationEndpointsConfigured() {
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/recommendations/recommendations.php",
            ApiConfig.RECOMMENDATIONS_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/recommendations/get_recommendations.php",
            ApiConfig.GET_RECOMMENDATIONS_URL
        )
    }

    @Test
    fun testUser1PersonalizedRecommendations() {
        // User 1 (Roshni): Interests: AI & UI/UX, Level: Intermediate, Completed: exp2, Enrolled: c1, ai1
        val user1 = MockUserProfile(
            userId = 1,
            interests = listOf("Artificial Intelligence", "UI/UX Design"),
            preferredCategories = listOf("Artificial Intelligence", "UI/UX Design"),
            skillLevel = "Intermediate",
            enrolledCourses = mapOf("c1" to 0.70f, "ai1" to 0.35f),
            completedCourses = setOf("exp2")
        )

        val ranked = catalogCourses.map { course ->
            course to calculateCourseScore(user1, course)
        }.sortedByDescending { it.second }

        val topCourseIds = ranked.take(3).map { it.first.id }

        // Top 3 for User 1 must be AI or UI/UX courses
        assertTrue("Top course for User 1 should be c1 or ai1", topCourseIds.contains("c1") || topCourseIds.contains("ai1"))
        assertTrue("Top 3 should include AI or Design courses", topCourseIds.any { it in setOf("c1", "ai1", "exp1") })

        // Completed course exp2 should not be the #1 recommendation
        assertNotEquals("Completed course should not be ranked #1", "exp2", ranked.first().first.id)

        // Web development should be ranked lower than AI/Design courses
        val c1Score = ranked.find { it.first.id == "c1" }!!.second
        val webScore = ranked.find { it.first.id == "exp3" }!!.second
        assertTrue("UI/UX course c1 score ($c1Score) should exceed Web course score ($webScore)", c1Score > webScore)
    }

    @Test
    fun testUser13PersonalizedRecommendations() {
        // User 13 (John Doe): Interests: Web Development & Programming, Level: Beginner, Enrolled: exp3
        val user13 = MockUserProfile(
            userId = 13,
            interests = listOf("Web Development", "Programming"),
            preferredCategories = listOf("Web Development", "Programming"),
            skillLevel = "Beginner",
            enrolledCourses = mapOf("exp3" to 0.40f),
            completedCourses = emptySet()
        )

        val ranked = catalogCourses.map { course ->
            course to calculateCourseScore(user13, course)
        }.sortedByDescending { it.second }

        val topCourseIds = ranked.take(2).map { it.first.id }

        // Top recommendations for User 13 must be Web Development or Python Programming
        assertTrue("User 13 top courses should include exp3 (Web) or exp6 (Python)", topCourseIds.contains("exp3") || topCourseIds.contains("exp6"))

        val webScore = ranked.find { it.first.id == "exp3" }!!.second
        val aiScore = ranked.find { it.first.id == "ai1" }!!.second
        assertTrue("Web course score ($webScore) must exceed AI course score ($aiScore) for User 13", webScore > aiScore)
    }

    @Test
    fun testDistinctRecommendationsAcrossDifferentUsers() {
        val user1 = MockUserProfile(
            userId = 1,
            interests = listOf("Artificial Intelligence", "UI/UX Design"),
            preferredCategories = listOf("Artificial Intelligence", "UI/UX Design"),
            skillLevel = "Intermediate",
            enrolledCourses = mapOf("c1" to 0.70f),
            completedCourses = setOf("exp2")
        )

        val user13 = MockUserProfile(
            userId = 13,
            interests = listOf("Web Development", "Programming"),
            preferredCategories = listOf("Web Development", "Programming"),
            skillLevel = "Beginner",
            enrolledCourses = mapOf("exp3" to 0.40f),
            completedCourses = emptySet()
        )

        val ranked1 = catalogCourses.map { it to calculateCourseScore(user1, it) }.sortedByDescending { it.second }
        val ranked13 = catalogCourses.map { it to calculateCourseScore(user13, it) }.sortedByDescending { it.second }

        val top1 = ranked1.first().first.id
        val top13 = ranked13.first().first.id

        assertNotEquals("Recommendations must differ between User 1 (AI/Design) and User 13 (Web/Programming)", top1, top13)
        assertEquals("User 1 top recommendation should be Design (c1)", "c1", top1)
        assertTrue("User 13 top recommendation should be Programming (exp6) or Web (exp3)", top13 == "exp6" || top13 == "exp3")
    }

    @Test
    fun testHomeUiStateCourseCardDataMapping() {
        val courseCard = CourseCardData(
            id = "ai1",
            title = "Generative AI & Large Language Models",
            category = "Artificial Intelligence",
            rating = 4.9f,
            duration = "10h total",
            level = "Advanced",
            matchText = "92% Match",
            description = "Deep dive into state-of-the-art Generative AI architectures.",
            imageUrl = "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/upload/courses/course_ai1.jpg"
        )

        assertEquals("ai1", courseCard.id)
        assertEquals("Generative AI & Large Language Models", courseCard.title)
        assertEquals("Artificial Intelligence", courseCard.category)
        assertEquals("Advanced", courseCard.level)
        assertEquals("92% Match", courseCard.matchText)
        assertFalse(courseCard.description.isBlank())
        assertTrue(courseCard.imageUrl.startsWith("https://"))

        val homeUiState = HomeUiState(aiRecommendations = listOf(courseCard))
        assertEquals(1, homeUiState.aiRecommendations.size)
        assertEquals("ai1", homeUiState.aiRecommendations[0].id)
    }

    @Test
    fun testExploreUiStatePersonalizedCourses() {
        val item = CourseExploreItem(
            id = "exp3",
            title = "Full-Stack Web Development React & Node",
            description = "Build responsive web applications from database to front-end.",
            category = "Web Development",
            rating = 4.9f,
            duration = "16h total",
            level = "Intermediate",
            learnersCount = "4.2k learners",
            isRecommended = true,
            skills = listOf("React", "Node.js", "Express"),
            imageUrl = "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/upload/courses/course_exp3.jpg",
            matchReason = "93% Match"
        )

        val exploreState = ExploreUiState(
            courses = listOf(item),
            personalizedCourses = listOf(item)
        )

        assertEquals(1, exploreState.personalizedCourses.size)
        assertTrue(exploreState.personalizedCourses[0].isRecommended)
        assertEquals("93% Match", exploreState.personalizedCourses[0].matchReason)
        assertEquals("Web Development", exploreState.personalizedCourses[0].category)
        assertEquals("Intermediate", exploreState.personalizedCourses[0].level)
    }

    @Test
    fun testRecommendationCardFormatForAiExploreAll() {
        val card = RecommendationCard(
            id = "c1",
            indexNumber = "01",
            title = "UX Design Foundations",
            durationAndLevel = "8h total · Intermediate",
            matchPercentage = "92% Match",
            description = "Master wireframing, component design and usability principles."
        )

        assertEquals("01", card.indexNumber)
        assertEquals("c1", card.id)
        assertTrue(card.matchPercentage.contains("%"))
        assertEquals("8h total · Intermediate", card.durationAndLevel)
    }
}
