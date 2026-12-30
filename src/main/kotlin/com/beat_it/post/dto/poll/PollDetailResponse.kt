package com.beat_it.post.dto.poll

import java.util.UUID
import com.beat_it.post.dto.CommentResponse
import com.beat_it.post.entity.enum.PollType
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import java.math.BigDecimal
import java.time.OffsetDateTime

data class PollDetailResponse(
    val pollId: Long,
    val title: String,
    val content: String?,
    val pollType: PollType,
    val allowMultipleChoice: Boolean,
    @get:JsonProperty("isAnonymous")
    val isAnonymous: Boolean,
    val closeAt: OffsetDateTime?,
    val remindBeforeClose: String?,
    val writerName: String,
    val writerProfileImageUrl: String,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime,
    val pollItems: List<PollItemResponse>,
    @get:JsonProperty("isWriter")
    val isWriter: Boolean,
    val commentCount: Int,
    val commentList: List<CommentResponse>,
    val writerPublicId: UUID? = null
)

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
    property = "pollType",
    visible = true
)
@JsonSubTypes(
    JsonSubTypes.Type(value = TextItemResponse::class, name = "TEXT"),
    JsonSubTypes.Type(value = MusicItemResponse::class, name = "MUSIC"),
    JsonSubTypes.Type(value = LocationItemResponse::class, name = "LOCATION")
)
interface PollItemResponse {
    val itemId: Long
    val voteCount: Int
    @get:JsonProperty("isVoted")
    val isVoted: Boolean
    val voters: List<PollVoterResponse>?
}

data class PollVoterResponse(
    val userId: Long,
    val name: String,
    val profileImageUrl: String? = null,
    val position: String? = null,
    val userPublicId: UUID? = null
)

data class TextItemResponse(
    override val itemId: Long,
    override val voteCount: Int,
    @get:JsonProperty("isVoted")
    override val isVoted: Boolean,
    override val voters: List<PollVoterResponse>? = null,
    val content: String
) : PollItemResponse

data class MusicItemResponse(
    override val itemId: Long,
    override val voteCount: Int,
    @get:JsonProperty("isVoted")
    override val isVoted: Boolean,
    override val voters: List<PollVoterResponse>? = null,
    val title: String,
    val artist: String,
    val previewUrl: String?
) : PollItemResponse

data class LocationItemResponse(
    override val itemId: Long,
    override val voteCount: Int,
    @get:JsonProperty("isVoted")
    override val isVoted: Boolean,
    override val voters: List<PollVoterResponse>? = null,
    val location: String,
    val locationId: Long? = null,
    val locationName: String? = null,
    val roadAddress: String? = null,
    val latitude: BigDecimal? = null,
    val longitude: BigDecimal? = null,
    val mapUrl: String? = null,
    val phone: String? = null,
    val kakaoPlaceId: String? = null,
    val jibunAddress: String? = null
) : PollItemResponse