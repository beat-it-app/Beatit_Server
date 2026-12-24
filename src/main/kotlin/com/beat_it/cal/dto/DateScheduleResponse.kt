package com.beat_it.cal.dto

import java.util.UUID
import java.time.OffsetDateTime

data class DateSchedulesResponse(
    val items: List<DateSchedule>
)

data class DateSchedule(
    val scheduleId: Long,
    val title: String,
    val content: String,
    val startsAt: OffsetDateTime,
    val endsAt: OffsetDateTime,
    val locationId: Long?,
    val participants: List<ScheduleParticipantProfileResponse>,
    val writerName: String = "알 수 없음",
    val writerProfileImageUrl: String? = null,
    val writerPublicId: UUID? = null
)

data class ScheduleParticipantProfileResponse(
    val userId: Long,
    val name: String,
    val profileImageUrl: String?,
    val userPublicId: UUID? = null
)