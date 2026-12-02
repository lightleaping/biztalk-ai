package com.lightleaping.bizenglish.domain.community

import org.springframework.data.jpa.repository.JpaRepository

interface CommunityPostLikeRepository : JpaRepository<CommunityPostLike, Long> {
    fun findByPostIdAndUserId(postId: Long, userId: Long): CommunityPostLike?
    fun countByPostId(postId: Long): Long
}
