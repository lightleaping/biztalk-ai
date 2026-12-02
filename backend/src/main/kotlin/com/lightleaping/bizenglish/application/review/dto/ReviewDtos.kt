package com.lightleaping.bizenglish.application.review.dto

import com.lightleaping.bizenglish.domain.ReviewDifficulty
import com.lightleaping.bizenglish.domain.ReviewType
import java.time.LocalDateTime

// 복습 항목 추가 요청
data class AddReviewRequest(
    val userId: Long,
    val originalText: String,
    val userResponse: String,
    val correctAnswer: String,
    val feedback: String,
    val scenarioContext: String? = null,
    val reviewType: ReviewType = ReviewType.WRONG_ANSWER,
    val keyPhrases: List<String> = emptyList(),
    val difficulty: ReviewDifficulty = ReviewDifficulty.MEDIUM,
    val priority: Int = 1,
    val aiFeedbackData: AiFeedbackData? = null
)

// 복습 항목 추가 응답
data class AddReviewResponse(
    val success: Boolean,
    val message: String,
    val reviewItem: ReviewItemDto? = null
)

// 오늘의 복습 요청
data class TodayReviewRequest(
    val userId: Long,
    val maxItems: Int = 5,           // 최대 복습 항목 수
    val includeTypes: List<ReviewType> = emptyList(), // 포함할 복습 타입
    val difficulty: ReviewDifficulty? = null,         // 특정 난이도만
    val priority: Int? = null         // 특정 우선순위 이상
)

// 오늘의 복습 응답
data class TodayReviewResponse(
    val success: Boolean,
    val message: String,
    val reviewItems: List<ReviewItemDto> = emptyList(),
    val totalCount: Int = 0,
    val dailyGoal: Int = 5,          // 일일 목표
    val completedToday: Int = 0,     // 오늘 완료한 수
    val streak: Int = 0,             // 연속 학습 일수
    val nextReviewTime: Long? = null // 다음 복습 시간
)

// 복습 항목 DTO
data class ReviewItemDto(
    val id: Long,
    val userId: Long,
    val originalText: String,
    val userResponse: String,
    val correctAnswer: String,
    val feedback: String,
    val scenarioContext: String? = null,
    val createdAt: LocalDateTime,
    val reviewCount: Int,
    val isMastered: Boolean,
    val lastReviewedAt: LocalDateTime? = null,
    val reviewType: ReviewType,
    val keyPhrases: List<String>,
    val difficulty: ReviewDifficulty,
    val priority: Int,
    val aiFeedbackData: AiFeedbackData? = null
)

// 복습 완료 요청
data class CompleteReviewRequest(
    val userId: Long,
    val reviewItemId: Long,
    val isMastered: Boolean // true: 익숙해짐, false: 다시 복습
)

// 복습 완료 응답
data class CompleteReviewResponse(
    val success: Boolean,
    val message: String,
    val reviewItem: ReviewItemDto? = null
)

// 복습 진행률
data class ReviewProgress(
    val totalItems: Int,
    val masteredItems: Int,
    val pendingItems: Int,
    val todayReviewed: Int,
    val streak: Int,
    val nextReviewTime: Long?
)

// AI 피드백 데이터 (JSON으로 저장)
data class AiFeedbackData(
    val intentScore: Int,
    val toneScore: Int,
    val informationScore: Int,
    val languageScore: Int,
    val keyPhrasesUsed: List<String> = emptyList(),
    val suggestions: List<String> = emptyList()
)
