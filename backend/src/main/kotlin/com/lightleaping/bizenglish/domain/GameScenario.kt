package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "game_scenario_saves")
data class GameScenarioSave(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val scenarioId: String,
    
    @Column(nullable = false)
    val saveName: String,
    
    @Column(nullable = false)
    val currentStage: Int,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val gameState: String, // JSON 형태의 게임 상태
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val characterStates: String, // JSON 형태의 캐릭터 상태
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val unlockedChoices: String, // JSON 형태의 해금된 선택지
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val hiddenResponses: String, // JSON 형태의 히든 응답
    
    @Column(nullable = false)
    val totalScore: Int = 0,
    
    @Column(nullable = false)
    val playTime: Int = 0, // 초 단위
    
    @Column(nullable = false)
    val isCompleted: Boolean = false,
    
    @Column(nullable = false)
    val endingType: String? = null,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(nullable = false)
    val lastPlayedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "game_scenario_endings")
data class GameScenarioEnding(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val scenarioId: String,
    
    @Column(nullable = false)
    val endingType: String,
    
    @Column(nullable = false)
    val endingTitle: String,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val endingDescription: String,
    
    @Column(nullable = false)
    val finalScore: Int,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val characterRelationships: String, // JSON 형태의 최종 관계
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val achievements: String, // JSON 형태의 달성한 업적
    
    @Column(nullable = false)
    val playTime: Int,
    
    @Column(nullable = false)
    val isUnlocked: Boolean = true,
    
    @Column(nullable = false)
    val unlockedAt: LocalDateTime = LocalDateTime.now()
)
