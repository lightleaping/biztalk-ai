package com.lightleaping.bizenglish.api.review

import com.lightleaping.bizenglish.application.review.ReviewService
import com.lightleaping.bizenglish.domain.ReviewItemType
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.*

@ConditionalOnProperty(prefix = "app.features.review", name = ["v2"], havingValue = "true", matchIfMissing = false)
@RestController
@RequestMapping("/api/review")
@Component("apiReviewController")
class ReviewController(
    private val reviewService: ReviewService
) {
    
    @GetMapping("/user/{userId}/today")
    fun getTodayReviewItems(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val items = reviewService.getTodayReviewItems(userId, 5)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "items" to items.map { item ->
                    mapOf(
                        "id" to item.id,
                        "originalText" to item.originalText,
                        "correctedText" to item.correctedText,
                        "explanation" to item.explanation,
                        "itemType" to item.itemType,
                        "keyPhrases" to item.keyPhrases,
                        "difficulty" to item.difficulty,
                        "score" to item.score,
                        "scenarioId" to item.scenarioId,
                        "stageId" to item.stageId
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/statistics")
    fun getReviewStatistics(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val statistics = reviewService.getReviewStatistics(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "statistics" to statistics
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/session/start")
    fun startReviewSession(@RequestBody request: StartReviewSessionRequest): ResponseEntity<Any> {
        return try {
            val result = reviewService.startReviewSession(request.userId)
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/session/{sessionId}/answer")
    fun submitReviewAnswer(
        @PathVariable sessionId: Long,
        @RequestBody request: ReviewAnswerRequest
    ): ResponseEntity<Any> {
        return try {
            val result = reviewService.submitReviewAnswer(
                sessionId = sessionId,
                itemId = request.itemId,
                userAnswer = request.userAnswer,
                isCorrect = request.isCorrect,
                timeSpent = request.timeSpent
            )
            ResponseEntity.ok(result)
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/history")
    fun getReviewHistory(@PathVariable userId: Long, @RequestParam days: Int = 30): ResponseEntity<Any> {
        return try {
            val history = reviewService.getReviewHistory(userId, days)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "history" to history
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/item/add")
    fun addReviewItem(@RequestBody request: AddReviewItemRequest): ResponseEntity<Any> {
        return try {
            reviewService.addReviewItem(
                userId = request.userId,
                scenarioId = request.scenarioId,
                stageId = request.stageId,
                originalText = request.originalText,
                correctedText = request.correctedText,
                explanation = request.explanation,
                itemType = request.itemType,
                keyPhrases = request.keyPhrases,
                difficulty = request.difficulty,
                score = request.score
            )
            ResponseEntity.ok(mapOf("success" to true))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class StartReviewSessionRequest(
    val userId: Long
)

data class ReviewAnswerRequest(
    val itemId: Long,
    val userAnswer: String,
    val isCorrect: Boolean,
    val timeSpent: Int
)

data class AddReviewItemRequest(
    val userId: Long,
    val scenarioId: String,
    val stageId: String,
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val itemType: ReviewItemType,
    val keyPhrases: List<String>,
    val difficulty: String,
    val score: Int
)
