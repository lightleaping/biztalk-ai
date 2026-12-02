package com.lightleaping.bizenglish.api.dashboard

import com.lightleaping.bizenglish.domain.ScenarioSession
import com.lightleaping.bizenglish.domain.UserRepository
import com.lightleaping.bizenglish.repository.ReviewItemRepository
import com.lightleaping.bizenglish.repository.ScenarioSessionRepository
import com.lightleaping.bizenglish.repository.UserBadgeRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@RestController
@RequestMapping("/api/dashboard")
class DashboardController(
    private val userRepository: UserRepository,
    private val scenarioSessionRepository: ScenarioSessionRepository,
    private val userBadgeRepository: UserBadgeRepository,
    @Qualifier("scenarioReviewItemRepository") private val reviewItemRepository: ReviewItemRepository
) {
    @GetMapping("/overview/{userId}")
    fun overview(@PathVariable userId: Long): ResponseEntity<Any> = runCatching {
        val user = userRepository.findById(userId).orElseThrow { NoSuchElementException() }
        val all = sessions(userId); val completed = all.filter { it.isCompleted }
        val badges = userBadgeRepository.findByUserId(userId)
        val pending = reviewItemRepository.findByUserIdAndIsReviewedFalse(userId)
        val today = completed.count { activityDate(it) == LocalDate.now() }
        mapOf(
            "user" to mapOf("id" to user.id, "displayName" to user.displayName, "email" to user.email,
                "avatarUrl" to user.avatarUrl, "bio" to user.bio, "createdAt" to user.createdAt),
            "stats" to mapOf("totalSessions" to all.size, "completedSessions" to completed.size,
                "averageScore" to averageScore(completed), "totalTimeSpent" to completed.sumOf { it.playTime },
                "totalBadges" to badges.size, "pendingReviews" to pending.size, "currentStreak" to streak(completed),
                "level" to level(completed.size), "experience" to completed.sumOf { sessionScore(it).toInt().coerceAtLeast(0) }),
            "recentActivity" to all.take(5).map(::sessionView), "recentBadges" to badges.take(3),
            "todayGoal" to mapOf("target" to 5, "completed" to today, "remaining" to maxOf(0, 5 - today))
        )
    }.fold({ ResponseEntity.ok(it) }, ::errorResponse)

    @GetMapping("/stats/{userId}")
    fun stats(@PathVariable userId: Long): ResponseEntity<Any> = runCatching {
        val all = sessions(userId); val completed = all.filter { it.isCompleted }
        val badges = userBadgeRepository.findByUserId(userId)
        val pending = reviewItemRepository.findByUserIdAndIsReviewedFalse(userId)
        mapOf(
            "learning" to mapOf("totalSessions" to all.size, "completedSessions" to completed.size,
                "averageScore" to averageScore(completed), "totalTimeSpent" to completed.sumOf { it.playTime },
                "currentStreak" to streak(completed), "longestStreak" to longestStreak(completed)),
            "achievements" to mapOf("totalBadges" to badges.size,
                "rareBadges" to badges.count { it.badge?.rarity?.name == "RARE" },
                "epicBadges" to badges.count { it.badge?.rarity?.name == "EPIC" },
                "legendaryBadges" to badges.count { it.badge?.rarity?.name == "LEGENDARY" }),
            "review" to mapOf("pendingItems" to pending.size),
            "progress" to mapOf("level" to level(completed.size),
                "experience" to completed.sumOf { sessionScore(it).toInt().coerceAtLeast(0) },
                "nextLevelExp" to level(completed.size) * 1000)
        )
    }.fold({ ResponseEntity.ok(it) }, ::errorResponse)

    @GetMapping("/activity/{userId}")
    fun activity(@PathVariable userId: Long): ResponseEntity<Any> = runCatching {
        val all = sessions(userId); val badges = userBadgeRepository.findByUserId(userId)
        mapOf("recentSessions" to all.take(10).map(::sessionView), "recentBadges" to badges.take(5),
            "weeklyProgress" to progress(all, 7), "monthlyProgress" to progress(all, 30))
    }.fold({ ResponseEntity.ok(it) }, ::errorResponse)

    private fun sessions(userId: Long) = scenarioSessionRepository.findByUserId(userId).sortedByDescending { it.lastPlayedAt }
    private fun activityDate(s: ScenarioSession) = (s.completedAt ?: s.lastPlayedAt).toLocalDate()
    private fun sessionScore(s: ScenarioSession) = if (s.currentStage > 0) s.totalScore.toDouble() / s.currentStage else 0.0
    private fun averageScore(sessions: List<ScenarioSession>) = sessions.map(::sessionScore).average().takeUnless(Double::isNaN) ?: 0.0
    private fun level(count: Int) = count / 10 + 1
    private fun sessionView(s: ScenarioSession) = mapOf("id" to s.id, "sessionId" to s.sessionId,
        "scenarioId" to s.scenarioId, "scenarioType" to s.scenarioType, "title" to s.title,
        "status" to if (s.isCompleted) "completed" else "active", "score" to sessionScore(s),
        "currentStage" to s.currentStage, "totalStages" to s.totalStages, "duration" to s.playTime,
        "createdAt" to s.createdAt, "lastPlayedAt" to s.lastPlayedAt, "completedAt" to s.completedAt)

    private fun streak(completed: List<ScenarioSession>): Int {
        val days = completed.map(::activityDate).distinct().sortedDescending()
        if (days.isEmpty() || (days.first() != LocalDate.now() && days.first() != LocalDate.now().minusDays(1))) return 0
        var count = 1
        for (i in 1 until days.size) if (ChronoUnit.DAYS.between(days[i], days[i - 1]) == 1L) count++ else break
        return count
    }
    private fun longestStreak(completed: List<ScenarioSession>): Int {
        val days = completed.map(::activityDate).distinct().sorted(); var longest = 0; var current = 0; var previous: LocalDate? = null
        days.forEach { day -> current = if (previous != null && ChronoUnit.DAYS.between(previous, day) == 1L) current + 1 else 1; longest = maxOf(longest, current); previous = day }
        return longest
    }
    private fun progress(all: List<ScenarioSession>, days: Long): Map<String, Any> {
        val since = LocalDateTime.now().minusDays(days); val completed = all.filter { it.isCompleted && !it.lastPlayedAt.isBefore(since) }
        return mapOf("sessions" to completed.size, "totalTime" to completed.sumOf { it.playTime }, "averageScore" to averageScore(completed))
    }
    private fun errorResponse(t: Throwable): ResponseEntity<Any> = if (t is NoSuchElementException) ResponseEntity.notFound().build()
        else ResponseEntity.internalServerError().body(mapOf("error" to (t.message ?: "대시보드 조회 실패")))
}
