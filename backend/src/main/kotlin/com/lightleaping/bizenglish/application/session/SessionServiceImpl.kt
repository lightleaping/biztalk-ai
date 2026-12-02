package com.lightleaping.bizenglish.application.session

import com.lightleaping.bizenglish.domain.session.Session
import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.session.SessionTurn
import com.lightleaping.bizenglish.domain.session.SessionTurnRepository
import com.lightleaping.bizenglish.domain.scenario.ScenarioRepository
import com.lightleaping.bizenglish.domain.stage.StageRepository
import com.lightleaping.bizenglish.api.scenario.*
import org.springframework.stereotype.Service
import java.time.LocalDateTime

@Service
class SessionServiceImpl(
    private val sessionRepository: SessionRepository,
    private val sessionTurnRepository: SessionTurnRepository,
    private val scenarioRepository: ScenarioRepository,
    private val stageRepository: StageRepository
) : SessionService {

    override fun startSession(userId: Long, scenarioId: String, mode: String): SessionStartResponse {
        println("Starting session for user: $userId, scenario: $scenarioId, mode: $mode")
        
        val scenario = scenarioRepository.findByCode(scenarioId)
        if (scenario == null) {
            throw IllegalArgumentException("Scenario not found")
        }

        val session = Session(
            id = 0L,
            userId = userId,
            scenario = scenario,
            currentStageId = null,
            score = 0,
            status = "active",
            mode = mode,
            isCompleted = false,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )

        val savedSession = sessionRepository.save(session)
        println("Session created: ${savedSession.id}")

        val stages = stageRepository.findByScenarioIdOrderByOrderNoAsc(scenario.id)
        val firstStage = stages.firstOrNull()
        
        if (firstStage != null) {
            val stageDto = convertToStageDto(firstStage)
            return SessionStartResponse(
                sessionId = savedSession.id,
                currentStage = stageDto,
                message = "Session started successfully"
            )
        } else {
            throw IllegalStateException("No stages found for scenario")
        }
    }

    override fun submitTurn(sessionId: Long, userResponse: String, turnType: String): SessionTurnResponse {
        println("Submitting turn for session: $sessionId")
        
        val session = sessionRepository.findById(sessionId)
        if (!session.isPresent) {
            throw IllegalArgumentException("Session not found")
        }

        val currentSession = session.get()
        val stages = stageRepository.findByScenarioIdOrderByOrderNoAsc(currentSession.scenario.id)
        val currentStage = stages.find { it.id == currentSession.currentStageId } ?: stages.first()

        val sessionTurn = SessionTurn(
            id = 0L,
            sessionId = sessionId,
            stageId = currentStage.id,
            turnNumber = getNextTurnNumber(sessionId),
            choiceId = null,
            userInput = userResponse,
            turnType = turnType,
            scoreDelta = 10,
            feedback = "Good response!",
            createdAt = LocalDateTime.now()
        )

        sessionTurnRepository.save(sessionTurn)

        val nextStageIndex = stages.indexOf(currentStage) + 1
        val isComplete = nextStageIndex >= stages.size

        if (isComplete) {
            val updatedSession = currentSession.copy(
                status = "completed",
                isCompleted = true,
                finalScore = 85.0,
                updatedAt = LocalDateTime.now()
            )
            sessionRepository.save(updatedSession)
        } else {
            val nextStage = stages[nextStageIndex]
            val updatedSession = currentSession.copy(
                currentStageId = nextStage.id,
                score = currentSession.score + 10,
                updatedAt = LocalDateTime.now()
            )
            sessionRepository.save(updatedSession)
        }

        val nextStageDto = if (!isComplete) {
            val nextStage = stages[nextStageIndex]
            convertToStageDto(nextStage)
        } else null

        return SessionTurnResponse(
            nextStage = nextStageDto,
            feedback = com.lightleaping.bizenglish.api.scenario.Feedback(
                overallScore = 85,
                detailedScores = com.lightleaping.bizenglish.api.scenario.DetailedScores(85, 85, 85, 85),
                keyPhrases = listOf("Good response"),
                suggestions = listOf("Keep up the good work"),
                alternativeResponses = listOf("Alternative response"),
                characterReactions = null
            ),
            isComplete = isComplete,
            score = currentSession.score + 10
        )
    }

    override fun completeSession(sessionId: Long): SessionCompleteResponse {
        println("Completing session: $sessionId")
        
        val session = sessionRepository.findById(sessionId)
        if (!session.isPresent) {
            throw IllegalArgumentException("Session not found")
        }

        val currentSession = session.get()
        val updatedSession = currentSession.copy(
            status = "completed",
            isCompleted = true,
            finalScore = 85.0,
            updatedAt = LocalDateTime.now()
        )
        sessionRepository.save(updatedSession)

        return SessionCompleteResponse(
            finalScore = 85.0,
            badges = listOf(
                com.lightleaping.bizenglish.application.session.Badge(
                    id = 1,
                    name = "Scenario Master",
                    description = "Successfully completed a full scenario",
                    icon = "trophy",
                    rarity = "epic",
                    category = "achievement",
                    requirements = "Complete a scenario",
                    createdAt = LocalDateTime.now().toString()
                )
            ),
            summary = "Great job completing the scenario!"
        )
    }

    private fun getNextTurnNumber(sessionId: Long): Int {
        val turns = sessionTurnRepository.findBySessionIdOrderByTurnNumberAsc(sessionId)
        return turns.size + 1
    }

    private fun convertToStageDto(stage: com.lightleaping.bizenglish.domain.stage.Stage): StageDto {
        return StageDto(
            id = stage.id.toString(),
            stageNumber = stage.stageNumber,
            title = stage.title,
            description = stage.description,
            characterId = stage.characterId,
            message = stage.message,
            choices = null, // TODO: Parse choices from JSON string
            isFreeInput = stage.isFreeInput,
            objectives = listOf("Complete the stage") // TODO: Parse objectives from JSON string
        )
    }
}

