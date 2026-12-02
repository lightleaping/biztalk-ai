package com.lightleaping.bizenglish.api.scenario

import com.lightleaping.bizenglish.application.scenario.ScenarioSessionService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.security.core.Authentication
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus

@RestController
@RequestMapping("/api/scenario-sessions")
class ScenarioSessionController(
    private val scenarioSessionService: ScenarioSessionService
) {
    
    @PostMapping("/start")
    fun startScenarioSession(@RequestBody request: StartScenarioSessionRequest): ResponseEntity<Any> {
        return try {
            val result = scenarioSessionService.startScenarioSession(
                userId = request.userId,
                scenarioType = request.scenarioType,
                topic = request.topic,
                difficulty = request.difficulty,
                userProfile = request.userProfile
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/{sessionId}/interact")
    fun processStageInteraction(
        @PathVariable sessionId: String,
        @RequestBody request: StageInteractionRequest,
        authentication: Authentication?
    ): ResponseEntity<Any> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        scenarioSessionService.requireOwnership(sessionId, userId)
        return try {
            val result = scenarioSessionService.processStageInteraction(
                sessionId = sessionId,
                stageId = request.stageId,
                stageNumber = request.stageNumber,
                characterMessage = request.characterMessage,
                userResponse = request.userResponse,
                inputMethod = request.inputMethod,
                interactionTime = request.interactionTime,
                conversationHistory = request.conversationHistory
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/{sessionId}/complete")
    fun completeScenarioSession(@PathVariable sessionId: String, authentication: Authentication?): ResponseEntity<Any> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        scenarioSessionService.requireOwnership(sessionId, userId)
        return try {
            val result = scenarioSessionService.completeScenarioSession(sessionId)
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/{sessionId}")
    fun getSessionForResume(
        @PathVariable sessionId: String,
        @RequestParam userId: Long
    ): ResponseEntity<Any> = try {
        ResponseEntity.ok(scenarioSessionService.getSessionForResume(sessionId, userId))
    } catch (e: IllegalArgumentException) {
        ResponseEntity.badRequest().body(mapOf("success" to false, "error" to e.message))
    }

    @GetMapping("/{sessionId}/details")
    fun getSessionDetails(
        @PathVariable sessionId: String,
        authentication: Authentication?
    ): ResponseEntity<Any> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        scenarioSessionService.requireOwnership(sessionId, userId)
        return ResponseEntity.ok(scenarioSessionService.getSessionDetails(sessionId))
    }
    
    @GetMapping("/user/{userId}")
    fun getUserSessions(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val sessions = scenarioSessionService.getUserSessions(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sessions" to sessions
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/active")
    fun getActiveSessions(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val sessions = scenarioSessionService.getActiveSessions(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sessions" to sessions
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/history")
    fun getSessionHistory(
        @PathVariable userId: Long,
        @RequestParam scenarioType: String? = null
    ): ResponseEntity<Any> {
        return try {
            val history = scenarioSessionService.getSessionHistory(userId, scenarioType)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "history" to history
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class StartScenarioSessionRequest(
    val userId: Long,
    val scenarioType: String, // instant, game, fixed
    val topic: String? = null,
    val difficulty: String,
    val userProfile: Map<String, Any>
)

data class StageInteractionRequest(
    val stageId: String,
    val stageNumber: Int,
    val characterMessage: String,
    val userResponse: String,
    val inputMethod: String = "text",
    val interactionTime: Int = 0,
    // 대화 히스토리 (이번 세션 내의 대화 맥락)
    val conversationHistory: List<ConversationMessage>? = null
)

data class ConversationMessage(
    val role: String,  // "system", "user", "assistant"
    val content: String
)
