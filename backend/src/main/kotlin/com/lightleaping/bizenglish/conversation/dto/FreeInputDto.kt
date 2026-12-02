package com.lightleaping.bizenglish.conversation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class FreeInputDto(
    @field:NotBlank(message = "text는 비어 있을 수 없습니다.")
    @field:Size(max = 500, message = "text는 최대 500자까지 허용됩니다.")
    val text: String
)
