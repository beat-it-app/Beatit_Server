package com.beat_it.moderation.report.entity.enum

enum class ReportReason(val description: String) {
    ABUSE("욕설·비방"),
    SEXUAL_VIOLENT("음란·폭력"),
    HARASSMENT("괴롭힘"),
    SPAM("스팸·광고"),
    OTHER("기타");
}
