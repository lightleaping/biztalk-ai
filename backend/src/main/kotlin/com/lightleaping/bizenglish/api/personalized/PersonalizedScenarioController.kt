package com.lightleaping.bizenglish.api.personalized

import com.lightleaping.bizenglish.application.ai.AiService
import com.lightleaping.bizenglish.application.badge.BadgeService
import com.lightleaping.bizenglish.domain.PersonalizedProfileRepository
import com.lightleaping.bizenglish.domain.PerformanceDataRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/personalized")
class PersonalizedScenarioController(
    private val aiService: AiService,
    private val profileRepository: PersonalizedProfileRepository,
    private val performanceRepository: PerformanceDataRepository,
    private val scenarioSessionService: com.lightleaping.bizenglish.application.scenario.ScenarioSessionService,
    private val characterService: com.lightleaping.bizenglish.application.service.CharacterService,
    private val badgeService: BadgeService
) {

    @PostMapping("/scenarios")
    fun generatePersonalizedScenarios(@RequestBody request: PersonalizedScenarioRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId) ?: createDefaultProfile(request.userId)

            val performanceHistory = performanceRepository.findByUserIdOrderByCompletedAtDesc(request.userId)
            val recentPerformance = performanceHistory.take(10)

            val personalizedScenarios = generateScenariosWithAI(profile, recentPerformance, request)
            if (personalizedScenarios.any { it["isFallback"] == true }) {
                return aiUnavailableResponse()
            }
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "scenarios" to personalizedScenarios,
                "personalizationFactors" to mapOf(
                    "userLevel" to profile.level,
                    "weakAreas" to profile.weakAreas,
                    "interests" to profile.interests,
                    "businessRole" to profile.businessRole
                )
            ))
        } catch (e: Exception) {
            println("Personalized scenario generation error: ${e.message}")
            ResponseEntity.status(502).body(mapOf("success" to false, "error" to "AI 시나리오를 완성하지 못했습니다. 잠시 후 다시 시도해 주세요."))
        }
    }

    @PostMapping("/scenarios/instant")
    fun generateInstantScenario(@RequestBody request: InstantScenarioRequest): ResponseEntity<Any> {
        val topic = request.topic?.trim()?.takeIf { it.isNotBlank() }
            ?: "A project status meeting"
        
        return try {
            // 사용자 프로필이 없어도 기본 프로필로 생성 가능하도록 수정
            val userId = request.userId?.toLong() ?: 1L
            val profile = profileRepository.findByUserId(userId) ?: createDefaultProfile(userId)
            
            val scenario = generateInstantScenarioWithAI(profile, topic)
            if (scenario["isFallback"] == true) {
                return aiUnavailableResponse()
            }
            
            // AI가 생성한 시나리오의 첫 번째 스테이지에서 선택지 추출
            val firstStage = (scenario["stages"] as? List<Map<String, Any>>)?.firstOrNull()
                ?: throw IllegalArgumentException("OpenAI 응답에 첫 단계가 없습니다.")
            val firstStageChoices = firstStage?.get("choices") as? List<*> ?: emptyList<Any>()
            
            // 선택지를 문자열 배열로 변환 (객체인 경우 text 필드 추출)
            val hints: List<String> = firstStageChoices.mapNotNull { choice ->
                when (choice) {
                    is Map<*, *> -> (choice["text"] as? String) ?: (choice["label"] as? String)
                    is String -> choice
                    else -> null
                }
            }.filter { it.isNotBlank() }
            
            val finalHints = hints.takeIf { it.isNotEmpty() }
                ?: throw IllegalArgumentException("OpenAI 응답에 답변 선택지가 없습니다.")
            val openingText = (firstStage["message"] as? String)?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("OpenAI 응답에 첫 대사가 없습니다.")
            val speakerName = ((scenario["characters"] as? List<Map<String, Any>>)?.firstOrNull()?.get("name") as? String)
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalArgumentException("OpenAI 응답에 등장인물이 없습니다.")
            val keyPhrases = (firstStage["keyPhrases"] as? List<String>)?.filter { it.isNotBlank() } ?: emptyList()
            
            val openingMap: Map<String, Any> = mapOf(
                "speaker" to speakerName,
                "text" to openingText,
                "hints" to finalHints,
                "keyPhrases" to keyPhrases
            )
            
            // 실제 세션 생성 (데이터베이스에 저장하여 processStageInteraction에서 사용 가능하도록)
            // level을 문자열로 변환 (1 -> "beginner", 2 -> "intermediate", 3 -> "advanced" 등)
            val levelMap = mapOf(1 to "beginner", 2 to "intermediate", 3 to "advanced", 4 to "expert")
            val levelString = levelMap[profile.level] ?: "intermediate"
            
            val userProfile = mapOf(
                "level" to levelString,
                "businessRole" to profile.businessRole,
                "industry" to profile.industry,
                "weakAreas" to profile.weakAreas,
                "interests" to profile.interests,
                "preferredDifficulty" to profile.preferredDifficulty,
                "sessionLength" to profile.sessionLength
            )
            
            // 생성된 시나리오를 사용하여 세션 생성
            val sessionResult = scenarioSessionService.startScenarioSession(
                userId = userId,
                scenarioType = "instant",
                topic = topic,
                difficulty = request.difficulty ?: profile.preferredDifficulty,
                userProfile = userProfile,
                existingScenario = scenario // 생성된 시나리오 전달
            )
            
            val realSessionId = sessionResult["sessionId"] as String
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sessionId" to realSessionId, // 실제 세션 ID 사용
                "opening" to openingMap,
                "scenario" to scenario,
                "scenarioType" to "instant",
                "isTemporary" to false, // 실제 세션이므로 temporary가 아님
                "personalizedFor" to mapOf(
                    "userId" to profile.userId,
                    "businessRole" to profile.businessRole,
                    "industry" to profile.industry,
                    "interests" to profile.interests
                )
            ))
        } catch (e: IllegalStateException) {
            val isAuthenticationError = generateSequence<Throwable>(e) { it.cause }
                .any { it.message?.contains("OpenAI 401") == true }
            println("❌ Instant scenario ${if (isAuthenticationError) "auth" else "format"} error: ${e.message}")
            ResponseEntity.status(502).body(
                if (isAuthenticationError) mapOf(
                    "success" to false,
                    "error" to "OpenAI 인증 오류: API 키를 확인해주세요.",
                    "errorType" to "AUTH_ERROR",
                    "retryable" to false
                ) else mapOf(
                    "success" to false,
                    "error" to "AI 응답 형식이 완성되지 않았습니다. 다시 시도해주세요.",
                    "errorType" to "INVALID_AI_RESPONSE",
                    "retryable" to true
                )
            )
        } catch (e: java.util.concurrent.TimeoutException) {
            // OpenAI 타임아웃
            println("⏰ Instant scenario timeout: ${e.message}")
            ResponseEntity.status(504).body(mapOf(
                "success" to false,
                "error" to "OpenAI 응답 지연(타임아웃) - 잠시 후 다시 시도해주세요",
                "errorType" to "TIMEOUT",
                "retryable" to true
            ))
        } catch (e: java.net.ConnectException) {
            // 네트워크 연결 오류
            println("🌐 Instant scenario network error: ${e.message}")
            ResponseEntity.status(503).body(mapOf(
                "success" to false,
                "error" to "네트워크 연결 오류 - 인터넷 연결을 확인해주세요",
                "errorType" to "NETWORK_ERROR",
                "retryable" to true
            ))
        } catch (e: Exception) {
            println("💥 Instant scenario generation error: ${e.message}")
            ResponseEntity.status(500).body(mapOf(
                "success" to false,
                "error" to "시나리오를 생성하지 못했습니다. 잠시 후 다시 시도해 주세요.",
                "errorType" to "GENERAL_ERROR",
                "retryable" to true
            ))
        }
    }

    @PostMapping("/scenarios/fixed")
    fun generateFixedScenario(@RequestBody request: FixedScenarioRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId) ?: createDefaultProfile(request.userId)

            val scenario = generateFixedScenarioWithAI(profile, request)
            if (scenario["isFallback"] == true) {
                return aiUnavailableResponse()
            }
            val sessionResult = scenarioSessionService.startScenarioSession(
                userId = profile.userId,
                scenarioType = "fixed",
                topic = request.topic,
                difficulty = request.difficulty ?: profile.preferredDifficulty,
                userProfile = profileAsMap(profile),
                existingScenario = scenario
            )
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sessionId" to sessionResult["sessionId"],
                "scenario" to scenario,
                "scenarioType" to "fixed",
                "isPersistent" to true,
                "topicMaintained" to request.topic,
                "personalizedFor" to mapOf(
                    "userId" to profile.userId,
                    "businessRole" to profile.businessRole,
                    "industry" to profile.industry
                )
            ))
        } catch (e: Exception) {
            println("Fixed scenario generation error: ${e.message}")
            ResponseEntity.status(502).body(mapOf("success" to false, "error" to "선택한 주제의 시나리오를 완성하지 못했습니다. 다시 시도해 주세요."))
        }
    }

    @PostMapping("/scenarios/game-stages")
    fun generateGameStages(@RequestBody request: GameStageRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId) ?: createDefaultProfile(request.userId)

            val gameStages = generateGameScenarioWithAI(profile, request)
            if (gameStages["isFallback"] == true) {
                return aiUnavailableResponse()
            }
            val sessionResult = scenarioSessionService.startScenarioSession(
                userId = profile.userId,
                scenarioType = "game",
                topic = "Career story mode with progressive workplace challenges",
                difficulty = profile.preferredDifficulty,
                userProfile = profileAsMap(profile),
                existingScenario = gameStages
            )
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sessionId" to sessionResult["sessionId"],
                "scenario" to gameStages
            ))
        } catch (e: Exception) {
            println("Game stage generation error: ${e.message}")
            ResponseEntity.status(502).body(mapOf("success" to false, "error" to "스토리를 완성하지 못했습니다. 잠시 후 다시 시도해 주세요."))
        }
    }

    private fun profileAsMap(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): Map<String, Any> = mapOf(
        "level" to profile.level,
        "businessRole" to profile.businessRole,
        "industry" to profile.industry,
        "workExperience" to profile.workExperience,
        "nativeLanguage" to profile.nativeLanguage,
        "learningStyle" to profile.learningStyle,
        "weakAreas" to profile.weakAreas,
        "interests" to profile.interests,
        "preferredDifficulty" to profile.preferredDifficulty,
        "sessionLength" to profile.sessionLength
    )

    private fun aiUnavailableResponse(): ResponseEntity<Any> = ResponseEntity.status(503).body(
        mapOf(
            "success" to false,
            "error" to "OpenAI API 사용 한도 또는 크레딧을 확인해 주세요. AI 생성에 실패하여 정적 대체 콘텐츠는 제공하지 않습니다.",
            "errorType" to "OPENAI_UNAVAILABLE",
            "retryable" to true
        )
    )

    @PostMapping("/feedback/advanced")
    fun generateAdvancedFeedback(@RequestBody request: AdvancedFeedbackRequest): ResponseEntity<Any> {
        return try {
            // 프로필 없으면 자동 생성 (즉석 시나리오에서 바로 시작 가능하도록)
            val profile = profileRepository.findByUserId(request.userId) ?: run {
                println("⚠️ 프로필 없음 - 기본 프로필 자동 생성: userId=${request.userId}")
                createDefaultProfile(request.userId)
            }

            val userProfileMap = mapOf(
                "businessRole" to profile.businessRole,
                "industry" to profile.industry,
                "workExperience" to profile.workExperience,
                "nativeLanguage" to profile.nativeLanguage,
                "learningStyle" to profile.learningStyle,
                "weakAreas" to profile.weakAreas,
                "interests" to profile.interests,
                "preferredDifficulty" to profile.preferredDifficulty,
                "sessionLength" to profile.sessionLength
            )

            val feedback = aiService.generateFeedback(
                userResponse = request.userResponse,
                context = request.context,
                scenarioType = request.scenarioType,
                difficulty = request.difficulty,
                userProfile = userProfileMap,
                characterLikability = request.characterLikability,
                inputMethod = request.inputMethod,
                keyPhrasesUsed = request.keyPhrasesUsed
            )
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "feedback" to feedback
            ))
        } catch (e: Exception) {
            println("Advanced feedback generation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/characters/interact")
    fun interactWithCharacter(@RequestBody request: CharacterInteractionRequest): ResponseEntity<Any> {
        return try {
            // 신규 게스트도 시나리오 화면을 먼저 거치지 않고 캐릭터 채팅을 시작할 수 있어야 한다.
            val profile = profileRepository.findByUserId(request.userId) ?: createDefaultProfile(request.userId)

            val resolvedCharacterId = request.characterId ?: characterService.findCharacterByName(request.characterName)?.id
            val interactionContext = resolvedCharacterId?.let {
                characterService.getInteractionContext(request.userId, it)
            } ?: emptyMap()
            val interaction = generateCharacterInteraction(profile, request, interactionContext).toMutableMap()
            val delta = (interaction["likabilityChange"] as? Number)?.toDouble() ?: 0.0
            if (resolvedCharacterId != null) {
                val relationship = characterService.updateLikability(request.userId, resolvedCharacterId, delta)
                interaction["characterId"] = resolvedCharacterId
                interaction["newLikability"] = relationship.likabilityScore.toInt()
                interaction["relationshipStatus"] = relationship.relationshipLevel
                badgeService.checkAndAwardBadges(
                    userId = request.userId,
                    eventType = "character_interaction",
                    eventData = mapOf(
                        "userId" to request.userId,
                        "characterId" to resolvedCharacterId,
                        "likability" to relationship.likabilityScore.toInt(),
                        "likabilityChange" to delta.toInt(),
                        "context" to request.context
                    )
                )
            }
            request.sessionId?.takeIf { it.isNotBlank() }?.let { sessionId ->
                scenarioSessionService.updateCharacterAfterFollowUp(
                    sessionId = sessionId,
                    userId = request.userId,
                    characterKey = request.characterKey ?: resolvedCharacterId?.toString() ?: request.characterName,
                    likability = ((interaction["newLikability"] as? Number)?.toInt()
                        ?: (request.characterLikability + delta.toInt())).coerceIn(0, 100),
                    relationshipStatus = interaction["relationshipStatus"]?.toString() ?: "업무 관계",
                    changeReason = interaction["changeReason"]?.toString() ?: "후속 대화 내용이 관계에 반영되었습니다."
                )
            }
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "interaction" to interaction
            ))
        } catch (e: Exception) {
            println("Character interaction error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/scenarios/share")
    fun shareScenario(@RequestBody request: ShareScenarioRequest): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(request.userId)
            if (profile == null) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User profile not found"))
            }

            val sharedScenario = generateShareableScenario(profile, request)
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "sharedScenario" to sharedScenario,
                "shareUrl" to "https://biz-english.com/scenario/${sharedScenario["id"]}",
                "shareCode" to generateShareCode(sharedScenario)
            ))
        } catch (e: Exception) {
            println("Scenario sharing error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun generateCharacterInteraction(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: CharacterInteractionRequest,
        interactionContext: Map<String, Any?> = emptyMap()
    ): Map<String, Any> {
        val userProfileMap = mapOf(
            "businessRole" to profile.businessRole,
            "industry" to profile.industry,
            "workExperience" to profile.workExperience,
            "nativeLanguage" to profile.nativeLanguage,
            "learningStyle" to profile.learningStyle,
            "weakAreas" to profile.weakAreas,
            "interests" to profile.interests,
            "preferredDifficulty" to profile.preferredDifficulty,
            "sessionLength" to profile.sessionLength
        )

        val storedLikability = (interactionContext["currentLikability"] as? Number)?.toInt()
            ?: request.characterLikability
        val evaluationContext = """
            ${request.characterName} (${request.characterRole}): ${request.context}
            Persistent character profile: $interactionContext
            Evaluate relationship change according to this specific personality. Reward situationally
            appropriate English, empathy, professionalism, honesty, and respected boundaries only when
            that character values them. Directness, humor, emotional support, and repeated contact must
            have different effects according to the stored traits. Treat messages within one active
            conversation as normal turns; use minutesSinceLastContact only for actual contact-frequency
            sensitivity. Keep likabilityChange within -8..8 and avoid rewarding empty flattery.
        """.trimIndent()

        val response = aiService.generateFeedback(
            userResponse = request.userMessage,
            context = evaluationContext,
            scenarioType = "character",
            difficulty = profile.preferredDifficulty,
            userProfile = userProfileMap,
            characterLikability = storedLikability,
            inputMethod = request.inputMethod
        )
        val reaction = response["characterReactions"] as? Map<*, *> ?: emptyMap<String, Any>()
        val dialogue = response["characterDialogue"] as? Map<*, *> ?: emptyMap<String, Any>()
        val change = (reaction["likabilityChange"] as? Number)?.toInt() ?: 0
        val normalizedMessage = request.userMessage.trim().lowercase()
        val clearlyHostile = listOf("shut up", "stupid", "useless", "hate", "idiot", "whatever").any { normalizedMessage.contains(it) }
        val politeOrNeutral = listOf("hello", "hi", "how are you", "thank", "please", "nice to", "glad to").any { normalizedMessage.contains(it) }
        // 짧고 정상적인 인사·응답을 모델의 흔들림만으로 감점하지 않는다.
        val boundedChange = if (change < 0 && politeOrNeutral && !clearlyHostile) 0 else change.coerceIn(-8, 8)
        val newLikability = (storedLikability + boundedChange).coerceIn(0, 100)
        return mapOf(
            "characterResponse" to (dialogue["response"] ?: throw IllegalStateException("OpenAI 캐릭터 응답이 없습니다.")),
            "likabilityChange" to boundedChange,
            "changeReason" to (reaction["feedback"] ?: reaction["reason"] ?: if (boundedChange == 0) "관계에 큰 변화가 없는 자연스러운 대화였습니다." else "캐릭터의 성격과 대화 맥락을 기준으로 반영되었습니다."),
            "newLikability" to newLikability,
            "attitude" to (dialogue["attitude"] ?: "neutral"),
            "relationshipStatus" to (dialogue["relationshipStatus"] ?: "neutral"),
            "futureImplications" to (dialogue["futureImplications"] ?: ""),
            "correction" to (response["correction"] ?: mapOf("hasCorrection" to false)),
            "conversationStatus" to (response["conversationStatus"] ?: mapOf("shouldEnd" to false, "endReason" to "none", "endMessage" to ""))
        )
    }

    private fun generateShareableScenario(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: ShareScenarioRequest
    ): Map<String, Any> {
        return mapOf(
            "id" to "shared_${System.currentTimeMillis()}",
            "title" to request.scenarioTitle,
            "description" to request.scenarioDescription,
            "scenarioType" to request.scenarioType,
            "difficulty" to request.difficulty,
            "estimatedDuration" to request.estimatedDuration,
            "characters" to request.characters,
            "stages" to request.stages,
            "sharedBy" to mapOf(
                "userId" to profile.userId,
                "businessRole" to profile.businessRole,
                "industry" to profile.industry
            ),
            "shareSettings" to mapOf(
                "isPublic" to request.isPublic,
                "allowComments" to request.allowComments,
                "allowReplay" to request.allowReplay
            ),
            "createdAt" to java.time.LocalDateTime.now(),
            "shareCount" to 0,
            "likeCount" to 0
        )
    }

    private fun generateShareCode(scenario: Map<String, Any>): String {
        val scenarioId = scenario["id"] as String
        return "BE-${scenarioId.substringAfter("shared_").take(8).uppercase()}"
    }

    private fun parseCharacterInteractionResponse(response: String): Map<String, Any> {
        return try {
            val jsonNode = com.fasterxml.jackson.databind.ObjectMapper().readTree(response as String)
            mapOf(
                "characterResponse" to (jsonNode.get("characterResponse")?.asText() ?: "Thank you for your message."),
                "likabilityChange" to (jsonNode.get("likabilityChange")?.asInt() ?: 0),
                "newLikability" to (jsonNode.get("newLikability")?.asInt() ?: 70),
                "attitude" to (jsonNode.get("attitude")?.asText() ?: "neutral"),
                "correction" to (jsonNode.get("correction")?.let { 
                    com.fasterxml.jackson.databind.ObjectMapper().convertValue(it, Map::class.java) 
                } ?: mapOf("hasCorrection" to false)),
                "relationshipStatus" to (jsonNode.get("relationshipStatus")?.asText() ?: "neutral"),
                "futureImplications" to (jsonNode.get("futureImplications")?.asText() ?: "No significant impact"),
                "conversationStatus" to (jsonNode.get("conversationStatus")?.let { 
                    com.fasterxml.jackson.databind.ObjectMapper().convertValue(it, Map::class.java) 
                } ?: mapOf("shouldEnd" to false, "endReason" to "none", "endMessage" to ""))
            )
        } catch (e: Exception) {
            mapOf(
                "characterResponse" to "Thank you for your message.",
                "likabilityChange" to 0,
                "newLikability" to 70,
                "attitude" to "neutral",
                "correction" to mapOf("hasCorrection" to false),
                "relationshipStatus" to "neutral",
                "futureImplications" to "No significant impact",
                "conversationStatus" to mapOf("shouldEnd" to false, "endReason" to "none", "endMessage" to "")
            )
        }
    }

    private fun generateScenariosWithAI(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>,
        request: PersonalizedScenarioRequest
    ): List<Map<String, Any>> {
        val prompt = buildPersonalizedScenarioPrompt(profile, performanceHistory, request)
        
        val userProfileMap = mapOf(
            "businessRole" to profile.businessRole,
            "industry" to profile.industry,
            "workExperience" to profile.workExperience,
            "nativeLanguage" to profile.nativeLanguage,
            "learningStyle" to profile.learningStyle,
            "weakAreas" to profile.weakAreas,
            "interests" to profile.interests,
            "preferredDifficulty" to profile.preferredDifficulty,
            "sessionLength" to profile.sessionLength
        )
        
        val aiResponse = aiService.generateScenario(
            topic = request.topic ?: "Business Communication",
            difficulty = request.difficulty ?: profile.preferredDifficulty,
            scenarioType = request.scenarioType ?: "meeting",
            userLevel = profile.level.toString(),
            userProfile = userProfileMap
        )
        
        return parsePersonalizedScenarios(aiResponse, profile)
    }

    private fun generateInstantScenarioWithAI(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        topic: String
    ): Map<String, Any> {
        println("🎯 Instant 시나리오 생성 시작: topic=$topic")
        
        val userProfileMap = mapOf(
            "businessRole" to profile.businessRole,
            "industry" to profile.industry,
            "workExperience" to profile.workExperience,
            "nativeLanguage" to profile.nativeLanguage,
            "learningStyle" to profile.learningStyle,
            "weakAreas" to profile.weakAreas,
            "interests" to profile.interests,
            "preferredDifficulty" to profile.preferredDifficulty,
            "sessionLength" to profile.sessionLength
        )
        
        val aiResponse = aiService.generateScenario(
            topic = topic,
            difficulty = profile.preferredDifficulty,
            scenarioType = "instant",
            userLevel = profile.level.toString(),
            userProfile = userProfileMap
        )
        
        println("🎯 AI 응답 받음: ${aiResponse.keys}")
        return parseInstantScenario(aiResponse, profile)
    }

    private fun generateFixedScenarioWithAI(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: FixedScenarioRequest
    ): Map<String, Any> {
        val prompt = buildFixedScenarioPrompt(profile, request)
        
        val userProfileMap = mapOf(
            "businessRole" to profile.businessRole,
            "industry" to profile.industry,
            "workExperience" to profile.workExperience,
            "nativeLanguage" to profile.nativeLanguage,
            "learningStyle" to profile.learningStyle,
            "weakAreas" to profile.weakAreas,
            "interests" to profile.interests,
            "preferredDifficulty" to profile.preferredDifficulty,
            "sessionLength" to profile.sessionLength
        )
        
        val aiResponse = aiService.generateScenario(
            topic = request.topic,
            difficulty = request.difficulty ?: profile.preferredDifficulty,
            scenarioType = "fixed",
            userLevel = profile.level.toString(),
            userProfile = userProfileMap
        )
        
        return parseFixedScenario(aiResponse, profile, request)
    }

    private fun generateGameScenarioWithAI(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: GameStageRequest
    ): Map<String, Any> {
        val prompt = buildGameStagePrompt(profile, request)
        
        val userProfileMap = mapOf(
            "businessRole" to profile.businessRole,
            "industry" to profile.industry,
            "workExperience" to profile.workExperience,
            "nativeLanguage" to profile.nativeLanguage,
            "learningStyle" to profile.learningStyle,
            "weakAreas" to profile.weakAreas,
            "interests" to profile.interests,
            "preferredDifficulty" to profile.preferredDifficulty,
            "sessionLength" to profile.sessionLength
        )
        
        val aiResponse = aiService.generateScenario(
            topic = "직장 생활 성장 스토리",
            difficulty = profile.preferredDifficulty,
            scenarioType = "game",
            userLevel = profile.level.toString(),
            userProfile = userProfileMap
        )
        
        return parseGameScenario(aiResponse, profile, request)
    }

    private fun buildPersonalizedScenarioPrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        performanceHistory: List<com.lightleaping.bizenglish.domain.PerformanceData>,
        request: PersonalizedScenarioRequest
    ): String {
        val weakAreas = profile.weakAreas.joinToString(", ")
        val interests = profile.interests.joinToString(", ")
        val avgScore = performanceHistory.map { it.score }.average().takeIf { !it.isNaN() } ?: 0.0
        
        return """
            Create personalized business English scenarios for a user with the following profile:
            
            User Profile:
            - Level: ${profile.level}
            - Business Role: ${profile.businessRole}
            - Industry: ${profile.industry}
            - Work Experience: ${profile.workExperience} years
            - Native Language: ${profile.nativeLanguage}
            - Learning Style: ${profile.learningStyle}
            - Preferred Difficulty: ${profile.preferredDifficulty}
            
            Learning Data:
            - Weak Areas: $weakAreas
            - Interests: $interests
            - Average Score: $avgScore
            - Total Sessions: ${profile.totalSessions}
            - Current Streak: ${profile.currentStreak}
            
            Request Details:
            - Topic: ${request.topic ?: "General Business Communication"}
            - Difficulty: ${request.difficulty ?: profile.preferredDifficulty}
            - Scenario Type: ${request.scenarioType ?: "meeting"}
            - Count: ${request.count ?: 3}
            
            Generate ${request.count ?: 3} scenarios that:
            1. Target the user's weak areas for improvement
            2. Match their business role and industry
            3. Are appropriate for their current level
            4. Include their interests to maintain engagement
            5. Progress in difficulty based on their performance history
            
            Return in JSON format with scenarios array containing:
            - id, title, description, difficulty, estimatedDuration
            - characters with personalities matching user preferences
            - stages with realistic business situations
            - learning objectives targeting weak areas
        """.trimIndent()
    }

    private fun buildFixedScenarioPrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: FixedScenarioRequest
    ): String {
        return """
            Create a fixed business English scenario that maintains topic consistency:
            
            Fixed Topic: ${request.topic}
            Difficulty: ${request.difficulty ?: "intermediate"}
            Duration: ${request.duration ?: 10} minutes
            
            Requirements:
            - Topic must remain focused on "${request.topic}" throughout the conversation
            - Guide conversations back to the main topic if user deviates
            - Provide gentle topic corrections and redirections
            - Maintain professional business context
            - Use the same assessment standard for every learner who selects this topic
            
            Generate a complete scenario with:
            - 2-3 characters relevant to the topic
            - 4-5 stages with clear topic progression
            - Topic maintenance mechanisms
            - Professional business communication
            - Learning objectives aligned with the fixed topic
            
            Characters should:
            - Have expertise or interest in "${request.topic}"
            - Guide conversations back to the main topic
            - Provide topic-relevant insights and questions
            - Maintain professional demeanor
            
            Stages should:
            - Progress logically within the topic
            - Include topic reinforcement
            - Provide gentle corrections if off-topic
            - Build knowledge around "${request.topic}"
            - Maintain conversation flow while staying focused
            
            Return as JSON with id, title, description, characters, stages, difficulty, estimatedDuration.
        """.trimIndent()
    }

    private fun buildInstantScenarioPrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: InstantScenarioRequest
    ): String {
        val topic = request.topic ?: getRandomBusinessTopic(profile)
        val businessContext = getBusinessContextForTopic(topic, profile)
        
        return """
            Create an instant business English scenario for:
            
            User: Level ${profile.level}, ${profile.businessRole} in ${profile.industry}
            Topic: $topic
            Business Context: $businessContext
            Difficulty: ${request.difficulty ?: profile.preferredDifficulty}
            Duration: ${request.duration ?: profile.sessionLength} minutes
            
            Focus on:
            - Weak areas: ${profile.weakAreas.joinToString(", ")}
            - Learning style: ${profile.learningStyle}
            - Business context relevant to ${profile.businessRole}
            - Realistic business situations (small talk, meetings, emails, chats, appointments)
            - When the topic calls for it, use a phone call, reservation/booking, purchasing/order, or cart/quote-review flow
            
            Generate a complete scenario with:
            - 2-3 characters (colleagues, clients, business partners)
            - EXACTLY 3-4 stages (conversations) - 적당한 대화 횟수로 자연스러운 진행
            - Natural, flowing conversation with context building
            - Practical business communication
            
            Characters should have:
            - Diverse personalities and communication styles
            - Relevance to the business context
            - Appropriate roles for the situation
            - Native-like English expressions and idioms
            
            Each Stage Structure:
            1. Opening/greeting (introduce, small talk, set context)
            2. Main discussion (explore topic, ask questions, share ideas)
            3. Problem solving or decision making (identify issues, propose solutions, agree on actions)
            4. Closing (summarize, thank, plan next steps)
            
            CRITICAL REQUIREMENTS:
            - Each stage should be a single conversation exchange (character speaks → user chooses → character responds)
            - Conversations should feel natural and realistic
            - Keep conversations concise and focused
            - Include various communication modes: voice-friendly dialogue, written messages, meeting discussions
            - Match the interaction format to the topic. Phone calls need call opening/identity confirmation/closing;
              reservations need availability, date/time and confirmation; orders need item/quantity/price/delivery confirmation;
              cart or quotation reviews need add/remove/change decisions and a final summary before confirmation
            - User can respond via voice (spoken) or text (typed)
            - Provide rich, contextual responses that build on previous exchanges
            
            Return as JSON with:
            {
              "id": "instant_xxx",
              "title": "scenario title",
              "description": "brief description",
              "characters": [...],
              "stages": [
                {
                  "id": "stage_1",
                  "stageNumber": 1,
                  "title": "stage title",
                  "conversationTurns": 20-25,
                  "exchanges": [
                    {"speaker": "character_id", "message": "...", "turnNumber": 1},
                    {"speaker": "user", "prompt": "...", "turnNumber": 2},
                    ...
                  ]
                }
              ],
              "difficulty": "${request.difficulty ?: profile.preferredDifficulty}",
              "estimatedDuration": ${request.duration ?: profile.sessionLength}
            }
        """.trimIndent()
    }

    private fun buildGameStagePrompt(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: GameStageRequest
    ): String {
        return """
            Create game progression stages for a business English learning game with character likability system:
            
            Story Mode Context:
            - Use a shared professional workplace setting rather than the learner's personal profile
            - Completed Stages: ${request.completedStages}
            - Current Progress: ${request.currentProgress}%
            
            Game Features:
            - Character likability affects dialogue and outcomes
            - Multiple business situations (small talk, meetings, emails, chats, appointments, phone calls,
              reservations/bookings, purchasing/orders, and cart or quotation reviews)
            - Context-aware conversations that build on previous interactions
            - Progressive difficulty with meaningful choices
            - Clear story arc leading to appropriate endings
            
            Generate ${request.stageCount ?: 5} stages that:
            1. Progress logically in business complexity
            2. Follow the shared career story and previous player choices
            3. Include character relationships and likability mechanics
            4. Have clear objectives and rewards
            5. Build upon previous learning and conversations
            6. Maintain story coherence while allowing player choices
            7. Lead to appropriate endings based on performance
            
            Each stage should have:
            - Clear title and description
            - Business context and challenges
            - Character interactions with likability impact
            - Learning objectives appropriate to the current story stage
            - Success criteria
            - Multiple choice options affecting character relationships
            - Context from previous stages
            
            Characters should:
            - Have distinct personalities and communication styles
            - React to player choices and build relationships
            - Be relevant to the shared workplace story and their established roles
            - Show likability changes based on interactions
        """.trimIndent()
    }

    private fun parsePersonalizedScenarios(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile
    ): List<Map<String, Any>> {
        val characters = (aiResponse["characters"] as? List<Map<String, Any>>)
            ?.filter { !it["name"].toString().isBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("OpenAI 캐릭터 생성 결과가 비어 있습니다.")
        val stages = (aiResponse["stages"] as? List<Map<String, Any>>)
            ?.filter { !it["message"].toString().isBlank() }
            ?.takeIf { it.size >= 3 }
            ?: throw IllegalStateException("OpenAI 시나리오 단계가 충분하지 않습니다.")
        val title = (aiResponse["title"] as? String)?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("OpenAI 시나리오 제목이 비어 있습니다.")
        return listOf(aiResponse + mapOf(
            "id" to ((aiResponse["id"] as? String)?.takeIf { it.isNotBlank() } ?: "personalized_${System.currentTimeMillis()}"),
            "title" to title,
            "description" to ((aiResponse["description"] as? String)?.takeIf { it.isNotBlank() } ?: title),
            "difficulty" to (aiResponse["difficulty"] ?: profile.preferredDifficulty),
            "estimatedDuration" to (aiResponse["estimatedDuration"] ?: profile.sessionLength),
            "characters" to characters,
            "stages" to stages,
            "provider" to "openai",
            "aiGenerated" to true,
            "isFallback" to (aiResponse["isFallback"] == true),
            "personalizedFor" to mapOf(
                "userId" to profile.userId,
                "level" to profile.level,
                "weakAreas" to profile.weakAreas,
                "interests" to profile.interests
            )
        ))
    }

    private fun parseInstantScenario(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile
    ): Map<String, Any> {
        println("🎯 parseInstantScenario 호출됨: AI 응답 키=${aiResponse.keys}")
        
        // AI 응답에서 실제 데이터 추출 - OpenAI가 생성한 실제 시나리오 사용
        val scenarioId = aiResponse["id"] as? String ?: "instant_${System.currentTimeMillis()}"
        val title = aiResponse["title"] as? String ?: "AI Generated: ${profile.businessRole} Practice"
        val description = aiResponse["description"] as? String ?: "AI-generated scenario for ${profile.businessRole}"
        val difficulty = aiResponse["difficulty"] as? String ?: profile.preferredDifficulty
        val estimatedDuration = aiResponse["estimatedDuration"] as? Int ?: profile.sessionLength
        
        // AI가 생성한 캐릭터와 스테이지 사용
        val characters = (aiResponse["characters"] as? List<Map<String, Any>>)
            ?.filter { !it["name"].toString().isBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("OpenAI 캐릭터 생성 결과가 비어 있습니다. 다시 생성해 주세요.")
        val stages = (aiResponse["stages"] as? List<Map<String, Any>>)
            ?.filter { !it["message"].toString().isBlank() }
            ?.takeIf { it.size >= 3 }
            ?: throw IllegalStateException("OpenAI 시나리오 단계가 충분하지 않습니다. 다시 생성해 주세요.")
        
        println("🎯 AI 데이터 사용: title=$title, characters=${characters.size}, stages=${stages.size}")
        
        return mapOf(
            "id" to scenarioId,
            "title" to title,
            "description" to description,
            "difficulty" to difficulty,
            "estimatedDuration" to estimatedDuration,
            "scenarioType" to "instant",
            "mode" to "chat", // 프론트엔드가 대화형 UI로 처리하도록 지시
            "provider" to "openai", // OpenAI 사용 명시
            "characterSystem" to "ai_generated_dynamic",
            "characters" to characters,
            "stages" to stages,
            "aiGenerated" to true,
            "aiGeneratedCharacters" to true,
            "personalized" to true,
            "conversationCount" to stages.size,
            "isPersistent" to false,
            "topicMaintenance" to false,
            "useMock" to false,
            "isFallback" to (aiResponse["isFallback"] == true)
        )
    }

    private fun generateAdditionalStages(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        characters: List<Map<String, Any>>,
        currentStageCount: Int
    ): List<Map<String, Any>> {
        val additionalStages = mutableListOf<Map<String, Any>>()
        val mainCharacter = characters.firstOrNull()
        
        // 5개 이상의 스테이지를 만들기 위해 추가 스테이지 생성
        for (i in currentStageCount until 5) {
            val stageNumber = i + 1
            val stage = mapOf<String, Any>(
                "id" to "stage_$stageNumber",
                "stageNumber" to stageNumber,
                "title" to when (stageNumber) {
                    2 -> "Business Discussion"
                    3 -> "Problem Solving"
                    4 -> "Decision Making"
                    5 -> "Conclusion & Follow-up"
                    else -> "Additional Conversation"
                },
                "description" to when (stageNumber) {
                    2 -> "Dive deeper into the business topic"
                    3 -> "Work together to solve a challenge"
                    4 -> "Make important business decisions"
                    5 -> "Wrap up and plan next steps"
                    else -> "Continue the conversation"
                },
                "characterId" to (mainCharacter?.get("id") as String ?: "character_1"),
                "message" to when (stageNumber) {
                    2 -> "That's interesting. Let's discuss this further. What are your thoughts on this approach?"
                    3 -> "I see we have a challenge here. How would you suggest we handle this situation?"
                    4 -> "Based on our discussion, what decision do you think we should make?"
                    5 -> "Thank you for the productive conversation. Let's schedule a follow-up meeting."
                    else -> "Let's continue our discussion."
                },
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to profile.weakAreas.take(3).filterNotNull(),
                "aiGenerated" to true
            )
            additionalStages.add(stage)
        }
        
        return additionalStages
    }

    private fun generateDefaultStages(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        characters: List<Map<String, Any>>
    ): List<Map<String, Any>> {
        return listOf(
            mapOf<String, Any>(
                "id" to "stage_1",
                "stageNumber" to 1,
                "title" to "Introduction",
                "description" to "Meet and greet",
                "characterId" to (characters.firstOrNull()?.get("id") as String ?: "character_1"),
                "message" to "Hello! Nice to meet you.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to profile.weakAreas.take(3).filterNotNull()
            )
        )
    }

    private fun parseFixedScenario(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: FixedScenarioRequest
    ): Map<String, Any> {
        val characters = (aiResponse["characters"] as? List<Map<String, Any>>)
            ?.filter { !it["name"].toString().isBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalStateException("OpenAI 캐릭터 생성 결과가 비어 있습니다. 다시 생성해 주세요.")
        val stages = (aiResponse["stages"] as? List<Map<String, Any>>)
            ?.filter { !it["message"].toString().isBlank() }
            ?.takeIf { it.size >= 3 }
            ?: throw IllegalStateException("OpenAI 시나리오 단계가 충분하지 않습니다. 다시 생성해 주세요.")
        return aiResponse + mapOf(
            "scenarioType" to "fixed",
            "topic" to request.topic,
            "difficulty" to (request.difficulty ?: profile.preferredDifficulty),
            "estimatedDuration" to (request.duration ?: profile.sessionLength),
            "provider" to "openai",
            "isPersistent" to true,
            "topicMaintenance" to true,
            "personalized" to true,
            "characters" to characters,
            "stages" to stages,
            "isFallback" to (aiResponse["isFallback"] == true)
        )
    }

    /**
     * 고정 캐릭터의 특성을 반영한 AI 대화 스테이지 생성
     */
    private fun generateFixedStagesWithAI(
        topic: String,
        characters: List<Map<String, Any>>,
        dialogueStarter: String,
        keyPhrases: List<String>,
        expectedResponseHint: String,
        aiResponse: Map<String, Any>
    ): List<Map<String, Any>> {
        val stages = mutableListOf<Map<String, Any>>()
        
        // 첫 번째 스테이지: 대화 시작
        stages.add(mapOf<String, Any>(
            "stageNumber" to 1,
            "title" to "대화 시작",
            "description" to "${topic}에 대한 비즈니스 대화를 시작합니다.",
            "characterMessage" to dialogueStarter,
            "characterName" to (characters.firstOrNull()?.get("name") ?: "상대방"),
            "characterPersonality" to (characters.firstOrNull()?.get("personality") ?: "친근함"),
            "expectedResponse" to expectedResponseHint,
            "keyPhrases" to keyPhrases.take(3),
            "learningObjectives" to listOf("비즈니스 소통", "전문적 표현"),
            "characterTraits" to (characters.firstOrNull()?.get("traits") ?: emptyList<String>())
        ))
        
        // AI 응답에서 추가 대화 단계 생성
        val aiStages = aiResponse["stages"] as? List<Map<String, Any>> ?: emptyList()
        aiStages.forEachIndexed { index, stage ->
            val characterIndex = (index + 1) % characters.size
            val character = characters[characterIndex]
            
            stages.add(mapOf<String, Any>(
                "stageNumber" to (index + 2),
                "title" to (stage["title"] as? String ?: "대화 진행 ${index + 2}"),
                "description" to (stage["description"] as? String ?: "대화가 계속 진행됩니다."),
                "characterMessage" to (stage["characterMessage"] as? String ?: "계속해서 이야기해보죠."),
                "characterName" to (character["name"] ?: "상대방"),
                "characterPersonality" to (character["personality"] ?: "친근함"),
                "characterTraits" to (character["traits"] ?: emptyList<String>()),
                "expectedResponse" to (stage["expectedResponse"] as? String ?: "적절한 응답을 해주세요."),
                "keyPhrases" to (stage["keyPhrases"] as? List<String> ?: emptyList()),
                "learningObjectives" to (stage["learningObjectives"] as? List<String> ?: listOf("소통 능력 향상"))
            ))
        }
        
        // 최소 5턴의 대화 보장
        while (stages.size < 5) {
            val characterIndex = stages.size % characters.size
            val character = characters[characterIndex]
            
            stages.add(mapOf<String, Any>(
                "stageNumber" to (stages.size + 1),
                "title" to "대화 계속",
                "description" to "${topic}에 대한 대화가 계속됩니다.",
                "characterMessage" to generateCharacterSpecificMessage(character, topic, stages.size),
                "characterName" to (character["name"] ?: "상대방"),
                "characterPersonality" to (character["personality"] ?: "친근함"),
                "characterTraits" to (character["traits"] ?: emptyList<String>()),
                "expectedResponse" to "상황에 맞는 응답을 해주세요.",
                "keyPhrases" to keyPhrases.take(2),
                "learningObjectives" to listOf("비즈니스 소통", "상황별 대응")
            ))
        }
        
        return stages
    }
    
    /**
     * 캐릭터 특성에 맞는 메시지 생성
     */
    private fun generateCharacterSpecificMessage(
        character: Map<String, Any>,
        topic: String,
        stageNumber: Int
    ): String {
        val name = character["name"] as? String ?: "상대방"
        val personality = character["personality"] as? String ?: "친근함"
        val traits = character["traits"] as? List<String> ?: emptyList()
        
        return when {
            personality.contains("친근") -> "안녕하세요! ${topic}에 대해 더 자세히 이야기해볼까요?"
            personality.contains("전문") -> "좋습니다. ${topic}의 핵심 사항들을 정리해보겠습니다."
            personality.contains("도전") -> "흥미로운 관점이네요. ${topic}에 대해 다른 각도에서 생각해보죠."
            traits.contains("질문형") -> "그렇다면 ${topic}에 대해 어떻게 생각하시나요?"
            traits.contains("협력형") -> "함께 ${topic}에 대해 더 깊이 논의해보면 좋겠습니다."
            else -> "${topic}에 대한 대화를 계속해보죠."
        }
    }

    private fun parseGameScenario(
        aiResponse: Map<String, Any>,
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        request: GameStageRequest
    ): Map<String, Any> {
        return aiResponse + mapOf(
            "scenarioType" to "game",
            "provider" to "openai",
            "isPersistent" to true,
            "characterSystem" to "ai_generated_dynamic",
            "completedStages" to request.completedStages,
            "currentProgress" to request.currentProgress,
            "personalized" to true,
            "isFallback" to (aiResponse["isFallback"] == true)
        )
    }

    /**
     * 게임 시나리오용 혼합 캐릭터 세트 생성 (고정 + 생성 + 숨겨진)
     */
    private fun generateMixedGameCharacterCast(
        profile: com.lightleaping.bizenglish.domain.PersonalizedProfile,
        aiResponse: Map<String, Any>
    ): List<Map<String, Any>> {
        val characters = mutableListOf<Map<String, Any>>()
        
        // 1. 고정 캐릭터들 (항상 나타나는 캐릭터)
        val fixedCharacters = listOf(
            mapOf<String, Any>(
                "id" to "game_fixed_mentor",
                "name" to "Professor Anderson",
                "role" to "Career Mentor",
                "personality" to "Wise and supportive",
                "traits" to listOf("멘토형", "지혜로운", "지지형", "경험적"),
                "emoji" to "👨‍🏫",
                "initialLikability" to 85,
                "characterType" to "game_fixed",
                "isRandom" to false,
                "visibility" to "always_visible",
                "speakingStyle" to "지혜롭고 조언적",
                "communicationPattern" to "경험과 조언 중심"
            ),
            mapOf<String, Any>(
                "id" to "game_fixed_colleague",
                "name" to "Jessica Martinez",
                "role" to "Senior Colleague",
                "personality" to "Friendly and competitive",
                "traits" to listOf("친근함", "경쟁적", "지지형", "동기부여형"),
                "emoji" to "👩‍💼",
                "initialLikability" to 80,
                "characterType" to "game_fixed",
                "isRandom" to false,
                "visibility" to "always_visible",
                "speakingStyle" to "친근하고 경쟁적",
                "communicationPattern" to "동기부여와 경쟁 중심"
            )
        )
        characters.addAll(fixedCharacters)
        
        // 2. AI 생성 캐릭터들 (매번 다른 캐릭터)
        val aiCharacters = aiResponse["characters"] as? List<Map<String, Any>> ?: emptyList()
        aiCharacters.forEachIndexed { index, char ->
            characters.add(char + mapOf(
                "characterType" to "game_generated",
                "isRandom" to true,
                "visibility" to "conditional",
                "gameRole" to "dynamic_character_${index + 1}"
            ))
        }
        
        // 3. 숨겨진 캐릭터들 (특정 조건에서만 나타남)
        val hiddenCharacters = listOf(
            mapOf<String, Any>(
                "id" to "game_hidden_ceo",
                "name" to "CEO Thompson",
                "role" to "Chief Executive Officer",
                "personality" to "Strategic and decisive",
                "traits" to listOf("전략적", "결단력", "리더십", "비전적"),
                "emoji" to "👨‍💼",
                "initialLikability" to 90,
                "characterType" to "game_hidden",
                "isRandom" to false,
                "visibility" to "hidden",
                "unlockCondition" to "high_performance",
                "speakingStyle" to "전략적이고 비전적",
                "communicationPattern" to "비전과 전략 중심"
            ),
            mapOf<String, Any>(
                "id" to "game_hidden_client",
                "name" to "VIP Client Wilson",
                "role" to "Important Client",
                "personality" to "Demanding but fair",
                "traits" to listOf("요구적", "공정함", "결과중심", "전문적"),
                "emoji" to "🧑‍💼",
                "initialLikability" to 70,
                "characterType" to "game_hidden",
                "isRandom" to false,
                "visibility" to "hidden",
                "unlockCondition" to "client_satisfaction",
                "speakingStyle" to "요구적이지만 공정한",
                "communicationPattern" to "결과와 품질 중심"
            )
        )
        characters.addAll(hiddenCharacters)
        
        return characters
    }
    
    /**
     * 혼합 캐릭터를 사용한 게임 스테이지 생성
     */
    private fun generateGameStagesWithMixedCharacters(
        characters: List<Map<String, Any>>,
        request: GameStageRequest
    ): List<Map<String, Any>> {
        val stages = mutableListOf<Map<String, Any>>()
        
        // 고정 캐릭터들로 기본 스테이지 생성
        val fixedCharacters = characters.filter { it["characterType"] == "game_fixed" }
        val generatedCharacters = characters.filter { it["characterType"] == "game_generated" }
        val hiddenCharacters = characters.filter { it["characterType"] == "game_hidden" }
        
        // 스테이지별로 다른 캐릭터 조합 사용
        repeat(5) { index ->
            val stageCharacters = when (index) {
                0 -> fixedCharacters.take(1) // 첫 스테이지: 멘토만
                1 -> fixedCharacters.take(2) // 두 번째: 멘토 + 동료
                2 -> fixedCharacters + generatedCharacters.take(1) // 세 번째: 고정 + 생성 캐릭터
                3 -> fixedCharacters + generatedCharacters.take(2) // 네 번째: 고정 + 생성 캐릭터들
                4 -> characters.filter { it["visibility"] != "hidden" } // 마지막: 모든 보이는 캐릭터
                else -> fixedCharacters
            }
            
            stages.add(mapOf<String, Any>(
                "stageNumber" to (index + 1),
                "title" to "Career Stage ${index + 1}",
                "description" to "비즈니스 커리어 진행 단계 ${index + 1}",
                "characterMessage" to generateStageSpecificMessage(stageCharacters.firstOrNull(), index),
                "characterName" to (stageCharacters.firstOrNull()?.get("name") ?: "상대방"),
                "characterPersonality" to (stageCharacters.firstOrNull()?.get("personality") ?: "친근함"),
                "characterTraits" to (stageCharacters.firstOrNull()?.get("traits") ?: emptyList<String>()),
                "expectedResponse" to "상황에 맞는 전문적인 응답을 해주세요.",
                "keyPhrases" to listOf("비즈니스 소통", "전문성", "커리어 발전"),
                "learningObjectives" to listOf("비즈니스 소통", "전문적 표현", "커리어 관리"),
                "availableCharacters" to stageCharacters.map { it["name"] },
                "hiddenCharactersHint" to if (index >= 2) hiddenCharacters.map { it["name"] } else emptyList()
            ))
        }
        
        return stages
    }
    
    /**
     * 스테이지별 특화 메시지 생성
     */
    private fun generateStageSpecificMessage(character: Map<String, Any>?, stageNumber: Int): String {
        val name = character?.get("name") as? String ?: "상대방"
        val personality = character?.get("personality") as? String ?: "친근함"
        
        return when (stageNumber) {
            0 -> "$name: 안녕하세요! 오늘은 비즈니스 커리어에 대해 이야기해보죠."
            1 -> "$name: 좋은 시작이네요. 다음 단계로 넘어가볼까요?"
            2 -> "$name: 흥미로운 관점입니다. 더 깊이 논의해보죠."
            3 -> "$name: 훌륭한 발전이 보입니다. 마지막 단계로 가볼까요?"
            4 -> "$name: 정말 인상적입니다! 커리어 성장을 축하합니다."
            else -> "$name: 계속해서 이야기해보죠."
        }
    }

    // 즉석 시나리오용 동적 캐릭터 생성 (매번 다른 캐릭터)
    private fun generateDynamicCharacters(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): List<Map<String, Any>> {
        val characterNames = listOf("Alex", "Jordan", "Casey", "Morgan", "Riley", "Avery", "Quinn", "Sage")
        val roles = listOf("Senior Manager", "Business Analyst", "Project Lead", "Team Coordinator", "Client Representative")
        val personalities = listOf("Detail-oriented and analytical", "Creative and innovative", "Strategic and visionary", "Supportive and collaborative", "Direct and results-focused")
        val emojis = listOf("🧑‍💼", "👩‍💻", "👨‍💼", "👩‍💼", "🧑‍💻", "👨‍💻", "👩‍💼", "🧑‍💼")
        
        val randomName = characterNames.random()
        val randomRole = roles.random()
        val randomPersonality = personalities.random()
        val randomEmoji = emojis.random()
        
        return listOf(
            mapOf<String, Any>(
                "id" to "dynamic_${System.currentTimeMillis()}",
                "name" to randomName,
                "role" to randomRole,
                "personality" to randomPersonality,
                "emoji" to randomEmoji,
                "initialLikability" to (50..90).random(),
                "characterType" to "dynamic",
                "isRandom" to true,
                "personalized" to true
            )
        )
    }

    // 고정 시나리오용 고정 캐릭터 생성 (모든 사용자에게 동일)
    private fun generateFixedCharactersForTopic(topic: String): List<Map<String, Any>> {
        return when (topic.lowercase()) {
            "code review meeting" -> listOf(
                mapOf<String, Any>(
                    "id" to "fixed_code_review_lead",
                    "name" to "Sarah Chen",
                    "role" to "Tech Lead",
                    "personality" to "Detail-oriented and thorough",
                    "traits" to listOf("질문형", "전문적", "체계적", "피드백중심"),
                    "emoji" to "👩‍💻",
                    "initialLikability" to 75,
                    "characterType" to "fixed",
                    "isRandom" to false,
                    "topicExpertise" to "Code Quality",
                    "speakingStyle" to "명확하고 구체적",
                    "communicationPattern" to "단계별 설명 선호"
                ),
                mapOf<String, Any>(
                    "id" to "fixed_code_review_developer",
                    "name" to "Mike Johnson",
                    "role" to "Senior Developer",
                    "personality" to "Analytical and precise",
                    "traits" to listOf("분석형", "논리적", "협력형", "솔직함"),
                    "emoji" to "👨‍💻",
                    "initialLikability" to 70,
                    "characterType" to "fixed",
                    "isRandom" to false,
                    "topicExpertise" to "Technical Implementation",
                    "speakingStyle" to "논리적이고 기술적",
                    "communicationPattern" to "예시와 근거 제시 선호"
                )
            )
            "project delay report" -> listOf(
                mapOf<String, Any>(
                    "id" to "fixed_project_manager",
                    "name" to "Emma Williams",
                    "role" to "Project Manager",
                    "personality" to "Organized and deadline-focused",
                    "traits" to listOf("체계적", "결과중심", "책임감", "소통형"),
                    "emoji" to "👩‍💼",
                    "initialLikability" to 80,
                    "characterType" to "fixed",
                    "isRandom" to false,
                    "topicExpertise" to "Project Management",
                    "speakingStyle" to "명확하고 구조적",
                    "communicationPattern" to "데이터와 일정 중심"
                ),
                mapOf<String, Any>(
                    "id" to "fixed_stakeholder",
                    "name" to "David Kim",
                    "role" to "Stakeholder",
                    "personality" to "Results-driven and demanding",
                    "traits" to listOf("결과중심", "직설적", "압박형", "목표지향"),
                    "emoji" to "🧑‍💼",
                    "initialLikability" to 65,
                    "characterType" to "fixed",
                    "isRandom" to false,
                    "topicExpertise" to "Business Impact",
                    "speakingStyle" to "직접적이고 압박적",
                    "communicationPattern" to "결과와 해결책 중심"
                )
            )
            else -> listOf(
                mapOf<String, Any>(
                    "id" to "fixed_general_expert",
                    "name" to "Dr. Lisa Park",
                    "role" to "Subject Matter Expert",
                    "personality" to "Knowledgeable and patient",
                    "emoji" to "👩‍💼",
                    "initialLikability" to 75,
                    "characterType" to "fixed",
                    "isRandom" to false,
                    "topicExpertise" to topic
                )
            )
        }
    }

    // 게임 시나리오용 기본 캐릭터 세트 생성 (개인화 전 기본 템플릿)
    private fun generateGameCharacterCast(): List<Map<String, Any>> {
        return listOf(
            // 나타나는 캐릭터들 (게임에서 직접 상호작용)
            mapOf<String, Any>(
                "id" to "game_mentor",
                "name" to "Professor Anderson",
                "role" to "Career Mentor",
                "personality" to "Wise and supportive",
                "emoji" to "👨‍🏫",
                "initialLikability" to 90,
                "characterType" to "game_visible",
                "isRandom" to false,
                "gameRole" to "mentor",
                "appearsInStages" to listOf(1, 3, 5)
            ),
            mapOf<String, Any>(
                "id" to "game_colleague",
                "name" to "Jessica Martinez",
                "role" to "Senior Colleague",
                "personality" to "Friendly and competitive",
                "emoji" to "👩‍💼",
                "initialLikability" to 75,
                "characterType" to "game_visible",
                "isRandom" to false,
                "gameRole" to "colleague",
                "appearsInStages" to listOf(2, 4)
            ),
            mapOf<String, Any>(
                "id" to "game_client",
                "name" to "Robert Chen",
                "role" to "Important Client",
                "personality" to "Demanding but fair",
                "emoji" to "🧑‍💼",
                "initialLikability" to 60,
                "characterType" to "game_visible",
                "isRandom" to false,
                "gameRole" to "client",
                "appearsInStages" to listOf(3, 5)
            ),
            // 숨겨진 캐릭터들 (게임에서 언급되지만 직접 상호작용하지 않음)
            mapOf<String, Any>(
                "id" to "game_hidden_ceo",
                "name" to "CEO Thompson",
                "role" to "Company CEO",
                "personality" to "Visionary and demanding",
                "emoji" to "👨‍💼",
                "initialLikability" to 50,
                "characterType" to "game_hidden",
                "isRandom" to false,
                "gameRole" to "hidden_boss",
                "appearsInStages" to emptyList<Int>(),
                "mentionedInStages" to listOf(4, 5)
            ),
            mapOf<String, Any>(
                "id" to "game_hidden_rival",
                "name" to "Alex Rivera",
                "role" to "Competing Colleague",
                "personality" to "Ambitious and cunning",
                "emoji" to "👨‍💻",
                "initialLikability" to 30,
                "characterType" to "game_hidden",
                "isRandom" to false,
                "gameRole" to "hidden_rival",
                "appearsInStages" to emptyList<Int>(),
                "mentionedInStages" to listOf(2, 3, 4)
            )
        )
    }

    // 게임 시나리오용 개인화된 캐릭터 세트 생성 (사용자 프로필 기반)
    private fun generatePersonalizedGameCharacterCast(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): List<Map<String, Any>> {
        val baseCharacters = generateGameCharacterCast()
        
        return baseCharacters.map { character ->
            val characterType = character["characterType"] as String
            val gameRole = character["gameRole"] as String
            
            when (characterType) {
                "game_visible" -> {
                    // 나타나는 캐릭터는 사용자 프로필에 따라 개인화
                    when (gameRole) {
                        "mentor" -> {
                            val mentorNames = listOf("Professor Anderson", "Dr. Sarah Kim", "Mentor Johnson", "Coach Martinez")
                            val mentorRoles = listOf("Career Mentor", "Senior Advisor", "Business Coach", "Industry Expert")
                            val mentorPersonalities = listOf("Wise and supportive", "Experienced and insightful", "Patient and encouraging", "Strategic and visionary")
                            
                            character + mapOf(
                                "name" to mentorNames.random(),
                                "role" to mentorRoles.random(),
                                "personality" to mentorPersonalities.random(),
                                "initialLikability" to (80..95).random(),
                                "personalizedFor" to profile.businessRole,
                                "industryExpertise" to profile.industry,
                                "learningStyleMatch" to profile.learningStyle
                            )
                        }
                        "colleague" -> {
                            val colleagueNames = listOf("Jessica Martinez", "Alex Chen", "Sam Wilson", "Taylor Brown")
                            val colleagueRoles = listOf("Senior Colleague", "Team Lead", "Project Manager", "Senior Analyst")
                            val colleaguePersonalities = listOf("Friendly and competitive", "Collaborative and ambitious", "Supportive and driven", "Professional and helpful")
                            
                            character + mapOf(
                                "name" to colleagueNames.random(),
                                "role" to colleagueRoles.random(),
                                "personality" to colleaguePersonalities.random(),
                                "initialLikability" to (70..85).random(),
                                "personalizedFor" to profile.businessRole,
                                "workExperienceMatch" to profile.workExperience,
                                "interestsOverlap" to profile.interests.take(2)
                            )
                        }
                        "client" -> {
                            val clientNames = listOf("Robert Chen", "Lisa Thompson", "David Park", "Maria Rodriguez")
                            val clientRoles = listOf("Important Client", "Key Stakeholder", "Business Partner", "Senior Executive")
                            val clientPersonalities = listOf("Demanding but fair", "Results-oriented and direct", "Professional and focused", "Strategic and decisive")
                            
                            character + mapOf(
                                "name" to clientNames.random(),
                                "role" to clientRoles.random(),
                                "personality" to clientPersonalities.random(),
                                "initialLikability" to (55..75).random(),
                                "personalizedFor" to profile.businessRole,
                                "industryFocus" to profile.industry,
                                "expectationLevel" to when (profile.preferredDifficulty) {
                                    "beginner" -> "moderate"
                                    "intermediate" -> "high"
                                    "advanced" -> "very high"
                                    else -> "high"
                                }
                            )
                        }
                        else -> character
                    }
                }
                "game_hidden" -> {
                    // 숨겨진 캐릭터는 사용자 프로필에 따라 개인화
                    when (gameRole) {
                        "hidden_boss" -> {
                            val bossNames = listOf("CEO Thompson", "President Kim", "Director Johnson", "VP Martinez")
                            val bossRoles = listOf("Company CEO", "Division President", "Executive Director", "Senior VP")
                            
                            character + mapOf(
                                "name" to bossNames.random(),
                                "role" to bossRoles.random(),
                                "initialLikability" to (45..65).random(),
                                "personalizedFor" to profile.businessRole,
                                "industryLeadership" to profile.industry,
                                "decisionMakingStyle" to when (profile.learningStyle) {
                                    "visual" -> "data-driven"
                                    "auditory" -> "collaborative"
                                    "kinesthetic" -> "hands-on"
                                    else -> "balanced"
                                }
                            )
                        }
                        "hidden_rival" -> {
                            val rivalNames = listOf("Alex Rivera", "Jordan Smith", "Casey Lee", "Morgan Davis")
                            val rivalRoles = listOf("Competing Colleague", "Rival Manager", "Competing Analyst", "Rival Specialist")
                            
                            character + mapOf(
                                "name" to rivalNames.random(),
                                "role" to rivalRoles.random(),
                                "initialLikability" to (25..45).random(),
                                "personalizedFor" to profile.businessRole,
                                "competitionLevel" to when (profile.preferredDifficulty) {
                                    "beginner" -> "low"
                                    "intermediate" -> "moderate"
                                    "advanced" -> "high"
                                    else -> "moderate"
                                },
                                "weaknessExploitation" to profile.weakAreas.take(1)
                            )
                        }
                        else -> character
                    }
                }
                else -> character
            }
        }
    }

    // 고정 시나리오용 스테이지 생성
    private fun generateFixedStagesForTopic(topic: String, characters: List<Map<String, Any>>): List<Map<String, Any>> {
        val mainCharacter = characters.first()
        return listOf(
            mapOf<String, Any>(
                "id" to "stage_1",
                "stageNumber" to 1,
                "title" to "Topic Introduction",
                "description" to "Introduce and establish focus on $topic",
                "characterId" to (mainCharacter["id"] as String),
                "message" to "Let's focus our discussion on $topic today. What's your current understanding of this topic?",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Establish topic focus", "Assess current knowledge"),
                "topicMaintenance" to true,
                "characterFixed" to true
            ),
            mapOf<String, Any>(
                "id" to "stage_2",
                "stageNumber" to 2,
                "title" to "Deep Dive",
                "description" to "Explore $topic in detail",
                "characterId" to (mainCharacter["id"] as String),
                "message" to "That's interesting. Let's explore $topic further. How do you think this applies to our industry?",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Deepen topic understanding", "Apply to business context"),
                "topicMaintenance" to true,
                "characterFixed" to true
            ),
            mapOf<String, Any>(
                "id" to "stage_3",
                "stageNumber" to 3,
                "title" to "Practical Application",
                "description" to "Apply $topic knowledge practically",
                "characterId" to (mainCharacter["id"] as String),
                "message" to "Now let's discuss how you would implement $topic in your role.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Apply knowledge practically", "Connect to role"),
                "topicMaintenance" to true,
                "characterFixed" to true
            )
        )
    }

    // 게임 시나리오용 스테이지 생성 (고정 캐릭터 세트 사용)
    private fun generateGameStagesWithFixedCharacters(characters: List<Map<String, Any>>, request: GameStageRequest): List<Map<String, Any>> {
        val visibleCharacters = characters.filter { it["characterType"] == "game_visible" }
        val hiddenCharacters = characters.filter { it["characterType"] == "game_hidden" }
        
        return listOf(
            mapOf<String, Any>(
                "id" to "stage_1",
                "stageNumber" to 1,
                "title" to "First Day at Company",
                "description" to "Meet your mentor and learn the ropes",
                "characterId" to (visibleCharacters.find { it["gameRole"] == "mentor" }?.get("id") as String? ?: ""),
                "message" to "Welcome to the company! I'm here to guide you through your first day. Let's start with understanding our business culture.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Learn company culture", "Build mentor relationship"),
                "characterSystem" to "fixed_cast",
                "visibleCharacters" to visibleCharacters.filter { it["appearsInStages"] as List<Int>? == listOf(1) },
                "hiddenCharacters" to hiddenCharacters
            ),
            mapOf<String, Any>(
                "id" to "stage_2",
                "stageNumber" to 2,
                "title" to "Team Collaboration",
                "description" to "Work with your colleague on a project",
                "characterId" to (visibleCharacters.find { it["gameRole"] == "colleague" }?.get("id") as String? ?: ""),
                "message" to "Great to work with you! I've heard about Alex Rivera - they're quite ambitious. Let's make sure our project stands out.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Collaborate effectively", "Handle competition"),
                "characterSystem" to "fixed_cast",
                "visibleCharacters" to visibleCharacters.filter { it["appearsInStages"] as List<Int>? == listOf(2) },
                "hiddenCharacters" to hiddenCharacters.filter { it["mentionedInStages"] as List<Int>? == listOf(2) }
            ),
            mapOf<String, Any>(
                "id" to "stage_3",
                "stageNumber" to 3,
                "title" to "Client Presentation",
                "description" to "Present to an important client",
                "characterId" to (visibleCharacters.find { it["gameRole"] == "client" }?.get("id") as String? ?: ""),
                "message" to "I'm looking forward to your presentation. I've worked with many companies, so I expect high quality work.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to listOf("Present professionally", "Handle client expectations"),
                "characterSystem" to "fixed_cast",
                "visibleCharacters" to visibleCharacters.filter { it["appearsInStages"] as List<Int>? == listOf(3) },
                "hiddenCharacters" to hiddenCharacters.filter { it["mentionedInStages"] as List<Int>? == listOf(3) }
            )
        )
    }

    private fun generatePersonalizedCharacters(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): List<Map<String, Any>> {
        return listOf(
            mapOf<String, Any>(
                "id" to "character_1",
                "name" to "Alex",
                "role" to getRoleForBusinessContext(profile.businessRole),
                "personality" to getPersonalityForLearningStyle(profile.learningStyle),
                "emoji" to "👨‍💼",
                "initialLikability" to 70,
                "personalized" to true
            )
        )
    }

    private fun generatePersonalizedStages(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): List<Map<String, Any>> {
        val interest = profile.interests.firstOrNull() ?: "business matters"
        val objectives = profile.weakAreas.take(3).filterNotNull()
        
        return listOf(
            mapOf<String, Any>(
                "id" to "stage_1",
                "stageNumber" to 1,
                "title" to "Personalized Introduction",
                "description" to "Tailored for ${profile.businessRole}",
                "characterId" to "character_1",
                "message" to "Hello! I'd like to discuss $interest with you.",
                "choices" to emptyList<String>(),
                "isFreeInput" to true,
                "objectives" to objectives,
                "personalized" to true
            )
        )
    }

    private fun getRoleForBusinessContext(businessRole: String): String {
        return when (businessRole.lowercase()) {
            "manager" -> "Senior Manager"
            "developer" -> "Tech Lead"
            "marketing" -> "Marketing Director"
            "sales" -> "Sales Manager"
            else -> "Business Professional"
        }
    }

    private fun getPersonalityForLearningStyle(learningStyle: String): String {
        return when (learningStyle.lowercase()) {
            "visual" -> "Detail-oriented and analytical"
            "auditory" -> "Conversational and supportive"
            "kinesthetic" -> "Interactive and hands-on"
            else -> "Professional and adaptable"
        }
    }

    private fun getRandomBusinessTopic(profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): String {
        val topics = when (profile.businessRole.lowercase()) {
            "manager" -> listOf("Team Meeting", "Performance Review", "Project Planning", "Client Presentation", "Budget Discussion")
            "developer" -> listOf("Code Review", "Technical Discussion", "Sprint Planning", "Bug Report", "Feature Request")
            "sales" -> listOf("Client Meeting", "Sales Pitch", "Follow-up Call", "Contract Negotiation", "Customer Support")
            "marketing" -> listOf("Campaign Planning", "Brand Meeting", "Social Media Strategy", "Market Research", "Content Review")
            else -> listOf("General Meeting", "Project Update", "Team Collaboration", "Business Discussion", "Work Planning")
        }
        return topics.random()
    }

    private fun createDefaultProfile(userId: Long): com.lightleaping.bizenglish.domain.PersonalizedProfile {
        println("🎯 기본 프로필 생성: userId=$userId")
        return profileRepository.save(com.lightleaping.bizenglish.domain.PersonalizedProfile(
            id = 0L,
            userId = userId,
            level = 2, // 중급
            businessRole = "Manager",
            industry = "Technology",
            workExperience = 3,
            nativeLanguage = "Korean",
            learningStyle = "visual",
            weakAreas = listOf("presentation", "negotiation"),
            interests = listOf("technology", "leadership"),
            preferredDifficulty = "intermediate",
            sessionLength = 15,
            totalSessions = 0,
            currentStreak = 0,
            createdAt = java.time.LocalDateTime.now(),
            updatedAt = java.time.LocalDateTime.now()
        ))
    }

    private fun getBusinessContextForTopic(topic: String, profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): String {
        return when (topic.lowercase()) {
            "team meeting" -> "Weekly team sync meeting in ${profile.industry} company"
            "performance review" -> "Annual performance review discussion"
            "project planning" -> "Project kickoff meeting for new initiative"
            "client presentation" -> "Presenting proposal to potential client"
            "budget discussion" -> "Quarterly budget planning meeting"
            "code review" -> "Technical code review session with team"
            "technical discussion" -> "Architecture discussion with senior developers"
            "sprint planning" -> "Agile sprint planning meeting"
            "bug report" -> "Bug triage and resolution discussion"
            "feature request" -> "New feature requirements gathering"
            "client meeting" -> "Sales meeting with potential client"
            "sales pitch" -> "Product demonstration to client"
            "follow-up call" -> "Post-meeting follow-up conversation"
            "contract negotiation" -> "Contract terms discussion"
            "customer support" -> "Customer issue resolution call"
            "campaign planning" -> "Marketing campaign strategy meeting"
            "brand meeting" -> "Brand positioning discussion"
            "social media strategy" -> "Social media content planning"
            "market research" -> "Market analysis presentation"
            "content review" -> "Marketing content review session"
            else -> "General business discussion in ${profile.industry} context"
        }
    }
    
    /**
     * 비즈니스 상황에 맞는 적절한 선택지(hints) 생성
     */
    private fun generateBusinessAppropriateHints(characterMessage: String, topic: String, profile: com.lightleaping.bizenglish.domain.PersonalizedProfile): List<String> {
        // 캐릭터 메시지와 주제를 기반으로 비즈니스 적절한 응답 생성
        val context = getBusinessContextForTopic(topic, profile)
        
        // 비즈니스 상황에 맞는 일반적인 응답 패턴
        return when {
            characterMessage.contains("meeting", ignoreCase = true) -> listOf(
                "I'd like to discuss the agenda items.",
                "Could we start by reviewing the previous meeting notes?",
                "I have a few points I'd like to bring up."
            )
            characterMessage.contains("project", ignoreCase = true) -> listOf(
                "Let's review the project timeline together.",
                "I'd like to discuss the current project status.",
                "Could we go over the key milestones?"
            )
            characterMessage.contains("proposal", ignoreCase = true) || characterMessage.contains("presentation", ignoreCase = true) -> listOf(
                "I'd like to present our proposal for your consideration.",
                "Let me share the key points of our presentation.",
                "I'd appreciate your feedback on this approach."
            )
            characterMessage.contains("budget", ignoreCase = true) || characterMessage.contains("financial", ignoreCase = true) -> listOf(
                "I'd like to discuss the budget allocation.",
                "Could we review the financial projections?",
                "Let's examine the cost breakdown."
            )
            characterMessage.contains("issue", ignoreCase = true) || characterMessage.contains("problem", ignoreCase = true) -> listOf(
                "I understand the concern. Let me address that.",
                "I'd like to propose a solution to this issue.",
                "Could we discuss potential approaches to resolve this?"
            )
            characterMessage.contains("welcome", ignoreCase = true) || characterMessage.contains("hello", ignoreCase = true) || characterMessage.contains("nice to meet", ignoreCase = true) -> listOf(
                "Nice to meet you. I'm looking forward to our discussion.",
                "Thank you. I'm ready to get started.",
                "Pleasure to meet you. Let's begin."
            )
            else -> listOf(
                "I'd like to discuss this further.",
                "That's interesting. Could you tell me more?",
                "I appreciate your input. Let me share my perspective."
            )
        }
    }
}

// Request DTOs
data class PersonalizedScenarioRequest(
    val userId: Long,
    val topic: String? = null,
    val difficulty: String? = null,
    val scenarioType: String? = null,
    val count: Int? = null
)

data class InstantScenarioRequest(
    val businessContext: String? = null,
    val topic: String? = null, // null이면 랜덤 주제
    val history: List<Any>? = null,
    val userId: Int? = null,
    val difficulty: String? = null,
    val duration: Int? = null
)

data class FixedScenarioRequest(
    val userId: Long,
    val topic: String, // 필수 주제
    val difficulty: String? = null,
    val duration: Int? = null
)

data class GameStageRequest(
    val userId: Long,
    val completedStages: Int,
    val currentProgress: Int,
    val stageCount: Int? = null
)

data class AdvancedFeedbackRequest(
    val userId: Long,
    val userResponse: String,
    val context: String,
    val scenarioType: String,
    val difficulty: String,
    val characterLikability: Int = 70,
    val inputMethod: String = "text",
    val keyPhrasesUsed: List<String> = emptyList()
)

data class CharacterInteractionRequest(
    val userId: Long,
    val characterId: Long? = null,
    val characterName: String,
    val characterRole: String,
    val characterLikability: Int,
    val userMessage: String,
    val context: String,
    val inputMethod: String = "text",
    val sessionId: String? = null,
    val characterKey: String? = null
)

data class ShareScenarioRequest(
    val userId: Long,
    val scenarioTitle: String,
    val scenarioDescription: String,
    val scenarioType: String,
    val difficulty: String,
    val estimatedDuration: Int,
    val characters: List<Map<String, Any>>,
    val stages: List<Map<String, Any>>,
    val isPublic: Boolean = true,
    val allowComments: Boolean = true,
    val allowReplay: Boolean = true
)
