package com.kicklite.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.kicklite.BuildConfig
import com.kicklite.data.local.KickTokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KickOAuthManager @Inject constructor(
    private val client: OkHttpClient,
    private val tokenStore: KickTokenStore
) {
    private val prefsName = "kick_oauth"
    private val tag = "KickOAuth"

    /** Human-readable progress/failure message for the UI (null = nothing to show). */
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    @Volatile
    private var lastHandledCode: String? = null

    fun clearStatus() { _status.value = null }

    private fun fail(message: String, logDetail: String = message) {
        Log.e(tag, logDetail)
        _status.value = message
    }

    /** Turns the Worker's JSON error body into one short sentence for the user. */
    private fun describeGatewayError(code: Int, body: String): String {
        val json = runCatching { JSONObject(body) }.getOrNull()
        val missing = json?.optJSONArray("missing")
        if (code == 503 && missing != null && missing.length() > 0) {
            val names = (0 until missing.length()).joinToString(", ") { missing.optString(it) }
            return "The sign-in service is missing settings: $names. Fix them in Cloudflare, then try again."
        }
        val message = json?.optString("error").orEmpty()
        return if (message.isNotBlank()) "Sign-in service error (HTTP $code): $message"
        else "Sign-in service error (HTTP $code)."
    }

    fun startLogin(context: Context): Boolean {
        val gateway = BuildConfig.KICK_OAUTH_GATEWAY_URL.trim().trimEnd('/')
        if (gateway.isBlank()) {
            fail("This build has no sign-in service address (KICK_OAUTH_GATEWAY_URL is empty).")
            return false
        }

        _status.value = "Contacting the sign-in service…"
        val verifier = randomUrlString(48)
        val challenge = base64Url(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        )
        val state = randomUrlString(32)
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putString("verifier", verifier)
            .putString("state", state)
            .apply()

        val body = JSONObject().put("state", state).put("code_verifier", verifier)
            .toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("$gateway/oauth/pkce").post(body).build()

        Thread {
            try {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val text = response.body?.string().orEmpty()
                        fail(describeGatewayError(response.code, text), "Could not register PKCE verifier: HTTP ${response.code}: ${text.take(200)}")
                        return@use
                    }
                    _status.value = "Opening Kick in your browser…"
                    val authorize = Uri.parse("$gateway/oauth/start").buildUpon()
                        .appendQueryParameter("state", state)
                        .appendQueryParameter("code_challenge", challenge)
                        .build()
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, authorize).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            } catch (e: Exception) {
                fail("Could not reach the sign-in service. Check your internet connection.", "Could not start OAuth login: ${e.javaClass.simpleName}")
            }
        }.start()
        return true
    }

    fun handleCallback(context: Context, uri: Uri): Boolean {
        if (uri.scheme != "kicklite" || uri.host != "oauth" || uri.path != "/callback") return false
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val state = uri.getQueryParameter("state")
        val providerError = uri.getQueryParameter("error")
        if (providerError != null) {
            val description = uri.getQueryParameter("error_description").orEmpty()
            fail(
                if (providerError == "access_denied") "Sign-in was cancelled."
                else "Kick could not sign you in ($providerError${if (description.isNotBlank()) ": $description" else ""}).",
                "Kick authorization was declined/failed: $providerError; $description"
            )
            if (state != null && prefs.getString("state", null) == state) prefs.edit().clear().apply()
            return true
        }

        val code = uri.getQueryParameter("code") ?: run {
            fail("The sign-in response had no code. Please try again.")
            return false
        }
        // The same link can reach us twice (onCreate + onNewIntent); handle each code once.
        if (code == lastHandledCode) return true
        if (state.isNullOrBlank() || prefs.getString("state", null) != state) {
            fail("Sign-in was rejected because it did not match this device's request. Please start again.", "OAuth callback rejected: missing or mismatched state")
            return false
        }
        lastHandledCode = code
        _status.value = "Finishing sign-in…"

        val gateway = BuildConfig.KICK_OAUTH_GATEWAY_URL.trim().trimEnd('/')
        if (gateway.isBlank()) {
            fail("This build has no sign-in service address (KICK_OAUTH_GATEWAY_URL is empty).")
            return false
        }

        val body = JSONObject().put("code", code).put("state", state)
            .toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("$gateway/oauth/exchange").post(body).build()

        Thread {
            try {
                client.newCall(request).execute().use { response ->
                    val responseText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        fail(describeGatewayError(response.code, responseText), "OAuth code exchange failed: HTTP ${response.code}: ${responseText.take(300)}")
                        return@use
                    }

                    val json = JSONObject(responseText)
                    val accessToken = json.optString("access_token")
                    if (accessToken.isBlank()) {
                        fail("Kick did not return an access token. Please try again.")
                        return@use
                    }

                    tokenStore.saveTokens(
                        accessToken = accessToken,
                        refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                        expiresInSeconds = json.optLong("expires_in", 0L)
                    )
                    prefs.edit().clear().apply()
                    Log.i(tag, "Kick login completed; access token saved")
                    _status.value = "Signed in with Kick."
                }
            } catch (e: Exception) {
                fail("Could not finish sign-in. Check your internet connection and try again.", "OAuth code exchange failed unexpectedly: ${e.javaClass.simpleName}")
            }
        }.start()
        return true
    }

    enum class RefreshResult { OK, SESSION_ENDED, FAILED }

    /**
     * Trades the stored refresh token for a new access token through the gateway.
     * Blocking: call it from a background thread. SESSION_ENDED means the user must sign in again.
     */
    @Synchronized
    fun refreshAccessTokenBlocking(): RefreshResult {
        val gateway = BuildConfig.KICK_OAUTH_GATEWAY_URL.trim().trimEnd('/')
        val refreshToken = tokenStore.getRefreshToken()
        if (gateway.isBlank() || refreshToken.isNullOrBlank()) return RefreshResult.FAILED

        val body = JSONObject().put("refresh_token", refreshToken)
            .toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("$gateway/oauth/refresh").post(body).build()
        return try {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                when {
                    response.code == 401 -> RefreshResult.SESSION_ENDED
                    !response.isSuccessful -> {
                        Log.e(tag, "Token refresh failed: HTTP ${response.code}")
                        RefreshResult.FAILED
                    }
                    else -> {
                        val json = JSONObject(text)
                        val access = json.optString("access_token")
                        if (access.isBlank()) {
                            RefreshResult.FAILED
                        } else {
                            tokenStore.saveTokens(
                                accessToken = access,
                                refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                                expiresInSeconds = json.optLong("expires_in", 0L)
                            )
                            RefreshResult.OK
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Token refresh failed: ${e.javaClass.simpleName}")
            RefreshResult.FAILED
        }
    }

    private fun randomUrlString(bytes: Int): String {
        val data = ByteArray(bytes)
        SecureRandom().nextBytes(data)
        return base64Url(data)
    }

    private fun base64Url(data: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(data)
}
