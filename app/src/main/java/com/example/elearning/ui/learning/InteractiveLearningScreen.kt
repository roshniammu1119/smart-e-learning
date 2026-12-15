package com.example.elearning.ui.learning

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun InteractiveLearningScreen(
    uiState: InteractiveLearningUiState,
    onTopicSelected: (String) -> Unit,
    onDifficultySelected: (String) -> Unit,
    onTabSelected: (String) -> Unit,
    onRegenerateClicked: () -> Unit,
    onRetryClicked: () -> Unit,
    onBookmarkCourseToggled: () -> Unit,
    onNotesListClicked: () -> Unit,
    onFlipCard: () -> Unit,
    onPrevCard: () -> Unit,
    onNextCard: () -> Unit,
    onShuffleCards: () -> Unit,
    onCardFilterChanged: (String) -> Unit,
    onMarkCardStatus: (FlashcardItem, String) -> Unit,
    onToggleCardBookmark: (FlashcardItem) -> Unit,
    onNoteAction: (String) -> Unit,
    onToggleSavedNotes: () -> Unit,
    onOpenSavedNote: (SavedNoteSummary) -> Unit,
    onTogglePracticeReveal: (Int) -> Unit,
    onQuizAnswerSelected: (Int, String) -> Unit,
    onPrevQuizQuestion: () -> Unit,
    onNextQuizQuestion: () -> Unit,
    onSubmitQuiz: () -> Unit,
    onCoachInputChanged: (String) -> Unit,
    onAskCoachClicked: () -> Unit,
    onRecommendationClicked: (TopicRecommendationUi) -> Unit,
    onBackClicked: () -> Unit,
    onClearToast: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            kotlinx.coroutines.delay(2400)
            onClearToast()
        }
    }

    val scrollState = rememberScrollState()
    val filteredCards = remember(uiState.flashcards, uiState.cardFilter) {
        when (uiState.cardFilter) {
            "need_to_learn" -> uiState.flashcards.filter { it.userStatus == "need_to_learn" }
            "bookmarked" -> uiState.flashcards.filter { it.isBookmarked }
            else -> uiState.flashcards
        }
    }

    val knownCount = remember(uiState.flashcards) {
        uiState.flashcards.count { it.userStatus == "known" }
    }
    val needLearnCount = remember(uiState.flashcards) {
        uiState.flashcards.count { it.userStatus == "need_to_learn" }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFFF8F9FE)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBackClicked) {
                        Text(
                            text = "←",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    Column {
                        Text(
                            text = uiState.courseTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.completedTopics}/${uiState.totalTopics} topics · ${uiState.masteryPercent}% mastery · Rec: ${uiState.recommendedDifficulty}",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onNotesListClicked,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("My Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onBookmarkCourseToggled,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(if (uiState.isBookmarked) "Saved" else "Save", fontSize = 11.sp)
                    }
                }
            }

            if (uiState.toastMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFDBEAFE))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = uiState.toastMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1D4ED8)
                    )
                }
            }

            // Topic Switcher Row
            if (uiState.topics.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.topics.forEach { topic ->
                        val selected = topic.id == uiState.selectedTopicId
                        val statusTag = when (topic.masteryStatus) {
                            "completed" -> "✓ "
                            "needs_revision" -> "↻ "
                            else -> ""
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onTopicSelected(topic.id) },
                            label = {
                                Text(
                                    text = "$statusTag${topic.orderIndex}. ${topic.subtopicName}",
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }

            // Difficulty Level Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Level:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                    val selected = uiState.selectedDifficulty == lvl
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF2563EB) else Color.White)
                            .border(1.dp, if (selected) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable { onDifficultySelected(lvl) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = lvl,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else Color(0xFF475569)
                        )
                    }
                }
            }

            // Mode Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Flashcards", "AI Notes", "Quiz", "AI Coach").forEach { tab ->
                    val selected = uiState.selectedTab == tab
                    Button(
                        onClick = { onTabSelected(tab) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) Color(0xFF2563EB) else Color.White,
                            contentColor = if (selected) Color.White else Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(tab, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFF2563EB))
                        Text(
                            text = "Generating & loading dynamic topic materials...",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            } else if (uiState.errorMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = Color(0xFFB91C1C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Button(
                            onClick = onRetryClicked,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                        ) {
                            Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                when (uiState.selectedTab) {
                    "Flashcards" -> FlashcardsSection(
                        cards = filteredCards,
                        knownCount = knownCount,
                        needLearnCount = needLearnCount,
                        slmConfigured = uiState.slmConfigured,
                        slmModel = uiState.slmModel,
                        currentIndex = uiState.currentCardIndex.coerceIn(0, (filteredCards.size - 1).coerceAtLeast(0)),
                        isFlipped = uiState.isCardFlipped,
                        filter = uiState.cardFilter,
                        onFilterChanged = onCardFilterChanged,
                        onShuffle = onShuffleCards,
                        onRegenerate = onRegenerateClicked,
                        onFlip = onFlipCard,
                        onPrev = onPrevCard,
                        onNext = onNextCard,
                        onMarkStatus = onMarkCardStatus,
                        onToggleBookmark = onToggleCardBookmark
                    )
                    "AI Notes" -> NotesSection(
                        note = uiState.structuredNote,
                        datasetSource = uiState.datasetSource,
                        savedNotes = uiState.savedNotes,
                        showSavedNotes = uiState.showSavedNotes,
                        revealedPracticeIndices = uiState.revealedPracticeIndices,
                        onSave = { onNoteAction("save") },
                        onBookmark = { onNoteAction("bookmark") },
                        onToggleSavedNotes = onToggleSavedNotes,
                        onOpenSavedNote = onOpenSavedNote,
                        onTogglePracticeReveal = onTogglePracticeReveal,
                        onRegenerate = onRegenerateClicked
                    )
                    "Quiz" -> QuizSection(
                        questions = uiState.quizQuestions,
                        currentIndex = uiState.currentQuizIndex,
                        selectedAnswers = uiState.selectedQuizAnswers,
                        result = uiState.quizResult,
                        isSubmitting = uiState.isSubmittingQuiz,
                        onSelectAnswer = onQuizAnswerSelected,
                        onPrev = onPrevQuizQuestion,
                        onNext = onNextQuizQuestion,
                        onSubmit = onSubmitQuiz,
                        onRegenerate = onRegenerateClicked,
                        onNextRecommendation = onRecommendationClicked
                    )
                    "AI Coach" -> CoachSection(
                        recommendedDifficulty = uiState.recommendedDifficulty,
                        recommendations = uiState.recommendations,
                        coachInput = uiState.coachInput,
                        coachReply = uiState.coachReply,
                        coachError = uiState.coachError,
                        isCoachLoading = uiState.isCoachLoading,
                        onInputChanged = onCoachInputChanged,
                        onAskClicked = onAskCoachClicked,
                        onRecommendationClicked = onRecommendationClicked
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardsSection(
    cards: List<FlashcardItem>,
    knownCount: Int,
    needLearnCount: Int,
    slmConfigured: Boolean,
    slmModel: String,
    currentIndex: Int,
    isFlipped: Boolean,
    filter: String,
    onFilterChanged: (String) -> Unit,
    onShuffle: () -> Unit,
    onRegenerate: () -> Unit,
    onFlip: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onMarkStatus: (FlashcardItem, String) -> Unit,
    onToggleBookmark: (FlashcardItem) -> Unit
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "flashcardFlip"
    )
    val showingBack = rotation > 90f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Known / Need to Learn & SLM Stats Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFECFDF5))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Known: $knownCount", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFFFBEB))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Need to Learn: $needLearnCount", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF5F3FF))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (slmConfigured && slmModel.isNotBlank()) "SLM: $slmModel" else "RAG Dataset Grounded",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF7C3AED)
                )
            }
        }

        // Filter & Action Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All", "need_to_learn" to "Need to Learn", "bookmarked" to "Bookmarked").forEach { (k, label) ->
                FilterChip(
                    selected = filter == k,
                    onClick = { onFilterChanged(k) },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
            OutlinedButton(onClick = onShuffle, enabled = cards.size > 1) {
                Text("Shuffle", fontSize = 11.sp)
            }
            FilledTonalButton(onClick = onRegenerate) {
                Text("Generate New", fontSize = 11.sp)
            }
        }

        val card = cards.getOrNull(currentIndex)
        if (card == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "No flashcards match this filter.",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp
                    )
                    if (filter != "all") {
                        Button(
                            onClick = { onFilterChanged("all") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                        ) {
                            Text("Show All Cards", fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .clickable(onClick = onFlip),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .graphicsLayer {
                            if (showingBack) rotationY = 180f
                        },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (showingBack) "BACK · ANSWER" else "FRONT · QUESTION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                            if (card.conceptTag.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(card.conceptTag, fontSize = 10.sp, color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Text(
                            text = "${currentIndex + 1} / ${cards.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B)
                        )
                    }

                    if (!showingBack) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = card.frontQuestion,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Tap card to flip and reveal answer & explanation",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEFF6FF))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = card.backAnswer,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8)
                            )
                        }
                        if (card.explanation.isNotBlank()) {
                            Text(
                                text = card.explanation,
                                fontSize = 12.sp,
                                color = Color(0xFF334155)
                            )
                        }
                        card.importantPoints.forEach { pt ->
                            Text("• $pt", fontSize = 12.sp, color = Color(0xFF0F172A))
                        }
                        if (card.exampleText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0F172A))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = card.exampleText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(onClick = onPrev, enabled = currentIndex > 0) {
                    Text("Prev", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onToggleBookmark(card) }) {
                    Text(if (card.isBookmarked) "Bookmarked" else "Save Card", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onNext, enabled = currentIndex < cards.lastIndex) {
                    Text("Next", fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onMarkStatus(card, "need_to_learn") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Need to Learn", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                }
                Button(
                    onClick = { onMarkStatus(card, "known") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text("Mark as Known", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun NotesSection(
    note: StructuredNoteData?,
    datasetSource: String,
    savedNotes: List<SavedNoteSummary>,
    showSavedNotes: Boolean,
    revealedPracticeIndices: Set<Int>,
    onSave: () -> Unit,
    onBookmark: () -> Unit,
    onToggleSavedNotes: () -> Unit,
    onOpenSavedNote: (SavedNoteSummary) -> Unit,
    onTogglePracticeReveal: (Int) -> Unit,
    onRegenerate: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (note != null) {
                OutlinedButton(onClick = onSave) {
                    Text(if (note.isSaved) "Saved" else "Save Note", fontSize = 11.sp)
                }
                OutlinedButton(onClick = onBookmark) {
                    Text(if (note.isBookmarked) "Bookmarked" else "Bookmark", fontSize = 11.sp)
                }
            }
            OutlinedButton(onClick = onToggleSavedNotes) {
                Text(if (showSavedNotes) "Hide Library" else "Saved Library", fontSize = 11.sp)
            }
            FilledTonalButton(onClick = onRegenerate) {
                Text("Regenerate", fontSize = 11.sp)
            }
        }

        if (showSavedNotes) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saved & Bookmarked AI Notes", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    if (savedNotes.isEmpty()) {
                        Text(
                            text = "Save or bookmark any topic note to revisit it quickly here.",
                            fontSize = 12.sp,
                            color = Color(0xFF475569)
                        )
                    } else {
                        savedNotes.forEach { sn ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(10.dp))
                                    .clickable { onOpenSavedNote(sn) }
                                    .padding(10.dp)
                            ) {
                                Text(sn.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text("${sn.subtopicName} · ${sn.difficultyLevel}", fontSize = 11.sp, color = Color(0xFF64748B))
                            }
                        }
                    }
                }
            }
        }

        if (note == null) {
            Text("No structured notes loaded for this topic.", fontSize = 13.sp, color = Color(0xFF64748B))
            return
        }

        val resolvedSource = note.datasetSource.ifBlank { datasetSource }
        if (resolvedSource.isNotBlank()) {
            Text("Source: $resolvedSource", fontSize = 11.sp, color = Color(0xFF64748B))
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = note.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFEFF6FF))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(note.difficultyLevel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                    }
                }

                NoteHeading("1. Topic Introduction")
                Text(note.introduction, fontSize = 13.sp, color = Color(0xFF334155))

                NoteHeading("2. Learning Objectives")
                note.objectives.forEach { Text("• $it", fontSize = 12.sp, color = Color(0xFF0F172A)) }

                NoteHeading("3. Important Concepts")
                note.concepts.forEach { (name, detail) ->
                    Text("$name: $detail", fontSize = 12.sp, color = Color(0xFF334155))
                }

                NoteHeading("4. Detailed Explanation")
                Text(note.detailedExplanation, fontSize = 13.sp, color = Color(0xFF334155))

                NoteHeading("5. Key Definitions")
                note.definitions.forEach { (term, def, ex) ->
                    Text("$term — $def (Ex: $ex)", fontSize = 12.sp, color = Color(0xFF0F172A))
                }

                NoteHeading("6. Real-World Examples")
                note.examples.forEach { (title, code, outcome) ->
                    Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F172A))
                            .padding(10.dp)
                    ) {
                        Text(code, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFE2E8F0))
                    }
                    Text(outcome, fontSize = 11.sp, color = Color(0xFF059669))
                }

                NoteHeading("7. Important Points")
                note.importantPoints.forEach { Text("• $it", fontSize = 12.sp, color = Color(0xFF0F172A)) }

                NoteHeading("8. Summary")
                Text(note.summary, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF7C3AED))

                NoteHeading("9. Practice Questions")
                note.practiceQuestions.forEachIndexed { idx, (q, a) ->
                    val revealed = idx in revealedPracticeIndices
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Q${idx + 1}. $q",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onTogglePracticeReveal(idx) }) {
                                Text(if (revealed) "Hide" else "Show Answer", fontSize = 11.sp)
                            }
                        }
                        if (revealed) {
                            Text("Answer: $a", fontSize = 12.sp, color = Color(0xFF059669), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteHeading(title: String) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF2563EB)
    )
}

@Composable
private fun QuizSection(
    questions: List<DynamicQuizQuestionItem>,
    currentIndex: Int,
    selectedAnswers: Map<Int, String>,
    result: TopicQuizResultData?,
    isSubmitting: Boolean,
    onSelectAnswer: (Int, String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    onRegenerate: () -> Unit,
    onNextRecommendation: (TopicRecommendationUi) -> Unit
) {
    if (result != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Assessment Score: ${result.score}% (${result.correctCount}/${result.totalQuestions})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (result.passed) Color(0xFF059669) else Color(0xFFB45309)
                )
                Text(
                    text = "${result.message} · Recommended Difficulty: ${result.recommendedDifficulty}",
                    fontSize = 12.sp,
                    color = Color(0xFF334155)
                )
                result.evaluations.forEachIndexed { idx, ev ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (ev.isCorrect) Color(0xFFECFDF5) else Color(0xFFFEF2F2))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Q${idx + 1} (${ev.questionType}): ${ev.questionText}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text("Your answer: ${ev.userAnswer.ifBlank { "—" }}", fontSize = 11.sp, color = Color(0xFF334155))
                        if (!ev.isCorrect) {
                            Text("Correct answer: ${ev.correctAnswer}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                        }
                        Text(ev.explanation, fontSize = 11.sp, color = Color(0xFF475569))
                    }
                }
                OutlinedButton(onClick = onRegenerate, modifier = Modifier.fillMaxWidth()) {
                    Text("Generate New Dynamic Quiz")
                }
                result.nextRecommendation?.let { rec ->
                    Button(
                        onClick = { onNextRecommendation(rec) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text(rec.recommendedAction)
                    }
                }
            }
        }
        return
    }

    val q = questions.getOrNull(currentIndex)
    if (q == null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No quiz questions found for this topic.", fontSize = 13.sp, color = Color(0xFF64748B))
                Button(onClick = onRegenerate) { Text("Generate Quiz") }
            }
        }
        return
    }

    val currentVal = selectedAnswers[q.id] ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${q.questionType} · ${q.difficultyLevel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF7C3AED)
                    )
                    Text(
                        text = "• Q${currentIndex + 1}/${questions.size} (${selectedAnswers.size} answered)",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
                TextButton(onClick = onRegenerate) {
                    Text("New Questions", fontSize = 11.sp)
                }
            }

            Text(q.questionText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))

            if (q.options.isEmpty() || q.questionType == "FILL_BLANK") {
                OutlinedTextField(
                    value = currentVal,
                    onValueChange = { onSelectAnswer(q.id, it) },
                    label = { Text("Type your answer") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                q.options.forEach { opt ->
                    val chosen = currentVal == opt
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) Color(0xFFEFF6FF) else Color(0xFFF8FAFC))
                            .border(1.dp, if (chosen) Color(0xFF2563EB) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable { onSelectAnswer(q.id, opt) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = opt,
                            fontSize = 13.sp,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            color = if (chosen) Color(0xFF2563EB) else Color(0xFF0F172A)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = onPrev, enabled = currentIndex > 0) {
                    Text("Previous")
                }
                if (currentIndex < questions.lastIndex) {
                    Button(onClick = onNext) { Text("Next") }
                } else {
                    Button(
                        onClick = onSubmit,
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Text(if (isSubmitting) "Grading..." else "Submit Assessment")
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachSection(
    recommendedDifficulty: String,
    recommendations: List<TopicRecommendationUi>,
    coachInput: String,
    coachReply: String?,
    coachError: String?,
    isCoachLoading: Boolean,
    onInputChanged: (String) -> Unit,
    onAskClicked: () -> Unit,
    onRecommendationClicked: (TopicRecommendationUi) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AI Concept Explainer", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                OutlinedTextField(
                    value = coachInput,
                    onValueChange = onInputChanged,
                    label = { Text("Ask about this topic...") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCoachLoading
                )
                Button(
                    onClick = onAskClicked,
                    enabled = !isCoachLoading && coachInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                ) {
                    if (isCoachLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Text("Thinking...")
                        }
                    } else {
                        Text("Ask AI Coach")
                    }
                }
                if (coachError != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFEF2F2))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = coachError,
                                fontSize = 12.sp,
                                color = Color(0xFFB91C1C),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onAskClicked, enabled = coachInput.isNotBlank() && !isCoachLoading) {
                                Text("Retry", fontSize = 11.sp, color = Color(0xFF2563EB))
                            }
                        }
                    }
                }
                if (coachReply != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF5F3FF))
                            .padding(12.dp)
                    ) {
                        Text(coachReply, fontSize = 12.sp, color = Color(0xFF0F172A))
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Personalized Next Steps", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Text("Level: $recommendedDifficulty", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                }
                if (recommendations.isEmpty()) {
                    Text(
                        text = "Review flashcards and complete a topic assessment to receive tailored revision & next-topic paths.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                } else {
                    recommendations.forEach { rec ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .clickable { onRecommendationClicked(rec) }
                                .padding(12.dp)
                        ) {
                            Text("${rec.recommendedAction} (${rec.recommendedDifficulty})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                            Text(rec.reason, fontSize = 11.sp, color = Color(0xFF475569))
                        }
                    }
                }
            }
        }
    }
}
