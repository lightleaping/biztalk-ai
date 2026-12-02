package com.lightleaping.bizenglish.api.auth

import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.web.bind.annotation.*
import org.springframework.context.annotation.Profile
import org.springframework.security.crypto.password.PasswordEncoder

@RestController
@RequestMapping("/test")
@Profile("dev")
class DatabaseTestController(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {
    
    @GetMapping("/db")
    fun testDatabase(): Map<String, Any> {
        return try {
            val count = userRepository.count()
            mapOf("status" to "success", "userCount" to count)
        } catch (e: Exception) {
            mapOf("status" to "error", "error" to (e.message ?: "Unknown error"), "details" to e.toString())
        }
    }
    
    @PostMapping("/simple-signup")
    fun simpleSignup(@RequestBody req: Map<String, String>): Map<String, Any> {
        return try {
            val email = req["email"] ?: "test@example.com"
            val password = req["password"] ?: "password123"
            val displayName = req["displayName"] ?: "testuser"
            
            val user = com.lightleaping.bizenglish.domain.User(
                id = 0L,
                email = email,
                passwordHash = passwordEncoder.encode(password),
                displayName = displayName
            )
            
            val savedUser = userRepository.save(user)
            mapOf("status" to "success", "userId" to savedUser.id, "email" to savedUser.email)
        } catch (e: Exception) {
            mapOf("status" to "error", "error" to (e.message ?: "Unknown error"), "details" to e.toString())
        }
    }
}
