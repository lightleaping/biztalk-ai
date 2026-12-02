package com.lightleaping.bizenglish.api.scenario

data class Scenario(
    val id: String,
    val title: String,
    val description: String,
    val characters: List<Character>,
    val stages: List<Stage>,
    val scenarioType: String,
    val difficulty: String,
    val estimatedDuration: Int
)

data class Character(
    val id: String,
    val name: String,
    val role: String,
    val personality: String,
    val emoji: String,
    val initialLikability: Int
)

data class Stage(
    val id: String,
    val stageNumber: Int,
    val title: String,
    val description: String,
    val characterId: String,
    val message: String,
    val choices: List<Choice>?,
    val isFreeInput: Boolean,
    val objectives: List<String>
)

data class Choice(
    val id: String,
    val text: String,
    val impact: Map<String, Int>
)

data class Feedback(
    val overallScore: Int,
    val detailedScores: DetailedScores,
    val keyPhrases: List<String>,
    val suggestions: List<String>,
    val alternativeResponses: List<String>,
    val characterReactions: Map<String, String>?
)

data class DetailedScores(
    val intent: Int,
    val tone: Int,
    val information: Int,
    val language: Int
)

data class ScenarioType(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val estimatedDuration: Int
)
