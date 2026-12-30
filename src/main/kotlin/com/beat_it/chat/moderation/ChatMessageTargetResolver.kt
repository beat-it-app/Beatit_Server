package com.beat_it.chat.moderation

import com.beat_it.chat.entity.ChatMessageType
import com.beat_it.chat.repository.ChatMemberRepository
import com.beat_it.chat.repository.ChatMessageRepository
import com.beat_it.moderation.common.ModerationTarget
import com.beat_it.moderation.common.ModerationTargetResolver
import com.beat_it.moderation.common.ModerationTargetType
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class ChatMessageTargetResolver(
    private val chatMessageRepository: ChatMessageRepository,
    private val chatMemberRepository: ChatMemberRepository
) : ModerationTargetResolver {

    override val targetType = ModerationTargetType.CHAT_MESSAGE

    @Transactional(readOnly = true)
    override fun find(targetId: Long): ModerationTarget? {
        val message = chatMessageRepository.findById(targetId).orElse(null) ?: return null
        if (message.type == ChatMessageType.SYSTEM) return null

        val snapshot = if (message.type == ChatMessageType.TEXT) message.content else "[${message.type.name}] ${message.content}"
        return ModerationTarget(
            authorId = message.senderId,
            teamId = message.chatRoom.teamId,
            snapshot = snapshot
        )
    }

    @Transactional(readOnly = true)
    override fun canView(userId: Long, targetId: Long): Boolean {
        val message = chatMessageRepository.findById(targetId).orElse(null) ?: return false
        return chatMemberRepository.existsByChatRoomChatIdAndUserId(message.chatRoom.chatId!!, userId)
    }
}
