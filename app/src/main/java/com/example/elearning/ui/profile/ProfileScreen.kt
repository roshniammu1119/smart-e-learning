package com.example.elearning.ui.profile

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elearning.ui.common.ProfileAvatar

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onEditProfileClicked: () -> Unit,
    onSaveProfile: (
        fullName: String,
        email: String,
        profileDescription: String,
        learningGoals: String,
        interests: String,
        weeklyCommitment: String,
        personalizationSettings: String,
        learningReminders: Boolean
    ) -> Unit,
    onCloseEditProfile: () -> Unit,
    onOpenPicturePicker: () -> Unit,
    onClosePicturePicker: () -> Unit,
    onImageSelected: (Uri) -> Unit,
    onSavePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onPromptDiscard: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onDismissDiscard: () -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onSignOutClicked: () -> Unit,
    onDismissSignOut: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onHelpCenterClicked: () -> Unit,
    onDismissHelpCenter: () -> Unit,
    onPrivacyPolicyClicked: () -> Unit,
    onDismissPrivacyPolicy: () -> Unit,
    onAboutClicked: () -> Unit,
    onDismissAbout: () -> Unit,
    onDismissSnackbar: () -> Unit,
    onSettingsClicked: () -> Unit = {},
    onAchievementsClicked: () -> Unit = {},
    onLearningPathClicked: () -> Unit = {},
    onSkillsClicked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 1. Picture Picker Screen
    if (uiState.isPicturePickerOpen) {
        ProfilePictureEditorScreen(
            currentPhotoUrl = uiState.profilePhoto,
            userName = uiState.fullName,
            selectedLocalUri = uiState.selectedLocalImageUri,
            isLoading = uiState.isLoading,
            onImageSelected = onImageSelected,
            onSavePhoto = onSavePhoto,
            onRemovePhoto = onRemovePhoto,
            onCancel = onClosePicturePicker,
            modifier = modifier
        )
        return
    }

    // 2. Edit Profile Screen
    if (uiState.isEditScreenOpen) {
        EditProfileScreen(
            uiState = uiState,
            onSaveClicked = onSaveProfile,
            onCancelClicked = onCloseEditProfile,
            onChangePhotoClicked = onOpenPicturePicker,
            onPromptDiscard = onPromptDiscard,
            modifier = modifier
        )

        // Discard Confirmation Dialog
        if (uiState.showDiscardChangesDialog) {
            AlertDialog(
                onDismissRequest = onDismissDiscard,
                title = { Text("Discard Unsaved Changes?", fontWeight = FontWeight.Bold) },
                text = { Text("You have unsaved changes. Are you sure you want to discard them and go back?") },
                confirmButton = {
                    Button(
                        onClick = onConfirmDiscard,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("Discard", color = Color.White)
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = onDismissDiscard) {
                        Text("Keep Editing")
                    }
                }
            )
        }
        return
    }

    val snackbarHostState = androidx.compose.runtime.remember { SnackbarHostState() }

    androidx.compose.runtime.LaunchedEffect(uiState.showSuccessSnackbar, uiState.errorMessage) {
        uiState.showSuccessSnackbar?.let {
            snackbarHostState.showSnackbar(it)
            onDismissSnackbar()
        }
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onDismissSnackbar()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color(0xFFF8F9FE),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(16.dp))

                // Top Header: "Your space", Settings Icon & Edit Pencil Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your space",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Settings Button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .clickable { onSettingsClicked() },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val w = size.width
                                val h = size.height
                                drawCircle(Color(0xFF64748B), radius = w * 0.22f, center = Offset(w / 2f, h / 2f), style = Stroke(width = 2f))
                                drawCircle(Color(0xFF64748B), radius = w * 0.42f, center = Offset(w / 2f, h / 2f), style = Stroke(width = 1.8f))
                            }
                        }

                        // Edit Profile Pencil Button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                .clickable { onEditProfileClicked() },
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val w = size.width
                                val h = size.height
                                val pencilPath = Path().apply {
                                    moveTo(w * 0.75f, h * 0.15f)
                                    lineTo(w * 0.88f, h * 0.28f)
                                    lineTo(w * 0.35f, h * 0.81f)
                                    lineTo(w * 0.15f, h * 0.85f)
                                    lineTo(w * 0.19f, h * 0.65f)
                                    close()
                                }
                                drawPath(pencilPath, Color(0xFF2563EB), style = Stroke(width = 2f, cap = StrokeCap.Round))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Profile Header Row (Avatar with Camera badge, Name, Role, Email)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onEditProfileClicked() }
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatar(
                        photo = uiState.profilePhoto,
                        name = uiState.fullName,
                        size = 62.dp,
                        showCameraBadge = true,
                        onClick = onOpenPicturePicker
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.fullName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.profileDescription,
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.email,
                            fontSize = 12.sp,
                            color = Color(0xFF2563EB)
                        )
                    }

                    Text(
                        text = "›",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Clearly Visible Dedicated Action Buttons: Edit Profile and Edit Picture
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditProfileClicked,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF2563EB)
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF93C5FD))
                    ) {
                        Canvas(modifier = Modifier.size(15.dp)) {
                            val w = size.width
                            val h = size.height
                            val pencil = Path().apply {
                                moveTo(w * 0.75f, h * 0.15f)
                                lineTo(w * 0.88f, h * 0.28f)
                                lineTo(w * 0.35f, h * 0.81f)
                                lineTo(w * 0.15f, h * 0.85f)
                                lineTo(w * 0.19f, h * 0.65f)
                                close()
                            }
                            drawPath(pencil, Color(0xFF2563EB), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit Profile",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onOpenPicturePicker,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2563EB),
                            contentColor = Color.White
                        )
                    ) {
                        Canvas(modifier = Modifier.size(15.dp)) {
                            val w = size.width
                            val h = size.height
                            val cam = Path().apply {
                                moveTo(w * 0.1f, h * 0.3f)
                                lineTo(w * 0.35f, h * 0.3f)
                                lineTo(w * 0.42f, h * 0.15f)
                                lineTo(w * 0.58f, h * 0.15f)
                                lineTo(w * 0.65f, h * 0.3f)
                                lineTo(w * 0.9f, h * 0.3f)
                                lineTo(w * 0.9f, h * 0.85f)
                                lineTo(w * 0.1f, h * 0.85f)
                                close()
                            }
                            drawPath(cam, Color.White, style = Stroke(width = 1.8f))
                            drawCircle(Color.White, radius = 2.5f, center = Offset(w * 0.5f, h * 0.55f))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Edit Picture",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Milestone Banner (Light Purple) -> Clickable to Achievements
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFEDE9FE))
                        .clickable { onAchievementsClicked() }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Canvas(modifier = Modifier.size(16.dp)) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val starPath = Path().apply {
                                    moveTo(center.x, center.y - 6f)
                                    quadraticTo(center.x, center.y, center.x + 6f, center.y)
                                    quadraticTo(center.x, center.y, center.x, center.y + 6f)
                                    quadraticTo(center.x, center.y, center.x - 6f, center.y)
                                    quadraticTo(center.x, center.y, center.x - 6f, center.y)
                                    close()
                                }
                                drawPath(starPath, Color(0xFF7C3AED), style = Fill)
                            }
                            Column {
                                Text(
                                    text = uiState.milestoneTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7C3AED)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${uiState.milestoneSubtitle} · View Achievements ›",
                                    fontSize = 11.sp,
                                    color = Color(0xFF5B21B6)
                                )
                            }
                        }

                        // Graduation Cap Icon
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val w = size.width
                            val h = size.height
                            val cap = Path().apply {
                                moveTo(w * 0.5f, h * 0.2f)
                                lineTo(w * 0.95f, h * 0.5f)
                                lineTo(w * 0.5f, h * 0.8f)
                                lineTo(w * 0.05f, h * 0.5f)
                                close()
                            }
                            drawPath(cap, Color(0xFF7C3AED), style = Stroke(width = 1.5f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // MAKE LEARNING YOURS SECTION
                Text(
                    text = "MAKE LEARNING YOURS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Goals & Interests
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditProfileClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Goals & interests",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = uiState.interests.ifEmpty { "Artificial Intelligence · UI/UX" },
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Weekly Commitment
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditProfileClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Weekly commitment",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = uiState.weeklyCommitment,
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Personalization
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditProfileClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Personalization",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = uiState.personalizationSettings,
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Learning Path Roadmap
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLearningPathClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Learning path roadmap",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Step-by-step career milestones",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Skill Toolkit & Practice
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSkillsClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Skill toolkit & practice",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Interactive drills and score analysis",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // COMFORT & CONTROL SECTION
                Text(
                    text = "COMFORT & CONTROL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF94A3B8),
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Learning reminders toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Learning reminders",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }

                            Switch(
                                checked = uiState.learningReminders,
                                onCheckedChange = onToggleReminders,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF2563EB)
                                )
                            )
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // App Settings
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSettingsClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Settings",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Preferences, notifications, cache & account",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Accessibility
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAboutClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Accessibility",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Text size, captions & reduced motion",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Privacy Policy & Account
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPrivacyPolicyClicked() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Privacy & account",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Password, data & connected accounts",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Text(text = "›", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
                        }
                    }
                }
            }

            // Bottom Links & Version Footer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Help center",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        modifier = Modifier.clickable { onHelpCenterClicked() }
                    )
                    Text(
                        text = "Sign out",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.clickable { onSignOutClicked() }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "LearnAI 1.0 · Made for a lifetime of learning",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Sign Out Confirmation Dialog
    if (uiState.showSignOutDialog) {
        AlertDialog(
            onDismissRequest = onDismissSignOut,
            title = { Text("Sign Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to sign out? Your saved details and uploaded profile picture will remain safe on your account.") },
            confirmButton = {
                Button(
                    onClick = onConfirmSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Sign Out", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismissSignOut) {
                    Text("Cancel")
                }
            }
        )
    }

    // Help Center Dialog
    if (uiState.showHelpCenterDialog) {
        AlertDialog(
            onDismissRequest = onDismissHelpCenter,
            title = { Text("Help Center", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Welcome to LearnAI Support!\n\n" +
                    "• AI Recommendations: Powered by your chosen career goals and interests.\n" +
                    "• Edit Profile: Tap the pencil icon at top right to update your info.\n" +
                    "• Profile Photo: Tap the camera icon on your avatar to upload from Gallery.\n" +
                    "• Need assistance? Reach our team at support@learnai.internal."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissHelpCenter) {
                    Text("Got It", color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Privacy Policy Dialog
    if (uiState.showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = onDismissPrivacyPolicy,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "LearnAI Privacy Commitment:\n\n" +
                    "Your personal data, learning progress, and profile photos are securely stored in your dedicated account on the server.\n\n" +
                    "We do not sell your personal data. You have full control over your personalized recommendations and reminder notifications."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissPrivacyPolicy) {
                    Text("Close", color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // About LearnAI Dialog
    if (uiState.showAboutDialog) {
        AlertDialog(
            onDismissRequest = onDismissAbout,
            title = { Text("About LearnAI", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "LearnAI v1.0.0\n" +
                    "Smart E-Learning App with AI-Based Learning Recommendations.\n\n" +
                    "Empowering learners with adaptive curriculums, interactive quizzes, video lectures, and intelligent progress tracking."
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissAbout) {
                    Text("Close", color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
