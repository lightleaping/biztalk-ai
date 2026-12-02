package com.lightleaping.bizenglish.application.dto

import java.time.LocalDateTime
import java.time.LocalDate

// 공통 API 응답 DTO
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String? = null,
    val error: String? = null
) {
    companion object {
        fun <T> success(data: T): ApiResponse<T> = ApiResponse(true, data)
        fun <T> error(message: String): ApiResponse<T> = ApiResponse(false, null, null, message)
    }
}

// 시나리오 관련 DTO
data class ScenarioDto(
    val id: Long,
    val code: String,
    val title: String,
    val description: String?,
    val firstStageId: Long?,
    val createdAt: LocalDateTime?,
    val updatedAt: LocalDateTime?
)

data class ScenarioProgressDto(
    val scenarioId: Long,
    val totalSessions: Int,
    val completedSessions: Int,
    val averageScore: Double,
    val lastPlayedAt: LocalDateTime?,
    val bestScore: Double
)

data class SessionDto(
    val id: Long,
    val userId: Long,
    val scenarioId: Long,
    val currentStageId: Long?,
    val score: Int,
    val finalScore: Double?,
    val status: String,
    val mode: String,
    val duration: Int?,
    val hasHiddenChoice: Boolean,
    val isCompleted: Boolean,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

data class SessionTurnDto(
    val id: Long,
    val sessionId: Long,
    val stageId: Long,
    val turnNumber: Int,
    val choiceId: Long?,
    val userInput: String?,
    val turnType: String,
    val scoreDelta: Int,
    val feedback: String?,
    val createdAt: LocalDateTime
)

// 캐릭터 관련 DTO
data class CharacterDto(
    val id: Long,
    val name: String,
    val role: String,
    val personality: String,
    val background: String,
    val voiceSettings: String?,
    val avatarUrl: String?,
    val initialLikability: Int,
    val isActive: Boolean,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime
)

data class FreeConversationSessionDto(
    val id: Long,
    val userId: Long,
    val characterId: Long,
    val topic: String?,
    val context: String?,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime?,
    val messageCount: Int,
    val averageResponseTime: Double?,
    val satisfactionScore: Double?
)

data class ConversationMessageDto(
    val id: Long,
    val sessionId: Long,
    val senderType: String,
    val content: String,
    val timestamp: LocalDateTime,
    val messageType: String,
    val audioUrl: String?,
    val sentiment: String?,
    val isEdited: Boolean,
    val editHistory: String?
)

// 피드백 관련 DTO
data class DetailedFeedbackDto(
    val id: Long,
    val sessionTurnId: Long,
    val userId: Long,
    val originalInput: String,
    val correctedText: String,
    val grammarScore: Int,
    val politenessScore: Int,
    val clarityScore: Int,
    val businessAppropriatenessScore: Int,
    val overallScore: Int,
    val detailedAnalysis: String,
    val suggestions: String,
    val keyPhrasesUsed: String,
    val keyPhrasesMissed: String,
    val pronunciationScore: Double?,
    val fluencyScore: Double?,
    val confidenceScore: Double?,
    val createdAt: LocalDateTime
)

// 복습 큐 관련 DTO
data class ReviewQueueDto(
    val id: Long,
    val userId: Long,
    val reviewItemId: Long,
    val scheduledAt: LocalDateTime,
    val priority: Int,
    val status: String,
    val attempts: Int,
    val lastAttemptAt: LocalDateTime?,
    val nextReviewAt: LocalDateTime?,
    val intervalDays: Int,
    val easeFactor: Double,
    val createdAt: LocalDateTime
)

data class ReviewSessionDto(
    val id: Long,
    val userId: Long,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime?,
    val totalItems: Int,
    val completedItems: Int,
    val correctAnswers: Int,
    val incorrectAnswers: Int,
    val averageResponseTime: Double?,
    val sessionType: String,
    val isCompleted: Boolean
)

data class ReviewItemHistoryDto(
    val id: Long,
    val reviewItemId: Long,
    val userId: Long,
    val sessionId: Long,
    val userAnswer: String,
    val isCorrect: Boolean,
    val responseTime: Int,
    val difficulty: String,
    val feedback: String?,
    val reviewedAt: LocalDateTime
)

data class ReviewStatisticsDto(
    val id: Long,
    val userId: Long,
    val date: LocalDate,
    val totalReviews: Int,
    val correctReviews: Int,
    val incorrectReviews: Int,
    val averageScore: Double,
    val timeSpent: Int,
    val streakDays: Int,
    val longestStreak: Int,
    val lastUpdated: LocalDateTime
)

// 성취 관련 DTO
data class ScenarioEndingDto(
    val id: Long,
    val scenarioId: Long,
    val characterId: Long?,
    val endingName: String,
    val description: String,
    val endingType: String,
    val requirements: String,
    val rarity: String,
    val unlockMessage: String,
    val imageUrl: String?,
    val audioUrl: String?,
    val points: Int,
    val isActive: Boolean,
    val createdAt: LocalDateTime
)

data class UserEndingDto(
    val id: Long,
    val userId: Long,
    val endingId: Long,
    val sessionId: Long,
    val achievedAt: LocalDateTime,
    val score: Int,
    val playTime: Int,
    val choices: String,
    val isShared: Boolean,
    val shareCount: Int
)

data class EndingCollectionDto(
    val id: Long,
    val userId: Long,
    val totalEndings: Int,
    val unlockedEndings: Int,
    val perfectEndings: Int,
    val secretEndings: Int,
    val collectionProgress: Double,
    val lastUpdated: LocalDateTime
)

data class BadgeDto(
    val id: Long,
    val name: String,
    val description: String,
    val icon: String,
    val category: String,
    val criteria: String,
    val rarity: String,
    val points: Int,
    val isActive: Boolean,
    val createdAt: LocalDateTime
)

data class UserBadgeAchievementDto(
    val id: Long,
    val userId: Long,
    val badgeId: Long,
    val achievedAt: LocalDateTime,
    val achievementContext: String,
    val isNotified: Boolean,
    val isDisplayed: Boolean
)

data class BadgeProgressDto(
    val badgeId: Long,
    val badgeName: String,
    val progress: Double,
    val isCompleted: Boolean,
    val criteria: Map<String, Any>
)

// 요청 DTO
data class GenerateScenarioRequest(
    val userId: Long,
    val type: String,
    val difficulty: Int
)

data class StartScenarioRequest(
    val userId: Long,
    val scenarioId: Long
)

data class ProceedStageRequest(
    val sessionId: Long,
    val userInput: String
)

data class CompleteScenarioRequest(
    val sessionId: Long
)

data class UpdatePersonalityRequest(
    val personality: Map<String, Double>
)

data class StartConversationRequest(
    val userId: Long,
    val characterId: Long,
    val topic: String?
)

data class SendMessageRequest(
    val sessionId: Long,
    val content: String,
    val senderType: String
)

data class UpdateLikabilityRequest(
    val userId: Long,
    val characterId: Long,
    val delta: Double
)

data class UnlockEndingRequest(
    val userId: Long,
    val characterId: Long,
    val endingId: Long
)

data class GenerateFeedbackRequest(
    val sessionTurnId: Long,
    val userInput: String
)

data class UpdateFeedbackStatsRequest(
    val userId: Long,
    val sessionTurnId: Long
)

data class TrackFeedbackActionRequest(
    val feedbackId: Long,
    val userId: Long,
    val action: String
)

data class AddToReviewQueueRequest(
    val userId: Long,
    val reviewItemId: Long,
    val priority: Int
)

data class StartReviewSessionRequest(
    val userId: Long,
    val sessionType: String
)

data class SubmitReviewAnswerRequest(
    val sessionId: Long,
    val reviewItemId: Long,
    val userAnswer: String
)

data class CompleteReviewSessionRequest(
    val sessionId: Long
)

data class UpdateSpacedRepetitionRequest(
    val reviewItemId: Long,
    val performance: String
)

data class CheckEndingConditionsRequest(
    val sessionId: Long
)

data class ShareEndingRequest(
    val userEndingId: Long
)

data class CheckBadgeConditionsRequest(
    val userId: Long
)

data class AwardBadgeRequest(
    val userId: Long,
    val badgeId: Long,
    val context: Map<String, Any>
)
