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
import com.example.elearning.ui.home.WeeklyActivity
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
import com.example.elearning.ui.learning.*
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
                connectTimeout = 20000
                readTimeout = 75000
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
                connectTimeout = 20000
                readTimeout = 75000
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
                connectTimeout = 20000
                readTimeout = 75000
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
                connectTimeout = 20000
                readTimeout = 75000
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
                connectTimeout = 20000
                readTimeout = 75000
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

    data class SmartCourseSearchResult(
        val courses: List<CourseExploreItem>,
        val aiGenerated: Boolean = false,
        val searchMessage: String = ""
    )

    suspend fun fetchCoursesSmart(
        category: String = "All",
        search: String = "",
        allowAi: Boolean = false
    ): Result<SmartCourseSearchResult> = withContext(Dispatchers.IO) {
        val uid = getLoggedInUserId()
        try {
            val encCat = URLEncoder.encode(category, "UTF-8")
            val encSearch = URLEncoder.encode(search, "UTF-8")
            val endpoint = buildString {
                append("${ApiConfig.COURSES_URL}?category=$encCat&search=$encSearch&user_id=$uid")
                if (allowAi && search.isNotBlank()) append("&allow_ai=1")
            }

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = if (allowAi && search.isNotBlank()) 65000 else 15000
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
                    return@withContext Result.success(
                        SmartCourseSearchResult(
                            courses = list.distinctBy { it.id },
                            aiGenerated = json.optBoolean("ai_generated", false),
                            searchMessage = json.optSafeString("search_message", "")
                        )
                    )
                }
            }
            return@withContext Result.failure(Exception("Unable to search courses right now."))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Searching courses")))
        }
    }

    suspend fun fetchCourses(category: String = "All", search: String = ""): Result<List<CourseExploreItem>> = withContext(Dispatchers.IO) {
        val smart = fetchCoursesSmart(category, search, allowAi = false)
        if (smart.isSuccess) {
            return@withContext Result.success(smart.getOrNull()?.courses.orEmpty())
        }
        if (search.isBlank()) {
            return@withContext Result.success(getDefaultExploreCourses())
        }
        Result.failure(smart.exceptionOrNull() ?: Exception("Search unavailable"))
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

    private fun requireAuthenticatedUserId(): Int {
        val uid = getLoggedInUserId()
        return if (uid > 0 && hasActiveSession()) uid else 0
    }

    data class HomeDashboardData(
        val overallProgressPercent: Float = 0f,
        val completedCoursesCount: Int = 0,
        val ongoingCoursesCount: Int = 0,
        val totalLearningHours: Float = 0f,
        val streakDays: Int = 0,
        val dailyMinutesDone: Int = 0,
        val dailyGoalMinutes: Int = 35,
        val weeklyActivity: List<WeeklyActivity> = listOf(
            WeeklyActivity("Mon", 0, 0f),
            WeeklyActivity("Tue", 0, 0f),
            WeeklyActivity("Wed", 0, 0f),
            WeeklyActivity("Thu", 0, 0f),
            WeeklyActivity("Fri", 0, 0f),
            WeeklyActivity("Sat", 0, 0f),
            WeeklyActivity("Sun", 0, 0f)
        ),
        val continueLearningCourse: CourseCardData? = null
    )

    suspend fun fetchHomeDashboard(): Result<HomeDashboardData> = withContext(Dispatchers.IO) {
        val uid = requireAuthenticatedUserId()
        if (uid <= 0) {
            return@withContext Result.success(HomeDashboardData())
        }
        try {
            val endpoint = "${ApiConfig.LEARNING_DASHBOARD_URL}?user_id=$uid"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(conn)
            val json = parseJsonObjectSafe(text)
            if (code in 200..299 && json?.optBoolean("success", false) == true) {
                val weekArr = json.optJSONArray("weekly_activity") ?: JSONArray()
                val weekly = mutableListOf<WeeklyActivity>()
                for (i in 0 until weekArr.length()) {
                    val w = weekArr.optJSONObject(i) ?: continue
                    weekly.add(
                        WeeklyActivity(
                            day = w.optString("day", ""),
                            minutes = w.optInt("minutes", 0),
                            heightRatio = w.optDouble("heightRatio", 0.0).toFloat()
                        )
                    )
                }
                val contObj = json.optJSONObject("continue_learning_course")
                val continueCourse = contObj?.let { c ->
                    CourseCardData(
                        id = c.optString("id", ""),
                        title = c.optString("title", ""),
                        category = c.optString("category", ""),
                        rating = c.optDouble("rating", 4.8).toFloat(),
                        duration = c.optString("duration", "8h total"),
                        level = c.optString("level", "Beginner"),
                        progressPercent = c.optDouble("progress_percent", 0.0).toFloat(),
                        completedLessons = c.optInt("completed_lessons", 0),
                        totalLessons = c.optInt("total_lessons", 0),
                        nextLesson = c.optString("next_lesson", ""),
                        isEnrolled = c.optBoolean("is_enrolled", true),
                        imageUrl = ApiConfig.getFullUrl(c.optString("thumbnail_url", ""))
                    )
                }?.takeIf { it.id.isNotBlank() }

                return@withContext Result.success(
                    HomeDashboardData(
                        overallProgressPercent = json.optDouble("overall_progress_percent", 0.0).toFloat(),
                        completedCoursesCount = json.optInt("completed_courses_count", 0),
                        ongoingCoursesCount = json.optInt("ongoing_courses_count", 0),
                        totalLearningHours = json.optDouble("total_learning_hours", 0.0).toFloat(),
                        streakDays = json.optInt("streak_days", 0),
                        dailyMinutesDone = json.optInt("daily_minutes_done", 0),
                        dailyGoalMinutes = json.optInt("daily_goal_minutes", 35),
                        weeklyActivity = if (weekly.size == 7) weekly else HomeDashboardData().weeklyActivity,
                        continueLearningCourse = continueCourse
                    )
                )
            }
        } catch (_: Exception) {}

        Result.failure(Exception("Unable to load dashboard"))
    }

    suspend fun fetchEnrolledCourses(filter: String = "All"): Result<List<EnrolledCourseData>> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) {
            return@withContext Result.success(emptyList())
        }
        try {
            val encFilter = URLEncoder.encode(filter, "UTF-8")
            val endpoint = "${ApiConfig.ENROLLED_COURSES_URL}?user_id=$userIdParam&filter=$encFilter"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                applyCommonHeaders(this)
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

        Result.failure(Exception("Unable to load enrolled courses"))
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
                connectTimeout = 20000
                readTimeout = 75000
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

    // =========================================================================
    // 5. DYNAMIC AI LEARNING MODULE (FLASHCARDS, NOTES, QUIZZES, TOPICS)
    // =========================================================================

    private fun applyCommonHeaders(conn: HttpURLConnection, hasJsonBody: Boolean = false) {
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("ngrok-skip-browser-warning", "true")
        if (hasJsonBody) {
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        val token = getAuthToken()
        if (!token.isNullOrBlank()) {
            conn.setRequestProperty("Authorization", "Bearer $token")
        }
    }

    private fun readConnectionText(conn: HttpURLConnection): Pair<Int, String> {
        val code = conn.responseCode
        val stream = (if (code in 200..299) conn.inputStream else conn.errorStream) ?: conn.inputStream
        val text = if (stream != null) BufferedReader(InputStreamReader(stream)).use { it.readText() } else "{}"
        return code to text
    }

    private fun parseJsonObjectSafe(rawText: String): JSONObject? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
            return null
        }
        return try {
            JSONObject(trimmed)
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optSafeString(key: String, fallback: String = ""): String {
        if (!has(key) || isNull(key)) return fallback
        val value = optString(key, fallback)
        return if (value.equals("null", ignoreCase = true)) fallback else value
    }

    suspend fun fetchCourseTopics(courseId: String): Result<Triple<String, String, Pair<Int, List<LearningTopicItem>>>> =
        fetchCourseTopicsDetailed(courseId).map {
            Triple(it.courseTitle, it.recommendedDifficulty, Pair(it.masteryPercent, it.topics))
        }

    suspend fun fetchCourseTopicsDetailed(courseId: String): Result<CourseTopicsFetchResult> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        try {
            val endpoint = "${ApiConfig.LEARNING_TOPICS_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}&user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(connection)
            val json = parseJsonObjectSafe(text)
                ?: return@withContext Result.failure(Exception("Server returned an invalid or empty topics response. Please retry."))
            if (code in 200..299 && json.optBoolean("success", false)) {
                val cObj = json.optJSONObject("course")
                val cTitle = cObj?.optSafeString("title", "Course") ?: "Course"
                val recDiff = json.optSafeString("recommended_difficulty", "Beginner")
                val mastery = json.optInt("mastery_percent", 0)
                val recNextId = json.optJSONObject("recommended_next_topic")?.optSafeString("topic_id", "")?.takeIf { it.isNotBlank() }
                val arr = json.optJSONArray("topics") ?: JSONArray()
                val list = mutableListOf<LearningTopicItem>()
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val p = t.optJSONObject("progress")
                    val tId = t.optSafeString("id", "")
                    if (tId.isBlank()) continue
                    list.add(
                        LearningTopicItem(
                            id = tId,
                            courseId = t.optSafeString("course_id", courseId),
                            subject = t.optSafeString("subject", ""),
                            topicName = t.optSafeString("topic_name", ""),
                            subtopicName = t.optSafeString("subtopic_name", t.optSafeString("topic_name", "")),
                            difficultyLevel = t.optSafeString("difficulty_level", "Beginner"),
                            orderIndex = t.optInt("order_index", i + 1),
                            masteryStatus = p?.optSafeString("mastery_status", "not_started") ?: "not_started",
                            latestQuizScore = if (p != null && p.has("latest_quiz_score") && !p.isNull("latest_quiz_score")) p.optInt("latest_quiz_score") else null,
                            flashcardsKnown = p?.optInt("flashcards_known", 0) ?: 0,
                            flashcardsNeedReview = p?.optInt("flashcards_need_review", 0) ?: 0
                        )
                    )
                }
                return@withContext Result.success(
                    CourseTopicsFetchResult(
                        courseTitle = cTitle,
                        recommendedDifficulty = recDiff,
                        masteryPercent = mastery,
                        recommendedNextTopicId = recNextId,
                        topics = list
                    )
                )
            }
            return@withContext Result.failure(Exception(json.optSafeString("message", "Unable to load topics")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading course topics")))
        }
    }

    suspend fun fetchDynamicFlashcards(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean = false
    ): Result<List<FlashcardItem>> =
        fetchDynamicFlashcardsDetailed(courseId, topicId, difficulty, regenerate).map { it.flashcards }

    suspend fun fetchDynamicFlashcardsDetailed(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean = false
    ): Result<FlashcardsFetchResult> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        try {
            val endpoint = buildString {
                append("${ApiConfig.LEARNING_FLASHCARDS_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}")
                append("&topic_id=${URLEncoder.encode(topicId, "UTF-8")}")
                append("&difficulty=${URLEncoder.encode(difficulty, "UTF-8")}")
                append("&user_id=$userIdParam")
                if (regenerate) append("&regenerate=1")
            }
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20000
                readTimeout = 75000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(connection)
            val json = parseJsonObjectSafe(text)
                ?: return@withContext Result.failure(Exception("Server returned an invalid or empty flashcards response. Please retry."))
            if (code in 200..299 && json.optBoolean("success", false)) {
                val arr = json.optJSONArray("flashcards") ?: JSONArray()
                val seenQuestions = mutableSetOf<String>()
                val list = mutableListOf<FlashcardItem>()
                for (i in 0 until arr.length()) {
                    val f = arr.optJSONObject(i) ?: continue
                    val cardId = f.optInt("id", 0)
                    val frontQ = f.optSafeString("front_question", "").trim()
                    val backA = f.optSafeString("back_answer", "").trim()
                    if (cardId <= 0 || frontQ.isBlank() || backA.isBlank()) continue
                    if (!seenQuestions.add(frontQ.lowercase())) continue
                    val ptsArr = f.optJSONArray("important_points") ?: JSONArray()
                    val pts = (0 until ptsArr.length()).mapNotNull { idx ->
                        if (ptsArr.isNull(idx)) null else ptsArr.optString(idx, "").trim().takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    }
                    list.add(
                        FlashcardItem(
                            id = cardId,
                            courseId = f.optSafeString("course_id", courseId),
                            topicId = f.optSafeString("topic_id", topicId),
                            difficultyLevel = f.optSafeString("difficulty_level", difficulty),
                            frontQuestion = frontQ,
                            conceptTag = f.optSafeString("concept_tag", ""),
                            backAnswer = backA,
                            explanation = f.optSafeString("explanation", ""),
                            importantPoints = pts,
                            exampleText = f.optSafeString("example_text", ""),
                            userStatus = f.optSafeString("user_status", "unseen"),
                            isBookmarked = f.optBoolean("is_bookmarked", false)
                        )
                    )
                }
                return@withContext Result.success(
                    FlashcardsFetchResult(
                        flashcards = list,
                        slmConfigured = json.optBoolean("slm_configured", false),
                        slmModel = json.optSafeString("slm_model", ""),
                        datasetSource = json.optSafeString("dataset_source", "")
                    )
                )
            }
            return@withContext Result.failure(Exception(json.optSafeString("message", "Unable to load flashcards")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading flashcards")))
        }
    }

    suspend fun saveFlashcardProgress(
        flashcardId: Int,
        status: String,
        isBookmarked: Boolean
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(false)
        try {
            val body = JSONObject().apply {
                put("action", "progress")
                put("user_id", userIdParam)
                put("flashcard_id", flashcardId)
                put("status", status)
                put("is_bookmarked", isBookmarked)
            }
            val conn = (URL(ApiConfig.LEARNING_FLASHCARDS_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 12000
                doOutput = true
                applyCommonHeaders(this, hasJsonBody = true)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val (code, text) = readConnectionText(conn)
            val json = parseJsonObjectSafe(text)
            val ok = code in 200..299 && (json?.optBoolean("success", true) ?: false)
            return@withContext if (ok) {
                Result.success(true)
            } else {
                Result.failure(Exception(json?.optSafeString("message", "Could not save flashcard progress") ?: "Could not save flashcard progress"))
            }
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Saving flashcard progress")))
        }
    }

    suspend fun fetchStructuredNotes(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean = false
    ): Result<StructuredNoteData> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        try {
            val endpoint = buildString {
                append("${ApiConfig.LEARNING_NOTES_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}")
                append("&topic_id=${URLEncoder.encode(topicId, "UTF-8")}")
                append("&difficulty=${URLEncoder.encode(difficulty, "UTF-8")}")
                append("&user_id=$userIdParam")
                if (regenerate) append("&regenerate=1")
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20000
                readTimeout = 75000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(conn)
            val json = JSONObject(text)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val n = json.getJSONObject("note")
                val objArr = n.optJSONArray("learning_objectives") ?: JSONArray()
                val conArr = n.optJSONArray("important_concepts") ?: JSONArray()
                val defArr = n.optJSONArray("key_definitions") ?: JSONArray()
                val exArr = n.optJSONArray("real_world_examples") ?: JSONArray()
                val ptArr = n.optJSONArray("important_points") ?: JSONArray()
                val pqArr = n.optJSONArray("practice_questions") ?: JSONArray()

                return@withContext Result.success(
                    StructuredNoteData(
                        id = n.getInt("id"),
                        title = n.getString("title"),
                        difficultyLevel = n.optString("difficulty_level", difficulty),
                        introduction = n.optString("introduction", ""),
                        objectives = (0 until objArr.length()).map { objArr.getString(it) },
                        concepts = (0 until conArr.length()).map {
                            val o = conArr.getJSONObject(it)
                            o.optString("name", "") to o.optString("detail", "")
                        },
                        detailedExplanation = n.optString("detailed_explanation", ""),
                        definitions = (0 until defArr.length()).map {
                            val d = defArr.getJSONObject(it)
                            Triple(d.optString("term", ""), d.optString("definition", ""), d.optString("example", ""))
                        },
                        examples = (0 until exArr.length()).map {
                            val e = exArr.getJSONObject(it)
                            Triple(e.optString("title", ""), e.optString("code", ""), e.optString("outcome", ""))
                        },
                        importantPoints = (0 until ptArr.length()).map { ptArr.getString(it) },
                        summary = n.optString("summary", ""),
                        practiceQuestions = (0 until pqArr.length()).map {
                            val q = pqArr.getJSONObject(it)
                            q.optString("question", "") to q.optString("answer", "")
                        },
                        isSaved = n.optBoolean("is_saved", false),
                        isBookmarked = n.optBoolean("is_bookmarked", false),
                        datasetSource = json.optString("dataset_source", "")
                    )
                )
            }
            return@withContext Result.failure(Exception(json.optString("message", "Notes unavailable")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading study notes")))
        }
    }

    suspend fun fetchSavedStructuredNotes(courseId: String = ""): Result<List<SavedNoteSummary>> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(emptyList())
        try {
            val endpoint = buildString {
                append("${ApiConfig.LEARNING_NOTES_URL}?user_id=$userIdParam&bookmarked_only=1")
                if (courseId.isNotBlank()) append("&course_id=${URLEncoder.encode(courseId, "UTF-8")}")
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 12000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(conn)
            val json = JSONObject(text)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val arr = json.optJSONArray("saved_notes") ?: JSONArray()
                val list = (0 until arr.length()).map {
                    val row = arr.getJSONObject(it)
                    SavedNoteSummary(
                        id = row.optInt("id", 0),
                        courseId = row.optString("course_id", ""),
                        courseTitle = row.optString("course_title", ""),
                        topicId = row.optString("topic_id", ""),
                        subtopicName = row.optString("subtopic_name", ""),
                        difficultyLevel = row.optString("difficulty_level", "Beginner"),
                        title = row.optString("title", "Study Notes")
                    )
                }
                return@withContext Result.success(list)
            }
            return@withContext Result.failure(Exception(json.optString("message", "Unable to load saved notes")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading saved notes")))
        }
    }

    suspend fun updateNoteBookmark(noteId: Int, action: String, value: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(false)
        try {
            val body = JSONObject().apply {
                put("action", action)
                put("user_id", userIdParam)
                put("note_id", noteId)
                if (action == "save") put("is_saved", value) else put("is_bookmarked", value)
            }
            val conn = (URL(ApiConfig.LEARNING_NOTES_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 12000
                doOutput = true
                applyCommonHeaders(this, hasJsonBody = true)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val (code, text) = readConnectionText(conn)
            val json = parseJsonObjectSafe(text)
            val ok = code in 200..299 && (json?.optBoolean("success", true) ?: false)
            return@withContext if (ok) {
                Result.success(true)
            } else {
                Result.failure(Exception(json?.optSafeString("message", "Could not save flashcard progress") ?: "Could not save flashcard progress"))
            }
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Updating note bookmark")))
        }
    }

    suspend fun fetchDynamicQuiz(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean = false
    ): Result<List<DynamicQuizQuestionItem>> =
        fetchDynamicQuizDetailed(courseId, topicId, difficulty, regenerate).map { it.questions }

    suspend fun fetchDynamicQuizDetailed(
        courseId: String,
        topicId: String,
        difficulty: String,
        regenerate: Boolean = false
    ): Result<QuizFetchResult> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        try {
            val endpoint = buildString {
                append("${ApiConfig.LEARNING_QUIZ_URL}?course_id=${URLEncoder.encode(courseId, "UTF-8")}")
                append("&topic_id=${URLEncoder.encode(topicId, "UTF-8")}")
                append("&difficulty=${URLEncoder.encode(difficulty, "UTF-8")}")
                append("&user_id=$userIdParam")
                if (regenerate) append("&regenerate=1")
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20000
                readTimeout = 75000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(conn)
            val json = JSONObject(text)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val arr = json.getJSONArray("questions")
                val list = mutableListOf<DynamicQuizQuestionItem>()
                for (i in 0 until arr.length()) {
                    val q = arr.getJSONObject(i)
                    val optsArr = q.optJSONArray("options") ?: JSONArray()
                    val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                    list.add(
                        DynamicQuizQuestionItem(
                            id = q.getInt("id"),
                            questionType = q.optString("question_type", "MCQ"),
                            difficultyLevel = q.optString("difficulty_level", difficulty),
                            questionText = q.getString("question_text"),
                            options = opts,
                            explanation = q.optString("explanation", "")
                        )
                    )
                }
                return@withContext Result.success(
                    QuizFetchResult(
                        questions = list,
                        slmConfigured = json.optBoolean("slm_configured", false),
                        slmModel = json.optString("slm_model", ""),
                        datasetSource = json.optString("dataset_source", "")
                    )
                )
            }
            return@withContext Result.failure(Exception(json.optString("message", "Quiz unavailable")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading quiz")))
        }
    }

    suspend fun submitDynamicQuiz(
        courseId: String,
        topicId: String,
        difficulty: String,
        answers: Map<Int, String>
    ): Result<TopicQuizResultData> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.failure(Exception("Please sign in to save quiz progress."))
        try {
            val ansArray = JSONArray()
            answers.forEach { (qid, ans) ->
                ansArray.put(JSONObject().apply {
                    put("question_id", qid)
                    put("selected_answer", ans)
                })
            }
            val body = JSONObject().apply {
                put("action", "submit")
                put("user_id", userIdParam)
                put("course_id", courseId)
                put("topic_id", topicId)
                put("difficulty", difficulty)
                put("answers", ansArray)
            }
            val conn = (URL(ApiConfig.LEARNING_QUIZ_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 15000
                doOutput = true
                applyCommonHeaders(this, hasJsonBody = true)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val (code, text) = readConnectionText(conn)
            val json = JSONObject(text)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val evArr = json.optJSONArray("evaluations") ?: JSONArray()
                val evals = (0 until evArr.length()).map {
                    val ev = evArr.getJSONObject(it)
                    TopicQuizEvaluationItem(
                        questionId = ev.getInt("question_id"),
                        questionType = ev.optString("question_type", "MCQ"),
                        questionText = ev.optString("question_text", ""),
                        userAnswer = ev.optString("user_answer", ""),
                        correctAnswer = ev.optString("correct_answer", ""),
                        isCorrect = ev.optBoolean("is_correct", false),
                        explanation = ev.optString("explanation", "")
                    )
                }
                val nextRecJson = json.optJSONObject("next_recommendation")
                val nextRec = nextRecJson?.let { r ->
                    TopicRecommendationUi(
                        courseId = r.optString("course_id", courseId),
                        courseTitle = r.optString("course_title", ""),
                        topicId = r.optString("topic_id", ""),
                        topicName = r.optString("topic_name", ""),
                        recommendationType = r.optString("recommendation_type", ""),
                        recommendedAction = r.optString("recommended_action", ""),
                        recommendedDifficulty = r.optString("recommended_difficulty", difficulty),
                        reason = r.optString("reason", "")
                    )
                }
                return@withContext Result.success(
                    TopicQuizResultData(
                        score = json.optInt("score", 0),
                        correctCount = json.optInt("correct_count", 0),
                        totalQuestions = json.optInt("total_questions", evals.size),
                        passed = json.optBoolean("passed", false),
                        message = json.optString("message", ""),
                        recommendedDifficulty = json.optString("recommended_difficulty", difficulty),
                        evaluations = evals,
                        nextRecommendation = nextRec
                    )
                )
            }
            return@withContext Result.failure(Exception(json.optString("message", "Submission failed")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Submitting quiz")))
        }
    }

    suspend fun fetchTopicRecommendations(courseId: String = ""): Result<List<TopicRecommendationUi>> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        try {
            val endpoint = buildString {
                append("${ApiConfig.LEARNING_RECOMMENDATIONS_URL}?user_id=$userIdParam")
                if (courseId.isNotBlank()) append("&course_id=${URLEncoder.encode(courseId, "UTF-8")}")
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 20000
                applyCommonHeaders(this)
            }
            val (code, text) = readConnectionText(conn)
            val json = JSONObject(text)
            if (code in 200..299 && json.optBoolean("success", false)) {
                val arr = json.optJSONArray("recommendations") ?: JSONArray()
                val list = (0 until arr.length()).map {
                    val r = arr.getJSONObject(it)
                    TopicRecommendationUi(
                        courseId = r.optString("course_id", ""),
                        courseTitle = r.optString("course_title", ""),
                        topicId = r.optString("topic_id", ""),
                        topicName = r.optString("topic_name", ""),
                        recommendationType = r.optString("recommendation_type", ""),
                        recommendedAction = r.optString("recommended_action", ""),
                        recommendedDifficulty = r.optString("recommended_difficulty", "Beginner"),
                        reason = r.optString("reason", "")
                    )
                }
                return@withContext Result.success(list)
            }
            return@withContext Result.failure(Exception(json.optString("message", "Recommendations unavailable")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Loading recommendations")))
        }
    }

    suspend fun sendAiChatWithContext(
        message: String,
        courseId: String = "",
        topicId: String = "",
        difficultyLevel: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("Please enter a question about this topic."))
        }
        val uid = requireAuthenticatedUserId()
        try {
            val body = JSONObject().apply {
                put("user_id", uid)
                put("message", trimmed)
                if (courseId.isNotBlank()) put("course_id", courseId)
                if (topicId.isNotBlank()) put("topic_id", topicId)
                if (difficultyLevel.isNotBlank()) put("difficulty_level", difficultyLevel)
            }
            val conn = (URL(ApiConfig.AI_CHAT_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 75000
                doOutput = true
                applyCommonHeaders(this, hasJsonBody = true)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            val (code, text) = readConnectionText(conn)
            val json = parseJsonObjectSafe(text)
                ?: return@withContext Result.failure(Exception("Server returned an invalid or empty AI response. Please retry."))
            if (code in 200..299 && json.optBoolean("success", false)) {
                val reply = json.optSafeString("reply", "").trim()
                if (reply.isNotBlank()) {
                    return@withContext Result.success(reply)
                }
                return@withContext Result.failure(Exception("AI Coach returned an empty explanation. Please try again."))
            }
            return@withContext Result.failure(Exception(json.optSafeString("message", "AI Coach is unavailable right now.")))
        } catch (e: Exception) {
            return@withContext Result.failure(Exception(formatErrorMessage(e, "Asking AI Coach")))
        }
    }

    suspend fun completeLesson(
        courseId: String,
        lessonId: String
    ): Result<Pair<String?, String?>> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(Pair(null, null))

        try {
            val postJson = JSONObject().apply {
                put("user_id", userIdParam)
                put("course_id", courseId)
                put("lesson_id", lessonId)
            }
            val endpoint = ApiConfig.COMPLETE_LESSON_URL
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 75000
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
        val userIdParam = requireAuthenticatedUserId()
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

                    val apiCourseTitle = json.optJSONObject("course")?.optString("title", "")?.takeIf { it.isNotBlank() }
                    val courseTitle = apiCourseTitle ?: when (courseId) {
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

                        val dynamicTitle = json.optString("topic_name", "").ifBlank { courseId }
                        return@withContext Result.success(
                            QuizUiState(
                                courseTitle = dynamicTitle,
                                currentQuestion = firstQ.optInt("question_number", 1),
                                totalQuestions = json.optInt("total_questions", 5),
                                questionText = firstQ.getString("question_text"),
                                questionSubtitle = firstQ.optString("question_subtitle", "Choose the one best answer."),
                                options = optList,
                                selectedOptionId = if (optList.isNotEmpty()) optList[0].id else null,
                                hintText = firstQ.optString("hint_text", "")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        Result.success(QuizUiState())
    }

    suspend fun submitQuiz(courseId: String, score: Int): Result<QuizResultsUiState> = withContext(Dispatchers.IO) {
        val uid = requireAuthenticatedUserId()
        if (uid <= 0) return@withContext Result.success(QuizResultsUiState())
        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("course_id", courseId)
                put("score", score)
            }
            val endpoint = ApiConfig.SUBMIT_QUIZ_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 75000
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
        val userIdParam = requireAuthenticatedUserId()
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
        val uid = requireAuthenticatedUserId()
        if (uid <= 0) return@withContext Result.success(true)
        try {
            val postJson = JSONObject().apply { put("user_id", uid) }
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
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) {
            return@withContext Result.success(
                AchievementsUiState(
                    badgesEarnedCount = 0,
                    certificatesUnlockedCount = 0,
                    badges = emptyList(),
                    nextUpProgress = 0f
                )
            )
        }
        try {
            val endpoint = "${ApiConfig.ACHIEVEMENTS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                applyCommonHeaders(this)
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
                            certificatesUnlockedCount = json.optInt("certificates_unlocked_count", 0),
                            badges = badgeList,
                            certificateTitle = cert.optString("title", "LEARNAI · CERTIFICATE OF COMPLETION"),
                            recipientName = cert.optString("recipient_name", ""),
                            courseName = cert.optString("course_name", "Complete a course to unlock certificate"),
                            certificateMeta = cert.optString("credential_id", "Credential LA-01-0000"),
                            nextUpTitle = nextUp.optString("title", "Next up: First Step"),
                            nextUpSubtitle = nextUp.optString("subtitle", "Start learning to earn your first badge."),
                            nextUpProgress = nextUp.optDouble("progress", 0.0).toFloat()
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(AchievementsUiState(badgesEarnedCount = 0, certificatesUnlockedCount = 0, badges = emptyList(), nextUpProgress = 0f))
    }

    // =========================================================================
    // 9. ANALYTICS APIS
    // =========================================================================

    suspend fun fetchAnalytics(filter: String = "This week"): Result<AnalyticsUiState> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) {
            return@withContext Result.success(AnalyticsUiState(selectedFilter = filter))
        }
        try {
            val encFilter = URLEncoder.encode(filter, "UTF-8")
            val endpoint = "${ApiConfig.ANALYTICS_URL}?user_id=$userIdParam&filter=$encFilter"

            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                applyCommonHeaders(this)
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
                                    heightRatio = b.optDouble("heightRatio", 0.0).toFloat()
                                )
                            )
                        }
                    }
                    if (bars.isEmpty()) {
                        bars.addAll(AnalyticsUiState().chartBars)
                    }

                    val streakDays = a.optInt("streak_days", 0)
                    val quizAcc = a.optInt("average_quiz_accuracy", 0)
                    val quizCount = a.optInt("quiz_count", 0)
                    val activeDays = a.optInt("active_days_count", 0)
                    val diffStr = a.optString("study_time_diff", "No activity recorded yet")
                    val doneHrs = a.optDouble("weekly_goal_done_hours", 0.0)
                    val totalHrs = a.optDouble("weekly_goal_total_hours", 4.0)

                    return@withContext Result.success(
                        AnalyticsUiState(
                            selectedFilter = filter,
                            studyTimeText = a.optString("study_time_week", "0h 0m"),
                            studyTimeSubtext = "Study time\n$diffStr",
                            streakDaysText = "$streakDays ${if (streakDays == 1) "day" else "days"}",
                            streakSubtext = if (streakDays > 0) "Current learning streak\nKeep going daily!" else "Current learning streak\nStart today to begin",
                            chartBars = bars,
                            weeklyGoalText = "Weekly goal · ${doneHrs}h / ${totalHrs}h",
                            weeklyGoalPercent = a.optInt("weekly_goal_percent", 0),
                            coursesCompletedText = "${a.optInt("completed_courses_count", 0)}",
                            accuracyText = "$quizAcc%",
                            accuracySubtext = if (quizCount > 0) "Average quiz accuracy\nAcross $quizCount quiz attempt(s)" else "Average quiz accuracy\nNo quizzes taken yet",
                            insightTitle = if (activeDays > 0) "Steady progress this week." else "Ready when you are.",
                            insightBody = if (activeDays > 0) "$activeDays active day(s) logged. Keep building your learning streak!" else "Complete flashcards, notes, or quizzes to track your personal progress."
                        )
                    )
                }
            }
        } catch (_: Exception) {}

        Result.success(AnalyticsUiState(selectedFilter = filter))
    }

    // =========================================================================
    // 10. STUDY PLANNER APIS
    // =========================================================================

    suspend fun fetchStudyPlanner(): Result<StudyPlannerUiState> = withContext(Dispatchers.IO) {
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(StudyPlannerUiState(sessions = emptyList(), commitmentDoneText = "0h 0m done", commitmentProgress = 0f))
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
        val uid = requireAuthenticatedUserId()
        if (uid <= 0) return@withContext Result.success(false)
        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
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
        val userIdParam = requireAuthenticatedUserId()
        if (userIdParam <= 0) return@withContext Result.success(emptyList())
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

        Result.success(emptyList())
    }

    suspend fun addNote(courseId: String, title: String, content: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val uid = requireAuthenticatedUserId()
        if (uid <= 0) return@withContext Result.success(false)
        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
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
        val uid = userId ?: requireAuthenticatedUserId()
        val userIdParam = if (uid > 0) uid else 0
        try {
            val endpoint = "${ApiConfig.RECOMMENDATIONS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 20000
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
        val uid = userId ?: requireAuthenticatedUserId()
        val userIdParam = if (uid > 0) uid else 0
        try {
            val endpoint = "${ApiConfig.RECOMMENDATIONS_URL}?user_id=$userIdParam"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 20000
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
        val uid = requireAuthenticatedUserId()
        try {
            val postJson = JSONObject().apply {
                put("user_id", uid)
                put("message", message)
            }
            val endpoint = ApiConfig.AI_CHAT_URL
            val token = getAuthToken()
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 75000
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
