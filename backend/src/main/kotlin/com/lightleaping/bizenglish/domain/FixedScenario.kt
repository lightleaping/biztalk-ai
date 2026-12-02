package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "fixed_scenarios")
data class FixedScenario(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false, unique = true)
    val scenarioId: String,
    
    @Column(nullable = false)
    val title: String,
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val description: String,
    
    @Column(nullable = false)
    val difficulty: String,
    
    @Column(nullable = false)
    val estimatedDuration: Int, // 분 단위
    
    @Column(nullable = false)
    val category: String, // 개발자, 비즈니스, 회의 등
    
    @Column(nullable = false, columnDefinition = "TEXT")
    val content: String, // JSON 형태의 시나리오 내용
    
    @Column(nullable = false)
    val objectives: String, // JSON 형태의 학습 목표
    
    @Column(nullable = false)
    val keyPhrases: String, // JSON 형태의 키 프레이즈
    
    @Column(nullable = false)
    val isActive: Boolean = true,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "fixed_scenario_progress")
data class FixedScenarioProgress(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val scenarioId: String,
    
    @Column(nullable = false)
    val currentStage: Int = 0,
    
    @Column(nullable = false)
    val totalStages: Int,
    
    @Column(nullable = false)
    val isCompleted: Boolean = false,
    
    @Column(nullable = false)
    val bestScore: Int = 0,
    
    @Column(nullable = false)
    val attemptCount: Int = 0,
    
    @Column(nullable = false)
    val lastAttemptAt: LocalDateTime? = null,
    
    @Column(nullable = false)
    val completedAt: LocalDateTime? = null,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
