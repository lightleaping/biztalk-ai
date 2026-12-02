package com.lightleaping.bizenglish.api.speech

import com.lightleaping.bizenglish.application.speech.LegacyAzureSpeechService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.Duration
import java.time.Instant

@RestController
@RequestMapping("/api/speechtts")
class SpeechTtsController @Autowired constructor(
    private val azureSpeechService: LegacyAzureSpeechService
) {

    private val logger = LoggerFactory.getLogger(SpeechTtsController::class.java)

    @PostMapping("/stt")
    fun speechToText(@RequestBody request: SpeechToTextRequest): ResponseEntity<SpeechToTextResponse> {
        val startTime = Instant.now()
        logger.info("Speech-to-Text request received for language: ${request.language}")
        
        return try {
            if (request.audio.isBlank()) {
                return ResponseEntity.badRequest().body(
                    SpeechToTextResponse("", 0.0f, request.language)
                )
            }

            val response = azureSpeechService.convertSpeechToText(request)
            
            val duration = Duration.between(startTime, Instant.now())
            logger.info("STT completed successfully in ${duration.toMillis()}ms")
            
            ResponseEntity.ok(response)
        } catch (e: Exception) {
            val duration = Duration.between(startTime, Instant.now())
            logger.error("STT failed after ${duration.toMillis()}ms: ${e.message}", e)
            ResponseEntity.status(500).body(
                SpeechToTextResponse("", 0.0f, request.language)
            )
        }
    }

    @PostMapping("/tts")
    fun textToSpeech(@RequestBody request: TextToSpeechRequest): ResponseEntity<TextToSpeechResponse> {
        val startTime = Instant.now()
        logger.info("Text-to-Speech request received (length={})", request.text.length)
        
        return try {
            if (request.text.isBlank()) {
                return ResponseEntity.badRequest().body(
                    TextToSpeechResponse("", "mp3", 0.0f)
                )
            }

            val response = azureSpeechService.convertTextToSpeech(request)
            
            val duration = Duration.between(startTime, Instant.now())
            logger.info("TTS completed successfully in ${duration.toMillis()}ms")
            
            ResponseEntity.ok(response)
        } catch (e: Exception) {
            val duration = Duration.between(startTime, Instant.now())
            logger.error("TTS failed after ${duration.toMillis()}ms: ${e.message}", e)
            ResponseEntity.status(500).body(
                TextToSpeechResponse("", "mp3", 0.0f)
            )
        }
    }

    @GetMapping("/voices")
    fun getAvailableVoices(
        @RequestParam(defaultValue = "en-US") language: String,
        @RequestParam(defaultValue = "azure") provider: String
    ): ResponseEntity<List<VoiceInfo>> {
        logger.info("Get available voices request for language: $language, provider: $provider")
        
        return try {
            val voices = azureSpeechService.getAvailableVoices(language)
            ResponseEntity.ok(voices)
        } catch (e: Exception) {
            logger.error("Failed to get available voices: ${e.message}", e)
            ResponseEntity.status(500).body(emptyList())
        }
    }
}

data class SpeechToTextRequest(
    val audio: String, // Base64 encoded audio
    val language: String = "en-US",
    val sampleRate: Int = 16000,
    val encoding: String = "LINEAR16",
    val provider: String = "azure"
)

data class SpeechToTextResponse(
    val text: String,
    val confidence: Float,
    val language: String
)

data class TextToSpeechRequest(
    val text: String,
    val language: String = "en-US",
    val voice: String = "en-US-AriaNeural",
    val speed: Float = 1.0f,
    val pitch: Float = 0.0f,
    val provider: String = "azure"
)

data class TextToSpeechResponse(
    val audio: String, // Base64 encoded audio
    val format: String = "mp3",
    val duration: Float
)

data class VoiceInfo(
    val name: String,
    val language: String,
    val gender: String,
    val sampleRate: Int
)
