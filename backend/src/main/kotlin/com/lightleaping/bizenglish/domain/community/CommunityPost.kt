package com.lightleaping.bizenglish.domain.community

import jakarta.persistence.*

@Entity
@Table(name = "community_posts")
data class CommunityPost(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,

    @Column(nullable = false)
    val userId: Long,

    @Column(nullable = false)
    val title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val content: String,

    @Column(nullable = false)
    val category: String,

    @Column
    val sessionId: Long? = null,

    @Column(name = "source_session_id", length = 100)
    val sourceSessionId: String? = null,

    @Column(name = "scenario_topic", length = 255)
    val scenarioTopic: String? = null,

    @Column(name = "scenario_type", length = 30)
    val scenarioType: String? = null,

    @Column(name = "scenario_difficulty", length = 30)
    val scenarioDifficulty: String? = null,

    @Column(nullable = false)
    val likes: Int = 0,

    @Column(nullable = false)
    val views: Int = 0,

    @Column(nullable = false)
    val createdAt: java.time.LocalDateTime = java.time.LocalDateTime.now(),

    @Column(nullable = false)
    val updatedAt: java.time.LocalDateTime = java.time.LocalDateTime.now()
)
