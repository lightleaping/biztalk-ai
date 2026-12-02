package com.lightleaping.bizenglish.config

import com.theokanning.openai.service.OpenAiService
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
class OpenAIConfig {

    @Value("\${openai.api.key:\${OPENAI_API_KEY:}}")
    private lateinit var apiKey: String

    @Value("\${openai.model:gpt-4o-mini}")
    private lateinit var model: String

    @Value("\${openai.max-tokens:1000}")
    private var maxTokens: Int = 1000

    @Value("\${openai.temperature:0.7}")
    private var temperature: Double = 0.7

    @Bean
    fun openAiService(): OpenAiService {
        return OpenAiService(apiKey, Duration.ofSeconds(30))
    }

    @Bean
    fun openAIModel(): String = model

    @Bean
    fun openAIMaxTokens(): Int = maxTokens

    @Bean
    fun openAITemperature(): Double = temperature
}
