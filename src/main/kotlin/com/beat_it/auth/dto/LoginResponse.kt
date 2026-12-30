package com.beat_it.auth.dto

import com.beat_it.auth.entity.enum.Role
import com.beat_it.auth.entity.enum.SocialProvider
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema

data class LoginResponse(
    val userId: Long?,
    val role: Role,
    @get:JsonProperty("isCreatedProfile")
    val isCreatedProfile: Boolean,
    val requiresTermsAgreement: Boolean,
    val socialProvider: SocialProvider? = null
)


