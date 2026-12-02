package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.application.JwtService
import com.lightleaping.bizenglish.domain.RefreshTokenRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.test.util.ReflectionTestUtils

class JwtServiceTest {
    private lateinit var jwtService: JwtService
    private lateinit var refreshTokenRepo: RefreshTokenRepository
    
    @BeforeEach
    fun setUp() {
        refreshTokenRepo = TestRefreshTokenRepository.createMock()
        jwtService = JwtService(refreshTokenRepo)
        // 테스트용 시크릿 키 설정 (Base64 인코딩된 256비트 이상)
        ReflectionTestUtils.setField(jwtService, "secretKey", "dGVzdFNlY3JldEtleTEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MA==")
        ReflectionTestUtils.setField(jwtService, "expiration", 3600000L) // 1 hour
    }
    
    @Test
    fun `generateToken should create valid token`() {
        // Given
        val userId = 1L
        val email = "test@example.com"
        
        // When
        val token = jwtService.generateToken(userId, email)
        
        // Then
        assertNotNull(token)
        assertTrue(token.isNotEmpty())
        assertTrue(jwtService.isTokenValid(token))
    }
    
    @Test
    fun `extractUserId should return correct user ID`() {
        // Given
        val userId = 123L
        val email = "user@example.com"
        val token = jwtService.generateToken(userId, email)
        
        // When
        val extractedUserId = jwtService.extractUserId(token)
        
        // Then
        assertEquals(userId, extractedUserId)
    }
    
    @Test
    fun `extractEmail should return correct email`() {
        // Given
        val userId = 456L
        val email = "test@example.com"
        val token = jwtService.generateToken(userId, email)
        
        // When
        val extractedEmail = jwtService.extractEmail(token)
        
        // Then
        assertEquals(email, extractedEmail)
    }
    
    @Test
    fun `isTokenValid should return false for invalid token`() {
        // Given
        val invalidToken = "invalid.token.here"
        
        // When
        val isValid = jwtService.isTokenValid(invalidToken)
        
        // Then
        assertFalse(isValid)
    }
}
