package com.lightleaping.bizenglish.conversation.intent

data class IntentRule(
    val intent: Intent,
    val regexes: List<Regex> = emptyList(),
    val keywords: Set<String> = emptySet(),
    val weight: Int = 1 // 룰 자체 가중치(초안에선 1 고정)
)
