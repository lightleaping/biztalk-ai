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
        maxRetries: Int = 3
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
                - Every stage has exactly 3 always-available core choices. In one of stages 3-5,
                  add one additional fourth choice object with "isHidden": true.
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
            - Character name exception (strict): every `character.name` MUST be a natural Latin-alphabet
              English or global business name such as Alex Morgan, Sarah Chen, or Daniel Lee. Never use Hangul in a character name.
            - Character count: instant and fixed scenarios normally use 1 character and may use 2 when the
              situation naturally requires it. Story/game scenarios should use 2-3 distinct characters.
            - Learning content rule (strict): character messages, user choices, key phrases and
              hidden dialogue responses MUST be natural English because these are the material being learned.
            - Do not use an English product/game title such as "Career Progression Game".
            - Audience level: $difficulty
            - Communication goal: Business communication practice
            - Topic: $topic
            - Generate EXACTLY 5 distinct, sequential stages. Do not return fewer or more.
            - Every stage must advance the situation based on a different business objective.
            - Every stage must contain a unique character message and EXACTLY 3 context-specific core choices.
              A game stage may contain one additional hidden bonus choice, for a maximum of 4 choices.
            - The three choices must deliberately represent three different qualities:
              1) `best`: professional, goal-oriented, empathetic and aligned with the character personality;
              2) `acceptable`: relevant but incomplete, vague, passive or less effective;
              3) `poor`: context-ignoring, impolite, evasive, overly pushy or harmful to the business goal.
            - This is an English-learning exercise, NOT a common-sense politeness quiz. All three choices must
              initially look plausible and address the same immediate intent. Do not reveal quality through
              obviously rude words, absurd claims, joke answers, visibly different length, or an unrelated topic.
            - Build each stage around one explicit `learningFocus` containing `contextCriterionKo`,
              `grammarPointKo`, `toneCriterionKo`, and `businessGoalKo`.
            - Use a minimal contrast whenever possible: modal strength (could/would/must), tense or conditional,
              article/preposition/collocation, directness, hedging, ownership, specificity, or cultural register.
            - Rotate the decisive distinction between stages. At least one stage must hinge primarily on grammar,
              one on context/business purpose, one on tone/register, and one on natural collocation.
            - The acceptable choice must be grammatically usable but less precise/effective, OR contextually useful
              with a subtle language weakness. The poor choice must be a realistic learner error, not nonsense.
            - Give every choice `quality`, `score`, `rationaleKo`, `criterionResults`, `errorType`,
              `betterExpression`, and `impact.likability`. The Korean rationale must name the exact English word,
              grammar pattern, contextual clue, or tone difference that determined the score.
            - Score bands are strict: best 85-100, acceptable 55-79, poor 15-49. Do not use boundary-equal scores.
            - Vary the displayed order of best, acceptable and poor choices between stages.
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
                        "learningFocus": {
                            "contextCriterionKo": "상대가 일정 위험을 물었으므로 지연을 인정하고 다음 행동을 제시해야 함",
                            "grammarPointKo": "정중한 제안의 would/could와 확정 약속의 will 구분",
                            "toneCriterionKo": "책임 회피 없이 차분하고 구체적인 어조",
                            "businessGoalKo": "신뢰를 유지하면서 복구 일정에 합의"
                        },
                        "choices": [
                            {
                                "id": "choice_1",
                                "text": "Choice text (MUST be natural business English appropriate for the situation)",
                                "quality": "best",
                                "score": 90,
                                "rationaleKo": "상대의 우려를 인정하고 구체적인 다음 행동을 제안해 목표 달성에 효과적입니다.",
                                "criterionResults": {
                                    "context": "pass",
                                    "grammar": "pass",
                                    "tone": "pass",
                                    "businessGoal": "pass"
                                },
                                "errorType": "none",
                                "betterExpression": "",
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
            
            CRITICAL: All stages must contain exactly three realistic learning choices.
            The best choice should be professional and effective, the acceptable choice should be relevant
            but noticeably incomplete, and the poor choice should be a plausible workplace mistake whose
            weakness follows from the current context. Keep all three as natural English sentences.

            Do not create a set that can be solved merely by choosing the nicest sentence. A learner should need
            to read the character's exact request and understand the stage's English point. For example, distinguish
            "I will send the revised figures by 3 p.m." from "I would send..." when a firm commitment is required,
            or distinguish "Could you clarify which metric concerns you?" from a vague promise. Keep the distinction
            teachable and record it precisely in rationaleKo and criterionResults.
            
            Example of GOOD choices for a business meeting:
            - "I'd like to discuss the budget allocation for Q2."
            - "Could we schedule a follow-up meeting to review the proposal?"
            - "I appreciate your input. Let me share my perspective on this."
            
            Example quality contrast (all plausible at first glance):
            - best: "I understand the concern. I'll send a revised timeline with two recovery options by 3 p.m."
            - acceptable: "I understand the concern. We'll try to send an updated timeline soon."
            - poor: "I understood the concern. I would send an updated timeline by 3 p.m."
              Here the poor option is not rude; past `understood` and hypothetical `would send` fail to make the
              present acknowledgement and firm commitment required by the context.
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
        
        // 5단계 시나리오는 선택지별 문법·맥락·어조 근거까지 포함한다. 3,000 토큰에서는
        // JSON 마지막 부분이 반복적으로 잘렸으므로 완결된 학습 데이터를 우선한다.
        val requestMaxTokens = if (prompt.contains("Generate EXACTLY 5 distinct")) 6000 else maxTokens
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
            "response_format" to mapOf("type" to "json_object"),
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
                val normalizedResponse = ensureGameHiddenChoice(jsonResponse)
                // 필수 필드 검증
                if (validateScenarioSchema(normalizedResponse)) {
                    shuffleScenarioChoices(normalizedResponse)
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

    private fun ensureGameHiddenChoice(scenario: Map<String, Any>): Map<String, Any> {
        if (scenario["scenarioType"]?.toString() != "game") return scenario
        val rawStages = scenario["stages"] as? List<*> ?: return scenario
        val alreadyHasHidden = rawStages
            .mapNotNull { it as? Map<*, *> }
            .flatMap { (it["choices"] as? List<*>) ?: emptyList<Any>() }
            .mapNotNull { it as? Map<*, *> }
            .any { it["isHidden"] == true }
        if (alreadyHasHidden) return scenario

        val stages = rawStages.mapIndexed stageLoop@ { stageIndex, rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@stageLoop rawStage
            val normalizedStage = stage.entries.associate { it.key.toString() to it.value }
            if (stageIndex != 2) return@stageLoop normalizedStage
            val rawChoices = stage["choices"] as? List<*> ?: return@stageLoop normalizedStage
            val source = rawChoices.mapNotNull { it as? Map<*, *> }.firstOrNull {
                it["quality"]?.toString() in setOf("acceptable", "poor") &&
                    !it["betterExpression"]?.toString().isNullOrBlank()
            } ?: return@stageLoop normalizedStage
            val normalizedSource = source.entries.associate { it.key.toString() to it.value }
            val hiddenChoice = normalizedSource + mapOf(
                "id" to "${source["id"] ?: "choice"}_hidden",
                "text" to source["betterExpression"].toString(),
                "quality" to "best",
                "score" to 90,
                "rationaleKo" to "앞선 관계에서 쌓은 신뢰를 활용하면서 현재 업무 목표에 맞는 정확한 표현을 사용한 보너스 선택지입니다.",
                "criterionResults" to mapOf("context" to "pass", "grammar" to "pass", "tone" to "pass", "businessGoal" to "pass"),
                "errorType" to "none",
                "betterExpression" to "",
                "impact" to mapOf("likability" to 7, "keyPhrase" to true),
                "isHidden" to true,
                "unlockCondition" to "high_likability",
                "conditionDescription" to "호감도 70 초과 시 해제"
            )
            normalizedStage + mapOf("choices" to rawChoices + hiddenChoice)
        }
        return scenario + mapOf("stages" to stages)
    }

    private fun shuffleScenarioChoices(scenario: Map<String, Any>): Map<String, Any> {
        // 모델이 매번 best -> acceptable -> poor 순으로 응답하더라도 사용자가
        // 위치만 외울 수 없도록 서버에서 재배치한다. 시작 위치는 생성마다
        // 달라지고, 단계별로 한 칸씩 회전하므로 최적 선택지 위치도 반드시 바뀐다.
        val rotationSeed = kotlin.random.Random.nextInt(3)
        val qualityRank = mapOf("best" to 0, "acceptable" to 1, "poor" to 2)
        val stages = (scenario["stages"] as? List<*>)?.mapIndexed { stageIndex, rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@mapIndexed rawStage
            val choices = (stage["choices"] as? List<*>)
                ?.sortedBy { choice ->
                    val quality = (choice as? Map<*, *>)?.get("quality")?.toString()
                    qualityRank[quality] ?: Int.MAX_VALUE
                }
                ?: emptyList<Any>()
            val rotation = (rotationSeed + stageIndex) % choices.size
            val rotatedChoices = choices.drop(rotation) + choices.take(rotation)
            stage.entries.associate { it.key.toString() to it.value } + mapOf("choices" to rotatedChoices)
        } ?: emptyList<Any>()
        return scenario + mapOf("stages" to stages)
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
        val characterNamesAreEnglish = characters.all { character ->
            val name = (character as? Map<*, *>)?.get("name")?.toString()?.trim().orEmpty()
            name.isNotEmpty() && name.any { it in 'A'..'Z' || it in 'a'..'z' } && name.none { it in '\uAC00'..'\uD7A3' }
        }
        if (!characterNamesAreEnglish) {
            println("❌ 캐릭터 이름은 영문 이름이어야 함")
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
            val learningFocus = stage["learningFocus"] as? Map<*, *>
            val focusValid = listOf("contextCriterionKo", "grammarPointKo", "toneCriterionKo", "businessGoalKo")
                .all { key -> hasKoreanText(learningFocus?.get(key)?.toString().orEmpty()) }
            val coreChoiceCount = choices?.count { (it as? Map<*, *>)?.get("isHidden") != true }
            val choiceCountValid = if (json["scenarioType"] == "game") choices != null && choices.size in 3..4 else choices?.size == 3
            message?.isNotBlank() == true && coreChoiceCount == 3 && choiceCountValid && focusValid
        }
        if (!validStages) {
            println("❌ 모든 stage에는 학습 기준, 고유 대사와 정확히 3개 선택지가 필요함")
            return false
        }

        val qualitySetsValid = stages.all { rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@all false
            val choices = stage["choices"] as? List<*> ?: return@all false
            val qualities = choices.filter { (it as? Map<*, *>)?.get("isHidden") != true }
                .mapNotNull { (it as? Map<*, *>)?.get("quality")?.toString()?.lowercase() }.toSet()
            qualities == setOf("best", "acceptable", "poor")
        }
        if (!qualitySetsValid) {
            println("❌ 각 stage 선택지는 best, acceptable, poor 품질을 하나씩 포함해야 함")
            return false
        }

        val choiceDetailsValid = stages.all stageLoop@ { rawStage ->
            val stage = rawStage as? Map<*, *> ?: return@stageLoop false
            val choices = stage["choices"] as? List<*> ?: return@stageLoop false
            val texts = choices.mapNotNull { (it as? Map<*, *>)?.get("text")?.toString()?.trim() }
            texts.size in 3..4 && texts.distinct().size == texts.size && choices.all choiceLoop@ { rawChoice ->
                val choice = rawChoice as? Map<*, *> ?: return@choiceLoop false
                val score = (choice["score"] as? Number)?.toInt() ?: return@choiceLoop false
                val quality = choice["quality"]?.toString()?.lowercase() ?: return@choiceLoop false
                val rationale = choice["rationaleKo"]?.toString().orEmpty()
                val criterionResults = choice["criterionResults"] as? Map<*, *> ?: return@choiceLoop false
                val criteriaValid = listOf("context", "grammar", "tone", "businessGoal").all { key ->
                    criterionResults[key]?.toString()?.lowercase() in setOf("pass", "partial", "fail")
                }
                val errorType = choice["errorType"]?.toString().orEmpty()
                val betterExpression = choice["betterExpression"]?.toString()
                val impact = choice["impact"] as? Map<*, *> ?: return@choiceLoop false
                val scoreInBand = when (quality) {
                    "best" -> score in 85..100
                    "acceptable" -> score in 55..79
                    "poor" -> score in 15..49
                    else -> false
                }
                scoreInBand && rationale.length >= 20 && hasKoreanText(rationale) && criteriaValid &&
                    errorType.isNotBlank() && betterExpression != null && impact["likability"] is Number
            }
        }
        if (!choiceDetailsValid) {
            println("❌ 선택지에는 점수 구간, 세부 평가 기준, 한국어 근거와 개선 표현이 필요함")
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

    private fun hasKoreanText(value: String): Boolean = Regex("[가-힣]").containsMatchIn(value)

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
