package com.lightleaping.bizenglish.api.ai

import com.lightleaping.bizenglish.application.ai.EnhancedOpenAIService
import com.lightleaping.bizenglish.application.azure.AzureSpeechService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.util.*

@RestController
@RequestMapping("/api/ai")
class EnhancedAiController(
    private val enhancedOpenAIService: EnhancedOpenAIService,
    private val azureSpeechService: AzureSpeechService
) {
    
    /**
     * 시나리오 생성
     */
    @PostMapping("/scenario/generate")
    fun generateScenario(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        return try {
            val topic = request["topic"] as? String ?: "일반"
            val difficulty = request["difficulty"] as? String ?: "중급"
            val scenarioType = request["scenarioType"] as? String ?: "회의"
            val userLevel = request["userLevel"] as? String ?: "중급"
            val userProfile = request["userProfile"] as? Map<String, Any>
            
            val scenario = enhancedOpenAIService.generateBusinessScenario(
                topic, difficulty, scenarioType, userLevel, userProfile
            )
            
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "scenario" to scenario
            ))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }
    
    /**
     * 사용자 응답 평가
     */
    @PostMapping("/evaluate")
    fun evaluateResponse(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        return try {
            val userResponse = request["userResponse"] as? String ?: ""
            val context = request["context"] as? String ?: ""
            val scenarioType = request["scenarioType"] as? String ?: "일반"
            val difficulty = request["difficulty"] as? String ?: "중급"
            val expectedResponse = request["expectedResponse"] as? String
            val userProfile = request["userProfile"] as? Map<String, Any>
            
            val evaluation = enhancedOpenAIService.evaluateUserResponse(
                userResponse, context, scenarioType, difficulty, expectedResponse, userProfile
            )
            
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "evaluation" to evaluation
            ))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }

    @PostMapping("/review-chat")
    fun reviewChat(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        return try {
            @Suppress("UNCHECKED_CAST")
            val history = request["history"] as? List<Map<String, Any>> ?: emptyList()
            val result = enhancedOpenAIService.generateReviewChat(
                original = request["original"] as? String ?: "",
                correction = request["correction"] as? String ?: "",
                practiceType = request["practiceType"] as? String ?: "grammar",
                userResponse = request["userResponse"] as? String ?: "",
                history = history
            )
            ResponseEntity.ok(mapOf("success" to true, "data" to result))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf("success" to false, "error" to (e.message ?: "AI 복습 대화를 생성하지 못했습니다.")))
        }
    }
    
    /**
     * 텍스트를 음성으로 변환
     */
    @PostMapping("/tts")
    fun textToSpeech(@RequestBody request: Map<String, Any>): ResponseEntity<Map<String, Any>> {
        return try {
            val text = request["text"] as? String ?: ""
            val voice = request["voice"] as? String ?: "ko-KR-SunHiNeural"
            val rate = (request["rate"] as? Number)?.toFloat() ?: 1.0f
            val pitch = (request["pitch"] as? Number)?.toFloat() ?: 1.0f
            
            val audioData = azureSpeechService.textToSpeech(text, voice, rate, pitch)
            
            if (audioData != null) {
                val base64Audio = Base64.getEncoder().encodeToString(audioData)
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "audioData" to base64Audio,
                "format" to "wav"
            ))
            } else {
                ResponseEntity.internalServerError().body(mapOf<String, Any>(
                    "success" to false,
                    "error" to "TTS 변환 실패"
                ))
            }
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }
    
    /**
     * 음성을 텍스트로 변환
     */
    @PostMapping("/stt")
    fun speechToText(
        @RequestParam("audio") audioFile: MultipartFile,
        @RequestParam(value = "language", defaultValue = "ko-KR") language: String
    ): ResponseEntity<Map<String, Any>> {
        return try {
            val audioData = audioFile.bytes
            val text = azureSpeechService.speechToText(audioData, language)
            
            if (text != null) {
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "text" to text,
                "confidence" to 0.9
            ))
            } else {
                ResponseEntity.internalServerError().body(mapOf<String, Any>(
                    "success" to false,
                    "error" to "STT 변환 실패"
                ))
            }
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }
    
    /**
     * 사용 가능한 음성 목록 조회
     */
    @GetMapping("/voices")
    fun getAvailableVoices(): ResponseEntity<Map<String, Any>> {
        return try {
            val voices = azureSpeechService.getAvailableVoices()
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "voices" to voices
            ))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }
    
    /**
     * 스트리밍 시나리오 생성
     */
    @PostMapping("/scenario/generate-stream")
    fun generateScenarioStream(@RequestBody request: Map<String, Any>): ResponseEntity<String> {
        return try {
            val topic = request["topic"] as? String ?: "일반"
            val difficulty = request["difficulty"] as? String ?: "중급"
            val scenarioType = request["scenarioType"] as? String ?: "회의"
            val userLevel = request["userLevel"] as? String ?: "중급"
            val userProfile = request["userProfile"] as? Map<String, Any>
            
            // 높은 temperature로 매번 다른 시나리오 생성
            val scenario = enhancedOpenAIService.generateBusinessScenarioStream(
                topic, difficulty, scenarioType, userLevel, userProfile
            )
            
            // SSE 형식으로 응답
            val sseResponse = "data: ${scenario}\n\n"
            ResponseEntity.ok()
                .header("Content-Type", "text/event-stream")
                .header("Cache-Control", "no-cache")
                .header("Connection", "keep-alive")
                .body(sseResponse)
        } catch (e: Exception) {
            val errorResponse = "data: {\"error\": \"${e.message ?: "알 수 없는 오류"}\"}\n\n"
            ResponseEntity.internalServerError()
                .header("Content-Type", "text/event-stream")
                .body(errorResponse)
        }
    }

    /**
     * Whisper API를 통한 음성 인식
     */
    @PostMapping("/whisper/transcribe")
    fun transcribeAudio(@RequestParam("audio") audioFile: MultipartFile): ResponseEntity<Map<String, Any>> {
        return try {
            val audioData = audioFile.bytes
            val text = azureSpeechService.speechToText(audioData, "en-US")
            
            if (text != null) {
                ResponseEntity.ok(mapOf<String, Any>(
                    "success" to true,
                    "text" to text,
                    "confidence" to 0.9
                ))
            } else {
                ResponseEntity.internalServerError().body(mapOf<String, Any>(
                    "success" to false,
                    "error" to "음성 인식 실패"
                ))
            }
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }

    /**
     * 서비스 상태 확인
     */
    @GetMapping("/status")
    fun getServiceStatus(): ResponseEntity<Map<String, Any>> {
        return try {
            val openAIStatus = mapOf<String, Any>(
                "configured" to enhancedOpenAIService.isConfigured(),
                "model" to "gpt-4o-mini"
            )
            val azureStatus = azureSpeechService.checkServiceStatus()
            
            ResponseEntity.ok(mapOf<String, Any>(
                "success" to true,
                "openai" to openAIStatus,
                "azure" to azureStatus
            ))
        } catch (e: Exception) {
            ResponseEntity.internalServerError().body(mapOf<String, Any>(
                "success" to false,
                "error" to (e.message ?: "알 수 없는 오류")
            ))
        }
    }
}
