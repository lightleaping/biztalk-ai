package com.lightleaping.bizenglish.domain.stage

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface StageRepository : JpaRepository<Stage, Long> {
    fun findByScenarioIdOrderByOrderNoAsc(scenarioId: Long): List<Stage>
    fun findByScenarioIdAndStageNumber(scenarioId: Long, stageNumber: Int): Stage?
}
