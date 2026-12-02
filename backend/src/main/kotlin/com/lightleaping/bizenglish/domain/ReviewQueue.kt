package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "review_queue")
data class ReviewQueue(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "review_item_id", nullable = false)
    val reviewItemId: Long,
    
    @Column(name = "scheduled_at")
    val scheduledAt: LocalDateTime,
    
    @Column(name = "priority")
    val priority: Int, // 1=높음, 2=보통, 3=낮음
    
    @Column(name = "status")
    val status: String = "pending", // pending, in_progress, completed, skipped
    
    @Column(name = "attempts")
    val attempts: Int = 0,
    
    @Column(name = "last_attempt_at")
    val lastAttemptAt: LocalDateTime? = null,
    
    @Column(name = "next_review_at")
    val nextReviewAt: LocalDateTime? = null,
    
    @Column(name = "interval_days")
    val intervalDays: Int = 1, // 간격 반복 일수
    
    @Column(name = "ease_factor")
    val easeFactor: Double = 2.5, // SM-2 알고리즘용
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)
