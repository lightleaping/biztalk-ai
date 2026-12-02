package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "detailed_feedback")
data class DetailedFeedback(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "session_turn_id", nullable = false)
    val sessionTurnId: Long,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "original_input", columnDefinition = "TEXT")
    val originalInput: String,
    
    @Column(name = "corrected_text", columnDefinition = "TEXT")
    val correctedText: String,
    
    @Column(name = "grammar_score")
    val grammarScore: Int, // 0-100
    
    @Column(name = "politeness_score")
    val politenessScore: Int, // 0-100
    
    @Column(name = "clarity_score")
    val clarityScore: Int, // 0-100
    
    @Column(name = "business_appropriateness_score")
    val businessAppropriatenessScore: Int, // 0-100
    
    @Column(name = "overall_score")
    val overallScore: Int, // 0-100
    
    @Column(name = "detailed_analysis", columnDefinition = "TEXT")
    val detailedAnalysis: String, // JSON: 상세 분석 결과
    
    @Column(name = "suggestions", columnDefinition = "TEXT")
    val suggestions: String, // JSON: 개선 제안
    
    @Column(name = "key_phrases_used", columnDefinition = "TEXT")
    val keyPhrasesUsed: String, // JSON: 사용된 키 프레이즈
    
    @Column(name = "key_phrases_missed", columnDefinition = "TEXT")
    val keyPhrasesMissed: String, // JSON: 놓친 키 프레이즈
    
    @Column(name = "pronunciation_score")
    val pronunciationScore: Double? = null, // 음성 피드백인 경우
    
    @Column(name = "fluency_score")
    val fluencyScore: Double? = null,
    
    @Column(name = "confidence_score")
    val confidenceScore: Double? = null,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
)
