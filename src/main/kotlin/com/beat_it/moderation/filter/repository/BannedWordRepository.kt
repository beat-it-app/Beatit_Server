package com.beat_it.moderation.filter.repository

import com.beat_it.moderation.filter.entity.BannedWords
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface BannedWordRepository : JpaRepository<BannedWords, Long>
