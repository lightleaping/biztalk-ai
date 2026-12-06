package com.lightleaping.bizenglish.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import org.springframework.web.filter.CorsFilter

@Configuration
class CorsConfig {
    
    @Bean
    fun corsFilter(): CorsFilter {
        val source = UrlBasedCorsConfigurationSource()
        val config = CorsConfiguration().apply {
            allowedOrigins = listOf(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "capacitor://localhost",
                "http://localhost",
                "https://localhost",
                "http://10.0.2.2:5173",
                "http://10.0.2.2:8080",
                "http://192.168.0.12:8080",
                "http://10.138.65.107:8080",
                "http://192.168.219.104:8080",
                "http://172.30.1.72:8080",
                "http://10.168.202.67:8080"  // 추가: 새로운 Wi-Fi IP
            )
            allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            allowedHeaders = listOf("*")
            allowCredentials = true
            maxAge = 3600L
        }
        source.registerCorsConfiguration("/**", config)
        return CorsFilter(source)
    }
}
