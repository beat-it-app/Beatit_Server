package com.beat_it.chat.dto

import java.util.UUID

data class ChatMessageReadUserResponse(
    val userId: Long,
    val name: String,
    val profileImageUrl: String?,
    val userPublicId: UUID? = null
)