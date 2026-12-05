package com.lightleaping.bizenglish.api.session

import com.lightleaping.bizenglish.application.session.SessionService
import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.session.SessionTurnRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty

@RestController
@RequestMapping("/api/session")
@ConditionalOnProperty(prefix = "app.features", name = ["legacy-session-api"], havingValue = "true", matchIfMissing = false)
class SessionController(
    private val sessionService: SessionService,
    private val sessionRepository: SessionRepository,
    private val sessionTurnRepository: SessionTurnRepository
) {

    @PostMapping("/start")
    fun startSession(@RequestBody request: SessionStartRequest): ResponseEntity<Any> {
        return try {
            val response = sessionService.startSession(
                userId = request.userId,
                scenarioId = request.scenarioId,
                mode = request.mode ?: "instant"
            )
            println("Session started successfully: ${response.sessionId}")
            ResponseEntity.ok(response)
        } catch (e: Exception) {
            println("Session start error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/{sessionId}/turn")
    fun submitTurn(@PathVariable sessionId: Long, @RequestBody request: SessionTurnRequest): ResponseEntity<Any> {
        return try {
            val response = sessionService.submitTurn(
                sessionId = sessionId,
                userResponse = request.userResponse,
                turnType = request.turnType ?: "text"
            )
            println("Session turn submitted successfully")
            ResponseEntity.ok(response)
        } catch (e: Exception) {
            println("Session turn error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/{sessionId}")
    fun getSession(@PathVariable sessionId: Long): ResponseEntity<Any> {
        return try {
            val session = sessionRepository.findById(sessionId)
            if (session.isPresent) {
                val value = session.get()
                ResponseEntity.ok(sessionView(value))
            } else {
                ResponseEntity.notFound().build()
            }
        } catch (e: Exception) {
            println("Get session error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/{sessionId}/turns")
    fun getSessionTurns(@PathVariable sessionId: Long): ResponseEntity<Any> {
        return try {
            val turns = sessionTurnRepository.findBySessionIdOrderByTurnNumberAsc(sessionId)
            ResponseEntity.ok(turns.map { turn -> mapOf(
                "id" to turn.id, "sessionId" to turn.sessionId, "turnNumber" to turn.turnNumber,
                "userInput" to turn.userInput, "turnType" to turn.turnType,
                "scoreDelta" to turn.scoreDelta, "feedback" to turn.feedback, "createdAt" to turn.createdAt
            ) })
        } catch (e: Exception) {
            println("Get session turns error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/user/{userId}")
    fun getUserSessions(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val sessions = sessionRepository.findByUserIdOrderByCreatedAtDesc(userId)
            ResponseEntity.ok(sessions.map(::sessionView))
        } catch (e: Exception) {
            println("Get user sessions error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/{sessionId}/complete")
    fun completeSession(@PathVariable sessionId: Long): ResponseEntity<Any> {
        return try {
            println("Complete session request: sessionId=$sessionId")
            val response = sessionService.completeSession(sessionId)
            println("Session completed successfully")
            ResponseEntity.ok(response)
        } catch (e: Exception) {
            println("Complete session error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun sessionView(session: com.lightleaping.bizenglish.domain.session.Session): Map<String, Any?> = mapOf(
        "id" to session.id,
        "userId" to session.userId,
        "scenarioId" to session.scenario.id,
        "scenarioTitle" to session.scenario.title,
        "scenarioDescription" to session.scenario.description,
        "score" to session.score,
        "finalScore" to session.finalScore,
        "status" to session.status,
        "mode" to session.mode,
        "duration" to session.duration,
        "hasHiddenChoice" to session.hasHiddenChoice,
        "isCompleted" to session.isCompleted,
        "createdAt" to session.createdAt,
        "updatedAt" to session.updatedAt
    )
}

data class SessionStartRequest(
    val userId: Long,
    val scenarioId: String,
    val mode: String? = null
)

data class SessionTurnRequest(
    val userResponse: String,
    val turnType: String? = null
)
