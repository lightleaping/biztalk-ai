package com.lightleaping.bizenglish.domain.stage

import jakarta.persistence.*

@Entity
@Table(name = "choices")
data class Choice(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,

    @Column(nullable = false)
    val stageId: Long,

    @Column(nullable = false, columnDefinition = "TEXT")
    val text: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val impact: String // JSON string
)
