package com.lightleaping.bizenglish.conversation.intent

enum class Intent {
    GREETING,          // 안녕, hello, hi
    SMALL_TALK,        // 잡담/라이트 토크
    AUTH_SIGNUP,       // 회원가입
    AUTH_LOGIN,        // 로그인
    MEETING_SCHEDULE,  // 미팅/스케줄 잡기
    PROFILE_UPDATE,    // 프로필/이름/직책 변경
    EXIT,              // 종료/그만/끝
    UNKNOWN            // 분류 불가(백오프로 매뉴얼 선택 유도)
}
