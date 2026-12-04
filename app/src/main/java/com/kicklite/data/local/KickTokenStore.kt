package com.kicklite.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KickTokenStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("kick_auth", Context.MODE_PRIVATE)
    private val _accessToken = MutableStateFlow(prefs.getString(KEY_ACCESS_TOKEN, null))
    val accessToken = _accessToken.asStateFlow()

    fun getAccessToken(): String? = _accessToken.value

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    /** Epoch millis when the access token stops working, or 0 when unknown. */
    fun expiresAtMillis(): Long = prefs.getLong(KEY_EXPIRES_AT, 0L)

    /** Saves a token typed in by hand (no refresh token, unknown expiry). */
    fun saveAccessToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, clean)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .apply()
        _accessToken.value = clean
    }

    /** Saves the result of a sign-in or a refresh. A missing refresh token keeps the old one. */
    fun saveTokens(accessToken: String, refreshToken: String?, expiresInSeconds: Long) {
        val clean = accessToken.trim()
        if (clean.isEmpty()) return
        val editor = prefs.edit().putString(KEY_ACCESS_TOKEN, clean)
        if (!refreshToken.isNullOrBlank()) editor.putString(KEY_REFRESH_TOKEN, refreshToken.trim())
        if (expiresInSeconds > 0) {
            editor.putLong(KEY_EXPIRES_AT, System.currentTimeMillis() + expiresInSeconds * 1000L)
        } else {
            editor.remove(KEY_EXPIRES_AT)
        }
        editor.apply()
        _accessToken.value = clean
    }

    fun clear() {
        prefs.edit().clear().apply()
        _accessToken.value = null
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_AT = "expires_at"
    }
}
