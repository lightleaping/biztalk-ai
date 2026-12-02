package com.lightleaping.bizenglish.application.ai

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import java.util.concurrent.TimeUnit

@Service
class OpenAIService(
    @Value("\${openai.api.key}") private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}") private val model: String,
    @Value("\${openai.max-tokens:1000}") private val maxTokens: Int,
    @Value("\${openai.temperature:0.7}") private val temperature: Double
) {
    
    private val logger = LoggerFactory.getLogger(OpenAIService::class.java)
    
    private val webClient = WebClient.builder()
        .baseUrl("https://api.openai.com/v1")
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer $apiKey")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .build()

    fun generateText(prompt: String): String {
        return try {
            logger.info("OpenAI API 호출 시작 - 모델: $model")
            
            val requestBody = mapOf(
                "model" to model,
                "input" to listOf(
                    mapOf("role" to "user", "content" to prompt)
                ),
                "temperature" to temperature,
                "max_output_tokens" to maxTokens
            )

            val response = webClient.post()
                .uri("/responses")
                .bodyValue(requestBody)
                .retrieve()
                .onStatus({ it.isError }, { response ->
                    response.bodyToMono(String::class.java)
                        .defaultIfEmpty("")
                        .flatMap { body: String ->
                            Mono.error(RuntimeException("OpenAI API 오류 ${response.statusCode()}: $body"))
                        }
                })
                .bodyToMono(String::class.java)
                .timeout(java.time.Duration.ofSeconds(30))
                .block()

            // JSON 응답에서 output_text 추출
            val jsonResponse = com.fasterxml.jackson.databind.ObjectMapper().readTree(response as String)
            val outputText = jsonResponse.get("output_text")?.asText()
                ?: jsonResponse.get("output")?.get(0)?.get("content")?.get(0)?.get("text")?.asText()
                ?: "AI 응답 생성에 실패했습니다."

            logger.info("OpenAI API 호출 성공")
            outputText
        } catch (e: Exception) {
            logger.error("OpenAI API 호출 실패: ${e.message}", e)
            "AI 서비스에 일시적인 문제가 있습니다. 잠시 후 다시 시도해주세요."
        }
    }

    fun generateChatCompletion(messages: List<Map<String, String>>): String {
        return try {
            logger.info("OpenAI Chat Completion 호출 시작 - 모델: $model")
            
            val requestBody = mapOf(
                "model" to model,
                "input" to messages,
                "temperature" to temperature,
                "max_output_tokens" to maxTokens
            )

            val response = webClient.post()
                .uri("/responses")
                .bodyValue(requestBody)
                .retrieve()
                .onStatus({ it.isError }, { response ->
                    response.bodyToMono(String::class.java)
                        .defaultIfEmpty("")
                        .flatMap { body: String ->
                            Mono.error(RuntimeException("OpenAI API 오류 ${response.statusCode()}: $body"))
                        }
                })
                .bodyToMono(String::class.java)
                .timeout(java.time.Duration.ofSeconds(30))
                .block()

            // JSON 응답에서 output_text 추출
            val jsonResponse = com.fasterxml.jackson.databind.ObjectMapper().readTree(response as String)
            val outputText = jsonResponse.get("output_text")?.asText()
                ?: jsonResponse.get("output")?.get(0)?.get("content")?.get(0)?.get("text")?.asText()
                ?: "AI 응답 생성에 실패했습니다."

            logger.info("OpenAI Chat Completion 호출 성공")
            outputText
        } catch (e: Exception) {
            logger.error("OpenAI Chat Completion 호출 실패: ${e.message}", e)
            "AI 서비스에 일시적인 문제가 있습니다. 잠시 후 다시 시도해주세요."
        }
    }
}
