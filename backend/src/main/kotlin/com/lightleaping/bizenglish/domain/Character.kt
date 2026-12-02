package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "characters")
data class Character(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false, unique = true)
    val name: String,
    
    @Column(nullable = false)
    val role: String, // "Product Manager", "CEO", "Client" 등
    
    @Column(columnDefinition = "TEXT")
    val personality: String, // JSON 형태의 성격 특성
    
    @Column(columnDefinition = "TEXT")
    val background: String, // 배경 스토리
    
    @Column(name = "voice_settings", columnDefinition = "TEXT")
    val voiceSettings: String? = null, // JSON: 음성 설정
    
    @Column(name = "avatar_url")
    val avatarUrl: String? = null,
    
    @Column(name = "initial_likability")
    val initialLikability: Int = 50, // 초기 호감도
    
    @Column(name = "is_active")
    val isActive: Boolean = true,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now()
)
