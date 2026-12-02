package com.lightleaping.bizenglish.api.quiz

import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/quiz")
class QuizController(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) {

    @GetMapping("/generate/{userId}")
    fun generateQuiz(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "intermediate") difficulty: String,
        @RequestParam(defaultValue = "general") category: String,
        @RequestParam(defaultValue = "10") questionCount: Int
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val quiz = mapOf<String, Any>(
                "id" to "quiz_${System.currentTimeMillis()}",
                "title" to "Business English Quiz",
                "description" to "Test your business English knowledge",
                "difficulty" to difficulty,
                "category" to category,
                "questionCount" to questionCount,
                "timeLimit" to questionCount * 30, // 30 seconds per question
                "questions" to generateQuestions(difficulty, category, questionCount),
                "createdAt" to LocalDateTime.now()
            )

            ResponseEntity.ok(quiz)
        } catch (e: Exception) {
            println("Generate quiz error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/submit/{userId}")
    fun submitQuiz(
        @PathVariable userId: Long,
        @RequestBody request: SubmitQuizRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val score = calculateScore(request.answers)
            val result = mapOf<String, Any>(
                "success" to true,
                "quizId" to request.quizId,
                "score" to score,
                "totalQuestions" to request.answers.size,
                "correctAnswers" to score,
                "percentage" to (score * 100.0 / request.answers.size),
                "timeSpent" to request.timeSpent,
                "feedback" to generateFeedback(score, request.answers.size),
                "badgesEarned" to listOf<String>(),
                "experienceGained" to score * 10
            )

            ResponseEntity.ok(result)
        } catch (e: Exception) {
            println("Submit quiz error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/categories")
    fun getQuizCategories(): ResponseEntity<Any> {
        return try {
            val categories = listOf(
                mapOf("id" to "general", "name" to "General Business", "description" to "General business English vocabulary and phrases"),
                mapOf("id" to "meeting", "name" to "Meetings", "description" to "Meeting-related vocabulary and expressions"),
                mapOf("id" to "email", "name" to "Email Communication", "description" to "Email writing and communication skills"),
                mapOf("id" to "presentation", "name" to "Presentations", "description" to "Presentation skills and vocabulary"),
                mapOf("id" to "negotiation", "name" to "Negotiation", "description" to "Negotiation and persuasion techniques"),
                mapOf("id" to "interview", "name" to "Job Interviews", "description" to "Interview skills and common questions")
            )

            ResponseEntity.ok(categories)
        } catch (e: Exception) {
            println("Get quiz categories error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/history/{userId}")
    fun getQuizHistory(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val history = listOf(
                mapOf(
                    "id" to "quiz_1",
                    "title" to "Business English Quiz",
                    "category" to "general",
                    "difficulty" to "intermediate",
                    "score" to 8,
                    "totalQuestions" to 10,
                    "percentage" to 80.0,
                    "completedAt" to LocalDateTime.now().minusDays(1)
                ),
                mapOf(
                    "id" to "quiz_2",
                    "title" to "Meeting English Quiz",
                    "category" to "meeting",
                    "difficulty" to "advanced",
                    "score" to 7,
                    "totalQuestions" to 10,
                    "percentage" to 70.0,
                    "completedAt" to LocalDateTime.now().minusDays(3)
                )
            )

            ResponseEntity.ok(mapOf("quizzes" to history))
        } catch (e: Exception) {
            println("Get quiz history error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/leaderboard")
    fun getLeaderboard(): ResponseEntity<Any> {
        return try {
            val leaderboard = listOf(
                mapOf("rank" to 1, "userId" to 1L, "displayName" to "John Doe", "score" to 95, "quizzesCompleted" to 25),
                mapOf("rank" to 2, "userId" to 2L, "displayName" to "Jane Smith", "score" to 92, "quizzesCompleted" to 22),
                mapOf("rank" to 3, "userId" to 3L, "displayName" to "Mike Johnson", "score" to 90, "quizzesCompleted" to 20),
                mapOf("rank" to 4, "userId" to 4L, "displayName" to "Sarah Wilson", "score" to 88, "quizzesCompleted" to 18),
                mapOf("rank" to 5, "userId" to 5L, "displayName" to "David Brown", "score" to 85, "quizzesCompleted" to 15)
            )

            ResponseEntity.ok(mapOf("leaderboard" to leaderboard))
        } catch (e: Exception) {
            println("Get leaderboard error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun generateQuestions(difficulty: String, category: String, count: Int): List<Map<String, Any>> {
        val questions = mutableListOf<Map<String, Any>>()
        
        repeat(count) { index ->
            questions.add(
                mapOf(
                    "id" to "q_${index + 1}",
                    "question" to "What is the most appropriate way to start a business email?",
                    "type" to "multiple_choice",
                    "options" to listOf(
                        "Hey there!",
                        "Dear Sir/Madam,",
                        "Hi!",
                        "What's up?"
                    ),
                    "correctAnswer" to 1,
                    "explanation" to "In business emails, it's important to use formal greetings like 'Dear Sir/Madam' or 'Dear [Name]'.",
                    "difficulty" to difficulty,
                    "category" to category
                )
            )
        }
        
        return questions
    }

    private fun calculateScore(answers: List<QuizAnswer>): Int {
        return answers.count { it.isCorrect }
    }

    private fun generateFeedback(score: Int, totalQuestions: Int): String {
        val percentage = (score * 100.0 / totalQuestions)
        return when {
            percentage >= 90 -> "Excellent! You have a strong grasp of business English."
            percentage >= 80 -> "Good job! You're doing well with business English."
            percentage >= 70 -> "Not bad! Keep practicing to improve further."
            percentage >= 60 -> "Keep studying! Focus on the areas you missed."
            else -> "Don't give up! Review the basics and try again."
        }
    }
}

data class SubmitQuizRequest(
    val quizId: String,
    val answers: List<QuizAnswer>,
    val timeSpent: Int // seconds
)

data class QuizAnswer(
    val questionId: String,
    val selectedAnswer: Int,
    val isCorrect: Boolean
)
