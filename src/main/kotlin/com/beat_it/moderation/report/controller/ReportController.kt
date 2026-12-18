package com.beat_it.moderation.report.controller

import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.global.response.BasicResponse
import com.beat_it.moderation.report.dto.ReportCreateRequest
import com.beat_it.moderation.report.service.ReportService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "10-1. REPORT API", description = "콘텐츠 신고")
@RestController
@RequestMapping("/reports")
@SecurityRequirement(name = "JWT AUTH")
class ReportController(
    private val reportService: ReportService
) {
    @Operation(
        summary = "콘텐츠 신고",
        description = "채팅 메시지, 공지, 투표, 일정, 아카이브, 댓글을 신고합니다. 신고가 접수되면 운영자에게 메일이 발송됩니다."
    )
    @PostMapping
    fun createReport(
        @AuthenticationPrincipal userDetails: UserDetails,
        @RequestBody request: ReportCreateRequest
    ): ResponseEntity<BasicResponse<Nothing>> {
        val userId = userDetails.username.toLongOrNull()
            ?: throw BusinessException(ErrorCode.UNAUTHORIZED)

        reportService.createReport(userId, request)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(BasicResponse.success(HttpStatus.CREATED, "신고가 접수되었습니다."))
    }
}
