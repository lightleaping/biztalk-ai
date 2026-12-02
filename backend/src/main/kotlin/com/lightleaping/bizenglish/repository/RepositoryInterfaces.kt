package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface CharacterRepository : JpaRepository<Character, Long> {
    fun findByIsActiveTrue(): List<Character>
    fun findByName(name: String): Character?
}

@Repository
interface UserCharacterRelationshipRepository : JpaRepository<UserCharacterRelationship, Long> {
    fun findByUserIdAndCharacterId(userId: Long, characterId: Long): UserCharacterRelationship?
    fun findByUserId(userId: Long): List<UserCharacterRelationship>
}

@Repository
interface FreeConversationSessionRepository : JpaRepository<FreeConversationSession, Long> {
    fun findByUserId(userId: Long): List<FreeConversationSession>
    fun findByUserIdAndCharacterId(userId: Long, characterId: Long): List<FreeConversationSession>
}

@Repository
interface ConversationMessageRepository : JpaRepository<ConversationMessage, Long> {
    fun findBySessionIdOrderByTimestampDesc(sessionId: Long): List<ConversationMessage>
    fun countBySessionId(sessionId: Long): Long
}

@Repository
interface DetailedFeedbackRepository : JpaRepository<DetailedFeedback, Long> {
    fun findBySessionTurnId(sessionTurnId: Long): DetailedFeedback?
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<DetailedFeedback>
}

@Repository
interface FeedbackCategoryRepository : JpaRepository<FeedbackCategory, Long> {
    fun findByIsActiveTrue(): List<FeedbackCategory>
    fun findByName(name: String): FeedbackCategory?
}

@Repository
interface UserFeedbackStatsRepository : JpaRepository<UserFeedbackStats, Long> {
    fun findByUserId(userId: Long): List<UserFeedbackStats>
    fun findByUserIdAndCategoryName(userId: Long, categoryName: String): UserFeedbackStats?
}

@Repository
interface FeedbackHistoryRepository : JpaRepository<FeedbackHistory, Long> {
    fun findByUserId(userId: Long): List<FeedbackHistory>
    fun findByFeedbackId(feedbackId: Long): List<FeedbackHistory>
}

@Repository
interface ReviewQueueRepository : JpaRepository<ReviewQueue, Long> {
    fun findByUserIdAndStatusOrderByScheduledAtAsc(userId: Long, status: String): List<ReviewQueue>
    fun findByUserIdAndScheduledAtLessThanEqualAndStatus(userId: Long, scheduledAt: LocalDateTime, status: String): List<ReviewQueue>
    fun findByUserIdAndStatus(userId: Long, status: String): List<ReviewQueue>
    fun findByReviewItemId(reviewItemId: Long): ReviewQueue?
}

@Repository
interface ReviewSessionRepository : JpaRepository<ReviewSession, Long> {
    fun findByUserId(userId: Long): List<ReviewSession>
    fun findByUserIdAndStartedAtBetween(userId: Long, startDate: LocalDateTime, endDate: LocalDateTime): List<ReviewSession>
    fun findByUserIdOrderByStartedAtDesc(userId: Long): List<ReviewSession>
}

@Repository
interface ReviewStatisticsRepository : JpaRepository<ReviewStatistics, Long> {
    fun findByUserId(userId: Long): List<ReviewStatistics>
    fun findByUserIdAndDate(userId: Long, date: java.time.LocalDate): ReviewStatistics?
}

@Repository
interface ReviewItemHistoryRepository : JpaRepository<ReviewItemHistory, Long> {
    fun findBySessionId(sessionId: Long): List<ReviewItemHistory>
    fun findByUserId(userId: Long): List<ReviewItemHistory>
}

@Repository
interface SpacedRepetitionSettingsRepository : JpaRepository<SpacedRepetitionSettings, Long> {
    fun findByUserId(userId: Long): SpacedRepetitionSettings?
}

@Repository
interface ScenarioEndingRepository : JpaRepository<ScenarioEnding, Long> {
    fun findByScenarioIdAndIsActiveTrue(scenarioId: Long): List<ScenarioEnding>
    fun findByScenarioId(scenarioId: Long): List<ScenarioEnding>
    fun countByIsActiveTrue(): Long
}

@Repository
interface UserEndingRepository : JpaRepository<UserEnding, Long> {
    fun findByUserIdOrderByAchievedAtDesc(userId: Long): List<UserEnding>
    fun findByUserIdAndEndingId(userId: Long, endingId: Long): List<UserEnding>
}

@Repository
interface EndingCollectionRepository : JpaRepository<EndingCollection, Long> {
    fun findByUserId(userId: Long): EndingCollection?
}

@Repository
interface UserBadgeAchievementRepository : JpaRepository<UserBadgeAchievement, Long> {
    fun findByUserIdOrderByAchievedAtDesc(userId: Long): List<UserBadgeAchievement>
    fun findByBadgeIdOrderByAchievedAtAsc(badgeId: Long): List<UserBadgeAchievement>
    fun findByUserIdAndBadgeId(userId: Long, badgeId: Long): UserBadgeAchievement?
}

@Repository
interface AudioFileRepository : JpaRepository<AudioFile, Long> {
    fun findByUserId(userId: Long): List<AudioFile>
    fun findByExpiresAtLessThan(expiresAt: LocalDateTime): List<AudioFile>
}

@Repository
interface ApiUsageLogRepository : JpaRepository<ApiUsageLog, Long> {
    fun findByUserId(userId: Long): List<ApiUsageLog>
    fun findByApiType(apiType: String): List<ApiUsageLog>
    fun findByUserIdAndApiType(userId: Long, apiType: String): List<ApiUsageLog>
}
