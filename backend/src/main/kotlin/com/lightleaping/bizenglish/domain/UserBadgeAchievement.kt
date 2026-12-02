package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_badge_achievements")
data class UserBadgeAchievement(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "badge_id", nullable = false)
    val badgeId: Long,
    
    @Column(name = "achieved_at")
    val achievedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "achievement_context", columnDefinition = "TEXT")
    val achievementContext: String, // JSON: 달성 맥락
    
    @Column(name = "is_notified")
    val isNotified: Boolean = false,
    
    @Column(name = "is_displayed")
    val isDisplayed: Boolean = false
)
