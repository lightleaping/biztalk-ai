package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.domain.RefreshToken
import com.lightleaping.bizenglish.domain.RefreshTokenRepository
import org.mockito.Mockito
import org.mockito.Mockito.`when`
import java.time.LocalDateTime

// Simple mock implementation using Mockito
object TestRefreshTokenRepository {
    fun createMock(): RefreshTokenRepository {
        val mockRepo = Mockito.mock(RefreshTokenRepository::class.java)
        
        // Mock the methods that JwtService actually uses
        `when`(mockRepo.findByTokenAndIsRevokedFalse(Mockito.anyString())).thenReturn(null)
        `when`(mockRepo.save(Mockito.any(RefreshToken::class.java))).thenAnswer { invocation ->
            val token = invocation.getArgument<RefreshToken>(0)
            token.copy(id = 1L)
        }
        
        return mockRepo
    }
}
