package com.beat_it.post.moderation

import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.post.entity.PostComments
import com.beat_it.post.entity.enum.PostType
import com.beat_it.post.repository.PostCommentRepository
import com.beat_it.post.repository.notice.NoticeRepository
import com.beat_it.post.repository.poll.PollRepository
import com.beat_it.team.repository.TeamMembershipRepository
import org.springframework.stereotype.Component

@Component
class PostCommentTargetResolver(
    private val postCommentRepository: PostCommentRepository,
    private val noticeRepository: NoticeRepository,
    private val pollRepository: PollRepository,
    private val teamMembershipRepository: TeamMembershipRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.POST_COMMENT

    override fun find(targetId: Long): ModerationTarget? {
        val comment = postCommentRepository.findById(targetId).orElse(null) ?: return null
        return ModerationTarget(
            authorId = comment.userId,
            teamId = findTeamId(comment),
            snapshot = comment.content
        )
    }

    override fun canView(userId: Long, targetId: Long): Boolean {
        val comment = postCommentRepository.findById(targetId).orElse(null) ?: return false
        val teamId = findTeamId(comment) ?: return false
        return teamMembershipRepository.existsByTeamTeamIdAndUserId(teamId, userId)
    }

    private fun findTeamId(comment: PostComments): Long? = when (comment.postType) {
        PostType.NOTICE -> noticeRepository.findById(comment.postId).orElse(null)?.teamId
        PostType.POLL -> pollRepository.findById(comment.postId).orElse(null)?.teamId
    }
}
