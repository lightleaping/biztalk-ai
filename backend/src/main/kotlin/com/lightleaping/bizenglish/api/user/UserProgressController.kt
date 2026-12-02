package com.lightleaping.bizenglish.api.user

import com.lightleaping.bizenglish.domain.ScenarioSession
import com.lightleaping.bizenglish.domain.UserRepository
import com.lightleaping.bizenglish.repository.ScenarioSessionRepository
import com.lightleaping.bizenglish.repository.UserBadgeRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@RestController
@RequestMapping("/api/user")
class UserProgressController(
    private val userRepository: UserRepository,
    private val scenarioSessionRepository: ScenarioSessionRepository,
    private val userBadgeRepository: UserBadgeRepository
) {
    @GetMapping("/{userId}/progress")
    fun progress(@PathVariable userId: Long): ResponseEntity<Any> {
        if (!userRepository.existsById(userId)) return ResponseEntity.notFound().build()
        val all = sessions(userId); val completed = all.filter { it.isCompleted }; val badges = userBadgeRepository.findByUserId(userId)
        return ResponseEntity.ok(mapOf(
            "userId" to userId, "totalSessions" to all.size, "completedSessions" to completed.size,
            "totalBadges" to badges.size, "recentSessions" to all.take(5).map(::sessionView), "earnedBadges" to badges,
            "level" to level(completed.size), "experience" to completed.sumOf { score(it).toInt() }, "streak" to currentStreak(completed)
        ))
    }

    @GetMapping("/{userId}/stats")
    fun stats(@PathVariable userId: Long): ResponseEntity<Any> {
        if (!userRepository.existsById(userId)) return ResponseEntity.notFound().build()
        val all = sessions(userId); val completed = all.filter { it.isCompleted }; val badges = userBadgeRepository.findByUserId(userId)
        val favorite = completed.groupingBy { it.scenarioType }.eachCount().maxByOrNull { it.value }?.key
        return ResponseEntity.ok(mapOf(
            "totalSessions" to all.size, "completedSessions" to completed.size, "averageScore" to averageScore(completed),
            "totalTime" to completed.sumOf { it.playTime }, "totalTimeSpent" to completed.sumOf { it.playTime },
            "badges" to badges.size, "totalBadges" to badges.size,
            "rareBadges" to badges.count { it.badge?.rarity?.name == "RARE" },
            "epicBadges" to badges.count { it.badge?.rarity?.name == "EPIC" },
            "legendaryBadges" to badges.count { it.badge?.rarity?.name == "LEGENDARY" },
            "currentStreak" to currentStreak(completed), "longestStreak" to longestStreak(completed),
            "favoriteScenario" to favorite, "level" to level(completed.size),
            "points" to completed.sumOf { score(it).toInt() }
        ))
    }

    @GetMapping("/{userId}/achievements")
    fun achievements(@PathVariable userId: Long): ResponseEntity<Any> {
        if (!userRepository.existsById(userId)) return ResponseEntity.notFound().build()
        val completed = sessions(userId).count { it.isCompleted }; val badges = userBadgeRepository.findByUserId(userId)
        return ResponseEntity.ok(mapOf(
            "earnedBadges" to badges, "recentAchievements" to badges.take(5),
            "nextMilestones" to listOf(
                mapOf("type" to "sessions", "target" to ((completed / 10 + 1) * 10), "current" to completed),
                mapOf("type" to "badges", "target" to ((badges.size / 5 + 1) * 5), "current" to badges.size)
            ),
            "achievementRate" to if (completed > 0) badges.size.toDouble() / completed * 100 else 0.0
        ))
    }

    private fun sessions(userId: Long) = scenarioSessionRepository.findByUserId(userId).sortedByDescending { it.lastPlayedAt }
    private fun date(s: ScenarioSession) = (s.completedAt ?: s.lastPlayedAt).toLocalDate()
    private fun score(s: ScenarioSession) = if (s.currentStage > 0) s.totalScore.toDouble() / s.currentStage else 0.0
    private fun averageScore(items: List<ScenarioSession>) = items.map(::score).average().takeUnless(Double::isNaN) ?: 0.0
    private fun level(count: Int) = count / 10 + 1
    private fun sessionView(s: ScenarioSession) = mapOf("sessionId" to s.sessionId, "title" to s.title,
        "scenarioType" to s.scenarioType, "score" to score(s), "isCompleted" to s.isCompleted,
        "createdAt" to s.createdAt, "lastPlayedAt" to s.lastPlayedAt)
    private fun currentStreak(items: List<ScenarioSession>): Int {
        val days = items.map(::date).distinct().sortedDescending()
        if (days.isEmpty() || (days.first() != LocalDate.now() && days.first() != LocalDate.now().minusDays(1))) return 0
        var result = 1
        for (i in 1 until days.size) if (ChronoUnit.DAYS.between(days[i], days[i - 1]) == 1L) result++ else break
        return result
    }
    private fun longestStreak(items: List<ScenarioSession>): Int {
        val days = items.map(::date).distinct().sorted(); var result = 0; var run = 0; var previous: LocalDate? = null
        days.forEach { day -> run = if (previous != null && ChronoUnit.DAYS.between(previous, day) == 1L) run + 1 else 1; result = maxOf(result, run); previous = day }
        return result
    }
}
