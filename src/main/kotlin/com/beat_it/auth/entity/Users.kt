package com.beat_it.auth.entity

import com.beat_it.global.entity.BaseCreatedTimeEntity
import com.beat_it.auth.entity.enum.AccountStatus
import com.beat_it.auth.entity.enum.Role
import jakarta.persistence.*
import org.hibernate.annotations.ColumnDefault
import java.time.OffsetDateTime
import java.util.UUID

@Entity
@Table(name = "users")
class Users (
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    val userId: Long? = null,

    @Column(name = "public_id", nullable = false, unique = true)
    val publicId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var role: Role,

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false)
    var accountStatus: AccountStatus,

    @Column(name = "withdrawn_at")
    var withdrawnAt: OffsetDateTime? = null,

    @Column(name = "current_team_id")
    var currentTeamId: Long? = null,

    @ColumnDefault("false")
    @Column(name = "terms_agreed", nullable = false)
    var termsAgreed: Boolean = false,

    @ColumnDefault("false")
    @Column(name = "age_confirmed", nullable = false)
    var ageConfirmed: Boolean = false,

    @Column(name = "terms_version", length = 20)
    var termsVersion: String? = null,

    @Column(name = "terms_agreed_at")
    var termsAgreedAt: OffsetDateTime? = null
    
) : BaseCreatedTimeEntity() {
    companion object {
        fun createNewUser(
            role: Role,
            accountStatus: AccountStatus
        ): Users {
            return Users(
                role = role,
                accountStatus = accountStatus
            )
        }
    }

    fun updateCurrentTeam(teamId: Long?) {
        this.currentTeamId = teamId
    }

    fun withdraw() {
        this.accountStatus = AccountStatus.WITHDRAWN
        this.withdrawnAt = OffsetDateTime.now()
    }

    fun agreeTerms(version: String) {
        this.termsAgreed = true
        this.ageConfirmed = true
        this.termsVersion = version
        this.termsAgreedAt = OffsetDateTime.now()
    }

    fun hasAgreedTerms(currentVersion: String): Boolean {
        return termsAgreed && ageConfirmed && termsVersion == currentVersion
    }

    fun restore() {
        this.accountStatus = AccountStatus.ACTIVE
        this.withdrawnAt = null
    }
}