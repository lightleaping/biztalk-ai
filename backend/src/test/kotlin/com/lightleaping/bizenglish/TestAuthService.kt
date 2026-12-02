package com.lightleaping.bizenglish

import com.lightleaping.bizenglish.application.AuthServiceInterface
import com.lightleaping.bizenglish.application.EmailAlreadyUsedException
import com.lightleaping.bizenglish.application.InvalidCredentialsException
import com.lightleaping.bizenglish.domain.User
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class TestAuthService(
    private val userRepository: TestUserRepository,
    private val passwordEncoder: BCryptPasswordEncoder = BCryptPasswordEncoder()
) : AuthServiceInterface {
    override fun signup(email: String, rawPassword: String, displayName: String): User {
        if (userRepository.findByEmail(email) != null) throw EmailAlreadyUsedException()
        val hash = passwordEncoder.encode(rawPassword)
        return userRepository.save(User(id = 0L, email = email, passwordHash = hash, displayName = displayName))
    }

    override fun login(email: String, rawPassword: String): User {
        val user = userRepository.findByEmail(email) ?: throw InvalidCredentialsException()
        if (!passwordEncoder.matches(rawPassword, user.passwordHash)) throw InvalidCredentialsException()
        return user
    }

    override fun getUserById(userId: Long): User {
        return userRepository.findById(userId) ?: throw InvalidCredentialsException()
    }

    override fun changePassword(userId: Long, currentPassword: String, newPassword: String) {
        val user = getUserById(userId)
        if (!passwordEncoder.matches(currentPassword, user.passwordHash)) throw InvalidCredentialsException()
        userRepository.save(user.copy(passwordHash = passwordEncoder.encode(newPassword)))
    }

    override fun guestLogin(): User {
        val guestId = System.nanoTime()
        return userRepository.save(
            User(
                id = 0L,
                email = "guest_$guestId@guest.local",
                passwordHash = passwordEncoder.encode("guest-$guestId"),
                displayName = "Guest"
            )
        )
    }

    override fun socialLogin(email: String, displayName: String): User {
        return userRepository.findByEmail(email) ?: userRepository.save(
            User(id = 0L, email = email, passwordHash = passwordEncoder.encode("social-test"), displayName = displayName)
        )
    }
}
