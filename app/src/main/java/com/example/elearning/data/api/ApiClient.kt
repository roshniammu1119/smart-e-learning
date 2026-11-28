package com.example.elearning.data.api

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.elearning.data.auth.SessionManager
import com.example.elearning.data.model.UserProfile
import com.example.elearning.network.ApiConfig
import com.example.elearning.ui.achievements.AchievementsUiState
import com.example.elearning.ui.achievements.BadgeItem
import com.example.elearning.ui.analytics.AnalyticsUiState
import com.example.elearning.ui.analytics.ChartBar
import com.example.elearning.ui.coursedetails.CourseDetailsUiState
import com.example.elearning.ui.curriculum.CurriculumModule
import com.example.elearning.ui.curriculum.CurriculumUiState
import com.example.elearning.ui.curriculum.LessonItem
import com.example.elearning.ui.explore.CourseExploreItem
import com.example.elearning.ui.home.CourseCardData
import com.example.elearning.ui.lessonnotes.NoteItem
import com.example.elearning.ui.mylearning.EnrolledCourseData
import com.example.elearning.ui.notifications.NotificationItem
import com.example.elearning.ui.notifications.NotificationSection
import com.example.elearning.ui.notifications.NotificationsUiState
import com.example.elearning.ui.planner.StudyPlannerUiState
import com.example.elearning.ui.planner.StudySession
import com.example.elearning.ui.quiz.QuizOption
import com.example.elearning.ui.quiz.QuizUiState
import com.example.elearning.ui.quizresults.QuizResultsUiState
import com.example.elearning.ui.videolesson.VideoLessonUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiClient(private val context: Context) {

    companion object {
        // Single Base URL for all backend requests, centralized in ApiConfig
        val BASE_URL: String get() = ApiConfig.BASE_URL

        private const val PREFS_NAME = "learnai_user_prefs"
    }

    private val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val sessionManager = SessionManager(context)

    init {
        val savedBaseUrl = sharedPrefs.getString("custom_backend_base_url", null)
        if (!savedBaseUrl.isNullOrBlank()) {
            ApiConfig.setBaseUrl(savedBaseUrl)
        }
    }

    fun getBaseUrl(): String = ApiConfig.BASE_URL
    fun getWorkingBaseUrl(): String = ApiConfig.BASE_URL

    fun updateBaseUrl(newUrl: String) {
        ApiConfig.setBaseUrl(newUrl)
        sharedPrefs.edit().putString("custom_backend_base_url", ApiConfig.BASE_URL).apply()
    }

    fun resetBaseUrl() {
        ApiConfig.resetToDefault()
        sharedPrefs.edit().remove("custom_backend_base_url").apply()
    }

    fun formatErrorMessage(e: Throwable, action: String = "Server request"): String {
        return when {
            e is java.net.SocketTimeoutException ->
                "Backend connection timed out (8000ms). Please verify that XAMPP Apache is running and the backend ngrok tunnel is active."
            e is java.net.ConnectException ->
                "Cannot connect to backend server. Please verify that XAMPP Apache is running and the ngrok tunnel is live."
            e is java.net.UnknownHostException ->
                "Cannot reach backend server. Please check your internet connection or backend ngrok URL."
            !e.message.isNullOrBlank() -> e.message!!
            else -> "$action failed due to a network connection error."
        }
    }

    fun getLoggedInUserId(): Int {
        return sessionManager.getUserId()
    }

    fun setLoggedInUserId(userId: Int) {
        sessionManager.setUserId(userId)
        sharedPrefs.edit().putInt("cached_user_id", userId).apply()
    }

    fun isLoggedIn(): Boolean {
        return sessionManager.isLoggedIn()
    }

    fun setLoggedIn(loggedIn: Boolean) {
        sessionManager.setLoggedIn(loggedIn)
    }

    fun isGuestMode(): Boolean {
        return sessionManager.isGuestMode()
    }

    fun setGuestMode(isGuest: Boolean) {
        sessionManager.setGuestMode(isGuest)
    }

    fun getAuthToken(): String? {
        return sessionManager.getToken()
    }

    fun setAuthToken(token: String?) {
        sessionManager.setToken(token)
    }

    fun hasActiveSession(): Boolean {
        return sessionManager.hasActiveSession()
    }

    fun logout() {
        val uid = sessionManager.getUserId()
        sessionManager.clearSession()
        sharedPrefs.edit()
            .putBoolean("is_user_logged_in", false)
            .putInt("logged_user_id", -1)
            .remove("cached_user_id")
            .apply()

        // Asynchronously notify backend to invalidate token in database
        if (uid > 0) {
            try {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val endpoint = ApiConfig.LOGOUT_URL
                        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 4000
                            readTimeout = 4000
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                        }
                        val body = JSONObject().put("user_id", uid).toString()
                        OutputStreamWriter(conn.outputStream).use { it.write(body) }
                        conn.responseCode
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}
        }
    }

    fun getLocalAvatarFile(userId: Int): File {
        return File(context.filesDir, "user_avatar_${userId}.jpg")
    }

    fun saveLocalAvatar(userId: Int, sourceUri: Uri): File? {
        return try {
            val destination = getLocalAvatarFile(userId)
            val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null
            val bitmap = BitmapFactory.decodeStream(inputStream) ?: return null
            inputStream.close()

            FileOutputStream(destination).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.flush()
            }
            destination
        } catch (e: Exception) {
            null
        }
    }

    fun saveLocalAvatarFromBytes(userId: Int, bytes: ByteArray): File? {
        return try {
            val destination = getLocalAvatarFile(userId)
            FileOutputStream(destination).use { out ->
                out.write(bytes)
                out.flush()
            }
            destination
        } catch (e: Exception) {
            null
        }
    }

    fun downloadAndCacheAvatar(userId: Int, photoPath: String) {
        if (photoPath.isBlank()) return
        try {
            val fullUrl = ApiConfig.getFullUrl(photoPath)
            val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                doInput = true
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    saveLocalAvatarFromBytes(userId, input.readBytes())
                }
            }
        } catch (_: Exception) {}
    }

    // =========================================================================
    // 1. AUTHENTICATION APIS
    // =========================================================================

    suspend fun register(fullName: String, email: String, password: String): Result<UserProfile> = withContext(Dispatchers.IO) {
        val postJson = JSONObject().apply {
            put("full_name", fullName.trim())
            put("email", email.trim().lowercase())
            put("password", password)
        }

        try {
            val endpoint = ApiConfig.SIGNUP_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            val json = JSONObject(responseText)
            if (responseCode in 200..299 && json.optBoolean("success", false)) {
                val newUserId = json.optInt("user_id", -1).let {
                    if (it > 0) it else json.optJSONObject("user")?.optInt("id", -1) ?: -1
                }
                if (newUserId <= 0) {
                    return@withContext Result.failure(Exception("Registration succeeded but no valid user ID returned"))
                }

                setLoggedInUserId(newUserId)
                setLoggedIn(true)
                setGuestMode(false)

                val token = json.optString("token", "")
                sessionManager.saveSession(newUserId, token, email.trim().lowercase(), fullName.trim())
                if (token.isNotEmpty()) setAuthToken(token)

                val profile = UserProfile(
                    userId = newUserId,
                    fullName = fullName.trim(),
                    email = email.trim().lowercase(),
                    profileDescription = "New LearnAI student",
                    learningGoals = "Explore Courses & AI Recommendations",
                    interests = "Technology, AI",
                    weeklyCommitment = "3 hours / week",
                    personalizationSettings = "Level: Beginner, AI Recommendations: ON",
                    learningReminders = true,
                    profilePhoto = ""
                )
                saveCachedProfile(profile)
                Result.success(profile)
            } else {
                val msg = json.optString("message", "Registration failed (HTTP $responseCode)")
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception(formatErrorMessage(e, "Registration"), e))
        }
    }

    suspend fun login(email: String, password: String): Result<UserProfile> = withContext(Dispatchers.IO) {
        val postJson = JSONObject().apply {
            put("email", email.trim().lowercase())
            put("password", password)
        }

        try {
            val endpoint = ApiConfig.LOGIN_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            val json = JSONObject(responseText)
            if (responseCode in 200..299 && json.optBoolean("success", false)) {
                val userJson = json.getJSONObject("user")
                val userId = userJson.getInt("id")
                val name = userJson.optString("name", "")
                val userEmail = userJson.optString("email", email)

                val token = json.optString("token", "")
                sessionManager.saveSession(userId, token, userEmail, name)
                if (token.isNotEmpty()) setAuthToken(token)

                val profileObj = json.optJSONObject("profile")
                val profile = if (profileObj != null) {
                    val photoPath = profileObj.optString("profile_photo", "")
                    val localAvatar = getLocalAvatarFile(userId)
                    if (photoPath.isNotEmpty() && (!localAvatar.exists() || localAvatar.length() == 0L)) {
                        downloadAndCacheAvatar(userId, photoPath)
                    }

                    UserProfile(
                        userId = userId,
                        fullName = profileObj.optString("full_name", name).ifEmpty { name },
                        email = profileObj.optString("email", userEmail).ifEmpty { userEmail },
                        profileDescription = profileObj.optString("profile_description", "Lifelong Learner"),
                        learningGoals = profileObj.optString("learning_goals", "Master modern tech skills"),
                        interests = profileObj.optString("interests", "Technology"),
                        weeklyCommitment = profileObj.optString("weekly_commitment", "3 hours / week"),
                        personalizationSettings = profileObj.optString("personalization_settings", "AI Recommendations: ON"),
                        learningReminders = profileObj.optBoolean("learning_reminders", true),
                        profilePhoto = photoPath
                    )
                } else {
                    UserProfile(
                        userId = userId,
                        fullName = name,
                        email = userEmail,
                        profileDescription = "Lifelong Learner",
                        learningGoals = "Master modern tech skills",
                        interests = "Technology",
                        weeklyCommitment = "3 hours / week",
                        personalizationSettings = "AI Recommendations: ON",
                        learningReminders = true,
                        profilePhoto = ""
                    )
                }

                saveCachedProfile(profile)
                Result.success(profile)
            } else {
                val msg = json.optString("message", "Invalid credentials")
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(Exception(formatErrorMessage(e, "Sign In"), e))
        }
    }

    suspend fun validateSession(): Result<UserProfile> = withContext(Dispatchers.IO) {
        if (!sessionManager.hasActiveSession()) {
            return@withContext Result.failure(Exception("No active saved session"))
        }

        val uid = sessionManager.getUserId()
        val token = sessionManager.getToken() ?: ""

        try {
            val encToken = URLEncoder.encode(token, "UTF-8")
            val endpoint = "${ApiConfig.VALIDATE_SESSION_URL}?user_id=$uid&token=$encToken"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("Accept", "application/json")
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode == 401 || responseCode == 403) {
                // Only log out if backend explicitly returned valid: false JSON
                try {
                    val errJson = JSONObject(responseText)
                    if (errJson.optBoolean("valid", true) == false) {
                        logout()
                        return@withContext Result.failure(Exception(errJson.optString("message", "Session expired or invalid")))
                    }
                } catch (_: Exception) {}
            }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false) && json.optBoolean("valid", false)) {
                    val profJson = json.optJSONObject("profile")
                    if (profJson != null) {
                        val photoPath = profJson.optString("profile_photo", "")
                        val localAvatar = getLocalAvatarFile(uid)
                        if (photoPath.isNotEmpty() && (!localAvatar.exists() || localAvatar.length() == 0L)) {
                            downloadAndCacheAvatar(uid, photoPath)
                        }

                        val profile = UserProfile(
                            userId = uid,
                            fullName = profJson.optString("full_name", sessionManager.getUserName()),
                            email = profJson.optString("email", sessionManager.getUserEmail()),
                            profileDescription = profJson.optString("profile_description", "Lifelong Learner"),
                            learningGoals = profJson.optString("learning_goals", "Master modern tech skills"),
                            interests = profJson.optString("interests", "Technology"),
                            weeklyCommitment = profJson.optString("weekly_commitment", "4 hours / week"),
                            personalizationSettings = profJson.optString("personalization_settings", "Adaptive recommendations on"),
                            learningReminders = profJson.optBoolean("learning_reminders", true),
                            profilePhoto = photoPath
                        )
                        saveCachedProfile(profile)
                        sessionManager.updateUserDetails(profile.fullName, profile.email)
                        return@withContext Result.success(profile)
                    }
                }
            }
        } catch (_: Exception) {}

        // Fallback: If network connection is offline, restore from local secure cache
        val cached = getCachedProfile(uid)
        if (cached != null) {
            Result.success(cached)
        } else {
            val fallbackProfile = UserProfile(
                userId = uid,
                fullName = sessionManager.getUserName().ifEmpty { "LearnAI Student" },
                email = sessionManager.getUserEmail(),
                profileDescription = "Aspiring product designer",
                learningGoals = "Master AI & Product Design",
                interests = "Product design · UI/UX · AI",
                weeklyCommitment = "4 hours / week",
                personalizationSettings = "Adaptive recommendations on",
                learningReminders = true,
                profilePhoto = ""
            )
            saveCachedProfile(fallbackProfile)
            Result.success(fallbackProfile)
        }
    }

    suspend fun forgotPassword(email: String): Result<String> = withContext(Dispatchers.IO) {
        val postJson = JSONObject().apply {
            put("email", email.trim().lowercase())
        }

        try {
            val endpoint = ApiConfig.FORGOT_PASSWORD_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            val json = JSONObject(responseText)
            if (responseCode in 200..299 && json.optBoolean("success", false)) {
                val msg = json.optString("message", "Reset link sent to your email")
                Result.success(msg)
            } else {
                val errorMsg = json.optString("message", "Could not send reset instructions")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetPassword(email: String, newPassword: String): Result<String> = withContext(Dispatchers.IO) {
        val postJson = JSONObject().apply {
            put("email", email.trim().lowercase())
            put("password", newPassword)
        }

        try {
            val endpoint = ApiConfig.RESET_PASSWORD_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            val json = JSONObject(responseText)
            if (responseCode in 200..299 && json.optBoolean("success", false)) {
                val msg = json.optString("message", "Password reset successfully")
                Result.success(msg)
            } else {
                val errorMsg = json.optString("message", "Failed to reset password")
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // =========================================================================
    // 2. PROFILE APIS
    // =========================================================================

    suspend fun fetchProfile(userId: Int): Result<UserProfile> = fetchUserProfile(userId)
    suspend fun updateProfile(profile: UserProfile): Result<UserProfile> = updateUserProfile(profile)
    suspend fun removeProfilePhoto(userId: Int): Result<Boolean> = deleteProfilePhoto(userId)

    suspend fun fetchUserProfile(userId: Int): Result<UserProfile> = withContext(Dispatchers.IO) {
        if (userId <= 0) {
            return@withContext Result.failure(Exception("Invalid user ID"))
        }

        try {
            val endpoint = "${ApiConfig.PROFILE_FETCH_URL}?user_id=$userId"
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val profJson = json.getJSONObject("profile")
                    val photoPath = profJson.optString("profile_photo", "")

                    val localAvatar = getLocalAvatarFile(userId)
                    if (photoPath.isNotEmpty() && (!localAvatar.exists() || localAvatar.length() == 0L)) {
                        downloadAndCacheAvatar(userId, photoPath)
                    }

                    val profile = UserProfile(
                        userId = userId,
                        fullName = profJson.optString("full_name", ""),
                        email = profJson.optString("email", ""),
                        profileDescription = profJson.optString("profile_description", ""),
                        learningGoals = profJson.optString("learning_goals", ""),
                        interests = profJson.optString("interests", ""),
                        weeklyCommitment = profJson.optString("weekly_commitment", "3 hours / week"),
                        personalizationSettings = profJson.optString("personalization_settings", "AI Recommendations: ON"),
                        learningReminders = profJson.optBoolean("learning_reminders", true),
                        profilePhoto = photoPath
                    )
                    saveCachedProfile(profile)
                    return@withContext Result.success(profile)
                }
            }
        } catch (_: Exception) {}

        val cached = getCachedProfile(userId)
        if (cached != null) {
            Result.success(cached)
        } else {
            Result.failure(Exception("Unable to load profile from server"))
        }
    }

    suspend fun updateUserProfile(profile: UserProfile): Result<UserProfile> = withContext(Dispatchers.IO) {
        val postJson = JSONObject().apply {
            put("user_id", profile.userId)
            put("full_name", profile.fullName)
            put("email", profile.email)
            put("profile_description", profile.profileDescription)
            put("learning_goals", profile.learningGoals)
            put("interests", profile.interests)
            put("weekly_commitment", profile.weeklyCommitment)
            put("personalization_settings", profile.personalizationSettings)
            put("learning_reminders", profile.learningReminders)
        }

        try {
            val endpoint = ApiConfig.PROFILE_EDIT_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    saveCachedProfile(profile)
                    return@withContext Result.success(profile)
                }
            }
        } catch (_: Exception) {}

        saveCachedProfile(profile)
        Result.success(profile)
    }

    suspend fun uploadProfilePhoto(userId: Int, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val permanentLocalFile = saveLocalAvatar(userId, imageUri)
            ?: return@withContext Result.failure(Exception("Cannot open or save selected image file"))

        val boundary = "Boundary-" + System.currentTimeMillis()
        val LINE_FEED = "\r\n"

        try {
            val endpoint = ApiConfig.PROFILE_UPLOAD_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
                doInput = true
                useCaches = false
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            val outputStream = DataOutputStream(connection.outputStream)
            outputStream.writeBytes("--$boundary$LINE_FEED")
            outputStream.writeBytes("Content-Disposition: form-data; name=\"user_id\"$LINE_FEED$LINE_FEED")
            outputStream.writeBytes("$userId$LINE_FEED")

            val imageBytes = permanentLocalFile.readBytes()
            outputStream.writeBytes("--$boundary$LINE_FEED")
            outputStream.writeBytes("Content-Disposition: form-data; name=\"photo\"; filename=\"avatar.jpg\"$LINE_FEED")
            outputStream.writeBytes("Content-Type: image/jpeg$LINE_FEED$LINE_FEED")
            outputStream.write(imageBytes)
            outputStream.writeBytes(LINE_FEED)

            outputStream.writeBytes("--$boundary--$LINE_FEED")
            outputStream.flush()
            outputStream.close()

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            val json = JSONObject(responseText)
            if (responseCode in 200..299 && json.optBoolean("success", false)) {
                val uploadedUrl = json.optString("profile_photo", json.optString("photo_url", json.optString("url", "")))
                val effectivePath = if (uploadedUrl.isNotEmpty()) uploadedUrl else permanentLocalFile.absolutePath
                sharedPrefs.edit()
                    .putString("user_${userId}_photo_url", effectivePath)
                    .putString("user_${userId}_photo_local", permanentLocalFile.absolutePath)
                    .apply()
                getCachedProfile(userId)?.let { cached ->
                    saveCachedProfile(cached.copy(profilePhoto = effectivePath))
                }
                return@withContext Result.success(effectivePath)
            }
        } catch (_: Exception) {}

        sharedPrefs.edit()
            .putString("user_${userId}_photo_local", permanentLocalFile.absolutePath)
            .apply()
        getCachedProfile(userId)?.let { cached ->
            saveCachedProfile(cached.copy(profilePhoto = permanentLocalFile.absolutePath))
        }
        Result.success(permanentLocalFile.absolutePath)
    }

    suspend fun deleteProfilePhoto(userId: Int): Result<Boolean> = withContext(Dispatchers.IO) {
        val localAvatar = getLocalAvatarFile(userId)
        if (localAvatar.exists()) {
            localAvatar.delete()
        }

        sharedPrefs.edit()
            .remove("user_${userId}_photo_url")
            .remove("user_${userId}_photo_local")
            .apply()

        getCachedProfile(userId)?.let { cached ->
            saveCachedProfile(cached.copy(profilePhoto = ""))
        }

        val boundary = "Boundary-" + System.currentTimeMillis()
        val LINE_FEED = "\r\n"

        try {
            val endpoint = ApiConfig.PROFILE_UPLOAD_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            val outputStream = DataOutputStream(connection.outputStream)
            outputStream.writeBytes("--$boundary$LINE_FEED")
            outputStream.writeBytes("Content-Disposition: form-data; name=\"user_id\"$LINE_FEED$LINE_FEED")
            outputStream.writeBytes("$userId$LINE_FEED")

            outputStream.writeBytes("--$boundary$LINE_FEED")
            outputStream.writeBytes("Content-Disposition: form-data; name=\"action\"$LINE_FEED$LINE_FEED")
            outputStream.writeBytes("remove$LINE_FEED")

            outputStream.writeBytes("--$boundary--$LINE_FEED")
            outputStream.flush()
            outputStream.close()

            connection.responseCode
        } catch (_: Exception) {}

        Result.success(true)
    }

    // =========================================================================
    // 3. COURSES & EXPLORE APIS
    // =========================================================================

    suspend fun fetchCourses(category: String = "All", search: String = ""): Result<List<CourseExploreItem>> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val encCat = URLEncoder.encode(category, "UTF-8")
            val encSearch = URLEncoder.encode(search, "UTF-8")
            val endpoint = "${ApiConfig.COURSES_URL}?category=$encCat&search=$encSearch&user_id=$uid"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val arr = json.getJSONArray("courses")
                    val list = mutableListOf<CourseExploreItem>()
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val id = item.getString("id")
                        val title = item.getString("title")
                        val courseCat = item.getString("category")

                        val parsedSkills = mutableListOf<String>()
                        val skillsArr = item.optJSONArray("skills")
                        if (skillsArr != null) {
                            for (s in 0 until skillsArr.length()) {
                                parsedSkills.add(skillsArr.getString(s))
                            }
                        } else {
                            val skillsStr = item.optString("skills", "")
                            if (skillsStr.isNotEmpty()) {
                                parsedSkills.addAll(skillsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() })
                            }
                        }

                        if (parsedSkills.isEmpty()) {
                            parsedSkills.addAll(getSkillsForCourse(id, title, courseCat))
                        }

                        list.add(
                            CourseExploreItem(
                                id = id,
                                title = title,
                                description = item.optString("description", ""),
                                category = courseCat,
                                rating = item.optDouble("rating", 4.8).toFloat(),
                                duration = item.optString("duration", "8h 00m"),
                                level = item.optString("level", "Intermediate"),
                                learnersCount = item.optString("learners_count", "3.5k learners"),
                                skills = parsedSkills,
                                isRecommended = item.optBoolean("is_recommended", item.optInt("is_recommended", 0) == 1),
                                isEnrolled = item.optBoolean("is_enrolled", false),
                                isBookmarked = item.optBoolean("is_bookmarked", false),
                                imageUrl = item.optString("thumbnail_url", ""),
                                matchReason = item.optString("match_reason", "")
                            )
                        )
                    }
                    return@withContext Result.success(list)
                }
            }
        } catch (_: Exception) {}

        // Fallback default courses with rich skills
        Result.success(getDefaultExploreCourses())
    }

    private fun getSkillsForCourse(id: String, title: String, category: String): List<String> {
        return when (id) {
            "exp1" -> listOf("Generative AI", "LLM", "Prompt Engineering", "RAG", "AI Agents", "Python", "Deep Learning")
            "exp2" -> listOf("Figma", "UI Design", "UX Design", "Design Systems", "Prototyping", "Auto Layout", "Wireframing")
            "exp3" -> listOf("React", "Node.js", "JavaScript", "TypeScript", "REST APIs", "Full Stack", "HTML & CSS")
            "exp4" -> listOf("Kotlin", "Jetpack Compose", "Android", "Mobile Development", "MVVM", "Coroutines")
            "exp5" -> listOf("Data Science", "Python", "Pandas", "NumPy", "Data Analysis", "Machine Learning")
            "exp6" -> listOf("Python", "Programming", "OOP", "Data Structures", "Algorithms", "Backend")
            "c1" -> listOf("UX Design", "User Research", "Wireframing", "Prototyping", "Information Architecture", "Usability Testing", "Figma")
            "ai1" -> listOf("Generative AI", "AI Workflows", "Product Design", "Prompting", "Design Systems", "UX")
            else -> {
                val list = mutableListOf<String>()
                when {
                    category.contains("Artificial", ignoreCase = true) || category.contains("AI", ignoreCase = true) ->
                        list.addAll(listOf("AI", "Machine Learning", "Prompt Engineering", "Python"))
                    category.contains("Design", ignoreCase = true) || category.contains("UI", ignoreCase = true) ->
                        list.addAll(listOf("UI/UX", "Figma", "Design Systems", "Prototyping", "Wireframing"))
                    category.contains("Web", ignoreCase = true) ->
                        list.addAll(listOf("Web", "React", "JavaScript", "Frontend", "Backend"))
                    category.contains("App", ignoreCase = true) || category.contains("Android", ignoreCase = true) ->
                        list.addAll(listOf("Android", "Mobile", "Kotlin", "Compose"))
                    category.contains("Data", ignoreCase = true) ->
                        list.addAll(listOf("Data Science", "Python", "Pandas", "Statistics"))
                    else ->
                        list.addAll(listOf("Programming", "Software Development", "Algorithms"))
                }
                list
            }
        }
    }

    private fun getDefaultExploreCourses(): List<CourseExploreItem> {
        return listOf(
            CourseExploreItem(
                id = "exp1",
                title = "Generative AI & LLM Systems",
                description = "Build intelligent enterprise AI applications using modern prompting, agents and LLM APIs.",
                category = "Artificial Intelligence",
                rating = 4.9f,
                duration = "8h 30m",
                level = "Advanced",
                learnersCount = "4.8k learners",
                skills = listOf("Generative AI", "LLM", "Prompt Engineering", "RAG", "AI Agents", "Python", "Deep Learning"),
                isRecommended = true
            ),
            CourseExploreItem(
                id = "exp2",
                title = "UI/UX Design Systems in Figma",
                description = "Master component tokens, atomic design systems and interactive prototyping for mobile and web.",
                category = "UI/UX Design",
                rating = 4.9f,
                duration = "6h 15m",
                level = "Beginner",
                learnersCount = "6.2k learners",
                skills = listOf("Figma", "UI Design", "UX Design", "Design Systems", "Prototyping", "Auto Layout", "Wireframing"),
                isRecommended = true
            ),
            CourseExploreItem(
                id = "exp3",
                title = "Full-Stack Web with React & Node",
                description = "Create responsive modern full-stack web applications with RESTful backend integration.",
                category = "Web Development",
                rating = 4.8f,
                duration = "12h 00m",
                level = "Intermediate",
                learnersCount = "11.5k learners",
                skills = listOf("React", "Node.js", "JavaScript", "TypeScript", "REST APIs", "Full Stack", "HTML & CSS")
            ),
            CourseExploreItem(
                id = "exp4",
                title = "Android App Dev with Jetpack Compose",
                description = "Modern native declarative Android development using Kotlin, Coroutines, StateFlow and MVVM.",
                category = "App Development",
                rating = 4.9f,
                duration = "10h 45m",
                level = "Intermediate",
                learnersCount = "5.3k learners",
                skills = listOf("Kotlin", "Jetpack Compose", "Android", "Mobile Development", "MVVM", "Coroutines"),
                isRecommended = true
            ),
            CourseExploreItem(
                id = "exp5",
                title = "Data Science with Python & Pandas",
                description = "Analyze complex datasets, visualize business metrics, and apply machine learning algorithms.",
                category = "Data Science",
                rating = 4.7f,
                duration = "9h 20m",
                level = "Beginner",
                learnersCount = "8.1k learners",
                skills = listOf("Data Science", "Python", "Pandas", "NumPy", "Data Analysis", "Machine Learning")
            ),
            CourseExploreItem(
                id = "exp6",
                title = "Python Programming Mastery",
                description = "Core algorithms, data structures, asynchronous programming and object-oriented architecture.",
                category = "Programming",
                rating = 4.8f,
                duration = "7h 10m",
                level = "Beginner",
                learnersCount = "14.2k learners",
                skills = listOf("Python", "Programming", "OOP", "Data Structures", "Algorithms", "Backend")
            ),
            CourseExploreItem(
                id = "c1",
                title = "UX Design Foundations",
                description = "Master the foundational principles of human-centered UX design, information architecture, wireframing, and qualitative user testing.",
                category = "UI/UX Design",
                rating = 4.9f,
                duration = "8h total",
                level = "Intermediate",
                learnersCount = "7.8k learners",
                skills = listOf("UX Design", "User Research", "Wireframing", "Prototyping", "Information Architecture", "Usability Testing", "Figma"),
                isRecommended = true
            ),
            CourseExploreItem(
                id = "ai1",
                title = "Generative AI for Product Designers",
                description = "Learn how to leverage generative models, agentic workflows, and API architectures to accelerate product iteration.",
                category = "Artificial Intelligence",
                rating = 4.9f,
                duration = "4h 45m",
                level = "Intermediate",
                learnersCount = "4.2k learners",
                skills = listOf("Generative AI", "AI Workflows", "Product Design", "Prompting", "Design Systems", "UX"),
                isRecommended = true
            )
        )
    }

    suspend fun fetchCourseDetails(courseId: String): Result<CourseDetailsUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val endpoint = "${ApiConfig.COURSE_DETAILS_URL}?course_id=$courseId&user_id=$uid"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val c = json.getJSONObject("course")
                    val takeawaysArr = c.optJSONArray("takeaways_list")
                    val takeaways = mutableListOf<String>()
                    if (takeawaysArr != null) {
                        for (i in 0 until takeawaysArr.length()) {
                            takeaways.add(takeawaysArr.getString(i))
                        }
                    }
                    if (takeaways.isEmpty()) {
                        takeaways.addAll(listOf(
                            "Create responsive layouts with Auto Layout",
                            "Build reusable components and design systems",
                            "Prototype a complete mobile experience"
                        ))
                    }

                    return@withContext Result.success(
                        CourseDetailsUiState(
                            categoryLevel = "${c.optString("category", "DESIGN").uppercase()} · ${c.optString("level", "BEGINNER").uppercase()}",
                            title = c.optString("title", "Figma for Product Designers"),
                            subtitle = c.optString("subtitle", "From blank canvas to clickable prototype."),
                            rating = c.optDouble("rating", 4.9).toFloat(),
                            reviewsCount = c.optString("reviews_count", "1.2k"),
                            duration = c.optString("duration", "6h 20m"),
                            lessonsCount = c.optInt("total_lessons", 24),
                            instructorName = c.optString("instructor_name", "Jordan Smith"),
                            instructorRole = c.optString("instructor_role", "Senior Product Designer"),
                            matchReason = c.optString("match_reason", "98% match · A natural next step in your design path."),
                            takeaways = takeaways,
                            modulesCount = c.optInt("modules_count", 6),
                            isBookmarked = json.optBoolean("is_bookmarked", false),
                            isEnrolled = json.optBoolean("is_enrolled", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(CourseDetailsUiState())
    }

    suspend fun bookmarkCourse(courseId: String, isBookmarked: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        if (uid <= 0) return@withContext Result.success(isBookmarked)

        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("course_id", courseId)
                put("is_bookmarked", isBookmarked)
            }
            val endpoint = ApiConfig.BOOKMARK_COURSE_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            connection.responseCode
            Result.success(isBookmarked)
        } catch (e: Exception) {
            Result.success(isBookmarked)
        }
    }

    // =========================================================================
    // 4. ENROLLED LEARNING APIS
    // =========================================================================

    suspend fun fetchEnrolledCourses(filter: String = "All"): Result<List<EnrolledCourseData>> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val encFilter = URLEncoder.encode(filter, "UTF-8")
            val endpoint = "${ApiConfig.ENROLLED_COURSES_URL}?user_id=$userIdParam&filter=$encFilter"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val arr = json.getJSONArray("courses")
                    val list = mutableListOf<EnrolledCourseData>()
                    for (i in 0 until arr.length()) {
                        val item = arr.getJSONObject(i)
                        val isComp = item.optBoolean("is_completed", false)
                        val curLessonId = item.optString("current_lesson_id", "")
                        val thumbUrl = item.optString("thumbnail_url", "")
                        val status = item.optString("status", if (isComp) "Completed" else "In Progress")
                        list.add(
                            EnrolledCourseData(
                                id = item.getString("course_id"),
                                title = item.getString("title"),
                                category = item.optString("category", "DESIGN").uppercase(),
                                currentLesson = item.optString("current_lesson", "Lesson 1"),
                                completedLessons = item.optInt("completed_lessons", 0),
                                totalLessons = item.optInt("total_lessons", 20),
                                isCompleted = isComp,
                                lastAccessed = item.optString("last_accessed", "Recently"),
                                currentLessonId = curLessonId,
                                thumbnailUrl = ApiConfig.getFullUrl(thumbUrl),
                                statusText = status
                            )
                        )
                    }
                    return@withContext Result.success(list)
                }
            }
        } catch (_: Exception) {}

        // Offline fallback
        Result.success(listOf(
            EnrolledCourseData("en1", "UX Design Foundations", "UI/UX DESIGN", "Lesson 13: Empathy Mapping & Personas", 12, 20, false, "Today"),
            EnrolledCourseData("en2", "Python Essentials & Automation", "PROGRAMMING", "Lesson 4: Dictionaries and Set Operations", 3, 12, false, "Yesterday"),
            EnrolledCourseData("en3", "Generative AI for Product Designers", "ARTIFICIAL INTELLIGENCE", "Lesson 2: Prompt Engineering & Tooling", 1, 10, false, "3 days ago"),
            EnrolledCourseData("en4", "HTML5 & Modern CSS3 Masterclass", "WEB DEVELOPMENT", "Completed All Modules", 15, 15, true, "Oct 20, 2026")
        ))
    }

    suspend fun enrollInCourse(courseId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        if (uid <= 0) return@withContext Result.success(true)

        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("course_id", courseId)
            }
            val endpoint = ApiConfig.ENROLL_COURSE_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            val responseCode = connection.responseCode
            Result.success(responseCode in 200..299)
        } catch (e: Exception) {
            Result.success(true)
        }
    }

    suspend fun updateLessonProgress(courseId: String, completedLessons: Int, currentLesson: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        if (uid <= 0) return@withContext Result.success(true)

        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("course_id", courseId)
                put("completed_lessons", completedLessons)
                put("current_lesson", currentLesson)
            }
            val endpoint = ApiConfig.UPDATE_PROGRESS_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            Result.success(connection.responseCode in 200..299)
        } catch (e: Exception) {
            Result.success(true)
        }
    }

    // =========================================================================
    // 5. LESSONS & VIDEO APIS
    // =========================================================================

    suspend fun fetchLessonDetails(courseId: String, lessonId: String = "", lessonNumber: Int = 0): Result<VideoLessonUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = buildString {
                append("${ApiConfig.LESSON_DETAILS_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}&user_id=$userIdParam")
                if (lessonId.isNotBlank()) {
                    append("&lesson_id=${URLEncoder.encode(lessonId, "UTF-8")}")
                }
                if (lessonNumber > 0) {
                    append("&lesson_number=$lessonNumber")
                }
            }
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val l = json.getJSONObject("lesson")
                    val videoAvailable = l.optBoolean("video_available", true)
                    val videoErrMsg = if (l.has("video_error_message") && !l.isNull("video_error_message")) l.getString("video_error_message") else null
                    val vidRaw = l.optString("video_url", "")
                    val fullVidUrl = if (vidRaw.isNotBlank() && videoAvailable) ApiConfig.getFullUrl(vidRaw) else ""
                    val modNum = l.optInt("module_number", l.optInt("module_id", 1))
                    val lesNum = l.optInt("lesson_number", 1)
                    val totLes = l.optInt("total_lessons", 8)
                    val durStr = l.optString("duration", "10:00")
                    val instName = l.optString("instructor_name", l.optString("course_instructor", "Course Instructor"))
                    val lastPosSec = l.optInt("last_position_seconds", 0)
                    val durSec = l.optInt("duration_seconds", 0)
                    val courseTitle = l.optString("course_title", if (courseId == "python1" || courseId == "exp6") "Python Programming" else "UI Design Foundations")
                    val lessonTitle = l.optString("title", "Lesson $lesNum")

                    return@withContext Result.success(
                        VideoLessonUiState(
                            courseId = l.optString("course_id", courseId),
                            lessonId = l.optString("id", lessonId.ifEmpty { "l$lesNum" }),
                            courseTitle = courseTitle,
                            moduleNumber = modNum,
                            moduleTitle = l.optString("module_title", "Module $modNum"),
                            lessonNumber = lesNum,
                            totalLessons = totLes,
                            moduleLessonInfo = l.optString("module_lesson_info", "Module $modNum · Lesson $lesNum of $totLes"),
                            videoTag = l.optString("video_tag", "EDUCATIONAL LESSON"),
                            lessonTitle = lessonTitle,
                            description = l.optString("description", "Comprehensive educational lesson on $lessonTitle."),
                            instructorName = instName,
                            duration = durStr,
                            instructorAndDuration = "With $instName · $durStr",
                            videoUrl = fullVidUrl,
                            videoAvailable = fullVidUrl.isNotBlank() && videoAvailable,
                            videoErrorMessage = videoErrMsg ?: if (fullVidUrl.isBlank()) "Educational video currently unavailable" else null,
                            transcriptTime = l.optString("transcript_time", "01:00 · KEY CONCEPT"),
                            transcriptQuote = l.optString("transcript_quote", "\"Learning by doing is the key to mastering this concept.\""),
                            transcriptExplanation = l.optString("transcript_explanation", "Review the lesson materials and practice the demonstrated examples."),
                            notes = l.optString("notes", "• Key concept overview and fundamentals.\n• Practical applications and real-world examples.\n• Summary of core principles."),
                            resources = l.optString("resources", "📄 Lesson Study Guide (PDF)\n🔗 Reference Documentation & Interactive Practice"),
                            nextLessonId = if (l.has("next_lesson_id") && !l.isNull("next_lesson_id")) l.getString("next_lesson_id") else "",
                            nextLessonText = l.optString("next_lesson_text", "Up next: Next Sequential Lesson"),
                            lastPositionSeconds = lastPosSec,
                            currentPositionMs = (lastPosSec * 1000).toLong(),
                            durationMs = if (durSec > 0) (durSec * 1000).toLong() else 600000L,
                            isCompleted = l.optBoolean("is_completed", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        val fallbackTitle = when (courseId) {
            "python1", "exp6" -> "Python Programming"
            "java1" -> "Java Programming"
            "db1" -> "Database Management"
            "exp3" -> "Web Development"
            else -> "Course Curriculum"
        }
        Result.success(
            VideoLessonUiState(
                courseId = courseId,
                lessonId = lessonId.ifEmpty { "l1" },
                courseTitle = fallbackTitle,
                videoAvailable = false,
                videoErrorMessage = "Could not connect to video server. Please check your network connection."
            )
        )
    }

    suspend fun updateVideoProgress(
        courseId: String,
        lessonId: String,
        positionSeconds: Int,
        durationSeconds: Int,
        isCompleted: Boolean = false
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        if (uid <= 0) return@withContext Result.success(true)

        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("course_id", courseId)
                put("lesson_id", lessonId)
                put("last_position_seconds", positionSeconds)
                put("duration_seconds", durationSeconds)
                put("is_completed", if (isCompleted) 1 else 0)
            }
            val endpoint = ApiConfig.UPDATE_VIDEO_PROGRESS_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            Result.success(connection.responseCode in 200..299)
        } catch (_: Exception) {
            Result.success(true)
        }
    }

    suspend fun completeLesson(
        courseId: String,
        lessonId: String
    ): Result<Pair<String?, String?>> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1

        try {
            val postJson = JSONObject().apply {
                put("user_id", userIdParam)
                put("course_id", courseId)
                put("lesson_id", lessonId)
            }
            val endpoint = ApiConfig.COMPLETE_LESSON_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val nextId = if (json.has("next_lesson_id") && !json.isNull("next_lesson_id")) json.getString("next_lesson_id") else null
                    val nextTitle = if (json.has("next_lesson_title") && !json.isNull("next_lesson_title")) json.getString("next_lesson_title") else null
                    return@withContext Result.success(Pair(nextId, nextTitle))
                }
            }
        } catch (_: Exception) {}

        Result.success(Pair(null, null))
    }

    suspend fun fetchCurriculum(courseId: String): Result<CurriculumUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.COURSE_LESSONS_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}&user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val modsJson = json.optJSONArray("modules") ?: JSONArray()
                    val totalLessons = json.optInt("total_lessons", 0)
                    var completedCount = 0
                    var currentLessonFound = false
                    var currentLessonTitle = ""
                    var currentLessonId = ""

                    val moduleList = mutableListOf<CurriculumModule>()
                    for (i in 0 until modsJson.length()) {
                        val mObj = modsJson.getJSONObject(i)
                        val mId = mObj.optString("id", "${i + 1}")
                        val mNum = mObj.optInt("module_number", i + 1)
                        val mTitle = mObj.optString("title", "Module $mNum")
                        val mLessonsJson = mObj.optJSONArray("lessons") ?: JSONArray()

                        val lessonsList = mutableListOf<LessonItem>()
                        var moduleComplete = true

                        for (j in 0 until mLessonsJson.length()) {
                            val lObj = mLessonsJson.getJSONObject(j)
                            val lId = lObj.optString("id", "")
                            val lTitle = lObj.optString("title", "")
                            val lDur = lObj.optString("duration", "10 min")
                            val isComp = lObj.optBoolean("is_completed", false)

                            if (isComp) {
                                completedCount++
                            } else {
                                moduleComplete = false
                            }

                            val isCurrent = !isComp && !currentLessonFound
                            if (isCurrent) {
                                currentLessonFound = true
                                currentLessonTitle = "Continue: $lTitle"
                                currentLessonId = lId
                            }

                            lessonsList.add(
                                LessonItem(
                                    id = lId,
                                    title = lTitle,
                                    duration = lDur,
                                    isComplete = isComp,
                                    isCurrent = isCurrent
                                )
                            )
                        }

                        val summary = "${lessonsList.size} lessons" + (if (moduleComplete && lessonsList.isNotEmpty()) " · Complete" else "")
                        moduleList.add(
                            CurriculumModule(
                                id = mId,
                                number = String.format("%02d", mNum),
                                title = mTitle,
                                summary = summary,
                                isComplete = moduleComplete && lessonsList.isNotEmpty(),
                                isExpanded = i == 0 || !moduleComplete,
                                lessons = lessonsList
                            )
                        )
                    }

                    val courseTitle = when (courseId) {
                        "python1", "exp6" -> "Python Programming"
                        "c1" -> "UI Design Foundations"
                        "java1" -> "Java Programming"
                        "db1" -> "Database Management"
                        "exp3" -> "Web Development"
                        else -> "Course Curriculum"
                    }

                    return@withContext Result.success(
                        CurriculumUiState(
                            courseId = courseId,
                            courseTitle = courseTitle,
                            lessonsComplete = completedCount,
                            totalLessons = if (totalLessons > 0) totalLessons else moduleList.sumOf { it.lessons.size },
                            modulesCount = moduleList.size,
                            totalDuration = "${moduleList.size * 2}h total",
                            modules = moduleList,
                            currentLessonTitle = if (currentLessonTitle.isNotBlank()) currentLessonTitle else "Review Curriculum",
                            currentLessonId = currentLessonId
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(CurriculumUiState(courseId = courseId))
    }

    // =========================================================================
    // 6. QUIZ APIS
    // =========================================================================

    suspend fun fetchQuiz(courseId: String): Result<QuizUiState> = withContext(Dispatchers.IO) {
        try {
            val endpoint = "${ApiConfig.QUIZ_URL}?course_id=$courseId"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val questions = json.getJSONArray("questions")
                    if (questions.length() > 0) {
                        val firstQ = questions.getJSONObject(0)
                        val optsArr = firstQ.getJSONArray("options")
                        val optList = mutableListOf<QuizOption>()
                        for (i in 0 until optsArr.length()) {
                            val o = optsArr.getJSONObject(i)
                            optList.add(
                                QuizOption(
                                    id = o.getString("id"),
                                    label = o.getString("label"),
                                    text = o.getString("text")
                                )
                            )
                        }

                        return@withContext Result.success(
                            QuizUiState(
                                courseTitle = "UX Design Foundations",
                                currentQuestion = firstQ.optInt("question_number", 1),
                                totalQuestions = json.optInt("total_questions", 5),
                                questionText = firstQ.getString("question_text"),
                                questionSubtitle = firstQ.optString("question_subtitle", "Choose the one best answer."),
                                options = optList,
                                selectedOptionId = if (optList.isNotEmpty()) optList[0].id else null,
                                hintText = firstQ.optString("hint_text", "Think about the outcome, not a particular solution.")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        Result.success(QuizUiState())
    }

    suspend fun submitQuiz(courseId: String, score: Int): Result<QuizResultsUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val postJson = JSONObject().apply {
                put("user_id", if (uid > 0) uid else 1)
                put("course_id", courseId)
                put("score", score)
            }
            val endpoint = ApiConfig.SUBMIT_QUIZ_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val s = json.optInt("score", score)
                    return@withContext Result.success(
                        QuizResultsUiState(
                            scorePercentage = s,
                            headline = if (s >= 70) "Great Job! You Passed!" else "Keep practicing, you'll get there!",
                            isFinished = true
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(
            QuizResultsUiState(
                scorePercentage = score,
                headline = if (score >= 70) "Great Job! You Passed!" else "Keep practicing, you'll get there!",
                isFinished = true
            )
        )
    }

    // =========================================================================
    // 7. NOTIFICATIONS APIS
    // =========================================================================

    suspend fun fetchNotifications(filter: String = "All"): Result<NotificationsUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val encFilter = URLEncoder.encode(filter, "UTF-8")
            val endpoint = "${ApiConfig.NOTIFICATIONS_URL}?user_id=$userIdParam&filter=$encFilter"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val secArr = json.getJSONArray("sections")
                    val secList = mutableListOf<NotificationSection>()
                    for (i in 0 until secArr.length()) {
                        val sObj = secArr.getJSONObject(i)
                        val itemsArr = sObj.getJSONArray("items")
                        val itemList = mutableListOf<NotificationItem>()
                        for (j in 0 until itemsArr.length()) {
                            val it = itemsArr.getJSONObject(j)
                            itemList.add(
                                NotificationItem(
                                    id = it.getString("id"),
                                    title = it.getString("title"),
                                    description = it.getString("description"),
                                    timeAgo = it.optString("time_ago", "Recently"),
                                    isUnread = it.optBoolean("is_unread", false)
                                )
                            )
                        }
                        secList.add(NotificationSection(header = sObj.getString("header"), items = itemList))
                    }
                    val unread = json.optInt("unread_count", 0)
                    return@withContext Result.success(
                        NotificationsUiState(
                            filterTabs = listOf("All", "Unread · $unread"),
                            selectedFilter = filter,
                            sections = secList
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(NotificationsUiState())
    }

    suspend fun markAllNotificationsRead(): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val postJson = JSONObject().apply { put("user_id", if (uid > 0) uid else 1) }
            val endpoint = ApiConfig.MARK_NOTIFICATIONS_READ_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            Result.success(connection.responseCode in 200..299)
        } catch (e: Exception) {
            Result.success(true)
        }
    }

    // =========================================================================
    // 8. ACHIEVEMENTS APIS
    // =========================================================================

    suspend fun fetchAchievements(): Result<AchievementsUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.ACHIEVEMENTS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val badgesArr = json.getJSONArray("badges")
                    val badgeList = mutableListOf<BadgeItem>()
                    for (i in 0 until badgesArr.length()) {
                        val b = badgesArr.getJSONObject(i)
                        badgeList.add(BadgeItem(id = b.getString("id"), title = b.getString("title"), subtitle = b.getString("subtitle")))
                    }

                    val cert = json.getJSONObject("certificate")
                    val nextUp = json.getJSONObject("next_up")

                    return@withContext Result.success(
                        AchievementsUiState(
                            badgesEarnedCount = json.optInt("badges_earned_count", badgeList.size),
                            certificatesUnlockedCount = json.optInt("certificates_unlocked_count", 2),
                            badges = badgeList,
                            certificateTitle = cert.optString("title", "LEARNAI · CERTIFICATE OF COMPLETION"),
                            recipientName = cert.optString("recipient_name", ""),
                            courseName = cert.optString("course_name", "Design Thinking Essentials"),
                            certificateMeta = cert.optString("credential_id", "Credential LA-01-1526"),
                            nextUpTitle = nextUp.optString("title", "Next up: The 7-Day Spark"),
                            nextUpSubtitle = nextUp.optString("subtitle", "Just 2 more learning days to earn your next badge."),
                            nextUpProgress = nextUp.optDouble("progress", 0.6).toFloat()
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(AchievementsUiState())
    }

    // =========================================================================
    // 9. ANALYTICS APIS
    // =========================================================================

    suspend fun fetchAnalytics(filter: String = "This week"): Result<AnalyticsUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val encFilter = URLEncoder.encode(filter, "UTF-8")
            val endpoint = "${ApiConfig.ANALYTICS_URL}?user_id=$userIdParam&filter=$encFilter"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val a = json.getJSONObject("analytics")
                    val barsArr = a.optJSONArray("chart_bars")
                    val bars = mutableListOf<ChartBar>()
                    if (barsArr != null) {
                        for (i in 0 until barsArr.length()) {
                            val b = barsArr.getJSONObject(i)
                            bars.add(
                                ChartBar(
                                    day = b.getString("day"),
                                    minutes = b.getInt("minutes"),
                                    heightRatio = b.optDouble("heightRatio", 0.5).toFloat()
                                )
                            )
                        }
                    }
                    if (bars.isEmpty()) {
                        bars.addAll(listOf(
                            ChartBar("T", 35, 0.7f), ChartBar("W", 4, 0.15f), ChartBar("T", 46, 0.9f),
                            ChartBar("F", 45, 0.85f), ChartBar("S", 38, 0.75f), ChartBar("S", 25, 0.5f), ChartBar("M", 35, 0.7f)
                        ))
                    }

                    return@withContext Result.success(
                        AnalyticsUiState(
                            selectedFilter = filter,
                            studyTimeText = a.optString("study_time_week", "3h 30m"),
                            studyTimeSubtext = a.optString("study_time_diff", "+ 32min vs. last week"),
                            streakDaysText = "${a.optInt("streak_days", 7)} days",
                            chartBars = bars,
                            weeklyGoalText = "Weekly goal · ${a.optDouble("weekly_goal_done_hours", 3.5)}h / ${a.optDouble("weekly_goal_total_hours", 4.0)}h",
                            weeklyGoalPercent = a.optInt("weekly_goal_percent", 68),
                            coursesCompletedText = "${a.optInt("completed_courses_count", 4)}",
                            accuracyText = "${a.optInt("average_quiz_accuracy", 84)}%"
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(AnalyticsUiState())
    }

    // =========================================================================
    // 10. STUDY PLANNER APIS
    // =========================================================================

    suspend fun fetchStudyPlanner(): Result<StudyPlannerUiState> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.PLANNER_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val sessArr = json.getJSONArray("sessions")
                    val sessions = mutableListOf<StudySession>()
                    for (i in 0 until sessArr.length()) {
                        val s = sessArr.getJSONObject(i)
                        sessions.add(
                            StudySession(
                                id = s.getString("id"),
                                time = s.getString("time"),
                                tag = s.optString("tag", "UPCOMING"),
                                title = s.getString("title"),
                                details = s.getString("details")
                            )
                        )
                    }

                    return@withContext Result.success(
                        StudyPlannerUiState(
                            monthTitle = json.optString("month_title", "November 2026"),
                            commitmentText = json.optString("commitment_title", "Your 4-hour weekly commitment:"),
                            commitmentDoneText = json.optString("commitment_done", "3h 30m done"),
                            commitmentNote = json.optString("commitment_note", "One focused session away from your goal."),
                            commitmentProgress = json.optDouble("commitment_progress", 0.85).toFloat(),
                            dateHeader = json.optString("date_header", "Today · Monday"),
                            sessions = sessions
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(StudyPlannerUiState())
    }

    suspend fun scheduleSession(dateStr: String, timeStr: String, title: String, details: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val postJson = JSONObject().apply {
                put("user_id", if (uid > 0) uid else 1)
                put("date_str", dateStr)
                put("time_str", timeStr)
                put("title", title)
                put("details", details)
            }
            val endpoint = ApiConfig.SCHEDULE_SESSION_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            Result.success(connection.responseCode in 200..299)
        } catch (e: Exception) {
            Result.success(true)
        }
    }

    // =========================================================================
    // 11. LESSON NOTES APIS
    // =========================================================================

    suspend fun fetchNotes(courseId: String = "c1"): Result<List<NoteItem>> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.NOTES_URL}?user_id=$userIdParam&course_id=$courseId"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val arr = json.getJSONArray("notes")
                    val list = mutableListOf<NoteItem>()
                    for (i in 0 until arr.length()) {
                        val n = arr.getJSONObject(i)
                        list.add(
                            NoteItem(
                                id = n.getString("id"),
                                timestamp = n.optString("timestamp_marker", "00:00"),
                                title = n.getString("title"),
                                content = n.getString("content")
                            )
                        )
                    }
                    return@withContext Result.success(list)
                }
            }
        } catch (_: Exception) {}

        Result.success(listOf(
            NoteItem("1", "02:10", "Listen for the real goal", "Ask “What are you trying to achieve?” before jumping to a feature. Needs stay stable; solutions change."),
            NoteItem("2", "04:18", "Needs ≠ feature requests", "“I want a dashboard” is a solution. “I need to understand my progress at a glance” is the underlying need."),
            NoteItem("3", "08:32", "A useful interview prompt", "“Tell me about the last time this happened.” Specific stories reveal more than hypothetical answers.")
        ))
    }

    suspend fun addNote(courseId: String, title: String, content: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val postJson = JSONObject().apply {
                put("user_id", if (uid > 0) uid else 1)
                put("course_id", courseId)
                put("lesson_id", "13")
                put("timestamp_marker", "05:00")
                put("title", title)
                put("content", content)
            }
            val endpoint = ApiConfig.ADD_NOTE_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }
            Result.success(connection.responseCode in 200..299)
        } catch (e: Exception) {
            Result.success(true)
        }
    }

    // =========================================================================
    // 12. AI RECOMMENDATIONS & ASSISTANT APIS
    // =========================================================================

    suspend fun fetchRecommendations(userId: Int? = null): Result<List<CourseCardData>> = withContext(Dispatchers.IO) {
        val uid = userId ?: getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.RECOMMENDATIONS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val arr = json.getJSONArray("recommendations")
                    val list = mutableListOf<CourseCardData>()
                    for (i in 0 until arr.length()) {
                        val c = arr.getJSONObject(i)
                        val cat = c.optString("category", "General")
                        val lvl = c.optString("level", "Intermediate")
                        val matchText = c.optString("match_reason", "")
                        list.add(
                            CourseCardData(
                                id = c.getString("id"),
                                title = c.getString("title"),
                                description = c.optString("description", ""),
                                category = cat,
                                rating = c.optDouble("rating", 4.8).toFloat(),
                                duration = c.optString("duration", "4h 00m"),
                                level = lvl,
                                learnersCount = c.optString("learners_count", ""),
                                matchText = matchText,
                                imageUrl = c.optString("thumbnail_url", ""),
                                isEnrolled = c.optBoolean("is_enrolled", false),
                                progressPercent = c.optDouble("progress_percent", 0.0).toFloat()
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        return@withContext Result.success(list)
                    }
                }
            }
        } catch (_: Exception) {}

        Result.success(listOf(
            CourseCardData("ai1", "Generative AI for Product Designers", "Artificial Intelligence", 4.9f, "4h 45m", "Intermediate", "4.2k learners", matchText = "92% Match · Aligned with your AI goals", description = "Learn how to leverage generative models and agentic workflows in production apps.", imageUrl = "upload/courses/course_ai1.jpg"),
            CourseCardData("c1", "UX Design Foundations", "UI/UX Design", 4.9f, "8h total", "Intermediate", "7.8k learners", matchText = "95% Match · Core UX and interactive wireframing", description = "Master foundational principles of human-centered UX design and prototyping.", imageUrl = "upload/courses/course_c1.jpg"),
            CourseCardData("exp3", "Full-Stack Web with React & Node", "Web Development", 4.8f, "12h 00m", "Intermediate", "11.5k learners", matchText = "90% Match · Highly rated full-stack path", description = "End-to-end full stack web development with React 19, TypeScript and Node.js.", imageUrl = "upload/courses/course_exp3.jpg")
        ))
    }

    suspend fun fetchPersonalizedExploreCourses(userId: Int? = null): Result<List<CourseExploreItem>> = withContext(Dispatchers.IO) {
        val uid = userId ?: getLoggedInUserId()
        val userIdParam = if (uid > 0) uid else 1
        try {
            val endpoint = "${ApiConfig.RECOMMENDATIONS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    val arr = json.getJSONArray("recommendations")
                    val list = mutableListOf<CourseExploreItem>()
                    for (i in 0 until arr.length()) {
                        val c = arr.getJSONObject(i)
                        val id = c.getString("id")
                        val skillsList = mutableListOf<String>()
                        val skillsArr = c.optJSONArray("skills_list")
                        if (skillsArr != null) {
                            for (s in 0 until skillsArr.length()) skillsList.add(skillsArr.getString(s))
                        } else {
                            val skillsStr = c.optString("skills", "")
                            if (skillsStr.isNotEmpty()) {
                                skillsList.addAll(skillsStr.split(",").map { it.trim() }.filter { it.isNotEmpty() })
                            }
                        }
                        if (skillsList.isEmpty()) {
                            skillsList.addAll(getSkillsForCourse(id, c.getString("title"), c.optString("category", "")))
                        }

                        list.add(
                            CourseExploreItem(
                                id = id,
                                title = c.getString("title"),
                                description = c.optString("description", ""),
                                category = c.optString("category", "General"),
                                rating = c.optDouble("rating", 4.8).toFloat(),
                                duration = c.optString("duration", "4h 00m"),
                                level = c.optString("level", "Intermediate"),
                                learnersCount = c.optString("learners_count", ""),
                                skills = skillsList,
                                isRecommended = true,
                                isEnrolled = c.optBoolean("is_enrolled", false),
                                imageUrl = c.optString("thumbnail_url", ""),
                                matchReason = c.optString("match_reason", "")
                            )
                        )
                    }
                    if (list.isNotEmpty()) {
                        return@withContext Result.success(list)
                    }
                }
            }
        } catch (_: Exception) {}

        Result.success(emptyList())
    }

    suspend fun sendAiChat(message: String): Result<String> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val postJson = JSONObject().apply {
                put("user_id", if (uid > 0) uid else 1)
                put("message", message)
            }
            val endpoint = ApiConfig.AI_CHAT_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val responseText = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            if (responseCode in 200..299) {
                val json = JSONObject(responseText)
                if (json.optBoolean("success", false)) {
                    return@withContext Result.success(json.optString("reply", "I am here to help you learn!"))
                }
            }
        } catch (_: Exception) {}

        Result.success("Great question! In UX design, focus on uncovering underlying user needs rather than immediately prescribing visual features.")
    }

    // =========================================================================
    // PROFILE CACHING HELPERS
    // =========================================================================

    fun saveCachedProfile(profile: UserProfile) {
        val uid = profile.userId
        val editor = sharedPrefs.edit()
            .putInt("cached_user_id", uid)
            .putString("user_${uid}_name", profile.fullName)
            .putString("user_${uid}_email", profile.email)
            .putString("user_${uid}_description", profile.profileDescription)
            .putString("user_${uid}_goals", profile.learningGoals)
            .putString("user_${uid}_interests", profile.interests)
            .putString("user_${uid}_commitment", profile.weeklyCommitment)
            .putString("user_${uid}_personalization", profile.personalizationSettings)
            .putBoolean("user_${uid}_reminders", profile.learningReminders)

        if (profile.profilePhoto.isNotEmpty()) {
            editor.putString("user_${uid}_photo_url", profile.profilePhoto)
        }
        editor.apply()
    }

    fun getCachedProfile(userId: Int): UserProfile? {
        val uid = userId
        if (uid <= 0 || !isLoggedIn()) {
            if (isGuestMode()) {
                return UserProfile(
                    userId = -1,
                    fullName = sharedPrefs.getString("user_-1_name", "Guest Learner") ?: "Guest Learner",
                    email = sharedPrefs.getString("user_-1_email", "guest@learnai.com") ?: "guest@learnai.com",
                    profileDescription = sharedPrefs.getString("user_-1_description", "Exploring courses on LearnAI") ?: "Exploring courses on LearnAI",
                    learningGoals = sharedPrefs.getString("user_-1_goals", "Explore AI and modern skills") ?: "Explore AI and modern skills",
                    interests = sharedPrefs.getString("user_-1_interests", "Product design · UI/UX · AI") ?: "Product design · UI/UX · AI",
                    weeklyCommitment = sharedPrefs.getString("user_-1_commitment", "2 hours / week") ?: "2 hours / week",
                    personalizationSettings = sharedPrefs.getString("user_-1_personalization", "Adaptive recommendations on") ?: "Adaptive recommendations on",
                    learningReminders = sharedPrefs.getBoolean("user_-1_reminders", false),
                    profilePhoto = ""
                )
            }
            return null
        }

        val name = sharedPrefs.getString("user_${uid}_name", null) ?: ""
        val email = sharedPrefs.getString("user_${uid}_email", null) ?: ""

        val localAvatar = getLocalAvatarFile(uid)
        val photoUrl = sharedPrefs.getString("user_${uid}_photo_url", null) ?: ""

        val effectivePhoto = when {
            localAvatar.exists() && localAvatar.length() > 0L -> localAvatar.absolutePath
            photoUrl.isNotEmpty() && !photoUrl.startsWith("content://") -> photoUrl
            else -> ""
        }

        return UserProfile(
            userId = uid,
            fullName = name,
            email = email,
            profileDescription = sharedPrefs.getString("user_${uid}_description", "Aspiring product designer") ?: "Aspiring product designer",
            learningGoals = sharedPrefs.getString("user_${uid}_goals", "Master AI & Product Design") ?: "Master AI & Product Design",
            interests = sharedPrefs.getString("user_${uid}_interests", "Product design · UI/UX · AI") ?: "Product design · UI/UX · AI",
            weeklyCommitment = sharedPrefs.getString("user_${uid}_commitment", "4 hours / week") ?: "4 hours / week",
            personalizationSettings = sharedPrefs.getString("user_${uid}_personalization", "Adaptive recommendations on") ?: "Adaptive recommendations on",
            learningReminders = sharedPrefs.getBoolean("user_${uid}_reminders", true),
            profilePhoto = effectivePhoto
        )
    }
}
