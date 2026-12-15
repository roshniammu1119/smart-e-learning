package com.example.elearning.ui.main

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.elearning.ui.achievements.AchievementsScreen
import com.example.elearning.ui.achievements.AchievementsViewModel
import com.example.elearning.ui.aiassistant.AiAssistantScreen
import com.example.elearning.ui.aiassistant.AiAssistantViewModel
import com.example.elearning.ui.airecommendations.AiRecommendationsScreen
import com.example.elearning.ui.airecommendations.AiRecommendationsViewModel
import com.example.elearning.ui.analytics.AnalyticsScreen
import com.example.elearning.ui.analytics.AnalyticsViewModel
import com.example.elearning.ui.coursedetails.CourseDetailsScreen
import com.example.elearning.ui.coursedetails.CourseDetailsViewModel
import com.example.elearning.ui.curriculum.CurriculumScreen
import com.example.elearning.ui.curriculum.CurriculumViewModel
import com.example.elearning.ui.explore.ExploreScreen
import com.example.elearning.ui.explore.ExploreViewModel
import com.example.elearning.ui.help.HelpSupportScreen
import com.example.elearning.ui.home.BottomNavigationBar
import com.example.elearning.ui.home.HomeScreen
import com.example.elearning.ui.home.HomeViewModel
import com.example.elearning.ui.learningpath.LearningPathScreen
import com.example.elearning.ui.learningpath.LearningPathViewModel
import com.example.elearning.ui.lessonnotes.LessonNotesScreen
import com.example.elearning.ui.lessonnotes.LessonNotesViewModel
import com.example.elearning.ui.mylearning.MyLearningScreen
import com.example.elearning.ui.mylearning.MyLearningViewModel
import com.example.elearning.ui.notifications.NotificationsScreen
import com.example.elearning.ui.notifications.NotificationsViewModel
import com.example.elearning.ui.planner.StudyPlannerScreen
import com.example.elearning.ui.planner.StudyPlannerViewModel
import com.example.elearning.ui.profile.ProfileScreen
import com.example.elearning.ui.profile.ProfileViewModel
import com.example.elearning.ui.quiz.QuizScreen
import com.example.elearning.ui.quiz.QuizViewModel
import com.example.elearning.ui.quizresults.QuizResultsScreen
import com.example.elearning.ui.quizresults.QuizResultsViewModel
import com.example.elearning.ui.search.SearchScreen
import com.example.elearning.ui.search.SearchViewModel
import com.example.elearning.ui.settings.SettingsScreen
import com.example.elearning.ui.skills.SkillsScreen
import com.example.elearning.ui.skills.SkillsViewModel
import com.example.elearning.ui.learning.InteractiveLearningScreen
import com.example.elearning.ui.learning.InteractiveLearningViewModel

@Composable
fun MainScreen(
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application

    // Navigation Stack preserving full screen history
    val navStack = remember { mutableStateListOf<ScreenNav>(ScreenNav.Main) }
    val currentScreen = navStack.lastOrNull() ?: ScreenNav.Main

    val homeViewModel = remember { HomeViewModel(application) }
    val exploreViewModel = remember { ExploreViewModel(application) }
    val myLearningViewModel = remember { MyLearningViewModel(application) }
    val profileViewModel = remember { ProfileViewModel(application) }
    val courseDetailsViewModel = remember { CourseDetailsViewModel(application) }
    val interactiveLearningViewModel = remember { InteractiveLearningViewModel(application) }
    val quizViewModel = remember { QuizViewModel(application) }
    val quizResultsViewModel = remember { QuizResultsViewModel() }
    val notificationsViewModel = remember { NotificationsViewModel(application) }
    val achievementsViewModel = remember { AchievementsViewModel(application) }
    val aiAssistantViewModel = remember { AiAssistantViewModel(application) }
    val aiRecommendationsViewModel = remember { AiRecommendationsViewModel(application) }
    val analyticsViewModel = remember { AnalyticsViewModel(application) }
    val studyPlannerViewModel = remember { StudyPlannerViewModel(application) }
    val learningPathViewModel = remember { LearningPathViewModel() }
    val skillsViewModel = remember { SkillsViewModel() }
    val curriculumViewModel = remember { CurriculumViewModel(application) }
    val lessonNotesViewModel = remember { LessonNotesViewModel(application) }
    val searchViewModel = remember { SearchViewModel() }

    val homeUiState by homeViewModel.uiState.collectAsState()
    val exploreUiState by exploreViewModel.uiState.collectAsState()
    val myLearningUiState by myLearningViewModel.uiState.collectAsState()
    val profileUiState by profileViewModel.uiState.collectAsState()
    val courseDetailsUiState by courseDetailsViewModel.uiState.collectAsState()
    val interactiveLearningUiState by interactiveLearningViewModel.uiState.collectAsState()
    val quizUiState by quizViewModel.uiState.collectAsState()
    val quizResultsUiState by quizResultsViewModel.uiState.collectAsState()
    val notificationsUiState by notificationsViewModel.uiState.collectAsState()
    val achievementsUiState by achievementsViewModel.uiState.collectAsState()
    val aiAssistantUiState by aiAssistantViewModel.uiState.collectAsState()
    val aiRecommendationsUiState by aiRecommendationsViewModel.uiState.collectAsState()
    val analyticsUiState by analyticsViewModel.uiState.collectAsState()
    val studyPlannerUiState by studyPlannerViewModel.uiState.collectAsState()
    val learningPathUiState by learningPathViewModel.uiState.collectAsState()
    val skillsUiState by skillsViewModel.uiState.collectAsState()
    val curriculumUiState by curriculumViewModel.uiState.collectAsState()
    val lessonNotesUiState by lessonNotesViewModel.uiState.collectAsState()
    val searchUiState by searchViewModel.uiState.collectAsState()

    // Sync profile updates (name, photo, and recommendations) automatically to Home screen
    LaunchedEffect(profileUiState.fullName, profileUiState.profilePhoto) {
        homeViewModel.updateUser(profileUiState.fullName, profileUiState.profilePhoto)
        aiRecommendationsViewModel.loadRecommendations()
    }

    // Ensure app starts strictly on Home tab and refresh profile on entry
    LaunchedEffect(Unit) {
        homeViewModel.onTabSelected(0) // Root tab is ALWAYS Home
        profileViewModel.onCloseEditProfile()
        profileViewModel.onClosePicturePicker()
        profileViewModel.loadProfile()
    }

    LaunchedEffect(homeUiState.selectedTab, currentScreen) {
        if (currentScreen == ScreenNav.Main) {
            homeViewModel.loadUserData()
            if (homeUiState.selectedTab == 2) {
                myLearningViewModel.loadEnrolledCourses()
            }
        } else if (currentScreen is ScreenNav.Analytics) {
            analyticsViewModel.loadAnalytics()
        } else if (currentScreen is ScreenNav.Achievements) {
            achievementsViewModel.loadAchievements()
        } else if (currentScreen is ScreenNav.StudyPlanner) {
            studyPlannerViewModel.loadPlanner()
        } else if (currentScreen is ScreenNav.Notifications) {
            notificationsViewModel.loadNotifications()
        }
    }

    // Universal Back Navigation Function
    fun navigateBack(): Boolean {
        // 1. Picture Picker subscreen back
        if (profileUiState.isPicturePickerOpen) {
            profileViewModel.onClosePicturePicker()
            return true
        }
        // 2. Edit Profile subscreen back
        if (profileUiState.isEditScreenOpen) {
            profileViewModel.onCloseEditProfile()
            return true
        }
        // 3. Stack-based secondary screen back
        if (navStack.size > 1) {
            navStack.removeAt(navStack.lastIndex)
            return true
        }
        // 4. If on Explore/Learning/Profile tab at root, return to Home tab
        if (homeUiState.selectedTab != 0) {
            homeViewModel.onTabSelected(0)
            return true
        }
        return false // At Home root
    }

    // Android Gesture & Physical System Back Handler
    val canNavigateBack = profileUiState.isPicturePickerOpen ||
            profileUiState.isEditScreenOpen ||
            navStack.size > 1 ||
            homeUiState.selectedTab != 0

    BackHandler(enabled = canNavigateBack) {
        navigateBack()
    }

    when (currentScreen) {
        is ScreenNav.CourseDetails -> {
            LaunchedEffect(currentScreen.courseId) {
                courseDetailsViewModel.loadCourseDetails(currentScreen.courseId)
            }
            CourseDetailsScreen(
                uiState = courseDetailsUiState,
                onEnrollClicked = {
                    courseDetailsViewModel.onEnrollClicked()
                    navStack.add(ScreenNav.TopicLearning(currentScreen.courseId))
                },
                onBookmarkToggled = {
                    courseDetailsViewModel.onBookmarkToggled()
                },
                onViewCurriculumClicked = {
                    navStack.add(ScreenNav.Curriculum(currentScreen.courseId))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.TopicLearning -> {
            LaunchedEffect(currentScreen.courseId, currentScreen.topicId, currentScreen.initialTab) {
                interactiveLearningViewModel.loadCourse(
                    courseId = currentScreen.courseId,
                    initialTopicId = currentScreen.topicId,
                    initialTab = currentScreen.initialTab
                )
            }
            InteractiveLearningScreen(
                uiState = interactiveLearningUiState,
                onTopicSelected = { interactiveLearningViewModel.selectTopic(it) },
                onDifficultySelected = { interactiveLearningViewModel.selectDifficulty(it) },
                onTabSelected = { interactiveLearningViewModel.onTabSelected(it) },
                onRegenerateClicked = { interactiveLearningViewModel.regenerateCurrentTab() },
                onRetryClicked = { interactiveLearningViewModel.retryLoad() },
                onBookmarkCourseToggled = { interactiveLearningViewModel.toggleCourseBookmark() },
                onNotesListClicked = { navStack.add(ScreenNav.LessonNotes(currentScreen.courseId)) },
                onFlipCard = { interactiveLearningViewModel.toggleFlipCard() },
                onPrevCard = { interactiveLearningViewModel.previousCard() },
                onNextCard = { interactiveLearningViewModel.nextCard() },
                onShuffleCards = { interactiveLearningViewModel.shuffleCards() },
                onCardFilterChanged = { interactiveLearningViewModel.setCardFilter(it) },
                onMarkCardStatus = { card, status -> interactiveLearningViewModel.updateCardProgress(card, status = status) },
                onToggleCardBookmark = { card -> interactiveLearningViewModel.updateCardProgress(card, bookmarked = !card.isBookmarked) },
                onNoteAction = { interactiveLearningViewModel.toggleNoteAction(it) },
                onToggleSavedNotes = { interactiveLearningViewModel.toggleSavedNotes() },
                onOpenSavedNote = { interactiveLearningViewModel.openSavedNote(it) },
                onTogglePracticeReveal = { interactiveLearningViewModel.togglePracticeReveal(it) },
                onQuizAnswerSelected = { qid, ans -> interactiveLearningViewModel.selectQuizAnswer(qid, ans) },
                onPrevQuizQuestion = { interactiveLearningViewModel.previousQuizQuestion() },
                onNextQuizQuestion = { interactiveLearningViewModel.nextQuizQuestion() },
                onSubmitQuiz = { interactiveLearningViewModel.submitQuiz() },
                onCoachInputChanged = { interactiveLearningViewModel.onCoachInputChanged(it) },
                onAskCoachClicked = { interactiveLearningViewModel.askConceptCoach() },
                onRecommendationClicked = { rec ->
                    val handled = interactiveLearningViewModel.handleRecommendationInPlace(rec)
                    if (!handled && rec.courseId.isNotBlank()) {
                        navStack.add(ScreenNav.TopicLearning(rec.courseId, rec.topicId))
                    }
                },
                onBackClicked = {
                    myLearningViewModel.loadEnrolledCourses()
                    navigateBack()
                },
                onClearToast = { interactiveLearningViewModel.clearToast() },
                modifier = modifier
            )
        }
        is ScreenNav.Quiz -> {
            LaunchedEffect(currentScreen.courseId) {
                quizViewModel.loadQuiz(currentScreen.courseId)
            }
            QuizScreen(
                uiState = quizUiState,
                onOptionSelected = { quizViewModel.onOptionSelected(it) },
                onSubmitAnswerClicked = {
                    quizViewModel.onSubmitAnswerClicked { score ->
                        navStack.add(ScreenNav.QuizResults(currentScreen.courseId, score))
                    }
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.QuizResults -> {
            LaunchedEffect(currentScreen.courseId, currentScreen.score) {
                quizResultsViewModel.setResult(currentScreen.courseId, currentScreen.score)
            }
            QuizResultsScreen(
                uiState = quizResultsUiState,
                onContinueLearningClicked = {
                    navigateBack()
                },
                onReviewAllAnswersClicked = {
                    navStack.add(ScreenNav.TopicLearning(currentScreen.courseId, initialTab = "Quiz"))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Notifications -> {
            NotificationsScreen(
                uiState = notificationsUiState,
                onFilterSelected = { notificationsViewModel.onFilterSelected(it) },
                onMarkAllReadClicked = { notificationsViewModel.onMarkAllReadClicked() },
                onNotificationClicked = { notificationsViewModel.onNotificationClicked(it) },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Settings -> {
            SettingsScreen(
                fullName = profileUiState.fullName,
                email = profileUiState.email,
                profilePhoto = profileUiState.profilePhoto,
                onBackClicked = {
                    navigateBack()
                },
                onEditProfileClicked = {
                    navigateBack()
                    homeViewModel.onTabSelected(3)
                    profileViewModel.onOpenEditProfile()
                },
                onChangePictureClicked = {
                    navigateBack()
                    homeViewModel.onTabSelected(3)
                    profileViewModel.onOpenPicturePicker()
                },
                onHelpCenterClicked = {
                    navStack.add(ScreenNav.HelpSupport)
                },
                onSignOutClicked = onSignOut,
                modifier = modifier
            )
        }
        is ScreenNav.HelpSupport -> {
            HelpSupportScreen(
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Search -> {
            SearchScreen(
                uiState = searchUiState,
                onSearchQueryChanged = { searchViewModel.onSearchQueryChanged(it) },
                onClearSearch = { searchViewModel.onClearSearch() },
                onRemoveFilter = { searchViewModel.onRemoveFilter(it) },
                onBookmarkToggled = { searchViewModel.onBookmarkToggled(it) },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Achievements -> {
            AchievementsScreen(
                uiState = achievementsUiState.copy(recipientName = profileUiState.fullName),
                onDownloadPdfClicked = { achievementsViewModel.onDownloadPdfClicked() },
                onShareClicked = { achievementsViewModel.onShareClicked() },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.AiAssistant -> {
            AiAssistantScreen(
                uiState = aiAssistantUiState,
                onInputMessageChanged = { aiAssistantViewModel.onInputMessageChanged(it) },
                onSendMessage = { aiAssistantViewModel.onSendMessage() },
                onQuickPromptClicked = { aiAssistantViewModel.onQuickPromptClicked(it) },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.AiRecommendations -> {
            AiRecommendationsScreen(
                uiState = aiRecommendationsUiState,
                onCardClicked = { courseId ->
                    navStack.add(ScreenNav.CourseDetails(courseId))
                },
                onRefineInterestsClicked = {
                    navigateBack()
                    homeViewModel.onTabSelected(3)
                    profileViewModel.onOpenEditProfile()
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Analytics -> {
            AnalyticsScreen(
                uiState = analyticsUiState,
                onFilterSelected = { analyticsViewModel.onFilterSelected(it) },
                onSkillPerformanceClicked = {
                    navStack.add(ScreenNav.Skills)
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.StudyPlanner -> {
            StudyPlannerScreen(
                uiState = studyPlannerUiState,
                onDateSelected = { studyPlannerViewModel.onDateSelected(it) },
                onToggleReminder = { studyPlannerViewModel.onToggleReminder(it) },
                onScheduleSessionClicked = { studyPlannerViewModel.onScheduleSessionClicked() },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.LearningPath -> {
            LearningPathScreen(
                uiState = learningPathUiState,
                onContinuePathClicked = {
                    navStack.add(ScreenNav.CourseDetails("c1"))
                },
                onRoadmapItemClicked = { courseId ->
                    navStack.add(ScreenNav.CourseDetails(courseId))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Skills -> {
            SkillsScreen(
                uiState = skillsUiState,
                onPracticeClicked = { courseId ->
                    navStack.add(ScreenNav.TopicLearning(courseId, initialTab = "Quiz"))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Curriculum -> {
            LaunchedEffect(currentScreen.courseId) {
                curriculumViewModel.loadCurriculum(currentScreen.courseId)
            }
            CurriculumScreen(
                uiState = curriculumUiState,
                onModuleToggled = { curriculumViewModel.toggleModuleExpansion(it) },
                onContinueClicked = {
                    val targetTopic = curriculumUiState.currentLessonId.ifEmpty { "" }
                    navStack.add(ScreenNav.TopicLearning(currentScreen.courseId, targetTopic))
                },
                onLessonClick = { topicId ->
                    navStack.add(ScreenNav.TopicLearning(currentScreen.courseId, topicId))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.LessonNotes -> {
            LaunchedEffect(currentScreen.courseId) {
                lessonNotesViewModel.loadNotes(currentScreen.courseId)
            }
            LessonNotesScreen(
                uiState = lessonNotesUiState,
                onFilterSelected = { lessonNotesViewModel.onFilterSelected(it) },
                onNewNoteChanged = { lessonNotesViewModel.onNewNoteChanged(it) },
                onAddNoteClicked = { lessonNotesViewModel.onAddNoteClicked() },
                onNoteClicked = {
                    navStack.add(ScreenNav.TopicLearning(currentScreen.courseId))
                },
                onBackClicked = {
                    navigateBack()
                },
                modifier = modifier
            )
        }
        is ScreenNav.Main -> {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = Color(0xFFF8F9FE),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    // Show 4-tab bottom navigation only on root screen tabs
                    if (!profileUiState.isEditScreenOpen && !profileUiState.isPicturePickerOpen) {
                        BottomNavigationBar(
                            selectedTab = homeUiState.selectedTab,
                            onTabSelected = { index ->
                                homeViewModel.onTabSelected(index)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    when (homeUiState.selectedTab) {
                        0 -> HomeScreen(
                            uiState = homeUiState,
                            onSearchChanged = { homeViewModel.onSearchQueryChanged(it) },
                            onSearchClicked = {
                                navStack.add(ScreenNav.Search)
                            },
                            onCourseClicked = { courseId ->
                                navStack.add(ScreenNav.CourseDetails(courseId))
                            },
                            onExploreClicked = {
                                homeViewModel.onTabSelected(1)
                            },
                            onMyLearningClicked = {
                                homeViewModel.onTabSelected(2)
                            },
                            onProfileAvatarClicked = {
                                homeViewModel.onTabSelected(3)
                            },
                            onNotificationsClicked = {
                                navStack.add(ScreenNav.Notifications)
                            },
                            onStudyPlannerClicked = {
                                navStack.add(ScreenNav.StudyPlanner)
                            },
                            onAnalyticsClicked = {
                                navStack.add(ScreenNav.Analytics)
                            },
                            onAiAssistantClicked = {
                                navStack.add(ScreenNav.AiAssistant)
                            },
                            onAiRecommendationsClicked = {
                                navStack.add(ScreenNav.AiRecommendations)
                            }
                        )
                        1 -> ExploreScreen(
                            uiState = exploreUiState,
                            onSearchQueryChanged = { exploreViewModel.onSearchQueryChanged(it) },
                            onCategorySelected = { exploreViewModel.onCategorySelected(it) },
                            onCourseBookmarkToggled = { exploreViewModel.onCourseBookmarkToggled(it) },
                            onEnrollClicked = { courseId ->
                                exploreViewModel.onEnrollClicked(courseId)
                                navStack.add(ScreenNav.CourseDetails(courseId))
                            },
                            onCourseClicked = { courseId ->
                                navStack.add(ScreenNav.CourseDetails(courseId))
                            },
                            onSearchClicked = {
                                exploreViewModel.onSearchSubmitted()
                            }
                        )
                        2 -> {
                            LaunchedEffect(Unit) {
                                myLearningViewModel.loadEnrolledCourses()
                            }
                            MyLearningScreen(
                                uiState = myLearningUiState,
                                onFilterSelected = { myLearningViewModel.onFilterSelected(it) },
                                onCourseClicked = { courseId ->
                                    val enrolled = myLearningUiState.courses.find { it.id == courseId }
                                    val topicId = enrolled?.currentLessonId?.takeIf { it.isNotBlank() } ?: ""
                                    navStack.add(ScreenNav.TopicLearning(courseId, topicId))
                                }
                            )
                        }
                        3 -> ProfileScreen(
                            uiState = profileUiState,
                            onEditProfileClicked = { profileViewModel.onOpenEditProfile() },
                            onSaveProfile = { fullName, email, desc, goals, interests, commitment, personalization, reminders ->
                                profileViewModel.onSaveProfile(fullName, email, desc, goals, interests, commitment, personalization, reminders)
                            },
                            onCloseEditProfile = { profileViewModel.onCloseEditProfile() },
                            onOpenPicturePicker = { profileViewModel.onOpenPicturePicker() },
                            onClosePicturePicker = { profileViewModel.onClosePicturePicker() },
                            onImageSelected = { uri -> profileViewModel.onLocalImageSelected(uri) },
                            onSavePhoto = { profileViewModel.onSaveSelectedImage() },
                            onRemovePhoto = { profileViewModel.onRemovePhoto() },
                            onPromptDiscard = { profileViewModel.onPromptDiscardChanges() },
                            onConfirmDiscard = { profileViewModel.onConfirmDiscardChanges() },
                            onDismissDiscard = { profileViewModel.onDismissDiscardChangesDialog() },
                            onToggleReminders = { profileViewModel.onToggleReminders(it) },
                            onSignOutClicked = { profileViewModel.onSignOutClicked() },
                            onDismissSignOut = { profileViewModel.onDismissSignOutDialog() },
                            onConfirmSignOut = {
                                profileViewModel.onDismissSignOutDialog()
                                onSignOut()
                            },
                            onHelpCenterClicked = {
                                navStack.add(ScreenNav.HelpSupport)
                            },
                            onDismissHelpCenter = { profileViewModel.onDismissHelpCenter() },
                            onPrivacyPolicyClicked = { profileViewModel.onPrivacyPolicyClicked() },
                            onDismissPrivacyPolicy = { profileViewModel.onDismissPrivacyPolicy() },
                            onAboutClicked = { profileViewModel.onAboutClicked() },
                            onDismissAbout = { profileViewModel.onDismissAbout() },
                            onDismissSnackbar = { profileViewModel.onDismissSnackbar() },
                            onSettingsClicked = {
                                navStack.add(ScreenNav.Settings)
                            },
                            onAchievementsClicked = {
                                navStack.add(ScreenNav.Achievements)
                            },
                            onLearningPathClicked = {
                                navStack.add(ScreenNav.LearningPath)
                            },
                            onSkillsClicked = {
                                navStack.add(ScreenNav.Skills)
                            }
                        )
                        else -> HomeScreen(
                            uiState = homeUiState,
                            onSearchChanged = { homeViewModel.onSearchQueryChanged(it) }
                        )
                    }
                }
            }
        }
    }
}
