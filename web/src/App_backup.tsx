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
import { OpenAIConversationScreen } from './screens/OpenAIConversationScreen';
import { ResultScreen } from './screens/ResultScreen';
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

type Screen = 
  | 'logo-intro'
  | 'onboarding'
  | 'login'
  | 'signup'
  | 'forgot-password'
  | 'profile-setup'
  | 'dashboard'
  | 'scenarios'
  | 'conversation'
  | 'ending-reveal'
  | 'character-likability'
  | 'badge-reward'
  | 'result'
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
  | 'ai-practice';

export default function App() {
  const [currentScreen, setCurrentScreen] = useState<Screen>('logo-intro');
  const [isGuestMode, setIsGuestMode] = useState(false);
  const [gameMode, setGameMode] = useState<'instant' | 'fixed' | 'game'>('instant');
  const [currentStage, setCurrentStage] = useState(1);
  const [totalStages] = useState(5);
  const [likability, setLikability] = useState(65);
  const [selectedCharacterId, setSelectedCharacterId] = useState<string>('khan');
  const [practiceItem, setPracticeItem] = useState<any>(null);
  const [practiceType, setPracticeType] = useState<'grammar' | 'vocabulary' | 'pronunciation'>('grammar');
  const [selectedSessionId, setSelectedSessionId] = useState<number>(1);
  const [previousScreen, setPreviousScreen] = useState<Screen>('dashboard');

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
      // 안드로이드 브리지 콜백 함수들을 전역으로 설정
      (window as any).app = {
        handleLoginSuccess: (data: any) => {
          console.log('Login successful:', data);
          setIsGuestMode(false);
          setCurrentScreen('dashboard');
        },
        handleLoginError: (error: string) => {
          console.error('Login failed:', error);
        },
        handleSignupSuccess: (message: string) => {
          console.log('Signup successful:', message);
          setCurrentScreen('profile-setup');
        },
        handleSignupError: (error: string) => {
          console.error('Signup failed:', error);
        },
        handleLogoutSuccess: () => {
          console.log('Logout successful');
          setIsGuestMode(true);
          setCurrentScreen('login');
        },
        handleScenarioGenerated: (data: any) => {
          console.log('Scenario generated:', data);
        },
        handleScenarioError: (error: string) => {
          console.error('Scenario generation failed:', error);
        },
        handleSessionStarted: (data: any) => {
          console.log('Session started:', data);
        },
        handleSessionError: (error: string) => {
          console.error('Session start failed:', error);
        },
        handleTurnSubmitted: (data: any) => {
          console.log('Turn submitted:', data);
        },
        handleTurnError: (error: string) => {
          console.error('Turn submission failed:', error);
        },
        handleTtsComplete: (success: boolean) => {
          console.log('TTS completed:', success);
        },
        handleTtsError: (error: string) => {
          console.error('TTS failed:', error);
        },
        handleSttNotImplemented: () => {
          console.log('STT not implemented yet');
        },
        handleVoicesLoaded: (data: any) => {
          console.log('Voices loaded:', data);
        },
        handleVoicesError: (error: string) => {
          console.error('Voices loading failed:', error);
        },
        handleSessionsLoaded: (data: any) => {
          console.log('Sessions loaded:', data);
        },
        handleSessionsError: (error: string) => {
          console.error('Sessions loading failed:', error);
        },
        handleDashboardLoaded: (data: any) => {
          console.log('Dashboard loaded:', data);
        },
        handleDashboardError: (error: string) => {
          console.error('Dashboard loading failed:', error);
        }
      };
    }
  }, []);

  const renderScreen = () => {
    switch (currentScreen) {
      case 'logo-intro':
        return <LogoIntroScreen onComplete={() => setCurrentScreen('onboarding')} />;
      
      case 'onboarding':
        return <OnboardingScreen onComplete={() => setCurrentScreen('login')} />;
      
      case 'login':
        return (
          <LoginScreen
            onLogin={() => {
              setIsGuestMode(false);
              setCurrentScreen('dashboard');
            }}
            onGuestLogin={() => {
              setIsGuestMode(true);
              setCurrentScreen('dashboard');
            }}
            onSignUp={() => setCurrentScreen('signup')}
            onForgotPassword={() => setCurrentScreen('forgot-password')}
          />
        );
      
      case 'forgot-password':
        return (
          <ForgotPasswordScreen
            onBack={() => setCurrentScreen('login')}
            onResetComplete={() => setCurrentScreen('login')}
          />
        );
      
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
            isGuestMode={isGuestMode}
            onNavigate={(screen) => {
              if (screen === 'community-board') {
                setPreviousScreen('dashboard');
              }
              setCurrentScreen(screen as Screen);
            }}
            onStartScenario={() => setCurrentScreen('scenarios')}
          />
        );
      
      case 'scenarios':
        return (
          <ScenarioSelectionScreen
            onBack={() => setCurrentScreen('dashboard')}
            onStartConversation={(mode) => {
              setGameMode(mode);
              if (mode === 'game') {
                setCurrentStage(1);
              }
              setCurrentScreen('conversation');
            }}
          />
        );
      
      case 'conversation': {
        // 시나리오 모드 확인
        const scenarioData = localStorage.getItem('currentScenario');
        let useOpenAI = false;
        if (scenarioData) {
          try {
            const scenario = JSON.parse(scenarioData);
            useOpenAI = scenario.provider === 'openai' && scenario.mode === 'chat' && scenario.useMock === false;
          } catch (e) {
            console.error('시나리오 파싱 실패:', e);
          }
        }

        // OpenAI 모드면 새 화면, 아니면 피그마 디자인 화면
        if (useOpenAI) {
          return (
            <OpenAIConversationScreen
              onBack={() => setCurrentScreen('scenarios')}
              onComplete={() => setCurrentScreen('result')}
              mode={gameMode}
            />
          );
        }
        
        return (
          <ConversationScreen
            onBack={() => setCurrentScreen('scenarios')}
            onComplete={() => {
              if (gameMode === 'game') {
                if (currentStage >= totalStages) {
                  setCurrentScreen('ending-reveal');
                } else {
                  setCurrentScreen('stage-save');
                }
              } else {
                setCurrentScreen('ending-reveal');
              }
            }}
            mode={gameMode}
            currentStage={currentStage}
            totalStages={totalStages}
          />
        );
      }
      
      case 'stage-save':
        return (
          <StageSaveScreen
            onContinueToCharacters={() => setCurrentScreen('character-likability')}
            onRetry={() => setCurrentScreen('conversation')}
            currentStage={currentStage}
            totalStages={totalStages}
            likability={likability}
            hasHiddenChoice={true}
            foundHiddenChoice={Math.random() > 0.5}
            isSuccess={likability >= 60}
          />
        );
      
      case 'ending-reveal':
        return (
          <EndingRevealScreen
            onContinue={() => setCurrentScreen('character-likability')}
            isSuccess={likability >= 60}
            endingTitle={
              likability >= 80
                ? "Perfect Partnership"
                : likability >= 60
                ? "Solid Foundation"
                : "Valuable Lessons"
            }
            endingDescription={
              likability >= 80
                ? "You've built exceptional relationships and achieved outstanding communication. Your business English skills are truly impressive!"
                : likability >= 60
                ? "You've established good rapport and communicated effectively. There's still room for growth, but you're on the right track!"
                : "While the outcome wasn't ideal, you've learned valuable lessons that will help you improve your communication skills."
            }
            starRating={Math.ceil((likability / 100) * 5)}
          />
        );
      
      case 'character-likability':
        return (
          <CharacterLikabilityScreen
            onContinue={() => setCurrentScreen('badge-reward')}
            characters={[
              {
                id: 'james',
                name: 'James Chen',
                role: 'Senior Product Manager',
                emoji: '👨‍💼',
                previousLikability: 65,
                currentLikability: likability,
                relationshipLevel:
                  likability >= 80
                    ? 'Trusted Partner'
                    : likability >= 60
                    ? 'Good Colleague'
                    : 'Professional Contact',
                message:
                  "Thanks for the collaboration on this project. Your approach to problem-solving was interesting."
              },
              {
                id: 'sarah',
                name: 'Sarah Williams',
                role: 'Marketing Director',
                emoji: '👩‍💼',
                previousLikability: 70,
                currentLikability: Math.min(likability + 5, 100),
                relationshipLevel:
                  likability >= 75
                    ? 'Close Ally'
                    : likability >= 55
                    ? 'Friendly Colleague'
                    : 'Acquaintance',
                message:
                  "I appreciated your creative input during our discussions. Let's work together again soon!"
              },
              {
                id: 'michael',
                name: 'Michael Park',
                role: 'Tech Lead',
                emoji: '👨‍💻',
                previousLikability: 60,
                currentLikability: Math.max(likability - 10, 0),
                relationshipLevel:
                  likability >= 70
                    ? 'Reliable Partner'
                    : likability >= 50
                    ? 'Team Member'
                    : 'Distant Colleague',
                message:
                  "Your technical understanding was solid. There are some areas we could improve on next time."
              }
            ]}
          />
        );
      
      case 'badge-reward':
        return (
          <BadgeRewardScreen
            onContinue={() => {
              if (gameMode === 'game' && currentStage < totalStages) {
                setCurrentStage(prev => prev + 1);
                setCurrentScreen('conversation');
              } else {
                setCurrentScreen('dashboard');
              }
            }}
            earnedBadges={[
              {
                id: 'scenario-complete',
                name: 'Scenario Master',
                description: 'Successfully completed a full scenario',
                icon: 'trophy',
                rarity: 'epic',
                isNew: true
              },
              {
                id: 'high-likability',
                name: 'People Person',
                description: 'Achieved high likability with all characters',
                icon: 'star',
                rarity: likability >= 80 ? 'legendary' : 'rare',
                isNew: likability >= 70
              },
              {
                id: 'hidden-choice',
                name: 'Explorer',
                description: 'Found and used a hidden dialogue choice',
                icon: 'zap',
                rarity: 'rare',
                isNew: Math.random() > 0.5
              },
              {
                id: 'five-star',
                name: 'Perfect Performance',
                description: 'Earned a 5-star rating in a scenario',
                icon: 'award',
                rarity: 'legendary',
                isNew: likability >= 90
              }
            ].filter(badge => badge.isNew || Math.random() > 0.3)}
            showContinueToNextStage={gameMode === 'game' && currentStage < totalStages}
            nextStageNumber={currentStage + 1}
          />
        );
      
      case 'result':
        return (
          <ResultScreen
            onBack={() => setCurrentScreen('dashboard')}
            onRetry={() => setCurrentScreen('conversation')}
            onReview={() => setCurrentScreen('review')}
          />
        );
      
      case 'review':
        return (
          <ReviewQueueScreen
            onNavigate={(screen) => setCurrentScreen(screen as Screen)}
            onPracticeWithAI={(item, type) => {
              setPracticeItem(item);
              setPracticeType(type as 'grammar' | 'vocabulary' | 'pronunciation');
              setCurrentScreen('ai-practice');
            }}
          />
        );
      
      case 'badges':
        return <BadgesScreen onNavigate={(screen) => setCurrentScreen(screen as Screen)} />;
      
      case 'profile':
        return (
          <ProfileScreen
            onNavigate={(screen) => setCurrentScreen(screen as Screen)}
            onSettings={() => setCurrentScreen('settings')}
          />
        );
      
      case 'settings':
        return (
          <SettingsScreen
            onBack={() => setCurrentScreen('profile')}
            onLogout={() => setCurrentScreen('login')}
          />
        );
      
      case 'characters':
        return <CharactersScreen onBack={() => setCurrentScreen('profile')} />;
      
      case 'endings':
        return <EndingsScreen onBack={() => setCurrentScreen('profile')} />;
      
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
              setCurrentScreen('conversation');
            }}
            onShare={(sessionId) => {
              setSelectedSessionId(sessionId);
              setPreviousScreen('history');
              setCurrentScreen('community-board');
            }}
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
            onViewPost={(postId) => {
              setSelectedSessionId(postId);
              setPreviousScreen('community-board');
              setCurrentScreen('conversation-script');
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
            onBack={() => setCurrentScreen('chat-with-characters')}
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
      
      default:
        return (
          <DashboardScreen 
            isGuestMode={isGuestMode}
            onNavigate={(screen) => setCurrentScreen(screen as Screen)} 
            onStartScenario={() => setCurrentScreen('scenarios')} 
          />
        );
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

  return (
    <Frame>
      {renderScreen()}
    </Frame>
  );
}
