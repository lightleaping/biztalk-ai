package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.ScenarioInteraction
import com.lightleaping.bizenglish.domain.ScenarioSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface ScenarioSessionRepository : JpaRepository<ScenarioSession, Long> {
    fun findByUserId(userId: Long): List<ScenarioSession>
    fun findByUserIdAndIsActiveTrue(userId: Long): List<ScenarioSession>
    fun findByUserIdAndIsCompletedTrue(userId: Long): List<ScenarioSession>
    fun findBySessionId(sessionId: String): ScenarioSession?
    fun findByUserIdAndScenarioType(userId: Long, scenarioType: String): List<ScenarioSession>
    fun findByUserIdAndScenarioTypeAndIsCompletedTrue(userId: Long, scenarioType: String): List<ScenarioSession>
    
    @Query("SELECT COUNT(s) FROM ScenarioSession s WHERE s.userId = :userId AND s.scenarioType = :scenarioType")
    fun countByUserIdAndScenarioType(userId: Long, scenarioType: String): Long
    
    @Query("SELECT COUNT(s) FROM ScenarioSession s WHERE s.userId = :userId AND s.createdAt >= :startDate")
    fun countByUserIdAndCreatedAtAfter(userId: Long, startDate: LocalDateTime): Long
}

@Repository
interface ScenarioInteractionRepository : JpaRepository<ScenarioInteraction, Long> {
    fun findBySessionId(sessionId: String): List<ScenarioInteraction>
    fun findBySessionIdOrderByStageNumber(sessionId: String): List<ScenarioInteraction>
    fun findBySessionIdAndStageId(sessionId: String, stageId: String): List<ScenarioInteraction>
    
    @Query("SELECT COUNT(i) FROM ScenarioInteraction i WHERE i.sessionId = :sessionId")
    fun countBySessionId(sessionId: String): Long
    
    @Query("SELECT AVG(i.score) FROM ScenarioInteraction i WHERE i.sessionId = :sessionId")
    fun averageScoreBySessionId(sessionId: String): Double?
}
