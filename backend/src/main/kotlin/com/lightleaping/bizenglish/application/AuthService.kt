package com.lightleaping.bizenglish.application

import com.lightleaping.bizenglish.domain.User
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class EmailAlreadyUsedException: RuntimeException("Email already used")
class InvalidCredentialsException: RuntimeException("Invalid email or password")

@Service
@Transactional(readOnly = true)
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: BCryptPasswordEncoder = BCryptPasswordEncoder()
) : AuthServiceInterface {
    
    @Transactional(readOnly = false)
    override fun signup(email: String, rawPassword: String, displayName: String): User {
        println("═══════════════════════════════════════════════════════")
        println("🔐 AuthService.signup 호출됨")
        println("   Email: $email")
        println("   DisplayName: $displayName")
        println("═══════════════════════════════════════════════════════")
        
        try {
            println("📋 기존 사용자 확인 중...")
            val existingUser = userRepository.findByEmail(email)
            if (existingUser != null) {
                println("❌ 사용자 이미 존재함: $email")
                throw EmailAlreadyUsedException()
            }
            println("✅ 새 사용자 생성 시작...")
            
            println("🔒 비밀번호 해싱 중...")
            val hash = passwordEncoder.encode(rawPassword)
            println("✅ 비밀번호 해싱 완료")
            
            println("💾 User 객체 생성 중...")
            val user = User(id = 0L, email = email, passwordHash = hash, displayName = displayName)
            println("   User 객체: id=${user.id}, email=${user.email}, displayName=${user.displayName}")
            
            println("💾 데이터베이스에 저장 중...")
            val savedUser = userRepository.save(user)
            println("✅ 사용자 저장 완료! ID: ${savedUser.id}")
            println("═══════════════════════════════════════════════════════")
            
            return savedUser
        } catch (e: Exception) {
            println("❌❌❌ 회원가입 중 예외 발생 ❌❌❌")
            println("   예외 타입: ${e.javaClass.name}")
            println("   예외 메시지: ${e.message}")
            println("   스택 트레이스:")
            e.printStackTrace()
            println("═══════════════════════════════════════════════════════")
            throw e
        }
    }

    override fun login(email: String, rawPassword: String): User {
        val user = userRepository.findByEmail(email) ?: throw InvalidCredentialsException()
        if (!passwordEncoder.matches(rawPassword, user.passwordHash)) throw InvalidCredentialsException()
        return user
    }

    override fun getUserById(userId: Long): User {
        return userRepository.findById(userId).orElseThrow { InvalidCredentialsException() }
    }
    
    @Transactional(readOnly = false)
    override fun guestLogin(): User {
        println("═══════════════════════════════════════════════════════")
        println("👤 AuthService.guestLogin 호출됨")
        println("═══════════════════════════════════════════════════════")
        
        try {
            // 게스트 이메일 패턴: guest_<timestamp>@guest.local
            val guestEmail = "guest_${System.currentTimeMillis()}@guest.local"
            val guestDisplayName = "Guest"
            
            println("📋 게스트 사용자 확인 중...")
            // 기존 게스트 사용자가 있으면 재사용 (또는 새로 생성)
            val user = User(
                id = 0L,
                email = guestEmail,
                passwordHash = passwordEncoder.encode("guest_password_${System.currentTimeMillis()}"), // 랜덤 비밀번호
                displayName = guestDisplayName
            )
            
            println("💾 게스트 사용자 저장 중...")
            val savedUser = userRepository.save(user)
            println("✅ 게스트 사용자 저장 완료! ID: ${savedUser.id}")
            println("═══════════════════════════════════════════════════════")
            
            return savedUser
        } catch (e: Exception) {
            println("❌❌❌ 게스트 로그인 중 예외 발생 ❌❌❌")
            println("   예외 타입: ${e.javaClass.name}")
            println("   예외 메시지: ${e.message}")
            println("   스택 트레이스:")
            e.printStackTrace()
            println("═══════════════════════════════════════════════════════")
            throw e
        }
    }

    @Transactional(readOnly = false)
    override fun socialLogin(email: String, displayName: String): User {
        userRepository.findByEmail(email)?.let { return it }
        return userRepository.save(
            User(
                email = email,
                passwordHash = passwordEncoder.encode("oauth_${java.util.UUID.randomUUID()}"),
                displayName = displayName.ifBlank { email.substringBefore('@') }
            )
        )
    }

    @Transactional(readOnly = false)
    override fun changePassword(userId: Long, currentPassword: String, newPassword: String) {
        require(newPassword.length >= 8) { "새 비밀번호는 8자 이상이어야 합니다." }
        val user = userRepository.findById(userId).orElseThrow { InvalidCredentialsException() }
        if (!passwordEncoder.matches(currentPassword, user.passwordHash)) throw InvalidCredentialsException()
        userRepository.save(user.copy(passwordHash = passwordEncoder.encode(newPassword)))
    }
}

// 테스트용 AuthService는 테스트 디렉토리로 이동
