package com.beat_it.moderation.filter

/**
 * 이 어노테이션이 붙은 문자열 필드는 저장(INSERT)·수정(UPDATE) 직전에 금칙어가 *로 마스킹됩니다.
 * 엔티티 클래스에 @EntityListeners(ProfanityMaskListener::class)도 함께 붙여야 동작합니다.
 */
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class Masked
