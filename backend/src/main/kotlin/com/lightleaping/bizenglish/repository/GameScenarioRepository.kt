package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.GameScenarioEnding
import com.lightleaping.bizenglish.domain.GameScenarioSave
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface GameScenarioSaveRepository : JpaRepository<GameScenarioSave, Long> {
    fun findByUserId(userId: Long): List<GameScenarioSave>
    fun findByUserIdAndScenarioId(userId: Long, scenarioId: String): List<GameScenarioSave>
    fun findByUserIdAndIsCompletedFalse(userId: Long): List<GameScenarioSave>
    fun findByUserIdAndIsCompletedTrue(userId: Long): List<GameScenarioSave>
}

@Repository
interface GameScenarioEndingRepository : JpaRepository<GameScenarioEnding, Long> {
    fun findByUserId(userId: Long): List<GameScenarioEnding>
    fun findByUserIdAndScenarioId(userId: Long, scenarioId: String): List<GameScenarioEnding>
    fun findByUserIdAndEndingType(userId: Long, endingType: String): List<GameScenarioEnding>
}
