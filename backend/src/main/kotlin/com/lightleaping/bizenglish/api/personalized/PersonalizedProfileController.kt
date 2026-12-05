package com.lightleaping.bizenglish.api.personalized

import com.lightleaping.bizenglish.domain.PersonalizedProfile
import com.lightleaping.bizenglish.domain.PersonalizedProfileRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/personalized")
class PersonalizedProfileController(
    private val profileRepository: PersonalizedProfileRepository
) {

    @PostMapping("/profile")
    fun createOrUpdateProfile(@RequestBody request: CreateProfileRequest): ResponseEntity<Any> {
        return try {
            val existingProfile = profileRepository.findByUserId(request.userId)
            
            val profile = if (existingProfile != null) {
                existingProfile.copy(
                    level = request.level ?: existingProfile.level,
                    bio = request.bio ?: existingProfile.bio,
                    learningGoals = request.learningGoals ?: existingProfile.learningGoals,
                    weakAreas = request.weakAreas ?: existingProfile.weakAreas,
                    strongAreas = request.strongAreas ?: existingProfile.strongAreas,
                    learningStyle = request.learningStyle ?: existingProfile.learningStyle,
                    preferredDifficulty = request.preferredDifficulty ?: existingProfile.preferredDifficulty,
                    businessRole = request.businessRole ?: existingProfile.businessRole,
                    industry = request.industry ?: existingProfile.industry,
                    workExperience = request.workExperience ?: existingProfile.workExperience,
                    nativeLanguage = request.nativeLanguage ?: existingProfile.nativeLanguage,
                    interests = request.interests ?: existingProfile.interests,
                    characterPreferences = request.characterPreferences ?: existingProfile.characterPreferences,
                    scenarioPreferences = request.scenarioPreferences ?: existingProfile.scenarioPreferences,
                    studyTime = request.studyTime ?: existingProfile.studyTime,
                    sessionLength = request.sessionLength ?: existingProfile.sessionLength,
                    frequency = request.frequency ?: existingProfile.frequency,
                    updatedAt = java.time.LocalDateTime.now()
                )
            } else {
                PersonalizedProfile(
                    userId = request.userId,
                    level = request.level ?: 1,
                    bio = request.bio,
                    learningStyle = request.learningStyle ?: "mixed",
                    preferredDifficulty = request.preferredDifficulty ?: "intermediate",
                    businessRole = request.businessRole ?: "general",
                    industry = request.industry ?: "technology",
                    workExperience = request.workExperience ?: 0,
                    nativeLanguage = request.nativeLanguage ?: "ko",
                    studyTime = request.studyTime ?: "evening",
                    sessionLength = request.sessionLength ?: 15,
                    frequency = request.frequency ?: "daily",
                    learningGoals = request.learningGoals ?: emptyList(),
                    weakAreas = request.weakAreas ?: emptyList(),
                    strongAreas = request.strongAreas ?: emptyList(),
                    interests = request.interests ?: emptyList(),
                    characterPreferences = request.characterPreferences ?: emptyMap(),
                    scenarioPreferences = request.scenarioPreferences ?: emptyMap()
                )
            }
            
            val savedProfile = profileRepository.save(profile)
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "profile" to mapOf(
                    "id" to savedProfile.id,
                    "userId" to savedProfile.userId,
                    "level" to savedProfile.level,
                    "bio" to savedProfile.bio,
                    "learningStyle" to savedProfile.learningStyle,
                    "preferredDifficulty" to savedProfile.preferredDifficulty,
                    "businessRole" to savedProfile.businessRole,
                    "industry" to savedProfile.industry,
                    "workExperience" to savedProfile.workExperience,
                    "nativeLanguage" to savedProfile.nativeLanguage,
                    "studyTime" to savedProfile.studyTime,
                    "sessionLength" to savedProfile.sessionLength,
                    "frequency" to savedProfile.frequency,
                    "learningGoals" to savedProfile.learningGoals,
                    "weakAreas" to savedProfile.weakAreas,
                    "strongAreas" to savedProfile.strongAreas,
                    "interests" to savedProfile.interests,
                    "characterPreferences" to savedProfile.characterPreferences,
                    "scenarioPreferences" to savedProfile.scenarioPreferences
                )
            ))
        } catch (e: Exception) {
            println("Profile creation error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }

    @GetMapping("/profile/{userId}")
    fun getProfile(@PathVariable userId: Long): ResponseEntity<Any> {
        return try {
            val profile = profileRepository.findByUserId(userId)
            if (profile == null) {
                return ResponseEntity.notFound().build()
            }
            
            ResponseEntity.ok(mapOf(
                "success" to true,
                "profile" to mapOf(
                    "id" to profile.id,
                    "userId" to profile.userId,
                    "level" to profile.level,
                    "bio" to profile.bio,
                    "learningStyle" to profile.learningStyle,
                    "preferredDifficulty" to profile.preferredDifficulty,
                    "businessRole" to profile.businessRole,
                    "industry" to profile.industry,
                    "workExperience" to profile.workExperience,
                    "nativeLanguage" to profile.nativeLanguage,
                    "studyTime" to profile.studyTime,
                    "sessionLength" to profile.sessionLength,
                    "frequency" to profile.frequency,
                    "learningGoals" to profile.learningGoals,
                    "weakAreas" to profile.weakAreas,
                    "strongAreas" to profile.strongAreas,
                    "interests" to profile.interests,
                    "characterPreferences" to profile.characterPreferences,
                    "scenarioPreferences" to profile.scenarioPreferences
                )
            ))
        } catch (e: Exception) {
            println("Profile retrieval error: ${e.message}")
            e.printStackTrace()
            ResponseEntity.status(500).body(mapOf("error" to e.message))
        }
    }
}

data class CreateProfileRequest(
    val userId: Long,
    val level: Int? = null,
    val bio: String? = null,
    val learningStyle: String? = null,
    val preferredDifficulty: String? = null,
    val businessRole: String? = null,
    val industry: String? = null,
    val workExperience: Int? = null,
    val nativeLanguage: String? = null,
    val studyTime: String? = null,
    val sessionLength: Int? = null,
    val frequency: String? = null,
    val learningGoals: List<String>? = null,
    val weakAreas: List<String>? = null,
    val strongAreas: List<String>? = null,
    val interests: List<String>? = null,
    val characterPreferences: Map<String, Int>? = null,
    val scenarioPreferences: Map<String, Int>? = null
)
