package com.lightleaping.bizenglish.conversation.intent

class IntentMatcher(
    private val rules: List<IntentRule>
) {
    fun match(raw: String): Intent {
        val text = normalize(raw)
        var bestIntent = Intent.UNKNOWN
        var bestScore = Int.MIN_VALUE

        for (rule in rules) {
            var score = 0
            for (re in rule.regexes) if (re.containsMatchIn(text)) score += 3
            for (kw in rule.keywords) if (text.contains(kw)) score += 1
            score *= rule.weight

            if (score > 0 && score > bestScore) {
                bestScore = score
                bestIntent = rule.intent
            }
        }
        return bestIntent
    }

    private fun normalize(s: String): String {
        return s.lowercase()
            .replace(Regex("[^0-9a-z가-힣\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    companion object {
        fun default(): IntentMatcher {
            val rules = listOf(
                IntentRule(
                    intent = Intent.GREETING,
                    regexes = listOf(
                        Regex("\\b(hi|hello|hey)\\b"),
                        Regex("안녕|안녕하세요|반갑")
                    ),
                    keywords = setOf("hi", "hello", "안녕", "반가", "헤이")
                ),
                IntentRule(
                    intent = Intent.SMALL_TALK,
                    regexes = listOf(Regex("날씨|주말|점심|커피|오늘 어때")),
                    keywords = setOf("weather", "coffee", "주말", "점심", "커피")
                ),
                IntentRule(
                    intent = Intent.AUTH_SIGNUP,
                    regexes = listOf(Regex("가입|회원가입|sign ?up")),
                    keywords = setOf("signup", "sign up", "회원가입")
                ),
                IntentRule(
                    intent = Intent.AUTH_LOGIN,
                    regexes = listOf(Regex("로그인|login|log in")),
                    keywords = setOf("login", "log in", "로그인")
                ),
                IntentRule(
                    intent = Intent.MEETING_SCHEDULE,
                    regexes = listOf(Regex("미팅|회의|스케줄|일정|잡아|예약|일정 잡")),
                    keywords = setOf("meeting", "schedule", "일정", "예약", "미팅")
                ),
                IntentRule(
                    intent = Intent.PROFILE_UPDATE,
                    regexes = listOf(Regex("프로필|이름 바꿔|직책|직무|호칭")),
                    keywords = setOf("profile", "name change", "프로필")
                ),
                IntentRule(
                    intent = Intent.EXIT,
                    regexes = listOf(Regex("종료|그만|끝|quit|exit")),
                    keywords = setOf("quit", "exit", "끝", "그만")
                )
            )
            return IntentMatcher(rules)
        }
    }
}
