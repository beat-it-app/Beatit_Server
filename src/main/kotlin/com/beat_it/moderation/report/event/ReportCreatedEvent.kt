package com.beat_it.moderation.report.event

import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.moderation.report.entity.enum.ReportReason
import java.time.OffsetDateTime

data class ReportCreatedEvent(
    val reportId: Long,
    val reporterId: Long,
    val reportedUserId: Long,
    val teamId: Long?,
    val targetType: ModerationTargetType,
    val targetId: Long,
    val reason: ReportReason,
    val detail: String?,
    val contentSnapshot: String?,
    val createdAt: OffsetDateTime
)
