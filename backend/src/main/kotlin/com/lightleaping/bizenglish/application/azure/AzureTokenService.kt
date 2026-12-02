package com.lightleaping.bizenglish.application.azure

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Service
import org.springframework.web.client.RestTemplate
import java.time.Instant
import java.time.temporal.ChronoUnit

data class AzureToken(
    val accessToken: String,
    val region: String,
    val expiresAt: Instant,
    val expiresInSeconds: Long
)

@Service
class AzureTokenService(
    @Value("\${azure.speech.subscription-key:}") private val subscriptionKey: String,
    @Value("\${azure.speech.region:koreacentral}") private val region: String
) {
    
    private val logger = LoggerFactory.getLogger(AzureTokenService::class.java)
    private val restTemplate = RestTemplate()
    
    fun generateShortLivedToken(): AzureToken {
        logger.info("Generating Azure Speech Service token")
        
        if (subscriptionKey.isBlank()) {
            throw IllegalStateException("Azure Speech 구독 키가 설정되지 않았습니다.")
        }
        
        return try {
            val headers = HttpHeaders().apply { set("Ocp-Apim-Subscription-Key", subscriptionKey) }
            val response = restTemplate.exchange(
                "https://$region.api.cognitive.microsoft.com/sts/v1.0/issueToken",
                HttpMethod.POST,
                HttpEntity<String>("", headers),
                String::class.java
            )
            val token = response.body?.takeIf { response.statusCode.is2xxSuccessful && it.isNotBlank() }
                ?: throw IllegalStateException("Azure Speech 토큰을 발급받지 못했습니다.")
            val expiresAt = Instant.now().plus(9, ChronoUnit.MINUTES)
            
            logger.info("Azure token generated successfully, expires at: $expiresAt")
            
            AzureToken(
                accessToken = token,
                region = region,
                expiresAt = expiresAt,
                expiresInSeconds = 540
            )
        } catch (e: Exception) {
            logger.error("Azure Speech token request failed")
            throw IllegalStateException("Azure Speech 토큰 발급에 실패했습니다.", e)
        }
    }
}
