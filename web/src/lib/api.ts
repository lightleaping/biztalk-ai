// API 클라이언트 설정 - api-config.ts에서 동적으로 설정됨
let API_BASE_URL = 'http://localhost:8080';

// API 베이스 URL 초기화 함수 - api-config.ts 사용
export async function initializeApiBaseUrl(): Promise<void> {
  try {
    // api-config.ts의 초기화 함수 사용
    const { initializeApiConfig, getApiConfig } = await import('./api-config');
    await initializeApiConfig();
    const config = getApiConfig();
    API_BASE_URL = config.baseUrl;
    console.log('🌐 API Base URL 설정:', API_BASE_URL);
  } catch (error) {
    console.error('❌ API Base URL 초기화 실패:', error);
    // 실패 시 기본값 사용
    API_BASE_URL = 'http://localhost:8080';
  }
}

// 안드로이드 브리지 감지
const isAndroid = () => {
  return typeof (window as any).AndroidBridge !== 'undefined';
};

// 기본 응답 타입
export interface ApiResponse<T> {
  data?: T;
  error?: string;
  success?: boolean;
}

function userFacingApiError(error: unknown): string {
  if (error instanceof DOMException && error.name === 'AbortError') {
    return '응답이 지연되고 있습니다. 잠시 후 다시 시도해 주세요.';
  }
  const message = error instanceof Error ? error.message.toLowerCase() : '';
  if (message.includes('failed to fetch') || message.includes('network') || message.includes('connection')) {
    return '서버에 연결할 수 없습니다. 인터넷 연결을 확인한 뒤 다시 시도해 주세요.';
  }
  return '요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.';
}

function responseErrorMessage(data: any, status: number): string {
  const serverMessage = String(data?.message || '').trim();
  if (status === 401 || status === 403) return '로그인이 만료되었습니다. 다시 로그인해 주세요.';
  if (status === 429) return '요청이 많습니다. 잠시 후 다시 시도해 주세요.';
  if (status >= 500) return '서버에서 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.';
  if (serverMessage && !/https?:\/\/|bearer|authorization|exception|stack|sql/i.test(serverMessage)) return serverMessage;
  return '요청을 완료하지 못했습니다. 입력 내용을 확인하고 다시 시도해 주세요.';
}

// API 클라이언트 클래스
class ApiClient {
  private accessToken: string | null = null;

  constructor() {
    this.accessToken = localStorage.getItem('accessToken');
  }

  // 기본 요청 메서드
  private async request<T>(endpoint: string, options: RequestInit = {}): Promise<ApiResponse<T>> {
    const url = `${API_BASE_URL}${endpoint}`;
    // OpenAI 시나리오는 형식 재검증 때문에 90초를 넘길 수 있다. 서버가 정상 생성 중인
    // 연결을 클라이언트가 먼저 끊지 않도록 생성 요청에만 충분한 대기 시간을 준다.
    const requestTimeout = endpoint.startsWith('/api/personalized/scenarios/') ? 240000 : 90000;
    const headers: HeadersInit = {
      'Content-Type': 'application/json',
      ...options.headers,
    };

    if (this.accessToken) {
      headers['Authorization'] = `Bearer ${this.accessToken}`;
    }

    try {
      // Capacitor 환경 체크
      const isCapacitor = typeof (window as any).Capacitor !== 'undefined';
      
      if (isCapacitor) {
        // Capacitor 환경: CapacitorHttp 사용
        const { CapacitorHttp } = await import('@capacitor/core');
        
        const response = await CapacitorHttp.request({
          url,
          method: (options.method as any) || 'GET',
          headers: headers as any,
          data: options.body as any,
          connectTimeout: 15000,
          readTimeout: requestTimeout,
        });

        if (response.status < 200 || response.status >= 300) {
          const errorData = typeof response.data === 'string' ? JSON.parse(response.data) : response.data;
          return {
            error: responseErrorMessage(errorData, response.status),
            success: false,
          };
        }

        return {
          data: response.data,
          success: true,
        };
      } else {
        // 웹 환경: fetch 사용
        const timeoutController = new AbortController();
        const timeoutId = window.setTimeout(() => timeoutController.abort(), requestTimeout);
        const response = await fetch(url, {
          ...options,
          headers,
          signal: options.signal || timeoutController.signal,
        });
        window.clearTimeout(timeoutId);

        if (!response.ok) {
          const errorData = await response.json().catch(() => ({}));
          return {
            error: responseErrorMessage(errorData, response.status),
            success: false,
          };
        }

        const data = await response.json();
        return {
          data,
          success: true,
        };
      }
    } catch (error) {
      if (import.meta.env.DEV) console.warn('API 요청 실패:', endpoint, error instanceof Error ? error.name : 'unknown');
      return {
        error: userFacingApiError(error),
        success: false,
      };
    }
  }

  // 인증 관련 API
  async login(email: string, password: string): Promise<ApiResponse<LoginResponse>> {
    // 안드로이드 환경에서는 브리지를 통해 로그인
    if (isAndroid()) {
      return new Promise((resolve) => {
        // 브리지 콜백 설정
        (window as any).bridgeCallback = {
          ...(window as any).bridgeCallback,
          onLoginSuccess: (data: any) => {
            this.accessToken = data.accessToken;
            localStorage.setItem('accessToken', data.accessToken);
            localStorage.setItem('userId', data.userId.toString());
            localStorage.setItem('displayName', data.displayName);
            resolve({ data, success: true });
          },
          onLoginError: (error: string) => {
            resolve({ error, success: false });
          }
        };
        
        // 안드로이드 브리지 호출
        (window as any).AndroidBridge.login(email, password);
      });
    }

    // 웹 환경에서는 직접 API 호출
    const response = await this.request<LoginResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });

    if (response.data?.accessToken) {
      this.accessToken = response.data.accessToken;
      localStorage.setItem('accessToken', response.data.accessToken);
      localStorage.setItem('userId', response.data.userId.toString());
      localStorage.setItem('displayName', response.data.displayName || '사용자');
      if (response.data.avatarUrl) localStorage.setItem('biztalk_profile_photo', response.data.avatarUrl);
    }

    return response;
  }

  async guestLogin(): Promise<ApiResponse<LoginResponse>> {
    const response = await this.request<LoginResponse>('/api/v1/auth/guest', {
      method: 'POST',
    });

    if (response.data?.accessToken) {
      this.accessToken = response.data.accessToken;
      localStorage.setItem('accessToken', response.data.accessToken);
      localStorage.setItem('userId', response.data.userId.toString());
      localStorage.setItem('displayName', response.data.displayName || '게스트');
      if (response.data.avatarUrl) localStorage.setItem('biztalk_profile_photo', response.data.avatarUrl);
    }

    return response;
  }

  async googleLogin(credential: string): Promise<ApiResponse<LoginResponse>> {
    const response = await this.request<LoginResponse>('/api/v1/auth/google', {
      method: 'POST',
      body: JSON.stringify({ credential }),
    });

    if (response.data?.accessToken) {
      this.accessToken = response.data.accessToken;
      localStorage.setItem('accessToken', response.data.accessToken);
      localStorage.setItem('userId', response.data.userId.toString());
      localStorage.setItem('displayName', response.data.displayName || '사용자');
      if (response.data.avatarUrl) localStorage.setItem('biztalk_profile_photo', response.data.avatarUrl);
    }

    return response;
  }

  async signup(email: string, password: string, displayName: string): Promise<ApiResponse<SignupResponse>> {
    // 안드로이드 환경에서는 브리지를 통해 회원가입
    if (isAndroid()) {
      return new Promise((resolve) => {
        // 브리지 콜백 설정
        (window as any).bridgeCallback = {
          ...(window as any).bridgeCallback,
          onSignupSuccess: (message: string) => {
            resolve({ data: { success: true, message }, success: true });
          },
          onSignupError: (error: string) => {
            resolve({ error, success: false });
          }
        };
        
        // 안드로이드 브리지 호출
        (window as any).AndroidBridge.signup(email, password, displayName);
      });
    }

    // 웹 환경에서는 직접 API 호출
    const response = await this.request<SignupResponse>('/api/v1/auth/signup', {
      method: 'POST',
      body: JSON.stringify({ email, password, displayName }),
    });

    if (response.data?.accessToken && response.data.userId) {
      this.accessToken = response.data.accessToken;
      localStorage.setItem('accessToken', response.data.accessToken);
      localStorage.setItem('userId', response.data.userId.toString());
      localStorage.setItem('displayName', response.data.displayName || displayName);
      if (response.data.avatarUrl) localStorage.setItem('biztalk_profile_photo', response.data.avatarUrl);
    }

    return response;
  }

  async requestPasswordReset(email: string): Promise<ApiResponse<{ success: boolean; message?: string }>> {
    return this.request('/api/v1/auth/password-reset/request', { method: 'POST', body: JSON.stringify({ email }) });
  }

  async confirmPasswordReset(token: string, newPassword: string): Promise<ApiResponse<{ success: boolean; message?: string }>> {
    return this.request('/api/v1/auth/password-reset/confirm', { method: 'POST', body: JSON.stringify({ token, newPassword }) });
  }

  async validatePasswordResetToken(token: string): Promise<ApiResponse<{ success: boolean; message?: string }>> {
    return this.request(`/api/v1/auth/password-reset/validate?token=${encodeURIComponent(token)}`);
  }

  async changePassword(currentPassword: string, newPassword: string): Promise<ApiResponse<{ success: boolean; message?: string }>> {
    return this.request('/api/v1/auth/password/change', { method: 'POST', body: JSON.stringify({ currentPassword, newPassword }) });
  }

  async getMyProfile(): Promise<ApiResponse<UserProfile>> {
    return this.request<UserProfile>('/api/v1/profile');
  }

  async updateMyProfile(profile: Partial<Pick<UserProfile, 'displayName' | 'avatarUrl' | 'bio'>>): Promise<ApiResponse<UserProfile>> {
    return this.request<UserProfile>('/api/v1/profile', { method: 'PUT', body: JSON.stringify(profile) });
  }

  async logout(): Promise<void> {
      this.accessToken = null;
      localStorage.removeItem('accessToken');
      localStorage.removeItem('userId');
      localStorage.removeItem('displayName');
    }

  // 시나리오 관련 API
  async getScenarioTypes(): Promise<ApiResponse<ScenarioType[]>> {
    return this.request<ScenarioType[]>('/api/scenario/types');
  }

  async generateScenario(request: GenerateScenarioRequest): Promise<ApiResponse<ScenarioResponse>> {
    return this.request<ScenarioResponse>('/api/scenario/generate', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 개인화된 시나리오 생성 API
  async generateInstantScenario(request: InstantScenarioRequest): Promise<ApiResponse<InstantScenarioResponse>> {
    // Capacitor 앱도 adb reverse/운영 API 주소를 통해 같은 백엔드 경로를 사용한다.
    // android-rebuilt에는 별도 AndroidBridge가 없으므로 존재하지 않는 브리지를 호출하지 않는다.
    return this.request<InstantScenarioResponse>('/api/personalized/scenarios/instant', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async generateFixedScenario(request: FixedScenarioRequest): Promise<ApiResponse<FixedScenarioResponse>> {
    return this.request<FixedScenarioResponse>('/api/personalized/scenarios/fixed', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async generatePersonalizedScenarios(request: PersonalizedScenarioRequest): Promise<ApiResponse<PersonalizedScenarioResponse>> {
    return this.request<PersonalizedScenarioResponse>('/api/personalized/scenarios', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async generateGameStages(request: GameStageRequest): Promise<ApiResponse<GameStageResponse>> {
    return this.request<GameStageResponse>('/api/personalized/scenarios/game-stages', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 개인화된 캐릭터 생성 API
  async generatePersonalizedCharacters(request: CharacterRequest): Promise<ApiResponse<CharacterResponse>> {
    return this.request<CharacterResponse>('/api/personalized/characters', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async savePersonalizedProfile(profile: Record<string, any>): Promise<ApiResponse<{ success: boolean; profile: Record<string, any> }>> {
    return this.request('/api/personalized/profile', { method: 'POST', body: JSON.stringify(profile) });
  }

  async getPersonalizedProfile(userId: number): Promise<ApiResponse<{ success: boolean; profile: Record<string, any> }>> {
    return this.request(`/api/personalized/profile/${userId}`);
  }

  async updateCharacterRelationships(request: RelationshipRequest): Promise<ApiResponse<RelationshipResponse>> {
    return this.request<RelationshipResponse>('/api/personalized/characters/relationships', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async generateCharacterDialogue(request: DialogueRequest): Promise<ApiResponse<DialogueResponse>> {
    return this.request<DialogueResponse>('/api/personalized/characters/dialogue', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 복습 큐 생성 API
  async generateReviewQueue(request: ReviewQueueRequest): Promise<ApiResponse<ReviewQueueResponse>> {
    return this.request<ReviewQueueResponse>('/api/personalized/review-queue', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async getReviewQueue(userId: number): Promise<ApiResponse<any>> {
    return this.request<any>(`/api/review/queue/${userId}`);
  }

  async getReviewQueueDetails(userId: number): Promise<ApiResponse<{ success: boolean; data: ReviewQueueDetail[]; error?: string }>> {
    return this.request(`/api/review/queue/${userId}/details`);
  }

  async startReviewSessionV2(userId: number, sessionType = 'mixed'): Promise<ApiResponse<any>> {
    return this.request('/api/review/session/start', { method: 'POST', body: JSON.stringify({ userId, sessionType }) });
  }

  async submitReviewAnswerV2(sessionId: number, reviewItemId: number, userAnswer: string): Promise<ApiResponse<any>> {
    return this.request('/api/review/session/submit', { method: 'POST', body: JSON.stringify({ sessionId, reviewItemId, userAnswer }) });
  }

  async completeReviewSessionV2(sessionId: number): Promise<ApiResponse<any>> {
    return this.request('/api/review/session/complete', { method: 'POST', body: JSON.stringify({ sessionId }) });
  }

  async reviewChat(request: { original: string; correction: string; practiceType: string; userResponse: string; history: Array<{ role: string; content: string }> }): Promise<ApiResponse<any>> {
    return this.request('/api/ai/review-chat', { method: 'POST', body: JSON.stringify(request) });
  }

  // 사용자 세션 히스토리 API
  async getUserSessions(userId: number): Promise<ApiResponse<SessionHistory[]>> {
    const response = await this.request<{ success: boolean; sessions: ScenarioSession[] }>(`/api/scenario-sessions/user/${userId}`, {
      method: 'GET',
    });
    if (!response.success || !response.data?.sessions) return { success: false, error: response.error || '학습 기록을 불러오지 못했습니다.' };
    return {
      success: true,
      data: response.data.sessions.map((session: any) => ({
        id: session.sessionId,
        sessionId: session.sessionId,
        mode: session.scenarioType,
        scenarioType: session.scenarioType,
        topic: session.title,
        scenarioTitle: session.title,
        scenarioDescription: session.description,
        date: session.createdAt,
        createdAt: session.createdAt,
        duration: session.playTime,
        result: session.isCompleted ? 'Positive' : 'Neutral',
        score: session.currentStage ? session.totalScore / Math.max(1, session.currentStage) : 0,
        finalScore: session.currentStage ? session.totalScore / Math.max(1, session.currentStage) : 0,
        likabilityChange: 0,
        currentStage: session.currentStage,
        totalStages: session.totalStages,
        isCompleted: session.isCompleted,
        isActive: session.isActive,
        status: session.isCompleted ? 'completed' : 'active',
      } as SessionHistory)),
    };
  }

  // 대시보드 개요 API
  async getDashboardOverview(userId: number): Promise<ApiResponse<DashboardOverview>> {
    return this.request<DashboardOverview>(`/api/dashboard/overview/${userId}`, {
      method: 'GET',
    });
  }

  // 사용자 통계 API
  async getUserStats(userId: number): Promise<ApiResponse<UserStats>> {
    return this.request<UserStats>(`/api/user/${userId}/stats`, {
      method: 'GET',
    });
  }

  // 사용자 활동 API
  async getUserActivity(userId: number): Promise<ApiResponse<UserActivity>> {
    return this.request<UserActivity>(`/api/dashboard/activity/${userId}`, {
      method: 'GET',
    });
  }

  // 고급 피드백 API
  async generateAdvancedFeedback(request: AdvancedFeedbackRequest): Promise<ApiResponse<AdvancedFeedbackResponse>> {
    return this.request<AdvancedFeedbackResponse>('/api/personalized/feedback/advanced', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 캐릭터 상호작용 API
  async getActiveCharacters(): Promise<ApiResponse<CharacterRecord[]>> {
    const response = await this.request<CharacterRecord[] | { success: boolean; data?: CharacterRecord[]; error?: string }>('/api/characters/active');
    if (Array.isArray(response.data)) return { data: response.data, success: true };
    if (response.data && Array.isArray(response.data.data)) return { data: response.data.data, success: response.data.success };
    return { success: false, error: response.error || response.data?.error || '캐릭터 응답 형식이 올바르지 않습니다.' };
  }

  async getCharacterRelationships(userId: number): Promise<ApiResponse<CharacterRelationship[]>> {
    const response = await this.request<CharacterRelationship[] | { success: boolean; data?: CharacterRelationship[] }>(`/api/characters/relationships?userId=${userId}`);
    if (Array.isArray(response.data)) return { data: response.data, success: true };
    if (response.data && Array.isArray(response.data.data)) return { data: response.data.data, success: response.data.success };
    return { success: false, error: response.error || '호감도 정보를 불러오지 못했습니다.' };
  }

  async interactWithCharacter(request: CharacterInteractionRequest): Promise<ApiResponse<CharacterInteractionResponse>> {
    return this.request<CharacterInteractionResponse>('/api/personalized/characters/interact', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 시나리오 공유 API
  async shareScenario(request: ShareScenarioRequest): Promise<ApiResponse<ShareScenarioResponse>> {
    return this.request<ShareScenarioResponse>('/api/personalized/scenarios/share', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  async getCommunityPosts(userId: number, page = 0, size = 50, category?: string): Promise<ApiResponse<CommunityPostsResponse>> {
    const params = new URLSearchParams({ userId: String(userId), page: String(page), size: String(size) });
    if (category) params.set('category', category);
    return this.request<CommunityPostsResponse>(`/api/community/posts?${params.toString()}`);
  }

  async createCommunityPost(request: CreateCommunityPostRequest): Promise<ApiResponse<CommunityPost>> {
    return this.request<CommunityPost>('/api/community/posts', { method: 'POST', body: JSON.stringify(request) });
  }

  async shareScenarioToCommunity(userId: number, sessionId: string, note?: string): Promise<ApiResponse<CommunityPost & { alreadyShared?: boolean }>> {
    return this.request('/api/community/scenarios/share', {
      method: 'POST',
      body: JSON.stringify({ userId, sessionId, note }),
    });
  }

  async toggleCommunityLike(postId: number, userId: number): Promise<ApiResponse<{ success: boolean; likes: number; liked: boolean }>> {
    return this.request(`/api/community/posts/${postId}/like`, {
      method: 'POST', body: JSON.stringify({ userId }),
    });
  }

  async reportCommunityPost(postId: number, userId: number, reason = 'other'): Promise<ApiResponse<{ success: boolean; alreadyReported: boolean }>> {
    return this.request(`/api/community/posts/${postId}/report`, {
      method: 'POST',
      body: JSON.stringify({ userId, reason }),
    });
  }

  async getCommunityComments(postId: number): Promise<ApiResponse<CommunityComment[]>> {
    return this.request<CommunityComment[]>(`/api/community/posts/${postId}/comments`);
  }

  async createCommunityComment(postId: number, userId: number, content: string): Promise<ApiResponse<CommunityComment>> {
    return this.request<CommunityComment>(`/api/community/posts/${postId}/comments`, {
      method: 'POST', body: JSON.stringify({ userId, content }),
    });
  }

  // 배지 시스템 API
  async getUserBadges(userId: number): Promise<ApiResponse<{ badges: Badge[] }>> {
    return this.request<{ badges: Badge[] }>(`/api/badges/user/${userId}`, {
      method: 'GET',
    });
  }

  async getBadgeCatalog(userId: number): Promise<ApiResponse<{ badges: Badge[] }>> {
    return this.request<{ badges: Badge[] }>(`/api/badges/user/${userId}/catalog`, {
      method: 'GET',
    });
  }

  async getBadgeStatistics(userId: number): Promise<ApiResponse<{ statistics: BadgeStatistics }>> {
    return this.request<{ statistics: BadgeStatistics }>(`/api/badges/user/${userId}/statistics`, {
      method: 'GET',
    });
  }

  async checkAndAwardBadges(request: BadgeCheckRequest): Promise<ApiResponse<{ success: boolean }>> {
    return this.request<{ success: boolean }>('/api/badges/check', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  // 복습 큐 API
  async getTodayReviewItems(userId: number): Promise<ApiResponse<{ items: ReviewItem[] }>> {
    return this.request<{ items: ReviewItem[] }>(`/api/review/user/${userId}/today`, {
      method: 'GET',
    });
  }

  async getReviewStatistics(userId: number): Promise<ApiResponse<{ statistics: ReviewStatistics }>> {
    return this.request<{ statistics: ReviewStatistics }>(`/api/review/user/${userId}/statistics`, {
      method: 'GET',
    });
  }

  async startReviewSession(userId: number): Promise<ApiResponse<{ success: boolean; sessionId?: number; items?: ReviewItem[] }>> {
    return this.request<{ success: boolean; sessionId?: number; items?: ReviewItem[] }>('/api/review/session/start', {
      method: 'POST',
      body: JSON.stringify({ userId }),
    });
  }

  async submitReviewAnswer(sessionId: number, itemId: number, userAnswer: string, isCorrect: boolean, timeSpent: number): Promise<ApiResponse<{ success: boolean; isCorrect: boolean; newScore: number; nextReviewAt: string; isCompleted: boolean }>> {
    return this.request<{ success: boolean; isCorrect: boolean; newScore: number; nextReviewAt: string; isCompleted: boolean }>(`/api/review/session/${sessionId}/answer`, {
      method: 'POST',
      body: JSON.stringify({ itemId, userAnswer, isCorrect, timeSpent }),
    });
  }

  async getReviewHistory(userId: number, days: number = 30): Promise<ApiResponse<{ history: ReviewSession[] }>> {
    return this.request<{ history: ReviewSession[] }>(`/api/review/user/${userId}/history?days=${days}`, {
      method: 'GET',
    });
  }

  // 고정 시나리오 API
  async getAllFixedScenarios(): Promise<ApiResponse<{ scenarios: FixedScenario[] }>> {
    return this.request<{ scenarios: FixedScenario[] }>('/api/fixed-scenarios', {
      method: 'GET',
    });
  }

  async getFixedScenarioById(scenarioId: string): Promise<ApiResponse<{ scenario: FixedScenario }>> {
    return this.request<{ scenario: FixedScenario }>(`/api/fixed-scenarios/${scenarioId}`, {
      method: 'GET',
    });
  }

  async getFixedScenariosByCategory(category: string): Promise<ApiResponse<{ scenarios: FixedScenario[] }>> {
    return this.request<{ scenarios: FixedScenario[] }>(`/api/fixed-scenarios/category/${category}`, {
      method: 'GET',
    });
  }

  async getUserFixedScenarioProgress(userId: number): Promise<ApiResponse<{ progress: FixedScenarioProgress[] }>> {
    return this.request<{ progress: FixedScenarioProgress[] }>(`/api/fixed-scenarios/user/${userId}/progress`, {
      method: 'GET',
    });
  }

  async startFixedScenario(userId: number, scenarioId: string): Promise<ApiResponse<{ success: boolean; scenario?: FixedScenario; progress?: FixedScenarioProgress }>> {
    return this.request<{ success: boolean; scenario?: FixedScenario; progress?: FixedScenarioProgress }>(`/api/fixed-scenarios/${scenarioId}/start`, {
      method: 'POST',
      body: JSON.stringify({ userId }),
    });
  }

  async updateFixedScenarioProgress(userId: number, scenarioId: string, currentStage: number, score: number): Promise<ApiResponse<{ success: boolean; progress: FixedScenarioProgress }>> {
    return this.request<{ success: boolean; progress: FixedScenarioProgress }>(`/api/fixed-scenarios/${scenarioId}/progress`, {
      method: 'POST',
      body: JSON.stringify({ userId, currentStage, score }),
    });
  }

  // 게임 시나리오 API
  async saveGameProgress(userId: number, scenarioId: string, saveName: string, currentStage: number, gameState: Record<string, any>, characterStates: Record<string, any>, unlockedChoices: string[], hiddenResponses: string[], totalScore: number, playTime: number): Promise<ApiResponse<{ success: boolean; saveId: number }>> {
    return this.request<{ success: boolean; saveId: number }>('/api/game-scenarios/save', {
      method: 'POST',
      body: JSON.stringify({ userId, scenarioId, saveName, currentStage, gameState, characterStates, unlockedChoices, hiddenResponses, totalScore, playTime }),
    });
  }

  async loadGameProgress(userId: number, saveId: number): Promise<ApiResponse<{ success: boolean; save?: GameScenarioSave }>> {
    return this.request<{ success: boolean; save?: GameScenarioSave }>(`/api/game-scenarios/load/${saveId}?userId=${userId}`, {
      method: 'GET',
    });
  }

  async getUserSaves(userId: number): Promise<ApiResponse<{ saves: GameScenarioSave[] }>> {
    return this.request<{ saves: GameScenarioSave[] }>(`/api/game-scenarios/user/${userId}/saves`, {
      method: 'GET',
    });
  }

  async completeGameScenario(userId: number, scenarioId: string, endingType: string, endingTitle: string, endingDescription: string, finalScore: number, characterRelationships: Record<string, any>, achievements: string[], playTime: number): Promise<ApiResponse<{ success: boolean; ending: GameScenarioEnding }>> {
    return this.request<{ success: boolean; ending: GameScenarioEnding }>('/api/game-scenarios/complete', {
      method: 'POST',
      body: JSON.stringify({ userId, scenarioId, endingType, endingTitle, endingDescription, finalScore, characterRelationships, achievements, playTime }),
    });
  }

  async getUserEndings(userId: number): Promise<ApiResponse<{ endings: GameScenarioEnding[] }>> {
    return this.request<{ endings: GameScenarioEnding[] }>(`/api/game-scenarios/user/${userId}/endings`, {
      method: 'GET',
    });
  }

  async getEndingGallery(userId: number): Promise<ApiResponse<EndingGallery>> {
    return this.request<EndingGallery>(`/api/game-scenarios/user/${userId}/gallery`, {
      method: 'GET',
    });
  }

  // 시나리오 세션 API
  async startScenarioSession(userId: number, scenarioType: string, topic: string | null, difficulty: string, userProfile: Record<string, any>): Promise<ApiResponse<{ success: boolean; sessionId: string; scenario: any; session: ScenarioSession }>> {
    return this.request<{ success: boolean; sessionId: string; scenario: any; session: ScenarioSession }>('/api/scenario-sessions/start', {
      method: 'POST',
      body: JSON.stringify({ userId, scenarioType, topic, difficulty, userProfile }),
    });
  }

  async processStageInteraction(sessionId: string, payload: {
    stageId: string;
    stageNumber: number;
    characterMessage: string;
    userResponse: string;
    inputMethod: string;
    interactionTime: number;
  }): Promise<ApiResponse<{ success: boolean; feedback: any; session: any }>> {
    return this.request<{ success: boolean; feedback: any; session: any }>(`/api/scenario-sessions/${sessionId}/interact`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  }

  async completeScenarioSession(sessionId: string): Promise<ApiResponse<{ success: boolean; session: any }>> {
    return this.request<{ success: boolean; session: any }>(`/api/scenario-sessions/${sessionId}/complete`, {
      method: 'POST',
    });
  }

  async getScenarioSession(sessionId: string, userId: number): Promise<ApiResponse<{ success: boolean; scenario: PersonalizedScenario; session: ScenarioSession }>> {
    return this.request(`/api/scenario-sessions/${encodeURIComponent(sessionId)}?userId=${userId}`);
  }

  async getScenarioSessionDetails(sessionId: string): Promise<ApiResponse<{ success: boolean; scenario: PersonalizedScenario; session: any; interactions: any[] }>> {
    return this.request(`/api/scenario-sessions/${encodeURIComponent(sessionId)}/details`);
  }

  async getUserScenarioSessions(userId: number): Promise<ApiResponse<{ sessions: ScenarioSession[] }>> {
    return this.request<{ sessions: ScenarioSession[] }>(`/api/scenario-sessions/user/${userId}`, {
      method: 'GET',
    });
  }

  async getActiveSessions(userId: number): Promise<ApiResponse<{ sessions: ScenarioSession[] }>> {
    return this.request<{ sessions: ScenarioSession[] }>(`/api/scenario-sessions/user/${userId}/active`, {
      method: 'GET',
    });
  }

  async getSessionHistory(userId: number, scenarioType?: string): Promise<ApiResponse<{ history: ScenarioSession[] }>> {
    const url = scenarioType 
      ? `/api/scenario-sessions/user/${userId}/history?scenarioType=${scenarioType}`
      : `/api/scenario-sessions/user/${userId}/history`;
    return this.request<{ history: ScenarioSession[] }>(url, {
      method: 'GET',
    });
  }

  // 음성 관련 API
  async speechToText(request: SpeechToTextRequest): Promise<ApiResponse<SpeechToTextResponse>> {
    return this.request<SpeechToTextResponse>('/api/speechtts/stt', {
      method: 'POST',
      body: JSON.stringify({ audio: request.audioData, language: request.language, encoding: request.format }),
    });
  }

  async textToSpeech(request: TextToSpeechRequest): Promise<ApiResponse<TextToSpeechResponse>> {
    const response = await this.request<{ audio: string; duration: number; format: string }>('/api/speechtts/tts', {
      method: 'POST',
      body: JSON.stringify(request),
    });
    return response.data ? { success: true, data: { audioData: response.data.audio, duration: response.data.duration, format: response.data.format } } : { success: false, error: response.error };
  }

  async getAvailableVoices(language: string, provider: string): Promise<ApiResponse<VoiceInfo[]>> {
    return this.request<VoiceInfo[]>(`/api/speechtts/voices?language=${encodeURIComponent(language)}&provider=${encodeURIComponent(provider)}`, {
      method: 'GET',
    });
  }

  // 인증 상태 확인
  isAuthenticated(): boolean {
    return !!this.accessToken;
  }

  // 현재 사용자 정보 가져오기
  getCurrentUser(): { userId: string; displayName: string } | null {
    const userId = localStorage.getItem('userId');
    const displayName = localStorage.getItem('displayName');
    
    if (userId && displayName) {
      return { userId, displayName };
    }
    
    return null;
  }
}

// 싱글톤 인스턴스 생성
export const apiClient = new ApiClient();

// 타입 정의들
export interface LoginResponse {
  success: boolean;
  message: string;
  accessToken: string;
  refreshToken?: string;
  userId: number;
  displayName?: string;
  avatarUrl?: string;
}

export interface SignupResponse {
  success: boolean;
  message: string;
  userId?: number;
  accessToken?: string;
  refreshToken?: string;
  displayName?: string;
  avatarUrl?: string;
}

export interface UserProfile {
  userId: number;
  email: string;
  displayName: string;
  avatarUrl?: string;
  bio?: string;
}

export interface ScenarioType {
  id: string;
  name: string;
  description: string;
  difficulty: string;
  estimatedDuration: number;
}

export interface GenerateScenarioRequest {
  topic: string;
  difficulty: string;
  scenarioType: string;
  userLevel: string;
}

export interface ScenarioResponse {
  id: string;
  title: string;
  description: string;
  characters: Character[];
  stages: Stage[];
  difficulty: string;
  estimatedDuration: number;
}

export interface Character {
  id: string;
  name: string;
  role: string;
  personality: string;
  avatar: string;
  initialLikability: number;
}

export interface Stage {
  id: string;
  stageNumber: number;
  title: string;
  description: string;
  characterId: string;
  message: string;
  choices: string[];
  isFreeInput: boolean;
  objectives: string[];
}

// 개인화된 시나리오 관련 타입들
export interface InstantScenarioRequest {
  userId: number;
  topic?: string;
  difficulty?: string;
  duration?: number;
}

export interface InstantScenarioResponse {
  success: boolean;
  sessionId: string;
  scenario: PersonalizedScenario;
  scenarioType: string;
  isTemporary: boolean;
  personalizedFor: PersonalizationInfo;
}

export interface FixedScenarioRequest {
  userId: number;
  topic: string;
  difficulty?: string;
  duration?: number;
}

export interface FixedScenarioResponse {
  success: boolean;
  sessionId: string;
  scenario: PersonalizedScenario;
  scenarioType: string;
  isPersistent: boolean;
  topicMaintained: string;
  personalizedFor: PersonalizationInfo;
}

export interface GameStageRequest {
  userId: number;
  completedStages: number;
  currentProgress: number;
  stageCount?: number;
}

export interface GameStageResponse {
  success: boolean;
  sessionId: string;
  scenario: PersonalizedScenario;
}

export interface PersonalizedScenarioRequest {
  userId: number;
  topic?: string;
  difficulty?: string;
  scenarioType?: string;
  count?: number;
}

export interface PersonalizedScenarioResponse {
  success: boolean;
  scenarios: PersonalizedScenario[];
  personalizationFactors: PersonalizationInfo;
}

export interface PersonalizedScenario {
  id: string;
  title: string;
  description: string;
  difficulty: string;
  estimatedDuration: number;
  personalizedFor: PersonalizationInfo;
  characters: PersonalizedCharacter[];
  stages: PersonalizedStage[];
}

export interface PersonalizedCharacter {
  id: string;
  name: string;
  role: string;
  personality: string;
  emoji: string;
  initialLikability: number;
  personalized: boolean;
}

export interface PersonalizedStage {
  id: string;
  stageNumber: number;
  title: string;
  description: string;
  characterId: string;
  message: string;
  choices: string[];
  isFreeInput: boolean;
  objectives: string[];
  personalized: boolean;
}

export interface PersonalizationInfo {
  userId: number;
  level: number;
  weakAreas: string[];
  interests: string[];
}

export interface CharacterRequest {
  userId: number;
  characterCount?: number;
  characterTypes?: string[];
  difficulty?: string;
  context?: string;
}

export interface CharacterResponse {
  success: boolean;
  characters: PersonalizedCharacter[];
  provider: 'openai';
}

export interface RelationshipRequest {
  userId: number;
  characterId: string;
  currentRelationship: number;
  userResponse: string;
  interactionQuality: string;
  scenarioContext: string;
}

export interface RelationshipResponse {
  success: boolean;
  relationships: {
    characterId: string;
    previousLikability: number;
    newLikability: number;
    change: number;
    characterReaction: string;
    suggestions: string[];
    provider: 'openai';
  };
}

export interface DialogueRequest {
  userId: number;
  characterId: string;
  characterPersonality: string;
  userResponse: string;
  context: string;
  relationshipLevel: number;
  difficulty?: string;
}

export interface DialogueResponse {
  success: boolean;
  dialogue: {
    characterId: string;
    response: string;
    choices: string[];
    emotion: string;
    likabilityChange: number;
    learningOpportunity: string[];
    provider: 'openai';
  };
}

export interface ReviewQueueRequest {
  userId: number;
  itemCount?: number;
  focusAreas?: string[];
}

export interface ReviewQueueResponse {
  success: boolean;
  reviewItems: ReviewItem[];
  personalizationFactors: PersonalizationInfo;
}

export interface ReviewItem {
  id: string;
  type: string;
  area: string;
  difficulty: string;
  priority: string;
  content: {
    question: string;
    context: string;
    examples?: string[];
    difficulty: string;
  };
  estimatedTime: number;
  lastReviewed: string;
  personalized: boolean;
}

export interface SessionHistory {
  id: string;
  sessionId?: string;
  mode: 'instant' | 'fixed' | 'game';
  topic: string;
  date: string;
  duration: string;
  result: 'Positive' | 'Neutral' | 'Negative';
  score: number;
  likabilityChange: number;
  character?: {
    name: string;
    avatar: string;
  };
  keyMetrics?: {
    accuracy: number;
    fluency: number;
    expression: number;
  };
  stagesCompleted?: number;
  totalStages?: number;
  ending?: string;
  situation?: string;
  isShared?: boolean;
  scenarioType?: 'instant' | 'fixed' | 'game';
  scenarioTitle?: string;
  scenarioDescription?: string;
  createdAt?: string;
  finalScore?: number;
  duration?: number;
  currentStage?: number;
  isCompleted?: boolean;
  isActive?: boolean;
  status?: string;
}

export interface DashboardOverview {
  greeting: string;
  userName: string;
  userAvatar: string;
  todayGoal: string;
  weeklyProgress: number;
  streak: number;
  level: number;
  points: number;
}

export interface UserStats {
  totalSessions: number;
  completedSessions?: number;
  averageScore: number;
  totalTime: number;
  currentStreak: number;
  longestStreak: number;
  level: number;
  points: number;
  badges: number;
}

export interface UserActivity {
  recentSessions: Array<{
    topic: string;
    date: string;
    result: string;
  }>;
  weeklyActivity: Array<{
    date: string;
    sessions: number;
    score: number;
  }>;
  achievements: Array<{
    title: string;
    description: string;
    earnedAt: string;
  }>;
}

// 음성 관련 타입들
export interface SpeechToTextRequest {
  audioData: string; // base64 encoded audio
  language: string;
  format: string;
}

export interface SpeechToTextResponse {
  text: string;
  confidence: number;
  language: string;
}

export interface TextToSpeechRequest {
  text: string;
  language: string;
  voice: string;
  speed: number;
  pitch: number;
}

export interface TextToSpeechResponse {
  audioData: string; // base64 encoded audio
  duration: number;
  format: string;
}

export interface VoiceInfo {
  name: string;
  language: string;
  gender: string;
  provider: string;
  neural: boolean;
}

// 고급 피드백 관련 타입들
export interface AdvancedFeedbackRequest {
  userId: number;
  userResponse: string;
  context: string;
  scenarioType: string;
  difficulty: string;
  characterLikability?: number;
  inputMethod?: string;
  keyPhrasesUsed?: string[];
}

export interface AdvancedFeedbackResponse {
  success: boolean;
  feedback: AdvancedFeedback;
}

export interface AdvancedFeedback {
  overallScore: number;
  detailedScores: {
    professionalCommunication: ScoreDetail;
    topicFocus: ScoreDetail;
    culturalAwareness: ScoreDetail;
    keyPhraseUsage: ScoreDetail;
    relationshipBuilding: ScoreDetail;
  };
  keyPhrases: string[];
  suggestions: string[];
  alternativeResponses: string[];
  characterReactions: {
    likability: number;
    likabilityChange: number;
    impression: string;
    feedback: string;
    attitudeAdjustment: string;
  };
  correction: {
    hasErrors: boolean;
    errors: CorrectionError[];
    improvements: string[];
  };
  bonusPoints: {
    keyPhraseBonus: number;
    voiceInputBonus: number;
    culturalBonus: number;
    totalBonus: number;
  };
  nextSteps: string[];
  characterDialogue: {
    response: string;
    attitude: string;
    relationshipStatus: string;
    futureImplications: string;
  };
  conversationStatus: {
    shouldEnd: boolean;
    endReason: string;
    endMessage: string;
  };
}

export interface ScoreDetail {
  score: number;
  weight: number;
  feedback: string;
  suggestions: string[];
}

export interface CorrectionError {
  type: string;
  original: string;
  corrected: string;
  explanation: string;
}

// 캐릭터 상호작용 관련 타입들
export interface ReviewQueueDetail {
  queueId: number;
  reviewItemId: number;
  originalText: string;
  correctedText: string;
  explanation: string;
  itemType: string;
  keyPhrases: string;
  difficulty: string;
  score: number;
  priority: number;
  status: string;
  attempts: number;
  nextReviewAt?: string;
  scenarioId: string;
  stageId: string;
}

export interface CommunityPost {
  id: number;
  userId: number;
  authorName: string;
  title: string;
  content: string;
  category: string;
  sessionId?: number | null;
  sourceSessionId?: string | null;
  scenarioTopic?: string | null;
  scenarioType?: string | null;
  scenarioDifficulty?: string | null;
  likes: number;
  comments: number;
  views: number;
  likedByMe: boolean;
  createdAt: string;
  updatedAt?: string;
}

export interface CommunityPostsResponse {
  posts: CommunityPost[];
  totalPosts: number;
  page: number;
  size: number;
  hasMore: boolean;
}

export interface CreateCommunityPostRequest {
  userId: number;
  title: string;
  content: string;
  category?: string;
  sessionId?: number | null;
}

export interface CommunityComment {
  id: number;
  postId: number;
  userId: number;
  authorName: string;
  content: string;
  createdAt: string;
}

export interface CharacterInteractionRequest {
  userId: number;
  characterId?: number;
  characterName: string;
  characterRole: string;
  characterLikability: number;
  userMessage: string;
  context: string;
  inputMethod?: string;
  sessionId?: string;
  characterKey?: string;
}

export interface CharacterRecord {
  id: number;
  name: string;
  role: string;
  personality: string;
  background: string;
  avatarUrl?: string;
  initialLikability: number;
  isActive: boolean;
}

export interface CharacterRelationship {
  characterId: number;
  likability: number;
  conversationCount: number;
  relationshipLevel: string;
}

export interface CharacterInteractionResponse {
  success: boolean;
  interaction: CharacterInteraction;
}

export interface CharacterInteraction {
  characterResponse: string;
  likabilityChange: number;
  newLikability: number;
  changeReason?: string;
  attitude: string;
  correction: {
    hasCorrection: boolean;
    original?: string;
    corrected?: string;
    explanation?: string;
    tone?: string;
  };
  relationshipStatus: string;
  futureImplications: string;
  conversationStatus: {
    shouldEnd: boolean;
    endReason: string;
    endMessage: string;
  };
}

// 시나리오 공유 관련 타입들
export interface ShareScenarioRequest {
  userId: number;
  scenarioTitle: string;
  scenarioDescription: string;
  scenarioType: string;
  difficulty: string;
  estimatedDuration: number;
  characters: any[];
  stages: any[];
  isPublic?: boolean;
  allowComments?: boolean;
  allowReplay?: boolean;
}

export interface ShareScenarioResponse {
  success: boolean;
  sharedScenario: SharedScenario;
  shareUrl: string;
  shareCode: string;
}

export interface SharedScenario {
  id: string;
  title: string;
  description: string;
  scenarioType: string;
  difficulty: string;
  estimatedDuration: number;
  characters: any[];
  stages: any[];
  sharedBy: {
    userId: number;
    businessRole: string;
    industry: string;
  };
  shareSettings: {
    isPublic: boolean;
    allowComments: boolean;
    allowReplay: boolean;
  };
  createdAt: string;
  shareCount: number;
  likeCount: number;
}

// 배지 시스템 관련 타입들
export interface Badge {
  id: number;
  badgeId: number;
  name: string;
  description: string;
  icon: string;
  category: 'ACHIEVEMENT' | 'SKILL' | 'SOCIAL' | 'SPECIAL' | 'MILESTONE';
  rarity: 'COMMON' | 'UNCOMMON' | 'RARE' | 'EPIC' | 'LEGENDARY';
  points: number;
  earnedAt?: string;
  isDisplayed?: boolean;
  criteria?: string;
  earned?: boolean;
}

export interface BadgeStatistics {
  totalBadges: number;
  badgesByCategory: Record<string, number>;
  badgesByRarity: Record<string, number>;
}

export interface BadgeCheckRequest {
  userId: number;
  eventType: string;
  eventData: Record<string, any>;
}

// 복습 큐 관련 타입들
export interface ReviewItem {
  id: number;
  originalText: string;
  correctedText: string;
  explanation: string;
  itemType: 'GRAMMAR_CORRECTION' | 'VOCABULARY_IMPROVEMENT' | 'KEY_PHRASE_USAGE' | 'PRONUNCIATION_FEEDBACK' | 'CULTURAL_ADJUSTMENT' | 'BUSINESS_EXPRESSION';
  keyPhrases: string[];
  difficulty: string;
  score: number;
  scenarioId: string;
  stageId: string;
}

export interface ReviewSession {
  id: number;
  sessionDate: string;
  totalItems: number;
  reviewedItems: number;
  correctAnswers: number;
  averageScore: number;
  duration: number;
  isCompleted: boolean;
}

export interface ReviewStatistics {
  pendingReviews: number;
  dueReviews: number;
  totalItems: number;
  averageScore: number;
  streak: number;
  recentSessions: ReviewSession[];
}

// 고정 시나리오 관련 타입들
export interface FixedScenario {
  id: number;
  scenarioId: string;
  title: string;
  description: string;
  difficulty: string;
  estimatedDuration: number;
  category: string;
  content: any;
  objectives: string[];
  keyPhrases: string[];
}

export interface FixedScenarioProgress {
  id: number;
  userId: number;
  scenarioId: string;
  currentStage: number;
  totalStages: number;
  isCompleted: boolean;
  bestScore: number;
  attemptCount: number;
  lastAttemptAt?: string;
  completedAt?: string;
}

// 게임 시나리오 관련 타입들
export interface GameScenarioSave {
  id: number;
  scenarioId: string;
  saveName: string;
  currentStage: number;
  gameState: Record<string, any>;
  characterStates: Record<string, any>;
  unlockedChoices: string[];
  hiddenResponses: string[];
  totalScore: number;
  playTime: number;
  isCompleted: boolean;
  endingType?: string;
  lastPlayedAt: string;
}

export interface GameScenarioEnding {
  id: number;
  scenarioId: string;
  endingType: string;
  endingTitle: string;
  endingDescription: string;
  finalScore: number;
  characterRelationships: Record<string, any>;
  achievements: string[];
  playTime: number;
  unlockedAt: string;
}

export interface EndingGallery {
  gallery: Record<string, any>;
  totalEndings: number;
  scenariosCompleted: number;
}

// 시나리오 세션 관련 타입들
export interface ScenarioSession {
  id: number;
  sessionId: string;
  scenarioType: string;
  title: string;
  description: string;
  difficulty: string;
  currentStage: number;
  totalStages: number;
  totalScore: number;
  playTime: number;
  isCompleted: boolean;
  isActive: boolean;
  createdAt: string;
  lastPlayedAt: string;
  completedAt?: string;
}

export interface ScenarioInteraction {
  id: number;
  sessionId: string;
  stageId: string;
  stageNumber: number;
  characterMessage: string;
  userResponse: string;
  aiFeedback: any;
  score: number;
  characterStates: any;
  inputMethod: string;
  interactionTime: number;
  createdAt: string;
}
