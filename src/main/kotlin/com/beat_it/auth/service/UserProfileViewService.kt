package com.beat_it.auth.service

import com.beat_it.auth.dto.UserProfileDetailResponse
import com.beat_it.auth.entity.enum.AccountStatus
import com.beat_it.auth.repository.UserRepository
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.moderation.block.service.BlockService
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class UserProfileViewService(
    private val userRepository: UserRepository,
    private val userService: UserService,
    private val teamMembershipRepository: TeamMembershipRepository,
    private val blockService: BlockService
) {

    @Transactional(readOnly = true)
    fun getProfile(viewerId: Long, targetPublicId: UUID): UserProfileDetailResponse {
        val target = userRepository.findByPublicId(targetPublicId)
            ?.takeIf { it.accountStatus == AccountStatus.ACTIVE }
            ?: throw BusinessException(ErrorCode.USER_NOT_FOUND)
        val targetId = target.userId!!

        val teamId = userService.getCurrentTeamId(viewerId)
        teamMembershipRepository.findByTeamTeamIdAndUserId(teamId, viewerId)
            ?: throw BusinessException(ErrorCode.NOT_TEAM_MEMBER)
        val targetMembership = teamMembershipRepository.findByTeamTeamIdAndUserId(teamId, targetId)
            ?: throw BusinessException(ErrorCode.USER_NOT_FOUND)

        val profile = userService.getUserProfileResponse(targetId)
            ?: throw BusinessException(ErrorCode.USER_NOT_FOUND)

        return UserProfileDetailResponse(
            userId = targetId,
            userPublicId = target.publicId,
            name = profile.name,
            profileImageUrl = profile.profileImageUrl,
            position = targetMembership.position,
            teamRole = targetMembership.teamRole,
            isMe = viewerId == targetId,
            isBlocked = viewerId != targetId && blockService.isBlocked(viewerId, targetId)
        )
    }
}
