package com.beat_it.moderation.report.dto

import com.beat_it.moderation.common.ModerationTargetType
import com.beat_it.moderation.report.entity.enum.ReportReason
import io.swagger.v3.oas.annotations.media.Schema

data class ReportCreateRequest(
    @Schema(description = "신고 대상 종류 (CHAT_MESSAGE, NOTICE, POLL, SCHEDULE, ARCHIVE, POST_COMMENT, ARCHIVE_COMMENT)", example = "CHAT_MESSAGE")
    val targetType: ModerationTargetType,

    @Schema(description = "신고 대상 ID", example = "123")
    val targetId: Long,

    @Schema(description = "신고 사유 (ABUSE, SEXUAL_VIOLENT, HARASSMENT, SPAM, OTHER)", example = "ABUSE")
    val reason: ReportReason,

    @Schema(description = "상세 사유 (선택, 최대 500자)", example = "반복적으로 욕설을 합니다.", required = false)
    val detail: String? = null
)
