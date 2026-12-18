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
        val body = """
            |새 신고가 접수되었습니다. 24시간 안에 처리해주세요.
            |
            |신고 ID: ${event.reportId}
            |신고 시각: ${format(event.createdAt)}
            |
            |신고자: ${userLabel(event.reporterId)}
            |신고 대상자(작성자): ${userLabel(event.reportedUserId)}
            |팀 ID: ${event.teamId ?: "-"}
            |
            |대상: ${event.targetType.description} (${event.targetType.name}, ID ${event.targetId})
            |사유: ${event.reason.description} (${event.reason.name})
            |상세 사유: ${event.detail ?: "-"}
            |
            |신고 시점 내용:
            |${event.contentSnapshot ?: "-"}
        """.trimMargin()

        send(subject, body, "신고 #${event.reportId}")
    }

    @Async("notificationAsyncExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handleUserBlocked(event: UserBlockedEvent) {
        val subject = "[Beat-it 차단] ${userLabel(event.blockedUserId)} 사용자가 차단되었습니다"
        val body = """
            |사용자 차단이 발생했습니다. 같은 사용자가 반복해서 차단되면 확인해주세요.
            |
            |차단 ID: ${event.blockId}
            |차단 시각: ${format(event.createdAt)}
            |
            |차단한 사용자: ${userLabel(event.blockerId)}
            |차단된 사용자: ${userLabel(event.blockedUserId)}
        """.trimMargin()

        send(subject, body, "차단 #${event.blockId}")
    }

    private fun send(subject: String, body: String, label: String) {
        alertSenders.forEach { sender ->
            try {
                sender.send(subject, body)
            } catch (e: Exception) {
                log.error("[ModerationAlert] {} 운영자 알림 발송 실패 ({}): {}", label, sender.javaClass.simpleName, e.message, e)
            }
        }
    }

    private fun userLabel(userId: Long): String {
        val name = userProfilesRepository.findByUserUserId(userId)?.name ?: "프로필 없음"
        return "$name (userId $userId)"
    }

    private fun format(time: OffsetDateTime): String =
        time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
}
