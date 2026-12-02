package com.lightleaping.bizenglish.api.controller

import com.lightleaping.bizenglish.application.service.AchievementService
import com.lightleaping.bizenglish.application.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import jakarta.validation.Valid

@RestController
@RequestMapping("/api/achievements")
class AchievementController(
    private val achievementService: AchievementService
) {
    
    @PostMapping("/endings/check")
    fun checkEndingConditions(
        @Valid @RequestBody request: CheckEndingConditionsRequest
    ): ResponseEntity<ApiResponse<List<ScenarioEndingDto>>> {
        return try {
            val endings = achievementService.checkEndingConditions(request.sessionId)
            val endingDtos = endings.map { ending ->
                ScenarioEndingDto(
                    id = ending.id,
                    scenarioId = ending.scenarioId,
                    characterId = ending.characterId,
                    endingName = ending.endingName,
                    description = ending.description,
                    endingType = ending.endingType,
                    requirements = ending.requirements,
                    rarity = ending.rarity,
                    unlockMessage = ending.unlockMessage,
                    imageUrl = ending.imageUrl,
                    audioUrl = ending.audioUrl,
                    points = ending.points,
                    isActive = ending.isActive,
                    createdAt = ending.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(endingDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 조건 확인 실패"))
        }
    }
    
    @PostMapping("/endings/unlock")
    fun unlockEnding(
        @Valid @RequestBody request: UnlockEndingRequest
    ): ResponseEntity<ApiResponse<UserEndingDto>> {
        return try {
            val userEnding = achievementService.unlockEnding(
                request.userId,
                request.endingId,
                0L // 기본 세션 ID
            )
            
            val userEndingDto = UserEndingDto(
                id = userEnding.id,
                userId = userEnding.userId,
                endingId = userEnding.endingId,
                sessionId = userEnding.sessionId,
                achievedAt = userEnding.achievedAt,
                score = userEnding.score,
                playTime = userEnding.playTime,
                choices = userEnding.choices,
                isShared = userEnding.isShared,
                shareCount = userEnding.shareCount
            )
            
            ResponseEntity.ok(ApiResponse.success(userEndingDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 해금 실패"))
        }
    }
    
    @GetMapping("/endings/{userId}")
    fun getUserEndings(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<UserEndingDto>>> {
        return try {
            val userEndings = achievementService.getUserEndings(userId)
            val userEndingDtos = userEndings.map { userEnding ->
                UserEndingDto(
                    id = userEnding.id,
                    userId = userEnding.userId,
                    endingId = userEnding.endingId,
                    sessionId = userEnding.sessionId,
                    achievedAt = userEnding.achievedAt,
                    score = userEnding.score,
                    playTime = userEnding.playTime,
                    choices = userEnding.choices,
                    isShared = userEnding.isShared,
                    shareCount = userEnding.shareCount
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(userEndingDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "사용자 엔딩 조회 실패"))
        }
    }
    
    @GetMapping("/endings/collection/{userId}")
    fun getEndingCollection(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<EndingCollectionDto>> {
        return try {
            val collection = achievementService.getEndingCollection(userId)
            
            val collectionDto = EndingCollectionDto(
                id = collection.id,
                userId = collection.userId,
                totalEndings = collection.totalEndings,
                unlockedEndings = collection.unlockedEndings,
                perfectEndings = collection.perfectEndings,
                secretEndings = collection.secretEndings,
                collectionProgress = collection.collectionProgress,
                lastUpdated = collection.lastUpdated
            )
            
            ResponseEntity.ok(ApiResponse.success(collectionDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 컬렉션 조회 실패"))
        }
    }
    
    @PostMapping("/endings/share")
    fun shareEnding(
        @Valid @RequestBody request: ShareEndingRequest
    ): ResponseEntity<ApiResponse<UserEndingDto>> {
        return try {
            val userEnding = achievementService.shareEnding(request.userEndingId)
            
            val userEndingDto = UserEndingDto(
                id = userEnding.id,
                userId = userEnding.userId,
                endingId = userEnding.endingId,
                sessionId = userEnding.sessionId,
                achievedAt = userEnding.achievedAt,
                score = userEnding.score,
                playTime = userEnding.playTime,
                choices = userEnding.choices,
                isShared = userEnding.isShared,
                shareCount = userEnding.shareCount
            )
            
            ResponseEntity.ok(ApiResponse.success(userEndingDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 공유 실패"))
        }
    }
    
    @GetMapping("/endings/stats/{userId}")
    fun getEndingStats(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<Map<String, Int>>> {
        return try {
            val stats = achievementService.getEndingStats(userId)
            ResponseEntity.ok(ApiResponse.success(stats))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "엔딩 통계 조회 실패"))
        }
    }
    
    @PostMapping("/badges/check")
    fun checkBadgeConditions(
        @Valid @RequestBody request: CheckBadgeConditionsRequest
    ): ResponseEntity<ApiResponse<List<BadgeDto>>> {
        return try {
            val badges = achievementService.checkBadgeConditions(request.userId)
            val badgeDtos = badges.map { badge ->
                BadgeDto(
                    id = badge.id,
                    name = badge.name,
                    description = badge.description,
                    icon = badge.icon,
                    category = badge.category.name,
                    criteria = badge.criteria,
                    rarity = badge.rarity.name,
                    points = badge.points,
                    isActive = badge.isActive,
                    createdAt = badge.createdAt
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(badgeDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "배지 조건 확인 실패"))
        }
    }
    
    @PostMapping("/badges/award")
    fun awardBadge(
        @Valid @RequestBody request: AwardBadgeRequest
    ): ResponseEntity<ApiResponse<UserBadgeAchievementDto>> {
        return try {
            val achievement = achievementService.awardBadge(
                request.userId,
                request.badgeId,
                request.context
            )
            
            val achievementDto = UserBadgeAchievementDto(
                id = achievement.id,
                userId = achievement.userId,
                badgeId = achievement.badgeId,
                achievedAt = achievement.achievedAt,
                achievementContext = achievement.achievementContext,
                isNotified = achievement.isNotified,
                isDisplayed = achievement.isDisplayed
            )
            
            ResponseEntity.ok(ApiResponse.success(achievementDto))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "배지 수여 실패"))
        }
    }
    
    @GetMapping("/badges/{userId}")
    fun getUserBadges(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<List<UserBadgeAchievementDto>>> {
        return try {
            val achievements = achievementService.getUserBadges(userId)
            val achievementDtos = achievements.map { achievement ->
                UserBadgeAchievementDto(
                    id = achievement.id,
                    userId = achievement.userId,
                    badgeId = achievement.badgeId,
                    achievedAt = achievement.achievedAt,
                    achievementContext = achievement.achievementContext,
                    isNotified = achievement.isNotified,
                    isDisplayed = achievement.isDisplayed
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(achievementDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "사용자 배지 조회 실패"))
        }
    }
    
    @GetMapping("/badges/progress")
    fun getBadgeProgress(
        @RequestParam userId: Long,
        @RequestParam badgeId: Long
    ): ResponseEntity<ApiResponse<BadgeProgressDto>> {
        return try {
            val progress = achievementService.getBadgeProgress(userId, badgeId)
            ResponseEntity.ok(ApiResponse.success(progress))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "배지 진행률 조회 실패"))
        }
    }
    
    @GetMapping("/badges/leaderboard")
    fun getBadgeLeaderboard(
        @RequestParam badgeId: Long,
        @RequestParam(defaultValue = "10") limit: Int
    ): ResponseEntity<ApiResponse<List<UserBadgeAchievementDto>>> {
        return try {
            val leaderboard = achievementService.getBadgeLeaderboard(badgeId, limit)
            val leaderboardDtos = leaderboard.map { achievement ->
                UserBadgeAchievementDto(
                    id = achievement.id,
                    userId = achievement.userId,
                    badgeId = achievement.badgeId,
                    achievedAt = achievement.achievedAt,
                    achievementContext = achievement.achievementContext,
                    isNotified = achievement.isNotified,
                    isDisplayed = achievement.isDisplayed
                )
            }
            
            ResponseEntity.ok(ApiResponse.success(leaderboardDtos))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "배지 리더보드 조회 실패"))
        }
    }
    
    @GetMapping("/score/{userId}")
    fun calculateAchievementScore(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<Int>> {
        return try {
            val score = achievementService.calculateAchievementScore(userId)
            ResponseEntity.ok(ApiResponse.success(score))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "성취 점수 계산 실패"))
        }
    }
    
    @GetMapping("/rank/{userId}")
    fun getAchievementRank(
        @PathVariable userId: Long
    ): ResponseEntity<ApiResponse<Int>> {
        return try {
            val rank = achievementService.getAchievementRank(userId)
            ResponseEntity.ok(ApiResponse.success(rank))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "성취 순위 조회 실패"))
        }
    }
    
    @GetMapping("/recent/{userId}")
    fun getRecentAchievements(
        @PathVariable userId: Long,
        @RequestParam(defaultValue = "10") limit: Int
    ): ResponseEntity<ApiResponse<List<Any>>> {
        return try {
            val achievements = achievementService.getRecentAchievements(userId, limit)
            ResponseEntity.ok(ApiResponse.success(achievements))
        } catch (e: Exception) {
            ResponseEntity.badRequest().body(ApiResponse.error(e.message ?: "최근 성취 조회 실패"))
        }
    }
}
