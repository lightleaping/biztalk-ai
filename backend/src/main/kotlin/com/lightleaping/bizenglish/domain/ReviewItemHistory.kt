package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "review_item_history")
data class ReviewItemHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "review_item_id", nullable = false)
    val reviewItemId: Long,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "session_id", nullable = false)
    val sessionId: Long,
    
    @Column(name = "user_answer", columnDefinition = "TEXT")
    val userAnswer: String,
    
    @Column(name = "is_correct")
    val isCorrect: Boolean,
    
    @Column(name = "response_time")
    val responseTime: Int, // 응답 시간(초)
    
    @Column(name = "difficulty")
    val difficulty: String, // easy, medium, hard
    
    @Column(name = "feedback", columnDefinition = "TEXT")
    val feedback: String? = null,
    
    @Column(name = "reviewed_at")
    val reviewedAt: LocalDateTime = LocalDateTime.now()
)
