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

## 다른 Android 사용자에게 시연하기

운영자 PC에서 MySQL이 실행 중이고 필요한 환경변수가 설정된 상태에서 다음을 실행합니다.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\Start-BizTalk-HTTPS.ps1
```

출력되는 `https://...trycloudflare.com` 주소와 `dist/BizTalk-AI-1.0-tester.apk`를 사용자에게 전달합니다. 사용자는 로그인 화면 하단의 `서버 연결 설정`에서 주소를 한 번 등록합니다. Quick Tunnel은 시연용이므로 운영자 PC와 위 PowerShell 창이 켜져 있어야 하며, 다시 시작할 때 주소가 바뀔 수 있습니다.

## GitHub 제출 후 실행 조건

저장소에는 실제 비밀값을 포함하지 않습니다. 저장소를 받은 실행자는 Java 17, Node.js 18 이상, MySQL 8을 준비하고 다음 필수 환경변수를 자신의 PC에 설정해야 합니다.

```text
OPENAI_API_KEY
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
```

Google 로그인 및 Gmail 비밀번호 재설정까지 검증하려면 `GOOGLE_CLIENT_ID`, `SMTP_USERNAME`, `SMTP_APP_PASSWORD`도 별도로 설정합니다. 이후 위 HTTPS 실행 스크립트 하나로 백엔드와 외부 접속 터널을 시작할 수 있습니다. 상세 절차는 `docs/다른_사용자에게_APK_전달하기.md`를 참고하세요.

