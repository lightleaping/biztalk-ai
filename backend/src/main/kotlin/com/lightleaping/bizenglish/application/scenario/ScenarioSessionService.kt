package com.lightleaping.bizenglish.application.scenario

import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.application.ai.AiService
import com.lightleaping.bizenglish.application.badge.BadgeService
import com.lightleaping.bizenglish.application.review.ReviewService
import com.lightleaping.bizenglish.application.service.ReviewQueueService
import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.repository.ScenarioInteractionRepository
import com.lightleaping.bizenglish.repository.ScenarioSessionRepository
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus
import java.time.LocalDateTime
import java.util.*

@Service
class ScenarioSessionService(
    private val scenarioSessionRepository: ScenarioSessionRepository,
    private val scenarioInteractionRepository: ScenarioInteractionRepository,
    private val aiService: AiService,
    private val badgeService: BadgeService,
    private val reviewService: ReviewService,
    private val reviewQueueService: ReviewQueueService,
    private val objectMapper: ObjectMapper
) {
    fun requireOwnership(sessionId: String, userId: Long) {
        val session = scenarioSessionRepository.findBySessionId(sessionId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "시나리오 세션을 찾을 수 없습니다.")
        if (session.userId != userId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 시나리오 세션에는 접근할 수 없습니다.")
        }
    }

    fun updateCharacterAfterFollowUp(
        sessionId: String,
        userId: Long,
        characterKey: String,
        likability: Int,
        relationshipStatus: String,
        changeReason: String
    ) {
        requireOwnership(sessionId, userId)
        val session = scenarioSessionRepository.findBySessionId(sessionId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "시나리오 세션을 찾을 수 없습니다.")
        val state = mapOf(
            "likability" to likability.coerceIn(0, 100),
            "relationshipStatus" to relationshipStatus,
            "feedback" to changeReason,
            "updatedAt" to LocalDateTime.now().toString()
        )
        scenarioSessionRepository.save(session.copy(
            characterStates = updateCharacterStates(session.characterStates, characterKey, state),
            lastPlayedAt = LocalDateTime.now()
        ))
    }
    
    fun startScenarioSession(
        userId: Long,
        scenarioType: String,
        topic: String?,
        difficulty: String,
        userProfile: Map<String, Any>,
        existingScenario: Map<String, Any>? = null // 생성된 시나리오를 받을 수 있도록 추가
    ): Map<String, Any> {
        // 기존 시나리오가 있으면 사용, 없으면 새로 생성
        val aiResponse = existingScenario ?: aiService.generateScenario(
            topic = topic ?: getRandomBusinessTopic(),
            difficulty = difficulty,
            scenarioType = scenarioType,
            userLevel = userProfile["level"]?.toString() ?: "intermediate",
            userProfile = userProfile
        )
        
        val sessionId = "session_${System.currentTimeMillis()}_${UUID.randomUUID().toString().substring(0, 8)}"
        val scenarioId = aiResponse["id"] as? String ?: "scenario_${System.currentTimeMillis()}"
        val title = aiResponse["title"] as? String ?: "Scenario"
        val description = aiResponse["description"] as? String ?: "Generated scenario"
        val totalStages = ((aiResponse["stages"] as? List<*>) ?: emptyList<Any>()).size
        
        // 세션 저장
        val session = ScenarioSession(
            userId = userId,
            sessionId = sessionId,
            scenarioType = scenarioType,
            scenarioId = scenarioId,
            title = title,
            description = description,
            difficulty = difficulty,
            scenarioContent = objectMapper.writeValueAsString(aiResponse),
            totalStages = totalStages,
            lastPlayedAt = LocalDateTime.now()
        )
        
        val savedSession = scenarioSessionRepository.save(session)
        
        // 배지 체크
        badgeService.checkAndAwardBadges(
            userId = userId,
            eventType = "scenario_started",
            eventData = mapOf(
                "scenarioType" to scenarioType,
                "difficulty" to difficulty,
                "completionCount" to getCompletionCount(userId, scenarioType)
            )
        )
        
        return mapOf(
            "success" to true,
            "sessionId" to sessionId,
            "scenario" to aiResponse,
            "session" to mapOf(
                "id" to savedSession.id,
                "sessionId" to savedSession.sessionId,
                "scenarioType" to savedSession.scenarioType,
                "title" to savedSession.title,
                "description" to savedSession.description,
                "difficulty" to savedSession.difficulty,
                "currentStage" to savedSession.currentStage,
                "totalStages" to savedSession.totalStages,
                "totalScore" to savedSession.totalScore,
                "playTime" to savedSession.playTime,
                "isCompleted" to savedSession.isCompleted,
                "createdAt" to savedSession.createdAt
            )
        )
    }
    
    fun processStageInteraction(
        sessionId: String,
        stageId: String,
        stageNumber: Int,
        characterMessage: String,
        userResponse: String,
        inputMethod: String = "text",
        interactionTime: Int = 0,
        conversationHistory: List<com.lightleaping.bizenglish.api.scenario.ConversationMessage>? = null
    ): Map<String, Any> {
        println("🔍 processStageInteraction 시작:")
        println("   sessionId=$sessionId")
        println("   stageId=$stageId")
        println("   stageNumber=$stageNumber")
        println("   userResponseLength=${userResponse.length}")
        println("   inputMethod=$inputMethod")
        
        val session = scenarioSessionRepository.findBySessionId(sessionId)
        if (session == null) {
            println("❌ 세션을 찾을 수 없음: sessionId=$sessionId")
            println("   저장된 세션 목록 확인 필요")
            return mapOf("success" to false, "error" to "Session not found: $sessionId")
        }
        
        println("✅ 세션 찾음: sessionId=${session.sessionId}, scenarioType=${session.scenarioType}, currentStage=${session.currentStage}")
        
        // AI 피드백 생성
        val scenarioContent = objectMapper.readValue(session.scenarioContent, Map::class.java) as Map<String, Any>
        val stages = scenarioContent["stages"] as List<Map<String, Any>>
        val currentStage = stages.find { it["id"] == stageId }
        
        if (currentStage == null) {
            println("❌ Stage를 찾을 수 없음: stageId=$stageId")
            println("   사용 가능한 stages: ${stages.map { it["id"] }}")
            return mapOf("success" to false, "error" to "Stage not found: $stageId")
        }
        
        println("✅ Stage 찾음: stageId=${currentStage["id"]}, title=${currentStage["title"]}")
        
        val characterId = currentStage["characterId"]?.toString() ?: "scenario-character"
        val characters = scenarioContent["characters"] as? List<Map<String, Any>> ?: emptyList()
        val currentCharacter = characters.find { it["id"]?.toString() == characterId }
        val context = buildString {
            append("Stage: ${currentStage["description"]} - Objectives: ${currentStage["objectives"]}")
            if (currentCharacter != null) {
                append("\nCharacter: ${currentCharacter["name"]} (${currentCharacter["role"]})")
                append("\nPersonality: ${currentCharacter["personality"]}")
                append("\nLikability triggers: ${currentCharacter["likabilityTriggers"]}")
            }
        }
        val characterLikability = getCharacterLikability(session, characterId)
        
        // 대화 히스토리를 맵으로 변환 (AI 서비스에 전달)
        val conversationHistoryMap = conversationHistory?.map { msg ->
            mapOf("role" to msg.role, "content" to msg.content)
        } ?: emptyList()
        
        val rawAiFeedback = aiService.generateFeedback(
            userResponse = userResponse,
            context = context,
            scenarioType = session.scenarioType,
            difficulty = session.difficulty,
            userProfile = getUserProfileFromSession(session),
            characterLikability = characterLikability,
            inputMethod = inputMethod,
            keyPhrasesUsed = extractKeyPhrases(userResponse, currentStage),
            conversationHistory = conversationHistoryMap
        )
        
        val score = calculateWeightedScore(rawAiFeedback)
        val aiFeedback = rawAiFeedback.toMutableMap().apply { this["overallScore"] = score }
        println("📥 AI 피드백 생성 완료: ${aiFeedback.keys}")
        println("📥 피드백 구조 확인: weightedScore=$score, hasCharacterReactions=${aiFeedback.containsKey("characterReactions")}")
        
        // 안전한 타입 캐스팅
        val characterStates = normalizeCharacterReaction(aiFeedback, characterLikability, score)
        aiFeedback["characterReactions"] = characterStates
        
        // 상호작용 저장
        val interaction = ScenarioInteraction(
            sessionId = sessionId,
            stageId = stageId,
            stageNumber = stageNumber,
            characterMessage = characterMessage,
            userResponse = userResponse,
            aiFeedback = objectMapper.writeValueAsString(aiFeedback),
            score = score,
            characterStates = objectMapper.writeValueAsString(characterStates),
            inputMethod = inputMethod,
            interactionTime = interactionTime
        )
        
        scenarioInteractionRepository.save(interaction)
        
        // 세션 업데이트
        val updatedSession = session.copy(
            currentStage = stageNumber,
            totalScore = session.totalScore + score,
            playTime = session.playTime + interactionTime,
            lastPlayedAt = LocalDateTime.now(),
            characterStates = updateCharacterStates(session.characterStates, characterId, characterStates)
        )
        
        scenarioSessionRepository.save(updatedSession)
        
        // 복습 항목 추가 (필요한 경우)
        addReviewItemsIfNeeded(session.userId, sessionId, stageId, userResponse, aiFeedback)
        
        // 배지 체크
        badgeService.checkAndAwardBadges(
            userId = session.userId,
            eventType = "stage_completed",
            eventData = mapOf(
                "userId" to session.userId,
                "score" to score,
                "inputMethod" to inputMethod,
                "keyPhrasesUsed" to extractKeyPhrases(userResponse, currentStage),
                "likability" to ((characterStates["likability"] as? Number)?.toInt() ?: characterLikability),
                "scenarioType" to session.scenarioType
            )
        )
        
        val response = mapOf(
            "success" to true,
            "feedback" to aiFeedback,
            "session" to mapOf(
                "currentStage" to updatedSession.currentStage,
                "totalStages" to updatedSession.totalStages,
                "totalScore" to updatedSession.totalScore,
                "playTime" to updatedSession.playTime,
                "isCompleted" to updatedSession.isCompleted
            )
        )
        
        println("📤 processStageInteraction 응답 구조: success=${response["success"]}, hasFeedback=${response.containsKey("feedback")}, feedbackKeys=${(response["feedback"] as? Map<*, *>)?.keys}")
        
        return response
    }
    
    fun completeScenarioSession(sessionId: String): Map<String, Any> {
        val session = scenarioSessionRepository.findBySessionId(sessionId)
        if (session == null) {
            return mapOf("success" to false, "error" to "Session not found")
        }
        
        val interactions = scenarioInteractionRepository.findBySessionIdOrderByStageNumber(sessionId)
        val averageScore = scenarioInteractionRepository.averageScoreBySessionId(sessionId) ?: 0.0
        
        val updatedSession = session.copy(
            isCompleted = true,
            completedAt = LocalDateTime.now(),
            isActive = false
        )
        
        scenarioSessionRepository.save(updatedSession)
        
        // 배지 체크
        badgeService.checkAndAwardBadges(
            userId = session.userId,
            eventType = "scenario_completed",
            eventData = mapOf(
                "scenarioType" to session.scenarioType,
                "score" to averageScore,
                "finalScore" to session.totalScore,
                "averageScore" to averageScore,
                "playTime" to session.playTime,
                "completionCount" to getCompletionCount(session.userId, session.scenarioType)
            )
        )
        
        return mapOf(
            "success" to true,
            "session" to mapOf(
                "id" to updatedSession.id,
                "sessionId" to updatedSession.sessionId,
                "title" to updatedSession.title,
                "totalScore" to updatedSession.totalScore,
                "averageScore" to averageScore,
                "playTime" to updatedSession.playTime,
                "completedAt" to updatedSession.completedAt,
                "interactions" to interactions.size,
                "characterStates" to try {
                    objectMapper.readValue(updatedSession.characterStates, Map::class.java)
                } catch (_: Exception) {
                    emptyMap<String, Any>()
                }
            )
        )
    }

    fun getSessionForResume(sessionId: String, userId: Long): Map<String, Any> {
        val session = scenarioSessionRepository.findBySessionId(sessionId)
            ?: throw IllegalArgumentException("세션을 찾을 수 없습니다.")
        if (session.userId != userId) throw IllegalArgumentException("이 세션에 접근할 권한이 없습니다.")
        if (session.isCompleted || !session.isActive) throw IllegalArgumentException("이미 완료된 세션입니다.")
        val scenario = objectMapper.readValue(session.scenarioContent, Map::class.java)
        return mapOf(
            "success" to true,
            "scenario" to scenario,
            "session" to mapOf(
                "id" to session.id,
                "sessionId" to session.sessionId,
                "scenarioType" to session.scenarioType,
                "currentStage" to session.currentStage,
                "totalStages" to session.totalStages,
                "totalScore" to session.totalScore,
                "playTime" to session.playTime,
                "characterStates" to session.characterStates
            )
        )
    }

    fun getSessionDetails(sessionId: String): Map<String, Any> {
        val session = scenarioSessionRepository.findBySessionId(sessionId)
            ?: throw IllegalArgumentException("세션을 찾을 수 없습니다.")
        val scenario = objectMapper.readValue(session.scenarioContent, Map::class.java)
        val interactions = scenarioInteractionRepository.findBySessionIdOrderByStageNumber(sessionId).map { interaction ->
            mapOf(
                "id" to interaction.id,
                "stageId" to interaction.stageId,
                "stageNumber" to interaction.stageNumber,
                "characterMessage" to interaction.characterMessage,
                "userResponse" to interaction.userResponse,
                "feedback" to try { objectMapper.readValue(interaction.aiFeedback, Map::class.java) } catch (_: Exception) { emptyMap<String, Any>() },
                "score" to interaction.score,
                "inputMethod" to interaction.inputMethod,
                "interactionTime" to interaction.interactionTime,
                "createdAt" to interaction.createdAt
            )
        }
        return mapOf(
            "success" to true,
            "scenario" to scenario,
            "session" to mapOf(
                "id" to session.id,
                "sessionId" to session.sessionId,
                "scenarioType" to session.scenarioType,
                "title" to session.title,
                "description" to session.description,
                "difficulty" to session.difficulty,
                "currentStage" to session.currentStage,
                "totalStages" to session.totalStages,
                "totalScore" to session.totalScore,
                "averageScore" to (scenarioInteractionRepository.averageScoreBySessionId(sessionId) ?: 0.0),
                "playTime" to session.playTime,
                "isCompleted" to session.isCompleted,
                "isActive" to session.isActive,
                "createdAt" to session.createdAt,
                "completedAt" to session.completedAt
            ),
            "interactions" to interactions
        )
    }

    /** AI의 선언값 대신 세부 항목 점수×가중치로 종합 점수를 서버에서 확정한다. */
    private fun calculateWeightedScore(feedback: Map<String, Any>): Int {
        val fallback = ((feedback["overallScore"] as? Number)?.toDouble() ?: 0.0)
            .coerceIn(0.0, 100.0).toInt()
        val details = feedback["detailedScores"] as? Map<*, *> ?: return fallback
        val weighted = details.values.mapNotNull { raw ->
            val item = raw as? Map<*, *> ?: return@mapNotNull null
            val score = (item["score"] as? Number)?.toDouble() ?: return@mapNotNull null
            val weight = (item["weight"] as? Number)?.toDouble() ?: return@mapNotNull null
            score.coerceIn(0.0, 100.0) to weight.coerceAtLeast(0.0)
        }
        val totalWeight = weighted.sumOf { it.second }
        if (weighted.isEmpty() || totalWeight <= 0.0) return fallback
        return kotlin.math.round(weighted.sumOf { it.first * it.second } / totalWeight)
            .toInt().coerceIn(0, 100)
    }
    
    fun getUserSessions(userId: Long): List<Map<String, Any>> {
        val sessions = scenarioSessionRepository.findByUserId(userId)
        return sessions.map { session ->
            mapOf(
                "id" to session.id,
                "sessionId" to session.sessionId,
                "scenarioType" to session.scenarioType,
                "title" to session.title,
                "description" to session.description,
                "difficulty" to session.difficulty,
                "currentStage" to session.currentStage,
                "totalStages" to session.totalStages,
                "totalScore" to session.totalScore,
                "playTime" to session.playTime,
                "isCompleted" to session.isCompleted,
                "isActive" to session.isActive,
                "createdAt" to session.createdAt,
                "lastPlayedAt" to session.lastPlayedAt,
                "completedAt" to (session.completedAt ?: "")
            ) as Map<String, Any>
        }
    }
    
    fun getActiveSessions(userId: Long): List<Map<String, Any>> {
        val sessions = scenarioSessionRepository.findByUserIdAndIsActiveTrue(userId)
        return sessions.map { session ->
            mapOf(
                "id" to session.id,
                "sessionId" to session.sessionId,
                "scenarioType" to session.scenarioType,
                "title" to session.title,
                "description" to session.description,
                "difficulty" to session.difficulty,
                "currentStage" to session.currentStage,
                "totalStages" to session.totalStages,
                "totalScore" to session.totalScore,
                "playTime" to session.playTime,
                "lastPlayedAt" to session.lastPlayedAt
            ) as Map<String, Any>
        }
    }
    
    fun getSessionHistory(userId: Long, scenarioType: String? = null): List<Map<String, Any>> {
        val sessions = if (scenarioType != null) {
            scenarioSessionRepository.findByUserIdAndScenarioTypeAndIsCompletedTrue(userId, scenarioType)
        } else {
            scenarioSessionRepository.findByUserIdAndIsCompletedTrue(userId)
        }
        
        return sessions.map { session ->
            val interactions = scenarioInteractionRepository.findBySessionId(session.sessionId)
            val averageScore = scenarioInteractionRepository.averageScoreBySessionId(session.sessionId) ?: 0.0
            
            mapOf(
                "id" to session.id,
                "sessionId" to session.sessionId,
                "scenarioType" to session.scenarioType,
                "title" to session.title,
                "description" to session.description,
                "difficulty" to session.difficulty,
                "totalScore" to session.totalScore,
                "averageScore" to averageScore,
                "playTime" to session.playTime,
                "interactions" to interactions.size,
                "completedAt" to (session.completedAt ?: "")
            ) as Map<String, Any>
        }
    }
    
    private fun getRandomBusinessTopic(): String {
        val topics = listOf(
            "Project Planning Meeting",
            "Client Presentation",
            "Team Collaboration",
            "Budget Discussion",
            "Product Launch",
            "Performance Review",
            "Customer Service",
            "Sales Negotiation",
            "Technical Support",
            "Strategic Planning"
        )
        return topics.random()
    }
    
    private fun getCompletionCount(userId: Long, scenarioType: String): Int {
        return scenarioSessionRepository.countByUserIdAndScenarioType(userId, scenarioType).toInt()
    }
    
    private fun getCharacterLikability(session: ScenarioSession, characterId: String): Int {
        return try {
            val characterStates = objectMapper.readValue(session.characterStates, Map::class.java) as Map<String, Any>
            val state = characterStates[characterId] as? Map<*, *>
            (state?.get("likability") as? Number)?.toInt()
                ?: (characterStates["likability"] as? Number)?.toInt()
                ?: 70
        } catch (e: Exception) {
            70
        }
    }

    /**
     * OpenAI는 현재 호감도와 변화량을 함께 반환한다. 절대값을 그대로 신뢰하면 매 단계에서
     * 시작값(예: 70)으로 되돌아갈 수 있으므로, 서버가 이전 값 + 변화량으로 누적값을 확정한다.
     * 변화량이 빠진 응답만 점수 구간으로 보완하며 한 번의 대화가 관계를 과도하게 바꾸지 않게 제한한다.
     */
    private fun normalizeCharacterReaction(
        feedback: Map<String, Any>,
        currentLikability: Int,
        score: Int
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any>()
        (feedback["characterReactions"] as? Map<*, *>)?.forEach { (key, value) ->
            if (key != null && value != null) raw[key.toString()] = value
        }
        val modelDelta = (raw["likabilityChange"] as? Number)?.toInt()
        val fallbackDelta = when {
            score >= 90 -> 5
            score >= 80 -> 3
            score >= 70 -> 1
            score >= 55 -> 0
            score >= 40 -> -2
            else -> -5
        }
        val proposedDelta = (modelDelta ?: fallbackDelta).coerceIn(-10, 10)
        // 관계 변화는 평가 결과와 방향이 모순되면 안 된다. 모델의 성격별 강도는 유지하되,
        // 명백히 부적절한 답변의 호감도 상승과 우수한 답변의 하락은 서버에서 차단한다.
        val delta = when {
            score < 40 -> proposedDelta.coerceIn(-10, -3)
            score < 55 -> proposedDelta.coerceIn(-10, -1)
            score < 70 -> proposedDelta.coerceIn(-2, 2)
            score < 80 -> proposedDelta.coerceIn(0, 5)
            else -> proposedDelta.coerceIn(1, 10)
        }
        raw["likabilityChange"] = delta
        raw["likability"] = (currentLikability + delta).coerceIn(0, 100)
        raw.putIfAbsent("impression", if (delta > 0) "positive" else if (delta < 0) "negative" else "neutral")
        raw.putIfAbsent("feedback", "응답의 맥락과 태도에 따라 관계가 반영되었습니다.")
        return raw
    }
    
    private fun getUserProfileFromSession(session: ScenarioSession): Map<String, Any> {
        return try {
            val scenarioContent = objectMapper.readValue(session.scenarioContent, Map::class.java) as Map<String, Any>
            scenarioContent["userProfile"] as? Map<String, Any> ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    private fun extractKeyPhrases(userResponse: String, stage: Map<String, Any>): List<String> {
        val keyPhrases = stage["keyPhrases"] as? List<String> ?: emptyList()
        return keyPhrases.filter { phrase ->
            userResponse.lowercase().contains(phrase.lowercase())
        }
    }
    
    private fun updateCharacterStates(currentStates: String, characterId: String, newStates: Map<String, Any>): String {
        return try {
            val existingStates = objectMapper.readValue(currentStates, Map::class.java) as MutableMap<String, Any>
            existingStates[characterId] = newStates
            objectMapper.writeValueAsString(existingStates)
        } catch (e: Exception) {
            objectMapper.writeValueAsString(mapOf(characterId to newStates))
        }
    }
    
    private fun addReviewItemsIfNeeded(
        userId: Long,
        sessionId: String,
        stageId: String,
        userResponse: String,
        aiFeedback: Map<String, Any>
    ) {
        val sessionDifficulty = scenarioSessionRepository.findBySessionId(sessionId)?.difficulty ?: "intermediate"
        val correction = aiFeedback["correction"] as? Map<String, Any>
        if (correction != null && (correction["hasErrors"] as? Boolean) == true) {
            val errors = correction["errors"] as? List<Map<String, Any>> ?: emptyList()
            
            for (error in errors) {
                val savedReviewItem = reviewService.addReviewItem(
                    userId = userId,
                    scenarioId = sessionId,
                    stageId = stageId,
                    originalText = error["original"] as String,
                    correctedText = error["corrected"] as String,
                    explanation = error["explanation"] as String,
                    itemType = when (error["type"]) {
                        "grammar" -> ReviewItemType.GRAMMAR_CORRECTION
                        "vocabulary" -> ReviewItemType.VOCABULARY_IMPROVEMENT
                        "cultural" -> ReviewItemType.CULTURAL_ADJUSTMENT
                        "business" -> ReviewItemType.BUSINESS_EXPRESSION
                        else -> ReviewItemType.GRAMMAR_CORRECTION
                    },
                    keyPhrases = extractKeyPhrases(userResponse, mapOf("keyPhrases" to (aiFeedback["keyPhrases"] as? List<String> ?: emptyList()))),
                    difficulty = sessionDifficulty,
                    score = 50 // Default score for review items
                )
                // ReviewQueueScreen은 review_item 자체가 아니라 review_queue를 조회한다.
                // 교정 저장과 큐 등록을 함께 수행해 사용자가 실제 복습 기능에서 볼 수 있게 한다.
                reviewQueueService.addToReviewQueue(
                    userId = userId,
                    reviewItemId = savedReviewItem.id,
                    priority = if ((aiFeedback["overallScore"] as? Number)?.toInt() ?: 100 < 50) 10 else 5
                )
            }
        }
    }
}
