package com.lightleaping.bizenglish.domain.community

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(
    name = "community_post_reports",
    uniqueConstraints = [UniqueConstraint(columnNames = ["post_id", "user_id"])]
)
data class CommunityPostReport(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    @Column(name = "post_id", nullable = false)
    val postId: Long,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(nullable = false, length = 50)
    val reason: String,
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)

interface CommunityPostReportRepository : org.springframework.data.jpa.repository.JpaRepository<CommunityPostReport, Long> {
    fun findByPostIdAndUserId(postId: Long, userId: Long): CommunityPostReport?
}
