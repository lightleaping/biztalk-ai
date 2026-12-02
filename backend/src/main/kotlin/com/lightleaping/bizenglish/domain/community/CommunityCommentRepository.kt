package com.lightleaping.bizenglish.domain.community

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CommunityCommentRepository : JpaRepository<CommunityComment, Long> {
    fun findByPostIdOrderByCreatedAtAsc(postId: Long): List<CommunityComment>
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<CommunityComment>
    fun countByPostId(postId: Long): Long
}
