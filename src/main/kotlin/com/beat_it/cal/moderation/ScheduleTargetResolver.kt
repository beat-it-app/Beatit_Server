package com.beat_it.cal.moderation

import com.beat_it.cal.repository.ScheduleRepository
import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component

@Component
class ScheduleTargetResolver(
    private val scheduleRepository: ScheduleRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.SCHEDULE

    override fun find(targetId: Long): ModerationTarget? {
        val schedule = scheduleRepository.findById(targetId).orElse(null) ?: return null
        return ModerationTarget(
            authorId = schedule.userId,
            teamId = schedule.teamId,
            snapshot = listOfNotNull(schedule.title, schedule.content).joinToString("\n")
        )
    }

    override fun canView(userId: Long, targetId: Long): Boolean {
        val schedule = scheduleRepository.findById(targetId).orElse(null) ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(schedule.teamId, userId)
    }
}
