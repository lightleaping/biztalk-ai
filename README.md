# BizTalk AI

업무 영어를 실제 AI 시나리오로 연습하는 통합 애플리케이션입니다. React/Vite 웹·Capacitor Android 클라이언트와 Spring Boot/MySQL 백엔드로 구성됩니다.

## 구성

- `web/`: 웹 UI와 Capacitor Android 프로젝트
- `backend/`: Spring Boot API, 인증, AI 시나리오, 복습, 캐릭터 관계, 커뮤니티
- `docs/`: 사용자 사용법, 개발자 구성, 100개 E2E 시나리오 및 결함 보고서

## 로컬 실행

```powershell
cd backend
.\gradlew.bat bootRun

cd ..\web
npm install
npm run dev
```

기본 주소는 웹 `http://localhost:3000`, API `http://localhost:8080`입니다. OpenAI·MySQL·Google OAuth·SMTP 값은 소스에 저장하지 않고 환경변수 또는 로컬 비밀 설정으로 주입합니다.

## Android 빌드

```powershell
cd web
npm run build
npx cap sync android
cd android
.\gradlew.bat assembleDebug
```

상세 설정과 검증 범위는 `docs/BizTalk_AI_개발자를_위한_구성.md`를 참고하세요.
