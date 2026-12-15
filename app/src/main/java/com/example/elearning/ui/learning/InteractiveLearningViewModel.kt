package com.example.elearning.ui.learning

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class InteractiveLearningViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(InteractiveLearningUiState())
    val uiState: StateFlow<InteractiveLearningUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var coachJob: Job? = null

    fun loadCourse(
        courseId: String,
        initialTopicId: String = "",
        initialTab: String = "Flashcards"
    ) {
        val targetCourse = courseId.ifEmpty { "c1" }
        val normalizedTab = if (initialTab in listOf("Flashcards", "AI Notes", "Quiz", "AI Coach")) initialTab else "Flashcards"
        loadJob?.cancel()
        coachJob?.cancel()
        _uiState.update {
            it.copy(
                courseId = targetCourse,
                selectedTab = normalizedTab,
                cardFilter = "all",
                isLoading = true,
                errorMessage = null,
                quizResult = null,
                coachReply = null,
                coachError = null,
                isCoachLoading = false,
                showSavedNotes = false,
                revealedPracticeIndices = emptySet()
            )
        }

        val client = apiClient ?: return
        loadJob = viewModelScope.launch {
            val (topicsRes, detailsRes) = coroutineScope {
                val t = async { client.fetchCourseTopicsDetailed(targetCourse) }
                val d = async { client.fetchCourseDetails(targetCourse) }
                t.await() to d.await()
            }

            if (topicsRes.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = topicsRes.exceptionOrNull()?.message ?: "Failed to load course topics."
                    )
                }
                return@launch
            }

            val payload = topicsRes.getOrThrow()
            val topicList = payload.topics
            val chosen = topicList.find { it.id == initialTopicId }
                ?: payload.recommendedNextTopicId?.let { recId -> topicList.find { it.id == recId } }
                ?: topicList.firstOrNull()
            val topicId = chosen?.id ?: ""
            val diff = chosen?.difficultyLevel ?: payload.recommendedDifficulty
            val completedCnt = topicList.count { it.masteryStatus == "completed" }
            val bookmarked = detailsRes.getOrNull()?.isBookmarked ?: _uiState.value.isBookmarked

            _uiState.update {
                it.copy(
                    courseTitle = payload.courseTitle,
                    recommendedDifficulty = payload.recommendedDifficulty,
                    completedTopics = completedCnt,
                    totalTopics = topicList.size,
                    masteryPercent = payload.masteryPercent,
                    topics = topicList,
                    selectedTopicId = topicId,
                    selectedDifficulty = diff,
                    isBookmarked = bookmarked
                )
            }

            if (topicId.isNotBlank()) {
                loadTopicMaterials(targetCourse, topicId, diff, regenerate = false)
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun retryLoad() {
        val state = _uiState.value
        if (state.topics.isEmpty()) {
            loadCourse(state.courseId, state.selectedTopicId, state.selectedTab)
        } else if (state.selectedTopicId.isNotBlank()) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            viewModelScope.launch {
                loadTopicMaterials(state.courseId, state.selectedTopicId, state.selectedDifficulty, regenerate = false)
            }
        }
    }

    fun selectTopic(topicId: String) {
        val topic = _uiState.value.topics.find { it.id == topicId } ?: return
        loadJob?.cancel()
        coachJob?.cancel()
        _uiState.update {
            it.copy(
                selectedTopicId = topic.id,
                selectedDifficulty = topic.difficultyLevel,
                cardFilter = "all",
                isLoading = true,
                errorMessage = null,
                quizResult = null,
                coachReply = null,
                coachError = null,
                isCoachLoading = false,
                showSavedNotes = false,
                revealedPracticeIndices = emptySet()
            )
        }
        loadJob = viewModelScope.launch {
            loadTopicMaterials(_uiState.value.courseId, topic.id, topic.difficultyLevel, regenerate = false)
        }
    }

    fun selectDifficulty(difficulty: String) {
        val state = _uiState.value
        if (state.selectedTopicId.isBlank() || state.selectedDifficulty == difficulty) return
        loadJob?.cancel()
        coachJob?.cancel()
        _uiState.update {
            it.copy(
                selectedDifficulty = difficulty,
                cardFilter = "all",
                isLoading = true,
                errorMessage = null,
                quizResult = null,
                coachReply = null,
                coachError = null,
                isCoachLoading = false,
                revealedPracticeIndices = emptySet()
            )
        }
        loadJob = viewModelScope.launch {
            loadTopicMaterials(state.courseId, state.selectedTopicId, difficulty, regenerate = false)
        }
    }

    fun onTabSelected(tab: String) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun regenerateCurrentTab() {
        val state = _uiState.value
        if (state.selectedTopicId.isBlank()) return
        val client = apiClient ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null, quizResult = null) }
        viewModelScope.launch {
            when (state.selectedTab) {
                "Flashcards" -> {
                    val res = client.fetchDynamicFlashcardsDetailed(state.courseId, state.selectedTopicId, state.selectedDifficulty, regenerate = true)
                    val data = res.getOrNull()
                    if (data != null) {
                        _uiState.update {
                            it.copy(
                                flashcards = data.flashcards,
                                slmConfigured = data.slmConfigured,
                                slmModel = data.slmModel,
                                datasetSource = data.datasetSource,
                                currentCardIndex = 0,
                                isCardFlipped = false,
                                toastMessage = "Generated fresh flashcards"
                            )
                        }
                    } else {
                        _uiState.update { it.copy(toastMessage = res.exceptionOrNull()?.message ?: "Could not regenerate flashcards") }
                    }
                }
                "AI Notes" -> {
                    val res = client.fetchStructuredNotes(state.courseId, state.selectedTopicId, state.selectedDifficulty, regenerate = true)
                    val note = res.getOrNull()
                    if (note != null) {
                        _uiState.update {
                            it.copy(
                                structuredNote = note,
                                revealedPracticeIndices = emptySet(),
                                toastMessage = "Generated updated notes"
                            )
                        }
                    } else {
                        _uiState.update { it.copy(toastMessage = res.exceptionOrNull()?.message ?: "Could not regenerate notes") }
                    }
                }
                "Quiz" -> {
                    val res = client.fetchDynamicQuizDetailed(state.courseId, state.selectedTopicId, state.selectedDifficulty, regenerate = true)
                    val data = res.getOrNull()
                    if (data != null) {
                        _uiState.update {
                            it.copy(
                                quizQuestions = data.questions,
                                currentQuizIndex = 0,
                                selectedQuizAnswers = emptyMap(),
                                toastMessage = "Generated new quiz questions"
                            )
                        }
                    } else {
                        _uiState.update { it.copy(toastMessage = res.exceptionOrNull()?.message ?: "Could not regenerate quiz") }
                    }
                }
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private suspend fun loadTopicMaterials(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean
    ) {
        val client = apiClient ?: return
        val (cardsRes, noteRes, quizRes, recsRes) = coroutineScope {
            val c = async { client.fetchDynamicFlashcardsDetailed(courseId, topicId, difficulty, regenerate) }
            val n = async { client.fetchStructuredNotes(courseId, topicId, difficulty, regenerate) }
            val q = async { client.fetchDynamicQuizDetailed(courseId, topicId, difficulty, regenerate) }
            val r = async { client.fetchTopicRecommendations(courseId) }
            listOf(c.await(), n.await(), q.await(), r.await())
        }

        @Suppress("UNCHECKED_CAST")
        val fcData = (cardsRes as Result<FlashcardsFetchResult>).getOrNull()
        @Suppress("UNCHECKED_CAST")
        val noteData = (noteRes as Result<StructuredNoteData>).getOrNull()
        @Suppress("UNCHECKED_CAST")
        val quizData = (quizRes as Result<QuizFetchResult>).getOrNull()
        @Suppress("UNCHECKED_CAST")
        val recs = (recsRes as Result<List<TopicRecommendationUi>>).getOrNull().orEmpty()

        val cards = fcData?.flashcards.orEmpty()
        val quiz = quizData?.questions.orEmpty()
        val firstErr = cardsRes.exceptionOrNull()?.message ?: noteRes.exceptionOrNull()?.message ?: quizRes.exceptionOrNull()?.message

        _uiState.update {
            it.copy(
                isLoading = false,
                flashcards = cards,
                slmConfigured = fcData?.slmConfigured ?: quizData?.slmConfigured ?: it.slmConfigured,
                slmModel = (fcData?.slmModel?.ifBlank { quizData?.slmModel.orEmpty() }) ?: it.slmModel,
                datasetSource = (fcData?.datasetSource?.ifBlank { noteData?.datasetSource.orEmpty() }) ?: it.datasetSource,
                currentCardIndex = 0,
                isCardFlipped = false,
                structuredNote = noteData,
                revealedPracticeIndices = emptySet(),
                quizQuestions = quiz,
                currentQuizIndex = 0,
                selectedQuizAnswers = emptyMap(),
                recommendations = recs,
                errorMessage = if (cards.isEmpty() && noteData == null && quiz.isEmpty()) (firstErr ?: "Could not load topic learning data.") else null
            )
        }
    }

    fun toggleFlipCard() {
        _uiState.update { it.copy(isCardFlipped = !it.isCardFlipped) }
    }

    fun previousCard() {
        _uiState.update {
            val nextIdx = (it.currentCardIndex - 1).coerceAtLeast(0)
            it.copy(currentCardIndex = nextIdx, isCardFlipped = false)
        }
    }

    fun nextCard() {
        _uiState.update {
            val filteredCount = when (it.cardFilter) {
                "need_to_learn" -> it.flashcards.count { c -> c.userStatus == "need_to_learn" }
                "bookmarked" -> it.flashcards.count { c -> c.isBookmarked }
                else -> it.flashcards.size
            }
            val maxIdx = (filteredCount - 1).coerceAtLeast(0)
            val nextIdx = (it.currentCardIndex + 1).coerceAtMost(maxIdx)
            it.copy(currentCardIndex = nextIdx, isCardFlipped = false)
        }
    }

    fun shuffleCards() {
        _uiState.update {
            it.copy(
                flashcards = it.flashcards.shuffled(),
                currentCardIndex = 0,
                isCardFlipped = false,
                toastMessage = "Flashcards shuffled"
            )
        }
    }

    fun setCardFilter(filter: String) {
        _uiState.update { it.copy(cardFilter = filter, currentCardIndex = 0, isCardFlipped = false) }
    }

    fun updateCardProgress(card: FlashcardItem, status: String? = null, bookmarked: Boolean? = null) {
        val nextStatus = status ?: card.userStatus
        val nextBookmark = bookmarked ?: card.isBookmarked
        _uiState.update { state ->
            val updated = state.flashcards.map {
                if (it.id == card.id) it.copy(userStatus = nextStatus, isBookmarked = nextBookmark) else it
            }
            val filteredTotal = when (state.cardFilter) {
                "need_to_learn" -> updated.count { it.userStatus == "need_to_learn" }
                "bookmarked" -> updated.count { it.isBookmarked }
                else -> updated.size
            }
            val shouldAdvance = status != null && state.currentCardIndex < filteredTotal - 1
            val safeIdx = if (shouldAdvance) state.currentCardIndex + 1 else state.currentCardIndex.coerceIn(0, (filteredTotal - 1).coerceAtLeast(0))
            state.copy(
                flashcards = updated,
                currentCardIndex = safeIdx,
                isCardFlipped = if (shouldAdvance) false else state.isCardFlipped,
                toastMessage = when (status) {
                    "known" -> "Marked as Known"
                    "need_to_learn" -> "Added to Need to Learn review queue"
                    else -> if (nextBookmark) "Flashcard bookmarked" else "Bookmark removed"
                }
            )
        }

        val client = apiClient ?: return
        viewModelScope.launch {
            val saveRes = client.saveFlashcardProgress(card.id, nextStatus, nextBookmark)
            if (saveRes.isFailure) {
                _uiState.update { it.copy(toastMessage = saveRes.exceptionOrNull()?.message ?: "Could not save flashcard progress") }
            }
            val recs = client.fetchTopicRecommendations(_uiState.value.courseId).getOrNull()
            if (recs != null) {
                _uiState.update { it.copy(recommendations = recs) }
            }
        }
    }

    fun toggleNoteAction(action: String) {
        val note = _uiState.value.structuredNote ?: return
        val nextVal = if (action == "save") !note.isSaved else !note.isBookmarked
        _uiState.update {
            it.copy(
                structuredNote = if (action == "save") note.copy(isSaved = nextVal) else note.copy(isBookmarked = nextVal),
                toastMessage = when (action) {
                    "save" -> if (nextVal) "Study notes saved to library" else "Removed from saved notes"
                    else -> if (nextVal) "Note bookmarked" else "Note bookmark removed"
                }
            )
        }
        val client = apiClient ?: return
        viewModelScope.launch {
            client.updateNoteBookmark(note.id, action, nextVal)
            if (_uiState.value.showSavedNotes) {
                client.fetchSavedStructuredNotes(_uiState.value.courseId).getOrNull()?.let { list ->
                    _uiState.update { it.copy(savedNotes = list) }
                }
            }
        }
    }

    fun toggleSavedNotes() {
        val currentlyShowing = _uiState.value.showSavedNotes
        if (currentlyShowing) {
            _uiState.update { it.copy(showSavedNotes = false) }
            return
        }
        val client = apiClient ?: return
        viewModelScope.launch {
            val res = client.fetchSavedStructuredNotes(_uiState.value.courseId)
            if (res.isSuccess) {
                _uiState.update { it.copy(savedNotes = res.getOrDefault(emptyList()), showSavedNotes = true) }
            } else {
                _uiState.update { it.copy(toastMessage = res.exceptionOrNull()?.message ?: "Unable to load saved notes") }
            }
        }
    }

    fun openSavedNote(note: SavedNoteSummary) {
        _uiState.update {
            it.copy(
                selectedTopicId = note.topicId,
                selectedDifficulty = note.difficultyLevel,
                selectedTab = "AI Notes",
                showSavedNotes = false,
                isLoading = true,
                quizResult = null,
                revealedPracticeIndices = emptySet()
            )
        }
        viewModelScope.launch {
            loadTopicMaterials(_uiState.value.courseId, note.topicId, note.difficultyLevel, regenerate = false)
        }
    }

    fun togglePracticeReveal(index: Int) {
        _uiState.update { state ->
            val next = if (index in state.revealedPracticeIndices) {
                state.revealedPracticeIndices - index
            } else {
                state.revealedPracticeIndices + index
            }
            state.copy(revealedPracticeIndices = next)
        }
    }

    fun selectQuizAnswer(questionId: Int, answer: String) {
        _uiState.update {
            it.copy(selectedQuizAnswers = it.selectedQuizAnswers + (questionId to answer))
        }
    }

    fun previousQuizQuestion() {
        _uiState.update { it.copy(currentQuizIndex = (it.currentQuizIndex - 1).coerceAtLeast(0)) }
    }

    fun nextQuizQuestion() {
        _uiState.update {
            val maxIdx = (it.quizQuestions.size - 1).coerceAtLeast(0)
            it.copy(currentQuizIndex = (it.currentQuizIndex + 1).coerceAtMost(maxIdx))
        }
    }

    fun submitQuiz() {
        val state = _uiState.value
        if (state.quizQuestions.isEmpty()) return
        val hasUnanswered = state.quizQuestions.any { state.selectedQuizAnswers[it.id].isNullOrBlank() }
        if (hasUnanswered) {
            _uiState.update { it.copy(toastMessage = "Please answer every question before submitting.") }
            return
        }
        val client = apiClient ?: return
        _uiState.update { it.copy(isSubmittingQuiz = true) }

        viewModelScope.launch {
            val res = client.submitDynamicQuiz(
                courseId = state.courseId,
                topicId = state.selectedTopicId,
                difficulty = state.selectedDifficulty,
                answers = state.selectedQuizAnswers
            )
            val data = res.getOrNull()
            val (topicsPayload, recs) = coroutineScope {
                val t = async { client.fetchCourseTopicsDetailed(state.courseId).getOrNull() }
                val r = async { client.fetchTopicRecommendations(state.courseId).getOrNull() }
                t.await() to r.await()
            }
            _uiState.update {
                val updatedTopics = topicsPayload?.topics ?: it.topics
                it.copy(
                    isSubmittingQuiz = false,
                    quizResult = data,
                    topics = updatedTopics,
                    completedTopics = updatedTopics.count { t -> t.masteryStatus == "completed" },
                    totalTopics = updatedTopics.size,
                    masteryPercent = topicsPayload?.masteryPercent ?: it.masteryPercent,
                    recommendedDifficulty = topicsPayload?.recommendedDifficulty ?: it.recommendedDifficulty,
                    recommendations = recs ?: it.recommendations,
                    toastMessage = data?.message ?: res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun handleRecommendationInPlace(rec: TopicRecommendationUi): Boolean {
        val state = _uiState.value
        if (rec.courseId.isNotBlank() && rec.courseId != state.courseId) {
            return false
        }
        val nextTab = when (rec.recommendationType) {
            "repeat_flashcards" -> "Flashcards"
            "take_quiz" -> "Quiz"
            "revise_topic" -> "AI Notes"
            else -> "Flashcards"
        }
        val targetTopic = rec.topicId.ifBlank { state.selectedTopicId }
        val targetDiff = rec.recommendedDifficulty.ifBlank { state.selectedDifficulty }
        _uiState.update {
            it.copy(
                selectedTopicId = targetTopic,
                selectedDifficulty = targetDiff,
                selectedTab = nextTab,
                isLoading = true,
                quizResult = null,
                revealedPracticeIndices = emptySet()
            )
        }
        viewModelScope.launch {
            loadTopicMaterials(state.courseId, targetTopic, targetDiff, regenerate = false)
        }
        return true
    }

    fun onCoachInputChanged(text: String) {
        _uiState.update { it.copy(coachInput = text, coachError = null) }
    }

    fun askConceptCoach() {
        val state = _uiState.value
        val q = state.coachInput.trim()
        if (q.isBlank()) {
            _uiState.update { it.copy(coachError = "Please enter a question about this topic.") }
            return
        }
        val client = apiClient ?: return
        coachJob?.cancel()
        _uiState.update { it.copy(isCoachLoading = true, coachError = null) }
        coachJob = viewModelScope.launch {
            val res = client.sendAiChatWithContext(
                message = q,
                courseId = state.courseId,
                topicId = state.selectedTopicId,
                difficultyLevel = state.selectedDifficulty
            )
            if (res.isSuccess) {
                val answer = res.getOrThrow().trim()
                val formattedTurn = "Q: $q\n\n$answer"
                _uiState.update { current ->
                    val combined = if (current.coachReply.isNullOrBlank()) {
                        formattedTurn
                    } else {
                        "$formattedTurn\n\n──────────────\n\n${current.coachReply}"
                    }
                    current.copy(
                        isCoachLoading = false,
                        coachInput = "",
                        coachError = null,
                        coachReply = combined
                    )
                }
            } else {
                val errMsg = res.exceptionOrNull()?.message ?: "Unable to reach AI Coach right now."
                _uiState.update {
                    it.copy(
                        isCoachLoading = false,
                        coachError = errMsg
                    )
                }
            }
        }
    }

    fun toggleCourseBookmark() {
        val next = !_uiState.value.isBookmarked
        _uiState.update {
            it.copy(
                isBookmarked = next,
                toastMessage = if (next) "Course bookmarked" else "Course bookmark removed"
            )
        }
        val client = apiClient ?: return
        viewModelScope.launch {
            client.bookmarkCourse(_uiState.value.courseId, next)
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
