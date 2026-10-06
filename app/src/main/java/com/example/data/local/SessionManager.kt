package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "tiger_sports_user_session"
        private const val KEY_LOGGED_IN_PHONE = "logged_in_user_phone"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
    }

    fun getLoggedInPhone(): String? {
        val phone = prefs.getString(KEY_LOGGED_IN_PHONE, null)
        return if (phone.isNullOrBlank()) null else phone
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && !getLoggedInPhone().isNullOrBlank()
    }

    fun saveSession(phone: String) {
        prefs.edit()
            .putString(KEY_LOGGED_IN_PHONE, phone.trim())
            .putBoolean(KEY_IS_LOGGED_IN, true)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_LOGGED_IN_PHONE)
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .apply()
    }
}
