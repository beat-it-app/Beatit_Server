package com.beat_it.moderation.block.dto

import io.swagger.v3.oas.annotations.media.Schema

data class BlockCreateRequest(
    @Schema(description = "차단할 사용자의 userId", example = "45")
    val blockedUserId: Long
)
