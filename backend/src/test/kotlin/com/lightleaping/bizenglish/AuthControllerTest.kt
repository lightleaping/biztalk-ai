package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.api.auth.AuthController
import com.lightleaping.bizenglish.application.JwtService
import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.application.PasswordResetService
import org.mockito.Mockito.mock
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class AuthControllerTest {
    private val repo = TestUserRepository()
    private val svc = TestAuthService(repo)
    private val refreshTokenRepo = TestRefreshTokenRepository.createMock()
    private val jwtService = JwtService(refreshTokenRepo)
    private val passwordResetService = mock(PasswordResetService::class.java)
    private val mvc: MockMvc = MockMvcBuilders.standaloneSetup(AuthController(svc, jwtService, passwordResetService, "test-google-client-id")).build()
    private val om = ObjectMapper()

    @BeforeEach
    fun setUp() {
        // 테스트용 시크릿 키 설정 (Base64 인코딩된 256비트 이상)
        ReflectionTestUtils.setField(jwtService, "secretKey", "dGVzdFNlY3JldEtleTEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MA==")
        ReflectionTestUtils.setField(jwtService, "expiration", 3600000L) // 1 hour
    }

    @Test
    fun `signup returns 201 and JWT token`() {
        val body = mapOf("email" to "s@t.com", "password" to "pw", "displayName" to "Sam")
        mvc.perform(
            post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(body))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.displayName").value("Sam"))
            .andExpect(jsonPath("$.userId").exists())
    }

    @Test
    fun `login returns 200 and JWT token`() {
        // 먼저 회원가입
        val signupBody = mapOf("email" to "l@t.com", "password" to "pw", "displayName" to "Login")
        mvc.perform(
            post("/api/v1/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(signupBody))
        )

        // 로그인 테스트
        val loginBody = mapOf("email" to "l@t.com", "password" to "pw")
        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(om.writeValueAsString(loginBody))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.displayName").value("Login"))
            .andExpect(jsonPath("$.userId").exists())
    }
}
