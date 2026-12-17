package com.beat_it.moderation.block.dto

import java.time.OffsetDateTime

data class BlockedUserResponse(
    val userId: Long,
    val name: String,
    val profileImageUrl: String,
    val blockedAt: OffsetDateTime
)
