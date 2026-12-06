package com.lightleaping.bizenglish.application.badge

import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.repository.BadgeRepository
import com.lightleaping.bizenglish.repository.DetailedFeedbackRepository
import com.lightleaping.bizenglish.repository.ReviewItemHistoryRepository
import com.lightleaping.bizenglish.repository.UserBadgeRepository
import com.lightleaping.bizenglish.repository.UserEndingRepository
import com.lightleaping.bizenglish.repository.GameScenarioEndingRepository
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class BadgeService(
    private val badgeRepository: BadgeRepository,
    private val userBadgeRepository: UserBadgeRepository,
    private val detailedFeedbackRepository: DetailedFeedbackRepository,
    private val reviewItemHistoryRepository: ReviewItemHistoryRepository,
    private val userEndingRepository: UserEndingRepository,
    private val gameScenarioEndingRepository: GameScenarioEndingRepository,
    private val objectMapper: ObjectMapper
) {
    
    fun checkAndAwardBadges(userId: Long, eventType: String, eventData: Map<String, Any>) {
        val availableBadges = badgeRepository.findAll().filter { it.isActive }
        
        for (badge in availableBadges) {
            if (!hasUserEarnedBadge(userId, badge.id)) {
                if (checkBadgeCondition(badge, eventType, eventData)) {
                    awardBadge(userId, badge)
                }
            }
        }
    }
    
    private fun hasUserEarnedBadge(userId: Long, badgeId: Long): Boolean {
        return userBadgeRepository.findByUserIdAndBadgeId(userId, badgeId) != null
    }
    
    private fun checkBadgeCondition(badge: Badge, eventType: String, eventData: Map<String, Any>): Boolean {
        return         try {
            val condition = objectMapper.readValue(badge.criteria, Map::class.java) as Map<String, Any>
            val conditionType = condition["type"] as String
            
            when (conditionType) {
                "scenario_completion", "completion" -> eventType == "scenario_completed" && checkScenarioCompletionCondition(condition, eventData)
                "likability_achievement", "likability" -> eventType in setOf("stage_completed", "character_interaction") && checkLikabilityCondition(condition, eventData)
                "streak_achievement", "streak" -> eventType == "scenario_completed" && checkStreakCondition(condition, eventData)
                "score_achievement", "perfect_score" -> eventType in setOf("stage_completed", "scenario_completed") && checkScoreCondition(condition, eventData)
                "key_phrase_usage" -> eventType == "stage_completed" && checkKeyPhraseCondition(condition, eventData)
                "voice_input_usage" -> eventType == "stage_completed" && checkVoiceInputCondition(condition, eventData)
                "time_based" -> eventType == "scenario_completed" && checkTimeBasedCondition(condition, eventData)
                "grammar_score" -> eventType == "stage_completed" && checkGrammarCondition(userId = eventData["userId"] as? Long, condition = condition)
                "politeness_score" -> eventType == "stage_completed" && checkPolitenessCondition(userId = eventData["userId"] as? Long, condition = condition)
                "review_completion" -> eventType == "review_completed" && checkReviewCondition(userId = eventData["userId"] as? Long, condition = condition)
                "ending_unlock" -> eventType == "ending_unlocked" && checkEndingCondition(userId = eventData["userId"] as? Long, condition = condition)
                else -> false
            }
        } catch (e: Exception) {
            println("Badge condition check error: ${e.message}")
            false
        }
    }

    private fun checkGrammarCondition(userId: Long?, condition: Map<String, Any>): Boolean {
        if (userId == null) return false
        val threshold = (condition["threshold"] as? Number)?.toInt() ?: 90
        val requiredSessions = (condition["sessions"] as? Number)?.toInt() ?: 1
        return detailedFeedbackRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .count { it.grammarScore >= threshold } >= requiredSessions
    }

    private fun checkPolitenessCondition(userId: Long?, condition: Map<String, Any>): Boolean {
        if (userId == null) return false
        val threshold = (condition["threshold"] as? Number)?.toInt() ?: 85
        val requiredSessions = (condition["sessions"] as? Number)?.toInt() ?: 1
        return detailedFeedbackRepository.findByUserIdOrderByCreatedAtDesc(userId)
            .count { it.politenessScore >= threshold } >= requiredSessions
    }

    private fun checkReviewCondition(userId: Long?, condition: Map<String, Any>): Boolean {
        if (userId == null) return false
        val requiredCount = (condition["count"] as? Number)?.toInt() ?: 1
        return reviewItemHistoryRepository.findByUserId(userId).size >= requiredCount
    }

    private fun checkEndingCondition(userId: Long?, condition: Map<String, Any>): Boolean {
        if (userId == null) return false
        val requiredCount = (condition["count"] as? Number)?.toInt() ?: 1
        val achievementEndings = userEndingRepository.findByUserIdOrderByAchievedAtDesc(userId)
            .map { "achievement:${it.endingId}" }
        val gameEndings = gameScenarioEndingRepository.findByUserId(userId)
            .map { "game:${it.scenarioId}:${it.endingType}" }
        return (achievementEndings + gameEndings).distinct().size >= requiredCount
    }
    
    private fun checkScenarioCompletionCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredCount = (condition["count"] as Number).toInt()
        val scenarioType = condition["scenarioType"] as? String
        
        // 실제 구현에서는 사용자의 시나리오 완료 수를 조회
        val matchesType = scenarioType == null || eventData["scenarioType"] == scenarioType
        return matchesType && ((eventData["completionCount"] as? Number)?.toInt() ?: 0) >= requiredCount
    }
    
    private fun checkLikabilityCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredLikability = ((condition["likability"] ?: condition["threshold"]) as Number).toInt()
        return ((eventData["likability"] as? Number)?.toInt() ?: 0) >= requiredLikability
    }
    
    private fun checkStreakCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredStreak = ((condition["streak"] ?: condition["days"] ?: 1) as Number).toInt()
        return (eventData["streak"] as? Number)?.toInt() ?: 0 >= requiredStreak
    }
    
    private fun checkScoreCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredScore = ((condition["score"] ?: condition["threshold"] ?: 100) as Number).toInt()
        return ((eventData["score"] as? Number)?.toInt() ?: 0) >= requiredScore
    }
    
    private fun checkKeyPhraseCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredCount = (condition["count"] as Number).toInt()
        return (eventData["keyPhrasesUsed"] as? List<*>)?.size ?: 0 >= requiredCount
    }
    
    private fun checkVoiceInputCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val requiredCount = (condition["count"] as Number).toInt()
        return eventData["inputMethod"] == "voice" && 
               (eventData["voiceInputCount"] as? Number)?.toInt() ?: 0 >= requiredCount
    }
    
    private fun checkTimeBasedCondition(condition: Map<String, Any>, eventData: Map<String, Any>): Boolean {
        val timeType = condition["timeType"] as String
        val requiredCount = (condition["count"] as Number).toInt()
        
        return when (timeType) {
            "daily" -> (eventData["dailyCount"] as? Number)?.toInt() ?: 0 >= requiredCount
            "weekly" -> (eventData["weeklyCount"] as? Number)?.toInt() ?: 0 >= requiredCount
            "monthly" -> (eventData["monthlyCount"] as? Number)?.toInt() ?: 0 >= requiredCount
            else -> false
        }
    }
    
    private fun awardBadge(userId: Long, badge: Badge) {
        val userBadge = UserBadge(
            userId = userId,
            badgeId = badge.id,
            earnedAt = LocalDateTime.now()
        )
        userBadgeRepository.save(userBadge)
        println("🏆 Badge awarded: ${badge.name} to user $userId")
    }
    
    fun getUserBadges(userId: Long): List<UserBadge> {
        return userBadgeRepository.findByUserIdAndIsDisplayedTrue(userId)
    }

    fun getBadgeCatalog(userId: Long): List<Map<String, Any?>> {
        val earnedByBadgeId = userBadgeRepository.findByUserId(userId).associateBy { it.badgeId }
        return badgeRepository.findAll()
            .filter { it.isActive }
            .sortedWith(compareBy<Badge> { it.category.name }.thenBy { it.id })
            .map { badge ->
                val earned = earnedByBadgeId[badge.id]
                mapOf(
                    "id" to badge.id,
                    "badgeId" to badge.id,
                    "name" to badge.name,
                    "description" to badge.description,
                    "icon" to badge.icon,
                    "category" to badge.category,
                    "rarity" to badge.rarity,
                    "points" to badge.points,
                    "criteria" to badge.criteria,
                    "earned" to (earned != null),
                    "earnedAt" to earned?.earnedAt
                )
            }
    }
    
    fun getBadgeStatistics(userId: Long): Map<String, Any> {
        val totalBadges = userBadgeRepository.countByUserId(userId)
        val badgesByCategory = BadgeCategory.values().associateWith { category ->
            userBadgeRepository.countByUserIdAndCategory(userId, category)
        }
        
        return mapOf(
            "totalBadges" to totalBadges,
            "badgesByCategory" to badgesByCategory,
            "badgesByRarity" to getBadgesByRarity(userId)
        )
    }
    
    private fun getBadgesByRarity(userId: Long): Map<String, Long> {
        val userBadges = userBadgeRepository.findByUserId(userId)
        return userBadges.groupBy { it.badge?.rarity?.name ?: "UNKNOWN" }
            .mapValues { it.value.size.toLong() }
    }
    
    fun initializeDefaultBadges() {
        if (badgeRepository.count() == 0L) {
            val defaultBadges = listOf(
                Badge(
                    name = "First Steps",
                    description = "Complete your first scenario",
                    icon = "🎯",
                    category = BadgeCategory.MILESTONE,
                    criteria = """{"type": "scenario_completion", "count": 1}""",
                    rarity = BadgeRarity.COMMON,
                    points = 10
                ),
                Badge(
                    name = "Social Butterfly",
                    description = "Achieve 90% likability with a character",
                    icon = "🦋",
                    category = BadgeCategory.SOCIAL,
                    criteria = """{"type": "likability_achievement", "likability": 90}""",
                    rarity = BadgeRarity.UNCOMMON,
                    points = 25
                ),
                Badge(
                    name = "Key Phrase Master",
                    description = "Use 5 key phrases in a single scenario",
                    icon = "🗝️",
                    category = BadgeCategory.SKILL,
                    criteria = """{"type": "key_phrase_usage", "count": 5}""",
                    rarity = BadgeRarity.RARE,
                    points = 50
                ),
                Badge(
                    name = "Voice Champion",
                    description = "Use voice input 10 times",
                    icon = "🎤",
                    category = BadgeCategory.SKILL,
                    criteria = """{"type": "voice_input_usage", "count": 10}""",
                    rarity = BadgeRarity.UNCOMMON,
                    points = 30
                ),
                Badge(
                    name = "Perfect Score",
                    description = "Achieve 100% score in a scenario",
                    icon = "💯",
                    category = BadgeCategory.ACHIEVEMENT,
                    criteria = """{"type": "score_achievement", "score": 100}""",
                    rarity = BadgeRarity.EPIC,
                    points = 100
                ),
                Badge(
                    name = "Daily Learner",
                    description = "Complete scenarios for 7 consecutive days",
                    icon = "📅",
                    category = BadgeCategory.MILESTONE,
                    criteria = """{"type": "streak_achievement", "streak": 7}""",
                    rarity = BadgeRarity.RARE,
                    points = 75
                ),
                Badge(
                    name = "Scenario Master",
                    description = "Complete 50 scenarios",
                    icon = "👑",
                    category = BadgeCategory.ACHIEVEMENT,
                    criteria = """{"type": "scenario_completion", "count": 50}""",
                    rarity = BadgeRarity.LEGENDARY,
                    points = 200
                )
            )
            
            badgeRepository.saveAll(defaultBadges)
            println("🏆 Default badges initialized")
        }
    }
}
