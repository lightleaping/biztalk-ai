package com.lightleaping.bizenglish.api.game

import com.lightleaping.bizenglish.application.game.GameScenarioService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/game-scenarios")
class GameScenarioController(
    private val gameScenarioService: GameScenarioService
) {
    
    @PostMapping("/save")
    fun saveGameProgress(@RequestBody request: SaveGameProgressRequest): ResponseEntity<Any> {
        return try {
            val result = gameScenarioService.saveGameProgress(
                userId = request.userId,
                scenarioId = request.scenarioId,
                saveName = request.saveName,
                currentStage = request.currentStage,
                gameState = request.gameState,
                characterStates = request.characterStates,
                unlockedChoices = request.unlockedChoices,
                hiddenResponses = request.hiddenResponses,
                totalScore = request.totalScore,
                playTime = request.playTime
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/load/{saveId}")
    fun loadGameProgress(@PathVariable saveId: Long, @RequestParam userId: Long): ResponseEntity<Any> {
        return try {
            val result = gameScenarioService.loadGameProgress(userId, saveId)
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/saves")
    fun getUserSaves(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val saves = gameScenarioService.getUserSaves(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "saves" to saves
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/complete")
    fun completeGameScenario(@RequestBody request: CompleteGameScenarioRequest): ResponseEntity<Any> {
        return try {
            val result = gameScenarioService.completeGameScenario(
                userId = request.userId,
                scenarioId = request.scenarioId,
                endingType = request.endingType,
                endingTitle = request.endingTitle,
                endingDescription = request.endingDescription,
                finalScore = request.finalScore,
                characterRelationships = request.characterRelationships,
                achievements = request.achievements,
                playTime = request.playTime
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/endings")
    fun getUserEndings(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val endings = gameScenarioService.getUserEndings(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "endings" to endings
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/gallery")
    fun getEndingGallery(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val gallery = gameScenarioService.getEndingGallery(userId)
            ResponseEntity.ok(gallery)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/check-hidden-choices")
    fun checkHiddenChoices(@RequestBody request: CheckHiddenChoicesRequest): ResponseEntity<Any> {
        return try {
            val availableChoices = gameScenarioService.checkHiddenChoices(
                currentStage = request.currentStage,
                characterLikability = request.characterLikability,
                unlockedChoices = request.unlockedChoices,
                stageChoices = request.stageChoices
            )
            ResponseEntity.ok(mapOf(
                "success" to true,
                "availableChoices" to availableChoices
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/get-hidden-responses")
    fun getHiddenResponses(@RequestBody request: GetHiddenResponsesRequest): ResponseEntity<Any> {
        return try {
            val responses = gameScenarioService.getHiddenResponses(
                characterLikability = request.characterLikability,
                stageHiddenResponses = request.stageHiddenResponses
            )
            ResponseEntity.ok(mapOf(
                "success" to true,
                "hiddenResponses" to responses
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class SaveGameProgressRequest(
    val userId: Long,
    val scenarioId: String,
    val saveName: String,
    val currentStage: Int,
    val gameState: Map<String, Any>,
    val characterStates: Map<String, Any>,
    val unlockedChoices: List<String>,
    val hiddenResponses: List<String>,
    val totalScore: Int,
    val playTime: Int
)

data class CompleteGameScenarioRequest(
    val userId: Long,
    val scenarioId: String,
    val endingType: String,
    val endingTitle: String,
    val endingDescription: String,
    val finalScore: Int,
    val characterRelationships: Map<String, Any>,
    val achievements: List<String>,
    val playTime: Int
)

data class CheckHiddenChoicesRequest(
    val currentStage: Int,
    val characterLikability: Map<String, Int>,
    val unlockedChoices: List<String>,
    val stageChoices: List<Map<String, Any>>
)

data class GetHiddenResponsesRequest(
    val characterLikability: Map<String, Int>,
    val stageHiddenResponses: List<Map<String, Any>>
)
