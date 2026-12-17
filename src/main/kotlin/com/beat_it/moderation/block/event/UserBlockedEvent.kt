package com.beat_it.moderation.block.event

import java.time.OffsetDateTime

data class UserBlockedEvent(
    val blockId: Long,
    val blockerId: Long,
    val blockedUserId: Long,
    val createdAt: OffsetDateTime
)
