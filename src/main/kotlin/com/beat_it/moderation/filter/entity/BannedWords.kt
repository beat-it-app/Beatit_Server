package com.beat_it.moderation.filter.entity

import com.beat_it.global.entity.BaseCreatedTimeEntity
import jakarta.persistence.*

@Entity
@Table(name = "banned_words")
class BannedWords(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "banned_word_id")
    val bannedWordId: Long? = null,

    @Column(nullable = false, unique = true, length = 50)
    val word: String
) : BaseCreatedTimeEntity()
