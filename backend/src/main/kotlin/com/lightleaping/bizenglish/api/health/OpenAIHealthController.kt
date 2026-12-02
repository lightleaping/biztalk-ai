package com.lightleaping.bizenglish.api.health

import com.lightleaping.bizenglish.application.ai.AiService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/health")
class OpenAIHealthController(
    private val aiService: AiService
) {
    
    @GetMapping("/openai")
    fun pingOpenAI(): Map<String, Any> {
        return try {
            // 간단한 시나리오 생성으로 OpenAI 연결 테스트
            val result = aiService.generateScenario(
                topic = "ping",
                difficulty = "easy",
                scenarioType = "test",
                userLevel = "beginner"
            )
            mapOf(
                "ok" to true,
                "message" to "OpenAI 연결 정상"
            )
        } catch (e: Exception) {
            mapOf(
                "ok" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            )
        }
    }
}

