import React, { useState } from 'react';
import { MobileFrame } from './components/MobileFrame';
import { LandscapeMobileFrame } from './components/LandscapeMobileFrame';
import { LogoIntroScreen } from './screens/LogoIntroScreen';
import { OnboardingScreen } from './screens/OnboardingScreen';
import { LoginScreen } from './screens/LoginScreen';
import { ProfileSetupScreen } from './screens/ProfileSetupScreen';
import { DashboardScreen } from './screens/DashboardScreen';
import { ScenarioSelectionScreen } from './screens/ScenarioSelectionScreen';
import { ConversationScreen } from './screens/ConversationScreen';
import type { LearningReviewItem } from './screens/ConversationScreen';
import { StageSaveScreen } from './screens/StageSaveScreen';
import { ReviewQueueScreen } from './screens/ReviewQueueScreen';
import { BadgesScreen } from './screens/BadgesScreen';
import { ProfileScreen } from './screens/ProfileScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { CharactersScreen } from './screens/CharactersScreen';
import { EndingsScreen } from './screens/EndingsScreen';
import { SessionHistoryScreen } from './screens/SessionHistoryScreen';
import { ForgotPasswordScreen } from './screens/ForgotPasswordScreen';
import { SignUpScreen } from './screens/SignUpScreen';
import { ChatWithCharactersScreen } from './screens/ChatWithCharactersScreen';
import { CharacterChatScreen } from './screens/CharacterChatScreen';
import { AIPracticeScreen } from './screens/AIPracticeScreen';
import { EndingRevealScreen } from './screens/EndingRevealScreen';
import { CharacterLikabilityScreen } from './screens/CharacterLikabilityScreen';
import { BadgeRewardScreen } from './screens/BadgeRewardScreen';
import { ConversationScriptScreen } from './screens/ConversationScriptScreen';
import { CommunityBoardScreen } from './screens/CommunityBoardScreen';
import { ChangePasswordScreen } from './screens/ChangePasswordScreen';
import { apiClient, type Badge, type PersonalizedScenario } from './lib/api';
import { getCharacterLikability } from './lib/likability-store';
import { assessCompletion } from './lib/scoring';
import { setScenarioOrientation } from './lib/screen-orientation';
import { Navigation } from './components/Navigation';
import { HelpScreen, type HelpSection } from './screens/HelpScreen';

type Screen = 
  | 'logo-intro'
  | 'onboarding'
  | 'login'
  | 'signup'
  | 'forgot-password'
  | 'change-password'
  | 'profile-setup'
  | 'dashboard'
  | 'scenarios'
  | 'conversation'
  | 'ending-reveal'
  | 'character-likability'
  | 'badge-reward'
  | 'stage-save'
  | 'review'
  | 'badges'
  | 'profile'
  | 'settings'
  | 'characters'
  | 'endings'
  | 'history'
  | 'conversation-script'
  | 'community-board'
  | 'chat-with-characters'
  | 'character-chat'
  | 'ai-practice'
  | 'help';

export default function App() {
  const resetToken = new URLSearchParams(window.location.search).get('resetToken') || '';
  const initialScreen: Screen = resetToken
    ? 'forgot-password'
    : localStorage.getItem('accessToken')
      ? 'dashboard'
      : localStorage.getItem('biztalk_onboarding_complete') === 'true'
        ? 'login'
        : 'logo-intro';
  const [currentScreen, setCurrentScreen] = useState<Screen>(initialScreen);
  const [gameMode, setGameMode] = useState<'instant' | 'fixed' | 'game'>('instant');
  const [currentStage, setCurrentStage] = useState(1);
  const [totalStages] = useState(5);
  const [likability, setLikability] = useState(65);
  const [scenarioScore, setScenarioScore] = useState(0);
  const [foundHiddenChoice, setFoundHiddenChoice] = useState(false);
  const [learningReview, setLearningReview] = useState<LearningReviewItem[]>([]);
  const [earnedBadges, setEarnedBadges] = useState<Badge[]>([]);
  const [selectedCharacterId, setSelectedCharacterId] = useState<string>('khan');
  const [practiceItem, setPracticeItem] = useState<any>(null);
  const [practiceType, setPracticeType] = useState<'grammar' | 'vocabulary' | 'pronunciation'>('grammar');
  const [selectedSessionId, setSelectedSessionId] = useState<string>('');
  const [previousScreen, setPreviousScreen] = useState<Screen>('dashboard');
  const [helpSection, setHelpSection] = useState<HelpSection>('start');
  const [reflectionContext, setReflectionContext] = useState<{ sessionId?: string; title?: string; score?: number } | null>(null);

  const openHelp = (section: HelpSection, from: Screen = currentScreen) => {
    setPreviousScreen(from);
    setHelpSection(section);
    setCurrentScreen('help');
  };
  const openReflection = (session: any, from: Screen) => {
    setReflectionContext({ sessionId: String(session?.sessionId || session?.id || ''), title: session?.scenarioTitle || session?.title || activeScenario?.title || '최근 연습', score: Number(session?.finalScore ?? session?.averageScore ?? session?.score ?? scenarioScore) });
    setSelectedCharacterId('self');
    setPreviousScreen(from);
    setCurrentScreen('character-chat');
  };
  
  // API 시나리오 상태
  const [activeScenario, setActiveScenario] = useState<PersonalizedScenario | null>(null);
  const [activeSessionId, setActiveSessionId] = useState<string | null>(null);
  const [completedSession, setCompletedSession] = useState<{ id?: number; sessionId?: string; title?: string; totalScore?: number; averageScore?: number; playTime?: number; interactions?: number; characterStates?: Record<string, any> } | null>(null);
  const [sharedPracticeTopic, setSharedPracticeTopic] = useState('');
  const [scenarioEntryMode, setScenarioEntryMode] = useState<'instant' | 'fixed' | 'game'>('instant');
  const [badgeCatalogOpen, setBadgeCatalogOpen] = useState(false);
  const [guestNotice, setGuestNotice] = useState(false);
  const isGuest = (localStorage.getItem('displayName') || '').trim().toLowerCase() === 'guest' || (localStorage.getItem('displayName') || '').trim() === '게스트';
  const completionAssessment = assessCompletion(completedSession?.averageScore ?? scenarioScore, likability, foundHiddenChoice);

  const showGuestRestriction = () => {
    setGuestNotice(true);
    window.setTimeout(() => setGuestNotice(false), 3200);
  };
  const navigateTo = (screen: Screen) => {
    if (isGuest && ['review', 'badges', 'community-board', 'chat-with-characters', 'characters', 'history', 'endings'].includes(screen)) {
      showGuestRestriction();
      return;
    }
    setCurrentScreen(screen);
  };

  React.useEffect(() => {
    const landscape = ['conversation', 'stage-save', 'ending-reveal', 'character-likability', 'badge-reward'].includes(currentScreen);
    void setScenarioOrientation(landscape);
  }, [currentScreen]);

  // Android 시스템 뒤로가기와 화면 상단 뒤로가기가 같은 흐름을 따르도록 한다.
  React.useEffect(() => {
    let removeListener: (() => Promise<void>) | undefined;
    void import('@capacitor/app').then(async ({ App }) => {
      const handle = await App.addListener('backButton', () => {
        if (currentScreen === 'badges' && badgeCatalogOpen) {
          setBadgeCatalogOpen(false);
          return;
        }
        if (currentScreen === 'conversation') {
          if (window.confirm('진행 중인 연습을 저장하고 나갈까요?')) setCurrentScreen('scenarios');
          return;
        }
        const backMap: Partial<Record<Screen, Screen>> = {
          onboarding: 'logo-intro', signup: 'login', 'forgot-password': 'login',
          'change-password': 'settings', 'profile-setup': 'dashboard', scenarios: 'dashboard',
          'ending-reveal': 'badges', 'character-likability': 'dashboard', 'badge-reward': 'badges',
          'stage-save': 'dashboard', review: 'dashboard', badges: 'dashboard', profile: 'dashboard',
          settings: 'profile', characters: 'profile', endings: 'badges', history: 'profile',
          'conversation-script': 'history', 'community-board': 'dashboard',
          'chat-with-characters': 'profile', 'character-chat': selectedCharacterId === 'self' ? previousScreen : 'chat-with-characters', 'ai-practice': 'review', help: previousScreen,
        };
        const target = backMap[currentScreen];
        if (target) setCurrentScreen(target);
        else if ((currentScreen === 'dashboard' || currentScreen === 'login') && window.confirm('BizTalk AI를 종료할까요?')) App.exitApp();
      });
      removeListener = () => handle.remove();
    }).catch(() => undefined);
    return () => { void removeListener?.(); };
  }, [currentScreen, previousScreen, selectedCharacterId, badgeCatalogOpen]);

  // API 베이스 URL 초기화
  React.useEffect(() => {
    const initApi = async () => {
      try {
        const { initializeApiBaseUrl } = await import('./lib/api');
        await initializeApiBaseUrl();
        console.log('🌐 API 초기화 완료');
      } catch (error) {
        console.error('❌ API 초기화 실패:', error);
      }
    };
    initApi();
  }, []);

  // 안드로이드 브리지 콜백 처리
  React.useEffect(() => {
    if (typeof window !== 'undefined') {
      (window as any).app = {
        handleLoginSuccess: (data: any) => {
          // 인증 응답에는 토큰이 포함될 수 있으므로 어떤 환경에서도 내용을 로그로 남기지 않는다.
          void data;
          setCurrentScreen('dashboard');
        },
        handleLoginError: (error: string) => {
          console.error('Login failed:', error);
        },
        handleSignupSuccess: (message: string) => {
          void message;
          setCurrentScreen('profile-setup');
        },
        handleSignupError: (error: string) => {
          console.error('Signup failed:', error);
        },
        handleLogoutSuccess: () => {
          setCurrentScreen('login');
        },
        handleScenarioGenerated: (data: any) => {
          // 생성 결과에는 사용자 입력과 대화 내용이 포함될 수 있다.
          void data;
        },
        handleScenarioError: (error: string) => {
          console.error('Scenario generation failed:', error);
        }
      };
    }
  }, []);

  const renderScreen = () => {
    switch (currentScreen) {
      case 'logo-intro':
        return <LogoIntroScreen onComplete={() => setCurrentScreen('onboarding')} />;
      
      case 'onboarding':
        return <OnboardingScreen onComplete={() => { localStorage.setItem('biztalk_onboarding_complete', 'true'); setCurrentScreen('login'); }} />;
      
      case 'login':
        return (
          <LoginScreen
            onLogin={() => setCurrentScreen('dashboard')}
            onSignUp={() => setCurrentScreen('signup')}
            onForgotPassword={() => setCurrentScreen('forgot-password')}
          />
        );
      
      case 'forgot-password':
        return (
          <ForgotPasswordScreen
            onBack={() => setCurrentScreen('login')}
            initialToken={resetToken}
            onResetComplete={() => { window.history.replaceState({}, '', window.location.pathname); setCurrentScreen('login'); }}
          />
        );

      case 'change-password':
        return <ChangePasswordScreen onBack={() => setCurrentScreen('settings')} />;
      
      case 'signup':
        return (
          <SignUpScreen
            onBack={() => setCurrentScreen('login')}
            onSignUpComplete={() => setCurrentScreen('profile-setup')}
          />
        );
      
      case 'profile-setup':
        return <ProfileSetupScreen onComplete={() => setCurrentScreen('dashboard')} />;
      
      case 'dashboard':
        return (
          <DashboardScreen
            guestMode={isGuest}
            onNavigate={(screen) => {
              if (screen === 'community-board') {
                setPreviousScreen('dashboard');
              }
              navigateTo(screen as Screen);
            }}
            onStartScenario={(mode = 'instant') => {
              if (isGuest && mode !== 'instant') { showGuestRestriction(); return; }
              setScenarioEntryMode(mode); setCurrentScreen('scenarios');
            }}
            onResumeScenario={(session) => {
              const userId = Number(localStorage.getItem('userId') || '0');
              void apiClient.getScenarioSession(session.sessionId, userId).then((response) => {
                if (!response.success || !response.data?.scenario) throw new Error(response.error || '저장된 이야기를 불러오지 못했습니다.');
                setGameMode(response.data.session.scenarioType as 'instant' | 'fixed' | 'game');
                setCurrentStage(Math.max(1, Number(response.data.session.currentStage || 0) + 1));
                setActiveScenario(response.data.scenario);
                setActiveSessionId(response.data.session.sessionId);
                setCurrentScreen('conversation');
              }).catch((error) => console.error('이야기 재개 실패:', error));
            }}
          />
        );
      
      case 'scenarios':
        return (
          <ScenarioSelectionScreen
            onBack={() => setCurrentScreen('dashboard')}
            onHelp={() => openHelp('practice', 'scenarios')}
            initialTopic={sharedPracticeTopic}
            initialMode={sharedPracticeTopic ? 'instant' : scenarioEntryMode}
            guestMode={isGuest}
            onGuestRestricted={showGuestRestriction}
            onStartConversation={(mode, scenario, sessionId) => {
              setSharedPracticeTopic('');
              setGameMode(mode);
              if (mode === 'game') {
                setCurrentStage(1);
              }
              setActiveScenario(scenario || null);
              setActiveSessionId(sessionId || null);
              setCurrentScreen('conversation');
            }}
          />
        );
      
      case 'conversation':
        return (
          <ConversationScreen
            onBack={() => setCurrentScreen('scenarios')}
            onComplete={(result) => {
              setLikability(result.likability);
              setScenarioScore(result.score);
              setCompletedSession(result.session || null);
              setFoundHiddenChoice(result.foundHiddenChoice);
              setLearningReview(result.learningReview || []);
              const userId = Number(localStorage.getItem('userId') || '0');
              if (userId) {
                void apiClient.getUserBadges(userId)
                  .then((response) => setEarnedBadges(response.data?.badges || []))
                  .catch((error) => console.error('배지 반영 실패:', error));
                if (gameMode === 'game' && activeScenario) {
                  const assessment = assessCompletion(result.score, result.likability, result.foundHiddenChoice);
                  void apiClient.completeGameScenario(
                    userId,
                    activeScenario.id,
                    assessment.endingType,
                    assessment.title,
                    `${activeScenario.title} 완료 · 평균 점수 ${Math.round(result.score)}`,
                    Math.round(result.score),
                    { primary: { likability: result.likability } },
                    result.foundHiddenChoice ? ['hidden_choice'] : [],
                    result.session?.playTime || 0,
                  ).catch((error) => console.error('게임 엔딩 저장 실패:', error));
                }
              }
              if (gameMode === 'game') {
                setCurrentStage(totalStages);
                setCurrentScreen('ending-reveal');
              } else {
                setCurrentScreen('ending-reveal');
              }
            }}
            mode={gameMode}
            currentStage={currentStage}
            totalStages={totalStages}
            scenario={activeScenario}
            sessionId={activeSessionId}
          />
        );
      
      case 'stage-save':
        return (
          <StageSaveScreen
            onContinueToCharacters={() => setCurrentScreen('character-likability')}
            onRetry={() => setCurrentScreen('conversation')}
            currentStage={currentStage}
            totalStages={totalStages}
            likability={likability}
            hasHiddenChoice={Boolean(activeScenario?.stages?.some((stage: any) => stage.choices?.some((choice: any) => typeof choice === 'object' && choice.isHidden)))}
            foundHiddenChoice={foundHiddenChoice}
            isSuccess={completionAssessment.passed}
          />
        );
      
      case 'ending-reveal':
        return (
          <EndingRevealScreen
            onContinue={() => setCurrentScreen('character-likability')}
            isSuccess={completionAssessment.passed}
            endingTitle={completionAssessment.title}
            endingDescription={
              completedSession
                ? `세션이 저장되었습니다. 평균 점수 ${Math.round(completedSession.averageScore ?? scenarioScore)}점 · 상호작용 ${completedSession.interactions ?? 0}회`
                : completionAssessment.description
            }
            starRating={completionAssessment.starRating}
            score={completionAssessment.score}
            interactionCount={completedSession?.interactions}
            playTime={completedSession?.playTime}
            onShare={completedSession?.sessionId ? async () => {
              const userId = Number(localStorage.getItem('userId') || '0');
              const result = await apiClient.shareScenarioToCommunity(userId, completedSession.sessionId!);
              if (!result.success || !result.data) return result.error || '커뮤니티 공유에 실패했습니다.';
              return result.data.alreadyShared ? '이미 커뮤니티에 공유한 주제입니다.' : '주제만 공유했습니다. 내 답변과 점수는 공개되지 않습니다.';
            } : undefined}
            onReflect={() => openReflection(completedSession || { title: activeScenario?.title, score: scenarioScore }, 'ending-reveal')}
            learningReview={learningReview}
          />
        );
      
      case 'character-likability':
        return (
          <CharacterLikabilityScreen
            onContinue={() => setCurrentScreen('badge-reward')}
            sessionId={activeSessionId}
            characters={(activeScenario?.characters || []).map((character) => {
              const storedState = completedSession?.characterStates?.[String(character.id)] as Record<string, any> | undefined;
              const current = Number(storedState?.likability ?? getCharacterLikability(String(character.id), character.initialLikability ?? likability));
              return {
                id: String(character.id),
                name: character.name,
                role: character.role,
                emoji: character.emoji || '💼',
                avatarUrl: character.avatarUrl,
                previousLikability: character.initialLikability ?? 70,
                currentLikability: current,
                relationshipLevel: current >= 80 ? '신뢰하는 파트너' : current >= 60 ? '좋은 동료' : '업무상 지인',
                message: String(storedState?.feedback || completedSession?.characterStates?.feedback || '대화를 통해 업무 관계가 업데이트되었습니다.'),
              };
            })}
          />
        );
      
      case 'badge-reward':
        return (
          <BadgeRewardScreen
            onContinue={() => {
              setCurrentScreen('dashboard');
            }}
            earnedBadges={earnedBadges.map((badge) => ({
              id: String(badge.id),
              name: badge.name,
              description: badge.description,
              icon: 'award' as const,
              rarity: (badge.rarity === 'UNCOMMON' ? 'common' : badge.rarity.toLowerCase()) as 'common' | 'rare' | 'epic' | 'legendary',
              isNew: false,
            }))}
            showContinueToNextStage={false}
            nextStageNumber={currentStage + 1}
          />
        );
      
      case 'review':
        return (
          <ReviewQueueScreen
            onNavigate={(screen) => setCurrentScreen(screen as Screen)}
            onHelp={() => openHelp('review', 'review')}
            onReflect={(session) => openReflection(session, 'review')}
            onPracticeWithAI={(item, type) => {
              setPracticeItem(item);
              setPracticeType(type as 'grammar' | 'vocabulary' | 'pronunciation');
              setCurrentScreen('ai-practice');
            }}
          />
        );
      
      case 'badges':
        return <BadgesScreen onNavigate={(screen) => setCurrentScreen(screen as Screen)} catalogOpen={badgeCatalogOpen} onCatalogOpenChange={setBadgeCatalogOpen} />;
      
      case 'profile':
        return (
          <ProfileScreen
            onNavigate={(screen) => screen === 'help' ? openHelp('start', 'profile') : setCurrentScreen(screen as Screen)}
            onSettings={() => setCurrentScreen('settings')}
          />
        );
      
      case 'settings':
        return (
          <SettingsScreen
            onBack={() => setCurrentScreen('profile')}
            onLogout={() => { apiClient.logout(); setCurrentScreen('login'); }}
            onEditProfile={() => setCurrentScreen('profile-setup')}
            onChangePassword={() => setCurrentScreen('change-password')}
          />
        );
      
      case 'characters':
        return <CharactersScreen onBack={() => setCurrentScreen('profile')} />;
      
      case 'endings':
        return <EndingsScreen onBack={() => setCurrentScreen('badges')} />;
      
      case 'history':
        return (
          <SessionHistoryScreen 
            onBack={() => setCurrentScreen('profile')}
            onViewScript={(sessionId) => {
              setSelectedSessionId(sessionId);
              setPreviousScreen('history');
              setCurrentScreen('conversation-script');
            }}
            onReplay={(sessionId) => {
              void apiClient.getScenarioSessionDetails(sessionId).then(async (details) => {
                if (!details.success || !details.data?.session) throw new Error(details.error || '기록을 불러오지 못했습니다.');
                const userId = Number(localStorage.getItem('userId') || '0');
                const mode = details.data.session.scenarioType as 'instant' | 'fixed' | 'game';
                const generated = mode === 'fixed'
                  ? await apiClient.generateFixedScenario({ userId, topic: details.data.session.title, difficulty: details.data.session.difficulty })
                  : mode === 'game'
                    ? await apiClient.generateGameStages({ userId, completedStages: 0, currentProgress: 0, stageCount: 5 })
                    : await apiClient.generateInstantScenario({ userId, topic: details.data.session.title, difficulty: details.data.session.difficulty, duration: 10 });
                if (!generated.success || !generated.data?.scenario || !generated.data.sessionId) throw new Error(generated.error || '다시 연습할 시나리오를 생성하지 못했습니다.');
                setGameMode(mode);
                setCurrentStage(1);
                setActiveScenario(generated.data.scenario);
                setActiveSessionId(generated.data.sessionId);
                setCurrentScreen('conversation');
              }).catch((error) => console.error('다시 연습 실패:', error));
            }}
            onShare={(sessionId) => {
              const userId = Number(localStorage.getItem('userId') || '0');
              void apiClient.shareScenarioToCommunity(userId, sessionId).then((result) => {
                if (!result.success) throw new Error(result.error || '공유에 실패했습니다.');
                setSelectedSessionId(sessionId);
                setPreviousScreen('history');
                setCurrentScreen('community-board');
              }).catch((error) => console.error('기록 공유 실패:', error));
            }}
            onReflect={(session) => openReflection(session, 'history')}
            onViewCommunity={() => {
              setPreviousScreen('history');
              setCurrentScreen('community-board');
            }}
          />
        );
      
      case 'conversation-script':
        return (
          <ConversationScriptScreen
            onBack={() => setCurrentScreen(previousScreen)}
            sessionId={selectedSessionId}
            onShare={previousScreen === 'history' ? () => {
              setPreviousScreen('community-board');
              setCurrentScreen('community-board');
            } : undefined}
          />
        );
      
      case 'community-board':
        return (
          <CommunityBoardScreen
            onBack={() => setCurrentScreen(previousScreen)}
            onPracticeTopic={(topic) => {
              setSharedPracticeTopic(topic);
              setScenarioEntryMode('instant');
              setCurrentScreen('scenarios');
            }}
          />
        );
      
      case 'chat-with-characters':
        return (
          <ChatWithCharactersScreen
            onBack={() => setCurrentScreen('dashboard')}
            onSelectCharacter={(characterId) => {
              setSelectedCharacterId(characterId);
              setCurrentScreen('character-chat');
            }}
          />
        );
      
      case 'character-chat':
        return (
          <CharacterChatScreen
            characterId={selectedCharacterId}
            reflectionContext={reflectionContext}
            onBack={() => { setCurrentScreen(selectedCharacterId === 'self' ? previousScreen : 'chat-with-characters'); if (selectedCharacterId === 'self') setReflectionContext(null); }}
          />
        );
      
      case 'ai-practice':
        return (
          <AIPracticeScreen
            onBack={() => setCurrentScreen('review')}
            practiceItem={practiceItem}
            practiceType={practiceType}
          />
        );

      case 'help':
        return <HelpScreen onBack={() => setCurrentScreen(previousScreen)} initialSection={helpSection} />;
      
      default:
        return null;
    }
  };

  // Use landscape frame for conversation and ending-related screens
  const landscapeScreens = [
    'conversation',
    'stage-save',
    'ending-reveal',
    'character-likability',
    'badge-reward'
  ];
  const Frame = landscapeScreens.includes(currentScreen) ? LandscapeMobileFrame : MobileFrame;
  const navigationScreens: Screen[] = ['dashboard', 'scenarios', 'review', 'badges', 'profile', 'settings', 'characters', 'endings', 'history', 'conversation-script', 'community-board', 'chat-with-characters', 'character-chat', 'ai-practice', 'change-password', 'help'];
  const showNavigation = navigationScreens.includes(currentScreen);
  const navigationCurrent = ['dashboard', 'scenarios', 'review', 'badges', 'profile'].includes(currentScreen) ? currentScreen : '';

  return (
    <Frame>
      {showNavigation ? <div className="h-full min-h-0 pb-[calc(5.25rem+env(safe-area-inset-bottom))]">{renderScreen()}</div> : renderScreen()}
      {showNavigation && <Navigation currentScreen={navigationCurrent} onNavigate={(screen) => navigateTo(screen as Screen)} />}
      {guestNotice && <div className="fixed inset-x-4 bottom-[calc(6.75rem+env(safe-area-inset-bottom))] z-[80] mx-auto max-w-sm rounded-2xl border border-blue-100 bg-white px-4 py-3 text-center shadow-xl" role="status"><p className="font-semibold text-slate-900">게스트 모드는 즉석 시나리오만 이용할 수 있어요</p><p className="mt-1 text-sm text-slate-600">로그인하면 복습·배지·스토리·커뮤니티 기능을 사용할 수 있습니다.</p></div>}
    </Frame>
  );
}
