package com.beat_it.auth.controller

import com.beat_it.auth.dto.UserProfileDetailResponse
import com.beat_it.auth.service.UserProfileViewService
import com.beat_it.auth.service.UserService
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.global.response.BasicResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.util.UUID

@Tag(name = "1-2. USER API", description = "사용자 정보 관련 로직")
@RestController
@RequestMapping("/users")
class UserController (
    private val userService: UserService,
    private val userProfileViewService: UserProfileViewService
) {

    @Operation(
        summary = "사용자 프로필 조회",
        description = "채팅, 댓글, 투표자 등에서 프로필을 누르면 사용합니다. 현재 팀 멤버만 조회할 수 있으며, isBlocked로 차단 여부를 알 수 있습니다."
    )
    @GetMapping("/{userPublicId}")
    fun getProfile(
        @AuthenticationPrincipal userDetails: UserDetails,
        @PathVariable userPublicId: UUID
    ): ResponseEntity<BasicResponse<UserProfileDetailResponse>> {
        val userId = userDetails.username.toLongOrNull()
            ?: throw BusinessException(ErrorCode.UNAUTHORIZED)

        val data = userProfileViewService.getProfile(userId, userPublicId)

        return ResponseEntity.ok(BasicResponse.success(data, HttpStatus.OK, "사용자 프로필 조회에 성공했습니다."))
    }
    
    @Operation(summary = "프로필 생성하기")
    @PostMapping("/profile", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun createProfile(
        @AuthenticationPrincipal userDetails: UserDetails,
        @Parameter(description = "프로필 이름", example = "김빗잇") @RequestParam("name") name: String,
        @RequestPart(value = "profileImage", required = false) profileImage: MultipartFile?,
        @RequestParam(value = "defaultImageId", required = false) defaultImageId: Int?
    ): ResponseEntity<BasicResponse<Nothing>> {
        val userId = userDetails.username.toLongOrNull()
            ?: throw BusinessException(ErrorCode.UNAUTHORIZED)

        userService.createProfile(userId, name, profileImage, defaultImageId)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(BasicResponse.success(HttpStatus.CREATED, "프로필이 생성되었습니다."))
    }
}