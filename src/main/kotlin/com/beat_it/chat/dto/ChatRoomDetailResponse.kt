package com.beat_it.chat.dto

import java.util.UUID

data class ChatRoomDetailResponse(
    val chatroomName: String?,
    val participantCount: Int,
    val messages: List<GetChatMessageQueryResponse>,
    val hasNext: Boolean,
    /** 나를 제외한 채팅방 참여자 (프로필 이동용) */
    val participants: List<ChatRoomParticipantResponse> = emptyList()
) {
    companion object {
        fun of(
            chatroomName: String?,
            participantCount: Int,
            messages: List<GetChatMessageQueryResponse>,
            hasNext: Boolean,
            participants: List<ChatRoomParticipantResponse> = emptyList()
        ): ChatRoomDetailResponse {
            return ChatRoomDetailResponse(chatroomName, participantCount, messages, hasNext, participants)
        }
    }
}

data class ChatRoomParticipantResponse(
    val userId: Long,
    val userPublicId: UUID,
    val name: String,
    val profileImageUrl: String?
)