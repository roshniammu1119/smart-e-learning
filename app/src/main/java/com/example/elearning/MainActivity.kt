package com.example.elearning

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.elearning.data.api.ApiClient
import com.example.elearning.ui.forgotpassword.ForgotPasswordScreen
import com.example.elearning.ui.forgotpassword.ForgotPasswordViewModel
import com.example.elearning.ui.goals.GoalsScreen
import com.example.elearning.ui.goals.GoalsViewModel
import com.example.elearning.ui.interests.InterestsScreen
import com.example.elearning.ui.interests.InterestsViewModel
import com.example.elearning.ui.main.MainScreen
import com.example.elearning.ui.onboarding.OnboardingScreen
import com.example.elearning.ui.onboarding.OnboardingViewModel
import com.example.elearning.ui.planready.PlanReadyScreen
import com.example.elearning.ui.planready.PlanReadyViewModel
import com.example.elearning.ui.resetpassword.ResetPasswordScreen
import com.example.elearning.ui.resetpassword.ResetPasswordViewModel
import com.example.elearning.ui.signin.SignInScreen
import com.example.elearning.ui.signin.SignInViewModel
import com.example.elearning.ui.signup.SignUpScreen
import com.example.elearning.ui.signup.SignUpViewModel
import com.example.elearning.ui.splash.SplashScreen
import com.example.elearning.ui.splash.SplashViewModel
import com.example.elearning.ui.theme.ELearningTheme
import com.example.elearning.ui.welcome.WelcomeAction
import com.example.elearning.ui.welcome.WelcomeScreen
import com.example.elearning.ui.welcome.WelcomeViewModel

class MainActivity : ComponentActivity() {

    private val apiClient by lazy { ApiClient(applicationContext) }

    private val splashViewModel: SplashViewModel by viewModels()
    private val onboardingViewModel: OnboardingViewModel by viewModels()
    private val welcomeViewModel: WelcomeViewModel by viewModels()
    private val signInViewModel: SignInViewModel by viewModels()
    private val signUpViewModel: SignUpViewModel by viewModels()
    private val forgotPasswordViewModel: ForgotPasswordViewModel by viewModels()
    private val resetPasswordViewModel: ResetPasswordViewModel by viewModels()
    private val interestsViewModel: InterestsViewModel by viewModels()
    private val goalsViewModel: GoalsViewModel by viewModels()
    private val planReadyViewModel: PlanReadyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            ELearningTheme {
                val splashUiState by splashViewModel.uiState.collectAsState()
                val onboardingUiState by onboardingViewModel.uiState.collectAsState()
                val welcomeUiState by welcomeViewModel.uiState.collectAsState()
                val signInUiState by signInViewModel.uiState.collectAsState()
                val signUpUiState by signUpViewModel.uiState.collectAsState()
                val forgotPasswordUiState by forgotPasswordViewModel.uiState.collectAsState()
                val resetPasswordUiState by resetPasswordViewModel.uiState.collectAsState()
                val interestsUiState by interestsViewModel.uiState.collectAsState()
                val goalsUiState by goalsViewModel.uiState.collectAsState()
                val planReadyUiState by planReadyViewModel.uiState.collectAsState()

                var isLoggedIn by remember { mutableStateOf(apiClient.hasActiveSession()) }

                // Synchronize login state from Splash session check
                LaunchedEffect(splashUiState.isAuthenticated) {
                    if (splashUiState.isAuthenticated) {
                        isLoggedIn = true
                    }
                }

                // Route to SignIn screen when session check finishes without authenticated session
                LaunchedEffect(splashUiState.showSignIn) {
                    if (splashUiState.showSignIn && !apiClient.hasActiveSession()) {
                        isLoggedIn = false
                        welcomeViewModel.onSignInClicked()
                    }
                }

                // Synchronize login success from SignInScreen
                LaunchedEffect(signInUiState.isSuccess) {
                    if (signInUiState.isSuccess) {
                        apiClient.setLoggedIn(true)
                        isLoggedIn = true
                    }
                }

                // Synchronize registration success from SignUpScreen
                LaunchedEffect(signUpUiState.isSuccess) {
                    if (signUpUiState.isSuccess) {
                        apiClient.setLoggedIn(true)
                        isLoggedIn = true
                        android.widget.Toast.makeText(
                            this@MainActivity,
                            "Account created successfully! Welcome to LearnAI.",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // Handle sign-out cleanly
                fun performSignOut() {
                    apiClient.logout()
                    isLoggedIn = false
                    welcomeViewModel.onSignInClicked()
                    signInViewModel.reset()
                    signUpViewModel.reset()
                    interestsViewModel.reset()
                    goalsViewModel.reset()
                    planReadyViewModel.reset()
                    forgotPasswordViewModel.reset()
                    resetPasswordViewModel.reset()
                    splashViewModel.showSignInScreen()
                    android.widget.Toast.makeText(
                        this@MainActivity,
                        "You have been signed out safely. All account data is saved.",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }

                // Handle Android Back Gesture on Welcome & Authentication screens
                val canAuthBack = !isLoggedIn && (
                    welcomeUiState.selectedAction != null ||
                    welcomeUiState.isFinished ||
                    splashUiState.showSignIn
                )
                BackHandler(enabled = canAuthBack) {
                    if (welcomeUiState.selectedAction == WelcomeAction.CREATE_ACCOUNT) {
                        when {
                            signUpUiState.navigateToSignIn -> signUpViewModel.resetNavigation()
                            signUpUiState.isSuccess -> {
                                when {
                                    planReadyUiState.isFinished -> { }
                                    goalsUiState.isFinished -> planReadyViewModel.reset()
                                    interestsUiState.isFinished -> goalsViewModel.reset()
                                    else -> signUpViewModel.reset()
                                }
                            }
                            else -> {
                                welcomeViewModel.reset()
                                signUpViewModel.reset()
                            }
                        }
                    } else if (welcomeUiState.selectedAction == WelcomeAction.SIGN_IN || splashUiState.showSignIn) {
                        when {
                            signInUiState.navigateToCreateAccount -> signInViewModel.resetNavigation()
                            signInUiState.navigateToForgotPassword -> {
                                if (forgotPasswordUiState.navigateToResetPassword) {
                                    forgotPasswordViewModel.resetNavigation()
                                } else {
                                    signInViewModel.resetNavigation()
                                    forgotPasswordViewModel.reset()
                                }
                            }
                            else -> {
                                finish()
                            }
                        }
                    } else {
                        welcomeViewModel.reset()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF8F9FE)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        when {
                            !splashUiState.isFinished -> {
                                SplashScreen(
                                    onFinished = {
                                        splashViewModel.onGetStartedClicked()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            isLoggedIn -> {
                                key(apiClient.getLoggedInUserId()) {
                                    MainScreen(
                                        onSignOut = {
                                            performSignOut()
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            !welcomeUiState.isFinished -> {
                                WelcomeScreen(
                                    onCreateAccountClicked = {
                                        welcomeViewModel.onCreateAccountClicked()
                                    },
                                    onSignInClicked = {
                                        welcomeViewModel.onSignInClicked()
                                    },
                                    onContinueAsGuestClicked = {
                                        apiClient.setGuestMode(true)
                                        apiClient.setLoggedIn(true)
                                        isLoggedIn = true
                                    },
                                    onExitApp = {
                                        finish()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            welcomeUiState.selectedAction == WelcomeAction.CREATE_ACCOUNT -> {
                                when {
                                    signUpUiState.navigateToSignIn -> {
                                        SignInScreen(
                                            uiState = signInUiState,
                                            onEmailChanged = { signInViewModel.onEmailChanged(it) },
                                            onPasswordChanged = { signInViewModel.onPasswordChanged(it) },
                                            onTogglePasswordVisibility = { signInViewModel.onTogglePasswordVisibility() },
                                            onSignInClicked = { signInViewModel.onSignInClicked() },
                                            onGoogleSignInClicked = { signInViewModel.onGoogleSignInClicked() },
                                            onForgotPasswordClicked = { signInViewModel.onForgotPasswordClicked() },
                                            onCreateAccountClicked = {
                                                signUpViewModel.resetNavigation()
                                            },
                                            onBackClicked = {
                                                signUpViewModel.resetNavigation()
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    signUpUiState.isSuccess -> {
                                        when {
                                            planReadyUiState.isFinished -> {
                                                apiClient.setLoggedIn(true)
                                                isLoggedIn = true
                                            }
                                            goalsUiState.isFinished -> {
                                                PlanReadyScreen(
                                                    uiState = planReadyUiState,
                                                    onStartLearningClicked = {
                                                        planReadyViewModel.onStartLearningClicked()
                                                        apiClient.setLoggedIn(true)
                                                        isLoggedIn = true
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            interestsUiState.isFinished -> {
                                                GoalsScreen(
                                                    uiState = goalsUiState,
                                                    onCareerGoalChanged = { goalsViewModel.onCareerGoalChanged(it) },
                                                    onExperienceLevelSelected = { goalsViewModel.onExperienceLevelSelected(it) },
                                                    onWeeklyHoursSelected = { goalsViewModel.onWeeklyHoursSelected(it) },
                                                    onBuildPlanClicked = { goalsViewModel.onBuildPlanClicked() },
                                                    onBackClicked = {
                                                        interestsViewModel.reset()
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            else -> {
                                                InterestsScreen(
                                                    uiState = interestsUiState,
                                                    onInterestClicked = { interestsViewModel.toggleInterest(it) },
                                                    onContinueClicked = { interestsViewModel.onContinueClicked() },
                                                    onBackClicked = {
                                                        signUpViewModel.reset()
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        SignUpScreen(
                                            uiState = signUpUiState,
                                            onFullNameChanged = { signUpViewModel.onFullNameChanged(it) },
                                            onEmailChanged = { signUpViewModel.onEmailChanged(it) },
                                            onPasswordChanged = { signUpViewModel.onPasswordChanged(it) },
                                            onConfirmPasswordChanged = { signUpViewModel.onConfirmPasswordChanged(it) },
                                            onTogglePasswordVisibility = { signUpViewModel.onTogglePasswordVisibility() },
                                            onToggleConfirmPasswordVisibility = { signUpViewModel.onToggleConfirmPasswordVisibility() },
                                            onTermsChanged = { signUpViewModel.onTermsChanged(it) },
                                            onCreateAccountClicked = { signUpViewModel.onCreateAccountClicked() },
                                            onGoogleSignUpClicked = { signUpViewModel.onGoogleSignUpClicked() },
                                            onSignInClicked = {
                                                welcomeViewModel.onSignInClicked()
                                                signUpViewModel.reset()
                                            },
                                            onBackClicked = {
                                                welcomeViewModel.reset()
                                                signUpViewModel.reset()
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                            welcomeUiState.selectedAction == WelcomeAction.SIGN_IN || splashUiState.showSignIn -> {
                                when {
                                    signInUiState.navigateToCreateAccount -> {
                                        SignUpScreen(
                                            uiState = signUpUiState,
                                            onFullNameChanged = { signUpViewModel.onFullNameChanged(it) },
                                            onEmailChanged = { signUpViewModel.onEmailChanged(it) },
                                            onPasswordChanged = { signUpViewModel.onPasswordChanged(it) },
                                            onConfirmPasswordChanged = { signUpViewModel.onConfirmPasswordChanged(it) },
                                            onTogglePasswordVisibility = { signUpViewModel.onTogglePasswordVisibility() },
                                            onToggleConfirmPasswordVisibility = { signUpViewModel.onToggleConfirmPasswordVisibility() },
                                            onTermsChanged = { signUpViewModel.onTermsChanged(it) },
                                            onCreateAccountClicked = { signUpViewModel.onCreateAccountClicked() },
                                            onGoogleSignUpClicked = { signUpViewModel.onGoogleSignUpClicked() },
                                            onSignInClicked = {
                                                signInViewModel.resetNavigation()
                                            },
                                            onBackClicked = {
                                                signInViewModel.resetNavigation()
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    signInUiState.navigateToForgotPassword -> {
                                        when {
                                            forgotPasswordUiState.navigateToResetPassword -> {
                                                ResetPasswordScreen(
                                                    uiState = resetPasswordUiState,
                                                    onNewPasswordChanged = { resetPasswordViewModel.onNewPasswordChanged(it) },
                                                    onConfirmPasswordChanged = { resetPasswordViewModel.onConfirmPasswordChanged(it) },
                                                    onTogglePasswordVisibility = { resetPasswordViewModel.onTogglePasswordVisibility() },
                                                    onToggleConfirmPasswordVisibility = { resetPasswordViewModel.onToggleConfirmPasswordVisibility() },
                                                    onResetPasswordClicked = {
                                                        resetPasswordViewModel.onResetPasswordClicked(
                                                            onSuccess = {
                                                                android.widget.Toast.makeText(
                                                                    this@MainActivity,
                                                                    "Password reset successfully! Please sign in with your new password.",
                                                                    android.widget.Toast.LENGTH_LONG
                                                                ).show()
                                                                resetPasswordViewModel.reset()
                                                                forgotPasswordViewModel.reset()
                                                                signInViewModel.resetNavigation()
                                                            }
                                                        )
                                                    },
                                                    onBackToSignInClicked = {
                                                        resetPasswordViewModel.reset()
                                                        forgotPasswordViewModel.reset()
                                                        signInViewModel.resetNavigation()
                                                    },
                                                    onBackClicked = {
                                                        forgotPasswordViewModel.resetNavigation()
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            else -> {
                                                ForgotPasswordScreen(
                                                    uiState = forgotPasswordUiState,
                                                    onEmailChanged = { forgotPasswordViewModel.onEmailChanged(it) },
                                                    onSendResetLinkClicked = {
                                                        forgotPasswordViewModel.onSendResetLinkClicked()
                                                        resetPasswordViewModel.setEmail(forgotPasswordUiState.email)
                                                    },
                                                    onNavigateToResetPasswordClicked = {
                                                        resetPasswordViewModel.setEmail(forgotPasswordUiState.email)
                                                        forgotPasswordViewModel.onNavigateToResetPassword()
                                                    },
                                                    onBackToSignInClicked = {
                                                        signInViewModel.resetNavigation()
                                                        forgotPasswordViewModel.reset()
                                                    },
                                                    onBackClicked = {
                                                        signInViewModel.resetNavigation()
                                                        forgotPasswordViewModel.reset()
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        SignInScreen(
                                            uiState = signInUiState,
                                            onEmailChanged = { signInViewModel.onEmailChanged(it) },
                                            onPasswordChanged = { signInViewModel.onPasswordChanged(it) },
                                            onTogglePasswordVisibility = { signInViewModel.onTogglePasswordVisibility() },
                                            onSignInClicked = { signInViewModel.onSignInClicked() },
                                            onGoogleSignInClicked = { signInViewModel.onGoogleSignInClicked() },
                                            onForgotPasswordClicked = { signInViewModel.onForgotPasswordClicked() },
                                            onCreateAccountClicked = {
                                                welcomeViewModel.onCreateAccountClicked()
                                                signInViewModel.reset()
                                            },
                                            onBackClicked = {
                                                welcomeViewModel.reset()
                                                signInViewModel.reset()
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                            else -> {
                                WelcomeScreen(
                                    onCreateAccountClicked = {
                                        welcomeViewModel.onCreateAccountClicked()
                                    },
                                    onSignInClicked = {
                                        welcomeViewModel.onSignInClicked()
                                    },
                                    onContinueAsGuestClicked = {
                                        apiClient.setGuestMode(true)
                                        apiClient.setLoggedIn(true)
                                        isLoggedIn = true
                                    },
                                    onExitApp = {
                                        finish()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
