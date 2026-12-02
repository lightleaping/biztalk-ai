package com.lightleaping.bizenglish.conversation.intent

import com.lightleaping.bizenglish.conversation.dto.FreeInputDto
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
// import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/intent")
class IntentController(
    private val matcher: IntentMatcher
) {
    @PostMapping("/match")
    fun match(@RequestBody @Valid body: FreeInputDto): ResponseEntity<Map<String, String>> {
        val intent = matcher.match(body.text)
        return ResponseEntity.ok(mapOf("intent" to intent.name))
    }
}
