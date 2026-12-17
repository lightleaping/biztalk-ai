# BizTalk AI

**업무 상황에서 영어로 대화하고, 방금 교정받은 표현으로 다시 연습하는 웹·Android 서비스입니다.**

개인 졸업작품으로 기획과 화면 설계부터 Kotlin·Spring Boot 백엔드, MySQL 데이터베이스, AI 연동, Android 앱 구현과 테스트까지 혼자 맡았습니다.

## 교정한 표현이 복습 목록에 없었던 이유

대화가 끝난 뒤 교정 결과는 저장됐지만 복습 화면에는 해당 표현이 나타나지 않았습니다. 저장된 데이터를 확인해 보니 복습 목록에 필요한 항목이 빠져 있었습니다.

[교정 내용을 유형별로 저장](https://github.com/lightleaping/biztalk-ai/blob/63f00d25f6474f845c355839c304427f43381bf0/backend/src/main/kotlin/com/lightleaping/bizenglish/application/scenario/ScenarioSessionService.kt#L580)한 뒤 그 항목을 [사용자별 복습 목록에도 등록](https://github.com/lightleaping/biztalk-ai/blob/63f00d25f6474f845c355839c304427f43381bf0/backend/src/main/kotlin/com/lightleaping/bizenglish/application/scenario/ScenarioSessionService.kt#L600)하도록 수정했습니다. 이후 목록 조회부터 답변 제출과 결과 저장까지 다시 확인했습니다.

## 다른 학습자에게 어디까지 공유하나요?

다른 사람이 같은 주제로 연습하는 데 작성자의 답변과 점수는 필요하지 않습니다. [주제 공유 API](https://github.com/lightleaping/biztalk-ai/blob/63f00d25f6474f845c355839c304427f43381bf0/backend/src/main/kotlin/com/lightleaping/bizenglish/api/community/CommunityController.kt#L100)에서 시나리오 소유자와 완료 여부를 확인하고, 이미 공유한 주제라면 기존 게시물을 반환합니다.

[두 계정으로 게시물·댓글·좋아요를 확인하는 스크립트](https://github.com/lightleaping/biztalk-ai/blob/63f00d25f6474f845c355839c304427f43381bf0/web/scripts/community-multiuser-e2e.mjs) · [제품 화면](#제품-화면) · [로컬 실행과 검증](#구조)

## 사용자 의견을 제품 변화로 연결했습니다

초기 버전을 사용해 본 사용자에게 **영어 중심 UI가 이해하기 어렵고, 디자인이 다소 딱딱하다**는 의견을 받았습니다. 안내와 탐색 문구는 한국어로 바꾸고 실제 연습 대사와 선택지는 영어로 유지해, 학습에 집중하면서도 다음 행동을 쉽게 이해하도록 개선했습니다. 카드·색상·모바일 레이아웃도 함께 다듬었습니다.

| 받은 의견·직접 발견한 문제 | 제품에 반영한 변화 |
|---|---|
| 영어 중심 UI가 이해하기 어렵다 | 안내·제목·단계 문구는 한국어로, 실제 학습 대사와 선택지는 영어로 역할 분리 |
| 디자인이 다소 딱딱하다 | 카드·색상·간격·모바일 세로·가로 화면을 정리해 학습 흐름을 시각적으로 구분 |
| 문장 암기만으로 실제 업무 대화의 맥락을 경험하기 어렵다 | 회의·보고·협상 등 업무 상황과 역할이 있는 AI 시나리오 제공 |
| 답변 뒤 무엇을 고쳐야 하는지 알기 어렵다 | 답변별 점수·근거·추천 표현을 즉시 제공 |
| 피드백을 확인해도 다음 학습으로 이어지지 않는다 | 교정이 필요한 표현을 복습 목록에 모으고 AI 대화로 다시 연습 |
| 개인의 연습 기록이 다른 학습자에게 도움이 되기 어렵다 | 완료한 시나리오의 주제와 학습 메모를 커뮤니티에 공유 |
| 학습 공유에서 개인 답변과 평가가 노출될 수 있다 | 답변·점수·원문 대화는 제외하고 완료한 주제만 공유 |

## 대화 경험을 반복 학습과 커뮤니티로 연결했습니다

```text
업무 상황 선택 또는 즉석 시나리오 생성
→ AI 캐릭터와 영어 대화
→ 답변별 평가와 추천 표현 확인
→ 완료 기록과 대화 복기
→ 취약 표현 복습 및 AI 재연습
→ 완료한 연습 주제를 커뮤니티에 공유
→ 다른 학습자의 주제로 새로운 연습 시작
```

핵심 행동을 화면 방문이 아니라 **시나리오 완료 → 교정 표현 복습 → 다음 연습 시작**으로 정의했습니다. 커뮤니티에서도 글을 읽는 데 그치지 않고, 공유된 업무 주제를 선택해 곧바로 자신의 시나리오 연습으로 이어 갈 수 있게 구성했습니다.

## 제품 화면

| 원하는 업무 상황으로 연습 시작 | 실제 업무 상황 속 AI 대화 | 공유된 주제로 다시 연습하는 커뮤니티 |
|---|---|---|
| ![업무 상황을 직접 입력하거나 말해 즉석 시나리오를 시작하는 화면](docs/images/scenario-start.png) | ![프로젝트 일정 지연 상황에서 선택지를 비교하며 대화하는 화면](docs/images/conversation.png) | ![완료한 연습 주제를 공유하고 다른 학습자의 주제로 연습하는 커뮤니티 화면](docs/images/community.png) |

## 주요 설계 결정

| 판단 | 구현 |
|---|---|
| 같은 정답을 고르는 것보다 맥락에 맞춰 말하는 경험이 중요하다 | 고정 주제와 즉석 생성 시나리오, AI 캐릭터 대화, 음성 입력 제공 |
| AI의 평가를 그대로 믿기보다 일관된 기준이 필요하다 | 언어 정확성·업무 적합성·전문성 등 세부 점수를 받고 서버에서 가중 종합 점수 계산 |
| 교정은 확인보다 재사용될 때 학습 가치가 생긴다 | 오류 표현을 복습 큐에 저장하고 듣기·AI 재대화로 연결 |
| 커뮤니티 공유는 학습 동기를 주되 개인 기록을 보호해야 한다 | 본인이 완료한 시나리오만 공유하고 답변·점수·대화 내용은 공개하지 않음 |
| 커뮤니티에는 참여와 안전 장치가 함께 필요하다 | 카테고리 분류·인기/최신 정렬·댓글·좋아요·신고와 중복 신고 방지 구현 |
| 모바일에서도 실제 서버와 안정적으로 연결돼야 한다 | Capacitor Android 앱과 HTTPS 서버 주소 설정·연결 확인 흐름 구현 |

## 기술 선택 이유

| 기술 | 선택 이유 |
|---|---|
| React + Vite | 대화·피드백·복습·커뮤니티로 이어지는 상태 기반 화면 구성 |
| Capacitor | 동일한 React 제품을 Android 앱으로 실행하고 음성 기능과 연결 |
| Kotlin + Spring Boot | 인증, 시나리오, 평가, 복습, 커뮤니티 도메인을 서버에서 일관되게 관리 |
| MySQL + Flyway | 사용자별 학습 상태와 커뮤니티 데이터를 저장하고 스키마 변경을 추적 |
| OpenAI API | 업무 맥락에 맞는 시나리오·대화·교정 피드백 생성 |
| JWT + Google OAuth | 이메일과 Google 계정 로그인, 사용자별 데이터 접근 경계 구현 |

- Backend 테스트 17개 통과, Web production build 통과
- Android 실기기에서 서버 연결부터 시나리오 완료까지 확인하고, 사용자 간 커뮤니티 공유 흐름을 검증

## 구조

```text
web/           React 웹·Capacitor Android 앱과 사용자 흐름 검증 스크립트
backend/       Kotlin·Spring Boot API, AI 평가, 복습, 인증, 커뮤니티
docs/          사용자 흐름, 시나리오 검토, 모바일 QA와 배포 기록
scripts/       HTTPS 실행과 테스트용 Android 앱 빌드 자동화
docs/images/   README 제품 화면
```

<details>
<summary><strong>로컬 실행과 검증</strong></summary>

```powershell
# Backend
cd backend
.\gradlew.bat test
.\gradlew.bat bootRun

# Web
cd ../web
npm ci
npm run build
npm audit --omit=dev
npm run dev
```

OpenAI·데이터베이스·Google OAuth·메일 설정은 소스에 저장하지 않고 환경변수 또는 로컬 비밀 설정으로 주입합니다.

</details>
