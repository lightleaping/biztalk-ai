package com.lightleaping.bizenglish.application.service

import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.repository.*
import com.lightleaping.bizenglish.application.dto.*
import com.lightleaping.bizenglish.application.badge.BadgeService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.LocalDate
import java.util.*
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

@Service
@Transactional
class ReviewQueueService(
    private val reviewQueueRepository: ReviewQueueRepository,
    private val reviewItemRepository: ReviewItemRepository,
    private val reviewSessionRepository: ReviewSessionRepository,
    private val reviewStatisticsRepository: ReviewStatisticsRepository,
    private val reviewItemHistoryRepository: ReviewItemHistoryRepository,
    private val spacedRepetitionSettingsRepository: SpacedRepetitionSettingsRepository,
    private val badgeService: BadgeService,
    private val objectMapper: ObjectMapper
) {
    fun requireSessionOwnership(sessionId: Long, userId: Long) {
        val session = reviewSessionRepository.findById(sessionId).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "복습 세션을 찾을 수 없습니다.")
        }
        if (session.userId != userId) throw ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 복습 세션에는 접근할 수 없습니다.")
    }
    
    fun addToReviewQueue(userId: Long, reviewItemId: Long, priority: Int): ReviewQueue {
        val scheduledAt = LocalDateTime.now().plusDays(1) // 기본적으로 다음날
        
        val reviewQueue = ReviewQueue(
            userId = userId,
            reviewItemId = reviewItemId,
            scheduledAt = scheduledAt,
            priority = priority,
            createdAt = LocalDateTime.now()
        )
        
        return reviewQueueRepository.save(reviewQueue)
    }
    
    fun getReviewQueue(userId: Long, limit: Int): List<ReviewQueue> {
        return reviewQueueRepository.findByUserIdAndStatusOrderByScheduledAtAsc(userId, "pending")
            .take(limit)
    }
    
    fun startReviewSession(userId: Long, sessionType: String): ReviewSession {
        val session = ReviewSession(
            userId = userId,
            startedAt = LocalDateTime.now(),
            sessionType = sessionType
        )
        
        return reviewSessionRepository.save(session)
    }
    
    fun submitReviewAnswer(sessionId: Long, reviewItemId: Long, userAnswer: String): ReviewItemHistory {
        val session = reviewSessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("복습 세션을 찾을 수 없습니다: $sessionId") }
        
        val reviewItem = reviewItemRepository.findById(reviewItemId)
            .orElseThrow { IllegalArgumentException("복습 항목을 찾을 수 없습니다: $reviewItemId") }
        if (reviewItem.userId != session.userId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 복습 항목은 제출할 수 없습니다.")
        }
        
        val isCorrect = evaluateAnswer(userAnswer, reviewItem.correctedText)
        val difficulty = determineDifficulty(userAnswer, reviewItem.correctedText)
        
        val history = ReviewItemHistory(
            reviewItemId = reviewItemId,
            userId = session.userId,
            sessionId = sessionId,
            userAnswer = userAnswer,
            isCorrect = isCorrect,
            responseTime = 30, // 실제로는 측정된 시간
            difficulty = difficulty.name,
            reviewedAt = LocalDateTime.now()
        )
        
        val saved = reviewItemHistoryRepository.save(history)
        badgeService.checkAndAwardBadges(
            session.userId,
            "review_completed",
            mapOf("userId" to session.userId)
        )
        return saved
    }
    
    fun completeReviewSession(sessionId: Long): ReviewSession {
        val session = reviewSessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("복습 세션을 찾을 수 없습니다: $sessionId") }
        
        val histories = reviewItemHistoryRepository.findBySessionId(sessionId)
        val correctAnswers = histories.count { it.isCorrect }
        val totalItems = histories.size
        
        val completedSession = session.copy(
            endedAt = LocalDateTime.now(),
            totalItems = totalItems,
            completedItems = totalItems,
            correctAnswers = correctAnswers,
            incorrectAnswers = totalItems - correctAnswers,
            isCompleted = true
        )
        
        return reviewSessionRepository.save(completedSession)
    }
    
    fun updateSpacedRepetition(reviewItemId: Long, performance: String): ReviewQueue {
        val reviewQueue = reviewQueueRepository.findByReviewItemId(reviewItemId)
            ?: throw IllegalArgumentException("복습 큐 항목을 찾을 수 없습니다: $reviewItemId")
        
        val nextReviewAt = calculateNextReview(reviewItemId, performance)
        val newEaseFactor = updateEaseFactor(reviewItemId, performance)
        val newIntervalDays = calculateIntervalDays(newEaseFactor, reviewQueue.attempts + 1)
        
        val updatedQueue = reviewQueue.copy(
            attempts = reviewQueue.attempts + 1,
            lastAttemptAt = LocalDateTime.now(),
            nextReviewAt = nextReviewAt,
            intervalDays = newIntervalDays,
            easeFactor = newEaseFactor,
            status = if (performance == "perfect") "completed" else "pending"
        )
        
        return reviewQueueRepository.save(updatedQueue)
    }
    
    fun getReviewStatistics(userId: Long, days: Int): ReviewStatistics {
        val startDate = LocalDate.now().minusDays(days.toLong()).atStartOfDay()
        val endDate = LocalDate.now().atTime(23, 59, 59)
        
        val sessions = reviewSessionRepository.findByUserIdAndStartedAtBetween(userId, startDate, endDate)
        val totalReviews = sessions.sumOf { it.totalItems }
        val correctReviews = sessions.sumOf { it.correctAnswers }
        val incorrectReviews = sessions.sumOf { it.incorrectAnswers }
        val averageScore = if (totalReviews > 0) (correctReviews.toDouble() / totalReviews) * 100 else 0.0
        val timeSpent = sessions.sumOf { it.timeSpent }
        
        return ReviewStatistics(
            userId = userId,
            date = LocalDate.now(),
            totalReviews = totalReviews,
            correctReviews = correctReviews,
            incorrectReviews = incorrectReviews,
            averageScore = averageScore,
            timeSpent = timeSpent,
            lastUpdated = LocalDateTime.now()
        )
    }
    
    fun getDueItems(userId: Long): List<ReviewQueue> {
        val now = LocalDateTime.now()
        return reviewQueueRepository.findByUserIdAndScheduledAtLessThanEqualAndStatus(userId, now, "pending")
    }
    
    fun scheduleReviewItems(userId: Long): List<ReviewQueue> {
        val dueItems = getDueItems(userId)
        val settings = spacedRepetitionSettingsRepository.findByUserId(userId)
            ?: getDefaultSettings(userId)
        
        return dueItems.take(settings.reviewCardsPerDay)
    }
    
    fun optimizeReviewSchedule(userId: Long): List<ReviewQueue> {
        val settings = spacedRepetitionSettingsRepository.findByUserId(userId)
            ?: getDefaultSettings(userId)
        
        val allItems = reviewQueueRepository.findByUserIdAndStatus(userId, "pending")
        val optimizedItems = allItems.sortedWith(compareBy<ReviewQueue> { it.priority }
            .thenBy { it.scheduledAt })
            .take(settings.reviewCardsPerDay)
        
        return optimizedItems
    }
    
    private fun evaluateAnswer(userAnswer: String, correctAnswer: String): Boolean {
        // 간단한 답안 평가 로직 (실제로는 더 정교한 평가 필요)
        val similarity = calculateSimilarity(userAnswer.lowercase(), correctAnswer.lowercase())
        return similarity > 0.7
    }
    
    private fun determineDifficulty(userAnswer: String, correctAnswer: String): ReviewDifficulty {
        val similarity = calculateSimilarity(userAnswer.lowercase(), correctAnswer.lowercase())
        return when {
            similarity > 0.8 -> ReviewDifficulty.EASY
            similarity > 0.6 -> ReviewDifficulty.MEDIUM
            else -> ReviewDifficulty.HARD
        }
    }
    
    private fun calculateSimilarity(str1: String, str2: String): Double {
        // 간단한 유사도 계산 (실제로는 더 정교한 알고리즘 사용)
        val words1 = str1.split(" ").toSet()
        val words2 = str2.split(" ").toSet()
        val intersection = words1.intersect(words2)
        val union = words1.union(words2)
        return if (union.isNotEmpty()) intersection.size.toDouble() / union.size else 0.0
    }
    
    private fun calculateNextReview(reviewItemId: Long, performance: String): LocalDateTime {
        val reviewQueue = reviewQueueRepository.findByReviewItemId(reviewItemId)
            ?: return LocalDateTime.now().plusDays(1)
        
        val intervalDays = when (performance) {
            "perfect" -> reviewQueue.intervalDays * 2
            "good" -> reviewQueue.intervalDays
            "hard" -> 1
            else -> 1
        }
        
        return LocalDateTime.now().plusDays(intervalDays.toLong())
    }
    
    private fun updateEaseFactor(reviewItemId: Long, performance: String): Double {
        val reviewQueue = reviewQueueRepository.findByReviewItemId(reviewItemId)
            ?: return 2.5
        
        val delta = when (performance) {
            "perfect" -> 0.15
            "good" -> 0.0
            "hard" -> -0.15
            else -> -0.2
        }
        
        return (reviewQueue.easeFactor + delta).coerceIn(1.3, 2.5)
    }
    
    private fun calculateIntervalDays(easeFactor: Double, attempts: Int): Int {
        return when (attempts) {
            1 -> 1
            2 -> 6
            else -> (attempts * easeFactor).toInt().coerceAtLeast(1)
        }
    }
    
    private fun getDefaultSettings(userId: Long): SpacedRepetitionSettings {
        val settings = SpacedRepetitionSettings(
            userId = userId,
            algorithm = "SM-2",
            initialInterval = 1,
            maxInterval = 365,
            easeFactorMin = 1.3,
            easeFactorMax = 2.5,
            newCardsPerDay = 20,
            reviewCardsPerDay = 100,
            isActive = true
        )
        
        return spacedRepetitionSettingsRepository.save(settings)
    }
}
