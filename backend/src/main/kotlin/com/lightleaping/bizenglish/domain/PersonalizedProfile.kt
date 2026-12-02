package com.lightleaping.bizenglish.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "personalized_profiles")
data class PersonalizedProfile(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false, unique = true)
    val userId: Long,
    
    @Column(name = "level", nullable = false)
    val level: Int = 1,
    
    @Column(name = "points", nullable = false)
    val points: Int = 0,
    
    @Column(name = "bio", length = 500)
    val bio: String? = null,
    
    // 학습 관련
    @ElementCollection
    @CollectionTable(name = "learning_goals", joinColumns = [JoinColumn(name = "profile_id")])
    @Column(name = "goal")
    val learningGoals: List<String> = emptyList(),
    
    @ElementCollection
    @CollectionTable(name = "weak_areas", joinColumns = [JoinColumn(name = "profile_id")])
    @Column(name = "area")
    val weakAreas: List<String> = emptyList(),
    
    @ElementCollection
    @CollectionTable(name = "strong_areas", joinColumns = [JoinColumn(name = "profile_id")])
    @Column(name = "area")
    val strongAreas: List<String> = emptyList(),
    
    @Column(name = "learning_style")
    val learningStyle: String = "mixed", // visual, auditory, kinesthetic, mixed
    
    @Column(name = "preferred_difficulty")
    val preferredDifficulty: String = "intermediate",
    
    // 비즈니스 관련
    @Column(name = "business_role")
    val businessRole: String = "general",
    
    @Column(name = "industry")
    val industry: String = "technology",
    
    @Column(name = "work_experience")
    val workExperience: Int = 0,
    
    @Column(name = "native_language")
    val nativeLanguage: String = "ko",
    
    // 선호도
    @ElementCollection
    @CollectionTable(name = "interests", joinColumns = [JoinColumn(name = "profile_id")])
    @Column(name = "interest")
    val interests: List<String> = emptyList(),
    
    @ElementCollection
    @CollectionTable(name = "character_preferences", joinColumns = [JoinColumn(name = "profile_id")])
    @MapKeyColumn(name = "character_type")
    @Column(name = "preference_score")
    val characterPreferences: Map<String, Int> = emptyMap(),
    
    @ElementCollection
    @CollectionTable(name = "scenario_preferences", joinColumns = [JoinColumn(name = "profile_id")])
    @MapKeyColumn(name = "scenario_type")
    @Column(name = "preference_score")
    val scenarioPreferences: Map<String, Int> = emptyMap(),
    
    // 학습 패턴
    @Column(name = "study_time")
    val studyTime: String = "evening", // morning, afternoon, evening
    
    @Column(name = "session_length")
    val sessionLength: Int = 15, // preferred session duration in minutes
    
    @Column(name = "frequency")
    val frequency: String = "daily", // daily, weekly, etc.
    
    // 성과 데이터
    @Column(name = "total_sessions")
    val totalSessions: Int = 0,
    
    @Column(name = "completed_sessions")
    val completedSessions: Int = 0,
    
    @Column(name = "average_score")
    val averageScore: Double = 0.0,
    
    @Column(name = "current_streak")
    val currentStreak: Int = 0,
    
    @Column(name = "longest_streak")
    val longestStreak: Int = 0,
    
    @Column(name = "last_study_date")
    val lastStudyDate: LocalDateTime? = null,
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "updated_at")
    val updatedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "performance_data")
data class PerformanceData(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "session_id")
    val sessionId: String,
    
    @Column(name = "scenario_type")
    val scenarioType: String,
    
    @Column(name = "score")
    val score: Int,
    
    @Column(name = "duration")
    val duration: Int, // in minutes
    
    @Column(name = "difficulty")
    val difficulty: String,
    
    @ElementCollection
    @CollectionTable(name = "skill_scores", joinColumns = [JoinColumn(name = "performance_id")])
    @MapKeyColumn(name = "skill")
    @Column(name = "score")
    val skillScores: Map<String, Int> = emptyMap(),
    
    @ElementCollection
    @CollectionTable(name = "improvement_areas", joinColumns = [JoinColumn(name = "performance_id")])
    @Column(name = "area")
    val improvementAreas: List<String> = emptyList(),
    
    @Column(name = "completed_at")
    val completedAt: LocalDateTime = LocalDateTime.now()
)

@Entity
@Table(name = "learning_insights")
data class LearningInsight(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
    
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    
    @Column(name = "insight_type")
    val insightType: String, // pattern, recommendation, achievement, warning
    
    @Column(name = "title")
    val title: String,
    
    @Column(name = "description", length = 1000)
    val description: String,
    
    @Column(name = "priority")
    val priority: String = "medium", // low, medium, high
    
    @Column(name = "actionable")
    val actionable: Boolean = true,
    
    @ElementCollection
    @CollectionTable(name = "insight_data", joinColumns = [JoinColumn(name = "insight_id")])
    @MapKeyColumn(name = "data_key")
    @Column(name = "data_value")
    val data: Map<String, String> = emptyMap(),
    
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @Column(name = "is_read")
    val isRead: Boolean = false
)
