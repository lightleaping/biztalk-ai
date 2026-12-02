package com.lightleaping.bizenglish.api.lesson

import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/lesson")
class LessonController(
    private val userRepository: UserRepository,
    private val sessionRepository: SessionRepository
) {

    @GetMapping("/daily/{userId}")
    fun getDailyLesson(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val dailyLesson = mapOf<String, Any>(
                "id" to "daily_${System.currentTimeMillis()}",
                "title" to "Daily Business English Practice",
                "description" to "Today's focus: Professional Communication",
                "type" to "daily",
                "difficulty" to "intermediate",
                "estimatedDuration" to 15,
                "objectives" to listOf(
                    "Improve professional vocabulary",
                    "Practice business conversation",
                    "Enhance listening skills"
                ),
                "content" to mapOf(
                    "vocabulary" to listOf(
                        mapOf("word" to "collaborate", "meaning" to "to work together", "example" to "We need to collaborate on this project"),
                        mapOf("word" to "deadline", "meaning" to "a time limit", "example" to "The deadline is next Friday"),
                        mapOf("word" to "efficient", "meaning" to "productive", "example" to "We need a more efficient process")
                    ),
                    "conversation" to mapOf(
                        "topic" to "Project Discussion",
                        "scenario" to "Discussing project timeline with team members",
                        "keyPhrases" to listOf(
                            "What's the timeline for this project?",
                            "Can we meet the deadline?",
                            "Let's collaborate on this"
                        )
                    ),
                    "quiz" to listOf(
                        mapOf(
                            "question" to "What does 'collaborate' mean?",
                            "options" to listOf("to work alone", "to work together", "to work fast", "to work hard"),
                            "correct" to 1
                        ),
                        mapOf(
                            "question" to "Which phrase is most professional?",
                            "options" to listOf("Hey, what's up?", "Good morning, how can I help?", "Yo!", "Whatever"),
                            "correct" to 1
                        )
                    )
                ),
                "completed" to false,
                "progress" to 0,
                "createdAt" to LocalDateTime.now()
            )

            ResponseEntity.ok(dailyLesson)
        } catch (e: Exception) {
            println("Get daily lesson error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/complete/{userId}")
    fun completeLesson(
        @PathVariable userId: Long,
        @RequestBody request: CompleteLessonRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val result = mapOf<String, Any>(
                "success" to true,
                "message" to "Lesson completed successfully",
                "score" to request.score,
                "timeSpent" to request.timeSpent,
                "badgesEarned" to listOf<String>(),
                "experienceGained" to 100,
                "nextLesson" to mapOf(
                    "available" to true,
                    "unlockTime" to LocalDateTime.now().plusDays(1)
                )
            )

            ResponseEntity.ok(result)
        } catch (e: Exception) {
            println("Complete lesson error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/history/{userId}")
    fun getLessonHistory(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val history = listOf(
                mapOf(
                    "id" to "daily_1",
                    "title" to "Daily Business English Practice",
                    "type" to "daily",
                    "completedAt" to LocalDateTime.now().minusDays(1),
                    "score" to 85,
                    "timeSpent" to 12
                ),
                mapOf(
                    "id" to "daily_2",
                    "title" to "Daily Business English Practice",
                    "type" to "daily",
                    "completedAt" to LocalDateTime.now().minusDays(2),
                    "score" to 92,
                    "timeSpent" to 15
                )
            )

            ResponseEntity.ok(mapOf("lessons" to history))
        } catch (e: Exception) {
            println("Get lesson history error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/progress/{userId}")
    fun getLessonProgress(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val progress = mapOf<String, Any>(
                "totalLessons" to 30,
                "completedLessons" to 15,
                "currentStreak" to 5,
                "longestStreak" to 12,
                "averageScore" to 87.5,
                "totalTimeSpent" to 450,
                "weeklyProgress" to mapOf(
                    "thisWeek" to 5,
                    "lastWeek" to 7,
                    "goal" to 7
                ),
                "monthlyProgress" to mapOf(
                    "thisMonth" to 18,
                    "lastMonth" to 22,
                    "goal" to 20
                )
            )

            ResponseEntity.ok(progress)
        } catch (e: Exception) {
            println("Get lesson progress error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class CompleteLessonRequest(
    val lessonId: String,
    val score: Int,
    val timeSpent: Int, // minutes
    val answers: List<Any>? = null,
    val feedback: String? = null
)
