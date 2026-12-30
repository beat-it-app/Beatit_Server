package com.beat_it.moderation.block.entity

import com.beat_it.global.entity.BaseCreatedTimeEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "blocks",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_block_blocker_blocked", columnNames = ["blocker_id", "blocked_user_id"])
    ],
    indexes = [
        Index(name = "idx_block_blocked_user_id", columnList = "blocked_user_id")
    ]
)
class Blocks(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "block_id")
    val blockId: Long? = null,

    @Column(name = "blocker_id", nullable = false)
    val blockerId: Long,

    @Column(name = "blocked_user_id", nullable = false)
    val blockedUserId: Long

) : BaseCreatedTimeEntity()
