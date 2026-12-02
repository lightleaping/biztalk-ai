package com.lightleaping.bizenglish.application.speech

import com.lightleaping.bizenglish.api.speech.*
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpEntity
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import com.fasterxml.jackson.databind.ObjectMapper
import java.util.*
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@Service
class LegacyAzureSpeechService {

    private val logger = LoggerFactory.getLogger(LegacyAzureSpeechService::class.java)

    @Value("\${azure.speech.subscription-key:}")
    private lateinit var subscriptionKey: String

    @Value("\${azure.speech.region:eastus}")
    private lateinit var region: String

    @Value("\${azure.speech.endpoint:https://eastus.api.cognitive.microsoft.com/}")
    private lateinit var endpoint: String

    private val restTemplate = RestTemplate()
    private val objectMapper = ObjectMapper()
    private val httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(30))
        .build()

    // Azure 음성 옵션들 (실제 구현에서는 Azure API에서 동적으로 가져와야 함)
    private val voiceOptions = mapOf(
        "en-US" to listOf(
            "en-US-AriaNeural", "en-US-DavisNeural", "en-US-GuyNeural",
            "en-US-JaneNeural", "en-US-JasonNeural", "en-US-JennyNeural",
            "en-US-NancyNeural", "en-US-SaraNeural", "en-US-TonyNeural"
        ),
        "ko-KR" to listOf(
            "ko-KR-SunHiNeural", "ko-KR-InJoonNeural"
        ),
        "ja-JP" to listOf(
            "ja-JP-NanamiNeural", "ja-JP-KeitaNeural"
        )
    )

    /**
     * Speech-to-Text 변환 (실제 Azure SDK 사용)
     */
    fun convertSpeechToText(request: SpeechToTextRequest): SpeechToTextResponse {
        logger.info("Converting speech to text for language: ${request.language}")
        
        if (!isApiKeyValid()) {
            throw IllegalStateException("Azure Speech 구독 키가 설정되지 않았습니다.")
        }
        
        logger.info("🤖 실제 Azure STT API 호출 시작")
        // 실제 Azure Speech API 사용
        val audioData = Base64.getDecoder().decode(request.audio)
        val sttResponse = callAzureSTT(audioData, request.language)
        
        logger.info("✅ Azure STT API 응답 받음: ${sttResponse["text"]}")
        return SpeechToTextResponse(
            text = sttResponse["text"] as String,
            confidence = sttResponse["confidence"] as Float,
            language = request.language
        )
    }
    
    private fun parseConfidenceFromJson(json: String): Float {
        
        return try {
            val confidenceMatch = Regex("\"Confidence\":\\s*([0-9.]+)").find(json)
            confidenceMatch?.groupValues?.get(1)?.toFloat() ?: 0.95f
        } catch (e: Exception) {
            0.95f
        }
    }

    /**
     * Text-to-Speech 변환 (실제 Azure SDK 사용)
     */
    fun convertTextToSpeech(request: TextToSpeechRequest): TextToSpeechResponse {
        logger.info("Converting text to speech (length={})", request.text.length)
        
        if (!isApiKeyValid()) {
            throw IllegalStateException("Azure Speech 구독 키가 설정되지 않았습니다.")
        }
        
        logger.info("🤖 실제 Azure TTS API 호출 시작")
        // 실제 Azure Speech API 사용
        val ttsResponse = callAzureTTS(request.text, request.language, request.voice, request.speed.toString(), request.pitch.toString())
        
        logger.info("✅ Azure TTS API 응답 받음: duration=${ttsResponse["duration"]}")
        return TextToSpeechResponse(
            audio = ttsResponse["audio"] as String,
            format = ttsResponse["format"] as String,
            duration = ttsResponse["duration"] as Float
        )
    }
    
    private fun calculateDuration(audioData: ByteArray): Float {
        // 간단한 계산: 16kHz, 16bit mono 기준
        val sampleRate = 16000
        val bitsPerSample = 16
        val channels = 1
        
        val bytesPerSecond = (sampleRate * bitsPerSample * channels) / 8
        return audioData.size.toFloat() / bytesPerSecond
    }
    
    private fun isApiKeyValid(): Boolean {
        return subscriptionKey.isNotBlank() && subscriptionKey.length > 10
    }
    
    fun getAvailableVoices(language: String): List<VoiceInfo> {
        val voices = voiceOptions[language] ?: emptyList()
        return voices.map { voiceName ->
            VoiceInfo(
                name = voiceName,
                language = language,
                gender = if (voiceName.contains("Neural")) "Neural" else "Standard",
                sampleRate = 24000
            )
        }
    }

    /**
     * Azure Speech-to-Text API 호출
     */
    private fun callAzureSTT(audioData: ByteArray, language: String): Map<String, Any> {
        return try {
            val url = "https://$region.stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1"
            
            logger.info("🤖 Azure STT 요청: language=$language, audioSize=${audioData.size} bytes")
            
            val request = HttpRequest.newBuilder()
                .uri(URI.create("$url?language=$language&format=detailed"))
                .header("Ocp-Apim-Subscription-Key", subscriptionKey)
                .header("Content-Type", "audio/wav")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofByteArray(audioData))
                .build()
            
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
            
            if (response.statusCode() == 200) {
                val responseBody = objectMapper.readTree(response.body() as String)
                val text = responseBody.get("DisplayText")?.asText() ?: ""
                val confidence = responseBody.get("Confidence")?.asDouble()?.toFloat() ?: 0.95f
                
                logger.info("✅ Azure STT 성공: text='$text', confidence=$confidence")
                mapOf(
                    "text" to text,
                    "confidence" to confidence
                )
            } else {
                logger.error("❌ Azure STT API 실패: ${response.statusCode()}")
                logger.error("응답 본문: ${response.body()}")
                throw RuntimeException("Azure STT API failed with status: ${response.statusCode()}")
            }
        } catch (e: Exception) {
            logger.error("❌ Azure STT API 에러: ${e.message}", e)
            throw e
        }
    }

    /**
     * Azure Text-to-Speech API 호출
     */
    private fun callAzureTTS(text: String, language: String, voice: String, speed: String, pitch: String): Map<String, Any> {
        return try {
            val url = "https://$region.tts.speech.microsoft.com/cognitiveservices/v1"
            
            logger.info("🤖 Azure TTS 요청: text='${text.take(50)}...', voice=$voice")
            
            val ssml = """
                <speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="$language">
                    <voice name="$voice">
                        <prosody rate="${speed}x" pitch="${pitch}%">
                            $text
                        </prosody>
                    </voice>
                </speak>
            """.trimIndent()
            
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Ocp-Apim-Subscription-Key", subscriptionKey)
                .header("Content-Type", "application/ssml+xml")
                .header("X-Microsoft-OutputFormat", "riff-24khz-16bit-mono-pcm")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(ssml))
                .build()
            
            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
            
            if (response.statusCode() == 200) {
                val audioData = response.body()
                val base64Audio = Base64.getEncoder().encodeToString(audioData)
                val duration = calculateDuration(audioData)
                
                logger.info("✅ Azure TTS 성공: audioSize=${audioData.size} bytes, duration=${duration}s")
                mapOf(
                    "audio" to base64Audio,
                    "format" to "wav",
                    "duration" to duration
                )
            } else {
                logger.error("❌ Azure TTS API 실패: ${response.statusCode()}")
                throw RuntimeException("Azure TTS API failed with status: ${response.statusCode()}")
            }
        } catch (e: Exception) {
            logger.error("❌ Azure TTS API 에러: ${e.message}", e)
            throw e
        }
    }
}
