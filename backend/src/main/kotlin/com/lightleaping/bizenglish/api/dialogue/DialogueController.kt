package com.lightleaping.bizenglish.api.dialogue

import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/dialogue")
class DialogueController(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) {

    @GetMapping("/scenarios/{userId}")
    fun getDialogueScenarios(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "intermediate") difficulty: String
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val scenarios = listOf(
                mapOf(
                    "id" to "dialogue_1",
                    "title" to "Job Interview Practice",
                    "description" to "Practice common interview questions and answers",
                    "difficulty" to difficulty,
                    "estimatedDuration" to 20,
                    "category" to "interview",
                    "characters" to listOf(
                        mapOf("id" to "interviewer", "name" to "Sarah", "role" to "HR Manager"),
                        mapOf("id" to "candidate", "name" to "You", "role" to "Job Candidate")
                    ),
                    "scenes" to listOf(
                        mapOf(
                            "id" to "scene_1",
                            "title" to "Introduction",
                            "description" to "Introduce yourself to the interviewer",
                            "characterId" to "interviewer",
                            "message" to "Good morning! Please tell me about yourself.",
                            "expectedResponse" to "Good morning! I'm [name], and I have [experience] years of experience in [field].",
                            "tips" to listOf(
                                "Be confident and clear",
                                "Highlight relevant experience",
                                "Keep it concise but informative"
                            )
                        ),
                        mapOf(
                            "id" to "scene_2",
                            "title" to "Experience Discussion",
                            "description" to "Discuss your work experience",
                            "characterId" to "interviewer",
                            "message" to "Can you tell me about your previous work experience?",
                            "expectedResponse" to "In my previous role at [company], I was responsible for [responsibilities].",
                            "tips" to listOf(
                                "Use specific examples",
                                "Quantify your achievements",
                                "Show how you added value"
                            )
                        )
                    )
                ),
                mapOf(
                    "id" to "dialogue_2",
                    "title" to "Business Meeting",
                    "description" to "Practice participating in business meetings",
                    "difficulty" to difficulty,
                    "estimatedDuration" to 25,
                    "category" to "meeting",
                    "characters" to listOf(
                        mapOf("id" to "manager", "name" to "David", "role" to "Project Manager"),
                        mapOf("id" to "colleague", "name" to "Lisa", "role" to "Team Member"),
                        mapOf("id" to "you", "name" to "You", "role" to "Team Member")
                    ),
                    "scenes" to listOf(
                        mapOf(
                            "id" to "scene_1",
                            "title" to "Project Update",
                            "description" to "Provide a project update",
                            "characterId" to "manager",
                            "message" to "Can you give us an update on the marketing campaign?",
                            "expectedResponse" to "Yes, I'd be happy to. We've completed the initial research phase and are now moving into the implementation stage.",
                            "tips" to listOf(
                                "Be specific about progress",
                                "Mention any challenges",
                                "Outline next steps"
                            )
                        )
                    )
                )
            )

            ResponseEntity.ok(mapOf("scenarios" to scenarios))
        } catch (e: Exception) {
            println("Get dialogue scenarios error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/start/{userId}")
    fun startDialogue(
        @PathVariable userId: Long,
        @RequestBody request: StartDialogueRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val dialogueSession = mapOf<String, Any>(
                "sessionId" to "dialogue_session_${System.currentTimeMillis()}",
                "scenarioId" to request.scenarioId,
                "userId" to userId,
                "currentScene" to 0,
                "status" to "active",
                "startedAt" to LocalDateTime.now(),
                "scenes" to getScenarioScenes(request.scenarioId),
                "score" to 0,
                "feedback" to listOf<String>()
            )

            ResponseEntity.ok(dialogueSession)
        } catch (e: Exception) {
            println("Start dialogue error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/respond/{userId}")
    fun submitResponse(
        @PathVariable userId: Long,
        @RequestBody request: DialogueResponseRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val score = evaluateResponse(request.userResponse, request.expectedResponse)
            val feedback = generateDialogueFeedback(request.userResponse, request.expectedResponse, score)

            val result = mapOf<String, Any>(
                "success" to true,
                "score" to score,
                "feedback" to feedback,
                "nextScene" to request.currentScene + 1,
                "isComplete" to (request.currentScene + 1 >= request.totalScenes),
                "suggestions" to generateSuggestions(request.userResponse, request.expectedResponse)
            )

            ResponseEntity.ok(result)
        } catch (e: Exception) {
            println("Submit dialogue response error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/history/{userId}")
    fun getDialogueHistory(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val history = listOf(
                mapOf(
                    "id" to "dialogue_session_1",
                    "scenarioTitle" to "Job Interview Practice",
                    "category" to "interview",
                    "score" to 85,
                    "completedAt" to LocalDateTime.now().minusDays(1),
                    "duration" to 18
                ),
                mapOf(
                    "id" to "dialogue_session_2",
                    "scenarioTitle" to "Business Meeting",
                    "category" to "meeting",
                    "score" to 92,
                    "completedAt" to LocalDateTime.now().minusDays(3),
                    "duration" to 22
                )
            )

            ResponseEntity.ok(mapOf("sessions" to history))
        } catch (e: Exception) {
            println("Get dialogue history error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/categories")
    fun getDialogueCategories(): ResponseEntity<Any> {
        return try {
            val categories = listOf(
                mapOf("id" to "interview", "name" to "Job Interviews", "description" to "Practice interview skills"),
                mapOf("id" to "meeting", "name" to "Business Meetings", "description" to "Meeting participation skills"),
                mapOf("id" to "presentation", "name" to "Presentations", "description" to "Presentation skills"),
                mapOf("id" to "negotiation", "name" to "Negotiations", "description" to "Negotiation techniques"),
                mapOf("id" to "customer", "name" to "Customer Service", "description" to "Customer interaction skills"),
                mapOf("id" to "networking", "name" to "Networking", "description" to "Professional networking")
            )

            ResponseEntity.ok(categories)
        } catch (e: Exception) {
            println("Get dialogue categories error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun getScenarioScenes(scenarioId: String): List<Map<String, Any>> {
        return listOf(
            mapOf(
                "id" to "scene_1",
                "title" to "Introduction",
                "characterId" to "interviewer",
                "message" to "Good morning! Please tell me about yourself.",
                "expectedResponse" to "Good morning! I'm [name], and I have [experience] years of experience in [field]."
            ),
            mapOf(
                "id" to "scene_2",
                "title" to "Experience Discussion",
                "characterId" to "interviewer",
                "message" to "Can you tell me about your previous work experience?",
                "expectedResponse" to "In my previous role at [company], I was responsible for [responsibilities]."
            )
        )
    }

    private fun evaluateResponse(userResponse: String, expectedResponse: String): Int {
        // 간단한 점수 계산 (실제로는 더 정교한 평가 필요)
        val similarity = calculateSimilarity(userResponse.lowercase(), expectedResponse.lowercase())
        return (similarity * 100).toInt()
    }

    private fun calculateSimilarity(text1: String, text2: String): Double {
        // 간단한 유사도 계산
        val words1 = text1.split(" ").toSet()
        val words2 = text2.split(" ").toSet()
        val intersection = words1.intersect(words2)
        val union = words1.union(words2)
        return if (union.isEmpty()) 0.0 else intersection.size.toDouble() / union.size
    }

    private fun generateDialogueFeedback(userResponse: String, expectedResponse: String, score: Int): String {
        return when {
            score >= 90 -> "Excellent! Your response was very professional and appropriate."
            score >= 80 -> "Good job! Your response was clear and professional."
            score >= 70 -> "Not bad! Try to be more specific and professional."
            score >= 60 -> "Keep practicing! Focus on using more professional language."
            else -> "Don't give up! Review the expected response and try again."
        }
    }

    private fun generateSuggestions(userResponse: String, expectedResponse: String): List<String> {
        return listOf(
            "Try to be more specific about your experience",
            "Use more professional vocabulary",
            "Structure your response clearly",
            "Include quantifiable achievements"
        )
    }
}

data class StartDialogueRequest(
    val scenarioId: String,
    val difficulty: String = "intermediate"
)

data class DialogueResponseRequest(
    val sessionId: String,
    val sceneId: String,
    val userResponse: String,
    val expectedResponse: String,
    val currentScene: Int,
    val totalScenes: Int
)
