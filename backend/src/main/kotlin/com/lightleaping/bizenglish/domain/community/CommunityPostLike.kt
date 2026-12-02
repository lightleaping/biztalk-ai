package com.lightleaping.bizenglish.domain.community

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "community_post_likes", uniqueConstraints = [UniqueConstraint(columnNames = ["post_id", "user_id"])])
data class CommunityPostLike(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,
    @Column(name = "post_id", nullable = false)
    val postId: Long,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(name = "created_at", nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)
