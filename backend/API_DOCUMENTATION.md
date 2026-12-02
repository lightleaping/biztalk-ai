# API 문서

이 문서는 AI 기반 비즈니스 영어 학습 앱의 모든 API 엔드포인트에 대한 상세한 설명을 제공합니다.

## 📋 목차

1. [인증 API](#인증-api)
2. [대시보드 API](#대시보드-api)
3. [시나리오 API](#시나리오-api)
4. [세션 API](#세션-api)
5. [학습 모드 API](#학습-모드-api)
6. [AI 기능 API](#ai-기능-api)
7. [음성 API](#음성-api)
8. [배지 API](#배지-api)
9. [복습 API](#복습-api)
10. [커뮤니티 API](#커뮤니티-api)
11. [알림 API](#알림-api)

## 🔐 인증 API

### 회원가입
```http
POST /auth/signup
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123",
  "displayName": "사용자"
}
```

**응답:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "displayName": "사용자"
}
```

### 로그인
```http
POST /auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "password123"
}
```

**응답:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "displayName": "사용자"
}
```

### 토큰 갱신
```http
POST /auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**응답:**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": 1,
  "displayName": "사용자"
}
```

### 로그아웃
```http
POST /auth/logout
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**응답:**
```json
{
  "message": "로그아웃되었습니다"
}
```

## 📊 대시보드 API

### 대시보드 개요
```http
GET /api/dashboard/overview/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "user": {
    "id": 1,
    "displayName": "사용자",
    "email": "user@example.com",
    "createdAt": "2024-01-01T00:00:00"
  },
  "stats": {
    "totalSessions": 25,
    "completedSessions": 20,
    "totalBadges": 5,
    "pendingReviews": 3,
    "currentStreak": 7,
    "level": 3,
    "experience": 2500
  },
  "recentActivity": [
    {
      "id": 1,
      "scenarioId": 1,
      "status": "completed",
      "score": 85,
      "finalScore": 87.5,
      "duration": 300,
      "createdAt": "2024-01-01T10:00:00"
    }
  ],
  "recentBadges": [
    {
      "id": 1,
      "badgeName": "Scenario Master",
      "badgeIcon": "🏆",
      "badgeRarity": "rare",
      "earnedAt": "2024-01-01T09:00:00"
    }
  ],
  "todayGoal": {
    "target": 5,
    "completed": 3,
    "remaining": 2
  }
}
```

### 사용자 통계
```http
GET /api/dashboard/stats/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "learning": {
    "totalSessions": 25,
    "completedSessions": 20,
    "averageScore": 85.5,
    "totalTimeSpent": 7500,
    "currentStreak": 7,
    "longestStreak": 15
  },
  "achievements": {
    "totalBadges": 5,
    "rareBadges": 2,
    "epicBadges": 1,
    "legendaryBadges": 0
  },
  "review": {
    "pendingItems": 3,
    "masteredItems": 12,
    "totalItems": 15
  },
  "progress": {
    "level": 3,
    "experience": 2500,
    "nextLevelExp": 3000
  }
}
```

### 사용자 활동
```http
GET /api/dashboard/activity/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "recentSessions": [
    {
      "id": 1,
      "scenarioId": 1,
      "status": "completed",
      "score": 85,
      "finalScore": 87.5,
      "duration": 300,
      "createdAt": "2024-01-01T10:00:00"
    }
  ],
  "recentBadges": [
    {
      "id": 1,
      "badgeName": "Scenario Master",
      "badgeIcon": "🏆",
      "badgeRarity": "rare",
      "earnedAt": "2024-01-01T09:00:00"
    }
  ],
  "weeklyProgress": {
    "sessions": 7,
    "totalTime": 2100,
    "averageScore": 87.0
  },
  "monthlyProgress": {
    "sessions": 25,
    "totalTime": 7500,
    "averageScore": 85.5,
    "badgesEarned": 2
  }
}
```

## 🎭 시나리오 API

### 시나리오 타입 조회
```http
GET /api/scenario/types
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "id": "meeting",
    "name": "Business Meeting",
    "description": "비즈니스 회의 시나리오",
    "icon": "🤝",
    "estimatedDuration": 15
  },
  {
    "id": "presentation",
    "name": "Presentation",
    "description": "프레젠테이션 시나리오",
    "icon": "📊",
    "estimatedDuration": 20
  }
]
```

### 캐릭터 조회
```http
GET /api/scenario/characters
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "id": "alex",
    "name": "Alex",
    "role": "Manager",
    "personality": "Professional and supportive",
    "emoji": "👨‍💼",
    "initialLikability": 70
  },
  {
    "id": "sarah",
    "name": "Sarah",
    "role": "Colleague",
    "personality": "Friendly and helpful",
    "emoji": "👩‍💼",
    "initialLikability": 75
  }
]
```

### 시나리오 생성
```http
POST /api/scenario/generate
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "topic": "Project Discussion",
  "difficulty": "intermediate",
  "scenarioType": "meeting",
  "userLevel": "intermediate"
}
```

**응답:**
```json
{
  "id": "scenario_123",
  "title": "Project Discussion",
  "description": "프로젝트에 대한 논의 시나리오",
  "characters": [
    {
      "id": "alex",
      "name": "Alex",
      "role": "Manager",
      "personality": "Professional and supportive",
      "emoji": "👨‍💼",
      "initialLikability": 70
    }
  ],
  "stages": [
    {
      "id": "stage_1",
      "stageNumber": 1,
      "title": "Introduction",
      "description": "자기소개 및 프로젝트 개요",
      "characterId": "alex",
      "message": "Good morning! Let's discuss the new project.",
      "choices": null,
      "isFreeInput": true,
      "objectives": ["Introduce yourself", "Show professionalism"]
    }
  ],
  "scenarioType": "meeting",
  "difficulty": "intermediate",
  "estimatedDuration": 15
}
```

### 시나리오 조회
```http
GET /api/scenario/{id}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "id": "scenario_123",
  "title": "Project Discussion",
  "description": "프로젝트에 대한 논의 시나리오",
  "characters": [
    {
      "id": "alex",
      "name": "Alex",
      "role": "Manager",
      "personality": "Professional and supportive",
      "emoji": "👨‍💼",
      "initialLikability": 70
    }
  ],
  "stages": [
    {
      "id": "stage_1",
      "stageNumber": 1,
      "title": "Introduction",
      "description": "자기소개 및 프로젝트 개요",
      "characterId": "alex",
      "message": "Good morning! Let's discuss the new project.",
      "choices": null,
      "isFreeInput": true,
      "objectives": ["Introduce yourself", "Show professionalism"]
    }
  ],
  "scenarioType": "meeting",
  "difficulty": "intermediate",
  "estimatedDuration": 15
}
```

### 피드백 요청
```http
POST /api/scenario/feedback
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userResponse": "Good morning! I'm excited to discuss the new project.",
  "context": "Introduction stage",
  "scenarioId": "scenario_123"
}
```

**응답:**
```json
{
  "overallScore": 85,
  "detailedScores": {
    "intent": 90,
    "tone": 85,
    "information": 80,
    "language": 85
  },
  "keyPhrases": [
    "professional communication",
    "clear expression",
    "appropriate tone"
  ],
  "suggestions": [
    "Try to be more specific about your experience",
    "Use more professional vocabulary"
  ],
  "alternativeResponses": [
    "Good morning! I'd be happy to discuss the new project.",
    "Hello! I'm looking forward to our project discussion."
  ],
  "characterReactions": {
    "likability": 75,
    "impression": "positive",
    "feedback": "Good response! You communicated clearly."
  }
}
```

## 🎮 세션 API

### 세션 시작
```http
POST /api/session/start
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "scenarioId": "scenario_123",
  "mode": "instant"
}
```

**응답:**
```json
{
  "sessionId": 456,
  "currentStage": {
    "id": "stage_1",
    "stageNumber": 1,
    "title": "Introduction",
    "description": "자기소개 및 프로젝트 개요",
    "characterId": "alex",
    "message": "Good morning! Let's discuss the new project.",
    "choices": null,
    "isFreeInput": true,
    "objectives": ["Introduce yourself", "Show professionalism"]
  },
  "message": "세션이 시작되었습니다"
}
```

### 턴 제출
```http
POST /api/session/{sessionId}/turn
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userResponse": "Good morning! I'm excited to discuss the new project.",
  "turnType": "text"
}
```

**응답:**
```json
{
  "nextStage": {
    "id": "stage_2",
    "stageNumber": 2,
    "title": "Project Overview",
    "description": "프로젝트 개요 설명",
    "characterId": "alex",
    "message": "Great! Let me explain the project details.",
    "choices": null,
    "isFreeInput": true,
    "objectives": ["Understand project scope", "Ask relevant questions"]
  },
  "feedback": {
    "overallScore": 85,
    "detailedScores": {
      "intent": 90,
      "tone": 85,
      "information": 80,
      "language": 85
    },
    "keyPhrases": [
      "professional communication",
      "clear expression"
    ],
    "suggestions": [
      "Try to be more specific about your experience"
    ],
    "alternativeResponses": [
      "Good morning! I'd be happy to discuss the new project."
    ],
    "characterReactions": {
      "likability": 75,
      "impression": "positive",
      "feedback": "Good response! You communicated clearly."
    }
  },
  "isComplete": false,
  "score": 85
}
```

### 세션 완료
```http
POST /api/session/{sessionId}/complete
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "finalScore": 87.5,
  "badges": [
    {
      "id": 1,
      "name": "Scenario Master",
      "description": "Complete your first scenario",
      "icon": "🏆",
      "rarity": "rare",
      "category": "scenario",
      "requirements": "Complete 1 scenario",
      "createdAt": "2024-01-01T00:00:00"
    }
  ],
  "summary": "훌륭한 성과입니다! 프로젝트 논의를 잘 마무리했습니다."
}
```

## 📚 학습 모드 API

### 일일 학습 조회
```http
GET /api/lesson/daily/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "id": "daily_123",
  "title": "Daily Business English Practice",
  "description": "Today's focus: Professional Communication",
  "type": "daily",
  "difficulty": "intermediate",
  "estimatedDuration": 15,
  "objectives": [
    "Improve professional vocabulary",
    "Practice business conversation",
    "Enhance listening skills"
  ],
  "content": {
    "vocabulary": [
      {
        "word": "collaborate",
        "meaning": "to work together",
        "example": "We need to collaborate on this project"
      }
    ],
    "conversation": {
      "topic": "Project Discussion",
      "scenario": "Discussing project timeline with team members",
      "keyPhrases": [
        "What's the timeline for this project?",
        "Can we meet the deadline?",
        "Let's collaborate on this"
      ]
    },
    "quiz": [
      {
        "question": "What does 'collaborate' mean?",
        "options": ["to work alone", "to work together", "to work fast", "to work hard"],
        "correct": 1
      }
    ]
  },
  "completed": false,
  "progress": 0,
  "createdAt": "2024-01-01T00:00:00"
}
```

### 학습 완료
```http
POST /api/lesson/complete/{userId}
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "lessonId": "daily_123",
  "score": 85,
  "timeSpent": 12,
  "answers": [
    {
      "questionId": "q1",
      "selectedAnswer": 1,
      "isCorrect": true
    }
  ],
  "feedback": "Good job! Keep practicing."
}
```

**응답:**
```json
{
  "success": true,
  "message": "Lesson completed successfully",
  "score": 85,
  "timeSpent": 12,
  "badgesEarned": [],
  "experienceGained": 100,
  "nextLesson": {
    "available": true,
    "unlockTime": "2024-01-02T00:00:00"
  }
}
```

### 퀴즈 생성
```http
GET /api/quiz/generate/{userId}?difficulty=intermediate&category=general&questionCount=10
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "id": "quiz_123",
  "title": "Business English Quiz",
  "description": "Test your business English knowledge",
  "difficulty": "intermediate",
  "category": "general",
  "questionCount": 10,
  "timeLimit": 300,
  "questions": [
    {
      "id": "q1",
      "question": "What is the most appropriate way to start a business email?",
      "type": "multiple_choice",
      "options": [
        "Hey there!",
        "Dear Sir/Madam,",
        "Hi!",
        "What's up?"
      ],
      "correctAnswer": 1,
      "explanation": "In business emails, it's important to use formal greetings like 'Dear Sir/Madam' or 'Dear [Name]'.",
      "difficulty": "intermediate",
      "category": "general"
    }
  ],
  "createdAt": "2024-01-01T00:00:00"
}
```

### 퀴즈 제출
```http
POST /api/quiz/submit/{userId}
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "quizId": "quiz_123",
  "answers": [
    {
      "questionId": "q1",
      "selectedAnswer": 1,
      "isCorrect": true
    }
  ],
  "timeSpent": 180
}
```

**응답:**
```json
{
  "success": true,
  "quizId": "quiz_123",
  "score": 8,
  "totalQuestions": 10,
  "correctAnswers": 8,
  "percentage": 80.0,
  "timeSpent": 180,
  "feedback": "Good job! You have a strong grasp of business English.",
  "badgesEarned": [],
  "experienceGained": 80
}
```

### 대화 시나리오 조회
```http
GET /api/dialogue/scenarios/{userId}?difficulty=intermediate
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "scenarios": [
    {
      "id": "dialogue_1",
      "title": "Job Interview Practice",
      "description": "Practice common interview questions and answers",
      "difficulty": "intermediate",
      "estimatedDuration": 20,
      "category": "interview",
      "characters": [
        {
          "id": "interviewer",
          "name": "Sarah",
          "role": "HR Manager"
        },
        {
          "id": "candidate",
          "name": "You",
          "role": "Job Candidate"
        }
      ],
      "scenes": [
        {
          "id": "scene_1",
          "title": "Introduction",
          "description": "Introduce yourself to the interviewer",
          "characterId": "interviewer",
          "message": "Good morning! Please tell me about yourself.",
          "expectedResponse": "Good morning! I'm [name], and I have [experience] years of experience in [field].",
          "tips": [
            "Be confident and clear",
            "Highlight relevant experience",
            "Keep it concise but informative"
          ]
        }
      ]
    }
  ]
}
```

## 🤖 AI 기능 API

### AI 피드백 요청
```http
POST /api/ai/feedback
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userResponse": "Good morning! I'm excited to discuss the new project.",
  "context": "Introduction stage",
  "scenarioType": "general",
  "difficulty": "intermediate"
}
```

**응답:**
```json
{
  "overallScore": 85,
  "detailedScores": {
    "grammar": 90,
    "vocabulary": 85,
    "pronunciation": 80,
    "fluency": 85,
    "appropriateness": 90
  },
  "keyPhrases": [
    "professional communication",
    "clear expression",
    "appropriate tone"
  ],
  "suggestions": [
    "Try to be more specific in your response",
    "Use more professional vocabulary",
    "Consider the context of the situation"
  ],
  "alternativeResponses": [
    "I would suggest that we...",
    "From my perspective...",
    "Let me clarify that point..."
  ],
  "characterReactions": {
    "likability": 75,
    "impression": "positive",
    "feedback": "Good response! You communicated clearly."
  },
  "timestamp": "2024-01-01T10:00:00"
}
```

### AI 시나리오 생성
```http
POST /api/ai/generate-scenario
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "topic": "Project Discussion",
  "difficulty": "intermediate",
  "scenarioType": "meeting",
  "userLevel": "intermediate"
}
```

**응답:**
```json
{
  "id": "ai_scenario_123",
  "title": "AI Generated: Project Discussion",
  "description": "An AI-generated scenario focusing on Project Discussion",
  "scenarioType": "meeting",
  "difficulty": "intermediate",
  "estimatedDuration": 10,
  "characters": [
    {
      "id": "character_1",
      "name": "Alex",
      "role": "Manager",
      "personality": "Professional and supportive",
      "emoji": "👨‍💼",
      "initialLikability": 70
    }
  ],
  "stages": [
    {
      "id": "stage_1",
      "stageNumber": 1,
      "title": "Introduction",
      "description": "Introduce yourself and the topic",
      "characterId": "character_1",
      "message": "Good morning! I'd like to discuss Project Discussion with you today.",
      "choices": null,
      "isFreeInput": true,
      "objectives": ["Introduce yourself", "Show professionalism"]
    }
  ],
  "createdAt": "2024-01-01T10:00:00"
}
```

### 음성 분석
```http
POST /api/ai/analyze-speech
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "text": "Good morning! I'm excited to discuss the new project.",
  "audioQuality": "good",
  "language": "en-US"
}
```

**응답:**
```json
{
  "pronunciation": {
    "score": 85,
    "accuracy": 0.85,
    "clarity": 0.80,
    "fluency": 0.90
  },
  "grammar": {
    "score": 90,
    "errors": [],
    "suggestions": []
  },
  "vocabulary": {
    "score": 88,
    "level": "intermediate",
    "suggestions": ["Consider using more advanced vocabulary"]
  },
  "overall": {
    "score": 87,
    "level": "intermediate",
    "feedback": "Good pronunciation and grammar. Keep practicing!"
  },
  "timestamp": "2024-01-01T10:00:00"
}
```

### 개선 제안
```http
POST /api/ai/suggest-improvements
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userResponse": "Good morning! I'm excited to discuss the new project.",
  "context": "Introduction stage",
  "focusAreas": ["vocabulary", "grammar"]
}
```

**응답:**
```json
{
  "suggestions": [
    "Use more specific examples",
    "Improve your vocabulary",
    "Structure your response better",
    "Consider the audience"
  ],
  "focusAreas": ["vocabulary", "grammar"],
  "priority": "medium",
  "estimatedImprovement": "15%",
  "nextSteps": [
    "Practice with similar scenarios",
    "Review vocabulary lists",
    "Record yourself speaking"
  ],
  "timestamp": "2024-01-01T10:00:00"
}
```

### AI 상태 확인
```http
GET /api/ai/health
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "status": "healthy",
  "mockMode": true,
  "apiKeyConfigured": true,
  "timestamp": "2024-01-01T10:00:00"
}
```

## 🎤 음성 API

### Speech-to-Text
```http
POST /api/speechtts/stt
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "audio": "base64_encoded_audio_data",
  "language": "en-US",
  "sampleRate": 16000,
  "encoding": "LINEAR16",
  "provider": "azure"
}
```

**응답:**
```json
{
  "text": "Good morning! I'm excited to discuss the new project.",
  "confidence": 0.95,
  "language": "en-US"
}
```

### Text-to-Speech
```http
POST /api/speechtts/tts
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "text": "Good morning! I'm excited to discuss the new project.",
  "language": "en-US",
  "voice": "en-US-AriaNeural",
  "speed": 1.0,
  "pitch": 0.0,
  "provider": "azure"
}
```

**응답:**
```json
{
  "audio": "base64_encoded_audio_data",
  "format": "wav",
  "duration": 3.5
}
```

### 사용 가능한 음성 조회
```http
GET /api/speechtts/voices?language=en-US&provider=azure
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "name": "en-US-AriaNeural",
    "language": "en-US",
    "gender": "female",
    "sampleRate": 24000
  },
  {
    "name": "en-US-GuyNeural",
    "language": "en-US",
    "gender": "male",
    "sampleRate": 24000
  }
]
```

## 🏆 배지 API

### 사용자 배지 조회
```http
GET /api/badge/user/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "id": 1,
    "badge": {
      "id": 1,
      "name": "Scenario Master",
      "description": "Complete your first scenario",
      "icon": "🏆",
      "rarity": "rare",
      "category": "scenario",
      "requirements": "Complete 1 scenario",
      "createdAt": "2024-01-01T00:00:00"
    },
    "earnedAt": "2024-01-01T10:00:00"
  }
]
```

### 획득 가능한 배지 조회
```http
GET /api/badge/available/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "id": 2,
    "name": "Quiz Champion",
    "description": "Score 90% or higher on a quiz",
    "icon": "🎯",
    "rarity": "epic",
    "category": "quiz",
    "requirements": "Score 90% or higher on a quiz",
    "createdAt": "2024-01-01T00:00:00"
  }
]
```

### 배지 수여
```http
POST /api/badge/award
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "badgeId": 2
}
```

**응답:**
```json
{
  "success": true,
  "message": "Badge awarded successfully",
  "badge": {
    "id": 2,
    "name": "Quiz Champion",
    "description": "Score 90% or higher on a quiz",
    "icon": "🎯",
    "rarity": "epic",
    "category": "quiz",
    "requirements": "Score 90% or higher on a quiz",
    "createdAt": "2024-01-01T00:00:00"
  }
}
```

### 배지 자격 확인
```http
POST /api/badge/check-eligibility
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1
}
```

**응답:**
```json
{
  "eligible": true,
  "badge": {
    "id": 2,
    "name": "Quiz Champion",
    "description": "Score 90% or higher on a quiz",
    "icon": "🎯",
    "rarity": "epic",
    "category": "quiz",
    "requirements": "Score 90% or higher on a quiz",
    "createdAt": "2024-01-01T00:00:00"
  },
  "requirements": "Score 90% or higher on a quiz"
}
```

## 📖 복습 API

### 복습 항목 추가
```http
POST /review/add
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "originalText": "Good morning! Let's discuss the new project.",
  "userResponse": "Good morning! I'm excited to discuss the new project.",
  "correctAnswer": "Good morning! I'd be happy to discuss the new project.",
  "feedback": "Good response! You communicated clearly.",
  "scenarioContext": "Introduction stage",
  "reviewType": "WRONG_ANSWER",
  "keyPhrases": ["professional communication", "clear expression"],
  "difficulty": "MEDIUM",
  "priority": 1,
  "aiFeedbackData": {
    "score": 85,
    "suggestions": ["Try to be more specific"],
    "keyPhrases": ["professional communication"]
  }
}
```

**응답:**
```json
{
  "success": true,
  "message": "Review item added successfully",
  "reviewItem": {
    "id": 1,
    "originalText": "Good morning! Let's discuss the new project.",
    "userResponse": "Good morning! I'm excited to discuss the new project.",
    "correctAnswer": "Good morning! I'd be happy to discuss the new project.",
    "feedback": "Good response! You communicated clearly.",
    "scenarioContext": "Introduction stage",
    "reviewType": "WRONG_ANSWER",
    "keyPhrases": ["professional communication", "clear expression"],
    "difficulty": "MEDIUM",
    "priority": 1,
    "reviewCount": 0,
    "isMastered": false,
    "lastReviewedAt": null,
    "createdAt": "2024-01-01T10:00:00"
  }
}
```

### 오늘의 복습 조회
```http
POST /review/today
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "maxItems": 5,
  "includeTypes": ["WRONG_ANSWER", "DIFFICULT"],
  "difficulty": "MEDIUM",
  "priority": 1
}
```

**응답:**
```json
{
  "success": true,
  "message": "Today's review items retrieved successfully",
  "reviewItems": [
    {
      "id": 1,
      "originalText": "Good morning! Let's discuss the new project.",
      "userResponse": "Good morning! I'm excited to discuss the new project.",
      "correctAnswer": "Good morning! I'd be happy to discuss the new project.",
      "feedback": "Good response! You communicated clearly.",
      "scenarioContext": "Introduction stage",
      "reviewType": "WRONG_ANSWER",
      "keyPhrases": ["professional communication", "clear expression"],
      "difficulty": "MEDIUM",
      "priority": 1,
      "reviewCount": 0,
      "isMastered": false,
      "lastReviewedAt": null,
      "createdAt": "2024-01-01T10:00:00"
    }
  ],
  "totalCount": 1,
  "dailyGoal": 5,
  "completedToday": 0,
  "streak": 3,
  "nextReviewTime": 1640995200000
}
```

### 복습 완료
```http
PUT /review/complete
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "reviewItemId": 1,
  "userId": 1,
  "performance": "good",
  "timeSpent": 30
}
```

**응답:**
```json
{
  "success": true,
  "message": "Review completed successfully",
  "nextReviewDate": "2024-01-02T10:00:00",
  "isMastered": false
}
```

### 복습 진행률 조회
```http
GET /review/progress/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "totalItems": 15,
  "masteredItems": 12,
  "pendingItems": 3,
  "streak": 3,
  "lastReviewDate": "2024-01-01T10:00:00",
  "nextReviewDate": "2024-01-02T10:00:00"
}
```

## 👥 커뮤니티 API

### 게시물 조회
```http
GET /api/community/posts?page=0&size=20&category=general
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "posts": [
    {
      "id": 1,
      "userId": 1,
      "title": "My First Scenario Experience",
      "content": "I just completed my first scenario and it was amazing!",
      "category": "general",
      "sessionId": 123,
      "likes": 5,
      "views": 25,
      "createdAt": "2024-01-01T10:00:00",
      "updatedAt": "2024-01-01T10:00:00"
    }
  ],
  "totalPosts": 50,
  "page": 0,
  "size": 20,
  "hasMore": true
}
```

### 게시물 생성
```http
POST /api/community/posts
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "title": "My Learning Journey",
  "content": "I've been using this app for a month and my English has improved significantly!",
  "category": "general",
  "sessionId": 123
}
```

**응답:**
```json
{
  "id": 2,
  "userId": 1,
  "title": "My Learning Journey",
  "content": "I've been using this app for a month and my English has improved significantly!",
  "category": "general",
  "sessionId": 123,
  "likes": 0,
  "views": 1,
  "createdAt": "2024-01-01T10:00:00",
  "updatedAt": "2024-01-01T10:00:00"
}
```

### 게시물 좋아요
```http
POST /api/community/posts/{postId}/like
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1
}
```

**응답:**
```json
{
  "success": true,
  "liked": true,
  "totalLikes": 6
}
```

### 댓글 작성
```http
POST /api/community/posts/{postId}/comment
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "userId": 1,
  "content": "Great post! I had a similar experience."
}
```

**응답:**
```json
{
  "id": 1,
  "postId": 1,
  "userId": 1,
  "content": "Great post! I had a similar experience.",
  "createdAt": "2024-01-01T10:00:00"
}
```

### 카테고리 조회
```http
GET /api/community/categories
Authorization: Bearer {accessToken}
```

**응답:**
```json
["general", "scenario", "quiz", "dialogue", "review", "tips"]
```

### 트렌딩 게시물 조회
```http
GET /api/community/trending
Authorization: Bearer {accessToken}
```

**응답:**
```json
[
  {
    "id": 1,
    "userId": 1,
    "title": "My First Scenario Experience",
    "content": "I just completed my first scenario and it was amazing!",
    "category": "general",
    "sessionId": 123,
    "likes": 5,
    "views": 25,
    "createdAt": "2024-01-01T10:00:00",
    "updatedAt": "2024-01-01T10:00:00"
  }
]
```

## 🔔 알림 API

### 알림 설정 조회
```http
GET /api/notification/settings/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "userId": 1,
  "dailyReminder": {
    "enabled": true,
    "time": "09:00",
    "timezone": "Asia/Seoul"
  },
  "lessonReminder": {
    "enabled": true,
    "beforeLesson": 30
  },
  "achievementNotification": {
    "enabled": true,
    "badgeEarned": true,
    "levelUp": true,
    "streakMilestone": true
  },
  "reviewReminder": {
    "enabled": true,
    "time": "20:00",
    "frequency": "daily"
  },
  "communityNotification": {
    "enabled": true,
    "newPost": false,
    "newComment": true,
    "newLike": true
  },
  "emailNotification": {
    "enabled": true,
    "weeklyReport": true,
    "monthlyReport": true
  }
}
```

### 알림 설정 업데이트
```http
PUT /api/notification/settings/{userId}
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "dailyReminder": {
    "enabled": true,
    "time": "09:00",
    "timezone": "Asia/Seoul"
  },
  "lessonReminder": {
    "enabled": true,
    "beforeLesson": 30
  },
  "achievementNotification": {
    "enabled": true,
    "badgeEarned": true,
    "levelUp": true,
    "streakMilestone": true
  },
  "reviewReminder": {
    "enabled": true,
    "time": "20:00",
    "frequency": "daily"
  },
  "communityNotification": {
    "enabled": true,
    "newPost": false,
    "newComment": true,
    "newLike": true
  },
  "emailNotification": {
    "enabled": true,
    "weeklyReport": true,
    "monthlyReport": true
  }
}
```

**응답:**
```json
{
  "success": true,
  "message": "Notification settings updated successfully",
  "settings": {
    "dailyReminder": {
      "enabled": true,
      "time": "09:00",
      "timezone": "Asia/Seoul"
    }
  },
  "updatedAt": "2024-01-01T10:00:00"
}
```

### 알림 히스토리 조회
```http
GET /api/notification/history/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "notifications": [
    {
      "id": "notif_1",
      "type": "achievement",
      "title": "Badge Earned!",
      "message": "Congratulations! You earned the 'Scenario Master' badge.",
      "read": true,
      "createdAt": "2024-01-01T08:00:00"
    },
    {
      "id": "notif_2",
      "type": "reminder",
      "title": "Daily Lesson Reminder",
      "message": "Don't forget to complete your daily lesson!",
      "read": false,
      "createdAt": "2024-01-01T09:00:00"
    }
  ]
}
```

### 알림 읽음 처리
```http
PUT /api/notification/read/{userId}
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "notificationId": "notif_2"
}
```

**응답:**
```json
{
  "success": true,
  "message": "Notification marked as read",
  "notificationId": "notif_2",
  "updatedAt": "2024-01-01T10:00:00"
}
```

### 알림 전송
```http
POST /api/notification/send/{userId}
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "type": "achievement",
  "title": "Badge Earned!",
  "message": "Congratulations! You earned the 'Scenario Master' badge.",
  "data": {
    "badgeId": 1,
    "badgeName": "Scenario Master"
  }
}
```

**응답:**
```json
{
  "success": true,
  "message": "Notification sent successfully",
  "notification": {
    "id": "notif_3",
    "type": "achievement",
    "title": "Badge Earned!",
    "message": "Congratulations! You earned the 'Scenario Master' badge.",
    "data": {
      "badgeId": 1,
      "badgeName": "Scenario Master"
    },
    "sentAt": "2024-01-01T10:00:00",
    "status": "sent"
  }
}
```

### 읽지 않은 알림 수 조회
```http
GET /api/notification/unread-count/{userId}
Authorization: Bearer {accessToken}
```

**응답:**
```json
{
  "userId": 1,
  "unreadCount": 2,
  "lastChecked": "2024-01-01T09:30:00"
}
```

## 🔧 에러 처리

### HTTP 상태 코드
- `200` - 성공
- `201` - 생성 성공
- `400` - 잘못된 요청
- `401` - 인증 실패
- `403` - 권한 없음
- `404` - 리소스 없음
- `500` - 서버 오류

### 에러 응답 형식
```json
{
  "error": "Error message",
  "code": "ERROR_CODE",
  "details": "Additional error details",
  "timestamp": "2024-01-01T10:00:00"
}
```

## 📝 인증 헤더

모든 API 요청에는 다음 헤더가 필요합니다:

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

## 🌐 WebSocket 연결

### 연결 URL
```
ws://localhost:8080/ws?userId={userId}
```

### 이벤트 타입
- `notification` - 새 알림
- `badgeEarned` - 배지 획득
- `sessionUpdate` - 세션 업데이트
- `reviewReminder` - 복습 알림

### 이벤트 데이터 예시
```json
{
  "type": "notification",
  "data": {
    "id": "notif_1",
    "title": "Badge Earned!",
    "message": "Congratulations! You earned the 'Scenario Master' badge.",
    "timestamp": "2024-01-01T10:00:00"
  }
}
```

## 📊 Rate Limiting

API 요청에는 다음과 같은 제한이 있습니다:

- **일반 API**: 분당 100회
- **AI API**: 분당 10회
- **음성 API**: 분당 20회

제한에 도달하면 `429 Too Many Requests` 응답을 받습니다.

## 🔄 버전 관리

API 버전은 URL 경로에 포함됩니다:

- 현재 버전: `v1` (기본)
- 예시: `/api/v1/scenario/types`

## 📱 모바일 최적화

모바일 앱을 위한 추가 헤더:

```http
User-Agent: BizEnglish-Mobile/1.0.0
X-Platform: android
X-App-Version: 1.0.0
```

이 문서는 모든 API 엔드포인트에 대한 상세한 설명을 제공하며, 프론트엔드 개발 시 참고할 수 있습니다. 각 API의 요청/응답 형식, 에러 처리, 인증 방법 등을 포함하고 있습니다.
