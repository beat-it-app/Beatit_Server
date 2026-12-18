package com.beat_it.cal.dto

import java.util.UUID
import java.time.OffsetDateTime

data class ScheduleMusicResponse(
    val scheduleMusicId: Long,
    val musicTitle: String?,
    val musicArtist: String?,
    val musicPreviewUrl: String?
)

data class ScheduleFileResponse(
    val fileId: Long,
    val originalFileName: String,
    val cdnUrl: String
)

data class ScheduleDetailResponse(
    val scheduleId: Long,
    val teamId: Long,
    val userId: Long,
    val locationId: Long?,
    val title: String,
    val content: String?,
    val startsAt: OffsetDateTime,
    val endsAt: OffsetDateTime,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime,
    val participants: List<ParticipantResponse>,
    val files: List<ScheduleFileResponse>,
    val musics: List<ScheduleMusicResponse>,
    val writerName: String = "알 수 없음",
    val writerProfileImageUrl: String? = null,
    val writerPublicId: UUID? = null
)

data class ParticipantResponse(
    val scheduleParticipantId: Long,
    val userId: Long,
    val name: String = "알 수 없음",
    val profileImageUrl: String? = null,
    val userPublicId: UUID? = null
)