package com.beat_it.team.moderation

import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.team.repository.ArchiveRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class ArchiveTargetResolver(
    private val archiveRepository: ArchiveRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.ARCHIVE

    @Transactional(readOnly = true)
    override fun find(targetId: Long): ModerationTarget? {
        val archive = archiveRepository.findByArchiveId(targetId) ?: return null
        return ModerationTarget(
            authorId = archive.writerId,
            teamId = archive.team.teamId,
            snapshot = listOfNotNull(archive.title, archive.description).joinToString("\n")
        )
    }

    @Transactional(readOnly = true)
    override fun canView(userId: Long, targetId: Long): Boolean {
        val archive = archiveRepository.findByArchiveId(targetId) ?: return false
        val teamId = archive.team.teamId ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(teamId, userId)
    }
}
