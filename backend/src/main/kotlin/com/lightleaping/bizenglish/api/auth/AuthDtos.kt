package com.lightleaping.bizenglish.api.auth

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank

data class SignupRequest(
    @field:Email val email: String,
    @field:NotBlank val password: String,
    @field:NotBlank val displayName: String
)

data class LoginRequest(
    @field:Email val email: String,
    @field:NotBlank val password: String
)

data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val userId: Long,
    val displayName: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class PasswordResetRequest(@field:Email val email: String)
data class PasswordResetConfirmRequest(
    @field:NotBlank val token: String,
    @field:NotBlank val newPassword: String
)
data class PasswordResetResponse(val success: Boolean, val message: String)
data class ChangePasswordRequest(
    @field:NotBlank val currentPassword: String,
    @field:NotBlank val newPassword: String
)
