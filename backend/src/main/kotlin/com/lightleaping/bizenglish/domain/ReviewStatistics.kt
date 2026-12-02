package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime
import java.time.LocalDate

@Entity
@Table(name = "review_statistics")
data class ReviewStatistics(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "date")
    val date: LocalDate,
    
    @Column(name = "total_reviews")
    val totalReviews: Int = 0,
    
    @Column(name = "correct_reviews")
    val correctReviews: Int = 0,
    
    @Column(name = "incorrect_reviews")
    val incorrectReviews: Int = 0,
    
    @Column(name = "average_score")
    val averageScore: Double = 0.0,
    
    @Column(name = "time_spent")
    val timeSpent: Int = 0, // 초 단위
    
    @Column(name = "streak_days")
    val streakDays: Int = 0,
    
    @Column(name = "longest_streak")
    val longestStreak: Int = 0,
    
    @Column(name = "last_updated")
    val lastUpdated: LocalDateTime = LocalDateTime.now()
)
