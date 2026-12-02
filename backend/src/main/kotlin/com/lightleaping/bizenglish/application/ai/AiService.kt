package com.lightleaping.bizenglish.application.ai

import com.lightleaping.bizenglish.api.ai.*
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpEntity
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.HttpStatusCode
import com.fasterxml.jackson.databind.ObjectMapper
import reactor.core.publisher.Mono
import java.time.LocalDateTime
import java.time.Duration
import jakarta.annotation.PostConstruct

@Service
class AiService(
    @Qualifier("openAIWebClient") private val webClient: WebClient
) {

    @Value("\${openai.api.key:}")
    private var rawApiKey: String = ""

    @Value("\${openai.model:gpt-4o-mini}")
    private lateinit var model: String

    @Value("\${openai.max-tokens:1000}")
    private var maxTokens: Int = 1000

    @Value("\${openai.temperature:0.7}")
    private var temperature: Double = 0.7

    private val restTemplate = RestTemplate()
    private val objectMapper = ObjectMapper()
    
    // 정규화된 API 키 (한 번만 처리)
    private var normalizedApiKey: String = ""

    @PostConstruct
    fun init() {
        // 환경변수에서 백업 로드
        val envKey = System.getenv("OPENAI_API_KEY") ?: ""
        val sourceKey = if (rawApiKey.isNotBlank()) rawApiKey else envKey
        
        // 정규화: 공백/줄바꿈/따옴표 제거
        normalizedApiKey = sourceKey.trim()
            .replace("\n", "")
            .replace("\r", "")
            .replace("\t", "")
            .replace("\"", "")
            .replace("'", "")
            .filter { !it.isISOControl() }

        println("🔑 OpenAI API 키 설정 여부: ${normalizedApiKey.isNotBlank()}")
        println("🔑 모델: $model")
    }

    fun generateFeedback(
        userResponse: String,
        context: String,
        scenarioType: String,
        difficulty: String,
        userProfile: Map<String, Any>? = null,
        characterLikability: Int = 70,
        inputMethod: String = "text",
        keyPhrasesUsed: List<String> = emptyList(),
        conversationHistory: List<Map<String, Any>> = emptyList()
    ): Map<String, Any> {
        // 정규화된 키 사용
        if (normalizedApiKey.isEmpty()) {
            throw RuntimeException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        return generateRealFeedback(userResponse, context, scenarioType, difficulty, userProfile, characterLikability, inputMethod, keyPhrasesUsed, conversationHistory)
    }

    fun generateScenario(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>? = null
    ): Map<String, Any> {
        println("🔍 generateScenario 호출됨: topic=$topic, difficulty=$difficulty")
        println("🔑 OpenAI API 키 설정 여부: ${normalizedApiKey.isNotBlank()}")
        
        // 정규화된 키 검증
        if (normalizedApiKey.isEmpty()) {
            throw IllegalStateException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        println("🤖 OpenAI API로 시나리오 생성")
        return generateRealScenarioWithRetry(topic, difficulty, scenarioType, userLevel, userProfile)
    }

    fun analyzeSpeech(
        text: String,
        audioQuality: String,
        language: String
    ): Map<String, Any> {
        if (normalizedApiKey.isEmpty()) {
            throw RuntimeException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        return generateRealSpeechAnalysis(text, audioQuality, language)
    }

    fun suggestImprovements(
        userResponse: String,
        context: String,
        focusAreas: List<String>
    ): Map<String, Any> {
        if (normalizedApiKey.isEmpty()) {
            throw RuntimeException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        return generateRealImprovements(userResponse, context, focusAreas)
    }

    fun checkHealth(): Map<String, Any> {
        return mapOf(
            "status" to "healthy",
            "provider" to "openai",
            "apiKeyConfigured" to normalizedApiKey.isNotEmpty(),
            "timestamp" to LocalDateTime.now()
        )
    }

    private fun generateRealFeedback(
        userResponse: String,
        context: String,
        scenarioType: String,
        difficulty: String,
        userProfile: Map<String, Any>? = null,
        characterLikability: Int = 70,
        inputMethod: String = "text",
        keyPhrasesUsed: List<String> = emptyList(),
        conversationHistory: List<Map<String, Any>> = emptyList()
    ): Map<String, Any> {
        return try {
            val profileContext = if (userProfile != null) {
                """
                User Profile Context:
                - Business Role: ${userProfile["businessRole"] ?: "General Professional"}
                - Industry: ${userProfile["industry"] ?: "General Business"}
                - Native Language: ${userProfile["nativeLanguage"] ?: "Korean"}
                - Learning Style: ${userProfile["learningStyle"] ?: "Mixed"}
                - Weak Areas: ${(userProfile["weakAreas"] as? List<String>)?.joinToString(", ") ?: "General communication"}
                
                """
            } else ""
            
            val likabilityContext = when {
                characterLikability >= 80 -> "Character has high likability (${characterLikability}%) - provide encouraging feedback"
                characterLikability >= 60 -> "Character has moderate likability (${characterLikability}%) - provide balanced feedback"
                characterLikability >= 40 -> "Character has low likability (${characterLikability}%) - provide constructive feedback"
                characterLikability >= 20 -> "Character has very low likability (${characterLikability}%) - provide supportive but direct feedback"
                else -> "Character has extremely low likability (${characterLikability}%) - character may want to end conversation"
            }
            
            val conversationEnding = if (characterLikability < 20) {
                "IMPORTANT: Character likability is below 20%. The character should express desire to end the conversation politely but firmly. Include conversation ending in the response."
            } else ""
            
            val inputMethodContext = when (inputMethod) {
                "voice" -> "User used voice input - consider pronunciation and fluency more heavily"
                "text" -> "User used text input - focus on grammar, vocabulary, and written communication"
                "choice" -> "User selected from multiple choices - evaluate appropriateness of selection"
                else -> "User input method: $inputMethod"
            }
            
            val keyPhraseBonus = if (keyPhrasesUsed.isNotEmpty()) {
                "User used key phrases: ${keyPhrasesUsed.joinToString(", ")} - award bonus points for professional language"
            } else {
                "No key phrases detected - suggest appropriate business phrases"
            }
            
            // 대화 히스토리 맥락 생성
            val conversationContext = if (conversationHistory.isNotEmpty()) {
                val historyText = conversationHistory.joinToString("\n") { msg ->
                    val role = msg["role"] as? String ?: "unknown"
                    val content = msg["content"] as? String ?: ""
                    when (role) {
                        "system" -> "System: $content"
                        "user" -> "User: $content"
                        "assistant" -> "Assistant: $content"
                        else -> "$role: $content"
                    }
                }
                """
                
                Conversation History (for context):
                $historyText
                
                IMPORTANT: Use this conversation history to understand the context and flow of the dialogue.
                Ensure that the character's response (characterDialogue.response) and choices are consistent with the ongoing conversation.
                The response should naturally continue from where the conversation left off, maintaining business context and topic relevance.
                
                CRITICAL: When generating choices for user selection, ensure they are:
                1. Natural business English expressions appropriate for the current situation
                2. Contextually relevant to the conversation topic and business scenario
                3. Professional and appropriate for the relationship level between characters
                4. NOT generic or textbook-like phrases, but practical business communication
                5. Aligned with the character's message and the ongoing dialogue context
                6. Varied in tone and style to reflect different communication approaches
                
                Example of GOOD choices for a business meeting scenario:
                - "I'd like to discuss the budget allocation for Q2."
                - "Could we schedule a follow-up meeting to review the proposal?"
                - "I appreciate your input. Let me share my perspective on this."
                
                Example of BAD choices (avoid these):
                - "Hello, how are you?" (too casual for business context)
                - "Thank you very much." (too generic)
                - "I agree with you." (too simple, lacks business nuance)
                """
            } else {
                ""
            }
            
            val prompt = """
                You are an expert English teacher evaluating a business English response with advanced rubric-based assessment.
                
                $profileContext
                
                Evaluation Context:
                - Scenario Context: $context
                - Scenario Type: $scenarioType
                - Difficulty: $difficulty
                - Character Likability: $likabilityContext
                - Input Method: $inputMethodContext
                - Key Phrase Usage: $keyPhraseBonus
                $conversationContext
                
                $conversationEnding
                
                User Response: "$userResponse"

                The JSON below is a response schema example, not target content. Never copy its sample
                scores, likability change, corrections, dialogue, or choices. Assess this exact response
                independently against the current stage, conversation history, and character personality.
                Similar-quality answers may have similar scores, but do not mechanically repeat numbers.
                Set likabilityChange from -10 to +10: respectful, empathetic and personality-aligned wording
                raises it; dismissive, repetitive, pushy, context-ignoring or overly frequent-contact wording
                lowers it. Keep it near zero for a merely adequate response. `likability` may show the projected
                value, but the server will authoritatively accumulate the change from the prior relationship value.
                
                Please provide detailed feedback using this advanced rubric system:
                {
                    "overallScore": 85,
                    "detailedScores": {
                        "professionalCommunication": {
                            "score": 80,
                            "weight": 30,
                            "feedback": "Clear and appropriate business language",
                            "suggestions": ["Use more specific business terminology", "Improve formal tone"]
                        },
                        "topicFocus": {
                            "score": 90,
                            "weight": 25,
                            "feedback": "Excellent focus on the main topic",
                            "suggestions": ["Continue maintaining topic relevance"]
                        },
                        "culturalAwareness": {
                            "score": 75,
                            "weight": 20,
                            "feedback": "Good understanding of business culture",
                            "suggestions": ["Consider cultural nuances more carefully"]
                        },
                        "keyPhraseUsage": {
                            "score": 95,
                            "weight": 15,
                            "feedback": "Excellent use of professional phrases",
                            "suggestions": ["Keep using these professional expressions"]
                        },
                        "relationshipBuilding": {
                            "score": 85,
                            "weight": 10,
                            "feedback": "Good rapport building",
                            "suggestions": ["Continue building professional relationships"]
                        }
                    },
                    "keyPhrases": ["professional communication", "clear expression", "appropriate tone"],
                    "suggestions": ["Try to be more specific in your response", "Use more professional vocabulary"],
                    "alternativeResponses": ["I would suggest that we...", "From my perspective..."],
                    "characterReactions": {
                        "likability": $characterLikability,
                        "likabilityChange": 5,
                        "impression": "positive",
                        "feedback": "Good response! You communicated clearly.",
                        "attitudeAdjustment": "The character's attitude toward you has improved based on your response"
                    },
                    "correction": {
                        "hasErrors": true,
                        "errors": [
                            {
                                "type": "grammar",
                                "original": "incorrect phrase",
                                "corrected": "correct phrase",
                                "explanation": "Explanation of the correction"
                            }
                        ],
                        "improvements": ["Specific improvement suggestions"]
                    },
                    "bonusPoints": {
                        "keyPhraseBonus": ${if (keyPhrasesUsed.isNotEmpty()) 10 else 0},
                        "voiceInputBonus": ${if (inputMethod == "voice") 5 else 0},
                        "culturalBonus": 0,
                        "totalBonus": ${if (keyPhrasesUsed.isNotEmpty()) 10 else 0} + ${if (inputMethod == "voice") 5 else 0}
                    },
                    "nextSteps": [
                        "Practice with similar scenarios",
                        "Review vocabulary lists",
                        "Record yourself speaking"
                    ],
                    "characterDialogue": {
                        "response": "Character's response to your input (this is the next message the character will say)",
                        "nextMessage": "Character's response to your input (same as response, for compatibility)",
                        "choices": ["User choice option 1 (natural business English)", "User choice option 2 (natural business English)", "User choice option 3 (natural business English)"],
                        "attitude": "Character's current attitude toward you",
                        "relationshipStatus": "Current relationship status",
                        "futureImplications": "How this affects future interactions"
                    },
                    "conversationStatus": {
                        "shouldEnd": false,
                        "endReason": "none",
                        "endMessage": "Character's message if ending conversation"
                    }
                }
                
                Score range: 0-100. Be constructive, encouraging, and specific.
                Consider the character's likability level when providing feedback.
                Award bonus points for key phrase usage and voice input.
                Provide character-specific reactions based on likability.
                
                CRITICAL: The "choices" array in "characterDialogue" must contain 3 natural, contextually appropriate business English expressions that:
                - Match the business situation, topic, and context from the conversation history
                - Are professional and suitable for the relationship level
                - Provide varied communication approaches (e.g., direct, diplomatic, collaborative)
                - Are NOT generic phrases but specific to the ongoing conversation
                - Reflect the character's previous message and the conversation flow
                - Include a mix of appropriate and less appropriate responses:
                  * 2 good choices that maintain or improve likability (professional, contextually appropriate)
                  * 1 less appropriate choice that may lower likability (still business-appropriate but less tactful, slightly off-topic, or not ideal for the situation)
                - The less appropriate choice should still be grammatically correct and professional, but may be too direct, miss context cues, or show poor judgment
                
                IMPORTANT: If character likability is below 20%, set "shouldEnd" to true and provide appropriate "endMessage" for the character to politely end the conversation.
            """.trimIndent()

            val response = callOpenAI(prompt, scenarioType) // ✅ scenarioType 전달
            parseAdvancedFeedbackResponse(response)
        } catch (e: Exception) {
            throw RuntimeException("OpenAI 피드백 생성에 실패했습니다: ${e.message}", e)
        }
    }

    /**
     * 재시도 로직이 포함된 시나리오 생성
     */
    private fun generateRealScenarioWithRetry(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>? = null,
        maxRetries: Int = 2
    ): Map<String, Any> {
        var lastException: Exception? = null
        
        repeat(maxRetries) { attempt ->
            try {
                println("🔄 시나리오 생성 시도 ${attempt + 1}/$maxRetries")
                return generateRealScenario(topic, difficulty, scenarioType, userLevel, userProfile)
            } catch (e: Exception) {
                lastException = e
                println("❌ 시도 ${attempt + 1} 실패: ${e.message}")
                
                if (attempt < maxRetries - 1) {
                    val delay = (attempt + 1) * 2000L // 2초, 4초, 6초 대기
                    println("⏳ ${delay}ms 후 재시도...")
                    Thread.sleep(delay)
                }
            }
        }
        
        throw lastException ?: RuntimeException("모든 재시도 실패")
    }

    private fun generateRealScenario(
        topic: String,
        difficulty: String,
        scenarioType: String,
        userLevel: String,
        userProfile: Map<String, Any>? = null
    ): Map<String, Any> {
        println("🤖 OpenAI API 호출 시작 - 시나리오 생성: topic=$topic, difficulty=$difficulty, scenarioType=$scenarioType, userLevel=$userLevel")
        
        val profileContext = if (userProfile != null) {
            """
            User Profile Context:
            - Business Role: ${userProfile["businessRole"] ?: "General Professional"}
            - Industry: ${userProfile["industry"] ?: "General Business"}
            - Work Experience: ${userProfile["workExperience"] ?: "3"} years
            - Native Language: ${userProfile["nativeLanguage"] ?: "Korean"}
            - Learning Style: ${userProfile["learningStyle"] ?: "Mixed"}
            - Weak Areas: ${(userProfile["weakAreas"] as? List<String>)?.joinToString(", ") ?: "General communication"}
            - Interests: ${(userProfile["interests"] as? List<String>)?.joinToString(", ") ?: "Business topics"}
            - Preferred Difficulty: ${userProfile["preferredDifficulty"] ?: difficulty}
            - Session Length: ${userProfile["sessionLength"] ?: 15} minutes
            
            """
        } else ""
        
        val scenarioSpecificInstructions = when (scenarioType) {
            "instant" -> """
                INSTANT SCENARIO REQUIREMENTS:
                - Include diverse business interactions: small talk, meetings, emails, chats, appointments
                - Make it temporary and not saved for future sessions
                - Focus on practical, real-world business situations
                - Include natural conversation flow with various communication styles
                - Add context switching (e.g., from small talk to business discussion)
                """
            "fixed" -> """
                FIXED SCENARIO REQUIREMENTS:
                - Maintain strict focus on the topic: "$topic"
                - Guide conversations back to the main topic if user deviates
                - Provide gentle topic corrections and redirections
                - Use consistent characters who are experts in "$topic"
                - Ensure topic progression throughout all stages
                """
            "game" -> """
                GAME SCENARIO REQUIREMENTS:
                - Include character likability system with relationship dynamics
                - Add at least one choice object with "isHidden": true in stages 3-5.
                - Every hidden choice must include a supported unlockCondition
                  ("high_likability" or "key_phrase") and a Korean conditionDescription.
                - Hidden choices must be useful alternate story branches, not cosmetic duplicates.
                - Include key phrase bonuses and special interactions
                - Create progressive story arc with meaningful choices
                - Add context from previous interactions and character relationships
                - Include diverse business situations with character reactions
                """
            else -> ""
        }
        
            val prompt = """
            You are an expert business English scenario creator specializing in personalized learning experiences.
            
            $profileContext
                
            Scenario Details:
                Topic: $topic
                Difficulty: $difficulty
                Scenario Type: $scenarioType
                User Level: $userLevel
            
            $scenarioSpecificInstructions
                
            IMPORTANT: Output must be valid JSON complying with the provided JSON Schema.
            - UI language rule (strict): title, description, stage title/description, objectives,
              character role/personality/communicationStyle/likabilityTriggers, rubric names and
              explanations MUST be Korean.
            - Learning content rule (strict): character messages, user choices, key phrases and
              hidden dialogue responses MUST be natural English because these are the material being learned.
            - Do not use an English product/game title such as "Career Progression Game".
            - Audience level: $difficulty
            - Communication goal: Business communication practice
            - Topic: $topic
            - Generate EXACTLY 5 distinct, sequential stages. Do not return fewer or more.
            - Every stage must advance the situation based on a different business objective.
            - Every stage must contain a unique character message and 2-4 context-specific choices.
            - Do not reuse or paraphrase the same question in multiple stages.
            - Keep each stage answerable in ~30 seconds
            - No markdown, no code blocks, just pure JSON
            
            Create a realistic business scenario in the following JSON format:
            {
                "id": "scenario_unique_id",
                "title": "분기 실적 검토 회의",
                "description": "성과를 검토하고 다음 분기 실행 계획을 협의하는 상황",
                "scenarioType": "$scenarioType",
                "difficulty": "$difficulty",
                "estimatedDuration": 10,
                "characters": [
                    {
                        "id": "character_1",
                        "name": "Character Name",
                        "role": "제품 관리자",
                        "personality": "논리적이고 협력적이며 구체적인 근거를 중시함",
                        "emoji": "👨‍💼",
                        "initialLikability": 70,
                        "communicationStyle": "전문적이고 협력적인 소통",
                        "expertise": "제품 전략과 일정 관리",
                        "likabilityTriggers": ["근거 있는 대안을 제시하면 상승", "책임을 회피하면 하락"]
                    }
                ],
                "stages": [
                    {
                        "id": "stage_1",
                        "stageNumber": 1,
                        "title": "일정 지연 원인 확인",
                        "description": "고객의 우려를 듣고 지연 원인과 영향을 확인하는 단계",
                        "characterId": "character_1",
                        "message": "Character's opening message",
                        "choices": [
                            {
                                "id": "choice_1",
                                "text": "Choice text (MUST be natural business English appropriate for the situation)",
                                "impact": {"likability": 5, "keyPhrase": true},
                                "isHidden": false,
                                "unlockCondition": "high_likability",
                                "conditionDescription": "Likability > 70"
                            }
                        ],
                            "isFreeInput": true,
                        "objectives": ["고객의 핵심 우려 확인", "현실적인 대안 제시"],
                        "keyPhrases": ["Important phrase 1", "Important phrase 2"],
                        "hiddenResponses": [
                            {
                                "condition": "high_likability",
                                "response": "Special response for high likability"
                            }
                        ],
                        "context": "Previous interaction context",
                        "businessSituation": "meeting/email/chat/appointment/small_talk"
                    }
                ],
                "rubric": {
                    "criteria": [
                        {
                            "name": "Professional Communication",
                            "weight": 30,
                            "description": "Clear, appropriate business language"
                        },
                        {
                            "name": "Topic Focus",
                            "weight": 25,
                            "description": "Staying on topic and contributing meaningfully"
                        },
                        {
                            "name": "Cultural Awareness",
                            "weight": 20,
                            "description": "Understanding business culture and etiquette"
                        },
                        {
                            "name": "Key Phrase Usage",
                            "weight": 15,
                            "description": "Using appropriate business phrases"
                        },
                        {
                            "name": "Relationship Building",
                            "weight": 10,
                            "description": "Building rapport and maintaining relationships"
                        }
                    ]
                }
            }
            
            Make it engaging, educational, and personalized for business English learning.
            Include realistic business situations and natural conversation flow.
            
            CRITICAL: All "choices" in stages MUST be:
            1. Natural business English expressions appropriate for the business situation
            2. Contextually relevant to the topic and scenario
            3. Professional and suitable for the relationship level between characters
            4. NOT generic or textbook-like phrases, but practical business communication
            5. Varied in tone and style (direct, diplomatic, collaborative, etc.)
            
            Example of GOOD choices for a business meeting:
            - "I'd like to discuss the budget allocation for Q2."
            - "Could we schedule a follow-up meeting to review the proposal?"
            - "I appreciate your input. Let me share my perspective on this."
            
            Example of BAD choices (NEVER use these):
            - "Hello, how are you?" (too casual)
            - "Thank you very much." (too generic)
            - "I agree with you." (too simple, lacks business nuance)
            """.trimIndent()

        return try {
            val response = callOpenAI(prompt, scenarioType) // ✅ scenarioType 전달
            println("✅ OpenAI API 응답 받음")
            
            // JSON Schema 검증 및 파싱 개선
            val parsedResponse = parseScenarioResponseWithValidation(response)
            if (parsedResponse != null) {
                println("✅ JSON Schema 검증 통과")
                parsedResponse
            } else {
                throw IllegalStateException("OpenAI 시나리오 응답이 필수 형식을 충족하지 않았습니다.")
            }
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 시나리오 생성에 실패했습니다: ${e.message}", e)
        }
    }

    private fun generateRealSpeechAnalysis(
        text: String,
        audioQuality: String,
        language: String
    ): Map<String, Any> {
        return try {
            val prompt = """
                You are an expert English pronunciation and speech analyst.
                
                Text: "$text"
                Audio Quality: $audioQuality
                Language: $language
                
                Analyze the speech and provide feedback in the following JSON format:
                {
                    "pronunciation": {
                        "score": 85,
                        "accuracy": 0.85,
                        "clarity": 0.80,
                        "fluency": 0.90
                    },
                    "grammar": {
                        "score": 90,
                        "errors": [],
                        "suggestions": []
                    },
                    "vocabulary": {
                        "score": 88,
                        "level": "intermediate",
                        "suggestions": ["Consider using more advanced vocabulary"]
                    },
                    "overall": {
                        "score": 87,
                        "level": "intermediate",
                        "feedback": "Good pronunciation and grammar. Keep practicing!"
                    }
                }
                
                Score range: 0-100. Be encouraging and constructive.
            """.trimIndent()

            val response = callOpenAI(prompt, null) // ✅ null 전달 (기본 모델 사용)
            parseSpeechAnalysisResponse(response)
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 음성 분석에 실패했습니다.", e)
        }
    }

    private fun generateRealImprovements(
        userResponse: String,
        context: String,
        focusAreas: List<String>
    ): Map<String, Any> {
        return try {
            val prompt = """
                You are an expert English teacher providing improvement suggestions.
                
                User Response: "$userResponse"
                Context: $context
                Focus Areas: ${focusAreas.joinToString(", ")}
                
                Provide improvement suggestions in the following JSON format:
                {
                    "suggestions": [
                        "Use more specific examples",
                        "Improve your vocabulary",
                        "Structure your response better"
                    ],
                    "focusAreas": ${focusAreas},
                    "priority": "medium",
                    "estimatedImprovement": "15%",
                    "nextSteps": [
                        "Practice with similar scenarios",
                        "Review vocabulary lists",
                        "Record yourself speaking"
                    ]
                }
                
                Be specific and actionable in your suggestions.
            """.trimIndent()

            val response = callOpenAI(prompt, null) // ✅ null 전달 (기본 모델 사용)
            parseImprovementsResponse(response)
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 개선 제안 생성에 실패했습니다.", e)
        }
    }

    /**
     * OpenAI API 호출 (Chat Completions 사용)
     */
    private fun callOpenAI(prompt: String, scenarioType: String? = null): String {
        val modelToUse = model
        
        // 5단계 시나리오는 캐릭터·선택지·평가 기준까지 포함하므로 2,200 토큰에서
        // 유효한 JSON의 마지막 괄호가 잘리는 사례가 있다. 완결된 구조를 우선한다.
        val requestMaxTokens = if (prompt.contains("Generate EXACTLY 5 distinct")) 3000 else maxTokens
        println("🌐 OpenAI API 호출 중... 모델: $modelToUse, 토큰: $requestMaxTokens")
        
        if (normalizedApiKey.isEmpty()) {
            println("❌ OpenAI API 키가 비어있습니다.")
            throw RuntimeException("OpenAI API 키가 설정되지 않았습니다.")
        }
        
        val headers = HttpHeaders()
        headers.set("Authorization", "Bearer $normalizedApiKey")
        headers.set("Content-Type", "application/json")

        val requestBody = mapOf(
            "model" to modelToUse, // ✅ 동적으로 결정된 모델 사용
            "temperature" to temperature,
            "max_tokens" to requestMaxTokens,
            "messages" to listOf(
                mapOf("role" to "system", "content" to "You are an expert business English learning assistant. Follow the requested task precisely and respond with valid JSON only."),
                mapOf("role" to "user", "content" to prompt)
            )
        )

        println("🌐 요청: POST /v1/chat/completions")
        println("🌐 바디: model=$modelToUse, messages.size=2")

        try {
            
            // WebClient로 타임아웃 제어하며 호출
            val response = webClient.post()
                .uri("/v1/chat/completions")
                .header("Authorization", "Bearer $normalizedApiKey")
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .onStatus({ status -> status.value() == 401 }) { clientResponse ->
                    clientResponse.bodyToMono(String::class.java)
                        .defaultIfEmpty("<empty>")
                        .flatMap { body: String ->
                            val rid = clientResponse.headers().asHttpHeaders().getFirst("x-request-id") ?: "unknown"
                            println("❌ OpenAI 401 Unauthorized - requestId=$rid")
                            Mono.error(IllegalStateException("OpenAI 401: 키 누락/무효 (requestId=$rid)"))
                        }
                }
                .onStatus({ status -> status.is4xxClientError || status.is5xxServerError }) { clientResponse ->
                    clientResponse.bodyToMono(String::class.java)
                        .defaultIfEmpty("<empty>")
                        .flatMap { body: String ->
                            val rid = clientResponse.headers().asHttpHeaders().getFirst("x-request-id") ?: "unknown"
                            println("❌ OpenAI 에러 - status=${clientResponse.statusCode()}, requestId=$rid")
                            println("   응답 바디: ${body.take(500)}")
                            Mono.error(RuntimeException("OpenAI ${clientResponse.statusCode().value()}: ${body.take(200)}"))
                        }
                }
                .bodyToMono(String::class.java)
                .timeout(Duration.ofSeconds(75))
                .doOnError { e -> 
                    println("OpenAI 요청 실패: ${e.javaClass.simpleName}")
                }
                .block()

            if (response == null || response.isBlank()) {
                println("❌ OpenAI 응답이 비어있음")
                throw RuntimeException("OpenAI API 응답이 비어있습니다.")
            }

            val responseBody = objectMapper.readTree(response as String)
            val content = responseBody.get("choices")?.get(0)?.get("message")?.get("content")?.asText() ?: ""
                println("✅ OpenAI API 응답 성공")
                return content
        } catch (e: IllegalStateException) {
            println("❌ OpenAI 인증 오류: ${e.message ?: e.toString()}")
            throw e
        } catch (e: java.util.concurrent.TimeoutException) {
            println("❌ OpenAI 타임아웃: ${e.message ?: e.toString()}")
            throw RuntimeException("OpenAI 응답 시간 초과 (90초)")
        } catch (e: Exception) {
            val msg = e.message ?: e.toString()
            println("❌ OpenAI API 호출 예외: ${e.javaClass.simpleName} - $msg")
            e.printStackTrace()
            throw RuntimeException("OpenAI API 호출 실패: $msg", e)
        }
    }

    /**
     * 피드백 응답 파싱
     */
    private fun parseFeedbackResponse(response: String): Map<String, Any> {
        return try {
            val jsonNode = objectMapper.readTree(response as String)
            val result = mutableMapOf<String, Any>()
            
            result["overallScore"] = jsonNode.get("overallScore")?.asInt() ?: 75
            result["detailedScores"] = jsonNode.get("detailedScores")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            } ?: mapOf("grammar" to 75, "vocabulary" to 75, "pronunciation" to 75, "fluency" to 75, "appropriateness" to 75)
            result["keyPhrases"] = jsonNode.get("keyPhrases")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["suggestions"] = jsonNode.get("suggestions")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["alternativeResponses"] = jsonNode.get("alternativeResponses")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["characterReactions"] = jsonNode.get("characterReactions")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            } ?: mapOf("likability" to 75, "impression" to "positive", "feedback" to "Good response!")
            result["timestamp"] = LocalDateTime.now()
            
            result
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 피드백 응답을 해석하지 못했습니다: ${e.message}", e)
        }
    }

    /**
     * 고급 피드백 응답 파싱
     */
    private fun parseAdvancedFeedbackResponse(response: String): Map<String, Any> {
        return try {
            // JSON 코드 블록 제거 (OpenAI가 코드 블록으로 감싸서 반환할 수 있음)
            val cleanResponse = response.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            
            println("📥 파싱할 JSON (처음 500자): ${cleanResponse.take(500)}")
            
            val jsonNode = objectMapper.readTree(cleanResponse)
            require(jsonNode.path("overallScore").isNumber) { "overallScore 누락" }
            require(jsonNode.path("overallScore").asInt() in 0..100) { "overallScore 범위 오류" }
            require(jsonNode.path("detailedScores").isObject) { "detailedScores 누락" }
            require(jsonNode.path("characterReactions").isObject) { "characterReactions 누락" }
            require(jsonNode.path("characterDialogue").isObject) { "characterDialogue 누락" }
            require(jsonNode.path("characterDialogue").path("response").asText().isNotBlank()) { "characterDialogue.response 누락" }
            require(jsonNode.path("characterDialogue").path("choices").isArray && jsonNode.path("characterDialogue").path("choices").size() >= 2) { "characterDialogue.choices 누락" }
            require(jsonNode.path("conversationStatus").isObject) { "conversationStatus 누락" }
            val result = mutableMapOf<String, Any>()
            
            result["overallScore"] = jsonNode.get("overallScore").asInt()
            result["detailedScores"] = jsonNode.get("detailedScores")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["keyPhrases"] = jsonNode.get("keyPhrases")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["suggestions"] = jsonNode.get("suggestions")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["alternativeResponses"] = jsonNode.get("alternativeResponses")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["characterReactions"] = jsonNode.get("characterReactions")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["correction"] = jsonNode.get("correction")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            } ?: mapOf("hasErrors" to false, "errors" to emptyList<String>(), "improvements" to emptyList<String>())
            result["bonusPoints"] = jsonNode.get("bonusPoints")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            } ?: mapOf("keyPhraseBonus" to 0, "voiceInputBonus" to 0, "culturalBonus" to 0, "totalBonus" to 0)
            result["nextSteps"] = jsonNode.get("nextSteps")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["characterDialogue"] = jsonNode.get("characterDialogue")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["conversationStatus"] = jsonNode.get("conversationStatus")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["timestamp"] = LocalDateTime.now()
            
            result
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 피드백 응답 형식이 올바르지 않습니다: ${e.message}", e)
        }
    }

    /**
     * 시나리오 응답 파싱
     */
    // JSON Schema 검증을 통한 응답 파싱
    private fun parseScenarioResponseWithValidation(response: String): Map<String, Any>? {
        return try {
            // JSON 파싱 시도
            val jsonResponse = parseJsonSafely(response)
            if (jsonResponse != null) {
                // 필수 필드 검증
                if (validateScenarioSchema(jsonResponse)) {
                    jsonResponse
                } else {
                    println("⚠️ JSON Schema 검증 실패: 필수 필드 누락")
                    null
                }
            } else {
                println("⚠️ JSON 파싱 실패")
                null
            }
        } catch (e: Exception) {
            println("❌ JSON Schema 검증 중 오류: ${e.message}")
            null
        }
    }

    // 안전한 JSON 파싱
    private fun parseJsonSafely(response: String): Map<String, Any>? {
        return try {
            // JSON 코드 블록 제거
            val cleanResponse = response.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            
            // JSON 파싱
            val mapper = com.fasterxml.jackson.databind.ObjectMapper()
            mapper.readValue(cleanResponse, Map::class.java) as Map<String, Any>
        } catch (e: Exception) {
            println("❌ JSON 파싱 실패: ${e.message}")
            null
        }
    }

    // 시나리오 스키마 검증
    private fun validateScenarioSchema(json: Map<String, Any>): Boolean {
        val requiredFields = listOf("id", "title", "description", "scenarioType", "difficulty", "characters", "stages")
        
        for (field in requiredFields) {
            if (!json.containsKey(field)) {
                println("❌ 필수 필드 누락: $field")
                return false
            }
        }
        
        // characters 배열 검증
        val characters = json["characters"] as? List<*> ?: return false
        if (characters.isEmpty()) {
            println("❌ characters 배열이 비어있음")
            return false
        }
        
        // stages 배열 검증
        val stages = json["stages"] as? List<*> ?: return false
        if (stages.size != 5) {
            println("❌ stages 배열은 정확히 5개여야 함: ${stages.size}")
            return false
        }

        val validStages = stages.all { rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@all false
            val message = stage["message"] as? String
            val choices = stage["choices"] as? List<*>
            message?.isNotBlank() == true && (choices?.size ?: 0) >= 2
        }
        if (!validStages) {
            println("❌ 모든 stage에는 고유 대사와 최소 2개 선택지가 필요함")
            return false
        }

        val messages = stages.mapNotNull { (it as? Map<*, *>)?.get("message") as? String }
        if (messages.distinct().size != messages.size) {
            println("❌ stage 대사가 중복됨")
            return false
        }

        val hasKorean = { value: Any? -> Regex("[가-힣]").containsMatchIn(value?.toString().orEmpty()) }
        val hasEnglish = { value: Any? -> Regex("[A-Za-z]").containsMatchIn(value?.toString().orEmpty()) }
        val koreanUiValid = hasKorean(json["title"]) && hasKorean(json["description"]) && stages.all { rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@all false
            hasKorean(stage["title"]) && hasKorean(stage["description"])
        }
        if (!koreanUiValid) {
            println("❌ 제목·설명·단계 UI 문구는 한국어여야 함")
            return false
        }

        val englishLearningContentValid = stages.all { rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@all false
            val message = stage["message"]
            val choices = stage["choices"] as? List<*> ?: return@all false
            hasEnglish(message) && choices.all { rawChoice ->
                when (rawChoice) {
                    is String -> hasEnglish(rawChoice)
                    is Map<*, *> -> hasEnglish(rawChoice["text"] ?: rawChoice["label"])
                    else -> false
                }
            }
        }
        if (!englishLearningContentValid) {
            println("❌ 캐릭터 대사와 사용자 선택지는 영어 학습 문장이어야 함")
            return false
        }

        if (json["scenarioType"] == "game") {
            val hiddenChoices = stages
                .mapNotNull { it as? Map<*, *> }
                .flatMap { (it["choices"] as? List<*>) ?: emptyList<Any>() }
                .mapNotNull { it as? Map<*, *> }
                .filter { it["isHidden"] == true }
            val validHiddenChoice = hiddenChoices.any {
                val condition = it["unlockCondition"] as? String
                val description = it["conditionDescription"] as? String
                condition in setOf("high_likability", "key_phrase") && !description.isNullOrBlank()
            }
            if (!validHiddenChoice) {
                println("❌ game 시나리오에는 조건이 명시된 숨은 선택지가 최소 1개 필요함")
                return false
            }
        }
        
        return true
    }

    private fun parseScenarioResponse(response: String): Map<String, Any> {
        return try {
            val jsonNode = objectMapper.readTree(response as String)
            val result = mutableMapOf<String, Any>()
            
            result["id"] = jsonNode.get("id")?.asText() ?: "scenario_${System.currentTimeMillis()}"
            result["title"] = jsonNode.get("title")?.asText() ?: "AI Generated Scenario"
            result["description"] = jsonNode.get("description")?.asText() ?: "An AI-generated scenario"
            result["scenarioType"] = jsonNode.get("scenarioType")?.asText() ?: "meeting"
            result["difficulty"] = jsonNode.get("difficulty")?.asText() ?: "intermediate"
            result["estimatedDuration"] = jsonNode.get("estimatedDuration")?.asInt() ?: 10
            result["characters"] = jsonNode.get("characters")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<Map<String, Any>>()
            result["stages"] = jsonNode.get("stages")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<Map<String, Any>>()
            result["createdAt"] = LocalDateTime.now()
            
            result
        } catch (e: Exception) {
            throw IllegalArgumentException("OpenAI 시나리오 응답 형식이 올바르지 않습니다.", e)
        }
    }

    /**
     * 음성 분석 응답 파싱
     */
    private fun parseSpeechAnalysisResponse(response: String): Map<String, Any> {
        return try {
            val jsonNode = objectMapper.readTree(response as String)
            require(jsonNode.path("pronunciation").isObject) { "pronunciation 누락" }
            require(jsonNode.path("grammar").isObject) { "grammar 누락" }
            require(jsonNode.path("vocabulary").isObject) { "vocabulary 누락" }
            require(jsonNode.path("overall").isObject) { "overall 누락" }
            val result = mutableMapOf<String, Any>()
            
            result["pronunciation"] = jsonNode.get("pronunciation")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["grammar"] = jsonNode.get("grammar")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["vocabulary"] = jsonNode.get("vocabulary")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["overall"] = jsonNode.get("overall")?.let { 
                objectMapper.convertValue(it, Map::class.java) 
            }!!
            result["timestamp"] = LocalDateTime.now()
            
            result
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 음성 분석 응답을 해석하지 못했습니다: ${e.message}", e)
        }
    }

    /**
     * 개선사항 응답 파싱
     */
    private fun parseImprovementsResponse(response: String): Map<String, Any> {
        return try {
            val jsonNode = objectMapper.readTree(response as String)
            require(jsonNode.path("suggestions").isArray) { "suggestions 누락" }
            require(jsonNode.path("focusAreas").isArray) { "focusAreas 누락" }
            require(jsonNode.path("nextSteps").isArray) { "nextSteps 누락" }
            val result = mutableMapOf<String, Any>()
            
            result["suggestions"] = jsonNode.get("suggestions")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["focusAreas"] = jsonNode.get("focusAreas")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["priority"] = jsonNode.get("priority")?.asText() ?: "medium"
            result["estimatedImprovement"] = jsonNode.get("estimatedImprovement")?.asText() ?: "15%"
            result["nextSteps"] = jsonNode.get("nextSteps")?.let { 
                objectMapper.convertValue(it, List::class.java) 
            } ?: emptyList<String>()
            result["timestamp"] = LocalDateTime.now()
            
            result
        } catch (e: Exception) {
            throw IllegalStateException("OpenAI 개선 제안 응답을 해석하지 못했습니다: ${e.message}", e)
        }
    }

    /**
     * 실시간 대화 응답 생성 (맥락 인식, 주제 유지)
     */
    fun generateConversationReply(
        systemPrompt: String,
        conversationHistory: List<Map<String, String>>,
        userMessage: String,
        maxTokens: Int = 150
    ): String {
        val prompt = buildConversationPrompt(systemPrompt, conversationHistory, userMessage)
        
        try {
            val response = callOpenAI(prompt, null) // ✅ null 전달 (기본 모델 사용)
            println("✅ OpenAI 대화 응답 생성 완료")
            return response.trim()
        } catch (e: Exception) {
            println("❌ OpenAI 대화 생성 실패: ${e.message}")
            throw e
        }
    }

    private fun buildConversationPrompt(
        systemPrompt: String,
        conversationHistory: List<Map<String, String>>,
        userMessage: String
    ): String {
        val historyText = conversationHistory.takeLast(5).joinToString("\n") { msg ->
            when (msg["role"]) {
                "user" -> "User: ${msg["content"]}"
                "assistant" -> "Assistant: ${msg["content"]}"
                "system" -> "System: ${msg["content"]}"
                else -> ""
            }
        }
        
        return """
            $systemPrompt
            
            Conversation History:
            $historyText
            
            User: $userMessage
            Assistant:
        """.trimIndent()
    }
}
