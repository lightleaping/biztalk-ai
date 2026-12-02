package com.lightleaping.bizenglish.application.service

import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.domain.session.Session
import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.session.SessionTurnRepository
import com.lightleaping.bizenglish.repository.*
import com.lightleaping.bizenglish.application.dto.*
import com.lightleaping.bizenglish.application.badge.BadgeService
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.LocalDate
import java.util.*

@Service
@Transactional
class AchievementService(
    private val badgeRepository: BadgeRepository,
    private val userBadgeAchievementRepository: UserBadgeAchievementRepository,
    private val scenarioEndingRepository: ScenarioEndingRepository,
    private val userEndingRepository: UserEndingRepository,
    private val endingCollectionRepository: EndingCollectionRepository,
    private val sessionRepository: SessionRepository,
    private val sessionTurnRepository: SessionTurnRepository,
    private val userRepository: UserRepository,
    private val detailedFeedbackRepository: DetailedFeedbackRepository,
    private val reviewItemHistoryRepository: ReviewItemHistoryRepository,
    private val relationshipRepository: UserCharacterRelationshipRepository,
    private val badgeService: BadgeService,
    private val objectMapper: ObjectMapper
) {
    
    fun checkEndingConditions(sessionId: Long): List<ScenarioEnding> {
        // 세션 정보를 가져와서 엔딩 조건 확인
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("세션을 찾을 수 없습니다: $sessionId") }
        
        val scenarioId = session.scenario.id
        val userId = session.userId
        
        val endings = scenarioEndingRepository.findByScenarioIdAndIsActiveTrue(scenarioId)
        val unlockedEndings = mutableListOf<ScenarioEnding>()
        
        endings.forEach { ending ->
            if (checkEndingRequirement(ending, userId, sessionId)) {
                unlockedEndings.add(ending)
            }
        }
        
        return unlockedEndings
    }
    
    fun unlockEnding(userId: Long, endingId: Long, sessionId: Long): UserEnding {
        userEndingRepository.findByUserIdAndEndingId(userId, endingId)
            .firstOrNull { it.sessionId == sessionId }
            ?.let { return it }
        val ending = scenarioEndingRepository.findById(endingId)
            .orElseThrow { IllegalArgumentException("엔딩을 찾을 수 없습니다: $endingId") }
        
        val session = sessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("세션을 찾을 수 없습니다: $sessionId") }
        
        val userEnding = UserEnding(
            userId = userId,
            endingId = endingId,
            sessionId = sessionId,
            score = calculateEndingScore(ending, session),
            playTime = calculatePlayTime(session),
            choices = getSessionChoices(sessionId),
            achievedAt = LocalDateTime.now()
        )
        
        val savedUserEnding = userEndingRepository.save(userEnding)
        
        // 엔딩 컬렉션 업데이트
        updateEndingCollection(userId)
        badgeService.checkAndAwardBadges(
            userId,
            "ending_unlocked",
            mapOf("userId" to userId, "endingId" to endingId)
        )
        
        return savedUserEnding
    }
    
    fun getUserEndings(userId: Long): List<UserEnding> {
        return userEndingRepository.findByUserIdOrderByAchievedAtDesc(userId)
    }
    
    fun getEndingCollection(userId: Long): EndingCollection {
        return endingCollectionRepository.findByUserId(userId)
            ?: EndingCollection(
                userId = userId,
                totalEndings = 0,
                unlockedEndings = 0,
                perfectEndings = 0,
                secretEndings = 0,
                collectionProgress = 0.0,
                lastUpdated = LocalDateTime.now()
            )
    }
    
    fun shareEnding(userEndingId: Long): UserEnding {
        val userEnding = userEndingRepository.findById(userEndingId)
            .orElseThrow { IllegalArgumentException("사용자 엔딩을 찾을 수 없습니다: $userEndingId") }
        
        val updatedUserEnding = userEnding.copy(
            isShared = true,
            shareCount = userEnding.shareCount + 1
        )
        
        return userEndingRepository.save(updatedUserEnding)
    }
    
    fun getEndingStats(userId: Long): Map<String, Int> {
        val endings = getUserEndings(userId)
        val collection = getEndingCollection(userId)
        
        return mapOf(
            "totalEndings" to collection.totalEndings,
            "unlockedEndings" to collection.unlockedEndings,
            "perfectEndings" to collection.perfectEndings,
            "secretEndings" to collection.secretEndings,
            "sharedEndings" to endings.count { it.isShared }
        )
    }
    
    fun checkBadgeConditions(userId: Long): List<Badge> {
        val badges = badgeRepository.findByIsActiveTrue()
        val unlockedBadges = mutableListOf<Badge>()
        
        badges.forEach { badge: Badge ->
            if (checkBadgeRequirement(badge, userId)) {
                unlockedBadges.add(badge)
            }
        }
        
        return unlockedBadges
    }
    
    fun awardBadge(userId: Long, badgeId: Long, context: Map<String, Any>): UserBadgeAchievement {
        val badge = badgeRepository.findById(badgeId)
            .orElseThrow { IllegalArgumentException("배지를 찾을 수 없습니다: $badgeId") }
        
        val achievement = UserBadgeAchievement(
            userId = userId,
            badgeId = badgeId,
            achievedAt = LocalDateTime.now(),
            achievementContext = objectMapper.writeValueAsString(context)
        )
        
        return userBadgeAchievementRepository.save(achievement)
    }
    
    fun getUserBadges(userId: Long): List<UserBadgeAchievement> {
        return userBadgeAchievementRepository.findByUserIdOrderByAchievedAtDesc(userId)
    }
    
    fun getBadgeProgress(userId: Long, badgeId: Long): BadgeProgressDto {
        val badge = badgeRepository.findById(badgeId)
            .orElseThrow { IllegalArgumentException("배지를 찾을 수 없습니다: $badgeId") }
        
        val criteria = try {
            objectMapper.readValue(badge.criteria, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            emptyMap()
        }
        
        val progress = calculateBadgeProgress(criteria, userId)
        
        return BadgeProgressDto(
            badgeId = badgeId,
            badgeName = badge.name,
            progress = progress,
            isCompleted = progress >= 100.0,
            criteria = criteria
        )
    }
    
    fun getBadgeLeaderboard(badgeId: Long, limit: Int): List<UserBadgeAchievement> {
        return userBadgeAchievementRepository.findByBadgeIdOrderByAchievedAtAsc(badgeId)
            .take(limit)
    }
    
    fun calculateAchievementScore(userId: Long): Int {
        val badges = getUserBadges(userId)
        val endings = getUserEndings(userId)
        
        val badgeScore = badges.sumOf { badge: UserBadgeAchievement ->
            badgeRepository.findById(badge.badgeId).orElse(
                Badge(
                    name = "Unknown Badge",
                    description = "Unknown badge",
                    icon = "❓",
                    category = BadgeCategory.ACHIEVEMENT,
                    criteria = "{}",
                    rarity = BadgeRarity.COMMON
                )
            ).points
        }
        
        val endingScore = endings.sumOf { ending: UserEnding ->
            scenarioEndingRepository.findById(ending.endingId).orElse(
                ScenarioEnding(
                    scenarioId = 0L,
                    endingName = "Unknown Ending",
                    description = "Unknown ending",
                    endingType = "neutral",
                    requirements = "{}",
                    rarity = "common",
                    unlockMessage = "Unknown ending unlocked"
                )
            ).points
        }
        
        return badgeScore + endingScore
    }
    
    fun getAchievementRank(userId: Long): Int {
        val userScore = calculateAchievementScore(userId)
        val allUsers = userRepository.findAll()
        
        val rank = allUsers.count { otherUser: User ->
            calculateAchievementScore(otherUser.id) > userScore
        } + 1
        
        return rank
    }
    
    fun getRecentAchievements(userId: Long, limit: Int): List<Any> {
        val recentBadges = getUserBadges(userId).take(limit / 2)
        val recentEndings = getUserEndings(userId).take(limit / 2)
        
        return (recentBadges + recentEndings).sortedByDescending { 
            when (it) {
                is UserBadgeAchievement -> it.achievedAt
                is UserEnding -> it.achievedAt
                else -> LocalDateTime.MIN
            }
        }.take(limit)
    }
    
    fun notifyAchievement(userId: Long, achievement: Any) {
        // 알림 시스템에 성취 알림 전송
        val message = when (achievement) {
            is UserBadgeAchievement -> {
                val badge = badgeRepository.findById(achievement.badgeId).orElse(
                    Badge(
                        name = "Unknown Badge",
                        description = "Unknown badge",
                        icon = "❓",
                        category = BadgeCategory.ACHIEVEMENT,
                        criteria = "{}",
                        rarity = BadgeRarity.COMMON
                    )
                )
                "새로운 배지를 획득했습니다: ${badge.name}!"
            }
            is UserEnding -> {
                val ending = scenarioEndingRepository.findById(achievement.endingId).orElse(
                    ScenarioEnding(
                        scenarioId = 0L,
                        endingName = "Unknown Ending",
                        description = "Unknown ending",
                        endingType = "neutral",
                        requirements = "{}",
                        rarity = "common",
                        unlockMessage = "Unknown ending unlocked"
                    )
                )
                "새로운 엔딩을 달성했습니다: ${ending.endingName}!"
            }
            else -> "새로운 성취를 달성했습니다!"
        }
        
        // 실제로는 알림 서비스 호출
        println("Notification for user $userId: $message")
    }
    
    private fun checkEndingRequirement(ending: ScenarioEnding, userId: Long, sessionId: Long): Boolean {
        val requirements = try {
            objectMapper.readValue(ending.requirements, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            return false
        }
        
        // 간단한 조건 확인 로직 (실제로는 더 복잡한 조건 처리)
        return when (ending.endingType) {
            "good" -> true // 기본적으로 좋은 엔딩은 항상 달성 가능
            "perfect" -> checkPerfectEndingConditions(requirements, userId, sessionId)
            "secret" -> checkSecretEndingConditions(requirements, userId, sessionId)
            else -> true
        }
    }
    
    private fun checkPerfectEndingConditions(requirements: Map<String, Any>, userId: Long, sessionId: Long): Boolean {
        val session = sessionRepository.findById(sessionId).orElse(null) ?: return false
        if (session.userId != userId || !session.isCompleted) return false
        return matchesCommonRequirements(requirements, session, defaultMinimumScore = 90.0)
    }
    
    private fun checkSecretEndingConditions(requirements: Map<String, Any>, userId: Long, sessionId: Long): Boolean {
        val session = sessionRepository.findById(sessionId).orElse(null) ?: return false
        if (session.userId != userId || !session.isCompleted || !session.hasHiddenChoice) return false
        return matchesCommonRequirements(requirements, session, defaultMinimumScore = 70.0)
    }

    private fun matchesCommonRequirements(
        requirements: Map<String, Any>,
        session: Session,
        defaultMinimumScore: Double
    ): Boolean {
        val score = session.finalScore ?: session.score.toDouble()
        val minimumScore = (requirements["minScore"] as? Number)?.toDouble()
            ?: (requirements["score"] as? Number)?.toDouble()
            ?: defaultMinimumScore
        val maximumPlayTime = (requirements["maxPlayTime"] as? Number)?.toInt()
        val requiredMode = requirements["mode"] as? String
        val hiddenChoiceRequired = requirements["hiddenChoice"] as? Boolean ?: false
        return score >= minimumScore &&
            (maximumPlayTime == null || (session.duration ?: Int.MAX_VALUE) <= maximumPlayTime) &&
            (requiredMode == null || session.mode.equals(requiredMode, ignoreCase = true)) &&
            (!hiddenChoiceRequired || session.hasHiddenChoice)
    }
    
    private fun calculateEndingScore(ending: ScenarioEnding, session: Session): Int {
        return ending.points + (session.finalScore?.toInt() ?: 0)
    }
    
    private fun calculatePlayTime(session: Session): Int = session.duration ?: 0
    
    private fun getSessionChoices(sessionId: Long): String = objectMapper.writeValueAsString(
        sessionTurnRepository.findBySessionIdOrderByTurnNumberAsc(sessionId).map {
            mapOf("turn" to it.turnNumber, "choiceId" to it.choiceId, "input" to it.userInput)
        }
    )
    
    private fun updateEndingCollection(userId: Long) {
        val endings = getUserEndings(userId)
        val totalEndings = scenarioEndingRepository.countByIsActiveTrue()
        val unlockedEndings = endings.size
        val perfectEndings = endings.count { 
            scenarioEndingRepository.findById(it.endingId).orElse(
                ScenarioEnding(
                    scenarioId = 0L,
                    endingName = "Unknown Ending",
                    description = "Unknown ending",
                    endingType = "neutral",
                    requirements = "{}",
                    rarity = "common",
                    unlockMessage = "Unknown ending unlocked"
                )
            ).endingType == "perfect"
        }
        val secretEndings = endings.count { 
            scenarioEndingRepository.findById(it.endingId).orElse(
                ScenarioEnding(
                    scenarioId = 0L,
                    endingName = "Unknown Ending",
                    description = "Unknown ending",
                    endingType = "neutral",
                    requirements = "{}",
                    rarity = "common",
                    unlockMessage = "Unknown ending unlocked"
                )
            ).endingType == "secret"
        }
        val collectionProgress = if (totalEndings > 0) (unlockedEndings.toDouble() / totalEndings) * 100 else 0.0
        
        val collection = EndingCollection(
            id = endingCollectionRepository.findByUserId(userId)?.id ?: 0,
            userId = userId,
            totalEndings = totalEndings.toInt(),
            unlockedEndings = unlockedEndings.toInt(),
            perfectEndings = perfectEndings.toInt(),
            secretEndings = secretEndings.toInt(),
            collectionProgress = collectionProgress,
            lastUpdated = LocalDateTime.now()
        )
        
        endingCollectionRepository.save(collection)
    }
    
    private fun checkBadgeRequirement(badge: Badge, userId: Long): Boolean {
        val criteria = try {
            objectMapper.readValue(badge.criteria, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            return false
        }
        
        val progress = calculateBadgeProgress(criteria, userId)
        return progress >= 100.0
    }
    
    private fun calculateBadgeProgress(criteria: Map<String, Any>, userId: Long): Double {
        val type = criteria["type"] as? String ?: return 0.0
        fun percent(current: Number, target: Number): Double =
            (current.toDouble() / target.toDouble().coerceAtLeast(1.0) * 100.0).coerceIn(0.0, 100.0)
        return when (type) {
            "scenario_completion", "completion" -> {
                val required = criteria["count"] as? Number ?: 1
                val sessions = sessionRepository.findAllByUserId(userId).filter { it.isCompleted || it.status == "completed" }
                val mode = criteria["scenarioType"] as? String
                percent(sessions.count { mode == null || it.mode.equals(mode, true) }, required)
            }
            "score_achievement", "perfect_score" -> {
                val target = (criteria["score"] ?: criteria["threshold"] ?: 100) as Number
                val best = sessionRepository.findAllByUserId(userId).maxOfOrNull { it.finalScore ?: it.score.toDouble() } ?: 0.0
                percent(best, target)
            }
            "grammar_score" -> {
                val threshold = (criteria["threshold"] as? Number)?.toInt() ?: 90
                val required = criteria["sessions"] as? Number ?: 1
                percent(detailedFeedbackRepository.findByUserIdOrderByCreatedAtDesc(userId).count { it.grammarScore >= threshold }, required)
            }
            "review_completion" -> percent(
                reviewItemHistoryRepository.findByUserId(userId).size,
                criteria["count"] as? Number ?: 1
            )
            "ending_unlock" -> percent(
                userEndingRepository.findByUserIdOrderByAchievedAtDesc(userId).map { it.endingId }.distinct().size,
                criteria["count"] as? Number ?: 1
            )
            "likability_achievement", "likability" -> {
                val target = (criteria["likability"] ?: criteria["threshold"] ?: 100) as Number
                val best = relationshipRepository.findByUserId(userId).maxOfOrNull { it.likabilityScore } ?: 0.0
                percent(best, target)
            }
            else -> 0.0
        }
    }
}
