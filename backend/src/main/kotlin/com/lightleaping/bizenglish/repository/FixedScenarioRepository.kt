package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.FixedScenario
import com.lightleaping.bizenglish.domain.FixedScenarioProgress
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface FixedScenarioRepository : JpaRepository<FixedScenario, Long> {
    fun findByIsActiveTrue(): List<FixedScenario>
    fun findByCategoryAndIsActiveTrue(category: String): List<FixedScenario>
    fun findByDifficultyAndIsActiveTrue(difficulty: String): List<FixedScenario>
    fun findByScenarioId(scenarioId: String): FixedScenario?
}

@Repository
interface FixedScenarioProgressRepository : JpaRepository<FixedScenarioProgress, Long> {
    fun findByUserId(userId: Long): List<FixedScenarioProgress>
    fun findByUserIdAndScenarioId(userId: Long, scenarioId: String): FixedScenarioProgress?
    fun findByUserIdAndIsCompletedTrue(userId: Long): List<FixedScenarioProgress>
    fun findByUserIdAndIsCompletedFalse(userId: Long): List<FixedScenarioProgress>
}
