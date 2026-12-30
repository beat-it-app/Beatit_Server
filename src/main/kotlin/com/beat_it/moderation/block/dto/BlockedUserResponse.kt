package com.beat_it.moderation.block.dto

import java.time.OffsetDateTime
import java.util.UUID

data class BlockedUserResponse(
    val userPublicId: UUID,
    val name: String,
    val profileImageUrl: String,
    val blockedAt: OffsetDateTime
)
