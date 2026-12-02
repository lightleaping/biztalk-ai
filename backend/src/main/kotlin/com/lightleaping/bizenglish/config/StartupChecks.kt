package com.lightleaping.bizenglish.config

import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class StartupChecks(
    @Value("\${openai.api.key:}") private val propKey: String
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostConstruct
    fun check() {
        val envKey = System.getenv("OPENAI_API_KEY") ?: ""
        val rawKey = if (propKey.isNotBlank()) propKey else envKey
        
        // 정규화: 공백/줄바꿈/따옴표 제거
        val finalKey = rawKey.trim()
            .replace("\n", "")
            .replace("\r", "")
            .replace("\"", "")
            .replace("'", "")
        
        require(finalKey.isNotBlank()) { "OPENAI_API_KEY 가 비어 있습니다." }
        
        // 검증 완화: sk- 또는 32자 이상
        val isValid = finalKey.startsWith("sk-") || finalKey.length >= 32
        require(isValid) { "OPENAI_API_KEY 형식이 올바르지 않습니다." }
        
        log.info("OPENAI API key configured")
    }
}


