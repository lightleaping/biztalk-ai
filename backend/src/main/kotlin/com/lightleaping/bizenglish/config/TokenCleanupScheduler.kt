package com.lightleaping.bizenglish.config

import com.lightleaping.bizenglish.application.JwtService
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class TokenCleanupScheduler(
    private val jwtService: JwtService
) {

    @Scheduled(fixedRate = 3600000) // 1시간마다 실행
    fun cleanupExpiredTokens() {
        jwtService.cleanupExpiredTokens()
    }
}
