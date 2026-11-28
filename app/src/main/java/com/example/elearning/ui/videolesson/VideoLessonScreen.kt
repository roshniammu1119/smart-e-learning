package com.example.elearning.ui.videolesson

import android.net.Uri
import android.os.Build
import android.widget.VideoView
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.elearning.ui.theme.ELearningTheme
import kotlinx.coroutines.delay

@Composable
fun VideoLessonScreen(
    uiState: VideoLessonUiState,
    onTabSelected: (String) -> Unit,
    onBookmarkToggled: () -> Unit,
    onCompleteAndNextClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onAskAiClicked: () -> Unit = {},
    onNotesClicked: () -> Unit = {},
    onPlayPauseToggle: () -> Unit = {},
    onPlaybackSpeedToggled: () -> Unit = {},
    onFullscreenToggle: () -> Unit = {},
    onPositionChanged: (Long, Long) -> Unit = { _, _ -> },
    onVideoError: (String) -> Unit = {},
    onVideoReady: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(uiState.currentPositionMs) }
    var totalDurMs by remember { mutableLongStateOf(uiState.durationMs) }
    var isActuallyPlaying by remember { mutableStateOf(false) }

    // Periodically sync position while playing
    LaunchedEffect(isActuallyPlaying) {
        while (isActuallyPlaying) {
            videoViewRef?.let { vv ->
                try {
                    val pos = vv.currentPosition.toLong()
                    val dur = vv.duration.toLong()
                    currentPosMs = pos
                    if (dur > 0) totalDurMs = dur
                    onPositionChanged(pos, totalDurMs)
                } catch (_: Exception) {}
            }
            delay(1000)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFFF8F9FE)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // 1. Top Header: Back Arrow, Course Title & Module/Lesson Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .clickable(onClick = onBackClicked),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        val p = Path().apply {
                            moveTo(w * 0.65f, h * 0.15f)
                            lineTo(w * 0.25f, h * 0.5f)
                            lineTo(w * 0.65f, h * 0.85f)
                        }
                        drawPath(p, Color(0xFF0F172A), style = Stroke(width = 2.5f))
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.courseTitle,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = uiState.moduleLessonInfo,
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Video Player Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (uiState.isFullscreen) 320.dp else 215.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0F172A))
                    .clickable { controlsVisible = !controlsVisible },
                contentAlignment = Alignment.Center
            ) {
                // Native Android VideoView or Educational Placeholder
                if (!uiState.videoAvailable || uiState.videoUrl.isBlank()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0F172A))
                            .padding(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🎬", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Educational video currently unavailable",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.videoErrorMessage ?: "Complete lesson notes, verbatim transcript, and study resources are available below.",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth(0.9f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onTabSelected("Notes") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(text = "Read Lesson Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                } else {
                    key(uiState.lessonId, uiState.videoUrl) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val uri = Uri.parse(uiState.videoUrl)
                                    setVideoURI(uri)

                                    setOnPreparedListener { mp ->
                                        onVideoReady()
                                        val startMs = if (uiState.lastPositionSeconds > 0) {
                                            uiState.lastPositionSeconds * 1000
                                        } else 0
                                        if (startMs > 0 && startMs < mp.duration) {
                                            seekTo(startMs)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            try {
                                                mp.playbackParams = mp.playbackParams.setSpeed(uiState.playbackSpeed)
                                            } catch (_: Exception) {}
                                        }
                                        start()
                                        isActuallyPlaying = true
                                    }

                                    setOnErrorListener { _, _, _ ->
                                        onVideoError("Video stream currently unavailable. Tap to retry.")
                                        isActuallyPlaying = false
                                        true
                                    }

                                    setOnCompletionListener {
                                        isActuallyPlaying = false
                                    }

                                    videoViewRef = this
                                }
                            },
                            update = { vv ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    try {
                                        // Update playback speed if changed
                                    } catch (_: Exception) {}
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Buffering / Loading Indicator
                if (uiState.isLoadingVideo) {
                    CircularProgressIndicator(
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp
                    )
                }

                // Error Overlay
                if (uiState.videoErrorMessage != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(16.dp)
                    ) {
                        Text(text = "⚠️", fontSize = 28.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.videoErrorMessage,
                            color = Color.White,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                videoViewRef?.setVideoURI(Uri.parse(uiState.videoUrl))
                                videoViewRef?.start()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(text = "Retry Playback", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }

                // Controls Overlay
                if (controlsVisible && uiState.videoErrorMessage == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Bar inside Video: Video Tag badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1E3A8A).copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = uiState.videoTag,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        // Center: Play / Pause Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                                .align(Alignment.CenterHorizontally)
                                .clickable {
                                    videoViewRef?.let { vv ->
                                        if (vv.isPlaying) {
                                            vv.pause()
                                            isActuallyPlaying = false
                                        } else {
                                            vv.start()
                                            isActuallyPlaying = true
                                        }
                                        onPlayPauseToggle()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isActuallyPlaying) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    drawRect(Color(0xFF1E293B), topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h))
                                    drawRect(Color(0xFF1E293B), topLeft = Offset(w * 0.65f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h))
                                }
                            } else {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val playPath = Path().apply {
                                        moveTo(w * 0.15f, 0f)
                                        lineTo(w * 0.95f, h * 0.5f)
                                        lineTo(w * 0.15f, h)
                                        close()
                                    }
                                    drawPath(playPath, Color(0xFF1E293B), style = Fill)
                                }
                            }
                        }

                        // Bottom Row: Time, Playback Speed, Fullscreen, Progress Bar
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatDuration(currentPosMs)} / ${formatDuration(totalDurMs)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Playback Speed Button (0.75x, 1x, 1.25x, 1.5x, 2x)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.2f))
                                            .clickable {
                                                onPlaybackSpeedToggled()
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                    try {
                                                        // Update speed on next cycle
                                                    } catch (_: Exception) {}
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${uiState.playbackSpeed}x",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }

                                    // Fullscreen Button
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onFullscreenToggle() },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.size(14.dp)) {
                                            drawRect(
                                                color = Color.White,
                                                topLeft = Offset(1f, 1f),
                                                size = size * 0.85f,
                                                style = Stroke(width = 2f)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Interactive Progress Track
                            val progressFraction = if (totalDurMs > 0) (currentPosMs.toFloat() / totalDurMs.toFloat()).coerceIn(0f, 1f) else 0f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.35f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(progressFraction)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFF38BDF8))
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Scrollable Content Section: Lesson Title, Tabs, Dynamic Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Lesson Title & Instructor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.lessonTitle,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.instructorAndDuration,
                            fontSize = 13.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    if (uiState.isCompleted) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFD1FAE5))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "✓ COMPLETED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Three Dynamic Tabs: Transcript, Notes, Resources
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    uiState.tabs.forEach { tab ->
                        val isSelected = uiState.selectedTab == tab
                        val bgColor = if (isSelected) Color(0xFF2563EB) else Color.White
                        val textColor = if (isSelected) Color.White else Color(0xFF475569)
                        val borderColor = if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0)

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(bgColor)
                                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                .clickable {
                                    onTabSelected(tab)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tab,
                                fontSize = 13.sp,
                                color = textColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dynamic Tab Content Card
                when (uiState.selectedTab) {
                    "Transcript" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = uiState.transcriptTime,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2563EB),
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = uiState.transcriptQuote,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    lineHeight = 20.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = uiState.transcriptExplanation,
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    "Notes", "Notes · 2" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "📝", fontSize = 14.sp)
                                    Text(
                                        text = "LESSON KEY TAKEAWAYS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2563EB),
                                        letterSpacing = 1.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = uiState.notes,
                                    fontSize = 13.sp,
                                    color = Color(0xFF334155),
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    "Resources" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "📦", fontSize = 14.sp)
                                    Text(
                                        text = "ATTACHED LEARNING RESOURCES",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2563EB),
                                        letterSpacing = 1.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = uiState.resources,
                                    fontSize = 13.sp,
                                    color = Color(0xFF334155),
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Ask AI & Bookmark Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onAskAiClicked() }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val starPath = Path().apply {
                                moveTo(center.x, center.y - 6f)
                                quadraticTo(center.x, center.y, center.x + 6f, center.y)
                                quadraticTo(center.x, center.y, center.x, center.y + 6f)
                                quadraticTo(center.x, center.y, center.x - 6f, center.y)
                                quadraticTo(center.x, center.y, center.x, center.y - 6f)
                                close()
                            }
                            drawPath(starPath, Color(0xFF7C3AED), style = Fill)
                        }
                        Text(
                            text = "Ask AI to explain this concept",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7C3AED)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (uiState.isBookmarked) Color(0xFFDBEAFE) else Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable(onClick = onBookmarkToggled),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                            val w = size.width
                            val h = size.height
                            val bm = Path().apply {
                                moveTo(w * 0.2f, 0f)
                                lineTo(w * 0.8f, 0f)
                                lineTo(w * 0.8f, h)
                                lineTo(w * 0.5f, h * 0.7f)
                                lineTo(w * 0.2f, h)
                                close()
                            }
                            drawPath(bm, if (uiState.isBookmarked) Color(0xFF2563EB) else Color(0xFF64748B), style = Fill)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Toast Message Notice
            if (uiState.showToastMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFD1FAE5))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = uiState.showToastMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF065F46)
                    )
                }
            }

            // 4. Bottom CTA Button: Complete & Next Lesson
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
            ) {
                Button(
                    onClick = onCompleteAndNextClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                            val w = size.width
                            val h = size.height
                            val arrowPath = Path().apply {
                                moveTo(0f, h * 0.3f)
                                lineTo(w * 0.6f, h * 0.3f)
                                lineTo(w * 0.6f, h * 0.1f)
                                lineTo(w, h * 0.5f)
                                lineTo(w * 0.6f, h * 0.9f)
                                lineTo(w * 0.6f, h * 0.7f)
                                lineTo(0f, h * 0.7f)
                                close()
                            }
                            drawPath(arrowPath, Color.White, style = Fill)
                        }
                        Text(
                            text = if (uiState.isCourseCompleted) "Course Completed · Take Quiz" else "Complete & next lesson",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (uiState.isCourseCompleted) "🎉 You have completed all lessons in this curriculum!" else uiState.nextLessonText,
                    fontSize = 12.sp,
                    color = if (uiState.isCourseCompleted) Color(0xFF059669) else Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    fontWeight = if (uiState.isCourseCompleted) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSec / 60
    val seconds = totalSec % 60
    return String.format("%02d:%02d", minutes, seconds)
}

@Preview(showBackground = true)
@Composable
fun VideoLessonScreenPreview() {
    ELearningTheme {
        VideoLessonScreen(
            uiState = VideoLessonUiState(),
            onTabSelected = {},
            onBookmarkToggled = {},
            onCompleteAndNextClicked = {},
            onBackClicked = {}
        )
    }
}
