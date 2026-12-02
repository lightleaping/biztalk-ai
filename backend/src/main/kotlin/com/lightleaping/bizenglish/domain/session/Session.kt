package com.lightleaping.bizenglish.domain.session

import com.lightleaping.bizenglish.domain.scenario.Scenario
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "session")
data class Session(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", nullable = false)
    val scenario: Scenario,
    
    @Column(name = "current_stage_id")
    val currentStageId: Long?,
    
    @Column(name = "score", nullable = false)
    val score: Int = 0,
    
    @Column(name = "final_score")
    val finalScore: Double? = null,
    
    @Column(name = "status", nullable = false)
    val status: String = "active", // active, completed, abandoned
    
    @Column(name = "mode", nullable = false)
    val mode: String = "instant", // instant, fixed, game
    
    @Column(name = "duration")
    val duration: Int? = null, // seconds
    
    @Column(name = "has_hidden_choice")
    val hasHiddenChoice: Boolean = false,
    
    @Column(name = "is_completed", nullable = false)
    val isCompleted: Boolean = false,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "updated_at", nullable = false)
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "session_turn")
data class SessionTurn(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "session_id", nullable = false)
    val sessionId: Long,
    
    @Column(name = "stage_id", nullable = false)
    val stageId: Long,
    
    @Column(name = "turn_number", nullable = false)
    val turnNumber: Int = 1,
    
    @Column(name = "choice_id")
    val choiceId: Long?,
    
    @Column(name = "user_input", columnDefinition = "TEXT")
    val userInput: String?,
    
    @Column(name = "turn_type", nullable = false)
    val turnType: String = "text", // text, voice, choice
    
    @Column(name = "score_delta", nullable = false)
    val scoreDelta: Int = 0,
    
    @Column(name = "feedback", columnDefinition = "TEXT")
    val feedback: String?,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
