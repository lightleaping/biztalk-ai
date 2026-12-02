package com.lightleaping.bizenglish.domain.scenario

import com.lightleaping.bizenglish.domain.stage.Choice
import org.springframework.data.jpa.repository.JpaRepository

interface ChoiceRepository : JpaRepository<Choice, Long> {
    fun findByStageId(stageId: Long): List<Choice>
}