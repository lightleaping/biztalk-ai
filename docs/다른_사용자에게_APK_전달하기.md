# BizTalk AI를 다른 사용자에게 전달하기

## 운영자 PC에서 할 일

1. MySQL이 실행 중인지 확인합니다.
2. PowerShell에서 프로젝트 최상위 폴더로 이동합니다.
3. 다음 명령을 실행합니다. 실행 정책 오류가 나면 아래처럼 `-ExecutionPolicy Bypass`를 사용합니다.

   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\Start-BizTalk-HTTPS.ps1
   ```

4. 화면에 표시되는 `https://...trycloudflare.com` 주소를 복사합니다.
5. `dist\BizTalk-AI-1.0-tester.apk`와 HTTPS 주소를 사용자에게 전달합니다.
6. 사용자가 앱을 이용하는 동안 백엔드와 터널 창을 종료하지 않습니다.

OpenAI API 키, DB 비밀번호, SMTP 앱 비밀번호는 운영자 PC의 환경변수에만 저장합니다. APK나 채팅으로 전달하지 않습니다.

## 앱을 받은 사용자가 할 일

1. Android 설정에서 해당 파일 출처의 `알 수 없는 앱 설치`를 이번 설치에만 허용합니다.
2. `BizTalk-AI-1.0-tester.apk`를 설치합니다.
3. 로그인 화면 아래의 `서버 연결 설정`을 엽니다.
4. 전달받은 `https://...trycloudflare.com` 주소를 붙여 넣고 `연결`을 누릅니다.
5. `서버 연결 완료`가 표시되면 회원가입, 로그인 또는 게스트 체험을 시작합니다.

## 알아둘 점

- Quick Tunnel은 시연·테스트용입니다.
- 운영자 PC, 백엔드 또는 터널을 끄면 다른 사용자는 연결할 수 없습니다.
- 터널을 다시 실행하면 주소가 바뀔 수 있습니다. 새 주소를 다시 전달하면 APK를 재설치할 필요는 없습니다.
- 사용자의 OpenAI 요청은 운영자 PC에 설정된 API 키의 크레딧을 사용합니다.
- 정식 공개 배포에는 고정 도메인의 Cloudflare Tunnel과 별도의 Android 릴리스 서명 키를 권장합니다.

## GitHub에서 받은 사람이 서버를 실행하려면

저장소에 API 키나 DB 비밀번호를 올리지 않습니다. 실행하는 사람이 Java 17, Node.js 18 이상, MySQL 8을 설치하고 다음 환경변수를 자신의 PC에 설정해야 합니다.

- `OPENAI_API_KEY`
- `SPRING_DATASOURCE_URL` (`jdbc:mysql://localhost:3306/biz_english?...`)
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- 선택: `GOOGLE_CLIENT_ID`, `SMTP_USERNAME`, `SMTP_APP_PASSWORD`, `JWT_SECRET`

MySQL에 `biz_english` 데이터베이스와 해당 데이터베이스 권한을 가진 사용자를 만든 다음 위 서버 실행 명령을 사용하면 Flyway가 테이블을 자동 구성합니다. Google 로그인과 이메일 비밀번호 재설정을 제외한 핵심 기능은 선택 환경변수 없이도 실행할 수 있습니다.
