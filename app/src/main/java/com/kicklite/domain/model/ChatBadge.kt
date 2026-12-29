package com.kicklite.domain.model

data class ChatBadge(
    val type: String,
    val text: String,
    val count: Int? = null,
    val imageUrl: String? = null,
    val level: Int? = null
)
