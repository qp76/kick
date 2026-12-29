package com.kicklite.data.dto

import com.google.gson.annotations.SerializedName
import com.kicklite.domain.model.ChatIdentity

data class ChatIdentityDto(
    @SerializedName("color")
    val color: String,
    @SerializedName("badges")
    val badges: List<ChatBadgeDto> = emptyList(),
    @SerializedName("badges_v2")
    val badgesV2: List<ChatBadgeDto> = emptyList()
) {
    fun toDomainModel(): ChatIdentity {
        return ChatIdentity(
            color = color,
            badges = badges.map { it.toDomainModel() } +
                badgesV2.filter { it.selected != false }.map { it.toDomainModel() }
        )
    }
}
