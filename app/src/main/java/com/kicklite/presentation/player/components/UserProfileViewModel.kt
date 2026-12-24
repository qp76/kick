package com.kicklite.presentation.player.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kicklite.data.remote.KickChannelApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfile(
    val username: String,
    val avatarUrl: String? = null,
    val followingSince: String? = null,
    val subscribedMonths: Int? = null,
    val isModerator: Boolean = false,
    val isOwner: Boolean = false,
    val isStaff: Boolean = false,
    val loading: Boolean = true
)

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    private val api: KickChannelApi
) : ViewModel() {
    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    fun load(channelSlug: String, username: String) {
        _profile.value = UserProfile(username)
        viewModelScope.launch {
            var avatar: String? = null
            var since: String? = null
            var subs: Int? = null
            var mod = false; var owner = false; var staff = false
            runCatching {
                val root = api.getChannelUser(channelSlug, username).body()
                val j = root?.getAsJsonObject("data") ?: root
                if (j != null) {
                    fun str(k: String) = j.get(k)?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }
                    avatar = str("profile_pic") ?: str("profile_picture")
                    since = str("following_since")
                    subs = j.get("subscribed_for")?.takeIf { !it.isJsonNull }?.asInt
                    mod = j.get("is_moderator")?.takeIf { !it.isJsonNull }?.asBoolean == true
                    owner = j.get("is_channel_owner")?.takeIf { !it.isJsonNull }?.asBoolean == true
                    staff = j.get("is_staff")?.takeIf { !it.isJsonNull }?.asBoolean == true
                }
            }
            if (avatar == null) {
                runCatching {
                    val d = api.getChannelDetails(username.lowercase().replace('_', '-'))
                    avatar = d.body()?.user?.profilePic
                }
            }
            _profile.value = UserProfile(username, avatar, since, subs, mod, owner, staff, loading = false)
        }
    }

    fun clear() { _profile.value = null }
}
