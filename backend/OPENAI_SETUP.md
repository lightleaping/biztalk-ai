# OpenAI API 설정 가이드

## 1. OpenAI API 키 발급

1. [OpenAI 웹사이트](https://platform.openai.com/)에 접속
2. 계정 생성 또는 로그인
3. API Keys 섹션으로 이동
4. "Create new secret key" 클릭
5. API 키 복사 및 안전한 곳에 저장

## 2. 환경변수 설정

### Windows (PowerShell)
```powershell
$env:OPENAI_API_KEY="your-actual-api-key-here"
$env:OPENAI_MODEL="gpt-3.5-turbo"
$env:OPENAI_MAX_TOKENS="1000"
$env:OPENAI_TEMPERATURE="0.7"
```

### Windows (Command Prompt)
```cmd
set OPENAI_API_KEY=your-actual-api-key-here
set OPENAI_MODEL=gpt-3.5-turbo
set OPENAI_MAX_TOKENS=1000
set OPENAI_TEMPERATURE=0.7
```

### Linux/Mac
```bash
export OPENAI_API_KEY="your-actual-api-key-here"
export OPENAI_MODEL="gpt-3.5-turbo"
export OPENAI_MAX_TOKENS="1000"
export OPENAI_TEMPERATURE="0.7"
```

## 3. IDE에서 환경변수 설정

### IntelliJ IDEA
1. Run/Debug Configurations 열기
2. Environment variables 섹션에서 추가
3. OPENAI_API_KEY = your-actual-api-key-here

### VS Code
1. .vscode/launch.json 파일 생성
2. 환경변수 설정 추가

## 4. 테스트

서버 실행 후 다음 엔드포인트로 테스트:
- POST http://localhost:8080/ai/feedback
- Body: {"userInput": "Hello, could you please help me?", "context": "business_meeting"}

## 주의사항

- API 키는 절대 코드에 하드코딩하지 마세요
- .env 파일은 .gitignore에 추가하세요
- API 키가 노출되지 않도록 주의하세요