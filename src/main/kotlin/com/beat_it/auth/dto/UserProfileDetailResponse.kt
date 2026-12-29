package com.beat_it.auth.dto

import com.beat_it.team.entity.enum.TeamRole
import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class UserProfileDetailResponse(
    val userId: Long,
    val userPublicId: UUID,
    val name: String,
    val profileImageUrl: String,
    val position: String?,
    val teamRole: TeamRole,
    @get:JsonProperty("isMe")
    val isMe: Boolean,
    @get:JsonProperty("isBlocked")
    val isBlocked: Boolean
)
