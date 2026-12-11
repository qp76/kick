package com.kicklite.presentation.settings

import androidx.lifecycle.ViewModel
import com.kicklite.data.remote.KickOAuthManager
import com.kicklite.data.repository.KickAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class KickAuthViewModel @Inject constructor(
    private val account: KickAccountRepository,
    private val oauthManager: KickOAuthManager,
    private val enhancer: com.kicklite.data.remote.EnhancerEmotes,
    private val channelDetails: com.kicklite.domain.usecase.GetChannelDetailsUseCase
) : ViewModel() {
    val signedIn = account.signedIn
    val profile = account.profile
    val status = oauthManager.status

    suspend fun badges(username: String) = enhancer.userBadges(username)

    /** Banner of the signed-in user's channel from the public channel page (the API often omits it). */
    suspend fun bannerFor(slug: String): String? = try {
        val r = channelDetails(slug).first {
            it is com.kicklite.domain.common.Resource.Success || it is com.kicklite.domain.common.Resource.Error
        }
        val d = r.data
        d?.bannerImage?.src?.takeIf { it.isNotBlank() } ?: d?.offlineBannerImage?.src?.takeIf { it.isNotBlank() }
    } catch (_: Exception) { null }

    fun clearStatus() = oauthManager.clearStatus()

    fun startLogin(context: android.content.Context): Boolean = oauthManager.startLogin(context)

    fun handleCallback(context: android.content.Context, uri: android.net.Uri): Boolean =
        oauthManager.handleCallback(context, uri)

    fun refreshProfile() = account.refreshProfile()

    fun signOut() {
        account.signOut()
        oauthManager.clearStatus()
    }
}
