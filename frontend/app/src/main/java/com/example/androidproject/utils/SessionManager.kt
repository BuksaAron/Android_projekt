package com.example.androidproject.utils

import android.content.Context

/**
 * A bejelentkezett felhasználó adatainak (tokenek, id, e-mail, név) tartós tárolása SharedPreferences-ben.
 * Singleton: a getInstance() mindig ugyanazt a példányt adja.
 */
class SessionManager private constructor(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // Bejelentkezés vagy regisztráció után menti a munkamenetet.
    fun saveSession(
        accessToken: String?,
        refreshToken: String?,
        userId: Long?,
        email: String?,
        username: String?
    ) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putLong(KEY_USER_ID, userId ?: NO_USER)
            putString(KEY_EMAIL, email)
            putString(KEY_USERNAME, username)
        }.apply()
    }

    // Kijelentkezéskor mindent töröl.
    fun clearSession() {
        prefs.edit().clear().apply()
    }

    // Profilszerkesztés után frissíti a mentett felhasználónevet.
    fun updateUsername(username: String?) {
        prefs.edit().putString(KEY_USERNAME, username).apply()
    }

    // A token megújítása után cseréli az access és refresh tokent.
    fun updateTokens(accessToken: String, refreshToken: String) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
        }.apply()
    }
    // Tárolt adatok olvasása (a getter minden híváskor a SharedPreferences-ből olvas).
    val accessToken: String? get() = prefs.getString(KEY_ACCESS_TOKEN, null)
    val refreshToken: String? get() = prefs.getString(KEY_REFRESH_TOKEN, null)
    val userId: Long get() = prefs.getLong(KEY_USER_ID, NO_USER)
    val email: String? get() = prefs.getString(KEY_EMAIL, null)
    val username: String? get() = prefs.getString(KEY_USERNAME, null)
    // Be van-e jelentkezve a felhasználó: akkor igaz, ha van access token.
    val isLoggedIn: Boolean get() = !accessToken.isNullOrEmpty()

    // Kulcsnevek és a singleton példány; a synchronized miatt szálbiztos.
    companion object {
        private const val PREF_NAME = "login_session"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_USERNAME = "username"
        private const val NO_USER = -1L

        @Volatile
        private var instance: SessionManager? = null

        fun getInstance(context: Context): SessionManager =
            instance ?: synchronized(this) {
                instance ?: SessionManager(context).also { instance = it }
            }
    }
}