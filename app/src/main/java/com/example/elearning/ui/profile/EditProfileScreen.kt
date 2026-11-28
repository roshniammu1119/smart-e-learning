package com.example.elearning.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.elearning.ui.common.ProfileAvatar

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    uiState: ProfileUiState,
    onSaveClicked: (
        fullName: String,
        email: String,
        profileDescription: String,
        learningGoals: String,
        interests: String,
        weeklyCommitment: String,
        personalizationSettings: String,
        learningReminders: Boolean
    ) -> Unit,
    onCancelClicked: () -> Unit,
    onChangePhotoClicked: () -> Unit,
    onPromptDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fullName by remember { mutableStateOf(uiState.fullName) }
    var email by remember { mutableStateOf(uiState.email) }
    var profileDescription by remember { mutableStateOf(uiState.profileDescription) }
    var learningGoals by remember { mutableStateOf(uiState.learningGoals) }
    var weeklyCommitment by remember { mutableStateOf(uiState.weeklyCommitment) }
    var learningReminders by remember { mutableStateOf(uiState.learningReminders) }

    // Track if user made any edits
    val hasUnsavedChanges by remember(fullName, email, profileDescription, learningGoals, weeklyCommitment, learningReminders) {
        derivedStateOf {
            fullName != uiState.fullName ||
            email != uiState.email ||
            profileDescription != uiState.profileDescription ||
            learningGoals != uiState.learningGoals ||
            weeklyCommitment != uiState.weeklyCommitment ||
            learningReminders != uiState.learningReminders
        }
    }

    // Android Hardware & Gesture Back Handler
    BackHandler {
        if (hasUnsavedChanges) {
            onPromptDiscard()
        } else {
            onCancelClicked()
        }
    }

    val availableInterests = listOf(
        "Artificial Intelligence",
        "Machine Learning",
        "Web Development",
        "App Development",
        "UI/UX Design",
        "Data Science",
        "Programming"
    )

    val currentSelectedInterests = remember(uiState.interests) {
        uiState.interests.split("·", ",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableStateList()
    }

    val commitmentOptions = listOf(
        "2 hours / week",
        "4 hours / week",
        "6 hours / week",
        "8 hours / week",
        "10 hours / week"
    )

    var aiRecommendationsOn by remember { mutableStateOf(true) }
    var learningLevel by remember { mutableStateOf("Intermediate") }
    val levelOptions = listOf("Beginner", "Intermediate", "Advanced")

    var fullNameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Edit Profile",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (hasUnsavedChanges) onPromptDiscard() else onCancelClicked()
                    }) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val w = size.width
                            val h = size.height
                            val p = Path().apply {
                                moveTo(w * 0.7f, 0f)
                                lineTo(w * 0.2f, h * 0.5f)
                                lineTo(w * 0.7f, h)
                            }
                            drawPath(p, Color(0xFF0F172A), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
                        }
                    }
                },
                actions = {
                    TextButton(onClick = {
                        if (hasUnsavedChanges) onPromptDiscard() else onCancelClicked()
                    }) {
                        Text("Cancel", color = Color(0xFF64748B), fontSize = 14.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF8F9FE))
            )
        },
        containerColor = Color(0xFFF8F9FE),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Photo with Camera / Edit overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ProfileAvatar(
                        photo = uiState.profilePhoto,
                        name = fullName,
                        size = 92.dp,
                        showCameraBadge = true,
                        onClick = onChangePhotoClicked
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Change Profile Picture",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2563EB),
                        modifier = Modifier.clickable { onChangePhotoClicked() }
                    )
                }
            }

            // 1. Full Name
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Full Name", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; fullNameError = null },
                        placeholder = { Text("Enter your full name", color = Color(0xFF94A3B8)) },
                        isError = fullNameError != null,
                        supportingText = fullNameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            }

            // 2. Email Address
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Email Address", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; emailError = null },
                        placeholder = { Text("Enter your email", color = Color(0xFF94A3B8)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = emailError != null,
                        supportingText = emailError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            }

            // 3. Profile Description / Role
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Profile Description & Role", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = profileDescription,
                        onValueChange = { profileDescription = it },
                        placeholder = { Text("e.g. Aspiring product designer", color = Color(0xFF94A3B8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            }

            // 4. Learning Goals
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Learning Goals", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = learningGoals,
                        onValueChange = { learningGoals = it },
                        placeholder = { Text("e.g. Master AI-driven systems & UX design", color = Color(0xFF94A3B8)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        minLines = 2,
                        maxLines = 3
                    )
                }
            }

            // 5. Interests (Multiple Selection Chips)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Interests", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableInterests.forEach { interest ->
                            val isSelected = currentSelectedInterests.contains(interest)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) currentSelectedInterests.remove(interest)
                                    else currentSelectedInterests.add(interest)
                                },
                                label = { Text(interest, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                shape = RoundedCornerShape(20.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF2563EB),
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF1F5F9),
                                    labelColor = Color(0xFF334155)
                                )
                            )
                        }
                    }
                }
            }

            // 6. Weekly Learning Commitment
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Weekly Learning Commitment", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(10.dp))
                    commitmentOptions.forEach { opt ->
                        val isSelected = weeklyCommitment.trim().equals(opt, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { weeklyCommitment = opt }
                                .background(if (isSelected) Color(0xFFEFF6FF) else Color.Transparent)
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = opt,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF2563EB) else Color(0xFF334155)
                            )
                            RadioButton(
                                selected = isSelected,
                                onClick = { weeklyCommitment = opt },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2563EB))
                            )
                        }
                    }
                }
            }

            // 7. Personalization Settings
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Personalization Settings", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("AI Recommendations", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            Text("Adaptive suggestions based on progress", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Switch(
                            checked = aiRecommendationsOn,
                            onCheckedChange = { aiRecommendationsOn = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF2563EB))
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Learning Level", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        levelOptions.forEach { lvl ->
                            val isSelected = learningLevel == lvl
                            FilterChip(
                                selected = isSelected,
                                onClick = { learningLevel = lvl },
                                label = { Text(lvl, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF7C3AED),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }

            // 8. Learning Reminders
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Learning Reminders", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Daily notifications to keep your streak", fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                    Switch(
                        checked = learningReminders,
                        onCheckedChange = { learningReminders = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF2563EB))
                    )
                }
            }

            // Bottom Save & Cancel Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        var hasError = false
                        if (fullName.trim().isEmpty()) {
                            fullNameError = "Full name is required"
                            hasError = true
                        }
                        if (email.trim().isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
                            emailError = "Valid email is required"
                            hasError = true
                        }
                        if (!hasError) {
                            val joinedInterests = currentSelectedInterests.joinToString(" · ")
                            val personalizationStr = "AI Recs: ${if (aiRecommendationsOn) "ON" else "OFF"} · $learningLevel"
                            onSaveClicked(
                                fullName.trim(),
                                email.trim(),
                                profileDescription.trim(),
                                learningGoals.trim(),
                                joinedInterests,
                                weeklyCommitment,
                                personalizationStr,
                                learningReminders
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Save Changes", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (hasUnsavedChanges) onPromptDiscard() else onCancelClicked()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Text("Cancel", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
