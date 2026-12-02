package com.lightleaping.bizenglish.domain.ai

data class AiFeedback(
    val originalInput: String,
    val grammarCorrection: String,
    val politenessComment: String,
    val keyPhraseCheck: KeyPhraseCheck,
    val overallScore: Int
)

data class KeyPhraseCheck(
    val usedPhrases: List<String>,
    val unusedImportantPhrases: List<String>,
    val score: Int
)
