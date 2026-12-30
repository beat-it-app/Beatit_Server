package com.beat_it.moderation.filter.service

import com.beat_it.moderation.filter.entity.BannedWords
import com.beat_it.moderation.filter.repository.BannedWordRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

/**
 * 금칙어 필터.
 * - mask(): 금칙어를 같은 길이의 *로 바꿉니다. (예: "이 시발" → "이 **")
 * - containsBannedWord(): 금칙어 포함 여부 (이름 검증용)
 *
 * 우회 대응: 글자 사이의 숫자·특수문자는 무시하고 비교합니다. (예: "시.발", "씨1발", "f.u.c.k")
 *          세 글자 이상 금칙어는 띄어쓰기도 무시합니다. (예: "개 새 끼")
 * 영어 금칙어는 단어 앞부분에서만 잡습니다. (예: "class" 안의 "ass" 같은 오탐 방지)
 * 금칙어 목록은 메모리에 캐시하고, 10분마다 DB에서 다시 읽습니다.
 */
@Service
class ProfanityFilterService(
    private val bannedWordRepository: BannedWordRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Volatile
    private var bannedWords: List<String> = emptyList()

    private val allowedWords: List<String> = BannedWordSeed.ALLOWED.map(::normalize)

    @EventListener(ApplicationReadyEvent::class)
    fun initialize() {
        if (bannedWordRepository.count() == 0L) {
            bannedWordRepository.saveAll(BannedWordSeed.WORDS.distinct().map { BannedWords(word = it) })
            log.info("[ProfanityFilter] 금칙어 초기 데이터 {}개 저장", BannedWordSeed.WORDS.size)
        }
        reload()
    }

    @Scheduled(fixedDelay = RELOAD_INTERVAL_MS, initialDelay = RELOAD_INTERVAL_MS)
    fun reload() {
        bannedWords = bannedWordRepository.findAll()
            .map { normalize(it.word) }
            .filter { it.isNotEmpty() }
            .distinct()
        log.info("[ProfanityFilter] 금칙어 {}개 로드", bannedWords.size)
    }

    fun mask(text: String): String {
        val matches = findMatches(text, firstOnly = false)
        if (matches.isEmpty()) return text

        val chars = text.toCharArray()
        for (range in matches) {
            for (i in range) {
                if (!chars[i].isWhitespace()) chars[i] = MASK_CHAR
            }
        }
        return String(chars)
    }

    fun containsBannedWord(text: String): Boolean =
        findMatches(text, firstOnly = true).isNotEmpty()

    private fun findMatches(text: String, firstOnly: Boolean): List<IntRange> {
        val words = bannedWords
        if (words.isEmpty() || text.isEmpty()) return emptyList()

        val normalized = StringBuilder(text.length)
        val origin = IntArray(text.length)
        for (i in text.indices) {
            val c = text[i]
            if (c.isLetter()) {
                origin[normalized.length] = i
                normalized.append(c.lowercaseChar())
            }
        }
        if (normalized.isEmpty()) return emptyList()
        val target = normalized.toString()

        val allowedRanges = findOccurrences(target, allowedWords)
        val result = mutableListOf<IntRange>()

        for (word in words) {
            var from = 0
            while (true) {
                val start = target.indexOf(word, from)
                if (start < 0) break
                from = start + 1

                val end = start + word.length - 1
                val originStart = origin[start]
                val originEnd = origin[end]

                if (originEnd - originStart + 1 > word.length * MAX_SPAN_RATIO) continue
                if (word.length <= 2 && (originStart..originEnd).any { text[it].isWhitespace() }) continue
                if (word.isAsciiWord() && originStart > 0 && text[originStart - 1].isAsciiLetter()) continue
                if (allowedRanges.any { start >= it.first && end <= it.last }) continue

                result += originStart..originEnd
                if (firstOnly) return result
            }
        }
        return result
    }

    private fun findOccurrences(target: String, words: List<String>): List<IntRange> =
        words.flatMap { word ->
            generateSequence(target.indexOf(word)) { prev -> target.indexOf(word, prev + 1).takeIf { it >= 0 } }
                .takeWhile { it >= 0 }
                .map { it until it + word.length }
                .toList()
        }

    private fun normalize(word: String): String =
        word.filter { it.isLetter() }.lowercase()

    private fun String.isAsciiWord(): Boolean = all { it in 'a'..'z' }

    private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'

    companion object {
        private const val MASK_CHAR = '*'
        private const val MAX_SPAN_RATIO = 3
        private const val RELOAD_INTERVAL_MS = 10 * 60 * 1000L
    }
}
