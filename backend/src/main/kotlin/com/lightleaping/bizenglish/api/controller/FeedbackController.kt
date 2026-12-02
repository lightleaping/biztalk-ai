package com.lightleaping.bizenglish.api.controller

import com.lightleaping.bizenglish.application.service.FeedbackService
import com.lightleaping.bizenglish.application.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import jakarta.validation.Valid

@RestController
@RequestMapping("/api/feedback")
class FeedbackController(
    private val feedbackService: FeedbackService
) {
    
    @PostMapping("/generate")
    fun generateDetailedFeedback(
        @Valid @RequestBody request: GenerateFeedbackRequest
    ): ResponseEntity<ApiResponse<DetailedFeedbackDto>> {
        return try {
            val feedback = feedbackService.generateDetailedFeedback(
                request.sessionTurnId,
                request.userInput
            )
            
            val feedbackDto = DetailedFeedbackDto(
                id = feedback.id,
                sessionTurnId = feedback.sessionTurnId,
                userId = feedback.userId,
                originalInput = feedback.originalInput,
                correctedText = feedback.correctedText,
                grammarScore = feedback.grammarScore,
                politenessScore = feedback.politenessScore,
                clarityScore = feedback.clarityScore,
                businessAppropriatenessScore = feedback.businessAppropriatenessScore,
                overallScore = feedback.overallScore,
                detailedAnalysis = feedback.detailedAnalysis,
                suggestions = feedback.suggestions,
                keyPhrasesUsed = feedback.keyPhrasesUsed,
                keyPhrasesMissed = feedback.keyPhrasesMissed,
                pronunciationScore = feedback.pronunciationScore,
                fluencyScore = feedback.fluencyScore,
                confidenceScore = feedback.confidenceScore,
                createdAt = feedback.createdAt
            )
            
            ResponseEntity.ok(ApiResponse.success(feedbackDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "피드백 생성 실패"))
        }
    }
    
    @GetMapping("/session-turn/{sessionTurnId}")
    fun getFeedbackBySessionTurn(
        @PathVariable sessionTurnId: Long
    ): ResponseEntity<ApiResponse<DetailedFeedbackDto?>> {
        return try {
            val feedback = feedbackService.getFeedbackBySessionTurn(sessionTurnId)
            val feedbackDto = feedback?.let { fb ->
                DetailedFeedbackDto(
                    id = fb.id,
                    sessionTurnId = fb.sessionTurnId,
                    userId = fb.userId,
                    originalInput = fb.originalInput,
                    correctedText = fb.correctedText,
                    grammarScore = fb.grammarScore,
                    politenessScore = fb.politenessScore,
                    clarityScore = fb.clarityScore,
                    businessAppropriatenessScore = fb.businessAppropriatenessScore,
                    overallScore = fb.overallScore,
                    detailedAnalysis = fb.detailedAnalysis,
                    suggestions = fb.suggestions,
                    keyPhrasesUsed = fb.keyPhrasesUsed,
                    keyPhrasesMissed = fb.keyPhrasesMissed,
                    pronunciationScore = fb.pronunciationScore,
                    fluencyScore = fb.fluencyScore,
                    confidenceScore = fb.confidenceScore,
                    createdAt = fb.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(feedbackDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "피드백 조회 실패"))
        }
    }
    
    @GetMapping("/history/{userId}")
    fun getFeedbackHistory(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "20") limit: Int
    ): ResponseEntity<ApiResponse<List<DetailedFeedbackDto>>> {
        return try {
            val feedbacks = feedbackService.getFeedbackHistory(userId, limit)
            val feedbackDtos = feedbacks.map { feedback ->
                DetailedFeedbackDto(
                    id = feedback.id,
                    sessionTurnId = feedback.sessionTurnId,
                    userId = feedback.userId,
                    originalInput = feedback.originalInput,
                    correctedText = feedback.correctedText,
                    grammarScore = feedback.grammarScore,
                    politenessScore = feedback.politenessScore,
                    clarityScore = feedback.clarityScore,
                    businessAppropriatenessScore = feedback.businessAppropriatenessScore,
                    overallScore = feedback.overallScore,
                    detailedAnalysis = feedback.detailedAnalysis,
                    suggestions = feedback.suggestions,
                    keyPhrasesUsed = feedback.keyPhrasesUsed,
                    keyPhrasesMissed = feedback.keyPhrasesMissed,
                    pronunciationScore = feedback.pronunciationScore,
                    fluencyScore = feedback.fluencyScore,
                    confidenceScore = feedback.confidenceScore,
                    createdAt = feedback.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(feedbackDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "피드백 히스토리 조회 실패"))
        }
    }
    
    @PostMapping("/stats/update")
    fun updateFeedbackStats(
        @Valid @RequestBody request: UpdateFeedbackStatsRequest
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            val feedback = feedbackService.getFeedbackBySessionTurn(request.sessionTurnId)
                ?: throw IllegalArgumentException("피드백을 찾을 수 없습니다")
            
            feedbackService.updateFeedbackStats(request.userId, feedback)
            ResponseEntity.ok(ApiResponse.success("피드백 통계 업데이트 완료"))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "피드백 통계 업데이트 실패"))
        }
    }
    
    @GetMapping("/weak-areas/{userId}")
    fun getWeakAreas(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<String>>> {
        return try {
            val weakAreas = feedbackService.getWeakAreas(userId)
            ResponseEntity.ok(ApiResponse.success(weakAreas))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "약점 영역 조회 실패"))
        }
    }
    
    @GetMapping("/suggestions/{userId}")
    fun getImprovementSuggestions(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<String>>> {
        return try {
            val suggestions = feedbackService.getImprovementSuggestions(userId)
            ResponseEntity.ok(ApiResponse.success(suggestions))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "개선 제안 조회 실패"))
        }
    }
    
    @PostMapping("/action/track")
    fun trackFeedbackAction(
        @Valid @RequestBody request: TrackFeedbackActionRequest
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            feedbackService.trackFeedbackAction(
                request.feedbackId,
                request.userId,
                request.action
            )
            ResponseEntity.ok(ApiResponse.success("피드백 액션 추적 완료"))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "피드백 액션 추적 실패"))
        }
    }
}
