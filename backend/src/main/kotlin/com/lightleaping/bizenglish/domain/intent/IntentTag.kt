package com.lightleaping.bizenglish.domain.intent

enum class IntentTag {
    DIRECT,     // 직접적이고 명확한 표현
    POLITE,     // 정중하고 예의바른 표현
    VAGUE,      // 모호하고 불분명한 표현
    AGGRESSIVE, // 공격적이고 강압적인 표현
    HELPFUL,    // 도움이 되고 협력적인 표현
    UNCERTAIN   // 불확실하고 망설이는 표현
}

data class IntentMatch(
    val tag: IntentTag,
    val confidence: Float,  // 0.0 ~ 1.0
    val matchedKeywords: List<String>,
    val suggestedChoiceId: Long? = null
)

data class IntentRule(
    val id: Long = 0,
    val tag: IntentTag,
    val keywords: List<String>,
    val patterns: List<String>,  // 정규식 패턴
    val weight: Float = 1.0f,
    val isActive: Boolean = true
)
