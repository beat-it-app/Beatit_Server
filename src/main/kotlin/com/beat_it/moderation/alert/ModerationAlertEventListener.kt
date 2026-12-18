package com.beat_it.moderation.alert

import com.beat_it.auth.repository.UserProfilesRepository
import com.beat_it.moderation.block.event.UserBlockedEvent
import com.beat_it.moderation.report.event.ReportCreatedEvent
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

@Component
class ModerationAlertEventListener(
    private val alertSenders: List<ModerationAlertSender>,
    private val userProfilesRepository: UserProfilesRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async("notificationAsyncExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handleReportCreated(event: ReportCreatedEvent) {
        val subject = "[Beat-it 신고] #${event.reportId} ${event.targetType.description} - ${event.reason.description}"
        val html = ModerationAlertTemplate.render(
            heading = "새로운 신고가",
            highlight = "접수",
            headingSuffix = "되었습니다.",
            intro = "아래 신고 내용을 확인하고 24시간 안에 처리해주세요.",
            rows = listOf(
                "신고 ID" to "#${event.reportId}",
                "신고 시각" to format(event.createdAt),
                "신고 대상" to "${event.targetType.description} (ID ${event.targetId})",
                "신고 사유" to event.reason.description,
                "상세 사유" to (event.detail ?: "-"),
                "신고자" to userLabel(event.reporterId),
                "작성자" to userLabel(event.reportedUserId),
                "팀 ID" to (event.teamId?.toString() ?: "-")
            ),
            contentLabel = "신고된 내용",
            content = event.contentSnapshot,
            notice = "신고 시점의 내용입니다. 원본이 수정되거나 삭제되었을 수 있습니다."
        )

        send(subject, html, "신고 #${event.reportId}")
    }

    @Async("notificationAsyncExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handleUserBlocked(event: UserBlockedEvent) {
        val blockedUser = userLabel(event.blockedUserId)
        val subject = "[Beat-it 차단] $blockedUser 사용자가 차단되었습니다"
        val html = ModerationAlertTemplate.render(
            heading = "사용자",
            highlight = "차단",
            headingSuffix = "이 발생했습니다.",
            intro = "같은 사용자가 반복해서 차단되면 콘텐츠를 확인해주세요.",
            rows = listOf(
                "차단 ID" to "#${event.blockId}",
                "차단 시각" to format(event.createdAt),
                "차단한 사용자" to userLabel(event.blockerId),
                "차단된 사용자" to blockedUser
            ),
            notice = "차단한 사용자에게는 차단된 사용자의 콘텐츠와 알림이 보이지 않습니다."
        )

        send(subject, html, "차단 #${event.blockId}")
    }

    private fun send(subject: String, html: String, label: String) {
        alertSenders.forEach { sender ->
            try {
                sender.send(subject, html)
            } catch (e: Exception) {
                log.error("[ModerationAlert] {} 운영자 알림 발송 실패 ({}): {}", label, sender.javaClass.simpleName, e.message, e)
            }
        }
    }

    /** 예: 홍길동 (3 / 3f6b2c1e-8a4d-4e2b-9c7f-1a2b3c4d5e6f) */
    private fun userLabel(userId: Long): String {
        val profile = userProfilesRepository.findByUserUserId(userId)
        val name = profile?.name ?: "프로필 없음"
        val publicId = profile?.user?.publicId?.toString() ?: "-"
        return "$name ($userId / $publicId)"
    }

    private fun format(time: OffsetDateTime): String =
        time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
}
