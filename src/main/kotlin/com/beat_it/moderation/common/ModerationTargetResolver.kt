package com.beat_it.moderation.common

interface ModerationTargetResolver {
    val targetType: ModerationTargetType

    fun find(targetId: Long): ModerationTarget?

    fun canView(userId: Long, targetId: Long): Boolean
}

data class ModerationTarget(
    val authorId: Long,
    val teamId: Long?,
    val snapshot: String
)
