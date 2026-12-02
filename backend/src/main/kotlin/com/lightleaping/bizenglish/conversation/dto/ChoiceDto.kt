package com.lightleaping.bizenglish.conversation.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

enum class ChoiceType { OPTION, FREE_TEXT }

data class ChoiceDto(
    val id: Long? = null,

    @field:NotBlank(message = "label은 비어 있을 수 없습니다.")
    @field:Size(max = 100, message = "label은 최대 100자까지 허용됩니다.")
    val label: String,

    val type: ChoiceType = ChoiceType.OPTION,

    // 다음 노드로 이동하지 않는 종료성 선택지도 가능하므로 null 허용
    val nextNodeId: Long? = null,

    // OPTION일 경우 사전에 정해둔 intent 키를 지정해 즉시 매칭 가능
    @field:Size(max = 50, message = "intentKey는 최대 50자까지 허용됩니다.")
    val intentKey: String? = null,

    val metadata: Map<String, String> = emptyMap()
)
