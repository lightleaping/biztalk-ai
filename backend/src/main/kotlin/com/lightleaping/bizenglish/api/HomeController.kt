package com.lightleaping.bizenglish.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HomeController {

    @GetMapping("/")
    fun home(): Map<String, Any> {
        return mapOf(
            "message" to "BizEnglish API Server",
            "status" to "running",
            "version" to "1.0.0",
            "timestamp" to System.currentTimeMillis()
        )
    }

    @GetMapping("/status")
    fun status(): Map<String, Any> {
        return mapOf(
            "status" to "UP",
            "service" to "biz-english-api",
            "timestamp" to System.currentTimeMillis()
        )
    }
}
