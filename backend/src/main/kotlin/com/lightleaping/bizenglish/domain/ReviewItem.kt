package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "ScenarioReviewItem")
@Table(name = "review_item")
data class ReviewItem(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(nullable = false)
    val userId: Long,
    
    @Column(nullable = false)
    val scenarioId: String,
    
    @Column(nullable = false)
    val stageId: String,
    
    @Column(nullable = false)
    val originalText: String, // 사용자가 입력한 원본 텍스트
    
    @Column(nullable = false)
    val correctedText: String, // 교정된 텍스트
    
    @Column(nullable = false)
    val explanation: String, // 교정 설명
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val itemType: ReviewItemType,
    
    @Column(nullable = false)
    val keyPhrases: String = "", // JSON 형태의 키 프레이즈
    
    @Column(nullable = false)
    val difficulty: String,
    
    @Column(nullable = false)
    val score: Int, // 해당 항목의 점수
    
    @Column(nullable = false)
    val isReviewed: Boolean = false,
    
    @Column(nullable = false)
    val reviewCount: Int = 0,
    
    @Column(nullable = false)
    val lastReviewedAt: LocalDateTime? = null,
    
    @Column(nullable = false)
    val nextReviewAt: LocalDateTime,
    
    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)

enum class ReviewItemType {
    GRAMMAR_CORRECTION,    // 문법 교정
    VOCABULARY_IMPROVEMENT, // 어휘 개선
    KEY_PHRASE_USAGE,      // 키 프레이즈 사용
    PRONUNCIATION_FEEDBACK, // 발음 피드백
    CULTURAL_ADJUSTMENT,   // 문화적 조정
    BUSINESS_EXPRESSION    // 비즈니스 표현
}

enum class ReviewType {
    WRONG_ANSWER,        // 오답
    KEY_PHRASE_MISSING,  // Key Phrase 미사용
    GRAMMAR_ERROR,       // 문법 오류
    TONE_IMPROVEMENT,    // 톤 개선 필요
    BUSINESS_EXPRESSION  // 비즈니스 표현 개선
}

enum class ReviewDifficulty {
    EASY,    // 쉬움
    MEDIUM,  // 보통
    HARD     // 어려움
}
