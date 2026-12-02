package com.lightleaping.bizenglish.application.service

import com.lightleaping.bizenglish.domain.*
import com.lightleaping.bizenglish.domain.review.ReviewItem
import com.lightleaping.bizenglish.domain.review.ReviewType
import com.lightleaping.bizenglish.domain.review.ReviewDifficulty
import com.lightleaping.bizenglish.repository.*
import com.lightleaping.bizenglish.application.dto.*
import com.fasterxml.jackson.databind.ObjectMapper
import com.lightleaping.bizenglish.application.ai.OpenAIService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus
import java.time.LocalDateTime
import java.time.LocalDate
import java.util.*

@Service
@Transactional
class CharacterService(
    private val characterRepository: CharacterRepository,
    private val userCharacterRelationshipRepository: UserCharacterRelationshipRepository,
    private val freeConversationSessionRepository: FreeConversationSessionRepository,
    private val conversationMessageRepository: ConversationMessageRepository,
    private val openAIService: OpenAIService,
    private val objectMapper: ObjectMapper
) {
    fun requireConversationOwnership(sessionId: Long, userId: Long) {
        val session = freeConversationSessionRepository.findById(sessionId).orElse(null)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "대화 세션을 찾을 수 없습니다.")
        if (session.userId != userId) {
            throw ResponseStatusException(HttpStatus.FORBIDDEN, "다른 사용자의 대화에는 접근할 수 없습니다.")
        }
    }
    
    fun getCharacterById(characterId: Long): Character {
        return characterRepository.findById(characterId)
            .orElseThrow { IllegalArgumentException("캐릭터를 찾을 수 없습니다: $characterId") }
    }

    fun findCharacterByName(name: String): Character? = characterRepository.findByName(name.trim())
    
    fun getAllActiveCharacters(): List<Character> {
        return characterRepository.findByIsActiveTrue()
    }
    
    fun updateCharacterPersonality(characterId: Long, personality: Map<String, Double>) {
        val character = getCharacterById(characterId)
        val personalityJson = objectMapper.writeValueAsString(personality)
        
        val updatedCharacter = character.copy(
            personality = personalityJson,
            updatedAt = LocalDateTime.now()
        )
        
        characterRepository.save(updatedCharacter)
    }
    
    fun getCharacterPersonality(characterId: Long): Map<String, Double> {
        val character = getCharacterById(characterId)
        return try {
            objectMapper.readValue(character.personality, Map::class.java) as Map<String, Double>
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    fun startFreeConversation(userId: Long, characterId: Long, topic: String?): FreeConversationSession {
        val session = FreeConversationSession(
            userId = userId,
            characterId = characterId,
            topic = topic,
            startedAt = LocalDateTime.now()
        )
        
        return freeConversationSessionRepository.save(session)
    }
    
    fun sendMessage(sessionId: Long, content: String, senderType: String): ConversationMessage {
        val message = ConversationMessage(
            sessionId = sessionId,
            senderType = senderType,
            content = content,
            timestamp = LocalDateTime.now()
        )
        
        return conversationMessageRepository.save(message)
    }
    
    fun getConversationHistory(sessionId: Long, limit: Int): List<ConversationMessage> {
        return conversationMessageRepository.findBySessionIdOrderByTimestampDesc(sessionId)
            .take(limit)
            .reversed()
    }
    
    fun endConversation(sessionId: Long): FreeConversationSession {
        val session = freeConversationSessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("대화 세션을 찾을 수 없습니다: $sessionId") }
        
        val messageCount = conversationMessageRepository.countBySessionId(sessionId)
        
        val endedSession = session.copy(
            endedAt = LocalDateTime.now(),
            messageCount = messageCount.toInt()
        )
        
        return freeConversationSessionRepository.save(endedSession)
    }
    
    fun getCharacterResponse(sessionId: Long, userMessage: String): String {
        val session = freeConversationSessionRepository.findById(sessionId)
            .orElseThrow { IllegalArgumentException("대화 세션을 찾을 수 없습니다: $sessionId") }
        
        val character = getCharacterById(session.characterId)
        val personality = getCharacterPersonality(character.id)
        
        // 간단한 응답 생성 로직 (실제로는 AI 사용)
        return generateCharacterResponse(character, personality, userMessage)
    }
    
    fun updateLikability(userId: Long, characterId: Long, delta: Double): UserCharacterRelationship {
        val relationship = userCharacterRelationshipRepository
            .findByUserIdAndCharacterId(userId, characterId)
            ?: UserCharacterRelationship(
                userId = userId,
                characterId = characterId,
                createdAt = LocalDateTime.now(),
                updatedAt = LocalDateTime.now()
            )
        
        val newLikability = (relationship.likabilityScore + delta).coerceIn(0.0, 100.0)
        
        val relationshipLevel = when {
            newLikability >= 80 -> "close_friend"
            newLikability >= 60 -> "friend"
            newLikability >= 40 -> "acquaintance"
            else -> "stranger"
        }
        val updatedRelationship = relationship.copy(
            likabilityScore = newLikability,
            conversationCount = relationship.conversationCount + 1,
            lastConversationAt = LocalDateTime.now(),
            relationshipLevel = relationshipLevel,
            updatedAt = LocalDateTime.now()
        )

        return userCharacterRelationshipRepository.save(updatedRelationship)
    }

    /** 캐릭터별 AI 평가에 사용할 영속 성격·관계·연락 간격 정보. */
    fun getInteractionContext(userId: Long, characterId: Long): Map<String, Any?> {
        val character = getCharacterById(characterId)
        val relationship = getRelationship(userId, characterId)
        val minutesSinceLastContact = relationship.lastConversationAt?.let {
            java.time.Duration.between(it, LocalDateTime.now()).toMinutes().coerceAtLeast(0)
        }
        return mapOf(
            "characterName" to character.name,
            "role" to character.role,
            "personality" to getCharacterPersonality(characterId),
            "background" to character.background,
            "currentLikability" to relationship.likabilityScore,
            "relationshipLevel" to relationship.relationshipLevel,
            "conversationCount" to relationship.conversationCount,
            "minutesSinceLastContact" to minutesSinceLastContact
        )
    }

    fun getRelationship(userId: Long, characterId: Long): UserCharacterRelationship =
        userCharacterRelationshipRepository.findByUserIdAndCharacterId(userId, characterId)
            ?: UserCharacterRelationship(userId = userId, characterId = characterId)

    fun getRelationships(userId: Long): List<UserCharacterRelationship> =
        userCharacterRelationshipRepository.findByUserId(userId)
    
    fun getRelationshipLevel(userId: Long, characterId: Long): String {
        val relationship = userCharacterRelationshipRepository
            .findByUserIdAndCharacterId(userId, characterId)
            ?: return "stranger"
        
        return when {
            relationship.likabilityScore >= 80 -> "close_friend"
            relationship.likabilityScore >= 60 -> "friend"
            relationship.likabilityScore >= 40 -> "acquaintance"
            else -> "stranger"
        }
    }
    
    fun unlockEnding(userId: Long, characterId: Long, endingId: Long) {
        val relationship = userCharacterRelationshipRepository
            .findByUserIdAndCharacterId(userId, characterId)
            ?: return
        
        val unlockedEndings = try {
            val endings = objectMapper.readValue(relationship.unlockedEndings, Array<Long>::class.java).toMutableList()
            if (!endings.contains(endingId)) {
                endings.add(endingId)
            }
            endings
        } catch (e: Exception) {
            mutableListOf(endingId)
        }
        
        val updatedRelationship = relationship.copy(
            unlockedEndings = objectMapper.writeValueAsString(unlockedEndings),
            updatedAt = LocalDateTime.now()
        )
        
        userCharacterRelationshipRepository.save(updatedRelationship)
    }
    
    fun getUnlockedEndings(userId: Long, characterId: Long): List<Long> {
        val relationship = userCharacterRelationshipRepository
            .findByUserIdAndCharacterId(userId, characterId)
            ?: return emptyList()
        
        return try {
            objectMapper.readValue(relationship.unlockedEndings, Array<Long>::class.java).toList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    private fun generateCharacterResponse(character: Character, personality: Map<String, Double>, userMessage: String): String {
        require(userMessage.isNotBlank()) { "메시지를 입력해 주세요." }
        return openAIService.generateChatCompletion(
            listOf(
                mapOf("role" to "system", "content" to """
                    You are ${character.name}, ${character.role}. Stay in character and respond in natural business English.
                    Character background: ${character.background ?: "Not specified"}
                    Personality traits: ${personality.entries.joinToString { "${it.key}=${it.value}" }}
                    Respond specifically to the user's message. Do not repeat a generic stock sentence.
                    Keep the reply concise and invite a natural continuation when appropriate.
                """.trimIndent()),
                mapOf("role" to "user", "content" to userMessage)
            )
        ).trim().also { require(it.isNotEmpty()) { "AI 캐릭터 응답이 비어 있습니다." } }
    }
}
