package com.lightleaping.bizenglish.api.personalized

import com.lightleaping.bizenglish.application.ai.AiService
import com.lightleaping.bizenglish.domain.PersonalizedProfileRepository
import com.lightleaping.bizenglish.domain.PerformanceDataRepository
import com.lightleaping.bizenglish.domain.LearningInsightRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@RestController
@RequestMapping("/api/personalized")
class PersonalizedReviewController(
    private val aiService: AiService,
    private val profileRepository: PersonalizedProfileRepository,
    private val performanceRepository: PerformanceDataRepository,
    private val insightRepository: LearningInsightRepository
) {

    @PostMapping("/review-queue")
    fun generateReviewQueue(@RequestBody request: ReviewQueueRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId)
            if (profile == null) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User profile not found"))
            }

            val reviewItems = generatePersonalizedReviewItems(profile, request)
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "reviewItems" to reviewItems,
                "personalizationFactors" to mapOf(
                    "weakAreas" to profile.weakAreas,
                    "learningStyle" to profile.learningStyle,
                    "lastReviewDate" to (profile.lastStudyDate?.toString() ?: ""),
                    "currentLevel" to profile.level
                )
            ))
        } catch (e: Exception) {
            println("Review queue generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/practice-items")
    fun generatePracticeItems(@RequestBody request: PracticeItemRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId)
            if (profile == null) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User profile not found"))
            }

            val practiceItems = generatePersonalizedPracticeItems(profile, request)
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "practiceItems" to practiceItems,
                "targetAreas" to (request.focusAreas ?: profile.weakAreas)
            ))
        } catch (e: Exception) {
            println("Practice items generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/learning-insights")
    fun generateLearningInsights(@RequestBody request: InsightRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId)
            if (profile == null) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User profile not found"))
            }

            val performanceHistory = performanceRepository.findByUserIdOrderByCompletedAtDesc(request.userId)
            val insights = generatePersonalizedInsights(profile, performanceHistory, request)
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "insights" to insights,
                "analysisPeriod" to (request.analysisPeriod ?: "30 days")
            ))
        } catch (e: Exception) {
            println("Learning insights generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun generatePersonalizedReviewItems(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: ReviewQueueRequest
    ): List<Map<String, Any>> {
        val prompt = buildReviewQueuePrompt(profile, request)
        
        val aiResponse = aiService.suggestImprovements(
            userResponse = "Generate review items",
            context = "Spaced repetition learning",
            focusAreas = profile.weakAreas
        )
        
        return parseReviewItems(aiResponse, profile)
    }

    private fun generatePersonalizedPracticeItems(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: PracticeItemRequest
    ): List<Map<String, Any>> {
        val prompt = buildPracticeItemsPrompt(profile, request)
        
        val aiResponse = aiService.generateFeedback(
            userResponse = "Generate practice items",
            context = request.practiceType,
            scenarioType = "practice",
            difficulty = profile.preferredDifficulty
        )
        
        return parsePracticeItems(aiResponse, profile, request)
    }

    private fun generatePersonalizedInsights(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>,
        request: InsightRequest
    ): List<Map<String, Any>> {
        val prompt = buildInsightsPrompt(profile, performanceHistory, request)
        
        val aiResponse = aiService.generateFeedback(
            userResponse = "Analyze learning patterns",
            context = "Learning analytics",
            scenarioType = "analysis",
            difficulty = profile.preferredDifficulty
        )
        
        return parseInsights(aiResponse, profile, performanceHistory)
    }

    private fun buildReviewQueuePrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: ReviewQueueRequest
    ): String {
        val daysSinceLastReview = profile.lastStudyDate?.let { 
            ChronoUnit.DAYS.between(it, LocalDateTime.now()) 
        } ?: 999
        
        return """
            Generate a personalized review queue for spaced repetition learning:
            
            User Profile:
            - Level: ${profile.level}
            - Weak Areas: ${profile.weakAreas.joinToString(", ")}
            - Learning Style: ${profile.learningStyle}
            - Days since last review: $daysSinceLastReview
            - Current streak: ${profile.currentStreak}
            - Average score: ${profile.averageScore}
            
            Review Requirements:
            - Focus on weak areas: ${profile.weakAreas.joinToString(", ")}
            - Difficulty level: ${profile.preferredDifficulty}
            - Session length: ${profile.sessionLength} minutes
            - Count: ${request.itemCount ?: 10}
            
            Generate review items that:
            1. Target specific weak areas for improvement
            2. Use spaced repetition principles
            3. Match the user's learning style
            4. Are appropriate for their current level
            5. Include variety to maintain engagement
            
            Return items with:
            - Type (grammar, vocabulary, pronunciation, expression)
            - Difficulty level
            - Context and examples
            - Expected time to complete
            - Priority score
        """.trimIndent()
    }

    private fun buildPracticeItemsPrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: PracticeItemRequest
    ): String {
        return """
            Generate personalized practice items for:
            
            User Profile:
            - Level: ${profile.level}
            - Business Role: ${profile.businessRole}
            - Industry: ${profile.industry}
            - Weak Areas: ${profile.weakAreas.joinToString(", ")}
            - Learning Style: ${profile.learningStyle}
            
            Practice Requirements:
            - Type: ${request.practiceType}
            - Focus Areas: ${request.focusAreas?.joinToString(", ") ?: profile.weakAreas.joinToString(", ")}
            - Difficulty: ${request.difficulty ?: profile.preferredDifficulty}
            - Count: ${request.itemCount ?: 5}
            - Duration: ${request.duration ?: profile.sessionLength} minutes
            
            Generate practice items that:
            1. Target specific weak areas
            2. Match business context and role
            3. Use appropriate learning style
            4. Progress in difficulty
            5. Include clear feedback mechanisms
            
            Each item should have:
            - Clear instructions
            - Examples and context
            - Expected responses
            - Feedback criteria
            - Difficulty progression
        """.trimIndent()
    }

    private fun buildInsightsPrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>,
        request: InsightRequest
    ): String {
        val recentScores = performanceHistory.take(10).map { it.score }
        val avgRecentScore = recentScores.average().takeIf { !it.isNaN() } ?: 0.0
        val improvementTrend = calculateImprovementTrend(performanceHistory)
        
        return """
            Analyze learning patterns and generate insights:
            
            User Profile:
            - Level: ${profile.level}
            - Total Sessions: ${profile.totalSessions}
            - Completed Sessions: ${profile.completedSessions}
            - Current Streak: ${profile.currentStreak}
            - Longest Streak: ${profile.longestStreak}
            - Average Score: ${profile.averageScore}
            
            Recent Performance:
            - Recent scores: $recentScores
            - Recent average: $avgRecentScore
            - Improvement trend: $improvementTrend
            - Analysis period: ${request.analysisPeriod ?: "30 days"}
            
            Generate insights about:
            1. Learning patterns and trends
            2. Strengths and weaknesses
            3. Recommendations for improvement
            4. Optimal learning schedule
            5. Goal setting and progress tracking
            
            Provide actionable insights with:
            - Clear explanations
            - Specific recommendations
            - Priority levels
            - Expected outcomes
        """.trimIndent()
    }

    private fun parseReviewItems(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile
    ): List<Map<String, Any>> {
        return profile.weakAreas.mapIndexed { index, area ->
            mapOf(
                "id" to "review_${System.currentTimeMillis()}_$index",
                "type" to getReviewTypeForArea(area),
                "area" to area,
                "difficulty" to profile.preferredDifficulty,
                "priority" to calculatePriority(area, profile),
                "content" to generateReviewContent(area, profile),
                "estimatedTime" to calculateEstimatedTime(area),
                "lastReviewed" to (profile.lastStudyDate?.toString() ?: ""),
                "personalized" to true
            )
        }
    }

    private fun parsePracticeItems(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: PracticeItemRequest
    ): List<Map<String, Any>> {
        val focusAreas = request.focusAreas ?: profile.weakAreas
        return focusAreas.mapIndexed { index, area ->
            mapOf(
                "id" to "practice_${System.currentTimeMillis()}_$index",
                "type" to request.practiceType,
                "area" to area,
                "difficulty" to (request.difficulty ?: profile.preferredDifficulty),
                "content" to generatePracticeContent(area, request.practiceType, profile),
                "instructions" to generateInstructions(request.practiceType, area),
                "examples" to generateExamples(area, profile.businessRole),
                "expectedTime" to (request.duration ?: profile.sessionLength),
                "personalized" to true
            )
        }
    }

    private fun parseInsights(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>
    ): List<Map<String, Any>> {
        return listOf(
            mapOf(
                "id" to "insight_${System.currentTimeMillis()}",
                "type" to "pattern",
                "title" to "Learning Pattern Analysis",
                "description" to generatePatternInsight(profile, performanceHistory),
                "priority" to "high",
                "actionable" to true,
                "recommendations" to generateRecommendations(profile, performanceHistory),
                "personalized" to true
            ),
            mapOf(
                "id" to "insight_${System.currentTimeMillis() + 1}",
                "type" to "achievement",
                "title" to "Progress Highlights",
                "description" to generateAchievementInsight(profile),
                "priority" to "medium",
                "actionable" to false,
                "data" to mapOf(
                    "currentStreak" to profile.currentStreak,
                    "averageScore" to profile.averageScore,
                    "totalSessions" to profile.totalSessions
                ),
                "personalized" to true
            )
        )
    }

    private fun getReviewTypeForArea(area: String): String {
        return when (area.lowercase()) {
            "grammar" -> "grammar"
            "vocabulary" -> "vocabulary"
            "pronunciation" -> "pronunciation"
            "fluency" -> "expression"
            "listening" -> "comprehension"
            else -> "general"
        }
    }

    private fun calculatePriority(area: String, profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): String {
        return if (profile.weakAreas.contains(area)) "high" else "medium"
    }

    private fun generateReviewContent(area: String, profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): Map<String, Any> {
        return mapOf(
            "question" to "Review and practice $area for ${profile.businessRole}",
            "context" to "Business context relevant to ${profile.industry}",
            "examples" to generateAreaExamples(area, profile.businessRole),
            "difficulty" to profile.preferredDifficulty
        )
    }

    private fun calculateEstimatedTime(area: String): Int {
        return when (area.lowercase()) {
            "grammar" -> 5
            "vocabulary" -> 3
            "pronunciation" -> 7
            "fluency" -> 10
            else -> 5
        }
    }

    private fun generatePracticeContent(area: String, practiceType: String, profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): Map<String, Any> {
        return mapOf(
            "title" to "Practice $area for ${profile.businessRole}",
            "description" to "Focused practice on $area in business context",
            "scenario" to "Business meeting scenario",
            "target" to area,
            "level" to profile.level
        )
    }

    private fun generateInstructions(practiceType: String, area: String): String {
        return when (practiceType) {
            "grammar" -> "Identify and correct grammatical errors in business communication"
            "vocabulary" -> "Use appropriate business vocabulary in context"
            "pronunciation" -> "Practice clear pronunciation of business terms"
            else -> "Practice $area in business context"
        }
    }

    private fun generateExamples(area: String, businessRole: String): List<String> {
        return when (area.lowercase()) {
            "grammar" -> listOf(
                "I have been working on this project for two years.",
                "The meeting will be held tomorrow at 2 PM.",
                "Could you please send me the report by Friday?"
            )
            "vocabulary" -> listOf(
                "Let's discuss the quarterly results.",
                "I'd like to propose a new strategy.",
                "We need to prioritize this initiative."
            )
            else -> listOf("Example 1", "Example 2", "Example 3")
        }
    }

    private fun generateAreaExamples(area: String, businessRole: String): List<String> {
        return generateExamples(area, businessRole)
    }

    private fun calculateImprovementTrend(performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>): String {
        if (performanceHistory.size < 5) return "insufficient_data"
        
        val recent = performanceHistory.take(5).map { it.score }.average()
        val older = performanceHistory.drop(5).take(5).map { it.score }.average()
        
        return when {
            recent > older + 5 -> "improving"
            recent < older - 5 -> "declining"
            else -> "stable"
        }
    }

    private fun generatePatternInsight(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>
    ): String {
        val trend = calculateImprovementTrend(performanceHistory)
        return "Your learning shows a $trend trend. Focus on ${profile.weakAreas.joinToString(", ")} for continued improvement."
    }

    private fun generateAchievementInsight(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): String {
        return "Great progress! You've completed ${profile.completedSessions} sessions with a ${profile.currentStreak}-day streak."
    }

    private fun generateRecommendations(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>
    ): List<String> {
        return listOf(
            "Focus on ${profile.weakAreas.firstOrNull() ?: "general improvement"}",
            "Practice ${profile.sessionLength} minutes daily",
            "Review previous sessions weekly",
            "Set specific goals for next week"
        )
    }
}

// Request DTOs
data class ReviewQueueRequest(
    val userId: Long,
    val itemCount: Int? = null,
    val focusAreas: List<String>? = null
)

data class PracticeItemRequest(
    val userId: Long,
    val practiceType: String, // grammar, vocabulary, pronunciation, expression
    val focusAreas: List<String>? = null,
    val difficulty: String? = null,
    val itemCount: Int? = null,
    val duration: Int? = null
)

data class InsightRequest(
    val userId: Long,
    val analysisPeriod: String? = null, // 7 days, 30 days, 90 days
    val insightTypes: List<String>? = null // pattern, achievement, recommendation, warning
)
