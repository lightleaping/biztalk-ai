package com.lightleaping.bizenglish.api.controller

import com.lightleaping.bizenglish.application.service.ReviewQueueService
import com.lightleaping.bizenglish.application.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import jakarta.validation.Valid
import com.lightleaping.bizenglish.repository.ReviewItemRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.security.core.Authentication
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/review")
class ReviewController(
    private val reviewQueueService: ReviewQueueService,
    @Qualifier("scenarioReviewItemRepository") private val reviewItemRepository: ReviewItemRepository
) {
    
    @PostMapping("/queue/add")
    fun addToReviewQueue(
        @Valid @RequestBody request: AddToReviewQueueRequest
    ): ResponseEntity<ApiResponse<ReviewQueueDto>> {
        return try {
            val reviewQueue = reviewQueueService.addToReviewQueue(
                request.userId,
                request.reviewItemId,
                request.priority
            )
            
            val reviewQueueDto = ReviewQueueDto(
                id = reviewQueue.id,
                userId = reviewQueue.userId,
                reviewItemId = reviewQueue.reviewItemId,
                scheduledAt = reviewQueue.scheduledAt,
                priority = reviewQueue.priority,
                status = reviewQueue.status,
                attempts = reviewQueue.attempts,
                lastAttemptAt = reviewQueue.lastAttemptAt,
                nextReviewAt = reviewQueue.nextReviewAt,
                intervalDays = reviewQueue.intervalDays,
                easeFactor = reviewQueue.easeFactor,
                createdAt = reviewQueue.createdAt
            )
            
            ResponseEntity.ok(ApiResponse.success(reviewQueueDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 큐 추가 실패"))
        }
    }
    
    @GetMapping("/queue/{userId}")
    fun getReviewQueue(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "20") limit: Int
    ): ResponseEntity<ApiResponse<List<ReviewQueueDto>>> {
        return try {
            val reviewQueues = reviewQueueService.getReviewQueue(userId, limit)
            val reviewQueueDtos = reviewQueues.map { reviewQueue ->
                ReviewQueueDto(
                    id = reviewQueue.id,
                    userId = reviewQueue.userId,
                    reviewItemId = reviewQueue.reviewItemId,
                    scheduledAt = reviewQueue.scheduledAt,
                    priority = reviewQueue.priority,
                    status = reviewQueue.status,
                    attempts = reviewQueue.attempts,
                    lastAttemptAt = reviewQueue.lastAttemptAt,
                    nextReviewAt = reviewQueue.nextReviewAt,
                    intervalDays = reviewQueue.intervalDays,
                    easeFactor = reviewQueue.easeFactor,
                    createdAt = reviewQueue.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(reviewQueueDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 큐 조회 실패"))
        }
    }

    @GetMapping("/queue/{userId}/details")
    fun getReviewQueueDetails(@PathVariable userId: Long, @RequestParam(defaultValue = "50") limit: Int): ResponseEntity<Any> {
        return try {
            val queues = reviewQueueService.getReviewQueue(userId, limit)
            val details = queues.mapNotNull { queue ->
                reviewItemRepository.findById(queue.reviewItemId).orElse(null)?.let { item ->
                    mapOf(
                        "queueId" to queue.id,
                        "reviewItemId" to item.id,
                        "originalText" to item.originalText,
                        "correctedText" to item.correctedText,
                        "explanation" to item.explanation,
                        "itemType" to item.itemType.name,
                        "keyPhrases" to item.keyPhrases,
                        "difficulty" to item.difficulty,
                        "score" to item.score,
                        "priority" to queue.priority,
                        "status" to queue.status,
                        "attempts" to queue.attempts,
                        "nextReviewAt" to queue.nextReviewAt,
                        "scenarioId" to item.scenarioId,
                        "stageId" to item.stageId
                    )
                }
            }
            ResponseEntity.ok(ApiResponse.success(details))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error<List<Map<String, Any?>>>(e.message ?: "복습 상세 조회 실패"))
        }
    }
    
    @PostMapping("/session/start")
    fun startReviewSession(
        @Valid @RequestBody request: StartReviewSessionRequest
    ): ResponseEntity<ApiResponse<ReviewSessionDto>> {
        return try {
            val session = reviewQueueService.startReviewSession(
                request.userId,
                request.sessionType
            )
            
            val sessionDto = ReviewSessionDto(
                id = session.id,
                userId = session.userId,
                startedAt = session.startedAt,
                endedAt = session.endedAt,
                totalItems = session.totalItems,
                completedItems = session.completedItems,
                correctAnswers = session.correctAnswers,
                incorrectAnswers = session.incorrectAnswers,
                averageResponseTime = session.averageResponseTime,
                sessionType = session.sessionType,
                isCompleted = session.isCompleted
            )
            
            ResponseEntity.ok(ApiResponse.success(sessionDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 세션 시작 실패"))
        }
    }
    
    @PostMapping("/session/submit")
    fun submitReviewAnswer(
        @Valid @RequestBody request: SubmitReviewAnswerRequest,
        authentication: Authentication?
    ): ResponseEntity<ApiResponse<ReviewItemHistoryDto>> {
        val userId = authentication?.principal as? Long ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        reviewQueueService.requireSessionOwnership(request.sessionId, userId)
        return try {
            val history = reviewQueueService.submitReviewAnswer(
                request.sessionId,
                request.reviewItemId,
                request.userAnswer
            )
            
            val historyDto = ReviewItemHistoryDto(
                id = history.id,
                reviewItemId = history.reviewItemId,
                userId = history.userId,
                sessionId = history.sessionId,
                userAnswer = history.userAnswer,
                isCorrect = history.isCorrect,
                responseTime = history.responseTime,
                difficulty = history.difficulty,
                feedback = history.feedback,
                reviewedAt = history.reviewedAt
            )
            
            ResponseEntity.ok(ApiResponse.success(historyDto))
        } catch (e: ResponseStatusException) {
            throw e
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 답안 제출 실패"))
        }
    }
    
    @PostMapping("/session/complete")
    fun completeReviewSession(
        @Valid @RequestBody request: CompleteReviewSessionRequest,
        authentication: Authentication?
    ): ResponseEntity<ApiResponse<ReviewSessionDto>> {
        val userId = authentication?.principal as? Long ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        reviewQueueService.requireSessionOwnership(request.sessionId, userId)
        return try {
            val session = reviewQueueService.completeReviewSession(request.sessionId)
            
            val sessionDto = ReviewSessionDto(
                id = session.id,
                userId = session.userId,
                startedAt = session.startedAt,
                endedAt = session.endedAt,
                totalItems = session.totalItems,
                completedItems = session.completedItems,
                correctAnswers = session.correctAnswers,
                incorrectAnswers = session.incorrectAnswers,
                averageResponseTime = session.averageResponseTime,
                sessionType = session.sessionType,
                isCompleted = session.isCompleted
            )
            
            ResponseEntity.ok(ApiResponse.success(sessionDto))
        } catch (e: ResponseStatusException) {
            throw e
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 세션 완료 실패"))
        }
    }
    
    @PostMapping("/spaced-repetition/update")
    fun updateSpacedRepetition(
        @Valid @RequestBody request: UpdateSpacedRepetitionRequest
    ): ResponseEntity<ApiResponse<ReviewQueueDto>> {
        return try {
            val reviewQueue = reviewQueueService.updateSpacedRepetition(
                request.reviewItemId,
                request.performance
            )
            
            val reviewQueueDto = ReviewQueueDto(
                id = reviewQueue.id,
                userId = reviewQueue.userId,
                reviewItemId = reviewQueue.reviewItemId,
                scheduledAt = reviewQueue.scheduledAt,
                priority = reviewQueue.priority,
                status = reviewQueue.status,
                attempts = reviewQueue.attempts,
                lastAttemptAt = reviewQueue.lastAttemptAt,
                nextReviewAt = reviewQueue.nextReviewAt,
                intervalDays = reviewQueue.intervalDays,
                easeFactor = reviewQueue.easeFactor,
                createdAt = reviewQueue.createdAt
            )
            
            ResponseEntity.ok(ApiResponse.success(reviewQueueDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "간격 반복 업데이트 실패"))
        }
    }
    
    @GetMapping("/statistics/{userId}")
    fun getReviewStatistics(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "7") days: Int
    ): ResponseEntity<ApiResponse<ReviewStatisticsDto>> {
        return try {
            val statistics = reviewQueueService.getReviewStatistics(userId, days)
            
            val statisticsDto = ReviewStatisticsDto(
                id = statistics.id,
                userId = statistics.userId,
                date = statistics.date,
                totalReviews = statistics.totalReviews,
                correctReviews = statistics.correctReviews,
                incorrectReviews = statistics.incorrectReviews,
                averageScore = statistics.averageScore,
                timeSpent = statistics.timeSpent,
                streakDays = statistics.streakDays,
                longestStreak = statistics.longestStreak,
                lastUpdated = statistics.lastUpdated
            )
            
            ResponseEntity.ok(ApiResponse.success(statisticsDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 통계 조회 실패"))
        }
    }
    
    @GetMapping("/due-items/{userId}")
    fun getDueItems(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<ReviewQueueDto>>> {
        return try {
            val dueItems = reviewQueueService.getDueItems(userId)
            val dueItemDtos = dueItems.map { reviewQueue ->
                ReviewQueueDto(
                    id = reviewQueue.id,
                    userId = reviewQueue.userId,
                    reviewItemId = reviewQueue.reviewItemId,
                    scheduledAt = reviewQueue.scheduledAt,
                    priority = reviewQueue.priority,
                    status = reviewQueue.status,
                    attempts = reviewQueue.attempts,
                    lastAttemptAt = reviewQueue.lastAttemptAt,
                    nextReviewAt = reviewQueue.nextReviewAt,
                    intervalDays = reviewQueue.intervalDays,
                    easeFactor = reviewQueue.easeFactor,
                    createdAt = reviewQueue.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(dueItemDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "예정된 항목 조회 실패"))
        }
    }
    
    @PostMapping("/schedule/optimize")
    fun optimizeReviewSchedule(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<ReviewQueueDto>>> {
        return try {
            val optimizedItems = reviewQueueService.optimizeReviewSchedule(userId)
            val optimizedItemDtos = optimizedItems.map { reviewQueue ->
                ReviewQueueDto(
                    id = reviewQueue.id,
                    userId = reviewQueue.userId,
                    reviewItemId = reviewQueue.reviewItemId,
                    scheduledAt = reviewQueue.scheduledAt,
                    priority = reviewQueue.priority,
                    status = reviewQueue.status,
                    attempts = reviewQueue.attempts,
                    lastAttemptAt = reviewQueue.lastAttemptAt,
                    nextReviewAt = reviewQueue.nextReviewAt,
                    intervalDays = reviewQueue.intervalDays,
                    easeFactor = reviewQueue.easeFactor,
                    createdAt = reviewQueue.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(optimizedItemDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "복습 스케줄 최적화 실패"))
        }
    }
}
