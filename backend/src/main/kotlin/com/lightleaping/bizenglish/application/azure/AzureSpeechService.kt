package com.lightleaping.bizenglish.application.azure

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import java.util.*

@Service
class AzureSpeechService(
    @Value("\${azure.speech.subscription-key:}") private val subscriptionKey: String,
    @Value("\${azure.speech.region:koreacentral}") private val region: String
) {
    
    private val logger = LoggerFactory.getLogger(AzureSpeechService::class.java)
    private val restTemplate = RestTemplate()

    fun isConfigured(): Boolean = subscriptionKey.isNotBlank()
    
    /**
     * 텍스트를 음성으로 변환 (TTS) - Azure REST API 사용
     */
    fun textToSpeech(
        text: String,
        voice: String = "ko-KR-SunHiNeural",
        rate: Float = 1.0f,
        pitch: Float = 1.0f
    ): ByteArray? {
        if (subscriptionKey.isEmpty()) {
            logger.warn("Azure Speech 서비스 키가 설정되지 않음")
            return null
        }
        require(text.isNotBlank() && text.length <= 5000) { "TTS 문장은 1~5000자여야 합니다." }
        require(voice.matches(Regex("^[a-z]{2}-[A-Z]{2}-[A-Za-z]+Neural$"))) { "지원하지 않는 음성 이름입니다." }
        
        return try {
            val ssml = buildSSML(text, voice, rate, pitch)
            
            val headers = HttpHeaders()
            headers.set("Ocp-Apim-Subscription-Key", subscriptionKey)
            headers.set("Content-Type", "application/ssml+xml")
            headers.set("X-Microsoft-OutputFormat", "riff-24khz-16bit-mono-pcm")
            
            val entity = HttpEntity(ssml, headers)
            
            val response = restTemplate.exchange(
                "https://${region}.tts.speech.microsoft.com/cognitiveservices/v1",
                HttpMethod.POST,
                entity,
                ByteArray::class.java
            )
            
            if (response.statusCode.is2xxSuccessful) {
                response.body
            } else {
                logger.error("TTS API 오류: ${response.statusCode}")
                null
            }
        } catch (e: Exception) {
            logger.error("TTS 오류: ${e.message}", e)
            null
        }
    }
    
    /**
     * 음성을 텍스트로 변환 (STT) - Azure REST API 사용
     */
    fun speechToText(
        audioData: ByteArray,
        language: String = "ko-KR"
    ): String? {
        if (subscriptionKey.isEmpty()) {
            logger.warn("Azure Speech 서비스 키가 설정되지 않음")
            return null
        }
        
        return try {
            val headers = HttpHeaders()
            headers.set("Ocp-Apim-Subscription-Key", subscriptionKey)
            headers.set("Content-Type", "audio/wav")
            headers.set("Accept", "application/json")
            
            val entity = HttpEntity(audioData, headers)
            
            val response = restTemplate.exchange(
                "https://${region}.stt.speech.microsoft.com/speech/recognition/conversation/cognitiveservices/v1?language=${language}",
                HttpMethod.POST,
                entity,
                Map::class.java
            )
            
            if (response.statusCode.is2xxSuccessful) {
                val responseBody = response.body as? Map<String, Any>
                responseBody?.get("DisplayText") as? String
            } else {
                logger.error("STT API 오류: ${response.statusCode}")
                null
            }
        } catch (e: Exception) {
            logger.error("STT 오류: ${e.message}", e)
            null
        }
    }
    
    /**
     * SSML 생성
     */
    private fun buildSSML(text: String, voice: String, rate: Float, pitch: Float): String {
        val safeText = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
        val safeRate = rate.coerceIn(0.5f, 2.0f)
        val safePitch = pitch.coerceIn(-50f, 50f)
        return """
        <speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="ko-KR">
            <voice name="$voice">
                <prosody rate="${safeRate}x" pitch="${safePitch}%">
                    $safeText
                </prosody>
            </voice>
        </speak>
        """.trimIndent()
    }
    
    /**
     * 사용 가능한 음성 목록 조회
     */
    fun getAvailableVoices(): List<Map<String, String>> {
        return listOf(
            mapOf("name" to "ko-KR-SunHiNeural", "displayName" to "선희 (여성)"),
            mapOf("name" to "ko-KR-InJoonNeural", "displayName" to "인준 (남성)"),
            mapOf("name" to "en-US-JennyNeural", "displayName" to "Jenny (Female)"),
            mapOf("name" to "en-US-GuyNeural", "displayName" to "Guy (Male)"),
            mapOf("name" to "en-US-AriaNeural", "displayName" to "Aria (Female)"),
            mapOf("name" to "en-US-DavisNeural", "displayName" to "Davis (Male)")
        )
    }
    
    /**
     * 서비스 상태 확인
     */
    fun checkServiceStatus(): Map<String, Any> {
        return mapOf(
            "configured" to subscriptionKey.isNotEmpty(),
            "region" to region,
            "availableVoices" to getAvailableVoices().size,
            "timestamp" to System.currentTimeMillis(),
            "implementation" to "REST API"
        )
    }
}
