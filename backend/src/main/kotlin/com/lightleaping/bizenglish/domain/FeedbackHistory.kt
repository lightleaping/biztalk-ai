package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "feedback_history")
data class FeedbackHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "feedback_id", nullable = false)
    val feedbackId: Long,
    
    @Column(name = "action", nullable = false)
    val action: String, // "viewed", "accepted", "rejected", "applied"
    
    @Column(name = "timestamp")
    val timestamp: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "notes", columnDefinition = "TEXT")
    val notes: String? = null // 사용자가 남긴 메모
)
