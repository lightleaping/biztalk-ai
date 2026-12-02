package com.lightleaping.bizenglish.api.user

import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class UserProfileUpdateRequest(
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null
)

@RestController
@RequestMapping("/api/v1/profile")
class UserProfileController(private val userRepository: UserRepository) {
    @GetMapping
    fun getProfile(authentication: Authentication?): ResponseEntity<Any> {
        val userId = authentication?.principal as? Long ?: return unauthorized()
        val user = userRepository.findById(userId).orElse(null) ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(profileBody(user))
    }

    @PutMapping
    fun updateProfile(
        authentication: Authentication?,
        @RequestBody request: UserProfileUpdateRequest
    ): ResponseEntity<Any> {
        val userId = authentication?.principal as? Long ?: return unauthorized()
        val user = userRepository.findById(userId).orElse(null) ?: return ResponseEntity.notFound().build()
        val name = request.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: user.displayName
        if (name.length > 80) return ResponseEntity.badRequest().body(mapOf("message" to "이름은 80자 이하여야 합니다."))
        val avatar = request.avatarUrl?.trim()
        if (avatar != null && avatar.length > 1_500_000) {
            return ResponseEntity.badRequest().body(mapOf("message" to "프로필 사진 용량이 너무 큽니다."))
        }
        if (avatar != null && avatar.isNotEmpty() && !avatar.startsWith("/assets/profile-avatars/") && !avatar.startsWith("data:image/")) {
            return ResponseEntity.badRequest().body(mapOf("message" to "지원하지 않는 프로필 사진 형식입니다."))
        }
        val bio = request.bio?.trim()
        if (bio != null && bio.length > 1000) return ResponseEntity.badRequest().body(mapOf("message" to "자기소개는 1,000자 이하여야 합니다."))
        val saved = userRepository.save(user.copy(displayName = name, avatarUrl = avatar ?: user.avatarUrl, bio = bio ?: user.bio))
        return ResponseEntity.ok(profileBody(saved))
    }

    private fun profileBody(user: com.lightleaping.bizenglish.domain.User) = mapOf(
        "userId" to user.id,
        "email" to user.email,
        "displayName" to user.displayName,
        "avatarUrl" to user.avatarUrl,
        "bio" to user.bio
    )

    private fun unauthorized(): ResponseEntity<Any> =
        ResponseEntity.status(401).body(mapOf("message" to "로그인이 필요합니다."))
}
