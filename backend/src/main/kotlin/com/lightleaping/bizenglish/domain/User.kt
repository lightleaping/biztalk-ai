package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "users")
data class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,
    
    @Column(unique = true, nullable = false)
    val email: String,
    
    @Column(nullable = false)
    val passwordHash: String,
    
    @Column(nullable = false)
    val displayName: String,

    @Lob
    @Column(name = "avatar_url", columnDefinition = "LONGTEXT")
    val avatarUrl: String? = null,

    @Column(columnDefinition = "TEXT")
    val bio: String? = null,
    
    @Column(nullable = false)
    val createdAt: Instant = Instant.now()
)
