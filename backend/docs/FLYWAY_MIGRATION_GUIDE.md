# Flyway 마이그레이션 가이드

## 📋 현재 마이그레이션 상태

### V1__scenario_engine_init.sql
- **목적**: 시나리오 엔진의 기본 테이블 구조 생성
- **테이블**: scenario, stage, choice
- **특징**: 
  - 외래키 제약조건으로 데이터 무결성 보장
  - 자동 증가 ID와 타임스탬프 필드 포함
  - UTF8MB4 문자셋으로 이모지 지원

### V2__scenario_seed_project_delay.sql
- **목적**: 프로젝트 지연 보고 시나리오 시드 데이터
- **시나리오**: PRJ_DELAY_REPORT_V1
- **구조**: 4단계 스테이지 + 6개 선택지
- **특징**: 점수 시스템으로 응답 품질 평가

## 🗄️ 데이터베이스 스키마

### Scenario 테이블
```sql
CREATE TABLE scenario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,        -- 시나리오 식별자
    title VARCHAR(200) NOT NULL,            -- 시나리오 제목
    description TEXT,                         -- 시나리오 설명
    first_stage_id BIGINT NULL,             -- 첫 번째 스테이지 참조
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### Stage 테이블
```sql
CREATE TABLE stage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id BIGINT NOT NULL,            -- 시나리오 참조
    name VARCHAR(150) NOT NULL,             -- 스테이지 이름
    content TEXT NOT NULL,                  -- AI 메시지 내용
    order_no INT NOT NULL,                  -- 순서
    is_terminal BOOLEAN NOT NULL DEFAULT FALSE, -- 종료 스테이지 여부
    audio_url VARCHAR(500) NULL,            -- 음성 파일 URL (향후 확장)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### Choice 테이블
```sql
CREATE TABLE choice (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stage_id BIGINT NOT NULL,              -- 스테이지 참조
    text VARCHAR(500) NOT NULL,            -- 선택지 텍스트
    next_stage_id BIGINT NULL,             -- 다음 스테이지 참조
    score_delta INT NOT NULL DEFAULT 0,    -- 점수 변화량
    hint VARCHAR(500) NULL,               -- 힌트 (학습용)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

## 🔧 Flyway 설정

### application.yml
```yaml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
```

### build.gradle.kts
```kotlin
dependencies {
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-mysql")
    runtimeOnly("com.mysql:mysql-connector-j")
}
```

## 📝 마이그레이션 명명 규칙

### 파일명 형식
```
V{version}__{description}.sql
```

### 예시
- `V1__scenario_engine_init.sql` - 초기 스키마
- `V2__scenario_seed_project_delay.sql` - 시드 데이터
- `V3__add_user_progress_tracking.sql` - 사용자 진행률 추적
- `V4__add_audio_support.sql` - 음성 지원

## 🚀 마이그레이션 실행 방법

### 1. 데이터베이스 설정
```bash
# MySQL 서버 시작
mysql -u root -p

# 데이터베이스 생성
CREATE DATABASE business CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. 애플리케이션 실행
```bash
# 백엔드 프로젝트 디렉토리로 이동
cd C:\Users\kflow\biz-english

# 애플리케이션 실행 (Flyway 자동 실행)
./gradlew bootRun
```

### 3. 마이그레이션 상태 확인
```sql
-- Flyway 히스토리 테이블 확인
SELECT * FROM flyway_schema_history;

-- 시나리오 데이터 확인
SELECT s.code, s.title, COUNT(st.id) as stage_count
FROM scenario s
LEFT JOIN stage st ON s.id = st.scenario_id
GROUP BY s.id, s.code, s.title;
```

## 📊 현재 시드 데이터

### 프로젝트 지연 보고 시나리오
- **코드**: PRJ_DELAY_REPORT_V1
- **스테이지**: 4개 (Opening → RiskSummary → AskSupport → Closing)
- **선택지**: 6개 (각 스테이지별 2개씩)
- **점수 시스템**: -2 ~ +3 범위의 응답 품질 평가

### 스테이지별 내용
1. **Opening**: "Hi [Manager Name], I'd like to give you a quick update on the timeline..."
2. **RiskSummary**: "We're currently one week behind due to integration issues..."
3. **AskSupport**: "To get back on track, we need your help to prioritize..."
4. **Closing**: "If you agree, we can proceed with the adjusted plan..."

## 🔄 향후 마이그레이션 계획

### V3__add_user_progress_tracking.sql
```sql
-- 사용자 진행률 추적 테이블
CREATE TABLE user_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id BIGINT NOT NULL,
    current_stage_id BIGINT NULL,
    score INT DEFAULT 0,
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 사용자 테이블
CREATE TABLE user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### V4__add_audio_support.sql
```sql
-- 음성 파일 테이블
CREATE TABLE audio_file (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stage_id BIGINT NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    language VARCHAR(10) DEFAULT 'en-US',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### V5__add_feedback_system.sql
```sql
-- 피드백 테이블
CREATE TABLE feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    stage_id BIGINT NOT NULL,
    choice_id BIGINT NULL,
    user_input TEXT NULL,
    feedback_text TEXT NOT NULL,
    score INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## ⚠️ 주의사항

### 1. 마이그레이션 순서
- 마이그레이션은 버전 순서대로 실행됩니다
- 이미 실행된 마이그레이션은 다시 실행되지 않습니다
- 버전 번호를 건너뛰면 안 됩니다

### 2. 롤백 정책
- Flyway는 기본적으로 롤백을 지원하지 않습니다
- 문제가 발생하면 새로운 마이그레이션으로 수정해야 합니다
- 프로덕션 환경에서는 백업을 먼저 생성하세요

### 3. 데이터 무결성
- 외래키 제약조건으로 데이터 무결성을 보장합니다
- CASCADE DELETE로 관련 데이터 자동 삭제
- SET NULL로 안전한 참조 해제

## 🧪 테스트 환경

### H2 인메모리 데이터베이스
```yaml
# application-test.yml
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    driver-class-name: org.h2.Driver
  flyway:
    enabled: true
    locations: classpath:db/migration
```

### 테스트 실행
```bash
./gradlew test
```

## 📈 모니터링

### 마이그레이션 상태 확인
```sql
-- 실행된 마이그레이션 목록
SELECT version, description, installed_on, success
FROM flyway_schema_history
ORDER BY installed_rank;

-- 테이블 구조 확인
DESCRIBE scenario;
DESCRIBE stage;
DESCRIBE choice;
```

### 성능 모니터링
```sql
-- 인덱스 사용률 확인
SHOW INDEX FROM scenario;
SHOW INDEX FROM stage;
SHOW INDEX FROM choice;

-- 쿼리 성능 분석
EXPLAIN SELECT * FROM scenario s
JOIN stage st ON s.id = st.scenario_id
WHERE s.code = 'PRJ_DELAY_REPORT_V1';
```

---

**작성일**: 2024년 12월  
**작성자**: 개발팀  
**다음 업데이트**: 새로운 마이그레이션 추가 시
