package com.lightleaping.bizenglish.application.review

import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.repository.ReviewItemRepository
import com.lightleaping.bizenglish.repository.ReviewSessionRepository
import org.springframework.stereotype.Service
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Service
class ReviewService(
    private val reviewItemRepository: ReviewItemRepository,
    private val reviewSessionRepository: ReviewSessionRepository,
    private val objectMapper: ObjectMapper
) {
    
    fun addReviewItem(
        userId: Long,
        scenarioId: String,
        stageId: String,
        originalText: String,
        correctedText: String,
        explanation: String,
        itemType: ReviewItemType,
        keyPhrases: List<String>,
        difficulty: String,
        score: Int
    ): ReviewItem {
        val reviewItem = ReviewItem(
            userId = userId,
            scenarioId = scenarioId,
            stageId = stageId,
            originalText = originalText,
            correctedText = correctedText,
            explanation = explanation,
            itemType = itemType,
            keyPhrases = objectMapper.writeValueAsString(keyPhrases),
            difficulty = difficulty,
            score = score,
            nextReviewAt = calculateNextReviewTime(score, 0)
        )
        
        val saved = reviewItemRepository.save(reviewItem)
        println("📚 Review item added: ${itemType} for user $userId")
        return saved
    }
    
    fun getTodayReviewItems(userId: Long, limit: Int = 5): List<ReviewItem> {
        val now = LocalDateTime.now()
        val dueItems = reviewItemRepository.findByUserIdAndNextReviewAtBefore(userId, now)
        
        // 우선순위: 점수가 낮은 것, 오래된 것, 어려운 것
        return dueItems.sortedWith(compareBy<ReviewItem> { it.score }
            .thenBy { it.createdAt }
            .thenBy { when (it.difficulty) {
                "beginner" -> 1
                "intermediate" -> 2
                "advanced" -> 3
                else -> 2
            } })
            .take(limit)
    }
    
    fun getReviewStatistics(userId: Long): Map<String, Any> {
        val now = LocalDateTime.now()
        val pendingCount = reviewItemRepository.countPendingReviews(userId)
        val dueCount = reviewItemRepository.countDueReviews(userId, now)
        val totalItems = reviewItemRepository.findByUserIdAndIsReviewedFalse(userId).size
        
        val recentSessions = reviewSessionRepository.findByUserIdOrderByStartedAtDesc(userId)
            .take(7) // 최근 7일
        
        val averageScore = if (recentSessions.isNotEmpty()) {
            recentSessions.map { session: ReviewSession ->
                if (session.completedItems > 0) {
                    session.correctAnswers.toDouble() / session.completedItems * 100
                } else 0.0
            }.average()
        } else 0.0
        
        val streak = calculateStreak(userId)
        
        return mapOf(
            "pendingReviews" to pendingCount,
            "dueReviews" to dueCount,
            "totalItems" to totalItems,
            "averageScore" to averageScore,
            "streak" to streak,
            "recentSessions" to recentSessions.map { session: ReviewSession ->
                mapOf(
                    "date" to session.startedAt,
                    "totalItems" to session.totalItems,
                    "reviewedItems" to session.completedItems,
                    "correctAnswers" to session.correctAnswers,
                    "averageScore" to if (session.completedItems > 0) {
                        session.correctAnswers.toDouble() / session.completedItems * 100
                    } else 0.0,
                    "duration" to session.timeSpent,
                    "isCompleted" to session.isCompleted
                )
            }
        )
    }
    
    fun startReviewSession(userId: Long): Map<String, Any> {
        val reviewItems = getTodayReviewItems(userId, 5)
        
        if (reviewItems.isEmpty()) {
            return mapOf(
                "success" to false,
                "message" to "No review items available",
                "items" to emptyList<Any>()
            )
        }
        
        val session = ReviewSession(
            userId = userId,
            startedAt = LocalDateTime.now(),
            totalItems = reviewItems.size
        )
        
        val savedSession = reviewSessionRepository.save(session)
        
        return mapOf(
            "success" to true,
            "sessionId" to savedSession.id,
            "items" to reviewItems.map { item ->
                mapOf(
                    "id" to item.id,
                    "originalText" to item.originalText,
                    "correctedText" to item.correctedText,
                    "explanation" to item.explanation,
                    "itemType" to item.itemType,
                    "keyPhrases" to objectMapper.readValue(item.keyPhrases, List::class.java),
                    "difficulty" to item.difficulty,
                    "score" to item.score,
                    "scenarioId" to item.scenarioId,
                    "stageId" to item.stageId
                )
            }
        )
    }
    
    fun submitReviewAnswer(
        sessionId: Long,
        itemId: Long,
        userAnswer: String,
        isCorrect: Boolean,
        timeSpent: Int
    ): Map<String, Any> {
        val item = reviewItemRepository.findById(itemId).orElse(null)
        if (item == null) {
            return mapOf("success" to false, "error" to "Review item not found")
        }
        
        val session = reviewSessionRepository.findById(sessionId).orElse(null)
        if (session == null) {
            return mapOf("success" to false, "error" to "Review session not found")
        }
        
        // 복습 항목 업데이트
        val newReviewCount = item.reviewCount + 1
        val newScore = if (isCorrect) {
            minOf(100, item.score + 10)
        } else {
            maxOf(0, item.score - 5)
        }
        
        val updatedItem = item.copy(
            reviewCount = newReviewCount,
            lastReviewedAt = LocalDateTime.now(),
            nextReviewAt = calculateNextReviewTime(newScore, newReviewCount),
            isReviewed = newScore >= 80
        )
        
        reviewItemRepository.save(updatedItem)
        
        // 세션 업데이트
        val updatedSession = session.copy(
            completedItems = session.completedItems + 1,
            correctAnswers = if (isCorrect) session.correctAnswers + 1 else session.correctAnswers,
            incorrectAnswers = if (!isCorrect) session.incorrectAnswers + 1 else session.incorrectAnswers,
            timeSpent = session.timeSpent + timeSpent
        )
        
        reviewSessionRepository.save(updatedSession)
        
        return mapOf(
            "success" to true,
            "isCorrect" to isCorrect,
            "newScore" to newScore,
            "nextReviewAt" to updatedItem.nextReviewAt,
            "isCompleted" to updatedItem.isReviewed
        )
    }
    
    private fun calculateNextReviewTime(score: Int, reviewCount: Int): LocalDateTime {
        val now = LocalDateTime.now()
        
        return when {
            score >= 90 -> now.plusDays(7) // 1주일 후
            score >= 80 -> now.plusDays(3) // 3일 후
            score >= 70 -> now.plusDays(1) // 1일 후
            score >= 60 -> now.plusHours(12) // 12시간 후
            else -> now.plusHours(6) // 6시간 후
        }
    }
    
    private fun calculateSessionAverageScore(session: ReviewSession, isCorrect: Boolean): Double {
        val totalAnswers = session.completedItems
        val correctAnswers = session.correctAnswers + if (isCorrect) 1 else 0
        return if (totalAnswers + 1 > 0) {
            correctAnswers.toDouble() / (totalAnswers + 1) * 100
        } else 0.0
    }
    
    private fun calculateStreak(userId: Long): Int {
        val now = LocalDateTime.now()
        var streak = 0
        var currentDate = now.toLocalDate()
        
        while (true) {
            val startOfDay = currentDate.atStartOfDay()
            val endOfDay = currentDate.atTime(23, 59, 59)
            
            val sessionsOnDay = reviewSessionRepository.findByUserIdAndStartedAtBetween(
                userId, startOfDay, endOfDay
            )
            
            if (sessionsOnDay.isEmpty()) {
                break
            }
            
            streak++
            currentDate = currentDate.minusDays(1)
        }
        
        return streak
    }
    
    fun getReviewHistory(userId: Long, days: Int = 30): List<Map<String, Any>> {
        val endDate = LocalDateTime.now()
        val startDate = endDate.minusDays(days.toLong())
        
        val sessions = reviewSessionRepository.findByUserIdAndStartedAtBetween(userId, startDate, endDate)
        
        return sessions.map { session: ReviewSession ->
            mapOf(
                "id" to session.id,
                "date" to session.startedAt,
                "totalItems" to session.totalItems,
                "reviewedItems" to session.completedItems,
                "correctAnswers" to session.correctAnswers,
                "averageScore" to if (session.completedItems > 0) {
                    session.correctAnswers.toDouble() / session.completedItems * 100
                } else 0.0,
                "duration" to session.timeSpent,
                "isCompleted" to session.isCompleted
            )
        }
    }
}
