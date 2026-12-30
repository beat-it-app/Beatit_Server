package com.beat_it.team.moderation

import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.team.repository.ArchiveCommentsRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class ArchiveCommentTargetResolver(
    private val archiveCommentsRepository: ArchiveCommentsRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.ARCHIVE_COMMENT

    @Transactional(readOnly = true)
    override fun find(targetId: Long): ModerationTarget? {
        val comment = archiveCommentsRepository.findById(targetId).orElse(null) ?: return null
        return ModerationTarget(
            authorId = comment.userId,
            teamId = comment.archive.team.teamId,
            snapshot = comment.content
        )
    }

    @Transactional(readOnly = true)
    override fun canView(userId: Long, targetId: Long): Boolean {
        val comment = archiveCommentsRepository.findById(targetId).orElse(null) ?: return false
        val teamId = comment.archive.team.teamId ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(teamId, userId)
    }
}
