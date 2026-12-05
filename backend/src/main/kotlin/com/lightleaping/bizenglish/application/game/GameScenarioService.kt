package com.lightleaping.bizenglish.application.game

import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.domain.GameScenarioEnding
import com.lightleaping.bizenglish.domain.GameScenarioSave
import com.lightleaping.bizenglish.repository.GameScenarioEndingRepository
import com.lightleaping.bizenglish.repository.GameScenarioSaveRepository
import com.lightleaping.bizenglish.application.badge.BadgeService
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class GameScenarioService(
    private val gameScenarioSaveRepository: GameScenarioSaveRepository,
    private val gameScenarioEndingRepository: GameScenarioEndingRepository,
    private val objectMapper: ObjectMapper,
    private val badgeService: BadgeService
) {
    
    fun saveGameProgress(
        userId: Long,
        scenarioId: String,
        saveName: String,
        currentStage: Int,
        gameState: Map<String, Any>,
        characterStates: Map<String, Any>,
        unlockedChoices: List<String>,
        hiddenResponses: List<String>,
        totalScore: Int,
        playTime: Int
    ): Map<String, Any> {
        val gameSave = GameScenarioSave(
            userId = userId,
            scenarioId = scenarioId,
            saveName = saveName,
            currentStage = currentStage,
            gameState = objectMapper.writeValueAsString(gameState),
            characterStates = objectMapper.writeValueAsString(characterStates),
            unlockedChoices = objectMapper.writeValueAsString(unlockedChoices),
            hiddenResponses = objectMapper.writeValueAsString(hiddenResponses),
            totalScore = totalScore,
            playTime = playTime,
            lastPlayedAt = LocalDateTime.now()
        )
        
        val savedSave = gameScenarioSaveRepository.save(gameSave)
        
        return mapOf(
            "success" to true,
            "saveId" to savedSave.id,
            "message" to "Game progress saved successfully"
        ) as Map<String, Any>
    }
    
    fun loadGameProgress(userId: Long, saveId: Long): Map<String, Any> {
        val gameSave = gameScenarioSaveRepository.findById(saveId).orElse(null)
        if (gameSave == null || gameSave.userId != userId) {
            return mapOf("success" to false, "error" to "Save not found")
        }
        
        return mapOf(
            "success" to true,
            "save" to mapOf(
                "id" to gameSave.id,
                "scenarioId" to gameSave.scenarioId,
                "saveName" to gameSave.saveName,
                "currentStage" to gameSave.currentStage,
                "gameState" to objectMapper.readValue(gameSave.gameState, Map::class.java) as Map<String, Any>,
                "characterStates" to objectMapper.readValue(gameSave.characterStates, Map::class.java) as Map<String, Any>,
                "unlockedChoices" to objectMapper.readValue(gameSave.unlockedChoices, List::class.java) as List<String>,
                "hiddenResponses" to objectMapper.readValue(gameSave.hiddenResponses, List::class.java) as List<String>,
                "totalScore" to gameSave.totalScore,
                "playTime" to gameSave.playTime,
                "isCompleted" to gameSave.isCompleted,
                "endingType" to gameSave.endingType
            )
        ) as Map<String, Any>
    }
    
    fun getUserSaves(userId: Long): List<Map<String, Any>> {
        val saves = gameScenarioSaveRepository.findByUserId(userId)
        return saves.map { save ->
            mapOf(
                "id" to save.id,
                "scenarioId" to save.scenarioId,
                "saveName" to save.saveName,
                "currentStage" to save.currentStage,
                "totalScore" to save.totalScore,
                "playTime" to save.playTime,
                "isCompleted" to save.isCompleted,
                "endingType" to (save.endingType ?: ""),
                "lastPlayedAt" to save.lastPlayedAt
            ) as Map<String, Any>
        }
    }
    
    fun completeGameScenario(
        userId: Long,
        scenarioId: String,
        endingType: String,
        endingTitle: String,
        endingDescription: String,
        finalScore: Int,
        characterRelationships: Map<String, Any>,
        achievements: List<String>,
        playTime: Int
    ): Map<String, Any> {
        // 게임 완료 처리
        val gameEnding = GameScenarioEnding(
            userId = userId,
            scenarioId = scenarioId,
            endingType = endingType,
            endingTitle = endingTitle,
            endingDescription = endingDescription,
            finalScore = finalScore,
            characterRelationships = objectMapper.writeValueAsString(characterRelationships),
            achievements = objectMapper.writeValueAsString(achievements),
            playTime = playTime
        )
        
        val savedEnding = gameScenarioEndingRepository.save(gameEnding)

        badgeService.checkAndAwardBadges(
            userId = userId,
            eventType = "ending_unlocked",
            eventData = mapOf(
                "userId" to userId,
                "endingId" to (savedEnding.id ?: 0L),
                "scenarioId" to scenarioId,
                "endingType" to endingType,
                "score" to finalScore,
                "likability" to (characterRelationships.values.mapNotNull { (it as? Number)?.toInt() }.maxOrNull() ?: 0)
            )
        )
        
        // 진행 중인 저장 파일들을 완료 상태로 변경
        val activeSaves = gameScenarioSaveRepository.findByUserIdAndScenarioId(userId, scenarioId)
            .filter { !it.isCompleted }
        
        activeSaves.forEach { save ->
            val updatedSave = save.copy(
                isCompleted = true,
                endingType = endingType
            )
            gameScenarioSaveRepository.save(updatedSave)
        }
        
        return mapOf(
            "success" to true,
            "ending" to mapOf(
                "endingType" to endingType,
                "endingTitle" to endingTitle,
                "endingDescription" to endingDescription,
                "finalScore" to finalScore,
                "characterRelationships" to characterRelationships,
                "achievements" to achievements,
                "playTime" to playTime
            )
        )
    }
    
    fun getUserEndings(userId: Long): List<Map<String, Any>> {
        val endings = gameScenarioEndingRepository.findByUserId(userId)
        return endings.map { ending ->
            mapOf(
                "id" to ending.id,
                "scenarioId" to ending.scenarioId,
                "endingType" to ending.endingType,
                "endingTitle" to ending.endingTitle,
                "endingDescription" to ending.endingDescription,
                "finalScore" to ending.finalScore,
                "characterRelationships" to objectMapper.readValue(ending.characterRelationships, Map::class.java),
                "achievements" to objectMapper.readValue(ending.achievements, List::class.java),
                "playTime" to ending.playTime,
                "unlockedAt" to ending.unlockedAt
            )
        }
    }
    
    fun getEndingGallery(userId: Long): Map<String, Any> {
        val endings = gameScenarioEndingRepository.findByUserId(userId)
        val endingsByScenario = endings.groupBy { it.scenarioId }
        
        val gallery = endingsByScenario.mapValues { (scenarioId, scenarioEndings) ->
            mapOf(
                "scenarioId" to scenarioId,
                "endings" to scenarioEndings.map { ending ->
                    mapOf(
                        "endingType" to ending.endingType,
                        "endingTitle" to ending.endingTitle,
                        "endingDescription" to ending.endingDescription,
                        "finalScore" to ending.finalScore,
                        "unlockedAt" to ending.unlockedAt
                    ) as Map<String, Any>
                } as List<Map<String, Any>>,
                "totalEndings" to scenarioEndings.size,
                "bestScore" to (scenarioEndings.maxOfOrNull { it.finalScore } ?: 0)
            ) as Map<String, Any>
        }
        
        return mapOf(
            "success" to true,
            "gallery" to gallery,
            "totalEndings" to endings.size,
            "scenariosCompleted" to endingsByScenario.size
        )
    }
    
    fun checkHiddenChoices(
        currentStage: Int,
        characterLikability: Map<String, Int>,
        unlockedChoices: List<String>,
        stageChoices: List<Map<String, Any>>
    ): List<Map<String, Any>> {
        val availableChoices = mutableListOf<Map<String, Any>>()
        
        for (choice in stageChoices) {
            val choiceId = choice["id"] as String
            val isHidden = choice["isHidden"] as? Boolean ?: false
            val unlockCondition = choice["unlockCondition"] as? String
            
            if (!isHidden) {
                availableChoices.add(choice)
            } else if (unlockCondition != null && isConditionMet(unlockCondition, characterLikability, unlockedChoices)) {
                availableChoices.add(choice)
            }
        }
        
        return availableChoices
    }
    
    private fun isConditionMet(
        condition: String,
        characterLikability: Map<String, Int>,
        unlockedChoices: List<String>
    ): Boolean {
        return when (condition) {
            "high_likability" -> characterLikability.values.any { it >= 80 }
            "low_likability" -> characterLikability.values.any { it <= 30 }
            "medium_likability" -> characterLikability.values.any { it in 40..70 }
            "all_characters_happy" -> characterLikability.values.all { it >= 70 }
            "any_character_angry" -> characterLikability.values.any { it <= 40 }
            else -> false
        }
    }
    
    fun getHiddenResponses(
        characterLikability: Map<String, Int>,
        stageHiddenResponses: List<Map<String, Any>>
    ): List<String> {
        val responses = mutableListOf<String>()
        
        for (hiddenResponse in stageHiddenResponses) {
            val condition = hiddenResponse["condition"] as String
            val response = hiddenResponse["response"] as String
            
            if (isConditionMet(condition, characterLikability, emptyList())) {
                responses.add(response)
            }
        }
        
        return responses
    }
}
