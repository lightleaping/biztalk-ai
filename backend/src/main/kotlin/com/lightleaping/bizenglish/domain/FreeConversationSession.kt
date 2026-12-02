package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "free_conversation_sessions")
data class FreeConversationSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "character_id", nullable = false)
    val characterId: Long,
    
    @Column(columnDefinition = "TEXT")
    val topic: String? = null, // 대화 주제
    
    @Column(columnDefinition = "TEXT")
    val context: String? = null, // 대화 맥락
    
    @Column(name = "started_at")
    val startedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "ended_at")
    val endedAt: LocalDateTime? = null,
    
    @Column(name = "message_count")
    val messageCount: Int = 0,
    
    @Column(name = "average_response_time")
    val averageResponseTime: Double? = null, // 평균 응답 시간(초)
    
    @Column(name = "satisfaction_score")
    val satisfactionScore: Double? = null // 사용자 만족도
)
