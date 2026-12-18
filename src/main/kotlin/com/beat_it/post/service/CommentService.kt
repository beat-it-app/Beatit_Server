package com.beat_it.post.service

import com.beat_it.moderation.block.service.BlockService
import com.beat_it.auth.service.UserService
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.post.dto.CommentRequest
import com.beat_it.post.dto.CommentResponse
import com.beat_it.post.dto.MentionUserResponse
import com.beat_it.post.entity.PostCommentMentions
import com.beat_it.post.entity.PostComments
import com.beat_it.post.entity.enum.PostType
import com.beat_it.post.repository.PostCommentMentionRepository
import com.beat_it.post.repository.PostCommentRepository
import com.beat_it.team.repository.TeamMembershipRepository
import com.beat_it.notification.event.NotificationEvent
import com.beat_it.notification.template.NotificationTemplate
import com.beat_it.team.service.TeamService
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CommentService(
    private val blockService: BlockService,
    private val postCommentRepository: PostCommentRepository,
    private val postCommentMentionRepository: PostCommentMentionRepository,
    private val userService: UserService,
    private val teamMembershipRepository: TeamMembershipRepository,
    private val teamService: TeamService,
    private val eventPublisher: ApplicationEventPublisher
) {

    private val mentionRegex = Regex("""@\{([^}]+)\}|@([a-zA-Z0-9가-힣_]+)""")

    @Transactional
    fun createComment(
        userId: Long,
        teamId: Long,
        postType: PostType,
        postId: Long,
        dto: CommentRequest,
        postTitle: String? = null,
        postWriterId: Long? = null
    ): PostComments {
        validateComment(dto.content)

        var effectiveParentId: Long? = null
        var parentCommentWriterId: Long? = null

        dto.parentCommentId?.let { requestedParentId ->
            val parentComment = postCommentRepository.findById(requestedParentId)
                .orElseThrow { BusinessException(ErrorCode.RESOURCE_NOT_FOUND) }

            if (parentComment.postType != postType || parentComment.postId != postId) {
                throw BusinessException(ErrorCode.RESOURCE_NOT_FOUND)
            }

            effectiveParentId = parentComment.parentCommentId ?: parentComment.commentId
            parentCommentWriterId = parentComment.userId
        }

        val comment = PostComments.createComment(
            postType = postType,
            postId = postId,
            userId = userId,
            content = dto.content,
            parentCommentId = effectiveParentId
        )
        val savedComment = postCommentRepository.save(comment)
        val directToPath = when (postType) {
            PostType.NOTICE -> "/posts/notices/$postId"
            PostType.POLL -> "/posts/polls/$postId"
        }
        saveMentions(savedComment, teamId, dto.content, dto.mentionedUserIds, directToPath)

        val teamName = teamService.getTeamName(teamId)
        val writerName = userService.getUserProfile(userId)?.name

        if (parentCommentWriterId != null) {
            if (parentCommentWriterId != userId) {
                eventPublisher.publishEvent(
                    NotificationEvent(
                        targetUserId = parentCommentWriterId!!,
                        teamId = teamId,
                        senderId = userId,
                        message = NotificationTemplate.replyCreated(
                            teamName = teamName,
                            postTitle = postTitle,
                            writerName = writerName,
                            replyContent = dto.content,
                            postId = postId,
                            directTo = directToPath
                        )
                    )
                )
            }
            if (postWriterId != null && postWriterId != userId && postWriterId != parentCommentWriterId) {
                eventPublisher.publishEvent(
                    NotificationEvent(
                        targetUserId = postWriterId,
                        teamId = teamId,
                        senderId = userId,
                        message = NotificationTemplate.commentCreated(
                            teamName = teamName,
                            postTitle = postTitle ?: "게시글",
                            writerName = writerName,
                            commentContent = dto.content,
                            postId = postId,
                            directTo = directToPath
                        )
                    )
                )
            }
        } else {
            if (postWriterId != null && postWriterId != userId) {
                eventPublisher.publishEvent(
                    NotificationEvent(
                        targetUserId = postWriterId,
                        teamId = teamId,
                        senderId = userId,
                        message = NotificationTemplate.commentCreated(
                            teamName = teamName,
                            postTitle = postTitle ?: "게시글",
                            writerName = writerName,
                            commentContent = dto.content,
                            postId = postId,
                            directTo = directToPath
                        )
                    )
                )
            }
        }

        return savedComment
    }

    @Transactional(readOnly = true)
    fun getComments(
        postType: PostType,
        postId: Long,
        postWriterId: Long,
        currentUserId: Long
    ): List<CommentResponse> {
        val blockedUserIds = blockService.getBlockedUserIds(currentUserId)
        val allComments = postCommentRepository.findByPostTypeAndPostIdOrderByCreatedAtAsc(postType, postId)
            .filter { it.userId !in blockedUserIds }
        if (allComments.isEmpty()) return emptyList()

        val commentUserIds = allComments.map { it.userId }

        val mentions = postCommentMentionRepository.findByCommentIn(allComments)
        val mentionsByCommentId = mentions.groupBy { it.comment.commentId }
        val mentionedUserIds = mentions.map { it.mentionedUserId }

        val allUserIds = (commentUserIds + mentionedUserIds).distinct()
        val userProfilesMap = userService.getUserProfiles(allUserIds)
            .associateBy { it.userId }

        val allCommentDtos = allComments.map { comment ->
            val writerProfile = userProfilesMap[comment.userId]
            val commentMentions = mentionsByCommentId[comment.commentId] ?: emptyList()
            val mentionedUserResponses = commentMentions.map { mention ->
                val mentionedProfile = userProfilesMap[mention.mentionedUserId]
                MentionUserResponse(
                    userId = mention.mentionedUserId,
                    name = mentionedProfile?.name ?: "알 수 없음",
                    profileImageUrl = mentionedProfile?.profileImageUrl,
                    userPublicId = mentionedProfile?.userPublicId
                )
            }

            CommentResponse(
                commentId = comment.commentId!!,
                parentCommentId = comment.parentCommentId,
                writerName = writerProfile?.name ?: "알 수 없음",
                content = comment.content,
                createdAt = comment.createdAt,
                profileImageUrl = writerProfile?.profileImageUrl,
                isWriter = comment.userId == postWriterId,
                isMine = comment.userId == currentUserId,
                mentionedUsers = mentionedUserResponses,
                replies = emptyList(),
                writerPublicId = writerProfile?.userPublicId
            )
        }

        val (rootComments, replyComments) = allCommentDtos.partition { it.parentCommentId == null }
        val repliesByParentId = replyComments.groupBy { it.parentCommentId }

        return rootComments.map { root ->
            root.copy(replies = repliesByParentId[root.commentId] ?: emptyList())
        }
    }

    @Transactional
    fun deleteComment(
        userId: Long,
        postType: PostType,
        postId: Long,
        commentId: Long,
        postWriterId: Long
    ): Int {
        val comment = postCommentRepository.findById(commentId)
            .orElseThrow { BusinessException(ErrorCode.RESOURCE_NOT_FOUND) }

        validateCommentBelongsToPost(comment, postType, postId)
        validateCommentDeletePermission(comment, userId, postWriterId)

        var totalDeletedCount = 1

        if (comment.parentCommentId == null) {
            val childReplies = postCommentRepository.findByParentCommentId(commentId)
            if (childReplies.isNotEmpty()) {
                val childReplyIds = childReplies.mapNotNull { it.commentId }
                if (childReplyIds.isNotEmpty()) {
                    postCommentMentionRepository.deleteByCommentCommentIdIn(childReplyIds)
                }
                postCommentRepository.deleteAll(childReplies)
                totalDeletedCount += childReplies.size
            }
        }

        postCommentMentionRepository.deleteByComment(comment)
        postCommentRepository.delete(comment)

        return totalDeletedCount
    }

    @Transactional
    fun deleteCommentsByPost(postType: PostType, postId: Long) {
        val comments = postCommentRepository.findByPostTypeAndPostIdOrderByCreatedAtAsc(postType, postId)
        if (comments.isNotEmpty()) {
            val commentIds = comments.mapNotNull { it.commentId }
            if (commentIds.isNotEmpty()) {
                postCommentMentionRepository.deleteByCommentCommentIdIn(commentIds)
            }
            postCommentRepository.deleteByPostTypeAndPostId(postType, postId)
        }
    }

    private fun saveMentions(
        comment: PostComments,
        teamId: Long,
        content: String,
        explicitMentionedUserIds: List<Long>?,
        directTo: String? = null
    ) {
        val activeMembers = teamMembershipRepository.findAllActiveByTeamId(teamId)
        if (activeMembers.isEmpty()) return

        val activeMemberUserIds = activeMembers.map { it.userId }.toSet()
        val memberProfiles = userService.getUserProfiles(activeMemberUserIds.toList())
        val profileByName = memberProfiles.associateBy { it.name }
        val profileById = memberProfiles.associateBy { it.userId }

        val mentionsToSave = mutableListOf<PostCommentMentions>()
        val alreadyMentionedUserIds = mutableSetOf<Long>()

        explicitMentionedUserIds?.distinct()?.forEach { userId ->
            if (userId in activeMemberUserIds) {
                profileById[userId]?.let { profile ->
                    mentionsToSave.add(
                        PostCommentMentions.create(
                            comment = comment,
                            mentionedUserId = profile.userId,
                            mentionedName = profile.name
                        )
                    )
                    alreadyMentionedUserIds.add(profile.userId)
                }
            }
        }

        val extractedNames = extractMentionNames(content)
        extractedNames.forEach { name ->
            profileByName[name]?.let { profile ->
                if (profile.userId !in alreadyMentionedUserIds) {
                    mentionsToSave.add(
                        PostCommentMentions.create(
                            comment = comment,
                            mentionedUserId = profile.userId,
                            mentionedName = profile.name
                        )
                    )
                    alreadyMentionedUserIds.add(profile.userId)
                }
            }
        }

        if (mentionsToSave.isNotEmpty()) {
            postCommentMentionRepository.saveAll(mentionsToSave)

            val targetMentionedUserIds = alreadyMentionedUserIds.filter { it != comment.userId }
            if (targetMentionedUserIds.isNotEmpty()) {
                val teamName = teamService.getTeamName(teamId)
                val mentionerName = userService.getUserProfile(comment.userId)?.name ?: "누군가"
                eventPublisher.publishEvent(
                    NotificationEvent(
                        targetUserIds = targetMentionedUserIds,
                        teamId = teamId,
                        senderId = comment.userId,
                        message = NotificationTemplate.commentMentioned(
                            teamName = teamName,
                            mentionerName = mentionerName,
                            commentContent = comment.content,
                            postId = comment.postId,
                            directTo = directTo
                        )
                    )
                )
            }
        }
    }

    private fun extractMentionNames(content: String): List<String> {
        val matches = mentionRegex.findAll(content)
        return matches.mapNotNull { match ->
            (match.groups[1]?.value ?: match.groups[2]?.value)?.trim()?.takeIf { it.isNotBlank() }
        }.distinct().toList()
    }

    private fun validateComment(comment: String) {
        if (comment.isBlank()) {
            throw BusinessException(ErrorCode.INVALID_COMMENT_CONTENT)
        }
    }

    private fun validateCommentBelongsToPost(comment: PostComments, postType: PostType, postId: Long) {
        if (comment.postType != postType || comment.postId != postId) {
            throw BusinessException(ErrorCode.RESOURCE_NOT_FOUND)
        }
    }

    private fun validateCommentDeletePermission(comment: PostComments, userId: Long, postOwnerId: Long) {
        if (comment.userId != userId && postOwnerId != userId) {
            throw BusinessException(ErrorCode.NOT_AUTHOR)
        }
    }
}