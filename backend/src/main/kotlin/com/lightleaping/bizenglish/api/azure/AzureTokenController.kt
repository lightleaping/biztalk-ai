package com.lightleaping.bizenglish.api.azure

import com.lightleaping.bizenglish.application.azure.AzureTokenService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/azure")
class AzureTokenController(
    private val azureTokenService: AzureTokenService
) {

    @GetMapping("/token")
    fun getAzureToken(): ResponseEntity<Map<String, Any>> {
        return try {
            val token = azureTokenService.generateShortLivedToken()
            ResponseEntity.ok(mapOf(
                "token" to token.accessToken,
                "region" to token.region,
                "expiresAt" to token.expiresAt.toString(),
                "expiresIn" to token.expiresInSeconds
            ))
        } catch (e: Exception) {
            ResponseEntity.status(500).body(mapOf(
                "error" to "Failed to generate Azure token",
                "message" to (e.message ?: "Unknown error")
            ))
        }
    }
}
