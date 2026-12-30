package com.beat_it.notification.event

import com.beat_it.notification.template.NotificationMessage

data class NotificationEvent(
    val targetUserIds: List<Long>,
    val teamId: Long,
    val message: NotificationMessage,
    val senderId: Long? = null
) {
    constructor(targetUserId: Long, teamId: Long, message: NotificationMessage, senderId: Long? = null) : this(
        targetUserIds = listOf(targetUserId),
        teamId = teamId,
        message = message,
        senderId = senderId
    )
}
