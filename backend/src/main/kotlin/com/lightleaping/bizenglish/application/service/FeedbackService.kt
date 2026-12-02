package com.lightleaping.bizenglish.application.service

import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.domain.session.SessionTurn
import com.lightleaping.bizenglish.domain.session.SessionTurnRepository
import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.repository.*
import com.lightleaping.bizenglish.application.dto.*
import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.application.ai.OpenAIFeedbackService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.*

@Service
@Transactional
class FeedbackService(
    private val detailedFeedbackRepository: DetailedFeedbackRepository,
    private val feedbackCategoryRepository: FeedbackCategoryRepository,
    private val userFeedbackStatsRepository: UserFeedbackStatsRepository,
    private val feedbackHistoryRepository: FeedbackHistoryRepository,
    private val sessionTurnRepository: SessionTurnRepository,
    private val sessionRepository: SessionRepository,
    private val openAIFeedbackService: OpenAIFeedbackService,
    private val objectMapper: ObjectMapper
) {
    
    fun generateDetailedFeedback(sessionTurnId: Long, userInput: String): DetailedFeedback {
        val sessionTurn = sessionTurnRepository.findById(sessionTurnId)
            .orElseThrow { IllegalArgumentException("세션 턴을 찾을 수 없습니다: $sessionTurnId") }
        
        val analysis = analyzeUserInput(userInput)
        
        val feedback = DetailedFeedback(
            sessionTurnId = sessionTurnId,
            userId = sessionRepository.findById(sessionTurn.sessionId)
                .orElseThrow { IllegalArgumentException("세션을 찾을 수 없습니다: ${sessionTurn.sessionId}") }
                .userId,
            originalInput = userInput,
            correctedText = analysis.correctedText,
            grammarScore = analysis.grammarScore,
            politenessScore = analysis.politenessScore,
            clarityScore = analysis.clarityScore,
            businessAppropriatenessScore = analysis.businessAppropriatenessScore,
            overallScore = analysis.overallScore,
            detailedAnalysis = objectMapper.writeValueAsString(analysis.detailedAnalysis),
            suggestions = objectMapper.writeValueAsString(analysis.suggestions),
            keyPhrasesUsed = objectMapper.writeValueAsString(analysis.keyPhrasesUsed),
            keyPhrasesMissed = objectMapper.writeValueAsString(analysis.keyPhrasesMissed),
            createdAt = LocalDateTime.now()
        )
        
        return detailedFeedbackRepository.save(feedback)
    }
    
    fun getFeedbackBySessionTurn(sessionTurnId: Long): DetailedFeedback? {
        return detailedFeedbackRepository.findBySessionTurnId(sessionTurnId)
    }
    
    fun getFeedbackHistory(userId: Long, limit: Int): List<DetailedFeedback> {
        return detailedFeedbackRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .take(limit)
    }
    
    fun updateFeedbackStats(userId: Long, feedback: DetailedFeedback) {
        val categories = listOf("grammar", "politeness", "clarity", "business_appropriateness")
        
        categories.forEach { category ->
            val stats = userFeedbackStatsRepository.findByUserIdAndCategoryName(userId, category)
                ?: UserFeedbackStats(
                    userId = userId,
                    categoryName = category,
                    averageScore = 0.0,
                    totalAttempts = 0,
                    improvementTrend = "[]",
                    weakAreas = "[]",
                    strongAreas = "[]",
                    lastUpdated = LocalDateTime.now()
                )
            
            val score = when (category) {
                "grammar" -> feedback.grammarScore.toDouble()
                "politeness" -> feedback.politenessScore.toDouble()
                "clarity" -> feedback.clarityScore.toDouble()
                "business_appropriateness" -> feedback.businessAppropriatenessScore.toDouble()
                else -> 0.0
            }
            
            val newAverageScore = (stats.averageScore * stats.totalAttempts + score) / (stats.totalAttempts + 1)
            
            val updatedStats = stats.copy(
                averageScore = newAverageScore,
                totalAttempts = stats.totalAttempts + 1,
                lastUpdated = LocalDateTime.now()
            )
            
            userFeedbackStatsRepository.save(updatedStats)
        }
    }
    
    fun getWeakAreas(userId: Long): List<String> {
        val stats = userFeedbackStatsRepository.findByUserId(userId)
        return stats.filter { it.averageScore < 70.0 }
            .map { it.categoryName }
    }
    
    fun getImprovementSuggestions(userId: Long): List<String> {
        val weakAreas = getWeakAreas(userId)
        return weakAreas.map { area ->
            when (area) {
                "grammar" -> "Focus on improving your grammar accuracy. Practice common business phrases."
                "politeness" -> "Work on using more polite expressions in professional settings."
                "clarity" -> "Try to be more specific and clear in your communication."
                "business_appropriateness" -> "Use more formal business language and avoid casual expressions."
                else -> "Continue practicing to improve your overall communication skills."
            }
        }
    }
    
    fun trackFeedbackAction(feedbackId: Long, userId: Long, action: String) {
        val history = FeedbackHistory(
            userId = userId,
            feedbackId = feedbackId,
            action = action,
            timestamp = LocalDateTime.now()
        )
        
        feedbackHistoryRepository.save(history)
    }
    
    private fun analyzeUserInput(userInput: String): FeedbackAnalysis {
        val result = openAIFeedbackService.generateDetailedFeedback(userInput, "비즈니스 영어 시나리오 응답")
        fun score(key: String) = ((result[key] as Number).toInt()).coerceIn(0, 100)
        @Suppress("UNCHECKED_CAST")
        val details = (result["detailedAnalysis"] as Map<String, Any>).mapValues { it.value.toString() }
        fun stringList(key: String) = (result[key] as List<*>).mapNotNull { it?.toString() }
        return FeedbackAnalysis(
            correctedText = result["correctedText"].toString(),
            grammarScore = score("grammarScore"),
            politenessScore = score("politenessScore"),
            clarityScore = score("clarityScore"),
            businessAppropriatenessScore = score("businessAppropriatenessScore"),
            overallScore = score("overallScore"),
            detailedAnalysis = details,
            suggestions = stringList("suggestions"),
            keyPhrasesUsed = stringList("keyPhrasesUsed"),
            keyPhrasesMissed = stringList("keyPhrasesMissed")
        )
    }
}

data class FeedbackAnalysis(
    val correctedText: String,
    val grammarScore: Int,
    val politenessScore: Int,
    val clarityScore: Int,
    val businessAppropriatenessScore: Int,
    val overallScore: Int,
    val detailedAnalysis: Map<String, String>,
    val suggestions: List<String>,
    val keyPhrasesUsed: List<String>,
    val keyPhrasesMissed: List<String>
)
