package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "audio_files")
data class AudioFile(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "file_name", nullable = false)
    val fileName: String,
    
    @Column(name = "file_path", nullable = false)
    val filePath: String,
    
    @Column(name = "file_size")
    val fileSize: Long,
    
    @Column(name = "duration")
    val duration: Double, // 초 단위
    
    @Column(name = "audio_format")
    val audioFormat: String, // mp3, wav, ogg
    
    @Column(name = "quality")
    val quality: String, // high, medium, low
    
    @Column(name = "language")
    val language: String, // en-US, ko-KR 등
    
    @Column(name = "transcription", columnDefinition = "TEXT")
    val transcription: String? = null, // STT 결과
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "expires_at")
    val expiresAt: LocalDateTime? = null // 임시 파일 만료 시간
)
