# 배포 가이드

이 문서는 AI 기반 비즈니스 영어 학습 앱의 배포 방법을 설명합니다.

## 📋 목차

1. [시스템 요구사항](#시스템-요구사항)
2. [백엔드 배포](#백엔드-배포)
3. [Android 앱 배포](#android-앱-배포)
4. [프론트엔드 배포](#프론트엔드-배포)
5. [데이터베이스 설정](#데이터베이스-설정)
6. [환경 변수 설정](#환경-변수-설정)
7. [모니터링 및 로깅](#모니터링-및-로깅)
8. [보안 설정](#보안-설정)
9. [CI/CD 파이프라인](#cicd-파이프라인)
10. [문제 해결](#문제-해결)

## 💻 시스템 요구사항

### 서버 요구사항
- **OS**: Ubuntu 20.04 LTS 이상
- **CPU**: 2 cores 이상
- **RAM**: 4GB 이상
- **Storage**: 50GB 이상
- **Network**: 인터넷 연결

### 소프트웨어 요구사항
- **Java**: OpenJDK 17 이상
- **Node.js**: 18.x 이상
- **MySQL**: 8.0 이상
- **Docker**: 20.x 이상
- **Nginx**: 1.18 이상

## 🚀 백엔드 배포

### 1. Docker를 사용한 배포

#### Dockerfile 생성
```dockerfile
# Dockerfile
FROM openjdk:17-jdk-slim

WORKDIR /app

# Gradle wrapper 및 의존성 파일 복사
COPY gradlew .
COPY gradle gradle
COPY build.gradle.kts .
COPY settings.gradle.kts .

# 소스 코드 복사
COPY src src

# 애플리케이션 빌드
RUN ./gradlew build -x test

# 실행 가능한 JAR 파일 복사
COPY build/libs/*.jar app.jar

# 포트 노출
EXPOSE 8080

# 애플리케이션 실행
ENTRYPOINT ["java", "-jar", "app.jar"]
```

#### Docker Compose 설정
```yaml
# docker-compose.yml
version: '3.8'

services:
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - SPRING_DATASOURCE_URL=jdbc:mysql://db:3306/bizenglish
      - SPRING_DATASOURCE_USERNAME=bizenglish
      - SPRING_DATASOURCE_PASSWORD=password
      - OPENAI_API_KEY=${OPENAI_API_KEY}
      - AZURE_SPEECH_KEY=${AZURE_SPEECH_KEY}
      - AZURE_SPEECH_REGION=${AZURE_SPEECH_REGION}
    depends_on:
      - db
    restart: unless-stopped

  db:
    image: mysql:8.0
    environment:
      - MYSQL_ROOT_PASSWORD=rootpassword
      - MYSQL_DATABASE=bizenglish
      - MYSQL_USER=bizenglish
      - MYSQL_PASSWORD=password
    volumes:
      - mysql_data:/var/lib/mysql
      - ./init.sql:/docker-entrypoint-initdb.d/init.sql
    ports:
      - "3306:3306"
    restart: unless-stopped

  nginx:
    image: nginx:alpine
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf
      - ./ssl:/etc/nginx/ssl
    depends_on:
      - app
    restart: unless-stopped

volumes:
  mysql_data:
```

#### 배포 스크립트
```bash
#!/bin/bash
# deploy.sh

set -e

echo "🚀 Starting deployment..."

# 환경 변수 확인
if [ -z "$OPENAI_API_KEY" ]; then
    echo "❌ OPENAI_API_KEY is not set"
    exit 1
fi

if [ -z "$AZURE_SPEECH_KEY" ]; then
    echo "❌ AZURE_SPEECH_KEY is not set"
    exit 1
fi

# Docker 이미지 빌드
echo "📦 Building Docker image..."
docker build -t bizenglish-backend .

# 기존 컨테이너 중지
echo "🛑 Stopping existing containers..."
docker-compose down

# 새 컨테이너 시작
echo "▶️ Starting new containers..."
docker-compose up -d

# 헬스 체크
echo "🔍 Health check..."
sleep 30
curl -f http://localhost:8080/actuator/health || exit 1

echo "✅ Deployment completed successfully!"
```

### 2. 수동 배포

#### 빌드 및 패키징
```bash
# 프로젝트 빌드
./gradlew clean build

# JAR 파일 생성 확인
ls -la build/libs/

# 프로덕션 프로파일로 실행
java -jar build/libs/bizenglish-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

#### systemd 서비스 설정
```ini
# /etc/systemd/system/bizenglish.service
[Unit]
Description=BizEnglish Backend Service
After=network.target

[Service]
Type=simple
User=bizenglish
WorkingDirectory=/opt/bizenglish
ExecStart=/usr/bin/java -jar /opt/bizenglish/bizenglish-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

#### 서비스 등록 및 시작
```bash
# 서비스 등록
sudo systemctl daemon-reload
sudo systemctl enable bizenglish
sudo systemctl start bizenglish

# 상태 확인
sudo systemctl status bizenglish
```

## 📱 Android 앱 배포

### 1. 개발 환경 설정

#### Android Studio 설정
```bash
# Android Studio 설치
sudo snap install android-studio --classic

# Android SDK 설정
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/emulator
export PATH=$PATH:$ANDROID_HOME/tools
export PATH=$PATH:$ANDROID_HOME/tools/bin
export PATH=$PATH:$ANDROID_HOME/platform-tools
```

#### Gradle 설정
```kotlin
// app/build.gradle.kts
android {
    compileSdk 34

    defaultConfig {
        applicationId "com.lightleaping.bizenglish"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore/release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
}
```

### 2. APK 빌드

#### 디버그 빌드
```bash
# 디버그 APK 빌드
./gradlew assembleDebug

# 빌드된 APK 확인
ls -la app/build/outputs/apk/debug/
```

#### 릴리스 빌드
```bash
# 릴리스 APK 빌드
./gradlew assembleRelease

# 빌드된 APK 확인
ls -la app/build/outputs/apk/release/
```

### 3. AAB (Android App Bundle) 빌드

#### AAB 빌드
```bash
# AAB 빌드
./gradlew bundleRelease

# 빌드된 AAB 확인
ls -la app/build/outputs/bundle/release/
```

### 4. Google Play Store 배포

#### Play Console 설정
1. Google Play Console에 로그인
2. 새 앱 생성
3. 앱 정보 입력
4. AAB 파일 업로드
5. 스토어 등록 정보 작성
6. 콘텐츠 등급 설정
7. 타겟 대상 설정
8. 앱 검토 제출

#### 배포 스크립트
```bash
#!/bin/bash
# deploy-android.sh

set -e

echo "📱 Starting Android app deployment..."

# 환경 변수 확인
if [ -z "$GOOGLE_PLAY_SERVICE_ACCOUNT_KEY" ]; then
    echo "❌ GOOGLE_PLAY_SERVICE_ACCOUNT_KEY is not set"
    exit 1
fi

# AAB 빌드
echo "🔨 Building AAB..."
./gradlew bundleRelease

# AAB 파일 경로
AAB_FILE="app/build/outputs/bundle/release/app-release.aab"

# Google Play Console에 업로드
echo "📤 Uploading to Google Play Console..."
fastlane supply --aab "$AAB_FILE" --track production

echo "✅ Android app deployment completed successfully!"
```

## 🌐 프론트엔드 배포

### 1. React 앱 빌드

#### 프로덕션 빌드
```bash
# 의존성 설치
npm install

# 프로덕션 빌드
npm run build

# 빌드 결과 확인
ls -la build/
```

#### 환경 변수 설정
```bash
# .env.production
REACT_APP_API_BASE_URL=https://api.bizenglish.com
REACT_APP_WS_URL=wss://api.bizenglish.com
REACT_APP_OPENAI_API_KEY=your-openai-api-key
REACT_APP_AZURE_SPEECH_KEY=your-azure-speech-key
REACT_APP_AZURE_SPEECH_REGION=your-azure-region
```

### 2. Nginx를 사용한 배포

#### Nginx 설정
```nginx
# /etc/nginx/sites-available/bizenglish
server {
    listen 80;
    server_name bizenglish.com www.bizenglish.com;
    
    # HTTP에서 HTTPS로 리다이렉트
    return 301 https://$server_name$request_uri;
}

server {
    listen 443 ssl http2;
    server_name bizenglish.com www.bizenglish.com;
    
    # SSL 인증서 설정
    ssl_certificate /etc/nginx/ssl/cert.pem;
    ssl_certificate_key /etc/nginx/ssl/key.pem;
    
    # SSL 보안 설정
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers ECDHE-RSA-AES256-GCM-SHA512:DHE-RSA-AES256-GCM-SHA512:ECDHE-RSA-AES256-GCM-SHA384:DHE-RSA-AES256-GCM-SHA384;
    ssl_prefer_server_ciphers off;
    
    # 정적 파일 서빙
    root /var/www/bizenglish/build;
    index index.html;
    
    # Gzip 압축
    gzip on;
    gzip_vary on;
    gzip_min_length 1024;
    gzip_types text/plain text/css text/xml text/javascript application/javascript application/xml+rss application/json;
    
    # 캐시 설정
    location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg)$ {
        expires 1y;
        add_header Cache-Control "public, immutable";
    }
    
    # API 프록시
    location /api {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
    
    # WebSocket 프록시
    location /ws {
        proxy_pass http://localhost:8080;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
    
    # SPA 라우팅
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

#### 배포 스크립트
```bash
#!/bin/bash
# deploy-frontend.sh

set -e

echo "🌐 Starting frontend deployment..."

# 프로덕션 빌드
echo "🔨 Building React app..."
npm run build

# 기존 파일 백업
echo "💾 Backing up existing files..."
sudo cp -r /var/www/bizenglish /var/www/bizenglish.backup.$(date +%Y%m%d_%H%M%S)

# 새 파일 배포
echo "📦 Deploying new files..."
sudo rm -rf /var/www/bizenglish/build
sudo cp -r build /var/www/bizenglish/

# 권한 설정
echo "🔐 Setting permissions..."
sudo chown -R www-data:www-data /var/www/bizenglish
sudo chmod -R 755 /var/www/bizenglish

# Nginx 설정 테스트
echo "🧪 Testing Nginx configuration..."
sudo nginx -t

# Nginx 재시작
echo "🔄 Restarting Nginx..."
sudo systemctl reload nginx

echo "✅ Frontend deployment completed successfully!"
```

### 3. Docker를 사용한 배포

#### Dockerfile
```dockerfile
# Dockerfile
FROM node:18-alpine as build

WORKDIR /app
COPY package*.json ./
RUN npm ci --only=production

COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/build /usr/share/nginx/html
COPY nginx.conf /etc/nginx/nginx.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

#### Docker Compose
```yaml
# docker-compose.frontend.yml
version: '3.8'

services:
  frontend:
    build: .
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf
      - ./ssl:/etc/nginx/ssl
    environment:
      - REACT_APP_API_BASE_URL=https://api.bizenglish.com
      - REACT_APP_WS_URL=wss://api.bizenglish.com
    restart: unless-stopped
```

## 🗄️ 데이터베이스 설정

### 1. MySQL 설정

#### 데이터베이스 생성
```sql
-- 데이터베이스 생성
CREATE DATABASE bizenglish CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 사용자 생성
CREATE USER 'bizenglish'@'%' IDENTIFIED BY 'password';
GRANT ALL PRIVILEGES ON bizenglish.* TO 'bizenglish'@'%';
FLUSH PRIVILEGES;
```

#### 초기 데이터 설정
```sql
-- 시나리오 타입 초기 데이터
INSERT INTO scenario_type (id, name, description, icon, estimated_duration) VALUES
('meeting', 'Business Meeting', '비즈니스 회의 시나리오', '🤝', 15),
('presentation', 'Presentation', '프레젠테이션 시나리오', '📊', 20),
('interview', 'Job Interview', '면접 시나리오', '💼', 25),
('negotiation', 'Negotiation', '협상 시나리오', '🤝', 30);

-- 캐릭터 초기 데이터
INSERT INTO character (id, name, role, personality, emoji, initial_likability) VALUES
('alex', 'Alex', 'Manager', 'Professional and supportive', '👨‍💼', 70),
('sarah', 'Sarah', 'Colleague', 'Friendly and helpful', '👩‍💼', 75),
('mike', 'Mike', 'Client', 'Demanding but fair', '👨‍💻', 65),
('emma', 'Emma', 'HR Manager', 'Professional and approachable', '👩‍💼', 80);

-- 배지 초기 데이터
INSERT INTO badges (name, description, icon, rarity, category, requirements) VALUES
('Scenario Master', 'Complete your first scenario', '🏆', 'rare', 'scenario', 'Complete 1 scenario'),
('Quiz Champion', 'Score 90% or higher on a quiz', '🎯', 'epic', 'quiz', 'Score 90% or higher on a quiz'),
('Dialogue Expert', 'Complete 10 dialogue sessions', '💬', 'rare', 'dialogue', 'Complete 10 dialogue sessions'),
('Review Master', 'Master 50 review items', '📚', 'epic', 'review', 'Master 50 review items');
```

### 2. 데이터베이스 마이그레이션

#### Flyway 설정
```properties
# application-prod.properties
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.flyway.baseline-on-migrate=true
spring.flyway.validate-on-migrate=true
```

#### 마이그레이션 스크립트
```sql
-- V1__Initial_schema.sql
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- V2__Add_scenario_tables.sql
CREATE TABLE scenario_type (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    icon VARCHAR(10),
    estimated_duration INT
);

-- V3__Add_badge_tables.sql
CREATE TABLE badges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    icon VARCHAR(10),
    rarity VARCHAR(20),
    category VARCHAR(50),
    requirements TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

## 🔧 환경 변수 설정

### 1. 백엔드 환경 변수

#### application-prod.properties
```properties
# 서버 설정
server.port=8080
server.servlet.context-path=/

# 데이터베이스 설정
spring.datasource.url=jdbc:mysql://localhost:3306/bizenglish?useSSL=false&serverTimezone=UTC
spring.datasource.username=bizenglish
spring.datasource.password=password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA 설정
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect

# JWT 설정
jwt.secret=your-jwt-secret-key
jwt.expiration=86400000
jwt.refresh-expiration=604800000

# OpenAI 설정
openai.api.key=${OPENAI_API_KEY}
openai.api.url=https://api.openai.com/v1

# Azure Speech 설정
azure.speech.key=${AZURE_SPEECH_KEY}
azure.speech.region=${AZURE_SPEECH_REGION}

# 로깅 설정
logging.level.com.lightleaping.bizenglish=INFO
logging.level.org.springframework.web=INFO
logging.file.name=/var/log/bizenglish/application.log
```

### 2. 환경 변수 파일

#### .env
```bash
# 데이터베이스
DB_HOST=localhost
DB_PORT=3306
DB_NAME=bizenglish
DB_USER=bizenglish
DB_PASSWORD=password

# JWT
JWT_SECRET=your-jwt-secret-key
JWT_EXPIRATION=86400000
JWT_REFRESH_EXPIRATION=604800000

# OpenAI
OPENAI_API_KEY=your-openai-api-key

# Azure Speech
AZURE_SPEECH_KEY=your-azure-speech-key
AZURE_SPEECH_REGION=your-azure-region

# 이메일 (선택사항)
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-email@gmail.com
SMTP_PASSWORD=your-app-password
```

## 📊 모니터링 및 로깅

### 1. 로깅 설정

#### Logback 설정
```xml
<!-- logback-spring.xml -->
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>/var/log/bizenglish/application.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.TimeBasedRollingPolicy">
            <fileNamePattern>/var/log/bizenglish/application.%d{yyyy-MM-dd}.log</fileNamePattern>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="STDOUT" />
        <appender-ref ref="FILE" />
    </root>
</configuration>
```

### 2. 헬스 체크

#### Actuator 설정
```properties
# application-prod.properties
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=when-authorized
management.health.db.enabled=true
management.health.diskspace.enabled=true
```

#### 커스텀 헬스 체크
```kotlin
@Component
class CustomHealthIndicator : HealthIndicator {
    
    override fun health(): Health {
        return try {
            // 데이터베이스 연결 확인
            // 외부 API 연결 확인
            Health.up()
                .withDetail("database", "UP")
                .withDetail("openai", "UP")
                .withDetail("azure", "UP")
                .build()
        } catch (e: Exception) {
            Health.down()
                .withDetail("error", e.message)
                .build()
        }
    }
}
```

### 3. 메트릭 수집

#### Micrometer 설정
```properties
# application-prod.properties
management.metrics.export.prometheus.enabled=true
management.metrics.export.prometheus.port=8081
```

#### 커스텀 메트릭
```kotlin
@Component
class CustomMetrics {
    
    private val sessionCounter = Counter.builder("sessions.completed")
        .description("Number of completed sessions")
        .register(Metrics.globalRegistry)
    
    private val responseTimeTimer = Timer.builder("api.response.time")
        .description("API response time")
        .register(Metrics.globalRegistry)
    
    fun incrementSessionCounter() {
        sessionCounter.increment()
    }
    
    fun recordResponseTime(duration: Duration) {
        responseTimeTimer.record(duration)
    }
}
```

## 🔒 보안 설정

### 1. SSL/TLS 설정

#### Let's Encrypt 인증서 발급
```bash
# Certbot 설치
sudo apt update
sudo apt install certbot python3-certbot-nginx

# 인증서 발급
sudo certbot --nginx -d bizenglish.com -d www.bizenglish.com

# 자동 갱신 설정
sudo crontab -e
# 다음 줄 추가:
# 0 12 * * * /usr/bin/certbot renew --quiet
```

### 2. 방화벽 설정

#### UFW 설정
```bash
# UFW 활성화
sudo ufw enable

# 기본 정책 설정
sudo ufw default deny incoming
sudo ufw default allow outgoing

# 필요한 포트 열기
sudo ufw allow 22/tcp    # SSH
sudo ufw allow 80/tcp    # HTTP
sudo ufw allow 443/tcp   # HTTPS
sudo ufw allow 8080/tcp  # Backend API

# 상태 확인
sudo ufw status
```

### 3. 보안 헤더 설정

#### Nginx 보안 헤더
```nginx
# nginx.conf
add_header X-Frame-Options "SAMEORIGIN" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-XSS-Protection "1; mode=block" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;
add_header Content-Security-Policy "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; img-src 'self' data: https:; font-src 'self'; connect-src 'self' wss: https:;" always;
```

## 🔄 CI/CD 파이프라인

### 1. GitHub Actions 설정

#### 백엔드 CI/CD
```yaml
# .github/workflows/backend.yml
name: Backend CI/CD

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  test:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 17
      uses: actions/setup-java@v3
      with:
        java-version: '17'
        distribution: 'temurin'
    
    - name: Cache Gradle packages
      uses: actions/cache@v3
      with:
        path: |
          ~/.gradle/caches
          ~/.gradle/wrapper
        key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
        restore-keys: |
          ${{ runner.os }}-gradle-
    
    - name: Run tests
      run: ./gradlew test
    
    - name: Build application
      run: ./gradlew build -x test

  deploy:
    needs: test
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Deploy to server
      uses: appleboy/ssh-action@v0.1.5
      with:
        host: ${{ secrets.HOST }}
        username: ${{ secrets.USERNAME }}
        key: ${{ secrets.SSH_KEY }}
        script: |
          cd /opt/bizenglish
          git pull origin main
          ./gradlew build -x test
          sudo systemctl restart bizenglish
```

#### 프론트엔드 CI/CD
```yaml
# .github/workflows/frontend.yml
name: Frontend CI/CD

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  test:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up Node.js
      uses: actions/setup-node@v3
      with:
        node-version: '18'
        cache: 'npm'
    
    - name: Install dependencies
      run: npm ci
    
    - name: Run tests
      run: npm test -- --coverage --watchAll=false
    
    - name: Build application
      run: npm run build
      env:
        REACT_APP_API_BASE_URL: https://api.bizenglish.com
        REACT_APP_WS_URL: wss://api.bizenglish.com

  deploy:
    needs: test
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Deploy to server
      uses: appleboy/ssh-action@v0.1.5
      with:
        host: ${{ secrets.HOST }}
        username: ${{ secrets.USERNAME }}
        key: ${{ secrets.SSH_KEY }}
        script: |
          cd /var/www/bizenglish
          git pull origin main
          npm ci
          npm run build
          sudo systemctl reload nginx
```

### 2. Docker Hub 배포

#### Docker 이미지 빌드 및 푸시
```yaml
# .github/workflows/docker.yml
name: Docker Build and Push

on:
  push:
    branches: [ main ]
    tags: [ 'v*' ]

jobs:
  build-and-push:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up Docker Buildx
      uses: docker/setup-buildx-action@v2
    
    - name: Login to Docker Hub
      uses: docker/login-action@v2
      with:
        username: ${{ secrets.DOCKER_USERNAME }}
        password: ${{ secrets.DOCKER_PASSWORD }}
    
    - name: Build and push
      uses: docker/build-push-action@v4
      with:
        context: .
        push: true
        tags: |
          ${{ secrets.DOCKER_USERNAME }}/bizenglish:latest
          ${{ secrets.DOCKER_USERNAME }}/bizenglish:${{ github.sha }}
        cache-from: type=gha
        cache-to: type=gha,mode=max
```

## 🚨 문제 해결

### 1. 일반적인 문제

#### 포트 충돌
```bash
# 포트 사용 확인
sudo netstat -tlnp | grep :8080

# 프로세스 종료
sudo kill -9 <PID>
```

#### 메모리 부족
```bash
# 메모리 사용량 확인
free -h

# 스왑 파일 생성
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
```

#### 디스크 공간 부족
```bash
# 디스크 사용량 확인
df -h

# 로그 파일 정리
sudo find /var/log -name "*.log" -type f -mtime +30 -delete
```

### 2. 애플리케이션 문제

#### 로그 확인
```bash
# 애플리케이션 로그 확인
sudo journalctl -u bizenglish -f

# Nginx 로그 확인
sudo tail -f /var/log/nginx/error.log
sudo tail -f /var/log/nginx/access.log
```

#### 데이터베이스 연결 문제
```bash
# MySQL 상태 확인
sudo systemctl status mysql

# 연결 테스트
mysql -u bizenglish -p -h localhost bizenglish
```

### 3. 성능 최적화

#### JVM 튜닝
```bash
# JVM 옵션 설정
java -Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -jar app.jar
```

#### Nginx 최적화
```nginx
# nginx.conf
worker_processes auto;
worker_connections 1024;

# Gzip 압축
gzip on;
gzip_vary on;
gzip_min_length 1024;
gzip_types text/plain text/css text/xml text/javascript application/javascript application/xml+rss application/json;

# 캐시 설정
location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg)$ {
    expires 1y;
    add_header Cache-Control "public, immutable";
}
```

### 4. 모니터링 도구

#### Prometheus + Grafana 설정
```yaml
# docker-compose.monitoring.yml
version: '3.8'

services:
  prometheus:
    image: prom/prometheus
    ports:
      - "9090:9090"
    volumes:
      - ./prometheus.yml:/etc/prometheus/prometheus.yml
    command:
      - '--config.file=/etc/prometheus/prometheus.yml'
      - '--storage.tsdb.path=/prometheus'
      - '--web.console.libraries=/etc/prometheus/console_libraries'
      - '--web.console.templates=/etc/prometheus/consoles'

  grafana:
    image: grafana/grafana
    ports:
      - "3000:3000"
    environment:
      - GF_SECURITY_ADMIN_PASSWORD=admin
    volumes:
      - grafana-storage:/var/lib/grafana

volumes:
  grafana-storage:
```

이 배포 가이드는 AI 기반 비즈니스 영어 학습 앱의 전체 배포 과정을 다룹니다. 각 단계별로 상세한 설명과 스크립트를 제공하여 안정적인 배포를 보장합니다.
