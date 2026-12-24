package com.beat_it.cal.entity

import jakarta.persistence.EntityListeners
import com.beat_it.moderation.filter.Masked
import com.beat_it.moderation.filter.ProfanityMaskListener
import com.beat_it.global.entity.BaseUpdatedTimeEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "schedules")
@EntityListeners(ProfanityMaskListener::class)
class Schedule(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "schedule_id")
    val scheduleId: Long? = null,

    @Column(name = "team_id", nullable = false)
    val teamId: Long,

    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Column(nullable = false, length = 200)
    @Masked
    var title: String,

    @Column(name = "starts_at")
    var startsAt: OffsetDateTime,

    @Column(name = "ends_at")
    var endsAt: OffsetDateTime,

    @Column(name = "location_id")
    var locationId: Long? = null,

    @Column(length = 500)
    @Masked
    var content: String? = null

) : BaseUpdatedTimeEntity() {

    @OneToMany(mappedBy = "schedule", cascade = [CascadeType.ALL], orphanRemoval = true)
    val participants: MutableList<ScheduleParticipant> = mutableListOf()

    // TODO: S3 연동 후 File 엔티티와 연관관계 매핑 (1:N)
    @OneToMany(mappedBy = "schedule", cascade = [CascadeType.ALL], orphanRemoval = true)
    val files: MutableList<ScheduleFile> = mutableListOf()

    @OneToMany(mappedBy = "schedule", cascade = [CascadeType.ALL], orphanRemoval = true)
    val musics: MutableList<ScheduleMusic> = mutableListOf()

    fun addParticipant(participantUserId: Long) {
        val participant = ScheduleParticipant(
            schedule = this,
            userId = participantUserId
        )
        this.participants.add(participant)
    }

    fun addFile(originalFileName: String, storageKey: String, cdnUrl: String) {
        val scheduleFile = ScheduleFile(
            schedule = this,
            originalFileName = originalFileName,
            storageKey = storageKey,
            cdnUrl = cdnUrl
        )
        this.files.add(scheduleFile)
    }

    fun addMusic(musicTitle: String?, musicArtist: String?, musicPreviewUrl: String?) {
        val scheduleMusic = ScheduleMusic(
            schedule = this,
            musicTitle = musicTitle,
            musicArtist = musicArtist,
            musicPreviewUrl = musicPreviewUrl
        )
        this.musics.add(scheduleMusic)
    }

    fun update(
        title: String,
        content: String?,
        locationId: Long?,
        startsAt: OffsetDateTime,
        endsAt: OffsetDateTime
    ) {
        this.title = title
        this.content = content
        this.locationId = locationId
        this.startsAt = startsAt
        this.endsAt = endsAt
        this.updateTimestamp()
    }

    fun isParticipantsSame(targetIds: List<Long>): Boolean {
        val currentIds = this.participants.map { it.userId }.sorted()
        val newIds = targetIds.sorted()
        return currentIds == newIds
    }
}