package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.Badge
import com.lightleaping.bizenglish.domain.UserBadge
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface BadgeRepository : JpaRepository<Badge, Long> {
    fun findByCategoryAndIsActiveTrue(category: com.lightleaping.bizenglish.domain.BadgeCategory): List<Badge>
    fun findByRarityAndIsActiveTrue(rarity: com.lightleaping.bizenglish.domain.BadgeRarity): List<Badge>
    fun findByIsActiveTrue(): List<Badge>
    fun findByName(name: String): Badge?
}

@Repository
interface UserBadgeRepository : JpaRepository<UserBadge, Long> {
    fun findByUserId(userId: Long): List<UserBadge>
    fun findByUserIdAndBadgeId(userId: Long, badgeId: Long): UserBadge?
    fun findByUserIdAndIsDisplayedTrue(userId: Long): List<UserBadge>
    
    @Query("SELECT COUNT(ub) FROM UserBadge ub WHERE ub.userId = :userId")
    fun countByUserId(userId: Long): Long
    
    @Query("SELECT COUNT(ub) FROM UserBadge ub WHERE ub.userId = :userId AND ub.badge.category = :category")
    fun countByUserIdAndCategory(userId: Long, category: com.lightleaping.bizenglish.domain.BadgeCategory): Long
}
