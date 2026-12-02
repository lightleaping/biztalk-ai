package com.lightleaping.bizenglish.application.session.dto

import com.lightleaping.bizenglish.application.scenario.dto.ChoiceDto
import com.lightleaping.bizenglish.application.scenario.dto.StageDto

data class SessionStartRequest(
    val userId: Long,
    val scenarioId: Long
)

data class SessionStartResponse(
    val sessionId: Long,
    val currentStage: StageDto,
    val score: Int,
    val isCompleted: Boolean
)

data class SessionTurnRequest(
    val sessionId: Long,
    val choiceId: Long? = null,
    val userInput: String? = null
)

data class SessionTurnResponse(
    val sessionId: Long,
    val currentStage: StageDto?,
    val score: Int,
    val scoreDelta: Int,
    val isCompleted: Boolean,
    val feedback: String? = null
)

data class SessionStatusResponse(
    val sessionId: Long,
    val scenarioId: Long,
    val currentStageId: Long?,
    val score: Int,
    val isCompleted: Boolean,
    val turnCount: Int
)
