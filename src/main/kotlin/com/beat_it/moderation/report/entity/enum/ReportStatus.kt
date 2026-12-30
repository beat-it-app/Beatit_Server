package com.beat_it.moderation.report.entity.enum

enum class ReportStatus(val description: String) {
    PENDING("처리 대기"),
    RESOLVED("처리 완료"),
    REJECTED("위반 아님");
}
