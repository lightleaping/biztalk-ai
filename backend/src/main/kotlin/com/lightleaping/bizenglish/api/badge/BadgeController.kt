package com.lightleaping.bizenglish.api.badge

import com.lightleaping.bizenglish.application.badge.BadgeService
import com.lightleaping.bizenglish.domain.Badge
import com.lightleaping.bizenglish.domain.UserBadge
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/badges")
class BadgeController(
    private val badgeService: BadgeService
) {
    
    @GetMapping("/user/{userId}")
    fun getUserBadges(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val badges = badgeService.getUserBadges(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "badges" to badges.map { badge ->
                    mapOf(
                        "id" to badge.id,
                        "badgeId" to badge.badgeId,
                        "name" to badge.badge?.name,
                        "description" to badge.badge?.description,
                        "icon" to badge.badge?.icon,
                        "category" to badge.badge?.category,
                        "rarity" to badge.badge?.rarity,
                        "points" to badge.badge?.points,
                        "earnedAt" to badge.earnedAt,
                        "isDisplayed" to badge.isDisplayed
                    )
                }
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @GetMapping("/user/{userId}/statistics")
    fun getBadgeStatistics(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val statistics = badgeService.getBadgeStatistics(userId)
            ResponseEntity.ok(mapOf(
                "success" to true,
                "statistics" to statistics
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/user/{userId}/catalog")
    fun getBadgeCatalog(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            ResponseEntity.ok(mapOf(
                "success" to true,
                "badges" to badgeService.getBadgeCatalog(userId)
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to "배지 도감을 불러오지 못했습니다."))
        }
    }
    
    @PostMapping("/check")
    fun checkAndAwardBadges(
        @RequestBody request: BadgeCheckRequest
    ): ResponseEntity<Any> {
        return try {
            badgeService.checkAndAwardBadges(
                userId = request.userId,
                eventType = request.eventType,
                eventData = request.eventData
            )
            ResponseEntity.ok(mapOf("success" to true))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
    
    @PostMapping("/initialize")
    fun initializeBadges(): ResponseEntity<Any> {
        return try {
            badgeService.initializeDefaultBadges()
            ResponseEntity.ok(mapOf("success" to true, "message" to "Badges initialized"))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class BadgeCheckRequest(
    val userId: Long,
    val eventType: String,
    val eventData: Map<String, Any>
)
