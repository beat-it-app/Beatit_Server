package com.beat_it.moderation.block.service

import com.beat_it.auth.entity.enum.AccountStatus
import com.beat_it.auth.repository.UserRepository
import com.beat_it.auth.service.UserService
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.moderation.block.dto.BlockedUserResponse
import com.beat_it.moderation.block.entity.Blocks
import com.beat_it.moderation.block.event.UserBlockedEvent
import com.beat_it.moderation.block.repository.BlockRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.context.ApplicationEventPublisher
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class BlockService(
    private val blockRepository: BlockRepository,
    private val userRepository: UserRepository,
    private val teamMembershipRepository: TeamMembershipRepository,
    private val userService: UserService,
    private val applicationEventPublisher: ApplicationEventPublisher
) {

    @Transactional
    fun block(blockerId: Long, blockedUserPublicId: UUID) {
        val target = userRepository.findByPublicId(blockedUserPublicId)
        if (target == null || target.accountStatus != AccountStatus.ACTIVE) {
            throw BusinessException(ErrorCode.BLOCK_TARGET_NOT_FOUND)
        }
        val blockedUserId = target.userId!!

        if (blockerId == blockedUserId) {
            throw BusinessException(ErrorCode.CANNOT_BLOCK_SELF)
        }
        if (!sharesTeam(blockerId, blockedUserId)) {
            throw BusinessException(ErrorCode.BLOCK_FORBIDDEN)
        }
        if (blockRepository.existsByBlockerIdAndBlockedUserId(blockerId, blockedUserId)) {
            throw BusinessException(ErrorCode.ALREADY_BLOCKED)
        }

        val block = try {
            blockRepository.saveAndFlush(Blocks(blockerId = blockerId, blockedUserId = blockedUserId))
        } catch (e: DataIntegrityViolationException) {
            throw BusinessException(ErrorCode.ALREADY_BLOCKED)
        }

        applicationEventPublisher.publishEvent(
            UserBlockedEvent(
                blockId = block.blockId!!,
                blockerId = blockerId,
                blockedUserId = blockedUserId,
                createdAt = block.createdAt
            )
        )
    }

    @Transactional
    fun unblock(blockerId: Long, blockedUserPublicId: UUID) {
        val blockedUserId = userRepository.findByPublicId(blockedUserPublicId)?.userId
            ?: throw BusinessException(ErrorCode.BLOCK_NOT_FOUND)
        val block = blockRepository.findByBlockerIdAndBlockedUserId(blockerId, blockedUserId)
            ?: throw BusinessException(ErrorCode.BLOCK_NOT_FOUND)
        blockRepository.delete(block)
    }

    @Transactional(readOnly = true)
    fun getBlockedUsers(blockerId: Long): List<BlockedUserResponse> {
        val blocks = blockRepository.findAllByBlockerIdOrderByCreatedAtDesc(blockerId)
        if (blocks.isEmpty()) return emptyList()

        val blockedUserIds = blocks.map { it.blockedUserId }
        val profileById = userService.getUserProfiles(blockedUserIds)
            .associateBy { it.userId }
        val publicIdById = userRepository.findByUserIdIn(blockedUserIds)
            .associate { it.userId to it.publicId }

        return blocks.mapNotNull { block ->
            val profile = profileById[block.blockedUserId] ?: return@mapNotNull null
            val publicId = publicIdById[block.blockedUserId] ?: return@mapNotNull null
            BlockedUserResponse(
                userPublicId = publicId,
                name = profile.name,
                profileImageUrl = profile.profileImageUrl,
                blockedAt = block.createdAt
            )
        }
    }

    // ---------- 다른 도메인에서 사용하는 조회 함수 ----------

    /** blockerId가 blockedUserId를 차단했는지 */
    @Transactional(readOnly = true)
    fun isBlocked(blockerId: Long, blockedUserId: Long): Boolean =
        blockRepository.existsByBlockerIdAndBlockedUserId(blockerId, blockedUserId)

    /** userId가 차단한 사용자 ID 목록 (목록 조회 시 콘텐츠 제외용) */
    @Transactional(readOnly = true)
    fun getBlockedUserIds(userId: Long): Set<Long> =
        blockRepository.findBlockedUserIds(userId).toSet()

    /** userId를 차단한 사용자 ID 목록 (알림 발송 시 수신자 제외용) */
    @Transactional(readOnly = true)
    fun getBlockerIds(userId: Long): Set<Long> =
        blockRepository.findBlockerIds(userId).toSet()

    /**
     * 목록 쿼리의 "NOT IN" 조건용 사용자 ID 목록.
     * 차단한 사람이 없으면 빈 IN 절 오류를 막기 위해 존재하지 않는 ID(-1)를 넣습니다.
     */
    fun toExcludedIds(userIds: Set<Long>): Collection<Long> =
        userIds.ifEmpty { setOf(NO_USER_ID) }

    /** userId가 차단한 사용자 ID 목록 (목록 쿼리 NOT IN 조건용) */
    @Transactional(readOnly = true)
    fun getExcludedUserIds(userId: Long): Collection<Long> =
        toExcludedIds(getBlockedUserIds(userId))

    private fun sharesTeam(userId: Long, otherUserId: Long): Boolean {
        val myTeamIds = teamMembershipRepository.findAllByUserId(userId).mapNotNull { it.team.teamId }.toSet()
        if (myTeamIds.isEmpty()) return false
        return teamMembershipRepository.findAllByUserId(otherUserId).any { membership ->
            val teamId = membership.team.teamId
            teamId != null && teamId in myTeamIds
        }
    }

    companion object {
        private const val NO_USER_ID = -1L
    }
}
