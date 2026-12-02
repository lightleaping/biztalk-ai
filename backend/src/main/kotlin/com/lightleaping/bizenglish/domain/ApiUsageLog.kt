package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "api_usage_logs")
data class ApiUsageLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "api_type", nullable = false)
    val apiType: String, // "openai", "azure_stt", "azure_tts"
    
    @Column(name = "endpoint", nullable = false)
    val endpoint: String,
    
    @Column(name = "request_data", columnDefinition = "TEXT")
    val requestData: String, // JSON: 요청 데이터
    
    @Column(name = "response_data", columnDefinition = "TEXT")
    val responseData: String, // JSON: 응답 데이터
    
    @Column(name = "tokens_used")
    val tokensUsed: Int? = null, // OpenAI 토큰 사용량
    
    @Column(name = "cost")
    val cost: Double? = null, // 비용
    
    @Column(name = "response_time")
    val responseTime: Int, // 응답 시간(ms)
    
    @Column(name = "status_code")
    val statusCode: Int,
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    val errorMessage: String? = null,
    
    @Column(name = "timestamp")
    val timestamp: LocalDateTime = LocalDateTime.now()
)
