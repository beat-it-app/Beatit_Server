package com.beat_it.post.moderation

import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.post.repository.poll.PollRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component

@Component
class PollTargetResolver(
    private val pollRepository: PollRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.POLL

    override fun find(targetId: Long): ModerationTarget? {
        val poll = pollRepository.findById(targetId).orElse(null) ?: return null
        return ModerationTarget(
            authorId = poll.userId,
            teamId = poll.teamId,
            snapshot = listOfNotNull(poll.title, poll.content).joinToString("\n")
        )
    }

    override fun canView(userId: Long, targetId: Long): Boolean {
        val poll = pollRepository.findById(targetId).orElse(null) ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(poll.teamId, userId)
    }
}
