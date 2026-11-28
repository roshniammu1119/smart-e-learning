package com.example.elearning.ui.airecommendations

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AiRecommendationsViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient(application)
    private val _uiState = MutableStateFlow(AiRecommendationsUiState())
    val uiState: StateFlow<AiRecommendationsUiState> = _uiState.asStateFlow()

    init {
        loadRecommendations()
    }

    fun loadRecommendations() {
        val userId = apiClient.getLoggedInUserId()
        val profile = apiClient.getCachedProfile(userId)
        val interests = profile?.interests.orEmpty().lowercase()
        val goals = profile?.learningGoals.orEmpty()
        val subtitleText = if (goals.isNotBlank()) "Targeted to your goal: \"$goals\"" else "Inspired by your goals. Refined by your progress."

        viewModelScope.launch {
            // 1. Fetch live personalized recommendations from MySQL recommendation engine
            val recResult = apiClient.fetchRecommendations(userId)
            val liveList = recResult.getOrNull()

            if (!liveList.isNullOrEmpty()) {
                val cards = liveList.mapIndexed { index, course ->
                    val matchPct = if (course.matchText.isNotBlank()) {
                        if (course.matchText.contains("%")) course.matchText else "${course.matchText}%"
                    } else "90%"

                    RecommendationCard(
                        id = course.id,
                        indexNumber = String.format("%02d", index + 1),
                        title = course.title,
                        durationAndLevel = "${course.duration} · ${course.level}",
                        matchPercentage = matchPct,
                        description = course.description.ifEmpty { "Personalized for your ${course.category} learning path." }
                    )
                }

                _uiState.update {
                    it.copy(
                        subtitle = subtitleText,
                        recommendations = cards
                    )
                }
                return@launch
            }

            // Fallback based on profile interests if offline
            val cards = mutableListOf<RecommendationCard>()
            if (interests.contains("ui") || interests.contains("design") || interests.contains("figma")) {
                cards.add(
                    RecommendationCard(
                        id = "c1",
                        indexNumber = "01",
                        title = "UI/UX & Design Thinking",
                        durationAndLevel = "6h 20m · Intermediate",
                        matchPercentage = "98%",
                        description = "Customized for your design interests. Connects with: ${goals.ifEmpty { "Master Modern Design" }}."
                    )
                )
            }

            if (interests.contains("ai") || interests.contains("machine") || interests.contains("intelligence")) {
                cards.add(
                    RecommendationCard(
                        id = "ai1",
                        indexNumber = "02",
                        title = "Generative AI & Large Language Models",
                        durationAndLevel = "10h total · Advanced",
                        matchPercentage = "96%",
                        description = "Tailored to your AI interests to accelerate your project workflow."
                    )
                )
            }

            if (interests.contains("kotlin") || interests.contains("android") || interests.contains("mobile") || interests.contains("app")) {
                cards.add(
                    RecommendationCard(
                        id = "exp4",
                        indexNumber = "03",
                        title = "Android App Development with Jetpack Compose",
                        durationAndLevel = "15h total · Intermediate",
                        matchPercentage = "95%",
                        description = "Recommended based on your mobile engineering learning activity."
                    )
                )
            }

            val defaults = listOf(
                RecommendationCard("c1", "01", "UX Design Foundations", "8h total · Intermediate", "94%", "Core fundamentals tailored to your pace."),
                RecommendationCard("ai1", "02", "Generative AI & LLMs", "10h total · Advanced", "92%", "Learn to apply modern AI tools effectively."),
                RecommendationCard("exp3", "03", "Full-Stack Web Development", "16h total · Intermediate", "90%", "Recommended for building robust data-backed applications.")
            )
            for (def in defaults) {
                if (cards.none { it.id == def.id }) {
                    cards.add(def)
                    if (cards.size >= 3) break
                }
            }

            _uiState.update {
                it.copy(
                    subtitle = subtitleText,
                    recommendations = cards
                )
            }
        }
    }

    fun onCardClicked(id: String) {}

    fun onRefineInterestsClicked() {}

    fun onBackClicked() {
        _uiState.update { it.copy(isFinished = true) }
    }
}
