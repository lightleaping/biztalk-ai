package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "user_character_relationships")
data class UserCharacterRelationship(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "character_id", nullable = false)
    val characterId: Long,
    
    @Column(name = "likability_score")
    val likabilityScore: Double = 50.0, // 0.0 - 100.0
    
    @Column(name = "conversation_count")
    val conversationCount: Int = 0,
    
    @Column(name = "last_conversation_at")
    val lastConversationAt: LocalDateTime? = null,
    
    @Column(name = "relationship_level")
    val relationshipLevel: String = "stranger", // stranger, acquaintance, friend, close_friend
    
    @Column(name = "unlocked_endings", columnDefinition = "TEXT")
    val unlockedEndings: String = "[]", // JSON: 해금된 엔딩 목록
    
    @Column(name = "personal_notes", columnDefinition = "TEXT")
    val personalNotes: String? = null, // 사용자가 캐릭터에 대해 남긴 메모
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now()
)
