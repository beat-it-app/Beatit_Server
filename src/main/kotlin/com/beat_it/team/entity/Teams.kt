package com.beat_it.team.entity

import com.beat_it.moderation.filter.Masked
import com.beat_it.moderation.filter.ProfanityMaskListener
import com.beat_it.global.entity.BaseDeletedTimeEntity
import com.beat_it.team.entity.enum.TeamType
import jakarta.persistence.*
import org.hibernate.annotations.SQLDelete
import org.hibernate.annotations.SQLRestriction
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "teams")
@SQLDelete(sql = "UPDATE teams SET deleted_at = CURRENT_TIMESTAMP WHERE team_id = ?")
@SQLRestriction("deleted_at IS NULL")
@EntityListeners(ProfanityMaskListener::class)
class Teams(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "team_id", nullable = false)
    val teamId: Long? = null,

    @Column(name = "public_id", nullable = false, unique = true)
    val publicId: UUID = UUID.randomUUID(),

    @Column(name = "team_image_url", nullable = true)
    var teamImageUrl: String? = null,

    @Column(name = "team_image_storage_key", length = 255)
    var teamImageStorageKey: String? = null,

    @Column(name = "name", length = 20, nullable = false)
    @Masked
    var teamName: String,

    @Column(name = "description", nullable = true)
    @Masked
    var description: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "team_type", nullable = false)
    var teamType: TeamType = TeamType.TEAM,

    @Column(name = "established_on", nullable = true)
    var establishedOn: LocalDate? = null,

    @Column(name = "invite_code", nullable = false, unique = true)
    val inviteCode: String,


) : BaseDeletedTimeEntity() {

    fun updateTeamDetail(
        teamName: String?,
        description: String?,
        establishedOn: LocalDate?,
        teamType: TeamType?,
    ) {
        teamName?.let { this.teamName = it }
        description?.let { this.description = it }
        establishedOn?.let { this.establishedOn = it }
        teamType?.let { this.teamType = it }
        this.updateTimestamp()
    }
}
