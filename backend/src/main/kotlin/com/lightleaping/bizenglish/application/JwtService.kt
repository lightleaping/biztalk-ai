package com.lightleaping.bizenglish.application

import com.lightleaping.bizenglish.domain.RefreshToken
import com.lightleaping.bizenglish.domain.RefreshTokenRepository
import io.jsonwebtoken.Claims
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.SignatureAlgorithm
import io.jsonwebtoken.security.Keys
import io.jsonwebtoken.io.Decoders
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.slf4j.LoggerFactory
import java.security.Key
import java.security.SecureRandom
import java.time.LocalDateTime
import java.util.*

@Service
class JwtService(
    private val refreshTokenRepository: RefreshTokenRepository
) {
    
    @Value("\${jwt.base64-secret:#{null}}")
    private var base64Secret: String? = null
    
    @Value("\${jwt.secret:}")
    private lateinit var secretKey: String
    
    @Value("\${jwt.expiration:3600000}") // 1 hour
    private var expiration: Long = 3600000
    
    @Value("\${jwt.refresh-expiration:604800000}") // 7 days
    private var refreshExpiration: Long = 604800000
    
    private val logger = LoggerFactory.getLogger(JwtService::class.java)
    private val secureRandom = SecureRandom()
    private val key: Key by lazy {
        try {
            val encodedSecret = base64Secret?.takeIf { it.isNotBlank() }
            val secretToUse = encodedSecret ?: secretKey
            require(secretToUse.isNotBlank()) { "JWT secret is not configured" }
            
            if (encodedSecret != null) {
                // Base64로 인코딩된 키를 디코딩하여 사용
                val keyBytes = Decoders.BASE64.decode(secretToUse)
                val secureKey = Keys.hmacShaKeyFor(keyBytes)
                secureKey
            } else {
                // 일반 문자열을 바이트로 변환하여 사용
                val keyBytes = secretToUse.toByteArray()
                val secureKey = Keys.hmacShaKeyFor(keyBytes)
                secureKey
            }
        } catch (e: Exception) {
            logger.warn("JWT_SECRET이 없어 이번 실행에서만 유효한 임시 서명 키를 사용합니다. 배포 환경에는 반드시 JWT_SECRET을 설정하세요.")
            Keys.secretKeyFor(SignatureAlgorithm.HS256)
        }
    }
    
    fun generateToken(userId: Long, email: String): String {
        val now = Date()
        val expiryDate = Date(now.time + expiration)
        
        return try {
            // 실제 JWT 라이브러리를 사용하여 토큰 생성
            val token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("email", email)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact()
            
            token
        } catch (e: Exception) {
            logger.error("Access token generation failed")
            throw e
        }
    }
    
    fun extractUserId(token: String): Long? {
        return try {
            val claims = extractAllClaims(token)
            claims.subject.toLong()
        } catch (e: Exception) {
            null
        }
    }
    
    fun extractEmail(token: String): String? {
        return try {
            val claims = extractAllClaims(token)
            claims["email"] as? String
        } catch (e: Exception) {
            null
        }
    }
    
    fun isTokenValid(token: String): Boolean {
        return try {
            val claims = extractAllClaims(token)
            !claims.expiration.before(Date())
        } catch (e: Exception) {
            false
        }
    }
    
    @Transactional(readOnly = false)
    fun generateRefreshToken(userId: Long): String {
        return try {
            val token = generateRandomToken()
            val expiresAt = LocalDateTime.now().plusSeconds(refreshExpiration / 1000)
            
            // 기존 토큰 무효화
            refreshTokenRepository.revokeAllByUserId(userId)
            
            // 새 토큰 저장
            val refreshToken = RefreshToken(
                token = token,
                userId = userId,
                expiresAt = expiresAt
            )
            refreshTokenRepository.save(refreshToken)
            
            token
        } catch (e: Exception) {
            logger.error("Refresh token generation failed")
            throw e
        }
    }
    
    @Transactional(readOnly = false)
    fun validateRefreshToken(token: String): Long? {
        val refreshToken = refreshTokenRepository.findByTokenAndIsRevokedFalse(token)
            ?: return null
            
        if (refreshToken.expiresAt.isBefore(LocalDateTime.now())) {
            refreshTokenRepository.revokeByToken(token)
            return null
        }
        
        return refreshToken.userId
    }
    
    @Transactional
    fun revokeRefreshToken(token: String) {
        refreshTokenRepository.revokeByToken(token)
    }
    
    @Transactional
    fun revokeAllUserTokens(userId: Long) {
        refreshTokenRepository.revokeAllByUserId(userId)
    }
    
    @Transactional
    fun cleanupExpiredTokens() {
        refreshTokenRepository.deleteExpiredTokens(LocalDateTime.now())
    }
    
    private fun generateRandomToken(): String {
        val bytes = ByteArray(48).also(secureRandom::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
    
    private fun extractAllClaims(token: String): Claims {
        return Jwts.parserBuilder()
            .setSigningKey(key)
            .build()
            .parseClaimsJws(token)
            .body
    }
}
