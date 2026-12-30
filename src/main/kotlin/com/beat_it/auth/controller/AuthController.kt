package com.beat_it.auth.controller

import com.beat_it.auth.dto.LoginRequest
import com.beat_it.auth.dto.LoginResponse
import com.beat_it.auth.dto.SignUpRequest
import com.beat_it.auth.dto.SignUpResponse
import com.beat_it.auth.dto.GoogleLoginRequest
import com.beat_it.auth.dto.FindIdentifierResponse
import com.beat_it.auth.dto.KakaoLoginRequest
import com.beat_it.auth.dto.NaverLoginRequest
import com.beat_it.auth.dto.AppleLoginRequest
import com.beat_it.auth.dto.ResetPasswordRequest
import com.beat_it.auth.dto.ResetPasswordResponse
import com.beat_it.auth.dto.WithdrawalRequest
import com.beat_it.auth.dto.WithdrawalResponse
import com.beat_it.auth.dto.UserWithdrawalInfoResponse
import com.beat_it.auth.dto.TermsAgreementRequest
import com.beat_it.auth.service.TermsService
import com.beat_it.auth.service.AuthService
import com.beat_it.global.error.BusinessException
import com.beat_it.global.error.ErrorCode
import com.beat_it.global.response.BasicResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*
import jakarta.servlet.http.HttpServletRequest

@Tag(name = "1-1. AUTH API", description = "회원가입 및 로그인 로직")
@RestController
@RequestMapping("/auth")
@SecurityRequirements()
class AuthController (
    private val authService : AuthService,
    private val termsService: TermsService,
){
    @Operation(summary = "회원가입")
    @PostMapping("/signup")
    fun signUp(@RequestBody signUpRequest : SignUpRequest) : ResponseEntity<BasicResponse<SignUpResponse>> {
        val data = authService.signUp(signUpRequest)
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(BasicResponse.success(data, HttpStatus.CREATED, "회원가입이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "로그인")
    @PostMapping("/login")
    fun login(@RequestBody loginRequest : LoginRequest) : ResponseEntity<BasicResponse<LoginResponse>> {
        val (accessToken, refreshToken, data) = authService.login(loginRequest)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $accessToken")
            .header("Refresh-Token", refreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "로그인이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "아이디 중복확인")
    @GetMapping("/check-identifier")
    fun checkDuplicateIdentifier(@RequestParam identifier: String): ResponseEntity<BasicResponse<Nothing>> {
        authService.checkDuplicateIdentifier(identifier)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "사용 가능한 아이디입니다."))
    }

    @Operation(summary = "구글 로그인")
    @PostMapping("/google")
    fun googleLogin(@RequestBody googleLoginRequest: GoogleLoginRequest): ResponseEntity<BasicResponse<LoginResponse>> {
        val (accessToken, refreshToken, data) = authService.googleLogin(googleLoginRequest)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $accessToken")
            .header("Refresh-Token", refreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "구글 로그인이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "카카오 로그인")
    @PostMapping("/kakao")
    fun kakaoLogin(@RequestBody kakaoLoginRequest: KakaoLoginRequest): ResponseEntity<BasicResponse<LoginResponse>> {
        val (accessToken, refreshToken, data) = authService.kakaoLogin(kakaoLoginRequest)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $accessToken")
            .header("Refresh-Token", refreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "카카오 로그인이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "네이버 로그인")
    @PostMapping("/naver")
    fun naverLogin(@RequestBody naverLoginRequest: NaverLoginRequest): ResponseEntity<BasicResponse<LoginResponse>> {
        val (accessToken, refreshToken, data) = authService.naverLogin(naverLoginRequest)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $accessToken")
            .header("Refresh-Token", refreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "네이버 로그인이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "애플 로그인")
    @PostMapping("/apple")
    fun appleLogin(@RequestBody appleLoginRequest: AppleLoginRequest): ResponseEntity<BasicResponse<LoginResponse>> {
        val (accessToken, refreshToken, data) = authService.appleLogin(appleLoginRequest)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $accessToken")
            .header("Refresh-Token", refreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "애플 로그인이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "이메일 인증번호 발송")
    @PostMapping("/email-verification/send")
    fun sendEmailVerificationCode(@RequestParam email: String): ResponseEntity<BasicResponse<Nothing>> {
        authService.sendEmailVerificationCode(email)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "이메일 인증번호 발송이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "이메일 인증번호 인증하기")
    @PostMapping("/email-verification/verify")
    fun verifyEmailVerificationCode(@RequestParam email: String, @RequestParam code: String): ResponseEntity<BasicResponse<Nothing>> {
        authService.verifyEmailVerificationCode(email, code)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "이메일 인증이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "토큰 재발급 (로그인 할 때)")
    @PostMapping("/reissue/login")
    fun reissueLogin(
        request: HttpServletRequest,
        @RequestHeader(value = "Refresh-Token", required = false) headerRefreshToken: String?
    ): ResponseEntity<BasicResponse<LoginResponse>> {
        val refreshToken = headerRefreshToken
            ?: request.cookies?.find { it.name == "refresh_token" }?.value
            ?: throw BusinessException(ErrorCode.REFRESH_TOKEN_NOT_FOUND)

        val (newAccessToken, newRefreshToken, data) = authService.reissueLogin(refreshToken)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $newAccessToken")
            .header("Refresh-Token", newRefreshToken)
            .body(BasicResponse.success(data, HttpStatus.OK, "로그인 및 토큰 재발급이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "토큰 재발급 (상시)")
    @PostMapping("/reissue")
    fun reissue(
        request: HttpServletRequest,
        @RequestHeader(value = "Refresh-Token", required = false) headerRefreshToken: String?
    ): ResponseEntity<BasicResponse<Nothing>> {
        val refreshToken = headerRefreshToken
            ?: request.cookies?.find { it.name == "refresh_token" }?.value
            ?: throw BusinessException(ErrorCode.REFRESH_TOKEN_NOT_FOUND)

        val (newAccessToken, newRefreshToken) = authService.reissue(refreshToken)

        return ResponseEntity
            .status(HttpStatus.OK)
            .header("Authorization", "Bearer $newAccessToken")
            .header("Refresh-Token", newRefreshToken)
            .body(BasicResponse.success(HttpStatus.OK, "토큰이 성공적으로 재발급되었습니다."))
    }

    @Operation(summary = "아이디 찾기 인증번호 발송")
    @PostMapping("/find-identifier/send")
    fun sendFindIdentifierCode(@RequestParam email: String): ResponseEntity<BasicResponse<Nothing>> {
        authService.sendFindIdentifierCode(email)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "아이디 찾기 인증번호 발송이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "아이디 찾기 인증번호 인증")
    @PostMapping("/find-identifier/verify")
    fun verifyFindIdentifierCode(
        @RequestParam email: String, 
        @RequestParam code: String
    ): ResponseEntity<BasicResponse<FindIdentifierResponse>> {
        val response = authService.verifyFindIdentifierCode(email, code)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(response, HttpStatus.OK, "아이디 조회가 성공적으로 완료되었습니다."))
    }

    @Operation(summary = "비밀번호 재설정 인증번호 발송")
    @PostMapping("/reset-password/send")
    fun sendResetPasswordCode(
        @RequestParam identifier: String, 
        @RequestParam email: String
    ): ResponseEntity<BasicResponse<Nothing>> {
        authService.sendResetPasswordCode(identifier, email)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "비밀번호 재설정 인증번호 발송이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "비밀번호 재설정 인증번호 인증")
    @PostMapping("/reset-password/verify")
    fun verifyResetPasswordCode(
        @RequestParam email: String, 
        @RequestParam code: String
    ): ResponseEntity<BasicResponse<Nothing>> {
        authService.verifyResetPasswordCode(email, code)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(HttpStatus.OK, "비밀번호 재설정 인증이 완료되었습니다."))
    }

    @Operation(summary = "비밀번호 재설정")
    @PostMapping("/reset-password")
    fun resetPassword(
        @RequestBody request: ResetPasswordRequest
    ): ResponseEntity<BasicResponse<ResetPasswordResponse>> {
        val response = authService.resetPassword(request)
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(BasicResponse.success(response, HttpStatus.OK, "비밀번호 재설정이 성공적으로 처리되었습니다."))
    }

    @Operation(summary = "회원 탈퇴 안내 페이지 정보 조회")
    @SecurityRequirement(name = "JWT AUTH")
    @GetMapping("/withdrawal-info")
    fun getWithdrawalInfo(
        @AuthenticationPrincipal userDetails: UserDetails
    ): ResponseEntity<BasicResponse<UserWithdrawalInfoResponse>> {
        val userId = extractUserId(userDetails)

        val data = authService.getWithdrawalInfo(userId)

        return ResponseEntity.ok(
            BasicResponse.success(data, HttpStatus.OK, "회원 탈퇴 안내 정보 조회에 성공했습니다.")
        )
    }

    @Operation(summary = "회원 탈퇴")
    @SecurityRequirement(name = "JWT AUTH")
    @PatchMapping("/withdraw")
    fun withdraw(
        @AuthenticationPrincipal userDetails: UserDetails,
        @Valid @RequestBody request: WithdrawalRequest
    ): ResponseEntity<BasicResponse<WithdrawalResponse>> {
        val userId = extractUserId(userDetails)

        val data = authService.withdraw(userId, request)

        return ResponseEntity.ok(
            BasicResponse.success(data, HttpStatus.OK, "회원 탈퇴 요청이 정상적으로 접수되었습니다.")
        )
    }

    @Operation(summary = "로그아웃", description = "로그아웃을 처리하며, 현재 기기의 푸시 토큰을 자동으로 비활성화합니다.")
    @SecurityRequirement(name = "JWT AUTH")
    @PostMapping("/logout")
    fun logout(
        @AuthenticationPrincipal userDetails: UserDetails,
        authentication: Authentication
    ): ResponseEntity<BasicResponse<Nothing>> {
        val userId = extractUserId(userDetails)
        val deviceId = authentication.details as? String

        authService.logout(userId, deviceId)

        return ResponseEntity.ok(
            BasicResponse.success(HttpStatus.OK, "로그아웃이 성공적으로 처리되었습니다.")
        )
    }

    @Operation(
        summary = "이용약관 동의",
        description = "로그인 응답의 requiresTermsAgreement가 true일 때 호출합니다. 소셜 신규 가입자와 약관 버전이 바뀐 기존 회원 모두 사용합니다."
    )
    @SecurityRequirement(name = "JWT AUTH")
    @PostMapping("/terms/agree")
    fun agreeTerms(
        @AuthenticationPrincipal userDetails: UserDetails,
        @RequestBody request: TermsAgreementRequest
    ): ResponseEntity<BasicResponse<Nothing>> {
        val userId = extractUserId(userDetails)

        termsService.agree(userId, request)

        return ResponseEntity.ok(
            BasicResponse.success(HttpStatus.OK, "이용약관 동의가 저장되었습니다.")
        )
    }

    private fun extractUserId(userDetails: UserDetails): Long {
        return userDetails.username.toLongOrNull()
            ?: throw BusinessException(ErrorCode.UNAUTHORIZED)
    }
}
