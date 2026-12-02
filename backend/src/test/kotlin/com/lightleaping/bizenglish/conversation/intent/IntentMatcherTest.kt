package com.lightleaping.bizenglish.conversation.intent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class IntentMatcherTest {

    private val matcher = IntentMatcher.default()

    @Test
    fun `인사 의도`() {
        assertEquals(Intent.GREETING, matcher.match("안녕하세요!"))
        assertEquals(Intent.GREETING, matcher.match("hello there"))
    }

    @Test
    fun `로그인 의도`() {
        assertEquals(Intent.AUTH_LOGIN, matcher.match("로그인 하고 싶어요"))
        assertEquals(Intent.AUTH_LOGIN, matcher.match("can I log in?"))
    }

    @Test
    fun `미팅 일정 잡기`() {
        assertEquals(Intent.MEETING_SCHEDULE, matcher.match("내일 미팅 일정 잡아줘"))
        assertEquals(Intent.MEETING_SCHEDULE, matcher.match("schedule a meeting tomorrow"))
    }

    @Test
    fun `분류 불가는 UNKNOWN`() {
        assertEquals(Intent.UNKNOWN, matcher.match("hmm..."))
    }
}
