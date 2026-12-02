package com.lightleaping.bizenglish.application

import com.lightleaping.bizenglish.domain.PasswordResetToken
import com.lightleaping.bizenglish.domain.PasswordResetTokenRepository
import com.lightleaping.bizenglish.domain.UserRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class PasswordResetService(
    private val users: UserRepository,
    private val tokens: PasswordResetTokenRepository,
    private val mailSender: JavaMailSender,
    private val passwordEncoder: PasswordEncoder,
    @Value("\${app.frontend-url:http://localhost:3000}") private val frontendUrl: String,
    @Value("\${spring.mail.username:}") private val fromAddress: String
) {
    @Transactional
    fun request(email: String) {
        val user = users.findByEmail(email.trim().lowercase()) ?: return
        tokens.findByUserIdAndUsedAtIsNull(user.id).forEach { tokens.save(it.copy(usedAt = Instant.now())) }
        val rawToken = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        tokens.save(PasswordResetToken(userId = user.id, tokenHash = hash(rawToken), expiresAt = Instant.now().plus(30, ChronoUnit.MINUTES)))
        val message = SimpleMailMessage().apply {
            from = fromAddress
            setTo(user.email)
            subject = "[BizTalk AI] 비밀번호 재설정"
            text = "아래 링크는 30분 동안 한 번만 사용할 수 있습니다.\n\n${frontendUrl.trimEnd('/')}/?resetToken=$rawToken\n\n요청하지 않았다면 이 메일을 무시하세요."
        }
        mailSender.send(message)
    }

    @Transactional
    fun confirm(rawToken: String, newPassword: String) {
        require(newPassword.length >= 8) { "비밀번호는 8자 이상이어야 합니다." }
        val token = tokens.findByTokenHash(hash(rawToken)) ?: throw IllegalArgumentException("유효하지 않은 재설정 링크입니다.")
        require(token.usedAt == null && token.expiresAt.isAfter(Instant.now())) { "재설정 링크가 만료되었거나 이미 사용되었습니다." }
        val user = users.findById(token.userId).orElseThrow { IllegalArgumentException("사용자를 찾을 수 없습니다.") }
        users.save(user.copy(passwordHash = passwordEncoder.encode(newPassword)))
        tokens.save(token.copy(usedAt = Instant.now()))
    }

    @Transactional(readOnly = true)
    fun validate(rawToken: String) {
        require(rawToken.isNotBlank()) { "유효하지 않은 재설정 링크입니다." }
        val token = tokens.findByTokenHash(hash(rawToken))
            ?: throw IllegalArgumentException("유효하지 않은 재설정 링크입니다.")
        require(token.usedAt == null && token.expiresAt.isAfter(Instant.now())) {
            "재설정 링크가 만료되었거나 이미 사용되었습니다."
        }
    }

    private fun hash(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(StandardCharsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
