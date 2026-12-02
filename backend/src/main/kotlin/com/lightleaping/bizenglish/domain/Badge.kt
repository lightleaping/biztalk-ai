package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "badges")
data class Badge(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false, unique = true)
    val name: String,
    
    @Column(nullable = false)
    val description: String,
    
    @Column(nullable = false)
    val icon: String, // 이모지 또는 아이콘 URL
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val category: BadgeCategory,
    
    @Column(name = "criteria", nullable = false)
    val criteria: String, // JSON 형태의 조건
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val rarity: BadgeRarity,
    
    @Column(nullable = false)
    val points: Int = 0, // 획득 시 포인트
    
    @Column(nullable = false)
    val isActive: Boolean = true,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)

enum class BadgeCategory {
    ACHIEVEMENT,    // 업적
    SKILL,          // 스킬
    SOCIAL,         // 소셜
    SPECIAL,        // 특별
    MILESTONE       // 마일스톤
}

enum class BadgeRarity {
    COMMON,         // 일반
    UNCOMMON,        // 희귀
    RARE,           // 레어
    EPIC,           // 에픽
    LEGENDARY       // 전설
}
