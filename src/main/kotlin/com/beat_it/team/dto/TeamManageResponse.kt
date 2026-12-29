package com.beat_it.team.dto

import com.beat_it.team.entity.enum.TeamRole
import com.fasterxml.jackson.annotation.JsonProperty
import java.util.UUID

data class TeamManageResponse(
    val updatedMembers: List<MemberItems>,
)

data class TeamMemberListResponse(
    val myRole: TeamRole,
    val members: List<MemberItems>,
    val totalCount: Int,
    val hasNext: Boolean
)

data class MemberItems(
    val userId: Long,
    val userPublicId: UUID,
    val userName: String,
    val profileImageUrl: String?,
    val teamRole: TeamRole,
    val position: String?,
    @get:JsonProperty("isMe")
    val isMe: Boolean,
)