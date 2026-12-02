package com.lightleaping.bizenglish.domain.community

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CommunityPostRepository : JpaRepository<CommunityPost, Long> {
    fun findByUserIdAndSourceSessionId(userId: Long, sourceSessionId: String): CommunityPost?
    fun findByCategoryOrderByCreatedAtDesc(category: String): List<CommunityPost>
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<CommunityPost>
    fun findAllByOrderByLikesDesc(): List<CommunityPost>
    fun findAllByOrderByViewsDesc(): List<CommunityPost>
}
