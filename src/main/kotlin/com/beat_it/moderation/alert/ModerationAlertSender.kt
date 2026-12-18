package com.beat_it.moderation.alert

interface ModerationAlertSender {
    fun send(subject: String, htmlBody: String)
}
