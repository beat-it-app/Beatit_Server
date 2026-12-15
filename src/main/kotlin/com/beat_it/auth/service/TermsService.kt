package com.beat_it.auth.service

import com.beat_it.auth.dto.TermsAgreementRequest
import com.beat_it.auth.entity.Users
import com.beat_it.auth.repository.UserRepository
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TermsService(
    private val userRepository: UserRepository,
    @Value("\${terms.current-version}") val currentVersion: String
) {

    fun validateRequest(termsAgreed: Boolean, ageConfirmed: Boolean, termsVersion: String?) {
        if (!termsAgreed || !ageConfirmed) {
            throw BusinessException(ErrorCode.TERMS_NOT_AGREED)
        }
        if (termsVersion != currentVersion) {
            throw BusinessException(ErrorCode.INVALID_TERMS_VERSION)
        }
    }

    @Transactional
    fun agree(userId: Long, request: TermsAgreementRequest) {
        validateRequest(request.termsAgreed, request.ageConfirmed, request.termsVersion)
        val user = userRepository.findById(userId)
            .orElseThrow { BusinessException(ErrorCode.USER_NOT_FOUND) }
        user.agreeTerms(currentVersion)
    }

    fun requiresAgreement(user: Users): Boolean = !user.hasAgreedTerms(currentVersion)

    fun validateAgreed(user: Users) {
        if (requiresAgreement(user)) {
            throw BusinessException(ErrorCode.TERMS_AGREEMENT_REQUIRED)
        }
    }
}
