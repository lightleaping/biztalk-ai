# 🔑 API 키 및 환경설정 가이드

## 1. OpenAI API 키 설정

### OpenAI API 키 발급
1. [OpenAI Platform](https://platform.openai.com/) 접속
2. 계정 생성 또는 로그인
3. API Keys 섹션에서 새 키 생성
4. 키 복사 (sk-로 시작하는 긴 문자열)

### 환경변수 설정 방법

#### 방법 1: 시스템 환경변수 설정 (Windows)
```cmd
set OPENAI_API_KEY=sk-your-actual-openai-api-key-here
set AZURE_SPEECH_KEY=your-actual-azure-speech-key-here
set AZURE_SPEECH_REGION=eastus
set DATABASE_PASSWORD=your-mysql-password
```

#### 방법 2: IDE에서 환경변수 설정 (IntelliJ IDEA)
1. Run Configuration 열기
2. Environment Variables 섹션에서:
   - `OPENAI_API_KEY` = `sk-your-actual-openai-api-key-here`
   - `AZURE_SPEECH_KEY` = `your-actual-azure-speech-key-here`
   - `AZURE_SPEECH_REGION` = `eastus`
   - `DATABASE_PASSWORD` = `your-mysql-password`

#### 방법 3: application.yml 직접 수정
```yaml
# OpenAI API 설정
openai.api.key=sk-your-actual-openai-api-key-here
openai.api.base-url=https://api.openai.com/v1

# Azure Speech Service 설정
azure.speech.key=your-actual-azure-speech-key-here
azure.speech.region=eastus

# 데이터베이스 설정
spring.datasource.password=your-mysql-password
```

## 2. Azure Speech Service 설정

### Azure Speech Service 키 발급
1. [Azure Portal](https://portal.azure.com/) 접속
2. Speech Services 리소스 생성
3. Keys and Endpoint 섹션에서 키 복사
4. 지역(Region) 확인 (예: eastus, westus2)

### 환경변수 설정
```cmd
set AZURE_SPEECH_KEY=your-actual-azure-speech-key-here
set AZURE_SPEECH_REGION=eastus
```

## 3. 데이터베이스 설정

### MySQL 설치 및 설정
1. MySQL 8.0+ 설치
2. 데이터베이스 생성:
   ```sql
   CREATE DATABASE biz_english CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. 사용자 생성 및 권한 부여:
   ```sql
   CREATE USER 'bizenglish'@'localhost' IDENTIFIED BY 'your-password';
   GRANT ALL PRIVILEGES ON biz_english.* TO 'bizenglish'@'localhost';
   FLUSH PRIVILEGES;
   ```

### 환경변수 설정
```cmd
set DATABASE_URL=jdbc:mysql://localhost:3306/biz_english
set DATABASE_USERNAME=bizenglish
set DATABASE_PASSWORD=your-password
```

## 4. 실행 방법

### 백엔드 실행
```bash
cd biz-english
./gradlew bootRun
```

### 프론트엔드 실행
```bash
cd webui
npm run dev
```

## 5. API 키 확인 방법

### 로그에서 확인
애플리케이션 실행 시 다음과 같은 로그가 나타납니다:

**API 키가 설정된 경우:**
```
✅ OpenAI API 키가 설정되었습니다.
✅ Azure Speech API 키가 설정되었습니다.
```

**API 키가 설정되지 않은 경우:**
```
⚠️ OpenAI API 키가 설정되지 않았습니다. Mock 모드로 실행됩니다.
⚠️ Azure Speech API 키가 설정되지 않았습니다. Mock 모드로 실행됩니다.
```

## 6. Mock 모드 vs 실제 API 모드

### Mock 모드 (API 키 없음)
- 실제 API 호출 없이 샘플 응답 반환
- 개발 및 테스트용
- 비용 발생 없음
- 제한된 기능

### 실제 API 모드 (API 키 있음)
- 실제 OpenAI GPT-4 API 호출
- 실제 Azure Speech Service 사용
- 비용 발생 (사용량에 따라)
- 완전한 기능

## 7. 비용 관리

### OpenAI API 비용
- GPT-4: $0.03/1K tokens (입력), $0.06/1K tokens (출력)
- GPT-3.5-turbo: $0.001/1K tokens (입력), $0.002/1K tokens (출력)
- 사용량 제한 설정 가능

### Azure Speech Service 비용
- STT: $1.00/시간
- TTS: $16.00/시간
- 무료 할당량: 월 5시간

## 8. 문제 해결

### 일반적인 문제들
1. **API 키 오류**: 키가 올바른지 확인
2. **네트워크 오류**: 인터넷 연결 확인
3. **데이터베이스 연결 오류**: MySQL 서비스 실행 확인
4. **CORS 오류**: 프론트엔드 URL이 허용 목록에 있는지 확인

### 로그 확인
```bash
# 백엔드 로그 확인
tail -f logs/application.log

# 데이터베이스 연결 확인
mysql -u bizenglish -p biz_english
```

## 9. 보안 주의사항

⚠️ **중요**: API 키는 절대 공개 저장소에 커밋하지 마세요!

- `.env` 파일을 `.gitignore`에 추가
- 환경변수 사용 권장
- 정기적인 키 로테이션
- 사용량 모니터링
