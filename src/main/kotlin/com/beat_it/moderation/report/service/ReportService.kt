package com.beat_it.moderation.report.service

import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.moderation.report.dto.ReportCreateRequest
import com.beat_it.moderation.report.entity.Reports
import com.beat_it.moderation.report.event.ReportCreatedEvent
import com.beat_it.moderation.report.repository.ReportRepository
import org.springframework.context.ApplicationEventPublisher
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReportService(
    private val reportRepository: ReportRepository,
    private val applicationEventPublisher: ApplicationEventPublisher,
    resolvers: List<ModerationTargetResolver>
) {
    private val resolverMap: Map<ModerationTargetType, ModerationTargetResolver> =
        resolvers.associateBy { it.targetType }

    @Transactional
    fun createReport(reporterId: Long, request: ReportCreateRequest) {
        val detail = request.detail?.trim()?.takeIf { it.isNotEmpty() }
        if (detail != null && detail.length > MAX_TEXT_LENGTH) {
            throw BusinessException(ErrorCode.REPORT_DETAIL_TOO_LONG)
        }

        val resolver = resolverMap[request.targetType]
            ?: throw BusinessException(ErrorCode.REPORT_TARGET_NOT_FOUND)

        val target = resolver.find(request.targetId)
            ?: throw BusinessException(ErrorCode.REPORT_TARGET_NOT_FOUND)

        if (!resolver.canView(reporterId, request.targetId)) {
            throw BusinessException(ErrorCode.REPORT_FORBIDDEN)
        }
        if (target.authorId == reporterId) {
            throw BusinessException(ErrorCode.CANNOT_REPORT_OWN_CONTENT)
        }
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporterId, request.targetType, request.targetId)) {
            throw BusinessException(ErrorCode.REPORT_DUPLICATED)
        }

        val report = try {
            reportRepository.saveAndFlush(
                Reports(
                    reporterId = reporterId,
                    reportedUserId = target.authorId,
                    targetType = request.targetType,
                    targetId = request.targetId,
                    reason = request.reason,
                    detail = detail,
                    contentSnapshot = target.snapshot.take(MAX_TEXT_LENGTH)
                )
            )
        } catch (e: DataIntegrityViolationException) {
            throw BusinessException(ErrorCode.REPORT_DUPLICATED)
        }

        applicationEventPublisher.publishEvent(
            ReportCreatedEvent(
                reportId = report.reportId!!,
                reporterId = reporterId,
                reportedUserId = target.authorId,
                teamId = target.teamId,
                targetType = report.targetType,
                targetId = report.targetId,
                reason = report.reason,
                detail = report.detail,
                contentSnapshot = report.contentSnapshot,
                createdAt = report.createdAt
            )
        )
    }

    companion object {
        private const val MAX_TEXT_LENGTH = 500
    }
}
