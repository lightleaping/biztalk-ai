package com.lightleaping.bizenglish.config

import org.flywaydb.core.Flyway
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationInitializer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@ConditionalOnProperty(prefix = "spring.flyway", name = ["enabled"], matchIfMissing = true)
class FlywayRepairConfig {
    
    @Bean
    fun flywayMigrationInitializer(flyway: Flyway): FlywayMigrationInitializer {
        // 지난 실패 이력(예: V6)을 정리
        flyway.repair()
        // 이후 migrate 수행
        flyway.migrate()
        return FlywayMigrationInitializer(flyway)
    }
}
