package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "scenario_sessions")
data class ScenarioSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val sessionId: String, // 고유 세션 ID
    
    @Column(nullable = false)
    val scenarioType: String, // instant, game, fixed
    
    @Column(nullable = false)
    val scenarioId: String, // AI가 생성한 시나리오 ID
    
    @Column(nullable = false)
    val title: String,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val description: String,
    
    @Column(nullable = false)
    val difficulty: String,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val scenarioContent: String, // JSON 형태의 전체 시나리오 내용
    
    @Column(nullable = false)
    val currentStage: Int = 0,
    
    @Column(nullable = false)
    val totalStages: Int,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val gameState: String = "{}", // JSON 형태의 게임 상태
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val characterStates: String = "{}", // JSON 형태의 캐릭터 상태
    
    @Column(nullable = false)
    val totalScore: Int = 0,
    
    @Column(nullable = false)
    val playTime: Int = 0, // 초 단위
    
    @Column(nullable = false)
    val isCompleted: Boolean = false,
    
    @Column(nullable = false)
    val isActive: Boolean = true,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(nullable = false)
    val lastPlayedAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(nullable = false)
    val completedAt: LocalDateTime? = null
)

@Entity
@Table(name = "scenario_interactions")
data class ScenarioInteraction(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "session_id", nullable = false)
    val sessionId: String,
    
    @Column(name = "stage_id", nullable = false)
    val stageId: String,
    
    @Column(name = "stage_number", nullable = false)
    val stageNumber: Int,
    
    @Column(name = "character_message", nullable = false, columnDefinition = "TEXT")
    val characterMessage: String,
    
    @Column(name = "user_response", nullable = false, columnDefinition = "TEXT")
    val userResponse: String,
    
    @Column(name = "ai_feedback", nullable = false, columnDefinition = "TEXT")
    val aiFeedback: String, // JSON 형태의 AI 피드백
    
    @Column(nullable = false)
    val score: Int,
    
    @Column(name = "character_states", nullable = false, columnDefinition = "TEXT")
    val characterStates: String, // JSON 형태의 캐릭터 상태 변화
    
    @Column(name = "input_method", nullable = false)
    val inputMethod: String, // text, voice, choice
    
    @Column(name = "interaction_time", nullable = false)
    val interactionTime: Int, // 초 단위
    
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
