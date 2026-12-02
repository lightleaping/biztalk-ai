package com.lightleaping.bizenglish.application.init

import com.lightleaping.bizenglish.application.badge.BadgeService
import com.lightleaping.bizenglish.application.fixed.FixedScenarioService
import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component

@Component
class DataInitializer(
    private val badgeService: BadgeService,
    private val fixedScenarioService: FixedScenarioService
) : CommandLineRunner {
    
    override fun run(vararg args: String?) {
        println("🚀 Initializing default data...")
        
        try {
            // 기본 배지 초기화
            badgeService.initializeDefaultBadges()
            println("✅ Default badges initialized")
            
            // 기본 고정 시나리오 초기화
            fixedScenarioService.initializeDefaultFixedScenarios()
            println("✅ Default fixed scenarios initialized")
            
            println("🎉 Data initialization completed successfully!")
        } catch (e: Exception) {
            println("❌ Data initialization failed: ${e.message}")
            e.printStackTrace()
        }
    }
}
