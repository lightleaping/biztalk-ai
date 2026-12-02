package com.lightleaping.bizenglish.api.azure

import com.lightleaping.bizenglish.application.azure.AzureSpeechService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class TtsRequest(
    val text: String,
    val voice: String? = null,
    val rate: Float? = null,
    val pitch: Float? = null
)

@RestController
@RequestMapping("/api/azure/tts")
class AzureTtsController(
    private val azureSpeechService: AzureSpeechService
) {

    private val logger = LoggerFactory.getLogger(AzureTtsController::class.java)

    @PostMapping(produces = ["audio/mpeg"])
    fun synthesize(@RequestBody req: TtsRequest): ResponseEntity<ByteArray> {
        return try {
            val audio = azureSpeechService.textToSpeech(
                text = req.text,
                voice = req.voice ?: "ko-KR-SunHiNeural",
                rate = req.rate ?: 1.0f,
                pitch = req.pitch ?: 1.0f
            )

            if (audio == null) {
                ResponseEntity.status(502).body(ByteArray(0))
            } else {
                ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=tts.mp3")
                    .contentType(MediaType.valueOf("audio/mpeg"))
                    .body(audio)
            }
        } catch (e: Exception) {
            logger.error("Azure TTS 실패: ${e.message}", e)
            ResponseEntity.status(502).body(ByteArray(0))
        }
    }
}


