package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "ending_collection")
data class EndingCollection(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "total_endings")
    val totalEndings: Int = 0,
    
    @Column(name = "unlocked_endings")
    val unlockedEndings: Int = 0,
    
    @Column(name = "perfect_endings")
    val perfectEndings: Int = 0,
    
    @Column(name = "secret_endings")
    val secretEndings: Int = 0,
    
    @Column(name = "collection_progress")
    val collectionProgress: Double = 0.0, // 0.0 - 100.0
    
    @Column(name = "last_updated")
    val lastUpdated: LocalDateTime = LocalDateTime.now()
)
