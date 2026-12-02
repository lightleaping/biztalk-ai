package com.lightleaping.bizenglish.api.fixed

import com.lightleaping.bizenglish.application.fixed.FixedScenarioService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/fixed-scenarios")
class FixedScenarioController(
    private val fixedScenarioService: FixedScenarioService
) {
    
    @GetMapping
    fun getAllFixedScenarios(): ResponseEntity<Any> {
        return try {
            val scenarios = fixedScenarioService.getAllFixedScenarios()
            ResponseEntity.ok(mapOf(
                "success" to true,
                "scenarios" to scenarios.map { scenario ->
                    mapOf(
                        "id" to scenario.id,
                        "scenarioId" to scenario.scenarioId,
                        "title" to scenario.title,
                        "description" to scenario.description,
                        "difficulty" to scenario.difficulty,
                        "estimatedDuration" to scenario.estimatedDuration,
                        "category" to scenario.category
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/{scenarioId}")
    fun getFixedScenarioById(@PathVariable scenarioId: String): ResponseEntity<Any> {
        return try {
            val scenario = fixedScenarioService.getFixedScenarioById(scenarioId)
            if (scenario == null) {
                return ResponseEntity.notFound().build()
            }
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "scenario" to mapOf(
                    "id" to scenario.id,
                    "scenarioId" to scenario.scenarioId,
                    "title" to scenario.title,
                    "description" to scenario.description,
                    "difficulty" to scenario.difficulty,
                    "estimatedDuration" to scenario.estimatedDuration,
                    "category" to scenario.category,
                    "content" to scenario.content,
                    "objectives" to scenario.objectives,
                    "keyPhrases" to scenario.keyPhrases
                )
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/category/{category}")
    fun getFixedScenariosByCategory(@PathVariable category: String): ResponseEntity<Any> {
        return try {
            val scenarios = fixedScenarioService.getFixedScenariosByCategory(category)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "scenarios" to scenarios.map { scenario ->
                    mapOf(
                        "id" to scenario.id,
                        "scenarioId" to scenario.scenarioId,
                        "title" to scenario.title,
                        "description" to scenario.description,
                        "difficulty" to scenario.difficulty,
                        "estimatedDuration" to scenario.estimatedDuration,
                        "category" to scenario.category
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/difficulty/{difficulty}")
    fun getFixedScenariosByDifficulty(@PathVariable difficulty: String): ResponseEntity<Any> {
        return try {
            val scenarios = fixedScenarioService.getFixedScenariosByDifficulty(difficulty)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "scenarios" to scenarios.map { scenario ->
                    mapOf(
                        "id" to scenario.id,
                        "scenarioId" to scenario.scenarioId,
                        "title" to scenario.title,
                        "description" to scenario.description,
                        "difficulty" to scenario.difficulty,
                        "estimatedDuration" to scenario.estimatedDuration,
                        "category" to scenario.category
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/progress")
    fun getUserProgress(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val progress = fixedScenarioService.getUserProgress(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "progress" to progress.map { p ->
                    mapOf(
                        "id" to p.id,
                        "userId" to p.userId,
                        "scenarioId" to p.scenarioId,
                        "currentStage" to p.currentStage,
                        "totalStages" to p.totalStages,
                        "isCompleted" to p.isCompleted,
                        "bestScore" to p.bestScore,
                        "attemptCount" to p.attemptCount,
                        "lastAttemptAt" to p.lastAttemptAt,
                        "completedAt" to p.completedAt
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/{scenarioId}/start")
    fun startFixedScenario(
        @PathVariable scenarioId: String,
        @RequestBody request: StartFixedScenarioRequest
    ): ResponseEntity<Any> {
        return try {
            val result = fixedScenarioService.startFixedScenario(request.userId, scenarioId)
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/{scenarioId}/progress")
    fun updateProgress(
        @PathVariable scenarioId: String,
        @RequestBody request: UpdateProgressRequest
    ): ResponseEntity<Any> {
        return try {
            val result = fixedScenarioService.updateProgress(
                request.userId,
                scenarioId,
                request.currentStage,
                request.score
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/initialize")
    fun initializeFixedScenarios(): ResponseEntity<Any> {
        return try {
            fixedScenarioService.initializeDefaultFixedScenarios()
            ResponseEntity.ok(mapOf("success" to true, "message" to "Fixed scenarios initialized"))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class StartFixedScenarioRequest(
    val userId: Long
)

data class UpdateProgressRequest(
    val userId: Long,
    val currentStage: Int,
    val score: Int
)
