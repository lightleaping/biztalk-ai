package com.lightleaping.bizenglish.api.health

import com.lightleaping.bizenglish.application.ai.OpenAIFeedbackService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime
import java.time.Duration
import java.time.Instant

@RestController
@RequestMapping("/health")
class HealthController @Autowired constructor(
    private val openAIFeedbackService: OpenAIFeedbackService
) {

    @GetMapping
    fun health(): ResponseEntity<Map<String, Any>> {
        return ResponseEntity.ok(mapOf(
            "status" to "UP",
            "timestamp" to LocalDateTime.now(),
            "service" to "BizEnglish AI Feedback Service"
        ))
    }

    @GetMapping("/ai")
    fun aiHealth(): ResponseEntity<Map<String, Any>> {
        val startTime = Instant.now()
        
        return try {
            // 간단한 테스트 요청으로 AI 서비스 상태 확인
            val testResponse = openAIFeedbackService.generateFeedback("test", "health_check")
            check(!testResponse.contains("AI 서비스에 일시적인 문제가 있습니다")) {
                "OpenAI upstream request failed"
            }
            val duration = Duration.between(startTime, Instant.now())
            
            ResponseEntity.ok(mapOf(
                "status" to "UP",
                "ai_service" to "available",
                "response_time_ms" to duration.toMillis(),
                "test_response_length" to testResponse.length,
                "timestamp" to LocalDateTime.now().toString().toString()
            ))
        } catch (e: Exception) {
            val duration = Duration.between(startTime, Instant.now())
            ResponseEntity.status(503).body(mapOf(
                "status" to "DOWN",
                "ai_service" to "unavailable",
                "error" to (e.message ?: "Unknown error"),
                "response_time_ms" to duration.toMillis(),
                "timestamp" to LocalDateTime.now().toString()
            ))
        }
    }

    @GetMapping("/detailed")
    fun detailedHealth(): ResponseEntity<Map<String, Any>> {
        val startTime = Instant.now()
        
        return try {
            val testResponse = openAIFeedbackService.generateDetailedFeedback("test", "health_check")
            val duration = Duration.between(startTime, Instant.now())
            
            ResponseEntity.ok(mapOf(
                "status" to "UP",
                "ai_service" to "available",
                "response_time_ms" to duration.toMillis(),
                "test_response_keys" to testResponse.keys,
                "timestamp" to LocalDateTime.now().toString(),
                "system_info" to mapOf(
                    "java_version" to (System.getProperty("java.version") ?: "Unknown"),
                    "os_name" to (System.getProperty("os.name") ?: "Unknown"),
                    "available_processors" to Runtime.getRuntime().availableProcessors(),
                    "max_memory_mb" to Runtime.getRuntime().maxMemory() / 1024 / 1024,
                    "free_memory_mb" to Runtime.getRuntime().freeMemory() / 1024 / 1024
                )
            ))
        } catch (e: Exception) {
            val duration = Duration.between(startTime, Instant.now())
            ResponseEntity.status(503).body(mapOf(
                "status" to "DOWN",
                "ai_service" to "unavailable",
                "error" to (e.message ?: "Unknown error"),
                "response_time_ms" to duration.toMillis(),
                "timestamp" to LocalDateTime.now().toString()
            ))
        }
    }

    // ✅ 연결 진단용 ping 엔드포인트 추가
    @GetMapping("/ping")
    fun ping(): ResponseEntity<Map<String, Any>> {
        return ResponseEntity.ok(mapOf(
            "ok" to true,
            "ts" to System.currentTimeMillis(),
            "message" to "Backend is running"
        ))
    }
}
