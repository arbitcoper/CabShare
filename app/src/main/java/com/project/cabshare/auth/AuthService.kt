package com.project.cabshare.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

val Context.dataStore by preferencesDataStore(name = "auth_prefs")

/**
 * V2 Authentication service backed by Firebase Authentication (replaces legacy MSAL).
 * Dev 1 will wire Google Credential Manager (using BuildConfig.GOOGLE_WEB_CLIENT_ID)
 * and Email/Password flows into this service and AuthRepository.
 */
class AuthService(private val context: Context) {

    private val tag = "AuthService"
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private object PreferencesKeys {
        val USER_UID = stringPreferencesKey("user_uid")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_DISPLAY_NAME = stringPreferencesKey("user_display_name")
    }

    suspend fun init(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                firebaseAuth.currentUser != null
            } catch (e: Exception) {
                Log.e(tag, "Error initializing Firebase Auth: ${e.message}", e)
                false
            }
        }
    }

    suspend fun signIn(activity: Activity): Result<UserInfo> {
        // Placeholder bridge for legacy LoginScreen until Dev 1 wires Credential Manager Google Sign-In
        return Result.failure(
            UnsupportedOperationException(
                "V2 Google Sign-In pending Dev 1 Credential Manager integration."
            )
        )
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserInfo> {
        return withContext(Dispatchers.IO) {
            try {
                val authResult = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = authResult.user
                    ?: return@withContext Result.failure(IllegalStateException("Missing Firebase user"))
                val info = UserInfo(
                    email = user.email ?: email.trim(),
                    displayName = user.displayName ?: email.substringBefore("@"),
                    rollNumber = ""
                )
                saveUserInfo(user.uid, info)
                Result.success(info)
            } catch (e: Exception) {
                Log.e(tag, "Email sign-in error: ${e.message}", e)
                Result.failure(e)
            }
        }
    }

    suspend fun signOut() {
        withContext(Dispatchers.IO) {
            try {
                firebaseAuth.signOut()
                context.dataStore.edit { it.clear() }
            } catch (e: Exception) {
                Log.e(tag, "Error signing out: ${e.message}", e)
            }
        }
    }

    fun getUserInfo(): Flow<UserInfo?> {
        return context.dataStore.data.map { preferences ->
            val email = preferences[PreferencesKeys.USER_EMAIL]
            val displayName = preferences[PreferencesKeys.USER_DISPLAY_NAME]
            if (email != null && displayName != null) {
                UserInfo(email = email, displayName = displayName, rollNumber = "")
            } else {
                firebaseAuth.currentUser?.let { user ->
                    UserInfo(
                        email = user.email.orEmpty(),
                        displayName = user.displayName ?: user.email?.substringBefore("@").orEmpty(),
                        rollNumber = ""
                    )
                }
            }
        }
    }

    private suspend fun saveUserInfo(uid: String, userInfo: UserInfo) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.USER_UID] = uid
            preferences[PreferencesKeys.USER_EMAIL] = userInfo.email
            preferences[PreferencesKeys.USER_DISPLAY_NAME] = userInfo.displayName
        }
    }

    suspend fun isAuthenticated(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                firebaseAuth.currentUser != null
            } catch (e: Exception) {
                Log.e(tag, "Error checking authentication state: ${e.message}", e)
                false
            }
        }
    }
}
