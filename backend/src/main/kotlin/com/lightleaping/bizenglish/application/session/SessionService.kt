package com.lightleaping.bizenglish.application.session

import com.lightleaping.bizenglish.api.scenario.*

interface SessionService {
    fun startSession(userId: Long, scenarioId: String, mode: String): SessionStartResponse
    fun submitTurn(sessionId: Long, userResponse: String, turnType: String): SessionTurnResponse
    fun completeSession(sessionId: Long): SessionCompleteResponse
}

data class SessionStartResponse(
    val sessionId: Long,
    val currentStage: StageDto,
    val message: String
)

data class SessionTurnResponse(
    val nextStage: StageDto?,
    val feedback: Feedback?,
    val isComplete: Boolean,
    val score: Int
)

data class SessionCompleteResponse(
    val finalScore: Double,
    val badges: List<Badge>,
    val summary: String
)

data class StageDto(
    val id: String,
    val stageNumber: Int,
    val title: String,
    val description: String,
    val characterId: String,
    val message: String,
    val choices: List<Choice>?,
    val isFreeInput: Boolean,
    val objectives: List<String>
)

data class Badge(
    val id: Int,
    val name: String,
    val description: String,
    val icon: String,
    val rarity: String,
    val category: String,
    val requirements: String,
    val createdAt: String
)