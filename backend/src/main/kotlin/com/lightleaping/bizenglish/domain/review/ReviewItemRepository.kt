package com.lightleaping.bizenglish.domain.review

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository("reviewSystemItemRepository")
interface ReviewItemRepository : JpaRepository<ReviewItem, Long> {
    
    // 사용자별 복습 항목 조회 (마스터되지 않은 것만)
    fun findByUserIdAndIsMasteredFalseOrderByPriorityAscCreatedAtAsc(userId: Long): List<ReviewItem>
    
    // 사용자별 오늘 복습할 항목 조회 (스마트 필터링)
    @Query("""
        SELECT r FROM ReviewSystemItem r 
        WHERE r.userId = :userId 
        AND r.isMastered = false 
        AND (r.lastReviewedAt IS NULL OR r.lastReviewedAt < :today)
        ORDER BY 
            CASE WHEN r.priority = 1 THEN 1 ELSE 2 END,
            CASE WHEN r.reviewCount = 0 THEN 1 ELSE 2 END,
            r.createdAt ASC
    """)
    fun findTodayReviews(@Param("userId") userId: Long, @Param("today") today: LocalDateTime): List<ReviewItem>
    
    // 사용자별 복습 통계
    @Query("""
        SELECT COUNT(r) FROM ReviewSystemItem r 
        WHERE r.userId = :userId AND r.isMastered = true
    """)
    fun countMasteredByUserId(@Param("userId") userId: Long): Long
    
    @Query("""
        SELECT COUNT(r) FROM ReviewSystemItem r 
        WHERE r.userId = :userId AND r.isMastered = false
    """)
    fun countPendingByUserId(@Param("userId") userId: Long): Long
    
    // 오늘 복습한 항목 수
    @Query("""
        SELECT COUNT(r) FROM ReviewSystemItem r 
        WHERE r.userId = :userId 
        AND r.lastReviewedAt >= :startOfDay 
        AND r.lastReviewedAt < :endOfDay
    """)
    fun countTodayReviewed(@Param("userId") userId: Long, 
                          @Param("startOfDay") startOfDay: LocalDateTime,
                          @Param("endOfDay") endOfDay: LocalDateTime): Long
}
