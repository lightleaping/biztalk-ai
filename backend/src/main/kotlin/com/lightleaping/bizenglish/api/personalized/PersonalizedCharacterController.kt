package com.lightleaping.bizenglish.api.personalized

import com.lightleaping.bizenglish.application.ai.AiService
import com.lightleaping.bizenglish.domain.PersonalizedProfile
import com.lightleaping.bizenglish.domain.PersonalizedProfileRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/personalized")
class PersonalizedCharacterController(
    private val aiService: AiService,
    private val profileRepository: PersonalizedProfileRepository
) {
    @PostMapping("/characters")
    fun generatePersonalizedCharacters(@RequestBody request: CharacterRequest): ResponseEntity<Any> = runCatching {
        val profile = requireProfile(request.userId)
        val requestedCount = (request.characterCount ?: 3).coerceIn(1, 6)
        val context = request.context?.takeIf { it.isNotBlank() } ?: "business communication practice"
        val types = request.characterTypes?.filter { it.isNotBlank() } ?: listOf("colleague", "manager", "client")
        val response = aiService.generateScenario(
            topic = "Create $requestedCount distinct ${types.joinToString(", ")} characters for $context",
            difficulty = request.difficulty ?: profile.preferredDifficulty,
            scenarioType = "character",
            userLevel = profile.level.toString(),
            userProfile = profileMap(profile)
        )
        val characters = (response["characters"] as? List<*>)
            ?.mapNotNull { it as? Map<*, *> }
            ?.map { raw -> raw.entries.associate { it.key.toString() to it.value as Any } }
            ?.filter { (it["name"] as? String)?.isNotBlank() == true && (it["personality"] as? String)?.isNotBlank() == true }
            ?.take(requestedCount)
            .orEmpty()
        require(characters.size == requestedCount) { "OpenAI 응답의 캐릭터 수 또는 필수 속성이 올바르지 않습니다." }
        mapOf("success" to true, "characters" to characters, "provider" to "openai")
    }.fold({ ResponseEntity.ok(it) }, ::failure)

    @PostMapping("/characters/relationships")
    fun updateCharacterRelationships(@RequestBody request: RelationshipRequest): ResponseEntity<Any> = runCatching {
        val profile = requireProfile(request.userId)
        val feedback = aiService.generateFeedback(
            userResponse = request.userResponse,
            context = "Character ${request.characterId}; ${request.scenarioContext}; observed quality=${request.interactionQuality}",
            scenarioType = "relationship",
            difficulty = profile.preferredDifficulty,
            userProfile = profileMap(profile),
            characterLikability = request.currentRelationship
        )
        val reaction = feedback["characterReactions"] as? Map<*, *>
            ?: throw IllegalArgumentException("OpenAI 응답에 캐릭터 반응이 없습니다.")
        val change = (reaction["likabilityChange"] as? Number)?.toInt()
            ?: throw IllegalArgumentException("OpenAI 응답에 호감도 변화가 없습니다.")
        val newValue = (request.currentRelationship + change).coerceIn(0, 100)
        mapOf("success" to true, "relationships" to mapOf(
            "characterId" to request.characterId,
            "previousLikability" to request.currentRelationship,
            "newLikability" to newValue,
            "change" to change,
            "characterReaction" to ((reaction["feedback"] as? String) ?: (reaction["impression"] as? String).orEmpty()),
            "suggestions" to ((feedback["suggestions"] as? List<*>)?.filterIsInstance<String>() ?: emptyList<String>()),
            "provider" to "openai"
        ))
    }.fold({ ResponseEntity.ok(it) }, ::failure)

    @PostMapping("/characters/dialogue")
    fun generateCharacterDialogue(@RequestBody request: DialogueRequest): ResponseEntity<Any> = runCatching {
        val profile = requireProfile(request.userId)
        val feedback = aiService.generateFeedback(
            userResponse = request.userResponse,
            context = "Character ${request.characterId} personality=${request.characterPersonality}; ${request.context}",
            scenarioType = "dialogue",
            difficulty = request.difficulty ?: profile.preferredDifficulty,
            userProfile = profileMap(profile),
            characterLikability = request.relationshipLevel
        )
        val dialogue = feedback["characterDialogue"] as? Map<*, *>
            ?: throw IllegalArgumentException("OpenAI 응답에 캐릭터 대사가 없습니다.")
        val responseText = ((dialogue["response"] as? String) ?: (dialogue["nextMessage"] as? String))
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("OpenAI 캐릭터 대사가 비어 있습니다.")
        val choices = (dialogue["choices"] as? List<*>)?.filterIsInstance<String>()?.filter { it.isNotBlank() }.orEmpty()
        val reaction = feedback["characterReactions"] as? Map<*, *> ?: emptyMap<Any, Any>()
        mapOf("success" to true, "dialogue" to mapOf(
            "characterId" to request.characterId,
            "response" to responseText,
            "choices" to choices,
            "emotion" to ((reaction["impression"] as? String) ?: "professional"),
            "likabilityChange" to ((reaction["likabilityChange"] as? Number)?.toInt() ?: 0),
            "learningOpportunity" to ((feedback["suggestions"] as? List<*>)?.filterIsInstance<String>() ?: emptyList<String>()),
            "provider" to "openai"
        ))
    }.fold({ ResponseEntity.ok(it) }, ::failure)

    private fun requireProfile(userId: Long): PersonalizedProfile =
        profileRepository.findByUserId(userId) ?: throw IllegalArgumentException("사용자 프로필을 찾을 수 없습니다.")

    private fun profileMap(profile: PersonalizedProfile): Map<String, Any> = mapOf(
        "level" to profile.level,
        "businessRole" to profile.businessRole,
        "industry" to profile.industry,
        "workExperience" to profile.workExperience,
        "learningStyle" to profile.learningStyle,
        "interests" to profile.interests,
        "preferredDifficulty" to profile.preferredDifficulty
    )

    private fun failure(error: Throwable): ResponseEntity<Any> = when (error) {
        is IllegalArgumentException -> ResponseEntity.badRequest().body(mapOf("success" to false, "error" to error.message))
        else -> ResponseEntity.status(502).body(mapOf("success" to false, "error" to "OpenAI 캐릭터 처리에 실패했습니다."))
    }
}

data class CharacterRequest(val userId: Long, val characterCount: Int? = null, val characterTypes: List<String>? = null, val difficulty: String? = null, val context: String? = null)
data class RelationshipRequest(val userId: Long, val characterId: String, val currentRelationship: Int, val userResponse: String, val interactionQuality: String, val scenarioContext: String)
data class DialogueRequest(val userId: Long, val characterId: String, val characterPersonality: String, val userResponse: String, val context: String, val relationshipLevel: Int, val difficulty: String? = null)
