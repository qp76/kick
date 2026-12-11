package com.kicklite.domain.model

data class StreamCategory(
    val id: Long,
    val name: String,
    val slug: String,
    val thumbnail: String? = null
)
