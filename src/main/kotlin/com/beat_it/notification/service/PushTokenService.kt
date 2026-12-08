package com.beat_it.notification.service

import com.beat_it.notification.dto.PushTokenRegisterRequest
import com.beat_it.notification.dto.PushTokenResponse
import com.beat_it.notification.entity.PushTokens
import com.beat_it.notification.repository.PushTokenRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PushTokenService(
    private val pushTokenRepository: PushTokenRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun registerOrUpdateToken(userId: Long, request: PushTokenRegisterRequest): PushTokenResponse {
        val duplicateTokens = pushTokenRepository.findAllByPushTokenAndIsActiveTrue(request.pushToken)
            .filterNot { it.userId == userId && it.deviceId == request.deviceId }
        if (duplicateTokens.isNotEmpty()) {
            duplicateTokens.forEach { it.deactivate() }
            log.info(
                "동일 FCM 토큰의 기존 활성 레코드 {}건 비활성화 - newUserId: {}, deviceId: {}",
                duplicateTokens.size, userId, request.deviceId
            )
        }

        val existingToken = pushTokenRepository.findByDeviceIdAndUserId(request.deviceId, userId)

        val savedToken = if (existingToken != null) {
            existingToken.updateToken(
                token = request.pushToken,
                platform = request.platformType,
                version = request.appVersion
            )
            existingToken
        } else {
            val newToken = PushTokens(
                userId = userId,
                deviceId = request.deviceId,
                platformType = request.platformType,
                pushToken = request.pushToken,
                appVersion = request.appVersion,
                isActive = true
            )
            pushTokenRepository.save(newToken)
        }

        return PushTokenResponse(
            pushTokenId = savedToken.pushTokenId ?: 0L,
            deviceId = savedToken.deviceId,
            platformType = savedToken.platformType,
            isActive = savedToken.isActive
        )
    }

    @Transactional
    fun deactivateToken(userId: Long, deviceId: String): Boolean {
        val token = pushTokenRepository.findByDeviceIdAndUserId(deviceId, userId) ?: return false
        token.deactivate()
        log.info("푸시 토큰 비활성화 완료 - userId: {}, deviceId: {}", userId, deviceId)
        return true
    }

    @Transactional
    fun deactivateAllUserTokens(userId: Long) {
        val tokens = pushTokenRepository.findAllByUserIdAndIsActiveTrue(userId)
        tokens.forEach { it.deactivate() }
        log.info("사용자 전체 푸시 토큰 비활성화 완료 ({}건) - userId: {}", tokens.size, userId)
    }
}
