package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "spaced_repetition_settings")
data class SpacedRepetitionSettings(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "algorithm")
    val algorithm: String = "SM-2", // SM-2, Anki, Custom
    
    @Column(name = "initial_interval")
    val initialInterval: Int = 1, // 초기 간격(일)
    
    @Column(name = "max_interval")
    val maxInterval: Int = 365, // 최대 간격(일)
    
    @Column(name = "ease_factor_min")
    val easeFactorMin: Double = 1.3,
    
    @Column(name = "ease_factor_max")
    val easeFactorMax: Double = 2.5,
    
    @Column(name = "new_cards_per_day")
    val newCardsPerDay: Int = 20,
    
    @Column(name = "review_cards_per_day")
    val reviewCardsPerDay: Int = 100,
    
    @Column(name = "is_active")
    val isActive: Boolean = true,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now()
)
