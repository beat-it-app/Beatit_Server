package com.beat_it.moderation.block.controller

import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.global.response.BasicResponse
import com.beat_it.moderation.block.dto.BlockedUserResponse
import com.beat_it.moderation.block.service.BlockService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*
import java.util.UUID

@Tag(name = "10-2. BLOCK API", description = "사용자 차단")
@RestController
@RequestMapping("/blocks")
@SecurityRequirement(name = "JWT AUTH")
class BlockController(
    private val blockService: BlockService
) {
    @Operation(
        summary = "사용자 차단",
        description = "같은 팀 멤버를 차단합니다. 차단한 사용자의 콘텐츠는 보이지 않고, 그 사용자로 인한 알림도 받지 않습니다."
    )
    @PostMapping("/{blockedUserPublicId}")
    fun block(
        @AuthenticationPrincipal userDetails: UserDetails,
        @PathVariable blockedUserPublicId: UUID
    ): ResponseEntity<BasicResponse<Nothing>> {
        blockService.block(extractUserId(userDetails), blockedUserPublicId)
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(BasicResponse.success(HttpStatus.CREATED, "차단되었습니다."))
    }

    @Operation(summary = "차단한 사용자 목록", description = "마이페이지 차단 목록 (최근 차단 순)")
    @GetMapping
    fun getBlockedUsers(
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<BasicResponse<List<BlockedUserResponse>>> {
        val data = blockService.getBlockedUsers(extractUserId(userDetails))
        return ResponseEntity.ok(BasicResponse.success(data, HttpStatus.OK, "차단한 사용자 목록 조회에 성공했습니다."))
    }

    @Operation(summary = "차단 해제", description = "차단을 해제하면 숨겼던 콘텐츠와 알림이 다시 보입니다.")
    @DeleteMapping("/{blockedUserPublicId}")
    fun unblock(
        @AuthenticationPrincipal userDetails: UserDetails,
        @PathVariable blockedUserPublicId: UUID
    ): ResponseEntity<BasicResponse<Nothing>> {
        blockService.unblock(extractUserId(userDetails), blockedUserPublicId)
        return ResponseEntity.ok(BasicResponse.success(HttpStatus.OK, "차단이 해제되었습니다."))
    }

    private fun extractUserId(userDetails: UserDetails): Long =
        userDetails.username.toLongOrNull() ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
}
