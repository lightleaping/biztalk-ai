package com.lightleaping.bizenglish.conversation.dto

import jakarta.validation.Validation
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ChoiceDtoValidationTest {

    private val validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `label blank이면 에러`() {
        val dto = ChoiceDto(label = "  ")
        val violations = validator.validate(dto)
        assertTrue(violations.any { it.propertyPath.toString() == "label" })
    }

    @Test
    fun `정상 DTO는 위반 없음`() {
        val dto = ChoiceDto(
            label = "Start a meeting",
            type = ChoiceType.OPTION,
            nextNodeId = 2L,
            intentKey = "MEETING_SCHEDULE"
        )
        val violations = validator.validate(dto)
        assertTrue(violations.isEmpty())
    }
}
