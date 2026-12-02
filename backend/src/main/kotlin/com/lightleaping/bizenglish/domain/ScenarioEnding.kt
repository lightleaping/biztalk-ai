package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "scenario_endings")
data class ScenarioEnding(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "scenario_id", nullable = false)
    val scenarioId: Long,
    
    @Column(name = "character_id")
    val characterId: Long? = null,
    
    @Column(name = "ending_name", nullable = false)
    val endingName: String,
    
    @Column(columnDefinition = "TEXT")
    val description: String,
    
    @Column(name = "ending_type")
    val endingType: String, // "good", "bad", "neutral", "secret", "perfect"
    
    @Column(columnDefinition = "TEXT")
    val requirements: String, // JSON: 달성 조건
    
    @Column(name = "rarity")
    val rarity: String, // "common", "rare", "epic", "legendary"
    
    @Column(name = "unlock_message")
    val unlockMessage: String,
    
    @Column(name = "image_url")
    val imageUrl: String? = null,
    
    @Column(name = "audio_url")
    val audioUrl: String? = null,
    
    @Column(name = "points")
    val points: Int = 0,
    
    @Column(name = "is_active")
    val isActive: Boolean = true,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)
