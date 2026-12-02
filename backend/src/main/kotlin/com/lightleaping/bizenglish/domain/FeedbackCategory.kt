package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "feedback_categories")
data class FeedbackCategory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "name", nullable = false)
    val name: String, // "grammar", "politeness", "clarity", "business_appropriateness"
    
    @Column(columnDefinition = "TEXT")
    val description: String,
    
    @Column(name = "weight")
    val weight: Double, // 전체 점수에서의 가중치
    
    @Column(name = "criteria", columnDefinition = "TEXT")
    val criteria: String, // JSON: 평가 기준
    
    @Column(name = "is_active")
    val isActive: Boolean = true,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)
