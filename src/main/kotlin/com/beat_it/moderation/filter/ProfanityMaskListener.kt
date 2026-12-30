package com.beat_it.moderation.filter

import com.beat_it.moderation.filter.service.ProfanityFilterService
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Component
import java.lang.reflect.Field
import java.util.concurrent.ConcurrentHashMap

@Component
class ProfanityMaskListener(
    @Lazy private val profanityFilterService: ProfanityFilterService
) {

    @PrePersist
    @PreUpdate
    fun maskFields(entity: Any) {
        for (field in maskedFields(entity.javaClass)) {
            val value = field.get(entity) as? String ?: continue
            val masked = profanityFilterService.mask(value)
            if (masked != value) {
                field.set(entity, masked)
            }
        }
    }

    companion object {
        private val fieldCache = ConcurrentHashMap<Class<*>, List<Field>>()

        private fun maskedFields(type: Class<*>): List<Field> =
            fieldCache.computeIfAbsent(type) {
                generateSequence(type) { it.superclass }
                    .takeWhile { it != Any::class.java }
                    .flatMap { it.declaredFields.asSequence() }
                    .filter { it.type == String::class.java && it.isAnnotationPresent(Masked::class.java) }
                    .onEach { it.isAccessible = true }
                    .toList()
            }
    }
}
