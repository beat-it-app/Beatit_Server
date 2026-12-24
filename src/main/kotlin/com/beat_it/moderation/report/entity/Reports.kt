package com.beat_it.moderation.report.entity

import com.beat_it.global.entity.BaseCreatedTimeEntity
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.moderation.report.entity.enum.ReportReason
import com.beat_it.moderation.report.entity.enum.ReportStatus
import jakarta.persistence.*
import java.time.OffsetDateTime

@Entity
@Table(
    name = "reports",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_report_reporter_target", columnNames = ["reporter_id", "target_type", "target_id"])
    ],
    indexes = [
        Index(name = "idx_report_status_created_at", columnList = "status, created_at")
    ]
)
class Reports(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    val reportId: Long? = null,

    @Column(name = "reporter_id", nullable = false)
    val reporterId: Long,

    @Column(name = "reported_user_id", nullable = false)
    val reportedUserId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 30)
    val targetType: ModerationTargetType,

    @Column(name = "target_id", nullable = false)
    val targetId: Long,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    val reason: ReportReason,

    @Column(length = 500)
    val detail: String? = null,

    @Column(name = "content_snapshot", length = 500)
    var contentSnapshot: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ReportStatus = ReportStatus.PENDING,

    @Column(name = "resolved_at")
    var resolvedAt: OffsetDateTime? = null

) : BaseCreatedTimeEntity()
