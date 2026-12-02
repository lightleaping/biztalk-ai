package com.lightleaping.bizenglish.application.intent

import com.lightleaping.bizenglish.domain.intent.IntentMatch
import com.lightleaping.bizenglish.domain.intent.IntentTag
import com.lightleaping.bizenglish.domain.intent.IntentRule
import org.springframework.stereotype.Service
import java.util.regex.Pattern

@Service
class IntentMatchingService {
    
    private val intentRules = initializeIntentRules()
    
    fun matchIntent(userInput: String): IntentMatch {
        val normalizedInput = normalizeInput(userInput)
        val matches = mutableListOf<IntentMatch>()
        
        // 키워드 기반 매칭
        for (rule in intentRules.filter { it.isActive }) {
            val keywordMatches = findKeywordMatches(normalizedInput, rule.keywords)
            val patternMatches = findPatternMatches(normalizedInput, rule.patterns)
            
            val totalMatches = keywordMatches.size + patternMatches.size
            val confidence = if (totalMatches > 0) {
                (totalMatches.toFloat() / (rule.keywords.size + rule.patterns.size)) * rule.weight
            } else 0.0f
            
            if (confidence > 0.0f) {
                matches.add(IntentMatch(
                    tag = rule.tag,
                    confidence = confidence.coerceAtMost(1.0f),
                    matchedKeywords = keywordMatches + patternMatches
                ))
            }
        }
        
        // 가장 높은 신뢰도의 매치 반환
        return matches.maxByOrNull { it.confidence } 
            ?: IntentMatch(IntentTag.VAGUE, 0.0f, emptyList())
    }
    
    private fun normalizeInput(input: String): String {
        return input.lowercase()
            .replace(Regex("[^a-zA-Z\\s]"), " ")  // 특수문자 제거
            .replace(Regex("\\s+"), " ")          // 연속 공백 제거
            .trim()
    }
    
    private fun findKeywordMatches(input: String, keywords: List<String>): List<String> {
        return keywords.filter { keyword ->
            input.contains(keyword.lowercase())
        }
    }
    
    private fun findPatternMatches(input: String, patterns: List<String>): List<String> {
        return patterns.filter { pattern ->
            try {
                Pattern.compile(pattern, Pattern.CASE_INSENSITIVE).matcher(input).find()
            } catch (e: Exception) {
                false
            }
        }
    }
    
    private fun initializeIntentRules(): List<IntentRule> {
        return listOf(
            // DIRECT 태그 규칙
            IntentRule(
                tag = IntentTag.DIRECT,
                keywords = listOf(
                    "need", "want", "require", "must", "have to", "should",
                    "immediately", "urgent", "asap", "now", "right now",
                    "problem", "issue", "wrong", "broken", "not working"
                ),
                patterns = listOf(
                    "i\\s+need\\s+.*",
                    "we\\s+must\\s+.*",
                    "this\\s+is\\s+urgent",
                    "i\\s+want\\s+.*"
                ),
                weight = 1.0f
            ),
            
            // POLITE 태그 규칙
            IntentRule(
                tag = IntentTag.POLITE,
                keywords = listOf(
                    "please", "thank you", "thanks", "appreciate", "grateful",
                    "would you", "could you", "may i", "if possible",
                    "sorry", "apologize", "excuse me", "pardon"
                ),
                patterns = listOf(
                    "could\\s+you\\s+.*",
                    "would\\s+you\\s+.*",
                    "may\\s+i\\s+.*",
                    "i\\s+would\\s+appreciate",
                    "thank\\s+you\\s+.*"
                ),
                weight = 1.0f
            ),
            
            // VAGUE 태그 규칙
            IntentRule(
                tag = IntentTag.VAGUE,
                keywords = listOf(
                    "maybe", "perhaps", "might", "could be", "possibly",
                    "i think", "i guess", "not sure", "unclear", "confused",
                    "something", "somehow", "somewhere", "sometime"
                ),
                patterns = listOf(
                    "i\\s+think\\s+.*",
                    "maybe\\s+.*",
                    "not\\s+sure\\s+.*",
                    "i\\s+guess\\s+.*"
                ),
                weight = 0.8f
            ),
            
            // AGGRESSIVE 태그 규칙
            IntentRule(
                tag = IntentTag.AGGRESSIVE,
                keywords = listOf(
                    "demand", "insist", "force", "make", "compel",
                    "unacceptable", "ridiculous", "stupid", "wrong",
                    "always", "never", "everyone", "nobody"
                ),
                patterns = listOf(
                    "i\\s+demand\\s+.*",
                    "this\\s+is\\s+unacceptable",
                    "you\\s+must\\s+.*",
                    "i\\s+insist\\s+.*"
                ),
                weight = 1.2f
            ),
            
            // HELPFUL 태그 규칙
            IntentRule(
                tag = IntentTag.HELPFUL,
                keywords = listOf(
                    "help", "assist", "support", "collaborate", "work together",
                    "suggest", "recommend", "propose", "offer", "provide",
                    "understand", "agree", "yes", "sure", "of course"
                ),
                patterns = listOf(
                    "i\\s+can\\s+help\\s+.*",
                    "let\\s+me\\s+.*",
                    "i\\s+suggest\\s+.*",
                    "i\\s+recommend\\s+.*"
                ),
                weight = 1.0f
            ),
            
            // UNCERTAIN 태그 규칙
            IntentRule(
                tag = IntentTag.UNCERTAIN,
                keywords = listOf(
                    "don't know", "not sure", "confused", "unclear", "lost",
                    "question", "wonder", "ask", "inquire", "check"
                ),
                patterns = listOf(
                    "i\\s+don't\\s+know\\s+.*",
                    "i'm\\s+not\\s+sure\\s+.*",
                    "can\\s+you\\s+help\\s+me\\s+understand",
                    "i\\s+have\\s+a\\s+question"
                ),
                weight = 0.9f
            )
        )
    }
}
