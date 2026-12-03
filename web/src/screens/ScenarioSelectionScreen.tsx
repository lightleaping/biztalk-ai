import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/ui/tabs';
import { ArrowLeft, Zap, BookOpen, Gamepad2, Mic, Type } from 'lucide-react';
import { apiClient } from '../lib/api';
import type { PersonalizedScenario } from '../lib/api';
import { speechController } from '../lib/speech-toggle';

interface ScenarioSelectionScreenProps {
  onBack: () => void;
  onStartConversation: (mode: 'instant' | 'fixed' | 'game', scenario?: PersonalizedScenario, sessionId?: string) => void;
  initialTopic?: string;
}

const scenarioCatalog = [
  ['Code Review Meeting', 'Suggest safer error handling to a teammate', 'Intermediate', '💻'],
  ['Project Delay Report', 'Explain a delay and present a recovery plan', 'Advanced', '⏰'],
  ['Client Presentation', 'Present quarterly results and answer objections', 'Intermediate', '📊'],
  ['Salary Negotiation', 'Discuss compensation with your manager', 'Advanced', '💰'],
  ['Product Demo', 'Demonstrate features to a prospective customer', 'Intermediate', '🎯'],
  ['New Hire Onboarding', 'Welcome and guide a new teammate', 'Beginner', '👋'],
  ['Daily Stand-up', 'Report progress, plans, and blockers clearly', 'Beginner', '🗓️'],
  ['Job Interview', 'Explain your experience with concise examples', 'Intermediate', '🧑‍💼'],
  ['Customer Complaint', 'De-escalate an upset customer professionally', 'Advanced', '☎️'],
  ['Budget Planning', 'Defend priorities during a budget discussion', 'Advanced', '🧾'],
  ['Team Retrospective', 'Give constructive feedback without blame', 'Intermediate', '🔄'],
  ['Performance Review', 'Discuss achievements and growth areas', 'Intermediate', '📈'],
  ['Vendor Negotiation', 'Negotiate price, scope, and delivery terms', 'Advanced', '🤝'],
  ['Project Kickoff', 'Align the team on goals, roles, and risks', 'Intermediate', '🚀'],
  ['One-on-One Meeting', 'Raise a concern with your manager', 'Intermediate', '🗣️'],
  ['Conference Networking', 'Start and sustain a professional conversation', 'Beginner', '🌐'],
  ['Sales Discovery Call', 'Identify needs through effective questions', 'Intermediate', '🔎'],
  ['Contract Renewal', 'Discuss value and renewal conditions', 'Advanced', '📄'],
  ['Incident Response', 'Coordinate an urgent production incident', 'Advanced', '🚨'],
  ['Remote Team Check-in', 'Build rapport across time zones', 'Beginner', '🖥️'],
  ['Promotion Discussion', 'Make a clear evidence-based promotion case', 'Advanced', '🏆'],
  ['Conflict Mediation', 'Resolve disagreement between teammates', 'Advanced', '⚖️'],
  ['Executive Briefing', 'Summarize a complex issue for executives', 'Advanced', '🏢'],
  ['Brainstorming Session', 'Build on ideas and disagree constructively', 'Beginner', '💡'],
  ['Scope Change Request', 'Clarify impact before accepting new scope', 'Intermediate', '🧭'],
  ['Deadline Negotiation', 'Request a realistic deadline with evidence', 'Intermediate', '📅'],
  ['Cross-team Handoff', 'Transfer ownership without losing context', 'Intermediate', '🔗'],
  ['Security Audit Meeting', 'Explain risks and remediation priorities', 'Advanced', '🔐'],
  ['Marketing Campaign Review', 'Evaluate campaign performance and next steps', 'Intermediate', '📣'],
  ['Investor Pitch', 'Explain traction, market, and business model', 'Advanced', '💎'],
  ['Recruiting Debrief', 'Compare candidates fairly with evidence', 'Intermediate', '📝'],
  ['Training Workshop', 'Teach a process and check understanding', 'Beginner', '🎓'],
  ['Partnership Proposal', 'Explore mutual value with a partner', 'Advanced', '🤝'],
  ['Design Critique', 'Give specific and respectful design feedback', 'Intermediate', '🎨'],
  ['Data Insight Review', 'Explain findings and limitations of data', 'Intermediate', '📉'],
  ['Quality Escalation', 'Report a serious quality problem calmly', 'Advanced', '🧪'],
  ['Customer Success Check-in', 'Review outcomes and adoption barriers', 'Intermediate', '🌟'],
  ['Policy Change Announcement', 'Explain an unpopular policy change', 'Advanced', '📢'],
  ['Leave Request', 'Discuss time off and coverage plans', 'Beginner', '🌴'],
  ['Mentoring Session', 'Coach a junior colleague using questions', 'Intermediate', '🌱'],
  ['Procurement Review', 'Compare vendors and recommend a decision', 'Advanced', '🛒'],
  ['Risk Assessment', 'Prioritize risks and propose mitigations', 'Advanced', '🛡️'],
  ['Sprint Planning', 'Estimate work and negotiate commitments', 'Intermediate', '🏃'],
  ['Press Interview', 'Answer difficult questions without speculation', 'Advanced', '🎙️'],
  ['Office Small Talk', 'Build natural workplace rapport', 'Beginner', '☕'],
  ['Email Follow-up', 'Politely follow up on an overdue response', 'Beginner', '✉️'],
  ['Meeting Facilitation', 'Keep discussion focused and inclusive', 'Intermediate', '🧩'],
  ['Strategy Workshop', 'Challenge assumptions and align on direction', 'Advanced', '♟️'],
  ['Exit Interview', 'Share candid feedback professionally', 'Intermediate', '🚪'],
  ['Crisis Communication', 'Communicate facts, ownership, and next steps', 'Advanced', '🆘'],
].map(([title, description, difficulty, icon], index) => ({
  id: index + 1,
  title,
  description,
  duration: difficulty === 'Beginner' ? '4-6 min' : difficulty === 'Advanced' ? '8-10 min' : '6-8 min',
  difficulty,
  icon,
}));

const scenarioKoreanTitles = [
  '코드 리뷰 회의','프로젝트 지연 보고','고객 발표','연봉 협상','제품 시연','신입 사원 온보딩','일일 업무 공유','취업 면접','고객 불만 대응','예산 계획',
  '팀 회고','성과 평가','공급업체 협상','프로젝트 시작 회의','일대일 면담','행사 네트워킹','영업 요구사항 파악','계약 갱신','장애 대응','원격 팀 점검',
  '승진 면담','갈등 중재','경영진 보고','아이디어 회의','범위 변경 요청','마감일 협상','팀 간 업무 인계','보안 감사 회의','마케팅 캠페인 검토','투자자 발표',
  '채용 평가 회의','교육 워크숍','파트너십 제안','디자인 평가','데이터 분석 검토','품질 문제 보고','고객 성공 점검','정책 변경 안내','휴가 요청','멘토링 면담',
  '구매 검토','위험 평가','스프린트 계획','언론 인터뷰','사내 가벼운 대화','이메일 재문의','회의 진행','전략 워크숍','퇴사 면담','위기 커뮤니케이션'
];
const difficultyLabel = (difficulty: string) => difficulty === 'Beginner' ? '초급' : difficulty === 'Advanced' ? '고급' : '중급';

export function ScenarioSelectionScreen({ onBack, onStartConversation, initialTopic = '' }: ScenarioSelectionScreenProps) {
  const [selectedMode, setSelectedMode] = useState('instant');
  const [topic, setTopic] = useState(initialTopic);
  const [isRecordingTopic, setIsRecordingTopic] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [generatingScenarioId, setGeneratingScenarioId] = useState<number | null>(null);
  const [catalogError, setCatalogError] = useState('');
  const [instantError, setInstantError] = useState('');
  const [gameError, setGameError] = useState('');

  const handleStartCatalogScenario = async (scenario: typeof scenarioCatalog[number]) => {
    if (generatingScenarioId !== null) return;
    setGeneratingScenarioId(scenario.id);
    setCatalogError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setCatalogError('로그인 정보가 없습니다. 다시 로그인해 주세요.'); setGeneratingScenarioId(null); return; }
    const difficulty = scenario.difficulty.toLowerCase();

    try {
      const result = await apiClient.generateFixedScenario({
        userId,
        topic: `${scenario.title}: ${scenario.description}`,
        difficulty,
        duration: 10,
      });
      if (result.success && result.data?.scenario && result.data.sessionId) {
        onStartConversation('fixed', result.data.scenario, result.data.sessionId);
      } else {
        setCatalogError(result.error || '시나리오를 시작하지 못했습니다. 백엔드 연결을 확인해주세요.');
      }
    } catch (error) {
      setCatalogError(error instanceof Error ? error.message : '시나리오 생성 중 오류가 발생했습니다.');
    } finally {
      setGeneratingScenarioId(null);
    }
  };

  const handleStartGameScenario = async () => {
    setIsGenerating(true);
    setGameError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setGameError('로그인 정보가 없습니다. 다시 로그인해 주세요.'); setIsGenerating(false); return; }
    try {
      const result = await apiClient.generateGameStages({ userId, completedStages: 0, currentProgress: 0, stageCount: 5 });
      if (result.success && result.data?.scenario && result.data.sessionId) onStartConversation('game', result.data.scenario, result.data.sessionId);
      else setGameError(result.error || '게임 시나리오를 생성하지 못했습니다.');
    } catch (error) {
      setGameError(error instanceof Error ? error.message : '게임 시나리오 생성 중 오류가 발생했습니다.');
    } finally { setIsGenerating(false); }
  };

  // 즉석 시나리오 시작
  const handleStartInstantScenario = async () => {
    setIsGenerating(true);
    setInstantError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setInstantError('로그인 정보가 없습니다. 다시 로그인해 주세요.'); setIsGenerating(false); return; }

    try {
      const settings = (() => { try { return JSON.parse(localStorage.getItem('biztalk_settings') || '{}'); } catch { return {}; } })();
      const preferredDifficulty = String(settings.difficulty || 'Intermediate').toLowerCase();
      // 1. 즉석 시나리오 생성 API 호출
      const result = await apiClient.generateInstantScenario({
        userId,
        topic: topic || undefined,
        difficulty: preferredDifficulty,
        duration: 10
      });

      if (result.success && result.data?.scenario) {
        const scenario = result.data.scenario;
        // 즉석 시나리오 생성 응답에 이미 sessionId가 포함되어 있음
        const sessionId = result.data.sessionId;
        
        if (sessionId) {
          // ConversationScreen으로 이동 (시나리오 & 세션 ID 전달)
          onStartConversation('instant', scenario, sessionId);
        } else {
          setInstantError('세션 ID를 받지 못했습니다. 다시 생성해 주세요.');
        }
      } else {
        setInstantError(result.error || '시나리오 생성 실패');
      }
    } catch (error) {
      console.error('❌ 즉석 시나리오 생성 오류:', error);
      setInstantError('시나리오 생성 중 오류가 발생했습니다.');
    } finally {
      setIsGenerating(false);
    }
  };

  // 음성 주제 입력 핸들러
  const handleVoiceTopicInput = async () => {
    if (isRecordingTopic) {
      console.log('🛑 음성 인식 중지 요청');
      try {
        await speechController.stop();
        console.log('✅ 음성 인식 중지 완료');
      } catch (error) {
        console.error('❌ 음성 인식 중지 실패:', error);
      } finally {
        setIsRecordingTopic(false);
      }
    } else {
      console.log('🎤 음성 인식 시작 요청');
      try {
        setIsRecordingTopic(true);
        await speechController.start(
          (text) => {
            console.log('📝 주제 음성 인식 결과:', text);
            setTopic(text);
            setIsRecordingTopic(false);
          },
          'ko-KR'
        );
        console.log('✅ 음성 인식 시작 완료');
      } catch (error) {
        console.error('❌ 음성 인식 시작 실패:', error);
        setIsRecordingTopic(false);
        if (error instanceof Error) {
          setInstantError(error.message);
        }
      }
    }
  };

  return (
    <div className="h-full flex flex-col bg-background">
      {/* Header */}
      <div className="px-4 sm:px-6 pt-5 pb-4 bg-white border-b border-gray-200">
        <div className="flex items-center gap-4">
          <button onClick={onBack} className="p-2 -ml-2">
            <ArrowLeft size={24} />
          </button>
          <h2 className="text-2xl font-semibold leading-tight tracking-tight">연습 방식 선택</h2>
        </div>
      </div>

      {/* Mode Selection */}
      <Tabs value={selectedMode} onValueChange={setSelectedMode} className="flex-1 flex flex-col">
        <TabsList className="w-auto h-14 grid grid-cols-3 p-1 bg-gray-100 mx-4 sm:mx-6 mt-4 rounded-xl">
          <TabsTrigger value="instant" className="h-12 rounded-lg text-base font-semibold data-[state=active]:bg-white">
            <Zap size={18} className="mr-1.5 shrink-0" />
            즉석
          </TabsTrigger>
          <TabsTrigger value="fixed" className="h-12 rounded-lg text-base font-semibold data-[state=active]:bg-white">
            <BookOpen size={18} className="mr-1.5 shrink-0" />
            주제 선택
          </TabsTrigger>
          <TabsTrigger value="game" className="h-12 rounded-lg text-base font-semibold data-[state=active]:bg-white">
            <Gamepad2 size={18} className="mr-1.5 shrink-0" />
            스토리
          </TabsTrigger>
        </TabsList>

        {/* Instant Scenario */}
        <TabsContent value="instant" className="flex-1 overflow-y-auto px-4 sm:px-6 py-4 mt-0">
          <Card className="p-5 sm:p-6 rounded-3xl border-2 border-gray-100 mb-4">
            <h3 className="mb-2 text-xl font-semibold leading-snug">원하는 주제로 시작</h3>
            <p className="text-base leading-7 text-gray-700 mb-5">연습할 업무 상황을 직접 입력하거나, 마이크로 말씀해 주세요.</p>
            
            <div className="space-y-3">
              <div className="relative">
                <input
                  type="text"
                  placeholder="예: 프로젝트 일정 협의"
                  value={topic}
                  onChange={(e) => setTopic(e.target.value)}
                  className="w-full min-h-14 pl-4 pr-12 rounded-xl bg-gray-50 border-2 border-gray-300 focus:border-primary outline-none text-base leading-6 placeholder:text-gray-500"
                />
                <button className="absolute right-3 top-1/2 -translate-y-1/2 p-2 text-primary">
                  <Type size={20} />
                </button>
              </div>
              
              <div className="relative">
                <button 
                  onClick={handleVoiceTopicInput}
                  className={`w-full min-h-16 pl-4 pr-14 py-2 rounded-xl border-2 transition-colors flex items-center text-left text-base leading-6 font-medium ${
                    isRecordingTopic 
                      ? 'bg-red-50 border-red-400 text-red-600' 
                      : 'bg-gray-50 border-gray-200 hover:border-primary text-gray-600'
                  }`}
                  disabled={isGenerating}
                >
                  {isRecordingTopic ? '듣고 있습니다. 누르면 중지됩니다.' : '마이크로 업무 상황 말하기'}
                </button>
                <button 
                  onClick={handleVoiceTopicInput}
                  className={`absolute right-3 top-1/2 -translate-y-1/2 p-2 ${
                    isRecordingTopic ? 'text-red-500' : 'text-primary'
                  }`}
                  disabled={isGenerating}
                >
                  <Mic size={20} />
                </button>
              </div>
            </div>

            <Button
              onClick={handleStartInstantScenario}
              disabled={isGenerating}
              className="w-full min-h-14 rounded-xl bg-primary hover:bg-primary/90 mt-6 text-lg font-semibold disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {isGenerating ? '시나리오 생성 중...' : '대화 시작'}
            </Button>
            {instantError && <p className="mt-4 p-4 rounded-xl border border-red-200 bg-red-50 text-base leading-6 font-medium text-red-800" role="alert">{instantError}</p>}
          </Card>

          <div className="mb-2">
            <p className="text-base font-semibold text-gray-800 mb-3">추천 주제</p>
            <div className="flex flex-wrap gap-2">
              {[
                '제품 출시 회의',
                '예산 계획',
                '팀 회고',
                '성과 평가',
                '해외 고객과 전화 통화',
                '출장 일정 예약',
                '사무용품 주문 및 견적 확인',
                '구매 목록 변경 후 최종 확인',
              ].map((suggestion) => (
                <button
                  key={suggestion}
                  onClick={() => setTopic(suggestion)}
                  className="min-h-11 px-4 py-2 bg-gray-100 hover:bg-gray-200 rounded-full text-base leading-5 font-medium text-gray-800 transition-colors"
                >
                  {suggestion}
                </button>
              ))}
            </div>
          </div>
        </TabsContent>

        {/* Fixed Scenarios */}
        <TabsContent value="fixed" className="flex-1 px-6 py-4 mt-0 overflow-hidden">
          <div className="h-full overflow-y-auto grid gap-3 pb-4">
            {catalogError && <p className="text-sm text-red-600 px-1" role="alert">{catalogError}</p>}
            {scenarioCatalog.map((scenario) => (
              <Card
                key={scenario.id}
                className="p-5 rounded-2xl border-2 border-gray-100 hover:border-primary transition-all cursor-pointer"
                onClick={() => void handleStartCatalogScenario(scenario)}
                aria-busy={generatingScenarioId === scenario.id}
              >
                <div className="flex gap-4">
                  <div className="w-14 h-14 rounded-2xl bg-gradient-to-br from-blue-100 to-cyan-100 flex items-center justify-center text-2xl flex-shrink-0">
                    {scenario.icon}
                  </div>
                  <div className="flex-1 min-w-0">
                    <h4 className="mb-1">{generatingScenarioId === scenario.id ? '시나리오 생성 중...' : scenarioKoreanTitles[scenario.id - 1]}</h4>
                    <p className="text-sm text-gray-600 mb-2">이 업무 상황에서 실전 영어 대화를 연습합니다.</p>
                    <div className="flex items-center gap-3 text-xs text-gray-500">
                      <span className="px-2 py-1 bg-gray-100 rounded">{scenario.duration}</span>
                      <span className="px-2 py-1 bg-blue-100 text-primary rounded">{difficultyLabel(scenario.difficulty)}</span>
                    </div>
                  </div>
                </div>
              </Card>
            ))}
          </div>
        </TabsContent>

        {/* Game Mode */}
        <TabsContent value="game" className="flex-1 px-6 py-4 mt-0 overflow-hidden">
          <div className="h-full overflow-y-auto pb-4">
          <Card className="p-6 rounded-3xl bg-gradient-to-br from-orange-50 to-pink-50 border-2 border-orange-200 mb-4">
            <div className="flex items-center gap-4 mb-4">
              <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-orange-400 to-pink-500 flex items-center justify-center text-3xl shadow-lg">
                🎮
              </div>
              <div>
                <h3>스토리 모드</h3>
                <p className="text-sm text-gray-600">나만의 커리어 여정</p>
              </div>
            </div>
            <p className="text-sm text-gray-700 mb-4">
              실제 업무 상황에서 영어로 선택하며 커리어 이야기를 진행합니다.
              각 선택은 캐릭터 관계와 결과에 반영됩니다.
            </p>
          </Card>

          <Button onClick={handleStartGameScenario} disabled={isGenerating} className="w-full h-14 rounded-xl bg-gradient-to-r from-orange-500 to-pink-500 text-white">
            {isGenerating ? 'AI가 스토리를 생성하는 중...' : '새 커리어 스토리 생성'}
          </Button>
          {gameError && <p className="mt-3 text-sm text-red-600">{gameError}</p>}
          </div>
        </TabsContent>
      </Tabs>
    </div>
  );
}
