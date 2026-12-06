package com.lightleaping.bizenglish.api.community

import com.lightleaping.bizenglish.domain.community.CommunityPostRepository
import com.lightleaping.bizenglish.domain.community.CommunityCommentRepository
import com.lightleaping.bizenglish.domain.community.CommunityPostLike
import com.lightleaping.bizenglish.domain.community.CommunityPostLikeRepository
import com.lightleaping.bizenglish.domain.community.CommunityPostReport
import com.lightleaping.bizenglish.domain.community.CommunityPostReportRepository
import com.lightleaping.bizenglish.domain.session.SessionRepository
import com.lightleaping.bizenglish.repository.ScenarioSessionRepository
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/community")
class CommunityController(
    private val communityPostRepository: CommunityPostRepository,
    private val communityCommentRepository: CommunityCommentRepository,
    private val communityPostLikeRepository: CommunityPostLikeRepository,
    private val communityPostReportRepository: CommunityPostReportRepository,
    private val sessionRepository: SessionRepository,
    private val scenarioSessionRepository: ScenarioSessionRepository,
    private val userRepository: UserRepository
) {

    @GetMapping("/posts")
    fun getCommunityPosts(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) category: String?,
        @RequestParam(required = false) userId: Long?
    ): ResponseEntity<Any> {
        return try {
            val posts = if (category != null) {
                communityPostRepository.findByCategoryOrderByCreatedAtDesc(category)
            } else {
                communityPostRepository.findAll().sortedByDescending { it.createdAt }
            }
            
            val paginatedPosts = posts.drop(page * size).take(size)
            
            val enriched = paginatedPosts.map { post -> communityPostView(post, userId) }
            ResponseEntity.ok(mapOf(
                "posts" to enriched,
                "totalPosts" to posts.size,
                "page" to page,
                "size" to size,
                "hasMore" to (posts.size > (page + 1) * size)
            ))
        } catch (e: Exception) {
            println("Get community posts error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "게시물을 불러오지 못했습니다."))
        }
    }

    @PostMapping("/posts")
    fun createPost(@RequestBody request: CreatePostRequest): ResponseEntity<Any> {
        return try {
            println("Create community post request received")
            
            val user = userRepository.findById(request.userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val session = if (request.sessionId != null) {
                sessionRepository.findById(request.sessionId)
            } else {
                java.util.Optional.empty()
            }
            if (session.isPresent && session.get().userId != request.userId) {
                return ResponseEntity.status(403).body(mapOf("error" to "다른 사용자의 세션은 공유할 수 없습니다."))
            }

            val post = com.lightleaping.bizenglish.domain.community.CommunityPost(
                id = 0L,
                userId = request.userId,
                title = request.title,
                content = request.content,
                category = request.category ?: "general",
                sessionId = request.sessionId,
                likes = 0,
                views = 0,
                createdAt = java.time.LocalDateTime.now(),
                updatedAt = java.time.LocalDateTime.now()
            )

            val savedPost = communityPostRepository.save(post)
            println("Post created successfully: ${savedPost.id}")

            ResponseEntity.ok(savedPost)
        } catch (e: Exception) {
            println("Create post error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "게시물을 등록하지 못했습니다."))
        }
    }

    @PostMapping("/scenarios/share")
    fun shareScenarioTopic(@RequestBody request: ShareScenarioTopicRequest): ResponseEntity<Any> {
        val session = scenarioSessionRepository.findBySessionId(request.sessionId)
            ?: return ResponseEntity.notFound().build()
        if (session.userId != request.userId) {
            return ResponseEntity.status(403).body(mapOf("error" to "다른 사용자의 시나리오는 공유할 수 없습니다."))
        }
        if (!session.isCompleted) {
            return ResponseEntity.badRequest().body(mapOf("error" to "완료한 시나리오만 공유할 수 있습니다."))
        }
        communityPostRepository.findByUserIdAndSourceSessionId(request.userId, request.sessionId)?.let {
            return ResponseEntity.ok(communityPostView(it, request.userId) + ("alreadyShared" to true))
        }
        val note = request.note?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
        val content = buildString {
            append("업무 상황: ${session.description}\n")
            append("난이도: ${difficultyLabel(session.difficulty)}\n")
            append("이 주제로 나만의 대화를 새로 연습할 수 있어요.")
            if (note != null) append("\n\n공유자의 학습 메모: $note")
        }
        val post = communityPostRepository.save(
            com.lightleaping.bizenglish.domain.community.CommunityPost(
                userId = request.userId,
                title = "연습 주제 · ${session.title}",
                content = content,
                category = "scenario-share",
                sourceSessionId = session.sessionId,
                scenarioTopic = session.title,
                scenarioType = session.scenarioType,
                scenarioDifficulty = session.difficulty
            )
        )
        return ResponseEntity.ok(communityPostView(post, request.userId) + ("alreadyShared" to false))
    }

    @GetMapping("/posts/{postId}")
    fun getPost(@PathVariable postId: Long): ResponseEntity<Any> {
        return try {
            val post = communityPostRepository.findById(postId)
            if (post.isPresent) {
                // 조회수 증가
                val updatedPost = post.get().copy(views = post.get().views + 1)
                communityPostRepository.save(updatedPost)
                
                ResponseEntity.ok(communityPostView(updatedPost, null))
            } else {
                ResponseEntity.notFound().build()
            }
        } catch (e: Exception) {
            println("Get post error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "게시물을 불러오지 못했습니다."))
        }
    }

    @PostMapping("/posts/{postId}/like")
    fun likePost(@PathVariable postId: Long, @RequestBody request: LikePostRequest): ResponseEntity<Any> {
        return try {
            val post = communityPostRepository.findById(postId)
            if (!post.isPresent) {
                return ResponseEntity.notFound().build()
            }

            val existing = communityPostLikeRepository.findByPostIdAndUserId(postId, request.userId)
            val liked = if (existing == null) {
                communityPostLikeRepository.save(CommunityPostLike(postId = postId, userId = request.userId))
                true
            } else {
                communityPostLikeRepository.delete(existing)
                false
            }
            val likes = communityPostLikeRepository.countByPostId(postId).toInt()
            communityPostRepository.save(post.get().copy(likes = likes))

            ResponseEntity.ok(mapOf(
                "success" to true,
                "likes" to likes,
                "liked" to liked
            ))
        } catch (e: Exception) {
            println("Like post error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "좋아요를 반영하지 못했습니다."))
        }
    }

    @GetMapping("/posts/{postId}/comments")
    fun getPostComments(@PathVariable postId: Long): ResponseEntity<Any> {
        return try {
            val comments = communityCommentRepository.findByPostIdOrderByCreatedAtAsc(postId)
            ResponseEntity.ok(comments.map { comment ->
                val author = userRepository.findById(comment.userId).orElse(null)
                mapOf(
                    "id" to comment.id,
                    "postId" to comment.postId,
                    "userId" to comment.userId,
                    "authorName" to (author?.displayName ?: "사용자"),
                    "content" to comment.content,
                    "createdAt" to comment.createdAt
                )
            })
        } catch (e: Exception) {
            println("Get post comments error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "댓글을 불러오지 못했습니다."))
        }
    }

    @PostMapping("/posts/{postId}/comments")
    fun createComment(@PathVariable postId: Long, @RequestBody request: CreateCommentRequest): ResponseEntity<Any> {
        return try {
            println("Create community comment request received: postId=$postId")
            
            val user = userRepository.findById(request.userId)
            if (!user.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "User not found"))
            }

            val post = communityPostRepository.findById(postId)
            if (!post.isPresent) {
                return ResponseEntity.badRequest().body(mapOf("error" to "Post not found"))
            }

            val comment = com.lightleaping.bizenglish.domain.community.CommunityComment(
                id = 0L,
                postId = postId,
                userId = request.userId,
                content = request.content,
                createdAt = java.time.LocalDateTime.now()
            )

            val savedComment = communityCommentRepository.save(comment)
            println("Comment created successfully: ${savedComment.id}")

            ResponseEntity.ok(savedComment)
        } catch (e: Exception) {
            println("Create comment error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to "댓글을 등록하지 못했습니다."))
        }
    }

    @PostMapping("/posts/{postId}/report")
    fun reportPost(@PathVariable postId: Long, @RequestBody request: ReportPostRequest): ResponseEntity<Any> {
        if (!userRepository.existsById(request.userId)) return ResponseEntity.badRequest().body(mapOf("error" to "사용자 정보를 확인해 주세요."))
        if (!communityPostRepository.existsById(postId)) return ResponseEntity.notFound().build()
        val allowedReasons = setOf("spam", "abuse", "privacy", "misinformation", "other")
        val reason = request.reason.lowercase().takeIf { it in allowedReasons } ?: "other"
        val existing = communityPostReportRepository.findByPostIdAndUserId(postId, request.userId)
        if (existing != null) return ResponseEntity.ok(mapOf("success" to true, "alreadyReported" to true))
        communityPostReportRepository.save(CommunityPostReport(postId = postId, userId = request.userId, reason = reason))
        return ResponseEntity.ok(mapOf("success" to true, "alreadyReported" to false))
    }

    @GetMapping("/categories")
    fun getCategories(): ResponseEntity<Any> {
        return try {
            val categories = listOf(
                "general", "scenario-share", "tips", "questions", "achievements", "feedback"
            )
            ResponseEntity.ok(categories)
        } catch (e: Exception) {
            println("Get categories error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/trending")
    fun getTrendingPosts(): ResponseEntity<Any> {
        return try {
            val trendingPosts = communityPostRepository.findAll()
                .sortedByDescending { it.likes }
                .take(10)
            
            ResponseEntity.ok(trendingPosts)
        } catch (e: Exception) {
            println("Get trending posts error: ${e.message}")
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    private fun communityPostView(post: com.lightleaping.bizenglish.domain.community.CommunityPost, userId: Long?): Map<String, Any?> {
        val author = userRepository.findById(post.userId).orElse(null)
        return mapOf(
            "id" to post.id,
            "userId" to post.userId,
            "authorName" to (author?.displayName ?: "사용자"),
            "title" to post.title,
            "content" to post.content,
            "category" to post.category,
            "sessionId" to post.sessionId,
            "sourceSessionId" to post.sourceSessionId,
            "scenarioTopic" to post.scenarioTopic,
            "scenarioType" to post.scenarioType,
            "scenarioDifficulty" to post.scenarioDifficulty,
            "likes" to communityPostLikeRepository.countByPostId(post.id),
            "comments" to communityCommentRepository.countByPostId(post.id),
            "views" to post.views,
            "likedByMe" to (userId != null && communityPostLikeRepository.findByPostIdAndUserId(post.id, userId) != null),
            "createdAt" to post.createdAt,
            "updatedAt" to post.updatedAt
        )
    }

    private fun difficultyLabel(value: String): String = when (value.lowercase()) {
        "beginner" -> "초급"
        "advanced" -> "고급"
        else -> "중급"
    }
}

data class ShareScenarioTopicRequest(
    val userId: Long,
    val sessionId: String,
    val note: String? = null
)

data class CreatePostRequest(
    val userId: Long,
    val title: String,
    val content: String,
    val category: String? = null,
    val sessionId: Long? = null
)

data class LikePostRequest(
    val userId: Long
)

data class CreateCommentRequest(
    val userId: Long,
    val content: String
)

data class ReportPostRequest(val userId: Long, val reason: String = "other")
