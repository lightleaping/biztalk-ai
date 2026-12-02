package com.lightleaping.bizenglish.repository

import com.lightleaping.bizenglish.domain.ReviewItem
import com.lightleaping.bizenglish.domain.ReviewItemType
import com.lightleaping.bizenglish.domain.ReviewSession
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository("scenarioReviewItemRepository")
interface ReviewItemRepository : JpaRepository<ReviewItem, Long> {
    fun findByUserIdAndIsReviewedFalse(userId: Long): List<ReviewItem>
    fun findByUserIdAndNextReviewAtBefore(userId: Long, dateTime: LocalDateTime): List<ReviewItem>
    fun findByUserIdAndItemType(userId: Long, itemType: com.lightleaping.bizenglish.domain.ReviewItemType): List<ReviewItem>
    fun findByUserIdAndScenarioId(userId: Long, scenarioId: String): List<ReviewItem>
    
    @Query("SELECT COUNT(r) FROM ScenarioReviewItem r WHERE r.userId = :userId AND r.isReviewed = false")
    fun countPendingReviews(userId: Long): Long
    
    @Query("SELECT COUNT(r) FROM ScenarioReviewItem r WHERE r.userId = :userId AND r.nextReviewAt <= :dateTime")
    fun countDueReviews(userId: Long, dateTime: LocalDateTime): Long
}

