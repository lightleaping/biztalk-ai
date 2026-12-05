import React, { useEffect, useRef, useState } from 'react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/ui/tabs';
import { Zap, BookOpen, Gamepad2, Mic, Square, CircleHelp, Sparkles } from 'lucide-react';
import { apiClient } from '../lib/api';
import type { PersonalizedScenario } from '../lib/api';
import { speechController } from '../lib/speech-toggle';

interface ScenarioSelectionScreenProps {
  onBack: () => void;
  onStartConversation: (mode: 'instant' | 'fixed' | 'game', scenario?: PersonalizedScenario, sessionId?: string) => void;
  initialTopic?: string;
  initialMode?: 'instant' | 'fixed' | 'game';
  onHelp?: () => void;
  guestMode?: boolean;
  onGuestRestricted?: () => void;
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

export function ScenarioSelectionScreen({ onBack, onStartConversation, initialTopic = '', initialMode = 'instant', onHelp, guestMode = false, onGuestRestricted }: ScenarioSelectionScreenProps) {
  const [selectedMode, setSelectedMode] = useState(initialMode);
  const [topic, setTopic] = useState(initialTopic);
  const [isRecordingTopic, setIsRecordingTopic] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [generatingScenarioId, setGeneratingScenarioId] = useState<number | null>(null);
  const [catalogError, setCatalogError] = useState('');
  const [instantError, setInstantError] = useState('');
  const [gameError, setGameError] = useState('');
  const [generationSeconds, setGenerationSeconds] = useState(0);
  const [preparedScenario, setPreparedScenario] = useState<{ mode: 'instant' | 'fixed' | 'game'; scenario: PersonalizedScenario; sessionId: string } | null>(null);
  const [preparationActive, setPreparationActive] = useState(false);
  const [pendingCatalogScenario, setPendingCatalogScenario] = useState<(typeof scenarioCatalog)[number] | null>(null);
  const generationToken = useRef(0);
  const isPreparing = isGenerating || generatingScenarioId !== null;

  useEffect(() => setSelectedMode(initialMode), [initialMode]);

  useEffect(() => {
    if (!isPreparing) return;
    const timer = window.setInterval(() => setGenerationSeconds(value => value + 1), 1000);
    return () => window.clearInterval(timer);
  }, [isPreparing]);

  const cancelGeneration = () => {
    generationToken.current += 1;
    setIsGenerating(false);
    setGeneratingScenarioId(null);
    setPreparedScenario(null);
    setGenerationSeconds(0);
    setPreparationActive(false);
  };

  const handleStartCatalogScenario = async (scenario: typeof scenarioCatalog[number]) => {
    if (generatingScenarioId !== null) return;
    setGenerationSeconds(0);
    setPreparedScenario(null);
    setPreparationActive(true);
    setPendingCatalogScenario(scenario);
    setGeneratingScenarioId(scenario.id);
    const token = ++generationToken.current;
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
      if (token !== generationToken.current) return;
      if (result.success && result.data?.scenario && result.data.sessionId) {
        setPreparedScenario({ mode: 'fixed', scenario: result.data.scenario, sessionId: result.data.sessionId });
      } else {
        setCatalogError(result.error || '시나리오를 시작하지 못했습니다. 백엔드 연결을 확인해주세요.');
      }
    } catch (error) {
      setCatalogError(error instanceof Error ? error.message : '시나리오 생성 중 오류가 발생했습니다.');
    } finally {
      if (token === generationToken.current) setGeneratingScenarioId(null);
    }
  };

  const handleStartGameScenario = async () => {
    setGenerationSeconds(0);
    setPreparedScenario(null);
    setPreparationActive(true);
    setPendingCatalogScenario(null);
    setIsGenerating(true);
    const token = ++generationToken.current;
    setGameError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setGameError('로그인 정보가 없습니다. 다시 로그인해 주세요.'); setIsGenerating(false); return; }
    try {
      const result = await apiClient.generateGameStages({ userId, completedStages: 0, currentProgress: 0, stageCount: 5 });
      if (token !== generationToken.current) return;
      if (result.success && result.data?.scenario && result.data.sessionId) setPreparedScenario({ mode: 'game', scenario: result.data.scenario, sessionId: result.data.sessionId });
      else setGameError(result.error || '게임 시나리오를 생성하지 못했습니다.');
    } catch (error) {
      setGameError(error instanceof Error ? error.message : '게임 시나리오 생성 중 오류가 발생했습니다.');
    } finally { if (token === generationToken.current) setIsGenerating(false); }
  };

  // 즉석 시나리오 시작
  const handleStartInstantScenario = async () => {
    setGenerationSeconds(0);
    setPreparedScenario(null);
    setPreparationActive(true);
    setPendingCatalogScenario(null);
    setIsGenerating(true);
    const token = ++generationToken.current;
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
      if (token !== generationToken.current) return;

      if (result.success && result.data?.scenario) {
        const scenario = result.data.scenario;
        // 즉석 시나리오 생성 응답에 이미 sessionId가 포함되어 있음
        const sessionId = result.data.sessionId;
        
        if (sessionId) {
          setPreparedScenario({ mode: 'instant', scenario, sessionId });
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
      if (token === generationToken.current) setIsGenerating(false);
    }
  };

  const formattedGenerationTime = `${Math.floor(generationSeconds / 60)}:${String(generationSeconds % 60).padStart(2, '0')}`;
  const preparationError = selectedMode === 'instant' ? instantError : selectedMode === 'game' ? gameError : catalogError;
  const retryPreparation = () => {
    if (selectedMode === 'instant') void handleStartInstantScenario();
    else if (selectedMode === 'game') void handleStartGameScenario();
    else if (pendingCatalogScenario) void handleStartCatalogScenario(pendingCatalogScenario);
  };

  if (preparationActive) {
    return (
      <div className="flex h-full min-h-0 flex-col bg-slate-50">
        <header className="app-page-header app-page-header--gradient preparation-page-header">
          <div className="mx-auto flex max-w-2xl items-center gap-3"><span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-white/20"><Sparkles size={22}/></span><div className="min-w-0"><h2 className="app-page-title text-white">시나리오 준비</h2><p className="app-page-subtitle">선택 기준을 확인하고 준비가 끝나면 바로 시작해요.</p></div></div>
        </header>
        <main className="app-page-content preparation-page-content mx-auto w-full max-w-2xl">
          <section className="app-surface-card preparation-card w-full">
            <p className="inline-flex rounded-full bg-blue-50 px-3 py-1.5 text-sm font-semibold text-primary">선택 전에 확인하세요</p>
            <h2 className="mt-1 text-xl font-bold leading-7 text-slate-900">가장 친절해 보이는 문장이 항상 정답은 아니에요</h2>
            <p className="mt-2 text-sm leading-6 text-slate-600">상대의 정확한 요청과 현재 업무 목표를 읽고 네 가지 기준을 함께 판단해 보세요.</p>
            <div className="mt-4 grid grid-cols-2 gap-2 text-sm">
              <div className="rounded-2xl bg-blue-50 p-3"><b className="block text-primary">상황·맥락</b><span className="mt-1 block text-slate-600">현재 질문에 정확히 답하는가</span></div>
              <div className="rounded-2xl bg-emerald-50 p-3"><b className="block text-emerald-700">영어 문법</b><span className="mt-1 block text-slate-600">시제·조동사·전치사가 맞는가</span></div>
              <div className="rounded-2xl bg-violet-50 p-3"><b className="block text-violet-700">어조·관계</b><span className="mt-1 block text-slate-600">상대와 상황에 맞는 격식인가</span></div>
              <div className="rounded-2xl bg-amber-50 p-3"><b className="block text-amber-700">업무 목적</b><span className="mt-1 block text-slate-600">다음 행동과 합의로 이어지는가</span></div>
            </div>
            <p className="mt-3 rounded-2xl bg-slate-100 px-4 py-3 text-sm leading-6 text-slate-700">세 문장 모두 그럴듯할 수 있습니다. 결과 근거와 더 좋은 표현은 시나리오 완료 후 한 번에 확인합니다.</p>

            <div className={`mt-5 rounded-2xl border p-4 ${preparedScenario ? 'border-emerald-200 bg-emerald-50' : preparationError && !isPreparing ? 'border-red-200 bg-red-50' : 'border-blue-100 bg-blue-50'}`} role="status">
              {preparedScenario ? <>
                <p className="font-bold text-emerald-800">시나리오 준비 완료</p>
                <p className="mt-1 text-sm leading-6 text-emerald-700">{generationSeconds}초 동안 인물·상황·선택지와 평가 기준을 구성했습니다.</p>
              </> : preparationError && !isPreparing ? <>
                <p className="font-bold text-red-800">시나리오 준비가 조금 지연되고 있어요</p>
                <p className="mt-1 text-sm leading-6 text-red-700">입력한 주제는 그대로 보관했습니다. 잠시 후 다시 준비해 주세요.</p>
              </> : <>
                <div className="flex items-center justify-between gap-3"><p className="font-bold text-slate-900">AI가 시나리오를 준비하고 있어요</p><span className="rounded-full bg-white px-3 py-1 font-mono text-sm font-semibold text-primary">{formattedGenerationTime}</span></div>
                <div className="mt-3 h-2 overflow-hidden rounded-full bg-white"><div className="h-full w-1/2 animate-pulse rounded-full bg-primary" /></div>
                <p className="mt-3 text-sm leading-6 text-slate-600">보통 1~3분 정도 걸립니다. 응답 형식을 다시 확인해야 하면 조금 더 걸릴 수 있어요.</p>
              </>}
            </div>

            {preparedScenario ? <Button type="button" onClick={() => onStartConversation(preparedScenario.mode, preparedScenario.scenario, preparedScenario.sessionId)} className="mt-4 h-14 w-full rounded-2xl text-base font-semibold shadow-sm">시나리오 시작</Button> : preparationError && !isPreparing ? <div className="mt-4 grid grid-cols-2 gap-3"><Button type="button" variant="outline" onClick={cancelGeneration} className="h-12 rounded-2xl text-sm font-semibold">방식 선택으로</Button><Button type="button" onClick={retryPreparation} className="h-12 rounded-2xl text-sm font-semibold">다시 준비하기</Button></div> : <Button type="button" variant="ghost" onClick={cancelGeneration} className="mt-3 h-12 w-full rounded-2xl text-sm font-semibold text-slate-600">준비 취소</Button>}
          </section>
        </main>
      </div>
    );
  }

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
          },
          'ko-KR',
          () => setIsRecordingTopic(false)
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
    <div
      className="h-full min-h-0 overflow-y-auto overscroll-contain bg-slate-50"
      style={{ paddingBottom: '10rem' }}
    >
      {/* Header */}
      <div className="app-page-header">
        <div className="flex items-center gap-3">
          <div className="min-w-0 flex-1">
            <h2 className="app-page-title">연습 방식 선택</h2>
            <p className="app-page-subtitle">목표에 맞는 방식으로 연습해요.</p>
          </div>
          <button onClick={onHelp} className="app-icon-button" aria-label="연습 방식 도움말"><CircleHelp size={20}/></button>
        </div>
      </div>

      {/* Mode Selection */}
      <Tabs value={selectedMode} onValueChange={(mode) => {
        if (guestMode && mode !== 'instant') {
          onGuestRestricted?.();
          return;
        }
        setSelectedMode(mode);
      }} className="flex flex-col">
        <TabsList className="w-auto h-auto grid grid-cols-3 gap-2 p-1.5 bg-white mx-6 mt-5 rounded-2xl border-2 border-slate-100 shadow-sm shrink-0">
          <TabsTrigger value="instant" style={selectedMode === 'instant' ? { backgroundColor: '#3478f6', color: '#fff' } : { backgroundColor: '#f8fafc', color: '#475569' }} className="min-h-12 rounded-xl px-2 text-sm leading-5 font-semibold transition-all">
            <Zap size={18} className="mr-1.5 shrink-0" />
            즉석
          </TabsTrigger>
          <TabsTrigger value="fixed" style={selectedMode === 'fixed' ? { backgroundColor: '#3478f6', color: '#fff' } : { backgroundColor: '#f8fafc', color: '#475569' }} className="min-h-12 rounded-xl px-2 text-sm leading-5 font-semibold transition-all">
            <BookOpen size={18} className="mr-1.5 shrink-0" />
            주제 선택
          </TabsTrigger>
          <TabsTrigger value="game" style={selectedMode === 'game' ? { backgroundColor: '#3478f6', color: '#fff' } : { backgroundColor: '#f8fafc', color: '#475569' }} className="min-h-12 rounded-xl px-2 text-sm leading-5 font-semibold transition-all">
            <Gamepad2 size={18} className="mr-1.5 shrink-0" />
            스토리
          </TabsTrigger>
        </TabsList>

        <div className="mx-6 mt-3 rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-sm">
          {selectedMode === 'instant' && <><p className="text-sm font-semibold text-primary">프로필 맞춤 연습</p><p className="mt-1 text-sm leading-5 text-slate-600">내 직무·업종·영어 수준·약점을 반영해 상황과 난이도를 구성합니다.</p></>}
          {selectedMode === 'fixed' && <><p className="text-sm font-semibold text-primary">선택한 주제 집중 연습</p><p className="mt-1 text-sm leading-5 text-slate-600">모든 학습자가 같은 주제와 평가 기준으로 연습하고, 대화가 벗어나면 주제로 돌아옵니다.</p></>}
          {selectedMode === 'game' && <><p className="text-sm font-semibold text-orange-600">선택이 이어지는 공통 스토리</p><p className="mt-1 text-sm leading-5 text-slate-600">공통 직장 세계관에서 선택·점수·호감도가 다음 단계와 엔딩에 반영됩니다.</p></>}
        </div>

        {/* Instant Scenario */}
        <TabsContent value="instant" className="px-6 pt-5 pb-4 mt-0">
          <Card className="overflow-hidden rounded-3xl border-0 bg-gradient-to-br from-primary to-accent p-1 shadow-lg mb-4">
            <div className="px-5 pt-5 pb-4 text-white"><div className="flex items-center gap-3"><span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-white/20"><Zap size={24}/></span><div><h3 className="text-xl font-semibold leading-snug text-white">원하는 주제로 시작</h3><p className="mt-1 text-sm leading-6 text-white/90">업무 상황을 입력하거나 마이크로 말씀해 주세요.</p></div></div></div>
            <div className="rounded-[1.35rem] bg-white p-5">
            
            <div>
              <label htmlFor="instant-topic" className="block text-sm font-semibold text-gray-800 mb-2">업무 상황</label>
              <div className={`overflow-hidden rounded-2xl border-2 bg-white transition-colors ${isRecordingTopic ? 'border-red-400 ring-4 ring-red-100' : 'border-gray-300 focus-within:border-primary'}`}>
                <textarea
                  id="instant-topic"
                  placeholder="예: 프로젝트 일정이 늦어져 고객에게 대안을 설명하는 상황"
                  value={topic}
                  onChange={(e) => setTopic(e.target.value)}
                  className="block w-full min-h-32 resize-none bg-transparent px-4 py-4 text-base leading-7 outline-none placeholder:text-gray-500"
                />
                <div className="flex items-center gap-3 border-t border-slate-200 bg-slate-50 px-4 py-3">
                  <p className={`min-w-0 flex-1 text-sm leading-5 ${isRecordingTopic ? 'font-medium text-red-600' : 'text-gray-600'}`}>
                    {isRecordingTopic ? '듣고 있습니다. 다시 누르면 인식을 중지합니다.' : '마이크 버튼을 눌러 주제를 말할 수 있어요.'}
                  </p>
                  <button
                    type="button"
                    onClick={handleVoiceTopicInput}
                    className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl text-white shadow-sm transition-colors ${isRecordingTopic ? 'bg-red-500 hover:bg-red-600' : 'bg-primary hover:bg-primary/90'}`}
                    disabled={isGenerating}
                    aria-label={isRecordingTopic ? '음성 인식 중지' : '음성으로 주제 입력'}
                    title={isRecordingTopic ? '음성 인식 중지' : '음성으로 주제 입력'}
                  >
                    {isRecordingTopic ? <Square size={18} fill="currentColor" /> : <Mic size={21} />}
                  </button>
                </div>
              </div>
            </div>

            <Button
              onClick={handleStartInstantScenario}
              disabled={isGenerating}
              className="w-full min-h-14 rounded-xl bg-primary hover:bg-primary/90 mt-6 text-lg font-semibold shadow-sm disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {isGenerating ? '시나리오 생성 중...' : '대화 시작'}
            </Button>
            {instantError && <p className="mt-4 p-4 rounded-xl border border-red-200 bg-red-50 text-base leading-6 font-medium text-red-800" role="alert">{instantError}</p>}
            </div>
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
        <TabsContent value="fixed" className="px-6 pt-4 pb-4 mt-0">
          <div className="grid gap-3">
            {catalogError && <p className="text-sm text-red-600 px-1" role="alert">{catalogError}</p>}
            {generatingScenarioId !== null && <div className="rounded-xl bg-blue-50 p-3 text-center" role="status"><p className="text-sm text-blue-900">선택한 주제를 구성하는 중 · {generationSeconds}초</p><button type="button" onClick={cancelGeneration} className="mt-1 min-h-11 px-4 text-sm font-semibold text-red-600">생성 취소</button></div>}
            {scenarioCatalog.map((scenario) => (
              <Card
                key={scenario.id}
                className="p-5 rounded-3xl border-2 border-gray-100 bg-white shadow-sm hover:border-primary transition-all cursor-pointer"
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
        <TabsContent value="game" className="px-6 pt-4 pb-4 mt-0">
          <div>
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
          {isGenerating && <div className="mt-3 rounded-xl bg-white p-3 text-center" role="status"><p className="text-sm text-gray-800">5단계 이야기와 분기를 만드는 중 · {generationSeconds}초</p><button type="button" onClick={cancelGeneration} className="mt-1 min-h-11 px-4 text-sm font-semibold text-red-600">생성 취소</button></div>}
          {gameError && <p className="mt-3 text-sm text-red-600">{gameError}</p>}
          </div>
        </TabsContent>
      </Tabs>
    </div>
  );
}
