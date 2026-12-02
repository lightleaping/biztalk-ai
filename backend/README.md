# AI 기반 비즈니스 영어 학습 앱

AI 기반 비즈니스 영어 학습 앱은 Spring Boot + Kotlin 백엔드와 React 프론트엔드, Android 앱으로 구성된 종합적인 영어 학습 플랫폼입니다.

## 🎯 주요 기능

### 1. 학습 모드
- **Scenario 모드**: AI와의 대화형 시나리오 학습
- **Daily Lesson**: 일일 어휘 및 문법 학습
- **Quiz 모드**: 지식 테스트 및 평가
- **Dialogue 모드**: 대화 연습 및 발음 교정

### 2. AI 기능
- **실시간 피드백**: OpenAI 기반 응답 분석 및 개선 제안
- **음성 인식**: Azure Speech-to-Text 연동
- **음성 합성**: Azure Text-to-Speech 연동
- **시나리오 생성**: AI 기반 맞춤형 학습 시나리오

### 3. 게임화 요소
- **배지 시스템**: 다양한 업적 및 도전 과제
- **호감도 시스템**: 캐릭터와의 관계도 관리
- **멀티 엔딩**: 선택에 따른 다양한 결말
- **레벨 시스템**: 경험치 기반 진행도 추적

### 4. 복습 시스템
- **간격 반복**: 과학적 복습 스케줄링
- **키 프레이즈**: 중요 표현 추출 및 관리
- **진행률 추적**: 학습 성과 모니터링

### 5. 커뮤니티
- **게시판**: 학습 경험 공유
- **댓글 시스템**: 상호 피드백
- **트렌딩**: 인기 게시물 추천

### 6. 알림 시스템
- **일일 알림**: 학습 리마인더
- **성과 알림**: 배지 획득, 레벨업 알림
- **커뮤니티 알림**: 댓글, 좋아요 알림

## 🏗️ 시스템 아키텍처

### 백엔드 (Spring Boot + Kotlin)
- **프레임워크**: Spring Boot 3.5.5
- **언어**: Kotlin
- **데이터베이스**: MySQL + JPA + Flyway
- **인증**: JWT 기반
- **API 문서**: Swagger
- **AI 연동**: OpenAI API
- **음성 서비스**: Azure Speech Services

### 프론트엔드 (React)
- **프레임워크**: React 18
- **상태 관리**: Redux Toolkit / Zustand
- **라우팅**: React Router
- **UI 라이브러리**: Material-UI / Ant Design
- **HTTP 클라이언트**: Axios
- **실시간 통신**: WebSocket
- **오프라인 지원**: Service Worker

### Android 앱
- **언어**: Kotlin
- **아키텍처**: MVVM
- **UI**: Jetpack Compose
- **의존성 주입**: Hilt
- **네트워킹**: Retrofit
- **로컬 저장소**: Room + DataStore

## 📊 데이터베이스 스키마

### 주요 테이블
- `user`: 사용자 정보
- `scenario`: 시나리오 정보
- `stage`: 시나리오 단계
- `choice`: 선택지
- `session`: 학습 세션
- `session_turn`: 세션 턴
- `badge`: 배지 정보
- `user_badge`: 사용자 배지
- `review_item`: 복습 항목
- `community_post`: 커뮤니티 게시물
- `community_comment`: 커뮤니티 댓글

## 🚀 설치 및 실행

### 백엔드 실행
```bash
# 프로젝트 디렉토리로 이동
cd biz-english

# 의존성 설치
./gradlew build

# 애플리케이션 실행
./gradlew bootRun
```

### 프론트엔드 실행
```bash
# React 프로젝트 생성 (예시)
npx create-react-app biz-english-frontend
cd biz-english-frontend

# 의존성 설치
npm install

# 개발 서버 실행
npm start
```

### Android 앱 실행
```bash
# Android Studio에서 프로젝트 열기
# 또는 명령줄에서 빌드
./gradlew assembleDebug
```

## 📱 앱 사용법

### 1. 회원가입/로그인
- 이메일과 비밀번호로 계정 생성
- JWT 토큰 기반 인증

### 2. 학습 모드 선택
- **Scenario**: AI와의 대화형 학습
- **Daily Lesson**: 일일 학습 콘텐츠
- **Quiz**: 지식 테스트
- **Dialogue**: 대화 연습

### 3. 진행도 확인
- 대시보드에서 학습 통계 확인
- 배지 및 레벨 업데이트
- 복습 스케줄 관리

### 4. 커뮤니티 참여
- 학습 경험 공유
- 다른 사용자와 소통
- 트렌딩 게시물 확인

## 🔧 개발 환경 설정

### 필수 요구사항
- Java 17+
- Node.js 18+
- Android Studio
- MySQL 8.0+
- Docker (선택사항)

### 환경 변수 설정
```bash
# 백엔드
export OPENAI_API_KEY="your-openai-api-key"
export AZURE_SPEECH_KEY="your-azure-speech-key"
export AZURE_SPEECH_REGION="your-azure-region"
export JWT_SECRET="your-jwt-secret"

# 프론트엔드
export REACT_APP_API_BASE_URL="http://localhost:8080"
export REACT_APP_WS_URL="ws://localhost:8080/ws"
```

## 📊 API 문서

### 주요 엔드포인트

#### 인증
- `POST /auth/signup` - 회원가입
- `POST /auth/login` - 로그인
- `POST /auth/refresh` - 토큰 갱신
- `POST /auth/logout` - 로그아웃

#### 시나리오
- `GET /api/scenario/types` - 시나리오 타입 조회
- `POST /api/scenario/generate` - 시나리오 생성
- `GET /api/scenario/{id}` - 시나리오 조회
- `POST /api/scenario/feedback` - 피드백 요청

#### 세션
- `POST /api/session/start` - 세션 시작
- `POST /api/session/{id}/turn` - 턴 제출
- `POST /api/session/{id}/complete` - 세션 완료

#### AI 기능
- `POST /api/ai/feedback` - AI 피드백
- `POST /api/ai/generate-scenario` - AI 시나리오 생성
- `POST /api/ai/analyze-speech` - 음성 분석
- `POST /api/ai/suggest-improvements` - 개선 제안

#### 음성
- `POST /api/speechtts/stt` - 음성 인식
- `POST /api/speechtts/tts` - 음성 합성
- `GET /api/speechtts/voices` - 사용 가능한 음성 조회

#### 배지
- `GET /api/badge/user/{userId}` - 사용자 배지 조회
- `GET /api/badge/available/{userId}` - 획득 가능한 배지 조회
- `POST /api/badge/award` - 배지 수여

#### 복습
- `POST /review/add` - 복습 항목 추가
- `POST /review/today` - 오늘의 복습 조회
- `PUT /review/complete` - 복습 완료

#### 커뮤니티
- `GET /api/community/posts` - 게시물 조회
- `POST /api/community/posts` - 게시물 생성
- `POST /api/community/posts/{id}/like` - 좋아요
- `POST /api/community/posts/{id}/comment` - 댓글 작성

#### 알림
- `GET /api/notification/settings/{userId}` - 알림 설정 조회
- `PUT /api/notification/settings/{userId}` - 알림 설정 업데이트
- `GET /api/notification/history/{userId}` - 알림 히스토리 조회

Swagger UI: `http://localhost:8080/swagger-ui.html`

## 🧪 테스트

### 백엔드 테스트
```bash
./gradlew test
./gradlew integrationTest
```

### 프론트엔드 테스트
```bash
npm test
npm run test:coverage
```

### Android 앱 테스트
```bash
./gradlew test
./gradlew connectedAndroidTest
```

## 📈 성능 최적화

### 백엔드
- JPA 쿼리 최적화
- 캐싱 전략 (Redis)
- 비동기 처리 (Coroutines)
- API 응답 압축

### 프론트엔드
- 코드 스플리팅
- 지연 로딩
- 이미지 최적화
- 번들 크기 최적화

### Android 앱
- 메모리 관리
- 배터리 최적화
- 네트워크 효율성
- 오프라인 지원

## 🔒 보안

### 인증 및 권한
- JWT 토큰 기반 인증
- 역할 기반 접근 제어 (RBAC)
- API 키 관리
- 세션 관리

### 데이터 보호
- HTTPS 강제
- 입력 검증 및 살균
- SQL 인젝션 방지
- XSS 방지

### 개인정보 보호
- GDPR 준수
- 데이터 암호화
- 개인정보 최소 수집
- 사용자 동의 관리

## 🚀 배포

### 백엔드 배포
```bash
# Docker 이미지 빌드
docker build -t biz-english-backend .

# 컨테이너 실행
docker run -p 8080:8080 biz-english-backend
```

### 프론트엔드 배포
```bash
# 프로덕션 빌드
npm run build

# 정적 파일 서빙
npm install -g serve
serve -s build
```

### Android 앱 배포
```bash
# 릴리스 빌드
./gradlew assembleRelease

# APK 서명 및 배포
./gradlew installRelease
```

## 🤝 기여하기

1. 프로젝트 포크
2. 기능 브랜치 생성 (`git checkout -b feature/AmazingFeature`)
3. 변경사항 커밋 (`git commit -m 'Add some AmazingFeature'`)
4. 브랜치에 푸시 (`git push origin feature/AmazingFeature`)
5. Pull Request 생성

## 📝 라이선스

이 프로젝트는 MIT 라이선스 하에 있습니다.

## 📞 지원

- 이메일: support@bizenglish.com
- 문서: [Wiki](https://github.com/your-org/biz-english/wiki)
- 이슈: [GitHub Issues](https://github.com/your-org/biz-english/issues)

## 🎉 감사의 말

이 프로젝트는 다음 오픈소스 프로젝트들의 도움을 받았습니다:
- Spring Boot
- React
- Android Jetpack
- OpenAI API
- Azure Speech Services