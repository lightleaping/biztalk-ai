package com.lightleaping.bizenglish.domain

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface PersonalizedProfileRepository : JpaRepository<PersonalizedProfile, Long> {
    fun findByUserId(userId: Long): PersonalizedProfile?
    
    @Query("SELECT p FROM PersonalizedProfile p WHERE p.userId = :userId")
    fun findProfileByUserId(@Param("userId") userId: Long): PersonalizedProfile?
}

@Repository
interface PerformanceDataRepository : JpaRepository<PerformanceData, Long> {
    fun findByUserIdOrderByCompletedAtDesc(userId: Long): List<PerformanceData>
    
    @Query("SELECT p FROM PerformanceData p WHERE p.userId = :userId AND p.completedAt >= :since ORDER BY p.completedAt DESC")
    fun findByUserIdAndCompletedAtAfter(@Param("userId") userId: Long, @Param("since") since: LocalDateTime): List<PerformanceData>
    
    @Query("SELECT AVG(p.score) FROM PerformanceData p WHERE p.userId = :userId")
    fun findAverageScoreByUserId(@Param("userId") userId: Long): Double?
    
    @Query("SELECT COUNT(p) FROM PerformanceData p WHERE p.userId = :userId")
    fun countByUserId(@Param("userId") userId: Long): Long
}

@Repository
interface LearningInsightRepository : JpaRepository<LearningInsight, Long> {
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<LearningInsight>
    
    fun findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId: Long): List<LearningInsight>
    
    @Query("SELECT l FROM LearningInsight l WHERE l.userId = :userId AND l.insightType = :type ORDER BY l.createdAt DESC")
    fun findByUserIdAndInsightType(@Param("userId") userId: Long, @Param("type") type: String): List<LearningInsight>
}
