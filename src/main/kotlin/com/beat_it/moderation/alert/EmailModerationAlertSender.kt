package com.beat_it.moderation.alert

import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Component

@Component
class EmailModerationAlertSender(
    private val mailSender: JavaMailSender,
    @Value("\${spring.mail.username}") private val fromEmail: String,
    @Value("\${moderation.alert-email}") private val alertEmail: String
) : ModerationAlertSender {

    override fun send(subject: String, htmlBody: String) {
        val mimeMessage = mailSender.createMimeMessage()
        val helper = MimeMessageHelper(mimeMessage, true, "UTF-8")
        helper.setFrom(fromEmail)
        helper.setTo(alertEmail)
        helper.setSubject(subject)
        helper.setText(htmlBody, true)
        mailSender.send(mimeMessage)
    }
}
