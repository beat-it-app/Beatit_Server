package com.beat_it.moderation.common

enum class ModerationTargetType(val description: String) {
    CHAT_MESSAGE("채팅 메시지"),
    NOTICE("공지"),
    POLL("투표"),
    SCHEDULE("일정"),
    ARCHIVE("아카이브"),
    POST_COMMENT("공지·투표 댓글"),
    ARCHIVE_COMMENT("아카이브 댓글");
}
