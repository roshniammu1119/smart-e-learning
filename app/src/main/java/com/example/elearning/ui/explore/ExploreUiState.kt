package com.example.elearning.ui.explore

data class CourseExploreItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val rating: Float,
    val duration: String,
    val level: String,
    val learnersCount: String,
    val skills: List<String> = emptyList(),
    val isRecommended: Boolean = false,
    val isEnrolled: Boolean = false,
    val isBookmarked: Boolean = false,
    val imageUrl: String = "",
    val matchReason: String = ""
)

data class ExploreUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val categories: List<String> = listOf(
        "All",
        "Natural Language Processing",
        "Programming",
        "Web Development",
        "Artificial Intelligence",
        "Data Science",
        "Database",
        "App Development",
        "UI/UX Design",
        "Cloud & DevOps",
        "Cybersecurity",
        "Computer Science"
    ),
    val personalizedCourses: List<CourseExploreItem> = emptyList(),
    val isSearching: Boolean = false,
    val aiGeneratedCourse: Boolean = false,
    val searchStatusMessage: String? = null,
    val backendSearchCourses: List<CourseExploreItem>? = null,
    val courses: List<CourseExploreItem> = listOf(
        CourseExploreItem(
            id = "exp1",
            title = "Generative AI & LLM Systems",
            description = "Build intelligent enterprise AI applications using modern prompting, agents and LLM APIs.",
            category = "Artificial Intelligence",
            rating = 4.9f,
            duration = "8h 30m",
            level = "Advanced",
            learnersCount = "4.8k learners",
            skills = listOf("Generative AI", "LLM", "Prompt Engineering", "RAG", "AI Agents", "Python", "Deep Learning"),
            isRecommended = true
        ),
        CourseExploreItem(
            id = "exp2",
            title = "UI/UX Design Systems in Figma",
            description = "Master component tokens, atomic design systems and interactive prototyping for mobile and web.",
            category = "UI/UX Design",
            rating = 4.9f,
            duration = "6h 15m",
            level = "Beginner",
            learnersCount = "6.2k learners",
            skills = listOf("Figma", "UI Design", "UX Design", "Design Systems", "Prototyping", "Auto Layout", "Wireframing"),
            isRecommended = true
        ),
        CourseExploreItem(
            id = "exp3",
            title = "Full-Stack Web with React & Node",
            description = "Create responsive modern full-stack web applications with RESTful backend integration.",
            category = "Web Development",
            rating = 4.8f,
            duration = "12h 00m",
            level = "Intermediate",
            learnersCount = "11.5k learners",
            skills = listOf("React", "Node.js", "JavaScript", "TypeScript", "REST APIs", "Full Stack", "HTML & CSS")
        ),
        CourseExploreItem(
            id = "exp4",
            title = "Android App Dev with Jetpack Compose",
            description = "Modern native declarative Android development using Kotlin, Coroutines, StateFlow and MVVM.",
            category = "App Development",
            rating = 4.9f,
            duration = "10h 45m",
            level = "Intermediate",
            learnersCount = "5.3k learners",
            skills = listOf("Kotlin", "Jetpack Compose", "Android", "Mobile Development", "MVVM", "Coroutines"),
            isRecommended = true
        ),
        CourseExploreItem(
            id = "exp5",
            title = "Data Science with Python & Pandas",
            description = "Analyze complex datasets, visualize business metrics, and apply machine learning algorithms.",
            category = "Data Science",
            rating = 4.7f,
            duration = "9h 20m",
            level = "Beginner",
            learnersCount = "8.1k learners",
            skills = listOf("Data Science", "Python", "Pandas", "NumPy", "Data Analysis", "Machine Learning")
        ),
        CourseExploreItem(
            id = "exp6",
            title = "Python Programming Mastery",
            description = "Core algorithms, data structures, asynchronous programming and object-oriented architecture.",
            category = "Programming",
            rating = 4.8f,
            duration = "7h 10m",
            level = "Beginner",
            learnersCount = "14.2k learners",
            skills = listOf("Python", "Programming", "OOP", "Data Structures", "Algorithms", "Backend")
        ),
        CourseExploreItem(
            id = "c1",
            title = "UX Design Foundations",
            description = "Master the foundational principles of human-centered UX design, information architecture, wireframing, and qualitative user testing.",
            category = "UI/UX Design",
            rating = 4.9f,
            duration = "8h total",
            level = "Intermediate",
            learnersCount = "7.8k learners",
            skills = listOf("UX Design", "User Research", "Wireframing", "Prototyping", "Information Architecture", "Usability Testing", "Figma"),
            isRecommended = true
        ),
        CourseExploreItem(
            id = "ai1",
            title = "Generative AI for Product Designers",
            description = "Learn how to leverage generative models, agentic workflows, and API architectures to accelerate product iteration.",
            category = "Artificial Intelligence",
            rating = 4.9f,
            duration = "4h 45m",
            level = "Intermediate",
            learnersCount = "4.2k learners",
            skills = listOf("Generative AI", "AI Workflows", "Product Design", "Prompting", "Design Systems", "UX"),
            isRecommended = true
        )
    ),
    val enrolledCourseIds: Set<String> = setOf("exp2")
) {
    val filteredCourses: List<CourseExploreItem>
        get() {
            val trimmedQuery = searchQuery.trim()
            if (trimmedQuery.isNotEmpty() && backendSearchCourses != null) {
                return backendSearchCourses
                    .distinctBy { it.id }
                    .filter { course ->
                        selectedCategory == "All" || course.category.equals(selectedCategory, ignoreCase = true)
                    }
            }

            return courses
                .distinctBy { it.id }
                .filter { course ->
                    val matchesCategory = (selectedCategory == "All" || course.category.equals(selectedCategory, ignoreCase = true))
                    val matchesQuery = if (trimmedQuery.isEmpty()) {
                        true
                    } else {
                        val queryLower = trimmedQuery.lowercase()
                        val words = queryLower.split("\\s+".toRegex()).filter { it.isNotEmpty() }

                        val titleMatch = course.title.lowercase().contains(queryLower)
                        val descMatch = course.description.lowercase().contains(queryLower)
                        val catMatch = course.category.lowercase().contains(queryLower)
                        val skillMatch = course.skills.any { it.lowercase().contains(queryLower) }

                        val allWordsMatch = words.isNotEmpty() && words.all { word ->
                            course.title.lowercase().contains(word) ||
                                course.description.lowercase().contains(word) ||
                                course.category.lowercase().contains(word) ||
                                course.skills.any { it.lowercase().contains(word) }
                        }

                        titleMatch || descMatch || catMatch || skillMatch || allWordsMatch
                    }
                    matchesCategory && matchesQuery
                }
        }
}
