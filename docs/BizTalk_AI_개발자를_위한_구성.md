# BizTalk AI 개발자를 위한 구성

## 1. 기준 프로젝트

통합 기준본은 `BizTalk-integrated`이다.

```text
BizTalk-integrated/
├─ web/             React 18 + TypeScript + Vite
├─ backend/         Kotlin + Spring Boot 3 + JPA + Flyway
└─ android-native/  Android 패키징 계보
```

Tomcat은 Spring Boot 내장 서버로 포함되므로 로컬 개발에서 별도 설치하지 않는다. Docker도 필수 조건이 아니며 로컬 MySQL과 JDK로 실행할 수 있다.

제품의 중심 루프는 `개인 AI 업무 영어 연습 → 결과와 표현 정리 → 커뮤니티 공유 → 다른 사용자의 반응과 댓글 → 다음 연습`이다. 커뮤니티는 부가 화면이 아니라 다중 사용자 학습 경험을 증명하는 핵심 기능으로 취급한다.

캐릭터 호감도 평가에는 `characters.personality/background`와
`user_character_relationships`의 점수·관계 단계·대화 횟수·마지막 대화 시각을 함께 전달한다.
AI가 반환한 변화량은 서버에서 -8~8로 제한하고, 최종 점수·대화 횟수·마지막 시각·관계 단계를
한 트랜잭션으로 저장한다. 프론트가 전송하는 호감도는 표시 상태일 뿐 DB 값을 서버 기준값으로 사용한다.

평가 결과의 `overallScore`는 AI가 반환한 값을 그대로 신뢰하지 않는다. 서버가
`detailedScores`의 전문성 30, 주제 집중 25, 문화 적절성 20, 핵심 표현 15, 관계 형성 10 가중치로
0~100점을 다시 계산한다. 프론트 별점과 엔딩은 `web/src/lib/scoring.ts`의 공통 기준을 사용한다.
배지 판정은 이벤트 종류까지 확인해 시작 이벤트에서 완료 배지가 지급되는 일을 막는다.

## 2. 실행 환경

- JDK 17 이상. 현재 PC에서는 Android Studio의 JBR로 Gradle 컴파일을 검증했다.
- MySQL 8
- Node.js 22 및 npm
- OpenAI API 키와 사용 가능한 크레딧
- Google 로그인 사용 시 OAuth 2.0 웹 클라이언트 ID

중요 환경변수:

```powershell
$env:OPENAI_API_KEY = "..."
$env:DB_URL = "jdbc:mysql://localhost:3306/biztalk?..."
$env:DB_USERNAME = "..."
$env:DB_PASSWORD = "..."
$env:GOOGLE_CLIENT_ID = "...apps.googleusercontent.com"
```

프론트 `web/.env.local`:

```dotenv
VITE_API_BASE_URL=http://localhost:8080
VITE_GOOGLE_CLIENT_ID=000000000000-example.apps.googleusercontent.com
```

`.env.example`은 형식만 제공한다. 실제 비밀값은 커밋하지 않는다.

## 3. 실행 순서

### 백엔드

```powershell
cd BizTalk-integrated\backend
.\gradlew.bat bootRun
```

정상 확인:

```text
GET http://localhost:8080/health
GET http://localhost:8080/health/ai
```

### 프론트

```powershell
cd BizTalk-integrated\web
npm install
npm run dev
```

이 프로젝트의 Vite 기본 주소는 `http://localhost:3000`이다. 다른 Vite 앱이 실행 중이거나 잘못된 CLI 인수가 전달되면 5173/5174가 선택될 수 있으므로 터미널의 `Local` 주소를 확인한다.

## 4. 인증 구조

- 이메일 가입·로그인: `/api/v1/auth/signup`, `/api/v1/auth/login`
- 게스트: `/api/v1/auth/guest`
- Google: `/api/v1/auth/google`
- 성공 시 JWT access token, refresh token, user ID와 표시 이름을 반환한다.
- 웹은 access token을 localStorage에 저장하고 이후 요청에 Bearer 헤더를 붙인다.

Google 연결 절차:

1. Google Cloud Console에서 OAuth 동의 화면을 구성한다.
2. `웹 애플리케이션` OAuth 클라이언트를 만든다.
3. 승인된 JavaScript 원본에 `http://localhost:3000`을 추가한다.
4. 동일 Client ID를 `VITE_GOOGLE_CLIENT_ID`와 `GOOGLE_CLIENT_ID`에 설정한다.
5. 백엔드와 프론트를 모두 재시작한다.

백엔드는 Google tokeninfo로 ID 토큰의 audience와 이메일 인증 여부를 검증한 뒤 기존 이메일 사용자를 재사용하거나 OAuth 사용자를 만든다.

## 5. 핵심 사용자 흐름

```text
인증
→ 프로필
→ 즉석 또는 50개 카탈로그 시나리오 선택
→ AI 시나리오·세션 생성
→ 선택/텍스트/음성 응답
→ 단계 진행·피드백·호감도
→ 완료
→ 결과·리뷰·배지·엔딩·기록
```

`ScenarioSelectionScreen`의 50개 카탈로그는 카드마다 제목·목표·난이도를 `/api/personalized/scenarios/instant` 계열 요청에 전달한다. 정적인 동일 대화로 보내지 않고 실제 시나리오와 sessionId가 생성된 경우에만 대화 화면으로 이동한다.

`ConversationScreen`은 단계 진행 API가 실패해도 선택지를 영구히 숨기지 않는다. 캐릭터 응답과 다음 단계 이동을 로컬 복구 경로로 처리해 사용자가 막히지 않게 한다.

## 6. 화면·회전 구조

- 일반 화면: `MobileFrame`, 최대 너비 393px, 높이 `100dvh` 이내, 내부 세로 스크롤
- 대화·엔딩 화면: `LandscapeMobileFrame`, 최대 851×393px
- 작은 세로 휴대폰: 가로 프레임도 `100dvh`와 전체 너비를 사용
- 상태바는 프레임 상단에 고정되고 콘텐츠는 그 아래에서 스크롤
- 안전영역을 지원하는 기기에서는 하단 safe-area padding 적용

레이아웃 변경 시 최소 검증 뷰포트:

| 환경 | 크기 | 확인 항목 |
|---|---:|---|
| 작은 모바일 세로 | 320×568 | 로그인 버튼, 오류문, 하단 링크 스크롤 |
| 일반 모바일 세로 | 393×851 | 전체 일반 화면과 하단 내비게이션 |
| 모바일 가로 | 851×393 | 선택지·입력 패널·설정 모달 |
| 데스크톱 작은 창 | 768×600 | 프레임 잘림과 외부 스크롤 |
| 데스크톱 | 1440×900 | 중앙 정렬과 최대 크기 |

## 7. 호감도 구조

서버의 `user_character_relationships`가 로그인 사용자별 캐릭터 관계의 단일 영속 저장소다. 프론트의 `web/src/lib/likability-store.ts`는 응답 직후 표시와 비로그인·통신 실패 시 안전한 임시 상태만 담당한다.

- `CharacterChatScreen`: 채팅 응답의 변화를 저장
- `ConversationScreen`: 시나리오 응답의 변화를 저장
- `ChatWithCharactersScreen`: 저장값을 다시 읽어 목록에 표시
- `self` 캐릭터: 항상 100
- 서버 저장 항목: 호감도, 관계 단계, 대화 횟수, 마지막 상호작용 시각

시나리오 완료 후 이름만 전달된 인물도 서버에서 실제 캐릭터 ID로 해석한다. 후속 채팅의 변화량은 `UserCharacterRelationship`에 저장되며 캐릭터 목록과 채팅 화면이 갱신된 서버 값을 함께 사용한다.

## 8. 기능 연결 상태

| 영역 | 현재 상태 |
|---|---|
| 이메일·게스트 로그인 | 실제 API 연결 |
| Google 로그인 | 실제 Client ID 연결 및 서로 다른 Google 계정 2개 로그인 확인 |
| 즉석·50개 카탈로그 시나리오 | 실제 생성 API 연결 |
| 대화 단계 실패 복구 | 구현 |
| 호감도 채팅→목록 유지 | 사용자·캐릭터별 DB 저장 및 후속 채팅 E2E 확인 |
| 리뷰 | 실제 큐·상세·세션 시작·정답 제출·완료·소유권 검증 완료 |
| 배지·엔딩 | 실제 사용자 획득 데이터 연결 |
| 기록·스크립트 | 실제 완료 세션과 5단계 대화 상세 연결 |
| 커뮤니티 | 공용 MySQL 게시물·댓글·사용자별 좋아요 토글 연결 완료 |
| 대시보드·프로필 통계 | 실제 `ScenarioSession` 집계와 서버 프로필 연결 |

실제 구현과 계획 기능을 혼동하지 않는다. 최신 전수 기준은 루트의 `10_BizTalk_프론트엔드_기능_전수_매트릭스.md`와 함께 갱신한다.

## 9. 주요 API 영역

- `/api/personalized`: 시나리오, 캐릭터, 고급 피드백, 공유
- `/api/session`: 세션 시작·턴·완료
- `/api/review`: 리뷰 큐와 반복 학습
- `/api/badges`, `/api/achievements`: 배지와 엔딩
- `/api/community`: 게시물·좋아요·댓글
- `/api/speech`, `/api/azure`, `/api/ai`: STT/TTS/AI

### 음성 처리 원칙

- 프론트엔드는 Web Speech API 또는 Capacitor 네이티브 STT/TTS를 우선한다.
- 서버의 `/api/speech/*`, `/api/ai/stt`, `/api/ai/tts`는 `AZURE_SPEECH_KEY`와 리전 설정이 있을 때 실제 Azure Speech REST API를 호출한다.
- Azure 설정이 없거나 외부 호출이 실패하면 성공 형태의 샘플 결과를 만들지 않는다. 5xx 오류로 실제 실패를 전달한다.
- `/api/azure/token`은 구독 키를 클라이언트에 노출하지 않고 Azure `issueToken` 응답의 단기 토큰만 전달한다.
- 발음 점수는 실제 STT 인식문과 기준문 단어의 일치율임을 응답의 `method` 필드에 명시한다. 음향 단위의 전문 발음 평가는 별도의 Pronunciation Assessment 연동이 필요하다.

### 인증 키

- 배포 환경에는 충분히 긴 무작위 `JWT_SECRET`을 반드시 설정한다. 소스 코드에는 공용 기본 키가 없다.
- 개발 중 `JWT_SECRET`이 없으면 서버 실행 중에만 유효한 임시 서명 키를 생성하므로 서버 재시작 뒤 기존 로그인 토큰은 무효가 된다.
- 액세스 토큰·리프레시 토큰·사용자 이메일·API 키와 원문 대화는 로그에 기록하지 않는다.

### OpenAI 생성 정책

- 시나리오와 캐릭터 대화는 기본적으로 `gpt-4o-mini`를 사용하며 `OPENAI_MODEL` 설정으로 교체할 수 있다.
- 5단계 시나리오는 최대 출력 토큰을 2,200으로 제한하고 단일 호출 제한은 75초, 생성 재시도는 최대 2회다.
- 생성 실패 시 정적 시나리오·정적 대사·임의 점수로 성공 응답을 만들지 않는다.
- 게스트에게 처음 필요한 개인화 프로필은 생성 즉시 DB에 저장한다. 이후 스토리·캐릭터·호감도 API가 동일 프로필을 사용한다.
- `/api/dashboard`, `/api/user`: 사용자 요약과 진행도

## 10. 빌드·검증

```powershell
cd BizTalk-integrated\web
npm run build

cd ..\backend
.\gradlew.bat compileKotlin
```

한글·공백·OneDrive 경로에서는 Gradle 테스트 워커가 클래스를 찾지 못한 사례가 있었다. 컴파일은 현재 경로에서 통과하지만 테스트가 동일 증상으로 실패하면 영어 임시 경로에서 재현해 코드 실패와 경로 실패를 분리한다.

## 11. 통합 완료 상태와 배포 전 확인

1. 리뷰·배지·엔딩·히스토리·대시보드는 실제 사용자 API 데이터로 교체했다.
2. 캐릭터 호감도와 후속 대화 관계를 사용자·캐릭터별 DB에 저장한다.
3. 실제 OpenAI 5단계 완료가 리뷰·배지·기록·대시보드·커뮤니티에 이어지는 통합 E2E를 통과했다.
4. 320×568, 568×320, 390×844, 844×390, 768×1024, 1365×768 실제 브라우저 검증에서 가로 넘침이 없었다.
5. 서로 다른 Google 계정 2개의 로그인 성공은 확인했다. 배포 전에는 운영 HTTPS 도메인을 승인된 원본으로 등록하고 로그인 취소·만료도 운영 환경에서 최종 확인한다.
6. 실제 마이크 입력과 스피커 출력은 최종 사용자 장치에서 권한 허용 후 확인한다.

## 12. 커뮤니티 데이터 일관성

- `community_posts`: 모든 사용자가 공유하는 게시물과 집계값
- `community_comments`: 게시물별 사용자 댓글
- `community_post_likes`: `(post_id, user_id)` 유일 제약으로 중복 좋아요 방지
- `GET /api/community/posts?userId=`: 게시물, 작성자명, 댓글 수, 좋아요 수, 현재 사용자 좋아요 여부 반환
- `POST /api/community/posts/{id}/like`: 좋아요/취소 토글 후 공용 집계 반환
- 게시물 작성과 댓글 작성은 존재하는 사용자 ID만 허용

`V29__create_community_post_likes.sql` 적용을 위해 변경 후 백엔드를 재시작해야 한다. 여러 사용자 브라우저에서 새로고침했을 때 동일 게시물·댓글·좋아요 집계가 보여야 완료다.

2026-11-29 실제 검증: 게스트 인증, 공용 게시물 생성, 사용자별 좋아요, 댓글 생성, 목록 재조회까지 MySQL 기반 E2E가 통과했다. 첫 게시물 `BizTalk 커뮤니티에 오신 것을 환영합니다`가 공용 데이터로 저장되었다.

## 13. 근거 문서

- `09_BizTalk_통합_최소_E2E_복구_결과.md`
- `10_BizTalk_프론트엔드_기능_전수_매트릭스.md`
- `03_BizTalk_복원_계획.md`
- `MAIN_SESSION_HANDOFF_2026-11-29.md`
- `00_당근_최종합격_요구사항_통합_실행계획.md`

온라인 ChatGPT 대화는 이 작업 환경에서 자동 열람하지 않았다. 공유 링크, 내보낸 기록 또는 로컬 저장본이 제공되면 문서 근거에 추가한다.
## 사용자 성취 및 클라이언트 상태

- 배지 조회: `GET /api/badges/user/{userId}`
- 시나리오 완료 배지 검사: `POST /api/badges/check` (`SCENARIO_COMPLETED`)
- 게임 엔딩 조회: `GET /api/game-scenarios/user/{userId}/endings`
- 사용자 통계: `GET /api/user/stats/{userId}`
- 캐릭터 호감도는 `user_character_relationships`, 화면 설정은 `biztalk_settings`에 저장됩니다.

## 14. 사용자 프로필·엔딩 판정

- `users.avatar_url`과 `users.bio`가 프로필 사진과 자기소개를 계정별로 저장한다.
- `GET/PUT /api/v1/profile`은 JWT의 사용자 ID만 사용하며 다른 사용자의 ID를 요청으로 받지 않는다.
- 마이그레이션 `V34__add_user_profile_fields.sql`이 기존 사용자 테이블을 확장한다.
- 완벽 엔딩은 완료된 본인 세션, 기본 90점 이상과 엔딩 JSON 조건을 확인한다.
- 비밀 엔딩은 완료된 본인 세션, 숨은 선택지 발견, 기본 70점 이상을 확인한다.
- 엔딩 기록에는 실제 소요 시간과 턴별 선택·입력이 저장된다.
- 배지 진행률은 완료 시나리오, 최고 점수, 문법 결과, 복습 이력, 고유 엔딩 및 캐릭터 최고 호감도를 DB에서 계산한다.

## 15. 인증·사용자 소유권

- 인증이 필요한 API는 Bearer JWT가 없으면 `401`, 다른 사용자의 `userId`를 사용하면 `403`을 반환한다.
- `UserOwnershipAspect`가 경로·쿼리 인수와 요청 DTO의 `userId`를 JWT 사용자 ID와 공통 비교한다.
- 인증·상태 확인·공개 커뮤니티 조회 등 명시적인 경로만 비로그인 접근을 허용한다.
- `/test/**` 데이터베이스 시험 API는 `dev` 프로필에서만 등록된다.
- 운영 CORS 도메인은 `APP_CORS_ALLOWED_ORIGINS`에 쉼표로 구분해 넣는다. 예: `https://app.example.com,https://www.example.com`.
- 기본 CORS 허용 범위는 로컬 개발 주소와 Capacitor 로컬 주소뿐이다.

## 16. 커뮤니티 시나리오 주제 공유

- `POST /api/community/scenarios/share`는 완료된 본인 `ScenarioSession`만 공유한다.
- 대화 원문·사용자 답변·점수·호감도는 커뮤니티 게시물에 복사하지 않는다.
- 게시물에는 `source_session_id`, `scenario_topic`, `scenario_type`, `scenario_difficulty`만 연결한다.
- 동일 사용자가 같은 세션을 다시 공유하면 새 게시물을 중복 생성하지 않는다.
- 다른 사용자는 `scenario_topic`을 즉석 시나리오 입력값으로 가져오되, 새 OpenAI 시나리오와 새 세션을 생성한다.
- 관련 스키마는 `V35__add_community_scenario_sharing.sql`에 있다.

## 17. AI 실패 처리와 민감 로그

- 운영 AI 경로는 OpenAI 실패·빈 응답·스키마 오류를 임의의 75점이나 고정 대사로 대체하지 않는다.
- 형식이 유효한 실제 OpenAI 결과만 저장하며, 실패 시 사용자에게 재시도 가능한 오류를 반환한다.
- 상세 피드백은 교정문, 5개 평가 축, 캐릭터 반응, 다음 대사와 선택지 구조를 검증한다.
- 로그에는 API 키 일부, Authorization 헤더, 사용자 문장, 요청 본문, OpenAI 원문 응답을 출력하지 않는다.
- JWT 인증을 사용하므로 Spring의 임시 기본 사용자 비밀번호 자동 생성을 비활성화했다.

## 18. 실제 학습 E2E와 평가 일관성

- 재현 스크립트: `BizTalk-integrated/web/scripts/full-learning-e2e.mjs`
- 범위: 새 게스트 인증 → 실제 OpenAI 즉석 시나리오 5단계 → 단계별 평가 → 완료 → 이력 → 배지 → 복습 큐 → 커뮤니티 공유 → 중복 공유 방지
- 실행: 백엔드가 8080에서 실행 중일 때 `cd BizTalk-integrated/web` 후 `node scripts/full-learning-e2e.mjs`
- 5단계 생성은 JSON 절단 방지를 위해 최대 3,000 출력 토큰을 사용한다. 형식 오류는 인증 오류와 구분해 `INVALID_AI_RESPONSE`로 반환한다.
- 종합 점수는 AI의 선언값이 아니라 5개 세부 평가 점수와 가중치로 서버가 다시 계산한다.
- 캐릭터 성격과 호감도 상승·하락 조건을 평가 맥락에 포함한다.
- 호감도는 AI의 `likabilityChange`를 이전 서버 값에 누적하고 한 턴당 -10~+10으로 제한한다. 40점 미만은 최소 -3, 40~54점은 최소 -1, 80점 이상은 최소 +1이므로 점수와 관계 변화가 반대로 저장되지 않는다.
- 교정 항목 생성 시 `review_item` 저장과 `review_queue` 등록을 함께 수행한다. 따라서 대시보드와 복습 화면에서 같은 사용자에게 즉시 조회된다.
- 2026-12-01 실제 E2E 결과: 5단계 점수 75/44/33/87/87, 호감도 차등 누적, 평균 65.2점, 이력 1건, 배지 1개, 복습 큐 2개, 커뮤니티 공유 및 중복 방지 통과.
- 추가 자동 검증: `scenario-modes-e2e.mjs`, `auth-profile-e2e.mjs`, `character-relationship-e2e.mjs`, `game-language-smoke.mjs`, `ui-state-audit.mjs`.
- 스토리 생성 스키마는 화면용 제목·설명·단계 문구의 한국어와 학습용 대사·선택지의 영어를 모두 검사한다. 하나라도 어긋나면 저장하지 않고 OpenAI 생성을 재시도한다.
# 실제 학습 데이터 연결 원칙

- 화면 이력·대화 상세·대시보드 통계는 `scenario_sessions`와 `scenario_interactions`를 단일 기준으로 사용한다.
- 구형 `/api/session/{id}` 프론트 참조는 사용하지 않는다.
- `GET /api/scenario-sessions/{sessionId}/details`는 소유권을 확인한 뒤 실제 대사, 사용자 응답, AI 피드백, 점수를 반환한다.
- `GET /api/dashboard/overview/{userId}`는 완료 세션 수, 평균 점수, 시간, 연속 학습일, 최근 활동과 서버 프로필을 반환한다.
- 회귀 검증은 `web/scripts/full-learning-e2e.mjs`로 수행하며 실제 생성→5단계 상호작용→완료→이력·복습·배지·공유→대시보드 일치를 확인한다.

## 19. 2026-12-05 E 드라이브 최종 검증

- 기준 저장소: `E:\BizTalk-integrated`.
- 프론트: Vite 6.4.6 프로덕션 빌드 성공, npm 취약점 0건.
- 백엔드: Gradle 테스트 성공, MySQL Flyway V37 적용.
- Android 빌드 요구사항: Android Studio 내장 JDK 21을 사용한다. 메모리가 부족하면 `-Dorg.gradle.jvmargs=-Xmx512m --max-workers=1`을 사용한다.
- 기존 `web\android` 생성 디렉터리의 E 드라이브 파일 시스템 오류를 우회하기 위해 현재 검증 APK는 `web\android-rebuilt`에서 생성했다.
- 검증 APK: `web\android-rebuilt\app\build\outputs\apk\debug\app-debug.apk`.
- Samsung SM-A826S에 `adb install -r` 성공.
- 실제 OpenAI 전체 학습 E2E는 5단계 평균 68.4, 이력·배지·복습 2건·커뮤니티 공유·대시보드 일치까지 통과했다.
- 주제 선택 5단계 평균 77.2, 스토리 5단계 평균 80, 캐릭터 관계 +5/-8 저장, 교차 사용자 소유권 403을 확인했다.
- 게스트 브라우저 회귀는 깨끗한 저장소에서 온보딩 → 로그인 → 홈 → 즉석 입력 → OpenAI 생성 → 첫 대사까지 통과했다.
- 선택지 회귀는 실제 버튼 클릭 후 호감도 70→75와 다음 대사 변경을 확인한다. 선택지에는 `data-testid="scenario-choice"`와 한국어 접근성 이름이 있다.

## 20. 커뮤니티 신고

- `V37__create_community_post_reports.sql`이 `community_post_reports`를 만든다.
- `(post_id, user_id)` 유일 제약으로 같은 사용자의 중복 신고를 막는다.
- `POST /api/community/posts/{postId}/report`는 로그인 사용자 소유권을 사용하고 내부 예외문을 응답에 노출하지 않는다.
- 신고는 게시글 삭제가 아니라 운영자 검토 상태 저장이다.

## 21. 최종 실기기 검증 범위

자동화로 대체할 수 없는 마이크 입력, 실제 스피커 출력, 회전 애니메이션, 키보드·안전 영역, 시스템 뒤로가기, Google 계정 선택 UI는 설치된 물리 장치에서 확인한다. 상세 체크리스트는 `모바일_실기기_QA_및_개선사항_2026-12-05.md`를 단일 기준으로 사용한다.

