package com.beat_it.chat.handler

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.TextWebSocketHandler
import java.util.concurrent.ConcurrentHashMap

@Component
class ChatWebSocketHandler : TextWebSocketHandler() {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        val roomSessions = ConcurrentHashMap<Long, ConcurrentHashMap<String, WebSocketSession>>()
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        val path = session.uri?.path
        val chatId = path?.substringAfterLast("/")?.toLongOrNull()

        if (chatId != null) {
            roomSessions.computeIfAbsent(chatId) { ConcurrentHashMap() }[session.id] = session
            log.info("[WS] 채팅방 [chatId: {}] 세션 등록 (ID: {})", chatId, session.id)
        } else {
            log.warn("[WS] URL에 올바른 chatId가 없어 연결을 종료합니다. (ID: {})", session.id)
            session.close(CloseStatus.BAD_DATA.withReason("Invalid chatId"))
        }
    }

    override fun handleTextMessage(session: WebSocketSession, message: TextMessage) {
        log.warn("[WS] 직접 메시지 전송 차단 (sessionId: {}, payload: {})", session.id, message.payload)
        if (session.isOpen) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Direct WebSocket message sending is disabled"))
        }
    }

    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        roomSessions.values.forEach { sessions ->
            sessions.remove(session.id)
        }
        log.info("[WS] 웹소켓 연결 종료 (ID: {}, status: {})", session.id, status)
    }
}