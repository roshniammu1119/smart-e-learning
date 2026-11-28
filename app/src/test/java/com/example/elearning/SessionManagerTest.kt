package com.example.elearning

import android.content.SharedPreferences
import com.example.elearning.data.auth.SessionManager
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

class SessionManagerTest {

    private lateinit var mockPrefs: SharedPreferences
    private val memoryStorage = mutableMapOf<String, Any>()

    @Before
    fun setup() {
        memoryStorage.clear()
        mockPrefs = createInMemorySharedPreferences(memoryStorage)
    }

    @Test
    fun testSaveSessionAndRestore() {
        val sessionManager = SessionManager(customPrefs = mockPrefs)

        assertFalse("Initially should not have active session", sessionManager.hasActiveSession())

        sessionManager.saveSession(
            userId = 42,
            token = "secret_auth_token_xyz_987",
            email = "userA@learnai.com",
            name = "User Alpha"
        )

        assertTrue("Should have active session after saving", sessionManager.hasActiveSession())
        assertTrue("isLoggedIn should be true", sessionManager.isLoggedIn())
        assertEquals(42, sessionManager.getUserId())
        assertEquals("usera@learnai.com", sessionManager.getUserEmail())
        assertEquals("User Alpha", sessionManager.getUserName())
        assertEquals("secret_auth_token_xyz_987", sessionManager.getToken())
    }

    @Test
    fun testPersistenceSimulationAcrossAppRestarts() {
        // Step 1: User signs in during first app run
        val firstRunSessionManager = SessionManager(customPrefs = mockPrefs)
        firstRunSessionManager.saveSession(
            userId = 105,
            token = "session_token_persist_123",
            email = "student@learnai.com",
            name = "Jordan Lee"
        )

        // Step 2: App is terminated and reopened (New SessionManager instance reading same persistent storage)
        val secondRunSessionManager = SessionManager(customPrefs = mockPrefs)

        assertTrue("Session must survive app termination", secondRunSessionManager.hasActiveSession())
        assertEquals(105, secondRunSessionManager.getUserId())
        assertEquals("student@learnai.com", secondRunSessionManager.getUserEmail())
        assertEquals("Jordan Lee", secondRunSessionManager.getUserName())
        assertEquals("session_token_persist_123", secondRunSessionManager.getToken())
    }

    @Test
    fun testTokenEncryptionSecurity() {
        val sessionManager = SessionManager(customPrefs = mockPrefs)
        val sensitiveToken = "my_super_secret_jwt_bearer_token"

        sessionManager.saveSession(
            userId = 77,
            token = sensitiveToken,
            email = "secure@learnai.com",
            name = "Secure User"
        )

        // Verify token in raw storage is NOT stored in plain text
        val rawStoredValue = memoryStorage[SessionManager.KEY_ENCRYPTED_TOKEN] as? String
        assertNotNull("Raw stored token must exist", rawStoredValue)
        assertNotEquals("Plaintext token must not be written to disk", sensitiveToken, rawStoredValue)

        // Verify decryption round-trip restores exact original plaintext token
        assertEquals(sensitiveToken, sessionManager.getToken())
    }

    @Test
    fun testMultiUserIsolationAndLogout() {
        val sessionManager = SessionManager(customPrefs = mockPrefs)

        // 1. User A signs in
        sessionManager.saveSession(1, "token_user_a", "usera@learnai.com", "User A")
        assertEquals(1, sessionManager.getUserId())
        assertEquals("usera@learnai.com", sessionManager.getUserEmail())
        assertEquals("token_user_a", sessionManager.getToken())

        // 2. User A explicitly logs out
        sessionManager.clearSession()
        assertFalse("Session must be inactive after logout", sessionManager.hasActiveSession())
        assertFalse(sessionManager.isLoggedIn())
        assertEquals(-1, sessionManager.getUserId())
        assertNull(sessionManager.getToken())

        // 3. User B signs in
        sessionManager.saveSession(2, "token_user_b", "userb@learnai.com", "User B")
        assertTrue("User B session must be active", sessionManager.hasActiveSession())
        assertEquals(2, sessionManager.getUserId())
        assertEquals("userb@learnai.com", sessionManager.getUserEmail())
        assertEquals("User B", sessionManager.getUserName())
        assertEquals("token_user_b", sessionManager.getToken())

        // Verify User A data is not mixed with User B
        assertNotEquals(1, sessionManager.getUserId())
        assertNotEquals("token_user_a", sessionManager.getToken())
    }

    @Test
    fun testGuestModeHandling() {
        val sessionManager = SessionManager(customPrefs = mockPrefs)

        sessionManager.setGuestMode(true)
        assertTrue(sessionManager.isGuestMode())
        assertTrue(sessionManager.isLoggedIn())
        assertFalse("Guest mode must NOT count as permanent active authenticated session", sessionManager.hasActiveSession())
        assertEquals(-1, sessionManager.getUserId())

        // Upgrading to authenticated user cancels guest mode
        sessionManager.saveSession(55, "auth_token_55", "registered@learnai.com", "Registered")
        assertFalse(sessionManager.isGuestMode())
        assertTrue(sessionManager.hasActiveSession())
        assertEquals(55, sessionManager.getUserId())
    }

    // Helper: Creates an in-memory SharedPreferences backed by a mutable Map
    private fun createInMemorySharedPreferences(map: MutableMap<String, Any>): SharedPreferences {
        return Proxy.newProxyInstance(
            SharedPreferences::class.java.classLoader,
            arrayOf(SharedPreferences::class.java)
        ) { _, method: Method, args: Array<out Any>? ->
            when (method.name) {
                "getString" -> {
                    val key = args?.get(0) as String
                    val def = args?.get(1) as? String
                    map[key] as? String ?: def
                }
                "getInt" -> {
                    val key = args?.get(0) as String
                    val def = args?.get(1) as Int
                    (map[key] as? Number)?.toInt() ?: def
                }
                "getLong" -> {
                    val key = args?.get(0) as String
                    val def = args?.get(1) as Long
                    (map[key] as? Number)?.toLong() ?: def
                }
                "getBoolean" -> {
                    val key = args?.get(0) as String
                    val def = args?.get(1) as Boolean
                    map[key] as? Boolean ?: def
                }
                "contains" -> {
                    val key = args?.get(0) as String
                    map.containsKey(key)
                }
                "edit" -> createInMemoryEditor(map)
                else -> null
            }
        } as SharedPreferences
    }

    private fun createInMemoryEditor(map: MutableMap<String, Any>): SharedPreferences.Editor {
        val pendingChanges = mutableMapOf<String, Any?>()
        val removeKeys = mutableSetOf<String>()
        var clearAll = false

        return Proxy.newProxyInstance(
            SharedPreferences.Editor::class.java.classLoader,
            arrayOf(SharedPreferences.Editor::class.java)
        ) { proxy, method: Method, args: Array<out Any>? ->
            when (method.name) {
                "putString" -> {
                    val key = args?.get(0) as String
                    val value = args?.get(1)
                    if (value == null) removeKeys.add(key) else pendingChanges[key] = value
                    proxy
                }
                "putInt" -> {
                    pendingChanges[args?.get(0) as String] = args?.get(1) as Int
                    proxy
                }
                "putLong" -> {
                    pendingChanges[args?.get(0) as String] = args?.get(1) as Long
                    proxy
                }
                "putBoolean" -> {
                    pendingChanges[args?.get(0) as String] = args?.get(1) as Boolean
                    proxy
                }
                "remove" -> {
                    val key = args?.get(0) as String
                    removeKeys.add(key)
                    pendingChanges.remove(key)
                    proxy
                }
                "clear" -> {
                    clearAll = true
                    pendingChanges.clear()
                    proxy
                }
                "commit", "apply" -> {
                    if (clearAll) map.clear()
                    removeKeys.forEach { map.remove(it) }
                    map.putAll(pendingChanges.filterValues { it != null }.mapValues { it.value!! })
                    true
                }
                else -> proxy
            }
        } as SharedPreferences.Editor
    }
}
