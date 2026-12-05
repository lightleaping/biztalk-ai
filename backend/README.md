# BizTalk AI 백엔드

BizTalk AI의 Spring Boot 3/Kotlin API 서버입니다. MySQL과 Flyway를 사용하며 인증, AI 시나리오, 학습 기록, 복습, 배지, 캐릭터 관계 및 커뮤니티 데이터를 제공합니다.

## 요구 환경

- Java 17
- MySQL 8
- OpenAI API 키

## 필수 환경변수

```text
OPENAI_API_KEY
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
```

예시 URL:

```text
jdbc:mysql://localhost:3306/biz_english?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Seoul
```

선택 환경변수:

```text
GOOGLE_CLIENT_ID
SMTP_USERNAME
SMTP_APP_PASSWORD
JWT_SECRET
```

Google 로그인과 Gmail 기반 비밀번호 재설정을 사용하려면 선택 환경변수도 설정해야 합니다. 실제 비밀값은 저장소에 커밋하지 마세요.

## 실행

프로젝트 최상위 폴더에서:

```powershell
cd backend
.\gradlew.bat bootRun
```

기본 API 주소는 `http://localhost:8080`입니다. 최초 실행 시 Flyway가 데이터베이스 구조를 자동으로 구성합니다.

외부 Android 사용자를 위한 HTTPS 터널까지 함께 실행하려면 프로젝트 최상위 폴더에서 다음을 사용합니다.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\Start-BizTalk-HTTPS.ps1
```

## 테스트

```powershell
.\gradlew.bat test
```

프론트엔드와 Android 빌드, 설치 및 전체 구성은 상위 [README](../README.md)와 `docs` 폴더를 참고하세요.
