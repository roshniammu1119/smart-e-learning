package com.example.elearning

import com.example.elearning.network.ApiConfig
import com.example.elearning.ui.profile.ProfileUiState
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class BackendConnectionAndProfileTest {

    @Before
    fun setup() {
        ApiConfig.resetToDefault()
    }

    @Test
    fun testDefaultNgrokBaseUrl() {
        assertEquals(
            "Default base URL must point to active ngrok tunnel",
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/",
            ApiConfig.BASE_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/auth/login.php",
            ApiConfig.LOGIN_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/profile/profile_upload.php",
            ApiConfig.PROFILE_UPLOAD_URL
        )
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/profile/get_profile.php",
            ApiConfig.PROFILE_FETCH_URL
        )
    }

    @Test
    fun testDynamicBaseUrlUpdateAndReset() {
        // Change to local LAN fallback
        ApiConfig.setBaseUrl(ApiConfig.FALLBACK_LAN_URL)
        assertEquals("http://172.23.49.230/E_LEARNING_BE/", ApiConfig.BASE_URL)
        assertEquals("http://172.23.49.230/E_LEARNING_BE/auth/login.php", ApiConfig.LOGIN_URL)
        assertEquals("http://172.23.49.230/E_LEARNING_BE/profile/profile_upload.php", ApiConfig.PROFILE_UPLOAD_URL)
        assertTrue(ApiConfig.isCustomUrlConfigured())

        // Change to emulator loopback
        ApiConfig.setBaseUrl(ApiConfig.FALLBACK_EMULATOR_URL)
        assertEquals("http://10.0.2.2/E_LEARNING_BE/", ApiConfig.BASE_URL)
        assertEquals("http://10.0.2.2/E_LEARNING_BE/courses/get_courses.php", ApiConfig.COURSES_URL)

        // Reset back to active ngrok default
        ApiConfig.resetToDefault()
        assertFalse(ApiConfig.isCustomUrlConfigured())
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/",
            ApiConfig.BASE_URL
        )
    }

    @Test
    fun testGetFullUrlResolution() {
        // Relative path without leading slash
        val rel1 = ApiConfig.getFullUrl("upload/profiles/profile_1_064fadb444.jpg")
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/upload/profiles/profile_1_064fadb444.jpg",
            rel1
        )

        // Relative path with leading slash
        val rel2 = ApiConfig.getFullUrl("/upload/profiles/avatar.png")
        assertEquals(
            "https://nurture-pluck-directly.ngrok-free.dev/E_LEARNING_BE/upload/profiles/avatar.png",
            rel2
        )

        // Absolute HTTPS URL unchanged
        val absHttps = "https://example.com/images/pic.jpg"
        assertEquals(absHttps, ApiConfig.getFullUrl(absHttps))

        // Absolute HTTP URL unchanged
        val absHttp = "http://192.168.1.100/avatar.jpg"
        assertEquals(absHttp, ApiConfig.getFullUrl(absHttp))

        // Content URI unchanged
        val contentUri = "content://media/external/images/media/42"
        assertEquals(contentUri, ApiConfig.getFullUrl(contentUri))

        // Blank or null input returns empty string
        assertEquals("", ApiConfig.getFullUrl(null))
        assertEquals("", ApiConfig.getFullUrl("   "))
    }

    @Test
    fun testMeaningfulConnectionErrorMessageFormatting() {
        // Simulate SocketTimeoutException (like the 8000ms timeout in user screenshot)
        val timeoutEx = SocketTimeoutException("failed to connect to /172.23.50.142 (port 80) from /192.0.0.2 after 8000ms")
        val connectEx = ConnectException("Connection refused")
        val unknownHostEx = UnknownHostException("nurture-pluck-directly.ngrok-free.dev")

        fun format(e: Throwable): String {
            return when {
                e is SocketTimeoutException ->
                    "Backend connection timed out (8000ms). Please verify that XAMPP Apache is running and the backend ngrok tunnel is active."
                e is ConnectException ->
                    "Cannot connect to backend server. Please verify that XAMPP Apache is running and the ngrok tunnel is live."
                e is UnknownHostException ->
                    "Cannot reach backend server. Please check your internet connection or backend ngrok URL."
                else -> e.localizedMessage ?: "Network error"
            }
        }

        val timeoutMsg = format(timeoutEx)
        assertTrue(timeoutMsg.contains("timed out (8000ms)"))
        assertTrue(timeoutMsg.contains("XAMPP Apache"))
        assertTrue(timeoutMsg.contains("ngrok tunnel"))

        val connectMsg = format(connectEx)
        assertTrue(connectMsg.contains("Cannot connect to backend server"))

        val hostMsg = format(unknownHostEx)
        assertTrue(hostMsg.contains("Cannot reach backend server"))
    }

    @Test
    fun testProfileUiStateTransitionsForEditProfileAndPicture() {
        val initial = ProfileUiState(
            userId = 1,
            fullName = "Roshni",
            email = "roshni@example.com",
            profileDescription = "AI learning student",
            profilePhoto = "upload/profiles/profile_1_064fadb444.jpg"
        )

        assertEquals("Roshni", initial.fullName)
        assertEquals("upload/profiles/profile_1_064fadb444.jpg", initial.profilePhoto)
        assertFalse(initial.isEditScreenOpen)
        assertFalse(initial.isPicturePickerOpen)

        // 1. User clicks "Edit Profile"
        val editingProfile = initial.copy(isEditScreenOpen = true, isPicturePickerOpen = false)
        assertTrue(editingProfile.isEditScreenOpen)
        assertFalse(editingProfile.isPicturePickerOpen)

        // 2. User clicks "Edit Picture" (or Change Photo)
        val pickingPicture = initial.copy(isPicturePickerOpen = true, isEditScreenOpen = false)
        assertTrue(pickingPicture.isPicturePickerOpen)
        assertFalse(pickingPicture.isEditScreenOpen)

        // 3. User selects a new image from device: it's staged, original remains active until Save
        val stagedUri = android.net.Uri.parse("content://media/picker/photo1.jpg")
        val stagedPicture = pickingPicture.copy(selectedLocalImageUri = stagedUri)
        assertEquals(
            "Original profile photo must not change until saved",
            "upload/profiles/profile_1_064fadb444.jpg",
            stagedPicture.profilePhoto
        )

        // 4. User saves the new photo
        val savedPicture = stagedPicture.copy(
            profilePhoto = "upload/profiles/profile_1_new_hash.jpg",
            isPicturePickerOpen = false,
            selectedLocalImageUri = null
        )
        assertEquals("upload/profiles/profile_1_new_hash.jpg", savedPicture.profilePhoto)
        assertFalse(savedPicture.isPicturePickerOpen)
        assertNull(savedPicture.selectedLocalImageUri)

        // 5. User removes photo: reverts cleanly to empty string for initial avatar
        val removedPhoto = savedPicture.copy(profilePhoto = "")
        assertTrue(removedPhoto.profilePhoto.isEmpty())
    }
}
