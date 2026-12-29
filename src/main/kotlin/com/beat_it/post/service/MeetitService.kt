package com.beat_it.post.service

import com.beat_it.auth.service.UserService
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.moderation.block.service.BlockService
import com.beat_it.post.dto.meetit.*
import com.beat_it.post.entity.meetit.Meetit
import com.beat_it.post.entity.meetit.MeetitParticipant
import com.beat_it.post.entity.meetit.MeetitResponse
import com.beat_it.post.repository.meetit.MeetitParticipantRepository
import com.beat_it.post.repository.meetit.MeetitRepository
import com.beat_it.post.repository.meetit.MeetitResponseRepository
import com.beat_it.team.repository.TeamMembershipRepository
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.beat_it.notification.event.NotificationEvent
import com.beat_it.notification.template.NotificationTemplate
import com.beat_it.team.service.TeamService
import org.springframework.context.ApplicationEventPublisher
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

@Service
class MeetitService(
    private val userService: UserService,
    private val blockService: BlockService,
    private val meetitRepository: MeetitRepository,
    private val meetitParticipantRepository: MeetitParticipantRepository,
    private val meetitResponseRepository: MeetitResponseRepository,
    private val teamMembershipRepository: TeamMembershipRepository,
    private val objectMapper: ObjectMapper,
    private val teamService: TeamService,
    private val eventPublisher: ApplicationEventPublisher
) {

    @Transactional
    fun createMeetit(userId: Long, request: MeetitCreateRequest) {
        if (request.participantUserIds.size < 2) {
            throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
        }
        if (request.candidateDates.isEmpty()) {
            throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
        }
        request.candidateDates.forEach { dateStr ->
            runCatching { LocalDate.parse(dateStr) }
                .getOrElse { throw BusinessException(ErrorCode.INVALID_INPUT_VALUE) }
        }
        if (!request.dateOnly) {
            if (request.startTime == null || request.endTime == null) {
                throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
            }
            validateTime30MinInterval(request.startTime)
            validateTime30MinInterval(request.endTime)
        } else {
            if (request.startTime != null || request.endTime != null) {
                throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
            }
        }

        val teamId = userService.getCurrentTeamId(userId)

        val activeMemberships = teamMembershipRepository.findAllActiveByTeamIdAndUserIdIn(
            teamId = teamId,
            userIds = request.participantUserIds
        )
        val activeMemberUserIds = activeMemberships.map { it.userId }.toSet()
        if (activeMemberUserIds.size != request.participantUserIds.distinct().size) {
            throw BusinessException(ErrorCode.INVALID_TEAM_PARTICIPANTS)
        }

        val meetit = Meetit(
            userId = userId,
            teamId = teamId,
            title = request.title,
            candidateDates = objectMapper.writeValueAsString(request.candidateDates),
            startTime = if (request.dateOnly) null else request.startTime,
            endTime = if (request.dateOnly) null else request.endTime,
            dateOnly = request.dateOnly,
            totalInvitedCount = request.participantUserIds.size
        )
        val savedMeetit = meetitRepository.save(meetit)

        val profiles = userService.getUserProfiles(request.participantUserIds)
        val profileMap = profiles.associateBy { it.userId }

        val participants = request.participantUserIds.map { participantUserId ->
            val profileName = profileMap[participantUserId]?.name ?: "알 수 없음"
            MeetitParticipant(
                meetit = savedMeetit,
                userId = participantUserId,
                name = profileName
            )
        }
        meetitParticipantRepository.saveAll(participants)

        val targets = request.participantUserIds.filter { it != userId }
        if (targets.isNotEmpty()) {
            val teamName = teamService.getTeamName(teamId)
            eventPublisher.publishEvent(
                NotificationEvent(
                    targetUserIds = targets,
                    teamId = teamId,
                    senderId = userId,
                    message = NotificationTemplate.meetitCreated(
                        teamName = teamName,
                        meetitTitle = savedMeetit.title,
                        meetitId = savedMeetit.meetitId
                    )
                )
            )
        }
    }

    @Transactional(readOnly = true)
    fun getMeetitList(userId: Long, page: Int = 0, size: Int = 10): MeetitListResponse {
        val teamId = userService.getCurrentTeamId(userId)
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val excludedUserIds = blockService.getExcludedUserIds(userId)
        val meetitsPage = meetitRepository.findByTeamIdAndUserIdNotIn(teamId, excludedUserIds, pageable)

        val writerProfiles = userService.getUserProfiles(meetitsPage.content.map { it.userId }.distinct())
            .associateBy { it.userId }

        val meetitList = meetitsPage.content.map { meetit ->
            val meetitId = meetit.meetitId!!
            val participants = meetitParticipantRepository.findByMeetitMeetitId(meetitId)
            val myParticipant = participants.find { it.userId == userId }

            val responses = meetitResponseRepository.findByMeetitMeetitId(meetitId)
            val respondedParticipantIds = responses.map { it.meetitParticipant.meetitParticipantId }.toSet()

            val myResponseStatus = when {
                myParticipant == null -> MyResponseStatus.NOT_PARTICIPANT
                respondedParticipantIds.contains(myParticipant.meetitParticipantId) -> MyResponseStatus.RESPONDED
                else -> MyResponseStatus.NOT_RESPONDED
            }

            val respondedCount = respondedParticipantIds.size

            MeetitListItemResponse(
                meetitId = meetitId,
                title = meetit.title,
                writerName = writerProfiles[meetit.userId]?.name ?: "알 수 없음",
                totalInvitedCount = meetit.totalInvitedCount,
                respondedCount = respondedCount,
                myResponseStatus = myResponseStatus,
                dateOnly = meetit.dateOnly
            )
        }

        return MeetitListResponse(
            meetitList = meetitList,
            totalCount = meetitsPage.totalElements.toInt(),
            hasNext = meetitsPage.hasNext()
        )
    }

    @Transactional(readOnly = true)
    fun getMeetitDetail(userId: Long, meetitId: Long, filter: String, userIds: List<Long>?): MeetitDetailResponse {
        val meetit = meetitRepository.findById(meetitId)
            .orElseThrow { BusinessException(ErrorCode.RESOURCE_NOT_FOUND) }

        val teamId = userService.getCurrentTeamId(userId)
        if (meetit.teamId != teamId) {
            throw BusinessException(ErrorCode.MEETIT_TEAM_MISMATCH)
        }

        val participants = meetitParticipantRepository.findByMeetitMeetitId(meetitId)
        val responses = meetitResponseRepository.findByMeetitMeetitId(meetitId)
        val respondedParticipantIds = responses.map { it.meetitParticipant.meetitParticipantId }.toSet()

        val participantUserIds = participants.map { it.userId }
        val profilesMap = userService.getUserProfiles(participantUserIds).associateBy { it.userId }

        val participantsInfo = participants.map { p ->
            val profile = profilesMap[p.userId]
            val isResponded = respondedParticipantIds.contains(p.meetitParticipantId)
            MeetitParticipantInfoResponse(
                userId = p.userId,
                name = profile?.name ?: "알 수 없음",
                isResponded = isResponded,
                userPublicId = profile?.userPublicId
            )
        }

        val candidateDates = objectMapper.readValue<List<String>>(meetit.candidateDates)
        val validSlotDateTimes = generateValidSlotDateTimes(
            candidateDates = candidateDates,
            dateOnly = meetit.dateOnly,
            startTime = meetit.startTime,
            endTime = meetit.endTime
        )

        val systemZone = ZoneId.systemDefault()
        val allSlotStartToUsers = linkedMapOf<OffsetDateTime, MutableList<Long>>()

        for (localDateTime in validSlotDateTimes) {
            val offsetTime = localDateTime.atZone(systemZone).toOffsetDateTime()
            allSlotStartToUsers[offsetTime] = mutableListOf()
        }

        val responseCandidateDates = validSlotDateTimes
            .map { it.toLocalDate().toString() }
            .distinct()

        for (resp in responses) {
            val respInstant = resp.slotStartTime.toInstant()
            val matchedSlot = allSlotStartToUsers.keys.find { it.toInstant() == respInstant }
            if (matchedSlot != null) {
                allSlotStartToUsers[matchedSlot]?.add(resp.meetitParticipant.userId)
            }
        }

        val allTimetableGrid = allSlotStartToUsers.map { (slotTime, userIds) ->
            MeetitGridSlotResponse(slotStartTime = slotTime, availableUserIds = userIds)
        }.sortedBy { it.slotStartTime }

        val totalCount = participants.size
        val maxOverlappingCount = allTimetableGrid.maxOfOrNull { it.availableUserIds.size } ?: 0

        val entireMemberOptimalSlots = findOptimalIntervals(allTimetableGrid, totalCount, meetit.dateOnly)
        val maxMemberOptimalSlots = findOptimalIntervals(allTimetableGrid, maxOverlappingCount, meetit.dateOnly)

        val timetableGrid = if (userIds != null && userIds.isNotEmpty()) {
            allTimetableGrid.map { slot ->
                MeetitGridSlotResponse(
                    slotStartTime = slot.slotStartTime,
                    availableUserIds = slot.availableUserIds.filter { userIds.contains(it) }
                )
            }
        } else if (filter == "OPTIMAL") {
            allTimetableGrid.map { slot ->
                MeetitGridSlotResponse(
                    slotStartTime = slot.slotStartTime,
                    availableUserIds = if (slot.availableUserIds.size >= maxOverlappingCount && maxOverlappingCount > 0) {
                        slot.availableUserIds
                    } else {
                        emptyList()
                    }
                )
            }
        } else {
            allTimetableGrid
        }

        val isParticipant = participantUserIds.contains(userId)

        return MeetitDetailResponse(
            meetitId = meetit.meetitId!!,
            title = meetit.title,
            creatorId = meetit.userId,
            startTime = meetit.startTime?.let { formatTime(it) },
            endTime = meetit.endTime?.let { formatTime(it) },
            dateOnly = meetit.dateOnly,
            candidateDates = responseCandidateDates,
            totalInvitedCount = totalCount,
            respondedCount = respondedParticipantIds.size,
            isParticipant = isParticipant,
            participants = participantsInfo,
            entireMemberOptimalSlots = entireMemberOptimalSlots,
            maxMemberOptimalSlots = maxMemberOptimalSlots,
            maxOverlappingCount = maxOverlappingCount,
            timetableGrid = timetableGrid
        )
    }

    @Transactional
    fun respondMeetit(userId: Long, meetitId: Long, request: MeetitSubmissionRequest) {
        val participant = meetitParticipantRepository.findByMeetitMeetitIdAndUserId(meetitId, userId)
            ?: throw BusinessException(ErrorCode.MEETIT_NOT_PARTICIPANT)

        val meetit = participant.meetit
        val candidateDates = objectMapper.readValue<List<String>>(meetit.candidateDates)
        val validSlots = generateValidSlotDateTimes(
            candidateDates = candidateDates,
            dateOnly = meetit.dateOnly,
            startTime = meetit.startTime,
            endTime = meetit.endTime
        ).toSet()

        val systemZone = ZoneId.systemDefault()

        for (localDateTime in request.slotStartTimes) {
            if (!validSlots.contains(localDateTime)) {
                throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
            }
        }

        val previouslyRespondedCount = meetitResponseRepository.findByMeetitMeetitId(meetitId)
            .map { it.meetitParticipant.meetitParticipantId }.distinct().size

        meetitResponseRepository.deleteByMeetitParticipantMeetitParticipantId(participant.meetitParticipantId!!)
        meetitResponseRepository.flush()

        val newResponses = request.slotStartTimes.distinct().map { localDateTime ->
            MeetitResponse(
                meetit = meetit,
                meetitParticipant = participant,
                slotStartTime = localDateTime.atZone(systemZone).toOffsetDateTime()
            )
        }
        meetitResponseRepository.saveAll(newResponses)

        val allParticipants = meetitParticipantRepository.findByMeetitMeetitId(meetitId)
        val newlyRespondedCount = meetitResponseRepository.findByMeetitMeetitId(meetitId)
            .map { it.meetitParticipant.meetitParticipantId }.distinct().size

        if (allParticipants.isNotEmpty() &&
            previouslyRespondedCount < allParticipants.size &&
            newlyRespondedCount >= allParticipants.size
        ) {
            val teamName = teamService.getTeamName(meetit.teamId)
            eventPublisher.publishEvent(
                NotificationEvent(
                    targetUserId = meetit.userId,
                    teamId = meetit.teamId,
                    message = NotificationTemplate.meetitCompleted(
                        teamName = teamName,
                        meetitTitle = meetit.title,
                        meetitId = meetit.meetitId
                    )
                )
            )
        }
    }

    @Transactional
    fun deleteMeetit(userId: Long, meetitId: Long) {
        val meetit = meetitRepository.findById(meetitId)
            .orElseThrow { BusinessException(ErrorCode.RESOURCE_NOT_FOUND) }

        val teamId = userService.getCurrentTeamId(userId)
        if (meetit.teamId != teamId) {
            throw BusinessException(ErrorCode.MEETIT_TEAM_MISMATCH)
        }

        if (meetit.userId != userId) {
            throw BusinessException(ErrorCode.MEETIT_NO_DELETE_PERMISSION)
        }

        meetitResponseRepository.deleteByMeetitMeetitId(meetitId)
        meetitRepository.delete(meetit)
    }

    private fun findOptimalIntervals(
        grid: List<MeetitGridSlotResponse>,
        threshold: Int,
        dateOnly: Boolean
    ): List<MeetitOptimalSlotResponse> {
        if (threshold <= 0) return emptyList()
        val result = mutableListOf<MeetitOptimalSlotResponse>()

        val slotsByDate = grid.filter { it.availableUserIds.size >= threshold }
            .groupBy { it.slotStartTime.toLocalDate() }

        for (slots in slotsByDate.values) {
            val sortedSlots = slots.sortedBy { it.slotStartTime }
            if (sortedSlots.isEmpty()) continue

            if (dateOnly) {
                val start = sortedSlots.first().slotStartTime
                result.add(
                    MeetitOptimalSlotResponse(
                        startDateTime = start,
                        endDateTime = start.plusDays(1)
                    )
                )
                continue
            }

            var intervalStart = sortedSlots.first().slotStartTime
            var expectedNext = intervalStart.plusMinutes(30)

            for (i in 1 until sortedSlots.size) {
                val slot = sortedSlots[i]
                if (slot.slotStartTime.isEqual(expectedNext)) {
                    expectedNext = slot.slotStartTime.plusMinutes(30)
                } else {
                    result.add(
                        MeetitOptimalSlotResponse(
                            startDateTime = intervalStart,
                            endDateTime = expectedNext
                        )
                    )
                    intervalStart = slot.slotStartTime
                    expectedNext = intervalStart.plusMinutes(30)
                }
            }
            result.add(
                MeetitOptimalSlotResponse(
                    startDateTime = intervalStart,
                    endDateTime = expectedNext
                )
            )
        }
        return result.sortedBy { it.startDateTime }
    }

    private fun generateValidSlotDateTimes(
        candidateDates: List<String>,
        dateOnly: Boolean,
        startTime: LocalTime?,
        endTime: LocalTime?
    ): List<LocalDateTime> {
        val slots = sortedSetOf<LocalDateTime>()

        for (dateStr in candidateDates) {
            val date = runCatching { LocalDate.parse(dateStr) }
                .getOrElse { throw BusinessException(ErrorCode.INVALID_INPUT_VALUE) }

            if (dateOnly) {
                slots.add(date.atTime(LocalTime.MIN))
            } else {
                val start = startTime ?: throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
                val end = endTime ?: throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)

                var current = date.atTime(start)
                val endDateTime = if (end.isAfter(start)) {
                    date.atTime(end)
                } else {
                    date.plusDays(1).atTime(end)
                }

                while (current.isBefore(endDateTime)) {
                    slots.add(current)
                    current = current.plusMinutes(30)
                }
            }
        }

        return slots.toList()
    }

    private fun validateTime30MinInterval(time: LocalTime) {
        if (time.minute % 30 != 0 || time.second != 0 || time.nano != 0) {
            throw BusinessException(ErrorCode.INVALID_INPUT_VALUE)
        }
    }

    private fun formatTime(time: LocalTime): String {
        return time.toString().substring(0, 5)
    }
}