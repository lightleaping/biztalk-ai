package com.lightleaping.bizenglish.api.websocket

import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.SendTo
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.RequestMapping
import java.time.LocalDateTime

@Controller
@RequestMapping("/api/websocket")
class WebSocketController(
    private val messagingTemplate: SimpMessagingTemplate
) {

    /**
     * 세션 상태 업데이트
     */
    @MessageMapping("/session/update")
    @SendTo("/topic/session-updates")
    fun updateSessionStatus(sessionUpdate: SessionUpdateMessage): SessionUpdateMessage {
        return sessionUpdate.copy(timestamp = LocalDateTime.now())
    }

    /**
     * 실시간 채팅
     */
    @MessageMapping("/chat")
    @SendTo("/topic/chat")
    fun sendChatMessage(chatMessage: ChatMessage): ChatMessage {
        return chatMessage.copy(timestamp = LocalDateTime.now())
    }

    /**
     * 음성 인식 결과 전송
     */
    @MessageMapping("/speech/result")
    @SendTo("/topic/speech-results")
    fun sendSpeechResult(speechResult: SpeechResultMessage): SpeechResultMessage {
        return speechResult.copy(timestamp = LocalDateTime.now())
    }

    /**
     * AI 피드백 실시간 전송
     */
    @MessageMapping("/ai/feedback")
    @SendTo("/topic/ai-feedback")
    fun sendAIFeedback(feedback: AIFeedbackMessage): AIFeedbackMessage {
        return feedback.copy(timestamp = LocalDateTime.now())
    }

    /**
     * 특정 사용자에게 메시지 전송
     */
    fun sendToUser(userId: String, message: Any) {
        messagingTemplate.convertAndSend("/queue/user/$userId", message)
    }

    /**
     * 모든 사용자에게 브로드캐스트
     */
    fun broadcastToAll(message: Any) {
        messagingTemplate.convertAndSend("/topic/broadcast", message)
    }
}

data class SessionUpdateMessage(
    val sessionId: String,
    val userId: String,
    val status: String, // "started", "paused", "completed", "error"
    val progress: Int,
    val currentStage: String?,
    val timestamp: LocalDateTime,
    val data: Map<String, Any>? = null
)

data class ChatMessage(
    val id: String,
    val userId: String,
    val username: String,
    val message: String,
    val timestamp: LocalDateTime,
    val type: String = "text" // "text", "image", "file"
)

data class SpeechResultMessage(
    val sessionId: String,
    val userId: String,
    val text: String,
    val confidence: Float,
    val language: String,
    val timestamp: LocalDateTime
)

data class AIFeedbackMessage(
    val sessionId: String,
    val userId: String,
    val userResponse: String,
    val feedback: Map<String, Any>,
    val timestamp: LocalDateTime
)
