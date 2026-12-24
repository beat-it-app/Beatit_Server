package com.beat_it.moderation.block.repository

import com.beat_it.moderation.block.entity.Blocks
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface BlockRepository : JpaRepository<Blocks, Long> {

    fun existsByBlockerIdAndBlockedUserId(blockerId: Long, blockedUserId: Long): Boolean

    fun findByBlockerIdAndBlockedUserId(blockerId: Long, blockedUserId: Long): Blocks?

    fun findAllByBlockerIdOrderByCreatedAtDesc(blockerId: Long): List<Blocks>

    @Query("SELECT b.blockedUserId FROM Blocks b WHERE b.blockerId = :blockerId")
    fun findBlockedUserIds(@Param("blockerId") blockerId: Long): List<Long>

    @Query("SELECT b.blockerId FROM Blocks b WHERE b.blockedUserId = :blockedUserId")
    fun findBlockerIds(@Param("blockedUserId") blockedUserId: Long): List<Long>

    @Modifying
    @Query("DELETE FROM Blocks b WHERE b.blockerId = :userId OR b.blockedUserId = :userId")
    fun deleteAllByUserId(@Param("userId") userId: Long): Int
}
