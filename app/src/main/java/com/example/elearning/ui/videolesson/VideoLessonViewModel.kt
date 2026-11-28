package com.example.elearning.ui.videolesson

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.elearning.data.api.ApiClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VideoLessonViewModel(application: Application? = null) : AndroidViewModel(application ?: Application()) {

    private val apiClient = application?.let { ApiClient(it) }
    private val _uiState = MutableStateFlow(VideoLessonUiState())
    val uiState: StateFlow<VideoLessonUiState> = _uiState.asStateFlow()

    private var lastSavedSecond: Int = -1
    private var progressSaveJob: Job? = null

    fun loadLesson(courseId: String, lessonId: String = "", lessonNumber: Int = 0) {
        val targetCourse = courseId.ifEmpty { "c1" }
        _uiState.update { it.copy(isLoadingVideo = true, videoUrl = "", videoErrorMessage = null) }

        viewModelScope.launch {
            val result = apiClient?.fetchLessonDetails(targetCourse, lessonId, lessonNumber)
            if (result != null && result.isSuccess) {
                val lesson = result.getOrNull()
                if (lesson != null) {
                    _uiState.value = lesson.copy(
                        isLoadingVideo = false,
                        videoErrorMessage = if (lesson.videoAvailable) null else (lesson.videoErrorMessage ?: "Educational video currently unavailable"),
                        isPlaying = lesson.videoAvailable
                    )
                    lastSavedSecond = lesson.lastPositionSeconds
                    return@launch
                }
            }

            // Fallback state if backend unreachable
            _uiState.update {
                it.copy(
                    courseId = targetCourse,
                    lessonId = lessonId.ifEmpty { "l1" },
                    isLoadingVideo = false,
                    videoAvailable = false,
                    videoErrorMessage = "Could not load video. Please check your network connection."
                )
            }
        }
    }

    fun onTabSelected(tab: String) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onBookmarkToggled() {
        val newBookmarked = !_uiState.value.isBookmarked
        _uiState.update { it.copy(isBookmarked = newBookmarked) }
        apiClient?.let { client ->
            viewModelScope.launch {
                client.bookmarkCourse(_uiState.value.courseId, newBookmarked)
            }
        }
    }

    fun onPlayPauseToggle() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun onSetPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun onPlaybackSpeedToggled() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val currentIndex = speeds.indexOfFirst { kotlin.math.abs(it - _uiState.value.playbackSpeed) < 0.05f }
        val nextIndex = (if (currentIndex >= 0) currentIndex + 1 else 1) % speeds.size
        val newSpeed = speeds[nextIndex]
        _uiState.update { it.copy(playbackSpeed = newSpeed) }
    }

    fun onFullscreenToggle() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun onVideoPositionTick(positionMs: Long, durationMs: Long) {
        val currentSec = (positionMs / 1000).toInt()
        val totalSec = (durationMs / 1000).toInt()

        _uiState.update {
            it.copy(
                currentPositionMs = positionMs,
                durationMs = if (durationMs > 0) durationMs else it.durationMs
            )
        }

        // Persist to backend every 4 seconds of progress change
        if (currentSec > 0 && kotlin.math.abs(currentSec - lastSavedSecond) >= 4) {
            lastSavedSecond = currentSec
            progressSaveJob?.cancel()
            progressSaveJob = viewModelScope.launch {
                apiClient?.updateVideoProgress(
                    courseId = _uiState.value.courseId,
                    lessonId = _uiState.value.lessonId,
                    positionSeconds = currentSec,
                    durationSeconds = totalSec,
                    isCompleted = _uiState.value.isCompleted
                )
            }
        }
    }

    fun onVideoError(message: String) {
        _uiState.update {
            it.copy(
                isLoadingVideo = false,
                isPlaying = false,
                videoErrorMessage = message
            )
        }
    }

    fun onVideoReady() {
        _uiState.update {
            it.copy(
                isLoadingVideo = false,
                videoErrorMessage = null
            )
        }
    }

    fun onCompleteAndNextClicked(onLessonFinished: (nextLessonId: String?) -> Unit = {}) {
        val courseId = _uiState.value.courseId
        val lessonId = _uiState.value.lessonId

        viewModelScope.launch {
            val result = apiClient?.completeLesson(courseId, lessonId)
            val pair = result?.getOrNull()
            val nextId = pair?.first

            _uiState.update {
                it.copy(
                    isCompleted = true,
                    showToastMessage = "✓ Lesson completed! Progress saved."
                )
            }

            if (!nextId.isNullOrBlank()) {
                delay(600)
                loadLesson(courseId, lessonId = nextId)
                onLessonFinished(nextId)
            } else {
                _uiState.update {
                    it.copy(
                        isCompleted = true,
                        isCourseCompleted = true,
                        showToastMessage = "🎉 Congratulations! You completed all lessons in this course!"
                    )
                }
                delay(1000)
                _uiState.update { it.copy(isFinished = true) }
                onLessonFinished(null)
            }
        }
    }

    fun clearToastMessage() {
        _uiState.update { it.copy(showToastMessage = null) }
    }

    fun onBackClicked() {
        // Save current progress before leaving
        val posSec = (_uiState.value.currentPositionMs / 1000).toInt()
        val durSec = (_uiState.value.durationMs / 1000).toInt()
        apiClient?.let { client ->
            viewModelScope.launch {
                client.updateVideoProgress(
                    courseId = _uiState.value.courseId,
                    lessonId = _uiState.value.lessonId,
                    positionSeconds = posSec,
                    durationSeconds = durSec,
                    isCompleted = _uiState.value.isCompleted
                )
            }
        }
        _uiState.update { it.copy(isFinished = true) }
    }
}
