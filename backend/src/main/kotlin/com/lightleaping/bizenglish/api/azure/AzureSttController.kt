package com.lightleaping.bizenglish.api.azure

import com.lightleaping.bizenglish.application.azure.AzureSpeechService
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/azure/stt")
class AzureSttController(
    private val azureSpeechService: AzureSpeechService
) {

    private val logger = LoggerFactory.getLogger(AzureSttController::class.java)

    @PostMapping(
        consumes = [MediaType.APPLICATION_OCTET_STREAM_VALUE, "audio/wav", "audio/webm"],
        produces = [MediaType.APPLICATION_JSON_VALUE]
    )
    fun recognize(@RequestBody audio: ByteArray): ResponseEntity<Map<String, Any?>> {
        return try {
            val text = azureSpeechService.speechToText(audio)
            ResponseEntity.ok(
                mapOf(
                    "text" to (text ?: ""),
                    "confidence" to null
                )
            )
        } catch (e: Exception) {
            logger.error("Azure STT 실패: ${e.message}", e)
            ResponseEntity.status(502).body(mapOf("error" to "Azure STT failed"))
        }
    }
}


