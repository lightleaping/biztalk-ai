package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_feedback_stats")
data class UserFeedbackStats(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "category_name", nullable = false)
    val categoryName: String,
    
    @Column(name = "average_score")
    val averageScore: Double,
    
    @Column(name = "total_attempts")
    val totalAttempts: Int,
    
    @Column(name = "improvement_trend", columnDefinition = "TEXT")
    val improvementTrend: String, // JSON: 개선 추이
    
    @Column(name = "weak_areas", columnDefinition = "TEXT")
    val weakAreas: String, // JSON: 약점 영역
    
    @Column(name = "strong_areas", columnDefinition = "TEXT")
    val strongAreas: String, // JSON: 강점 영역
    
    @Column(name = "last_updated")
    val lastUpdated: LocalDateTime = LocalDateTime.now()
)
