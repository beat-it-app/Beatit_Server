package com.beat_it.post.dto.poll

import java.util.UUID
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.OffsetDateTime

data class PollListResponse(
    val pollListInProgress: List<PollItems>,
    val pollListClosed: List<PollItems>,
    val totalCount: Int,
    val hasNext: Boolean
)

data class PollItems(
    val pollId: Long,
    val title: String,
    val closeAt: OffsetDateTime?,
    val pollCount: Int,
    @get:JsonProperty("isVoted")
    val isVoted: Boolean,
    val writerName: String = "알 수 없음",
    val writerProfileImageUrl: String? = null,
    val writerPublicId: UUID? = null,
)