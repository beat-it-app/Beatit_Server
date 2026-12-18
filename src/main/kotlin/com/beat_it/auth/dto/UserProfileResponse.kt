package com.beat_it.auth.dto

import java.util.UUID

data class UserProfileResponse(
    val userId: Long,
    val name: String,
    val profileImageUrl: String,
    val userPublicId: UUID,
)
