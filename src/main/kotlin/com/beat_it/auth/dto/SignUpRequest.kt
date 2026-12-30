package com.beat_it.auth.dto

import io.swagger.v3.oas.annotations.media.Schema

data class SignUpRequest (
    @Schema(description = "유저 아이디", example = "user1")
    val identifier: String,

    @Schema(description = "비밀번호", example = "password123!")
    val password: String,

    @Schema(description = "사용자 이메일", example = "user@example.com")
    val email: String,

    @Schema(description = "이용약관 동의 여부", example = "true")
    val termsAgreed: Boolean = false,

    @Schema(description = "만 14세 이상 확인 여부", example = "true")
    val ageConfirmed: Boolean = false,

    @Schema(description = "동의한 이용약관 버전", example = "v1.2.0")
    val termsVersion: String? = null
)