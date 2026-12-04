package com.kicklite.presentation.settings

import androidx.lifecycle.ViewModel
import com.kicklite.data.remote.KickOAuthManager
import com.kicklite.data.repository.KickAccountRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class KickAuthViewModel @Inject constructor(
    private val account: KickAccountRepository,
    private val oauthManager: KickOAuthManager
) : ViewModel() {
    val signedIn = account.signedIn
    val profile = account.profile
    val status = oauthManager.status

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
