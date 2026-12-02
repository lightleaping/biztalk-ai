package com.lightleaping.bizenglish.api.user

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/user")
class UserStatsController {

    @GetMapping("/stats/{userId}")
    fun stats(@PathVariable userId: Long): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "weeklyMinutes" to 240,
            "completedScenarios" to 12,
            "streakDays" to 5
        )
    }

    @GetMapping("/activity/{userId}")
    fun activity(@PathVariable userId: Long): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "recent" to listOf(
                mapOf("type" to "scenario", "title" to "Business OT", "ts" to System.currentTimeMillis()),
                mapOf("type" to "review", "title" to "Vocab Drill", "ts" to System.currentTimeMillis() - 3600_000)
            )
        )
    }
}


