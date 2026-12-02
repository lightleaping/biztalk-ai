package com.lightleaping.bizenglish.api.controller

import com.lightleaping.bizenglish.application.service.CharacterService
import com.lightleaping.bizenglish.application.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import jakarta.validation.Valid
import org.springframework.security.core.Authentication
import org.springframework.web.server.ResponseStatusException
import org.springframework.http.HttpStatus

@RestController
@RequestMapping("/api/characters")
class CharacterController(
    private val characterService: CharacterService
) {
    @GetMapping("/relationships")
    fun getRelationships(@RequestParam userId: Long): ResponseEntity<ApiResponse<List<Map<String, Any>>>> {
        val data = characterService.getRelationships(userId).map { relationship ->
            mapOf<String, Any>(
                "characterId" to relationship.characterId,
                "likability" to relationship.likabilityScore,
                "conversationCount" to relationship.conversationCount,
                "relationshipLevel" to relationship.relationshipLevel
            )
        }
        return ResponseEntity.ok(ApiResponse.success(data))
    }

    
    @GetMapping("/{characterId}")
    fun getCharacterById(
        @PathVariable characterId: Long
    ): ResponseEntity<ApiResponse<CharacterDto>> {
        return try {
            val character = characterService.getCharacterById(characterId)
            
            val characterDto = CharacterDto(
                id = character.id,
                name = character.name,
                role = character.role,
                personality = character.personality,
                background = character.background,
                voiceSettings = character.voiceSettings,
                avatarUrl = character.avatarUrl,
                initialLikability = character.initialLikability,
                isActive = character.isActive,
                createdAt = character.createdAt,
                updatedAt = character.updatedAt
            )
            
            ResponseEntity.ok(ApiResponse.success(characterDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "캐릭터 조회 실패"))
        }
    }
    
    @GetMapping("/active")
    fun getAllActiveCharacters(): ResponseEntity<ApiResponse<List<CharacterDto>>> {
        return try {
            val characters = characterService.getAllActiveCharacters()
            val characterDtos = characters.map { character ->
                CharacterDto(
                    id = character.id,
                    name = character.name,
                    role = character.role,
                    personality = character.personality,
                    background = character.background,
                    voiceSettings = character.voiceSettings,
                    avatarUrl = character.avatarUrl,
                    initialLikability = character.initialLikability,
                    isActive = character.isActive,
                    createdAt = character.createdAt,
                    updatedAt = character.updatedAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(characterDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "캐릭터 목록 조회 실패"))
        }
    }
    
    @PostMapping("/{characterId}/personality")
    fun updateCharacterPersonality(
        @PathVariable characterId: Long,
        @Valid @RequestBody request: UpdatePersonalityRequest
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            characterService.updateCharacterPersonality(characterId, request.personality)
            ResponseEntity.ok(ApiResponse.success("성격 업데이트 완료"))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "성격 업데이트 실패"))
        }
    }
    
    @GetMapping("/{characterId}/personality")
    fun getCharacterPersonality(
        @PathVariable characterId: Long
    ): ResponseEntity<ApiResponse<Map<String, Double>>> {
        return try {
            val personality = characterService.getCharacterPersonality(characterId)
            ResponseEntity.ok(ApiResponse.success(personality))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "성격 조회 실패"))
        }
    }
    
    @PostMapping("/conversation/start")
    fun startFreeConversation(
        @Valid @RequestBody request: StartConversationRequest
    ): ResponseEntity<ApiResponse<FreeConversationSessionDto>> {
        return try {
            val session = characterService.startFreeConversation(
                request.userId,
                request.characterId,
                request.topic
            )
            
            val sessionDto = FreeConversationSessionDto(
                id = session.id,
                userId = session.userId,
                characterId = session.characterId,
                topic = session.topic,
                context = session.context,
                startedAt = session.startedAt,
                endedAt = session.endedAt,
                messageCount = session.messageCount,
                averageResponseTime = session.averageResponseTime,
                satisfactionScore = session.satisfactionScore
            )
            
            ResponseEntity.ok(ApiResponse.success(sessionDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "대화 시작 실패"))
        }
    }
    
    @PostMapping("/conversation/send")
    fun sendMessage(
        @Valid @RequestBody request: SendMessageRequest,
        authentication: Authentication?
    ): ResponseEntity<ApiResponse<ConversationMessageDto>> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        characterService.requireConversationOwnership(request.sessionId, userId)
        return try {
            val message = characterService.sendMessage(
                request.sessionId,
                request.content,
                request.senderType
            )
            
            val messageDto = ConversationMessageDto(
                id = message.id,
                sessionId = message.sessionId,
                senderType = message.senderType,
                content = message.content,
                timestamp = message.timestamp,
                messageType = message.messageType,
                audioUrl = message.audioUrl,
                sentiment = message.sentiment,
                isEdited = message.isEdited,
                editHistory = message.editHistory
            )
            
            ResponseEntity.ok(ApiResponse.success(messageDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "메시지 전송 실패"))
        }
    }
    
    @GetMapping("/conversation/{sessionId}/history")
    fun getConversationHistory(
        @PathVariable sessionId: Long,
        @RequestParam(defaultValue = "50") limit: Int,
        authentication: Authentication?
    ): ResponseEntity<ApiResponse<List<ConversationMessageDto>>> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        characterService.requireConversationOwnership(sessionId, userId)
        return try {
            val messages = characterService.getConversationHistory(sessionId, limit)
            val messageDtos = messages.map { message ->
                ConversationMessageDto(
                    id = message.id,
                    sessionId = message.sessionId,
                    senderType = message.senderType,
                    content = message.content,
                    timestamp = message.timestamp,
                    messageType = message.messageType,
                    audioUrl = message.audioUrl,
                    sentiment = message.sentiment,
                    isEdited = message.isEdited,
                    editHistory = message.editHistory
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(messageDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "대화 히스토리 조회 실패"))
        }
    }
    
    @PostMapping("/conversation/{sessionId}/end")
    fun endConversation(
        @PathVariable sessionId: Long,
        authentication: Authentication?
    ): ResponseEntity<ApiResponse<FreeConversationSessionDto>> {
        val userId = authentication?.principal as? Long
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.")
        characterService.requireConversationOwnership(sessionId, userId)
        return try {
            val session = characterService.endConversation(sessionId)
            
            val sessionDto = FreeConversationSessionDto(
                id = session.id,
                userId = session.userId,
                characterId = session.characterId,
                topic = session.topic,
                context = session.context,
                startedAt = session.startedAt,
                endedAt = session.endedAt,
                messageCount = session.messageCount,
                averageResponseTime = session.averageResponseTime,
                satisfactionScore = session.satisfactionScore
            )
            
            ResponseEntity.ok(ApiResponse.success(sessionDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "대화 종료 실패"))
        }
    }
    
    @PostMapping("/relationship/likability")
    fun updateLikability(
        @Valid @RequestBody request: UpdateLikabilityRequest
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            characterService.updateLikability(
                request.userId,
                request.characterId,
                request.delta
            )
            ResponseEntity.ok(ApiResponse.success("호감도 업데이트 완료"))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "호감도 업데이트 실패"))
        }
    }
    
    @GetMapping("/relationship/level")
    fun getRelationshipLevel(
        @RequestParam userId: Long,
        @RequestParam characterId: Long
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            val level = characterService.getRelationshipLevel(userId, characterId)
            ResponseEntity.ok(ApiResponse.success(level))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "관계 레벨 조회 실패"))
        }
    }
    
    @PostMapping("/relationship/unlock-ending")
    fun unlockEnding(
        @Valid @RequestBody request: UnlockEndingRequest
    ): ResponseEntity<ApiResponse<String>> {
        return try {
            characterService.unlockEnding(
                request.userId,
                request.characterId,
                request.endingId
            )
            ResponseEntity.ok(ApiResponse.success("엔딩 해금 완료"))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 해금 실패"))
        }
    }
    
    @GetMapping("/relationship/unlocked-endings")
    fun getUnlockedEndings(
        @RequestParam userId: Long,
        @RequestParam characterId: Long
    ): ResponseEntity<ApiResponse<List<Long>>> {
        return try {
            val endings = characterService.getUnlockedEndings(userId, characterId)
            ResponseEntity.ok(ApiResponse.success(endings))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "해금된 엔딩 조회 실패"))
        }
    }
}
