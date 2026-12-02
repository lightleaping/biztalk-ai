package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "conversation_messages")
data class ConversationMessage(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "session_id", nullable = false)
    val sessionId: Long,
    
    @Column(name = "sender_type", nullable = false)
    val senderType: String, // "user" or "character"
    
    @Column(columnDefinition = "TEXT")
    val content: String,
    
    @Column(name = "timestamp")
    val timestamp: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "message_type")
    val messageType: String = "text", // text, voice, image
    
    @Column(name = "audio_url")
    val audioUrl: String? = null,
    
    @Column(name = "sentiment")
    val sentiment: String? = null, // positive, negative, neutral
    
    @Column(name = "is_edited")
    val isEdited: Boolean = false,
    
    @Column(name = "edit_history", columnDefinition = "TEXT")
    val editHistory: String? = null // JSON: 편집 히스토리
)
