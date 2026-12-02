package com.lightleaping.bizenglish.api.ai

import com.lightleaping.bizenglish.application.ai.AiService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/ai")
class AiController(
    private val aiService: AiService
) {

    @PostMapping("/feedback")
    fun getAiFeedback(@RequestBody request: AiFeedbackRequest): ResponseEntity<Any> {
        return try {
            println("AI feedback request received")
            val feedback = aiService.generateFeedback(
                userResponse = request.userResponse,
                context = request.context,
                scenarioType = request.scenarioType,
                difficulty = request.difficulty
            )
            println("AI feedback generated successfully")
            ResponseEntity.ok(feedback)
        } catch (e: Exception) {
            println("AI feedback generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/generate-scenario")
    fun generateScenario(@RequestBody request: GenerateScenarioRequest): ResponseEntity<Any> {
        return try {
            println("AI scenario generation request received")
            val scenario = aiService.generateScenario(
                topic = request.topic,
                difficulty = request.difficulty,
                scenarioType = request.scenarioType,
                userLevel = request.userLevel
            )
            println("AI scenario generated successfully")
            ResponseEntity.ok(scenario)
        } catch (e: Exception) {
            println("AI scenario generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/analyze-speech")
    fun analyzeSpeech(@RequestBody request: SpeechAnalysisRequest): ResponseEntity<Any> {
        return try {
            println("AI speech analysis request received")
            val analysis = aiService.analyzeSpeech(
                text = request.text,
                audioQuality = request.audioQuality,
                language = request.language
            )
            println("AI speech analysis completed successfully")
            ResponseEntity.ok(analysis)
        } catch (e: Exception) {
            println("AI speech analysis error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/suggest-improvements")
    fun suggestImprovements(@RequestBody request: ImprovementRequest): ResponseEntity<Any> {
        return try {
            println("AI improvement suggestion request received")
            val suggestions = aiService.suggestImprovements(
                userResponse = request.userResponse,
                context = request.context,
                focusAreas = request.focusAreas
            )
            println("AI improvement suggestions generated successfully")
            ResponseEntity.ok(suggestions)
        } catch (e: Exception) {
            println("AI improvement suggestion error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/health")
    fun checkAiHealth(): ResponseEntity<Any> {
        return try {
            val health = aiService.checkHealth()
            val apiKey = System.getenv("OPENAI_API_KEY") ?: ""
            val enriched = health.toMutableMap().apply {
                put("keyPrefix", if (apiKey.length >= 7) apiKey.take(7) else "none")
                put("keyConfigured", apiKey.isNotBlank())
            }
            ResponseEntity.ok(enriched)
        } catch (e: Exception) {
            println("AI health check error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message, "status" to "unhealthy"))
        }
    }

    @PostMapping("/conversation")
    fun handleConversation(@RequestBody request: ConversationRequest): ResponseEntity<Any> {
        return try {
            println("🗣️ 대화 요청 수신")
            
            // ConversationMessage를 Map으로 변환
            val historyMaps = request.conversationHistory.map { msg ->
                mapOf("role" to msg.role, "content" to msg.content)
            }
            
            val reply = aiService.generateConversationReply(
                systemPrompt = request.systemPrompt,
                conversationHistory = historyMaps,
                userMessage = request.userMessage,
                maxTokens = request.maxTokens ?: 150
            )
            
            println("✅ 대화 응답 생성: ${reply.take(50)}...")
            ResponseEntity.ok(mapOf(
                "success" to true,
                "reply" to reply,
                "timestamp" to LocalDateTime.now().toString()
            ))
        } catch (e: Exception) {
            println("❌ 대화 생성 오류: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf(
                "success" to false,
                "error" to (e.message ?: "대화 생성 실패")
            ))
        }
    }
}

data class AiFeedbackRequest(
    val userResponse: String,
    val context: String,
    val scenarioType: String = "general",
    val difficulty: String = "intermediate"
)

data class GenerateScenarioRequest(
    val topic: String,
    val difficulty: String = "intermediate",
    val scenarioType: String = "meeting",
    val userLevel: String = "intermediate"
)

data class SpeechAnalysisRequest(
    val text: String,
    val audioQuality: String = "good",
    val language: String = "en-US"
)

data class ImprovementRequest(
    val userResponse: String,
    val context: String,
    val focusAreas: List<String> = emptyList()
)

data class ConversationMessage(
    val role: String,
    val content: String
)

data class ConversationRequest(
    val systemPrompt: String,
    val conversationHistory: List<ConversationMessage>,
    val userMessage: String,
    val maxTokens: Int? = 150
)
