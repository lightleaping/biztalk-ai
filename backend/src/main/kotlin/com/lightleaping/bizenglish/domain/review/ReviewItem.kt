package com.lightleaping.bizenglish.domain.review

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "ReviewSystemItem")
@Table(name = "review_system_items")
data class ReviewItem(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "original_text", nullable = false, columnDefinition = "TEXT")
    val originalText: String,
    
    @Column(name = "user_response", nullable = false, columnDefinition = "TEXT")
    val userResponse: String,
    
    @Column(name = "correct_answer", nullable = false, columnDefinition = "TEXT")
    val correctAnswer: String,
    
    @Column(name = "feedback", nullable = false, columnDefinition = "TEXT")
    val feedback: String,
    
    @Column(name = "scenario_context")
    val scenarioContext: String? = null,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "review_count", nullable = false)
    val reviewCount: Int = 0,
    
    @Column(name = "is_mastered", nullable = false)
    val isMastered: Boolean = false,
    
    @Column(name = "last_reviewed_at")
    val lastReviewedAt: LocalDateTime? = null,
    
    @Enumerated(EnumType.STRING)
    @Column(name = "review_type", nullable = false)
    val reviewType: ReviewType = ReviewType.WRONG_ANSWER,
    
    @ElementCollection
    @CollectionTable(name = "review_key_phrases", joinColumns = [JoinColumn(name = "review_item_id")])
    @Column(name = "key_phrase")
    val keyPhrases: List<String> = emptyList(),
    
    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false)
    val difficulty: ReviewDifficulty = ReviewDifficulty.MEDIUM,
    
    @Column(name = "priority", nullable = false)
    val priority: Int = 1, // 1=높음, 2=보통, 3=낮음
    
    @Column(name = "ai_feedback_data", columnDefinition = "JSON")
    val aiFeedbackData: String? = null // JSON 형태로 저장
)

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
