package com.lightleaping.bizenglish.api.auth

import com.lightleaping.bizenglish.application.AuthServiceInterface
import com.lightleaping.bizenglish.application.EmailAlreadyUsedException
import com.lightleaping.bizenglish.application.InvalidCredentialsException
import com.lightleaping.bizenglish.application.JwtService
import com.lightleaping.bizenglish.application.PasswordResetService
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.beans.factory.annotation.Value
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.security.core.Authentication

data class SignupResponse(
    val success: Boolean,
    val message: String,
    val userId: Long? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null
)

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val userId: Long? = null,
    val displayName: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val avatarUrl: String? = null
)

data class GoogleLoginRequest(val credential: String)
data class GoogleTokenInfo(
    val aud: String? = null,
    val email: String? = null,
    val name: String? = null,
    val email_verified: String? = null
)

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthServiceInterface,
    private val jwtService: JwtService,
    private val passwordResetService: PasswordResetService,
    @Value("\${google.client-id:\${GOOGLE_CLIENT_ID:}}") private val googleClientId: String
) {
    
    private val logger = LoggerFactory.getLogger(AuthController::class.java)
    
    @PostMapping("/skip-photo")
    fun skipPhoto(): ResponseEntity<Void> {
        logger.info("Skip photo endpoint called")
        // TODO: 실제 로직 구현
        return ResponseEntity.noContent().build() // 204 No Content
    }
    
    @PostMapping("/signup")
    fun signup(@Valid @RequestBody request: SignupRequest): ResponseEntity<SignupResponse> {
        logger.info("Signup request received: email=${request.email}, displayName=${request.displayName}")
    
        return try {
            val user = authService.signup(request.email, request.password, request.displayName)
            logger.info("Signup successful for email: ${request.email}, userId: ${user.id}")
            
            val accessToken = jwtService.generateToken(user.id, user.email)
            val refreshToken = jwtService.generateRefreshToken(user.id)
            
            ResponseEntity.status(201).body(SignupResponse(
                success = true,
                message = "회원가입이 완료되었습니다.",
                userId = user.id,
                accessToken = accessToken,
                refreshToken = refreshToken,
                displayName = user.displayName,
                avatarUrl = user.avatarUrl
            ))
        } catch (e: EmailAlreadyUsedException) {
                   logger.warn("Signup failed - email already used: ${request.email}")
                   ResponseEntity.badRequest().body(SignupResponse(
                       success = false,
                       message = "이미 가입된 이메일입니다. 로그인을 시도해보세요."
                   ))
        } catch (e: Exception) {
            logger.error("Signup failed for email: ${request.email}", e)
            logger.error("Exception type: ${e.javaClass.name}")
            logger.error("Exception message: ${e.message}")
            e.printStackTrace() // 콘솔에 출력
            ResponseEntity.internalServerError().body(SignupResponse(
                success = false,
                message = "회원가입 중 오류가 발생했습니다."
            ))
        }
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): ResponseEntity<LoginResponse> {
        logger.info("Login request received: email=${request.email}")
        
        return try {
            val user = authService.login(request.email, request.password)
            logger.info("Login successful for email: ${request.email}, userId: ${user.id}")
            
            val accessToken = jwtService.generateToken(user.id, user.email)
            val refreshToken = jwtService.generateRefreshToken(user.id)
            
            ResponseEntity.ok(LoginResponse(
                success = true,
                message = "로그인이 완료되었습니다.",
                userId = user.id,
                displayName = user.displayName,
                accessToken = accessToken,
                refreshToken = refreshToken,
                avatarUrl = user.avatarUrl
            ))
               } catch (e: InvalidCredentialsException) {
                   logger.warn("Login failed - invalid credentials for email: ${request.email}")
                   ResponseEntity.badRequest().body(LoginResponse(
                       success = false,
                       message = "이메일 또는 비밀번호가 올바르지 않습니다. 다시 확인해주세요."
            ))
        } catch (e: Exception) {
            logger.error("Login failed for email: ${request.email}", e)
            ResponseEntity.internalServerError().body(LoginResponse(
                success = false,
                message = "로그인 중 오류가 발생했습니다."
            ))
        }
    }
    
    @PostMapping("/guest")
    fun guestLogin(): ResponseEntity<LoginResponse> {
        logger.info("Guest login request received")
        
        return try {
            // 게스트 사용자 생성 또는 반환
            val user = authService.guestLogin()
            logger.info("Guest login successful, userId: ${user.id}")
            
            val accessToken = jwtService.generateToken(user.id, user.email)
            val refreshToken = jwtService.generateRefreshToken(user.id)
            
            ResponseEntity.ok(LoginResponse(
                success = true,
                message = "게스트 로그인이 완료되었습니다.",
                userId = user.id,
                displayName = user.displayName ?: "Guest",
                accessToken = accessToken,
                refreshToken = refreshToken,
                avatarUrl = user.avatarUrl
            ))
        } catch (e: Exception) {
            logger.error("Guest login failed", e)
            ResponseEntity.internalServerError().body(LoginResponse(
                success = false,
                message = "게스트 로그인 중 오류가 발생했습니다."
            ))
        }
    }

    @PostMapping("/google")
    fun googleLogin(@RequestBody request: GoogleLoginRequest): ResponseEntity<LoginResponse> {
        if (googleClientId.isBlank()) {
            return ResponseEntity.status(503).body(LoginResponse(false, "Google OAuth 클라이언트 ID가 설정되지 않았습니다."))
        }
        return try {
            val tokenInfo = WebClient.create("https://oauth2.googleapis.com")
                .get()
                .uri { it.path("/tokeninfo").queryParam("id_token", request.credential).build() }
                .retrieve()
                .bodyToMono(GoogleTokenInfo::class.java)
                .block() ?: throw IllegalArgumentException("Google token verification failed")

            if (tokenInfo.aud != googleClientId || tokenInfo.email.isNullOrBlank() || tokenInfo.email_verified != "true") {
                return ResponseEntity.badRequest().body(LoginResponse(false, "유효하지 않은 Google 로그인 정보입니다."))
            }
            val user = authService.socialLogin(tokenInfo.email, tokenInfo.name ?: tokenInfo.email.substringBefore('@'))
            ResponseEntity.ok(LoginResponse(
                success = true,
                message = "Google 로그인이 완료되었습니다.",
                userId = user.id,
                displayName = user.displayName,
                accessToken = jwtService.generateToken(user.id, user.email),
                refreshToken = jwtService.generateRefreshToken(user.id),
                avatarUrl = user.avatarUrl
            ))
        } catch (e: Exception) {
            logger.warn("Google login failed: ${e.message}")
            ResponseEntity.badRequest().body(LoginResponse(false, "Google 로그인 검증에 실패했습니다."))
        }
    }

    @PostMapping("/password-reset/request")
    fun requestPasswordReset(@Valid @RequestBody request: PasswordResetRequest): ResponseEntity<PasswordResetResponse> {
        return try {
            passwordResetService.request(request.email)
            ResponseEntity.ok(PasswordResetResponse(true, "가입된 이메일이라면 재설정 안내를 발송했습니다."))
        } catch (e: Exception) {
            logger.error("Password reset email failed", e)
            ResponseEntity.internalServerError().body(PasswordResetResponse(false, "재설정 메일 발송에 실패했습니다."))
        }
    }

    @PostMapping("/password-reset/confirm")
    fun confirmPasswordReset(@Valid @RequestBody request: PasswordResetConfirmRequest): ResponseEntity<PasswordResetResponse> {
        return try {
            passwordResetService.confirm(request.token, request.newPassword)
            ResponseEntity.ok(PasswordResetResponse(true, "비밀번호가 변경되었습니다."))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(PasswordResetResponse(false, e.message ?: "비밀번호 변경에 실패했습니다."))
        } catch (e: Exception) {
            logger.error("Password reset failed", e)
            ResponseEntity.internalServerError().body(PasswordResetResponse(false, "비밀번호 변경에 실패했습니다."))
        }
    }

    @GetMapping("/password-reset/validate")
    fun validatePasswordResetToken(@RequestParam token: String): ResponseEntity<PasswordResetResponse> {
        return try {
            passwordResetService.validate(token)
            ResponseEntity.ok(PasswordResetResponse(true, "사용 가능한 재설정 링크입니다."))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(PasswordResetResponse(false, e.message ?: "유효하지 않은 재설정 링크입니다."))
        }
    }

    @PostMapping("/password/change")
    fun changePassword(authentication: Authentication?, @Valid @RequestBody request: ChangePasswordRequest): ResponseEntity<PasswordResetResponse> {
        val userId = authentication?.principal as? Long
            ?: return ResponseEntity.status(401).body(PasswordResetResponse(false, "로그인이 필요합니다."))
        return try {
            authService.changePassword(userId, request.currentPassword, request.newPassword)
            ResponseEntity.ok(PasswordResetResponse(true, "비밀번호가 변경되었습니다."))
        } catch (e: InvalidCredentialsException) {
            ResponseEntity.badRequest().body(PasswordResetResponse(false, "현재 비밀번호가 올바르지 않습니다. Google 계정은 Google에서 비밀번호를 관리합니다."))
        } catch (e: IllegalArgumentException) {
            ResponseEntity.badRequest().body(PasswordResetResponse(false, e.message ?: "비밀번호 변경에 실패했습니다."))
        }
    }
}
