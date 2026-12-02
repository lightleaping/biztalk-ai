package com.lightleaping.bizenglish.api.speech

import com.lightleaping.bizenglish.application.azure.AzureSpeechService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.util.Base64

@RestController
@RequestMapping("/api/speech")
class SpeechController(private val azureSpeechService: AzureSpeechService) {
    @PostMapping("/transcribe")
    fun transcribeAudio(@RequestParam("audio") audioFile: MultipartFile, @RequestParam(defaultValue = "en-US") language: String): ResponseEntity<Any> {
        if (audioFile.isEmpty) return ResponseEntity.badRequest().body(mapOf("error" to "음성 파일이 없습니다."))
        val text = azureSpeechService.speechToText(audioFile.bytes, language)
            ?: return unavailable("음성을 인식하지 못했습니다. Azure Speech 설정과 오디오 형식을 확인해 주세요.")
        return ResponseEntity.ok(mapOf("transcription" to text, "language" to language))
    }

    @PostMapping("/synthesize")
    fun synthesizeSpeech(@RequestBody request: SynthesizeRequest): ResponseEntity<Any> {
        if (request.text.isBlank()) return ResponseEntity.badRequest().body(mapOf("error" to "읽을 문장을 입력해 주세요."))
        val audio = azureSpeechService.textToSpeech(request.text, request.voice ?: "en-US-JennyNeural")
            ?: return unavailable("음성을 생성하지 못했습니다. Azure Speech 설정을 확인해 주세요.")
        return ResponseEntity.ok(mapOf("audioData" to Base64.getEncoder().encodeToString(audio), "format" to "wav"))
    }

    @PostMapping("/pronunciation")
    fun checkPronunciation(@RequestParam("audio") audioFile: MultipartFile, @RequestParam("text") expectedText: String, @RequestParam(defaultValue = "en-US") language: String): ResponseEntity<Any> {
        if (audioFile.isEmpty || expectedText.isBlank()) return ResponseEntity.badRequest().body(mapOf("error" to "음성과 기준 문장이 모두 필요합니다."))
        val recognized = azureSpeechService.speechToText(audioFile.bytes, language)
            ?: return unavailable("발음을 인식하지 못했습니다.")
        val expectedWords = words(expectedText)
        val recognizedWords = words(recognized)
        val matched = expectedWords.count { it in recognizedWords }
        val score = if (expectedWords.isEmpty()) 0 else (matched * 100 / expectedWords.size).coerceIn(0, 100)
        return ResponseEntity.ok(mapOf("score" to score, "expectedText" to expectedText, "recognizedText" to recognized, "matchedWords" to matched, "totalWords" to expectedWords.size, "method" to "speech-recognition-word-match"))
    }

    @GetMapping("/voices")
    fun getVoices(): ResponseEntity<Any> = ResponseEntity.ok(azureSpeechService.getAvailableVoices())

    private fun unavailable(message: String): ResponseEntity<Any> = ResponseEntity.status(503).body(mapOf("error" to message))
    private fun words(text: String): Set<String> = text.lowercase().replace(Regex("[^a-z0-9']+"), " ").trim().split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
}

data class SynthesizeRequest(val text: String, val voice: String? = null)
