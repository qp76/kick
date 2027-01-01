package com.kicklite.domain.usecase

import com.kicklite.data.local.FollowPreferences
import javax.inject.Inject

class ToggleFollowChannelUseCase @Inject constructor(
    private val followPreferences: FollowPreferences
) {
    suspend operator fun invoke(channelId: String, isCurrentlyFollowed: Boolean, username: String = "") {
        com.kicklite.util.debugLog("DEBUG: ToggleFollow - channelId: $channelId, isFollowed: $isCurrentlyFollowed, username: '$username'")
        
        if (isCurrentlyFollowed) {
            com.kicklite.util.debugLog("DEBUG: Unfollowing channel $channelId")
            followPreferences.unfollowChannel(channelId)
        } else {
            if (username.isNotEmpty()) {
                com.kicklite.util.debugLog("DEBUG: Following channel $channelId with username '$username'")
                followPreferences.followChannel(channelId, username)
            } else {
                com.kicklite.util.debugLog("DEBUG: Following channel $channelId without username (fallback)")
                followPreferences.followChannel(channelId)
            }
        }
    }
}
