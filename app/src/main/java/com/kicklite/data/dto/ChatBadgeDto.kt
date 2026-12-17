package com.kicklite.data.dto

import com.google.gson.annotations.SerializedName
import com.kicklite.domain.model.ChatBadge

data class ChatBadgeDto(
    @SerializedName(value = "type", alternate = ["badge_type"])
    val type: String = "",
    @SerializedName(value = "text", alternate = ["name"])
    val text: String = "",
    @SerializedName("count")
    val count: Int? = null,
    @SerializedName("image_url")
    val imageUrl: String? = null,
    @SerializedName("selected")
    val selected: Boolean? = null,
    @SerializedName("metadata")
    val metadata: ChatBadgeMetadataDto? = null
) {
    fun toDomainModel(): ChatBadge {
        val level = metadata?.level?.takeIf { it > 0 }
        return ChatBadge(
            type = type,
            text = text,
            count = level ?: count,
            imageUrl = imageUrl,
            level = level
        )
    }
}

data class ChatBadgeMetadataDto(
    @SerializedName("level")
    val level: Int? = null
)
