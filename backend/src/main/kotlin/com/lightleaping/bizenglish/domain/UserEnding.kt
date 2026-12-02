package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_endings")
data class UserEnding(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "ending_id", nullable = false)
    val endingId: Long,
    
    @Column(name = "session_id", nullable = false)
    val sessionId: Long,
    
    @Column(name = "achieved_at")
    val achievedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "score")
    val score: Int,
    
    @Column(name = "play_time")
    val playTime: Int, // 달성까지 걸린 시간(초)
    
    @Column(name = "choices", columnDefinition = "TEXT")
    val choices: String, // JSON: 선택한 선택지들
    
    @Column(name = "is_shared")
    val isShared: Boolean = false,
    
    @Column(name = "share_count")
    val shareCount: Int = 0
)
