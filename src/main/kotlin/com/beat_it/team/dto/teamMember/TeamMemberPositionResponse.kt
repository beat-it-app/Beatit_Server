package com.beat_it.team.dto.teamMember

import java.util.UUID

data class TeamMemberPositionResponse(
    val members: List<MemberPositionItem>,
)

data class MemberPositionItem(
    val userId: Long,
    val userName: String,
    val profileImageUrl: String?,
    val position: String?,
    val userPublicId: UUID? = null,
)
