package com.example.homefinance.data.auth

import android.content.Context
import android.content.SharedPreferences
import at.favre.lib.crypto.bcrypt.BCrypt

class AuthManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    private val bcrypt = BCrypt.verifyer()

    fun hashPassword(password: String): String {
        return BCrypt.withDefaults().hashToString(12, password.toCharArray())
    }

    fun verifyPassword(password: String, hash: String): Boolean {
        return bcrypt.verify(password.toCharArray(), hash).verified
    }

    fun saveCurrentUser(userId: Long, username: String) {
        prefs.edit().apply {
            putLong("current_user_id", userId)
            putString("current_username", username)
            putBoolean("is_logged_in", true)
            apply()
        }
    }

    fun getCurrentUserId(): Long {
        return prefs.getLong("current_user_id", -1)
    }

    fun getCurrentUsername(): String {
        return prefs.getString("current_username", "") ?: ""
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean("is_logged_in", false)
    }

    fun logout() {
        prefs.edit().clear().apply()
    }
}