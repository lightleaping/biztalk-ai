package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_badges")
data class UserBadge(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val badgeId: Long,
    
    @Column(nullable = false)
    val earnedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(nullable = false)
    val isDisplayed: Boolean = true,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "badgeId", insertable = false, updatable = false)
    val badge: Badge? = null
)
