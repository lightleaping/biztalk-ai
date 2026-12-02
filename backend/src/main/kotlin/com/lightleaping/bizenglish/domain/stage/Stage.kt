package com.lightleaping.bizenglish.domain.stage

import jakarta.persistence.*

@Entity
@Table(name = "stages")
data class Stage(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0L,

    @Column(nullable = false)
    val scenarioId: Long,

    @Column(nullable = false)
    val stageNumber: Int,

    @Column(nullable = false)
    val title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val description: String,

    @Column(nullable = false)
    val characterId: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    val message: String,

    @Column(nullable = false)
    val isFreeInput: Boolean = true,

    @Column(nullable = false, columnDefinition = "TEXT")
    val objectives: String = "[]", // JSON string

    @Column(columnDefinition = "TEXT")
    val choices: String? = null, // JSON string

    @Column(nullable = false)
    val orderNo: Int = 0
)
