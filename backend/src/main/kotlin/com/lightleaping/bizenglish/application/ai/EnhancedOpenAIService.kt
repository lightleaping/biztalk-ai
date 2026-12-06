package com.lightleaping.bizenglish.application.ai

import com.fasterxml.jackson.databind.ObjectMapper
import com.theokanning.openai.completion.chat.ChatCompletionRequest
import com.theokanning.openai.completion.chat.ChatMessage
import com.theokanning.openai.completion.chat.ChatMessageRole
import com.theokanning.openai.service.OpenAiService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import java.time.LocalDateTime

@Service
class EnhancedOpenAIService(
    @Value("\${openai.api.key:}") private val apiKey: String,
    @Value("\${openai.model:gpt-4o-mini}") private val model: String,
    @Value("\${openai.max-tokens:2000}") private val maxTokens: Int,
    @Value("\${openai.temperature:0.7}") private val temperature: Double
) {
    
    private val logger = LoggerFactory.getLogger(EnhancedOpenAIService::class.java)
    private val restTemplate = RestTemplate()
    private val objectMapper = ObjectMapper()
    private val openAiService = OpenAiService(apiKey)

    fun isConfigured(): Boolean = apiKey.trim().startsWith("sk-") && apiKey.trim().length > 20
    
    /**
     * 비즈니스 영어 시나리오 생성 (스트리밍용)
     */
    fun generateBusinessScenarioStream(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>? = null
    ): String {
        logger.info("Generating business scenario (Responses API) topic=$topic difficulty=$difficulty")
        val prompt = buildScenarioPrompt(topic, difficulty, scenarioType, userLevel, userProfile)
        val response = callOpenAI(prompt) // unified Responses API call
        return response
    }

    /**
     * 비즈니스 영어 시나리오 생성
     */
    fun generateBusinessScenario(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>? = null
    ): Map<String, Any> {
        val prompt = buildScenarioPrompt(topic, difficulty, scenarioType, userLevel, userProfile)
        
        return try {
            val response = callOpenAI(prompt)
            parseScenarioResponse(response)
        } catch (e: Exception) {
            logger.error("시나리오 생성 실패: ${e.message}", e)
            throw RuntimeException("시나리오 생성에 실패했습니다: ${e.message}")
        }
    }
    
    /**
     * 사용자 응답 평가 및 피드백 생성
     */
    fun evaluateUserResponse(
        userResponse: String,
        context: String,
        scenarioType: String,
        difficulty: String,
        expectedResponse: String? = null,
        userProfile: Map<String, Any>? = null
    ): Map<String, Any> {
        val prompt = buildEvaluationPrompt(userResponse, context, scenarioType, difficulty, expectedResponse, userProfile)
        
        return try {
            val response = callOpenAI(prompt)
            parseEvaluationResponse(response)
        } catch (e: Exception) {
            logger.error("응답 평가 실패: ${e.message}", e)
            throw RuntimeException("응답 평가에 실패했습니다: ${e.message}")
        }
    }

    fun generateReviewChat(
        original: String,
        correction: String,
        practiceType: String,
        userResponse: String,
        history: List<Map<String, Any>>
    ): Map<String, Any> {
        val recentHistory = history.takeLast(8).joinToString("\n") { item ->
            "${item["role"] ?: "unknown"}: ${item["content"] ?: ""}"
        }
        val prompt = """
            당신은 비즈니스 영어 복습 코치입니다.
            학습 유형: $practiceType
            사용자의 이전 표현: $original
            추천 표현: $correction

            목표:
            - 추천 문장을 그대로 암기시키지 말고 같은 문법·어휘 원리를 새로운 업무 상황에서 사용하게 하세요.
            - AI 질문과 예시는 영어로 작성하세요.
            - 피드백과 간단한 설명은 한국어로 작성하세요.
            - 한 번에 질문은 하나만 하세요.
            - 사용자가 아직 답하지 않았다면 짧은 업무 상황과 첫 질문을 만드세요.
            - 답했다면 잘한 점, 고칠 점, 더 자연스러운 예시를 짧게 제시하고 다음 질문을 만드세요.

            최근 대화:
            $recentHistory

            이번 사용자 답변: ${userResponse.ifBlank { "(첫 질문 요청)" }}

            JSON만 반환하세요:
            {
              "feedbackKo": "첫 질문이면 빈 문자열, 답변이 있으면 한국어 피드백",
              "suggestionEn": "필요할 때만 자연스러운 영어 예시, 아니면 빈 문자열",
              "nextQuestionEn": "다음 영어 질문",
              "mastered": false
            }
        """.trimIndent()
        return try {
            val raw = callOpenAI(prompt).trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            @Suppress("UNCHECKED_CAST")
            (objectMapper.readValue(raw, Map::class.java) as Map<String, Any>).also {
                require((it["nextQuestionEn"] as? String).orEmpty().isNotBlank()) { "다음 질문이 없습니다." }
            }
        } catch (e: Exception) {
            logger.error("AI 복습 채팅 생성 실패: ${e.message}", e)
            throw RuntimeException("AI 복습 대화를 생성하지 못했습니다.")
        }
    }
    
    /**
     * 시나리오 생성 프롬프트 구성
     */
    private fun buildScenarioPrompt(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>?
    ): String {
        val profileContext = userProfile?.let { profile ->
            """
            사용자 프로필:
            - 레벨: ${profile["level"] ?: "중급"}
            - 업무 경험: ${profile["workExperience"] ?: "3년"}
            - 관심 분야: ${profile["interests"] ?: "일반"}
            - 약점: ${profile["weakAreas"] ?: "없음"}
            """.trimIndent()
        } ?: ""
        
        return """
        당신은 비즈니스 영어 교육 전문가입니다. 다음 요구사항에 따라 실전 비즈니스 시나리오를 생성해주세요.

        요구사항:
        - 주제: $topic
        - 난이도: $difficulty
        - 시나리오 유형: $scenarioType
        - 사용자 레벨: $userLevel
        $profileContext

        응답 형식 (JSON):
        {
            "title": "시나리오 제목",
            "description": "상황 설명",
            "context": "배경 상황",
            "characters": [
                {
                    "name": "캐릭터 이름",
                    "role": "역할",
                    "personality": "성격",
                    "relationship": "사용자와의 관계"
                }
            ],
            "stages": [
                {
                    "stageNumber": 1,
                    "title": "단계 제목",
                    "description": "상황 설명",
                    "characterMessage": "캐릭터의 메시지",
                    "expectedResponse": "예상 응답",
                    "keyPhrases": ["핵심 표현1", "핵심 표현2"],
                    "learningObjectives": ["학습 목표1", "학습 목표2"]
                }
            ],
            "difficulty": "$difficulty",
            "estimatedDuration": 15,
            "learningOutcomes": ["학습 성과1", "학습 성과2"]
        }
        """.trimIndent()
    }
    
    /**
     * 평가 프롬프트 구성
     */
    private fun buildEvaluationPrompt(
        userResponse: String,
        context: String,
        scenarioType: String,
        difficulty: String,
        expectedResponse: String?,
        userProfile: Map<String, Any>?
    ): String {
        val expectedContext = expectedResponse?.let { "예상 응답: $it" } ?: ""
        
        return """
        당신은 비즈니스 영어 평가 전문가입니다. 다음 사용자 응답을 평가하고 구체적인 피드백을 제공해주세요.

        평가 대상:
        - 사용자 응답: "$userResponse"
        - 상황: $context
        - 시나리오 유형: $scenarioType
        - 난이도: $difficulty
        $expectedContext

        평가 기준:
        1. 언어 정확성 (문법, 어휘)
        2. 비즈니스 적절성 (상황에 맞는 표현)
        3. 전문성 (전문 용어 사용)
        4. 문화적 적절성 (비즈니스 에티켓)
        5. 효과성 (목표 달성도)

        응답 형식 (JSON):
        {
            "overallScore": 85,
            "detailedScores": {
                "languageAccuracy": {"score": 80, "feedback": "피드백"},
                "businessAppropriateness": {"score": 90, "feedback": "피드백"},
                "professionalism": {"score": 85, "feedback": "피드백"},
                "culturalAppropriateness": {"score": 80, "feedback": "피드백"},
                "effectiveness": {"score": 90, "feedback": "피드백"}
            },
            "strengths": ["강점1", "강점2"],
            "improvements": ["개선점1", "개선점2"],
            "alternativeResponses": ["대안 응답1", "대안 응답2"],
            "keyPhrasesUsed": ["사용된 핵심 표현"],
            "suggestions": ["구체적 제안1", "구체적 제안2"]
        }
        """.trimIndent()
    }
    
    /**
     * OpenAI API 호출
     */
    private fun callOpenAI(prompt: String): String {
        if (apiKey.isEmpty()) {
            logger.warn("OpenAI API 키가 설정되지 않음")
            throw IllegalStateException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        val headers = HttpHeaders()
        headers.contentType = MediaType.APPLICATION_JSON
        headers.set("Authorization", "Bearer $apiKey")
        
        val requestBody = mapOf(
            "model" to model,
            "temperature" to (temperature.takeIf { it > 0 } ?: 0.9),
            "max_output_tokens" to maxTokens,
            "input" to listOf(
                mapOf("role" to "system", "content" to "You are a business English scenario generator. Respond with a single JSON object only."),
                mapOf("role" to "user", "content" to prompt)
            )
        )
        
        val entity = HttpEntity(objectMapper.writeValueAsString(requestBody), headers)
        
        try {
            val response: ResponseEntity<String> = restTemplate.postForEntity(
                "https://api.openai.com/v1/responses",
                entity,
                String::class.java
            )
            
            if (response.statusCode.is2xxSuccessful) {
                val node = objectMapper.readTree(response.body as String)
                val outputText = node.get("output_text")?.asText()
                if (!outputText.isNullOrBlank()) return outputText
                // Fallback path per Responses API nested structure
                val nested = node.get("output")?.get(0)?.get("content")?.get(0)?.get("text")?.asText()
                if (!nested.isNullOrBlank()) return nested
                logger.error("OpenAI Responses 응답에 텍스트가 없음")
                throw RuntimeException("OpenAI 응답에 텍스트 없음")
            } else {
                logger.error("OpenAI API 오류: ${response.statusCode} body=${response.body}")
                throw RuntimeException("OpenAI API 호출 실패: ${response.statusCode}")
            }
        } catch (e: Exception) {
            logger.error("OpenAI API 호출 중 오류: ${e.message}", e)
            throw e
        }
    }
    
    /**
     * 시나리오 응답 파싱
     */
    private fun parseScenarioResponse(response: String): Map<String, Any> {
        return try {
            // JSON 응답에서 실제 JSON 부분만 추출
            val jsonStart = response.indexOf('{')
            val jsonEnd = response.lastIndexOf('}') + 1
            val jsonString = response.substring(jsonStart, jsonEnd)
            
            @Suppress("UNCHECKED_CAST")
            objectMapper.readValue(jsonString, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            logger.error("시나리오 응답 파싱 실패: ${e.message}")
            throw RuntimeException("시나리오 응답 파싱에 실패했습니다: ${e.message}")
        }
    }
    
    /**
     * 평가 응답 파싱
     */
    private fun parseEvaluationResponse(response: String): Map<String, Any> {
        return try {
            val jsonStart = response.indexOf('{')
            val jsonEnd = response.lastIndexOf('}') + 1
            val jsonString = response.substring(jsonStart, jsonEnd)
            
            @Suppress("UNCHECKED_CAST")
            objectMapper.readValue(jsonString, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            logger.error("평가 응답 파싱 실패: ${e.message}")
            throw RuntimeException("평가 응답 파싱에 실패했습니다: ${e.message}")
        }
    }
    
}
