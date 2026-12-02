# 프론트엔드 연동 가이드

이 문서는 React 프론트엔드와 백엔드 API 연동을 위한 상세 가이드입니다.

## 🎯 연동 가능한 모든 기능

### 1. 인증 시스템
- 회원가입/로그인
- JWT 토큰 관리
- 자동 토큰 갱신
- 로그아웃

### 2. 대시보드
- 사용자 개요
- 학습 통계
- 최근 활동
- 오늘의 목표

### 3. 학습 모드

#### Scenario 모드
- 시나리오 타입 조회
- 캐릭터 정보 조회
- AI 시나리오 생성
- 세션 시작/진행/완료
- 실시간 피드백

#### Daily Lesson 모드
- 일일 학습 콘텐츠 조회
- 학습 완료 처리
- 학습 히스토리
- 진행률 추적

#### Quiz 모드
- 퀴즈 생성
- 카테고리별 퀴즈
- 답안 제출
- 결과 및 피드백
- 리더보드

#### Dialogue 모드
- 대화 시나리오 조회
- 대화 세션 시작
- 응답 제출
- 피드백 및 점수
- 대화 히스토리

### 4. AI 기능
- AI 피드백 요청
- 시나리오 생성
- 음성 분석
- 개선 제안

### 5. 음성 기능
- Speech-to-Text
- Text-to-Speech
- 사용 가능한 음성 조회
- 음성 품질 분석

### 6. 게임화 요소
- 배지 시스템
- 사용자 배지 조회
- 배지 수여
- 배지 자격 확인

### 7. 복습 시스템
- 복습 항목 추가
- 오늘의 복습 조회
- 복습 완료 처리
- 복습 진행률 추적

### 8. 커뮤니티
- 게시물 조회/생성
- 댓글 시스템
- 좋아요 기능
- 카테고리별 필터링
- 트렌딩 게시물

### 9. 알림 시스템
- 알림 설정 관리
- 알림 히스토리
- 읽음 처리
- 알림 전송
- 읽지 않은 알림 수

## 🔧 React 프론트엔드 구현 가이드

### 1. 프로젝트 설정

```bash
# React 프로젝트 생성
npx create-react-app biz-english-frontend
cd biz-english-frontend

# 필요한 패키지 설치
npm install axios react-router-dom @reduxjs/toolkit react-redux
npm install @mui/material @emotion/react @emotion/styled
npm install @mui/icons-material
npm install socket.io-client
npm install react-query
```

### 2. API 클라이언트 설정

```javascript
// src/api/client.js
import axios from 'axios';

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL || 'http://localhost:8080';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
});

// 요청 인터셉터 - 토큰 추가
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// 응답 인터셉터 - 토큰 갱신
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      // 토큰 갱신 로직
      const refreshToken = localStorage.getItem('refreshToken');
      if (refreshToken) {
        try {
          const response = await apiClient.post('/auth/refresh', {
            refreshToken
          });
          const { accessToken } = response.data;
          localStorage.setItem('accessToken', accessToken);
          // 원래 요청 재시도
          return apiClient.request(error.config);
        } catch (refreshError) {
          // 로그아웃 처리
          localStorage.removeItem('accessToken');
          localStorage.removeItem('refreshToken');
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

export default apiClient;
```

### 3. Redux Store 설정

```javascript
// src/store/index.js
import { configureStore } from '@reduxjs/toolkit';
import authSlice from './slices/authSlice';
import dashboardSlice from './slices/dashboardSlice';
import scenarioSlice from './slices/scenarioSlice';
import sessionSlice from './slices/sessionSlice';
import lessonSlice from './slices/lessonSlice';
import quizSlice from './slices/quizSlice';
import dialogueSlice from './slices/dialogueSlice';
import badgeSlice from './slices/badgeSlice';
import reviewSlice from './slices/reviewSlice';
import communitySlice from './slices/communitySlice';
import speechSlice from './slices/speechSlice';
import aiSlice from './slices/aiSlice';
import notificationSlice from './slices/notificationSlice';

export const store = configureStore({
  reducer: {
    auth: authSlice,
    dashboard: dashboardSlice,
    scenario: scenarioSlice,
    session: sessionSlice,
    lesson: lessonSlice,
    quiz: quizSlice,
    dialogue: dialogueSlice,
    badge: badgeSlice,
    review: reviewSlice,
    community: communitySlice,
    speech: speechSlice,
    ai: aiSlice,
    notification: notificationSlice,
  },
});

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
```

### 4. 인증 슬라이스 예시

```javascript
// src/store/slices/authSlice.js
import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import apiClient from '../../api/client';

// 비동기 액션들
export const signup = createAsyncThunk(
  'auth/signup',
  async ({ email, password, displayName }) => {
    const response = await apiClient.post('/auth/signup', {
      email,
      password,
      displayName
    });
    return response.data;
  }
);

export const login = createAsyncThunk(
  'auth/login',
  async ({ email, password }) => {
    const response = await apiClient.post('/auth/login', {
      email,
      password
    });
    return response.data;
  }
);

export const logout = createAsyncThunk(
  'auth/logout',
  async () => {
    const refreshToken = localStorage.getItem('refreshToken');
    await apiClient.post('/auth/logout', { refreshToken });
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
  }
);

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    user: null,
    accessToken: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
    isAuthenticated: !!localStorage.getItem('accessToken'),
    loading: false,
    error: null,
  },
  reducers: {
    clearError: (state) => {
      state.error = null;
    },
  },
  extraReducers: (builder) => {
    builder
      .addCase(signup.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(signup.fulfilled, (state, action) => {
        state.loading = false;
        state.user = action.payload;
        state.accessToken = action.payload.accessToken;
        state.refreshToken = action.payload.refreshToken;
        state.isAuthenticated = true;
        localStorage.setItem('accessToken', action.payload.accessToken);
        localStorage.setItem('refreshToken', action.payload.refreshToken);
      })
      .addCase(signup.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message;
      })
      .addCase(login.pending, (state) => {
        state.loading = true;
        state.error = null;
      })
      .addCase(login.fulfilled, (state, action) => {
        state.loading = false;
        state.user = action.payload;
        state.accessToken = action.payload.accessToken;
        state.refreshToken = action.payload.refreshToken;
        state.isAuthenticated = true;
        localStorage.setItem('accessToken', action.payload.accessToken);
        localStorage.setItem('refreshToken', action.payload.refreshToken);
      })
      .addCase(login.rejected, (state, action) => {
        state.loading = false;
        state.error = action.error.message;
      })
      .addCase(logout.fulfilled, (state) => {
        state.user = null;
        state.accessToken = null;
        state.refreshToken = null;
        state.isAuthenticated = false;
      });
  },
});

export const { clearError } = authSlice.actions;
export default authSlice.reducer;
```

### 5. 컴포넌트 예시 - 로그인

```javascript
// src/components/auth/LoginForm.js
import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { login, clearError } from '../../store/slices/authSlice';
import {
  TextField,
  Button,
  Card,
  CardContent,
  Typography,
  Alert,
  CircularProgress,
} from '@mui/material';

const LoginForm = () => {
  const dispatch = useDispatch();
  const { loading, error } = useSelector((state) => state.auth);
  
  const [formData, setFormData] = useState({
    email: '',
    password: '',
  });

  const handleChange = (e) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    dispatch(login(formData));
  };

  return (
    <Card sx={{ maxWidth: 400, mx: 'auto', mt: 4 }}>
      <CardContent>
        <Typography variant="h5" component="h1" gutterBottom>
          로그인
        </Typography>
        
        {error && (
          <Alert severity="error" sx={{ mb: 2 }}>
            {error}
          </Alert>
        )}
        
        <form onSubmit={handleSubmit}>
          <TextField
            fullWidth
            label="이메일"
            name="email"
            type="email"
            value={formData.email}
            onChange={handleChange}
            margin="normal"
            required
          />
          
          <TextField
            fullWidth
            label="비밀번호"
            name="password"
            type="password"
            value={formData.password}
            onChange={handleChange}
            margin="normal"
            required
          />
          
          <Button
            type="submit"
            fullWidth
            variant="contained"
            disabled={loading}
            sx={{ mt: 3, mb: 2 }}
          >
            {loading ? <CircularProgress size={24} /> : '로그인'}
          </Button>
        </form>
      </CardContent>
    </Card>
  );
};

export default LoginForm;
```

### 6. 라우팅 설정

```javascript
// src/App.js
import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Provider } from 'react-redux';
import { store } from './store';
import { useSelector } from 'react-redux';

// 컴포넌트 임포트
import LoginForm from './components/auth/LoginForm';
import SignupForm from './components/auth/SignupForm';
import Dashboard from './components/dashboard/Dashboard';
import ScenarioScreen from './components/scenario/ScenarioScreen';
import SessionScreen from './components/session/SessionScreen';
import LessonScreen from './components/lesson/LessonScreen';
import QuizScreen from './components/quiz/QuizScreen';
import DialogueScreen from './components/dialogue/DialogueScreen';
import BadgeScreen from './components/badge/BadgeScreen';
import ReviewScreen from './components/review/ReviewScreen';
import CommunityScreen from './components/community/CommunityScreen';
import SpeechScreen from './components/speech/SpeechScreen';
import AiScreen from './components/ai/AiScreen';
import NotificationScreen from './components/notification/NotificationScreen';
import SettingsScreen from './components/settings/SettingsScreen';

// 보호된 라우트 컴포넌트
const ProtectedRoute = ({ children }) => {
  const isAuthenticated = useSelector((state) => state.auth.isAuthenticated);
  return isAuthenticated ? children : <Navigate to="/login" />;
};

function App() {
  return (
    <Provider store={store}>
      <Router>
        <Routes>
          {/* 인증 라우트 */}
          <Route path="/login" element={<LoginForm />} />
          <Route path="/signup" element={<SignupForm />} />
          
          {/* 보호된 라우트 */}
          <Route path="/" element={
            <ProtectedRoute>
              <Dashboard />
            </ProtectedRoute>
          } />
          
          <Route path="/scenario" element={
            <ProtectedRoute>
              <ScenarioScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/session/:scenarioId" element={
            <ProtectedRoute>
              <SessionScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/lesson" element={
            <ProtectedRoute>
              <LessonScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/quiz" element={
            <ProtectedRoute>
              <QuizScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/dialogue" element={
            <ProtectedRoute>
              <DialogueScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/badge" element={
            <ProtectedRoute>
              <BadgeScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/review" element={
            <ProtectedRoute>
              <ReviewScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/community" element={
            <ProtectedRoute>
              <CommunityScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/speech" element={
            <ProtectedRoute>
              <SpeechScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/ai" element={
            <ProtectedRoute>
              <AiScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/notification" element={
            <ProtectedRoute>
              <NotificationScreen />
            </ProtectedRoute>
          } />
          
          <Route path="/settings" element={
            <ProtectedRoute>
              <SettingsScreen />
            </ProtectedRoute>
          } />
        </Routes>
      </Router>
    </Provider>
  );
}

export default App;
```

### 7. WebSocket 연결 설정

```javascript
// src/hooks/useWebSocket.js
import { useEffect, useRef } from 'react';
import { useDispatch } from 'react-redux';
import { io } from 'socket.io-client';

const useWebSocket = (userId) => {
  const socketRef = useRef(null);
  const dispatch = useDispatch();

  useEffect(() => {
    if (userId) {
      socketRef.current = io(process.env.REACT_APP_WS_URL || 'ws://localhost:8080', {
        auth: {
          userId: userId
        }
      });

      // 이벤트 리스너 등록
      socketRef.current.on('notification', (notification) => {
        // 알림 상태 업데이트
        dispatch(addNotification(notification));
      });

      socketRef.current.on('badgeEarned', (badge) => {
        // 배지 획득 알림
        dispatch(addBadge(badge));
      });

      socketRef.current.on('sessionUpdate', (session) => {
        // 세션 업데이트
        dispatch(updateSession(session));
      });

      return () => {
        socketRef.current?.disconnect();
      };
    }
  }, [userId, dispatch]);

  return socketRef.current;
};

export default useWebSocket;
```

### 8. 환경 변수 설정

```bash
# .env
REACT_APP_API_BASE_URL=http://localhost:8080
REACT_APP_WS_URL=ws://localhost:8080
REACT_APP_OPENAI_API_KEY=your-openai-api-key
REACT_APP_AZURE_SPEECH_KEY=your-azure-speech-key
REACT_APP_AZURE_SPEECH_REGION=your-azure-region
```

## 🔄 실시간 기능 구현

### 1. WebSocket 서버 설정 (백엔드)

```kotlin
// WebSocketConfig.kt
@Configuration
@EnableWebSocket
class WebSocketConfig : WebSocketConfigurer {
    
    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(NotificationWebSocketHandler(), "/ws")
            .setAllowedOrigins("*")
    }
}

@Component
class NotificationWebSocketHandler : TextWebSocketHandler() {
    
    private val sessions = ConcurrentHashMap<String, WebSocketSession>()
    
    override fun afterConnectionEstablished(session: WebSocketSession) {
        val userId = session.uri.queryParams["userId"]?.firstOrNull()
        if (userId != null) {
            sessions[userId] = session
        }
    }
    
    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        sessions.values.remove(session)
    }
    
    fun sendNotification(userId: String, notification: Any) {
        sessions[userId]?.sendMessage(TextMessage(Json.encodeToString(notification)))
    }
}
```

### 2. 프론트엔드 실시간 업데이트

```javascript
// src/components/dashboard/Dashboard.js
import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { loadDashboardData } from '../../store/slices/dashboardSlice';
import useWebSocket from '../../hooks/useWebSocket';

const Dashboard = () => {
  const dispatch = useDispatch();
  const { user } = useSelector((state) => state.auth);
  const { overview, loading } = useSelector((state) => state.dashboard);
  
  // WebSocket 연결
  const socket = useWebSocket(user?.id);

  useEffect(() => {
    if (user?.id) {
      dispatch(loadDashboardData(user.id));
    }
  }, [dispatch, user?.id]);

  if (loading) {
    return <div>Loading...</div>;
  }

  return (
    <div>
      <h1>대시보드</h1>
      {overview && (
        <div>
          <h2>환영합니다, {overview.user.displayName}님!</h2>
          <div>
            <p>레벨: {overview.stats.level}</p>
            <p>완료된 세션: {overview.stats.completedSessions}</p>
            <p>배지 수: {overview.stats.totalBadges}</p>
            <p>연속 학습일: {overview.stats.currentStreak}</p>
          </div>
        </div>
      )}
    </div>
  );
};

export default Dashboard;
```

## 📱 모바일 반응형 디자인

### 1. Material-UI 테마 설정

```javascript
// src/theme/theme.js
import { createTheme } from '@mui/material/styles';

const theme = createTheme({
  palette: {
    primary: {
      main: '#1976d2',
    },
    secondary: {
      main: '#dc004e',
    },
  },
  breakpoints: {
    values: {
      xs: 0,
      sm: 600,
      md: 900,
      lg: 1200,
      xl: 1536,
    },
  },
});

export default theme;
```

### 2. 반응형 컴포넌트 예시

```javascript
// src/components/scenario/ScenarioScreen.js
import React from 'react';
import { useTheme } from '@mui/material/styles';
import { useMediaQuery, Grid, Card, CardContent } from '@mui/material';

const ScenarioScreen = () => {
  const theme = useTheme();
  const isMobile = useMediaQuery(theme.breakpoints.down('md'));

  return (
    <Grid container spacing={2}>
      <Grid item xs={12} md={8}>
        <Card>
          <CardContent>
            <h2>시나리오</h2>
            {/* 시나리오 내용 */}
          </CardContent>
        </Card>
      </Grid>
      
      {!isMobile && (
        <Grid item xs={12} md={4}>
          <Card>
            <CardContent>
              <h3>사이드바</h3>
              {/* 사이드바 내용 */}
            </CardContent>
          </Card>
        </Grid>
      )}
    </Grid>
  );
};

export default ScenarioScreen;
```

## 🧪 테스트 설정

### 1. Jest 설정

```javascript
// jest.config.js
module.exports = {
  testEnvironment: 'jsdom',
  setupFilesAfterEnv: ['<rootDir>/src/setupTests.js'],
  moduleNameMapping: {
    '^@/(.*)$': '<rootDir>/src/$1',
  },
  collectCoverageFrom: [
    'src/**/*.{js,jsx}',
    '!src/index.js',
    '!src/reportWebVitals.js',
  ],
};
```

### 2. 테스트 예시

```javascript
// src/components/auth/__tests__/LoginForm.test.js
import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { Provider } from 'react-redux';
import { configureStore } from '@reduxjs/toolkit';
import LoginForm from '../LoginForm';
import authSlice from '../../../store/slices/authSlice';

const createMockStore = (initialState = {}) => {
  return configureStore({
    reducer: {
      auth: authSlice,
    },
    preloadedState: {
      auth: {
        user: null,
        accessToken: null,
        refreshToken: null,
        isAuthenticated: false,
        loading: false,
        error: null,
        ...initialState.auth,
      },
    },
  });
};

describe('LoginForm', () => {
  it('renders login form', () => {
    const store = createMockStore();
    render(
      <Provider store={store}>
        <LoginForm />
      </Provider>
    );

    expect(screen.getByLabelText(/이메일/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/비밀번호/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /로그인/i })).toBeInTheDocument();
  });

  it('submits form with valid data', async () => {
    const store = createMockStore();
    render(
      <Provider store={store}>
        <LoginForm />
      </Provider>
    );

    fireEvent.change(screen.getByLabelText(/이메일/i), {
      target: { value: 'test@example.com' },
    });
    fireEvent.change(screen.getByLabelText(/비밀번호/i), {
      target: { value: 'password123' },
    });

    fireEvent.click(screen.getByRole('button', { name: /로그인/i }));

    await waitFor(() => {
      expect(store.getState().auth.loading).toBe(true);
    });
  });
});
```

## 🚀 배포 설정

### 1. 빌드 스크립트

```json
// package.json
{
  "scripts": {
    "start": "react-scripts start",
    "build": "react-scripts build",
    "test": "react-scripts test",
    "eject": "react-scripts eject",
    "build:prod": "NODE_ENV=production npm run build",
    "preview": "serve -s build"
  }
}
```

### 2. Docker 설정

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

### 3. Nginx 설정

```nginx
# nginx.conf
server {
    listen 80;
    server_name localhost;
    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api {
        proxy_pass http://backend:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

## 📊 성능 최적화

### 1. 코드 스플리팅

```javascript
// src/App.js
import React, { Suspense, lazy } from 'react';

const Dashboard = lazy(() => import('./components/dashboard/Dashboard'));
const ScenarioScreen = lazy(() => import('./components/scenario/ScenarioScreen'));

function App() {
  return (
    <Suspense fallback={<div>Loading...</div>}>
      <Router>
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/scenario" element={<ScenarioScreen />} />
        </Routes>
      </Router>
    </Suspense>
  );
}
```

### 2. 이미지 최적화

```javascript
// src/components/common/OptimizedImage.js
import React from 'react';
import { LazyLoadImage } from 'react-lazy-load-image-component';

const OptimizedImage = ({ src, alt, ...props }) => {
  return (
    <LazyLoadImage
      src={src}
      alt={alt}
      effect="blur"
      placeholderSrc="/placeholder.jpg"
      {...props}
    />
  );
};

export default OptimizedImage;
```

## 🔒 보안 고려사항

### 1. XSS 방지

```javascript
// src/utils/sanitize.js
import DOMPurify from 'dompurify';

export const sanitizeHtml = (html) => {
  return DOMPurify.sanitize(html);
};

export const sanitizeInput = (input) => {
  return input.replace(/<script\b[^<]*(?:(?!<\/script>)<[^<]*)*<\/script>/gi, '');
};
```

### 2. CSRF 보호

```javascript
// src/api/client.js
import axios from 'axios';

const apiClient = axios.create({
  baseURL: process.env.REACT_APP_API_BASE_URL,
});

// CSRF 토큰 설정
apiClient.interceptors.request.use((config) => {
  const csrfToken = document.querySelector('meta[name="csrf-token"]')?.content;
  if (csrfToken) {
    config.headers['X-CSRF-Token'] = csrfToken;
  }
  return config;
});
```

이 가이드를 따라하면 React 프론트엔드에서 백엔드의 모든 기능을 완전히 활용할 수 있습니다. 각 기능별로 상세한 구현 예시와 모범 사례를 포함하고 있어, 개발 과정에서 참고할 수 있습니다.
