package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "review_sessions")
data class ReviewSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "started_at")
    val startedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "ended_at")
    val endedAt: LocalDateTime? = null,
    
    @Column(name = "total_items")
    val totalItems: Int = 0,
    
    @Column(name = "completed_items")
    val completedItems: Int = 0,
    
    @Column(name = "correct_answers")
    val correctAnswers: Int = 0,
    
    @Column(name = "incorrect_answers")
    val incorrectAnswers: Int = 0,
    
    @Column(name = "average_response_time")
    val averageResponseTime: Double? = null,
    
    @Column(name = "session_type")
    val sessionType: String = "daily", // daily, intensive, catch_up
    
    @Column(name = "is_completed")
    val isCompleted: Boolean = false,
    
    @Column(name = "time_spent")
    val timeSpent: Int = 0 // 초 단위
)