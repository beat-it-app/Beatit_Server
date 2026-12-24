package com.beat_it.post.moderation

import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.post.repository.notice.NoticeRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component

@Component
class NoticeTargetResolver(
    private val noticeRepository: NoticeRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.NOTICE

    override fun find(targetId: Long): ModerationTarget? {
        val notice = noticeRepository.findById(targetId).orElse(null) ?: return null
        return ModerationTarget(
            authorId = notice.userId,
            teamId = notice.teamId,
            snapshot = "${notice.title}\n${notice.content}"
        )
    }

    override fun canView(userId: Long, targetId: Long): Boolean {
        val notice = noticeRepository.findById(targetId).orElse(null) ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(notice.teamId, userId)
    }
}
