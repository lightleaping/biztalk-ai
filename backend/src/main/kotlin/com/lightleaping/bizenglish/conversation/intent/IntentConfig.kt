package com.lightleaping.bizenglish.conversation.intent

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class IntentConfig {
    @Bean
    fun intentMatcher(): IntentMatcher = IntentMatcher.default()
}
