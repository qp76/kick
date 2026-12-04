package com.kicklite.data.repository

import com.google.gson.JsonObject
import com.kicklite.data.local.KickTokenStore
import com.kicklite.data.remote.KickOAuthManager
import com.kicklite.data.remote.KickPublicApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** The signed-in Kick account as shown in the app. */
data class KickProfile(
    val id: Long,
    val name: String,
    val avatarUrl: String?,
    val slug: String?,
    val bannerUrl: String?
)

/**
 * Keeps the signed-in state and the account profile in one place for every screen.
 * Sign-in state is simply "a token is stored"; an expired token is renewed with the
 * refresh token, and only a refused refresh signs the user out.
 */
@Singleton
class KickAccountRepository @Inject constructor(
    private val tokenStore: KickTokenStore,
    private val api: KickPublicApi,
    private val oauth: KickOAuthManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _profile = MutableStateFlow<KickProfile?>(null)
    val profile: StateFlow<KickProfile?> = _profile.asStateFlow()

    val signedIn: StateFlow<Boolean> = tokenStore.accessToken
        .map { !it.isNullOrBlank() }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, !tokenStore.getAccessToken().isNullOrBlank())

    init {
        scope.launch {
            signedIn.collect { isSignedIn ->
                if (isSignedIn) loadProfile() else _profile.value = null
            }
        }
    }

    fun refreshProfile() {
        scope.launch { if (signedIn.value) loadProfile() }
    }

    fun signOut() {
        tokenStore.clear()
    }

    private suspend fun freshToken(): String? {
        val expiresAt = tokenStore.expiresAtMillis()
        val nearExpiry = expiresAt > 0 && expiresAt - System.currentTimeMillis() < 120_000L
        if (nearExpiry && tokenStore.getRefreshToken() != null) {
            if (oauth.refreshAccessTokenBlocking() == KickOAuthManager.RefreshResult.SESSION_ENDED) {
                tokenStore.clear()
                return null
            }
        }
        return tokenStore.getAccessToken()
    }

    private suspend fun loadProfile() {
        try {
            var token = freshToken() ?: return
            var response = api.getCurrentUser("Bearer $token")
            if (response.code() == 401) {
                when (oauth.refreshAccessTokenBlocking()) {
                    KickOAuthManager.RefreshResult.OK -> {
                        token = tokenStore.getAccessToken() ?: return
                        response = api.getCurrentUser("Bearer $token")
                    }
                    KickOAuthManager.RefreshResult.SESSION_ENDED -> {
                        tokenStore.clear()
                        return
                    }
                    KickOAuthManager.RefreshResult.FAILED -> return
                }
            }
            if (!response.isSuccessful) return

            val user = response.body()?.firstData() ?: return
            val channel = runCatching { api.getMyChannel("Bearer $token") }
                .getOrNull()?.takeIf { it.isSuccessful }?.body()?.firstData()

            _profile.value = KickProfile(
                id = user.long("user_id") ?: 0L,
                name = user.string("name") ?: "Kick account",
                avatarUrl = user.string("profile_picture"),
                slug = channel?.string("slug"),
                bannerUrl = channel?.string("banner_picture")
            )
        } catch (_: Exception) {
            // Keep whatever profile we already have; the next refresh can try again.
        }
    }

    private fun JsonObject.firstData(): JsonObject? {
        val data = get("data") ?: return null
        if (data.isJsonArray) return data.asJsonArray.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
        return if (data.isJsonObject) data.asJsonObject else null
    }

    private fun JsonObject.string(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }

    private fun JsonObject.long(key: String): Long? =
        get(key)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asLong }.getOrNull() }
}
