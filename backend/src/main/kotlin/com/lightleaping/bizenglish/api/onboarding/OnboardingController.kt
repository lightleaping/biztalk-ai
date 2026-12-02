package com.lightleaping.bizenglish.api.onboarding

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/onboarding")
class OnboardingController {
    
    @PostMapping("/continue")
    fun proceed(): ResponseEntity<Void> {
        // TODO: 실제 온보딩 진행 로직 구현
        return ResponseEntity.noContent().build() // 204
    }
    
    @PostMapping("/skip")
    fun skip(): ResponseEntity<Void> {
        // TODO: 실제 온보딩 스킵 로직 구현
        return ResponseEntity.noContent().build() // 204
    }
}
