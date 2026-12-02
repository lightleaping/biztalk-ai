package com.lightleaping.bizenglish.application.ai

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/** 실제 OpenAI 응답만 반환한다. API 실패를 정적 점수로 위장하지 않는다. */
@Service
class OpenAIFeedbackService(
    private val openAiService: OpenAIService,
    private val objectMapper: ObjectMapper
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun generateFeedback(userInput: String, context: String?): String {
        require(userInput.isNotBlank()) { "평가할 영어 문장을 입력해 주세요." }
        return openAiService.generateChatCompletion(
            listOf(
                mapOf("role" to "system", "content" to """
                    당신은 비즈니스 영어 코치입니다. 상황에 맞춰 문법, 정중함, 명확성, 업무 적합성을 평가하세요.
                    설명은 한국어로, 교정 문장과 추천 표현은 영어로 작성하세요. 존재하지 않는 오류를 만들지 마세요.
                    업무 상황: ${context?.takeIf { it.isNotBlank() } ?: "일반 비즈니스 대화"}
                """.trimIndent()),
                mapOf("role" to "user", "content" to userInput)
            )
        ).trim().also { require(it.isNotEmpty()) { "OpenAI가 빈 피드백을 반환했습니다." } }
    }

    fun generateDetailedFeedback(userInput: String, context: String?): Map<String, Any> {
        require(userInput.isNotBlank()) { "평가할 영어 문장을 입력해 주세요." }
        val response = openAiService.generateChatCompletion(
            listOf(
                mapOf("role" to "system", "content" to """
                    당신은 비즈니스 영어 평가자입니다. 아래 JSON 객체 하나만 반환하세요. 마크다운은 쓰지 마세요.
                    설명 문구는 한국어, correctedText와 영어 예문은 영어로 작성하세요.
                    모든 점수는 0~100 정수이며 실제 입력에 근거해야 합니다.
                    {
                      "correctedText":"string",
                      "grammarScore":0,
                      "politenessScore":0,
                      "clarityScore":0,
                      "businessAppropriatenessScore":0,
                      "overallScore":0,
                      "detailedAnalysis":{"grammar":"string","politeness":"string","clarity":"string","businessAppropriateness":"string"},
                      "suggestions":["string"],
                      "keyPhrasesUsed":["string"],
                      "keyPhrasesMissed":["string"]
                    }
                    업무 상황: ${context?.takeIf { it.isNotBlank() } ?: "일반 비즈니스 대화"}
                """.trimIndent()),
                mapOf("role" to "user", "content" to userInput)
            )
        )
        return try {
            val json = response.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val parsed: Map<String, Any> = objectMapper.readValue(json, object : TypeReference<Map<String, Any>>() {})
            validateDetailedFeedback(parsed)
            parsed
        } catch (error: Exception) {
            logger.warn("OpenAI 상세 피드백 JSON 검증 실패: {}", error.message)
            throw IllegalStateException("AI 피드백 형식을 확인하지 못했습니다. 다시 시도해 주세요.", error)
        }
    }

    private fun validateDetailedFeedback(value: Map<String, Any>) {
        require((value["correctedText"] as? String)?.isNotBlank() == true) { "correctedText 누락" }
        listOf("grammarScore", "politenessScore", "clarityScore", "businessAppropriatenessScore", "overallScore").forEach { key ->
            val score = (value[key] as? Number)?.toInt() ?: error("$key 누락")
            require(score in 0..100) { "$key 범위 오류" }
        }
        require(value["detailedAnalysis"] is Map<*, *>) { "detailedAnalysis 누락" }
        require(value["suggestions"] is List<*>) { "suggestions 누락" }
        require(value["keyPhrasesUsed"] is List<*>) { "keyPhrasesUsed 누락" }
        require(value["keyPhrasesMissed"] is List<*>) { "keyPhrasesMissed 누락" }
    }
}
