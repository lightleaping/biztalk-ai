package com.lightleaping.bizenglish.api.notification

import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDateTime

@RestController
@RequestMapping("/api/notification")
class NotificationController(
    private val userRepository: UserRepository
) {

    @GetMapping("/settings/{userId}")
    fun getNotificationSettings(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val settings = mapOf<String, Any>(
                "userId" to userId,
                "dailyReminder" to mapOf(
                    "enabled" to true,
                    "time" to "09:00",
                    "timezone" to "Asia/Seoul"
                ),
                "lessonReminder" to mapOf(
                    "enabled" to true,
                    "beforeLesson" to 30 // minutes
                ),
                "achievementNotification" to mapOf(
                    "enabled" to true,
                    "badgeEarned" to true,
                    "levelUp" to true,
                    "streakMilestone" to true
                ),
                "reviewReminder" to mapOf(
                    "enabled" to true,
                    "time" to "20:00",
                    "frequency" to "daily"
                ),
                "communityNotification" to mapOf(
                    "enabled" to true,
                    "newPost" to false,
                    "newComment" to true,
                    "newLike" to true
                ),
                "emailNotification" to mapOf(
                    "enabled" to true,
                    "weeklyReport" to true,
                    "monthlyReport" to true
                )
            )

            ResponseEntity.ok(settings)
        } catch (e: Exception) {
            println("Get notification settings error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PutMapping("/settings/{userId}")
    fun updateNotificationSettings(
        @PathVariable userId: Long,
        @RequestBody request: NotificationSettingsRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val result = mapOf<String, Any>(
                "success" to true,
                "message" to "Notification settings updated successfully",
                "settings" to request,
                "updatedAt" to LocalDateTime.now()
            )

            ResponseEntity.ok(result)
        } catch (e: Exception) {
            println("Update notification settings error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/history/{userId}")
    fun getNotificationHistory(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val history = listOf(
                mapOf(
                    "id" to "notif_1",
                    "type" to "achievement",
                    "title" to "Badge Earned!",
                    "message" to "Congratulations! You earned the 'Scenario Master' badge.",
                    "read" to true,
                    "createdAt" to LocalDateTime.now().minusHours(2)
                ),
                mapOf(
                    "id" to "notif_2",
                    "type" to "reminder",
                    "title" to "Daily Lesson Reminder",
                    "message" to "Don't forget to complete your daily lesson!",
                    "read" to false,
                    "createdAt" to LocalDateTime.now().minusHours(1)
                ),
                mapOf(
                    "id" to "notif_3",
                    "type" to "community",
                    "title" to "New Comment",
                    "message" to "Someone commented on your post.",
                    "read" to false,
                    "createdAt" to LocalDateTime.now().minusMinutes(30)
                )
            )

            ResponseEntity.ok(mapOf("notifications" to history))
        } catch (e: Exception) {
            println("Get notification history error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PutMapping("/read/{userId}")
    fun markAsRead(
        @PathVariable userId: Long,
        @RequestBody request: MarkAsReadRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val result = mapOf<String, Any>(
                "success" to true,
                "message" to "Notification marked as read",
                "notificationId" to request.notificationId,
                "updatedAt" to LocalDateTime.now()
            )

            ResponseEntity.ok(result)
        } catch (e: Exception) {
            println("Mark notification as read error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @PostMapping("/send/{userId}")
    fun sendNotification(
        @PathVariable userId: Long,
        @RequestBody request: SendNotificationRequest
    ): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val notification = mapOf<String, Any>(
                "id" to "notif_${System.currentTimeMillis()}",
                "type" to request.type,
                "title" to request.title,
                "message" to request.message,
                "data" to (request.data ?: emptyMap<String, Any>()),
                "sentAt" to LocalDateTime.now(),
                "status" to "sent"
            )

            ResponseEntity.ok(mapOf(
                "success" to true,
                "message" to "Notification sent successfully",
                "notification" to notification
            ))
        } catch (e: Exception) {
            println("Send notification error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/unread-count/{userId}")
    fun getUnreadCount(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val user = userRepository.findById(userId)
            if (!user.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val unreadCount = mapOf<String, Any>(
                "userId" to userId,
                "unreadCount" to 2,
                "lastChecked" to LocalDateTime.now().minusMinutes(30)
            )

            ResponseEntity.ok(unreadCount)
        } catch (e: Exception) {
            println("Get unread count error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class NotificationSettingsRequest(
    val dailyReminder: DailyReminderSettings,
    val lessonReminder: LessonReminderSettings,
    val achievementNotification: AchievementNotificationSettings,
    val reviewReminder: ReviewReminderSettings,
    val communityNotification: CommunityNotificationSettings,
    val emailNotification: EmailNotificationSettings
)

data class DailyReminderSettings(
    val enabled: Boolean,
    val time: String,
    val timezone: String
)

data class LessonReminderSettings(
    val enabled: Boolean,
    val beforeLesson: Int
)

data class AchievementNotificationSettings(
    val enabled: Boolean,
    val badgeEarned: Boolean,
    val levelUp: Boolean,
    val streakMilestone: Boolean
)

data class ReviewReminderSettings(
    val enabled: Boolean,
    val time: String,
    val frequency: String
)

data class CommunityNotificationSettings(
    val enabled: Boolean,
    val newPost: Boolean,
    val newComment: Boolean,
    val newLike: Boolean
)

data class EmailNotificationSettings(
    val enabled: Boolean,
    val weeklyReport: Boolean,
    val monthlyReport: Boolean
)

data class MarkAsReadRequest(
    val notificationId: String
)

data class SendNotificationRequest(
    val type: String,
    val title: String,
    val message: String,
    val data: Map<String, Any>? = null
)
