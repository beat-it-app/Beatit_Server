package com.beat_it.moderation.report.repository

import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.moderation.report.entity.Reports
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReportRepository : JpaRepository<Reports, Long> {

    fun existsByReporterIdAndTargetTypeAndTargetId(
        reporterId: Long,
        targetType: ModerationTargetType,
        targetId: Long
    ): Boolean

    @Modifying
    @Query("DELETE FROM Reports r WHERE r.reporterId = :userId OR r.reportedUserId = :userId")
    fun deleteAllByUserId(@Param("userId") userId: Long): Int
}
