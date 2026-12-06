import React, { useEffect, useMemo, useState } from 'react';
import { Bot, CircleHelp, History, RefreshCw, Volume2 } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { apiClient } from '../lib/api';
import { speakText } from '../lib/text-to-speech';
import type { ReviewQueueDetail } from '../lib/api';

interface Props { onNavigate: (screen: string) => void; onPracticeWithAI?: (item: any, type: string) => void; onReflect?: (session: any) => void; onHelp?: () => void; }

const tabFor = (type: string) => type.includes('PRONUNCIATION') ? 'pronunciation' : type.includes('VOCABULARY') || type.includes('PHRASE') || type.includes('EXPRESSION') ? 'vocabulary' : 'grammar';

export function ReviewQueueScreen({ onNavigate, onPracticeWithAI, onReflect, onHelp }: Props) {
  const [items, setItems] = useState<ReviewQueueDetail[]>([]);
  const [sessions, setSessions] = useState<any[]>([]);
  const [reviewMode, setReviewMode] = useState<'expressions'|'reflection'>('expressions');
  const [showExample, setShowExample] = useState(false);
  const [activeTab, setActiveTab] = useState('grammar');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true); setError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    const displayName = (localStorage.getItem('displayName') || '').trim().toLowerCase();
    const isGuest = displayName === 'guest' || displayName === '게스트';
    if (!userId || isGuest) { setItems([]); setLoading(false); return; }
    const [result, sessionResult] = await Promise.all([apiClient.getReviewQueueDetails(userId), apiClient.getUserSessions(userId)]);
    if (result.success && result.data?.success) setItems(result.data.data || []);
    else setError(result.error || result.data?.error || '복습 항목을 불러오지 못했습니다.');
    if (sessionResult.success && Array.isArray(sessionResult.data)) setSessions(sessionResult.data.filter((session:any) => session.isCompleted || session.status === 'completed'));
    setLoading(false);
  };
  useEffect(() => { void load(); }, []);

  const visible = useMemo(() => items.filter(item => tabFor(item.itemType) === activeTab), [items, activeTab]);
  const speak = async (text: string) => {
    setError('');
    try { await speakText(text, 'en-US'); }
    catch { setError('음성을 재생하지 못했습니다. 기기의 미디어 음량과 음성 서비스를 확인해 주세요.'); }
  };

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="app-page-header">
      <div className="flex items-center justify-between gap-3"><div className="min-w-0"><h2 className="app-page-title">내 복습 큐</h2><p className="app-page-subtitle truncate">표현을 익히고 완료한 대화를 돌아봐요.</p></div><div className="flex shrink-0 gap-2"><button onClick={onHelp} className="app-icon-button" aria-label="복습 도움말"><CircleHelp size={20}/></button><button onClick={() => void load()} className="app-icon-button" aria-label="복습 목록 새로고침"><RefreshCw size={20}/></button></div></div>
    </header>
    <main className="flex-1 min-h-0 overflow-y-auto px-6 py-4 space-y-4" style={{paddingBottom:'8rem'}}>
      <Card className="p-6 rounded-3xl border-0 bg-gradient-to-br from-primary to-accent text-white shadow-lg">
        <div className="flex items-start gap-4"><span className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-white/20">{reviewMode==='expressions'?<Bot size={27}/>:<History size={27}/>}</span><div><h3 className="text-xl font-semibold text-white">{reviewMode==='expressions'?'표현 복습':'대화 복기'}</h3><p className="mt-1 text-sm leading-5 text-white/90">{reviewMode==='expressions'?'교정된 문장을 듣고 AI 대화로 익혀요.':'완료한 업무 대화를 AI 코치와 돌아봐요.'}</p></div></div>
        <div className="mt-5 grid grid-cols-2 gap-2 rounded-2xl bg-white/15 p-1.5"><button onClick={()=>setReviewMode('expressions')} className={`min-h-14 rounded-xl px-3 text-base font-semibold leading-6 ${reviewMode==='expressions'?'bg-white text-primary shadow-sm':'text-white'}`}>표현 복습</button><button onClick={()=>setReviewMode('reflection')} className={`min-h-14 rounded-xl px-3 text-base font-semibold leading-6 ${reviewMode==='reflection'?'bg-white text-primary shadow-sm':'text-white'}`}>대화 복기</button></div>
      </Card>
      {loading && <p className="text-center py-12 text-gray-500">복습 항목을 불러오는 중...</p>}
      {error && <p className="p-3 bg-red-50 text-red-700 rounded-xl text-sm" role="alert">{error}</p>}
      {!loading && reviewMode==='reflection' && sessions.length===0 && <Card className="rounded-2xl border border-slate-200 bg-white px-4 py-4 text-center shadow-sm"><p className="text-sm font-semibold text-slate-800">복기할 대화가 아직 없습니다</p><p className="mt-1 text-xs leading-5 text-slate-600">시나리오를 완료하면 답변 전략과 다음 표현을 돌아볼 수 있어요.</p><button onClick={()=>onNavigate('scenarios')} className="mt-3 min-h-11 w-full rounded-xl bg-primary text-sm font-semibold text-white">첫 연습 시작하기</button></Card>}
      {!loading && reviewMode==='reflection' && sessions.map((session:any)=><Card key={session.id} className="p-5 rounded-3xl border-2 border-slate-100 shadow-sm"><div className="flex items-start gap-3"><span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-blue-50 text-primary"><Bot size={22}/></span><div className="min-w-0"><h3 className="text-base leading-6">{session.scenarioTitle||`시나리오 #${session.scenarioId}`}</h3><p className="mt-1 text-xs text-slate-500">{new Date(session.createdAt).toLocaleString('ko-KR')} · {Math.round(session.finalScore??session.score??0)}점</p></div></div><p className="mt-4 text-sm leading-6 text-slate-600">답변 전략, 상대 반응과 다음에 사용할 표현을 AI 코치와 돌아봅니다.</p><button onClick={()=>onReflect?.(session)} className="mt-4 min-h-12 w-full rounded-2xl bg-primary font-semibold text-white">이 대화 복기하기</button></Card>)}
      {reviewMode==='expressions' && <>
      {items.length>0&&<div className="flex gap-2 overflow-x-auto pb-1" aria-label="복습 종류">{[['grammar','문법'],['vocabulary','어휘·표현'],['pronunciation','발음']].map(([key,label]) => <button key={key} onClick={() => setActiveTab(key)} className={`min-h-12 shrink-0 rounded-xl px-5 text-base font-semibold transition-colors ${activeTab === key ? 'bg-primary text-white' : 'border-2 border-slate-100 bg-white text-slate-600'}`}>{label}</button>)}</div>}
      {!loading && !error && visible.length === 0 && (
        <div className="space-y-3">
          <Card className="rounded-2xl border border-slate-200 bg-white px-4 py-4 text-center shadow-sm">
            <p className="text-sm font-semibold text-slate-800">아직 복습 기록이 없습니다</p><p className="mt-1 text-xs leading-5 text-slate-600">시나리오를 완료하면 교정할 표현이 여기에 모입니다.</p>
            <button onClick={() => onNavigate('scenarios')} className="mt-4 min-h-14 w-full rounded-2xl bg-primary px-5 text-base font-semibold text-white">연습 시작하기</button>
          </Card>
          <button type="button" onClick={()=>setShowExample(value=>!value)} className="min-h-14 w-full rounded-2xl border-2 border-slate-200 bg-white px-5 text-base font-semibold text-primary">{showExample?'예시 접기':'복습 카드 예시 보기'}</button>
          {showExample&&<Card className="p-4 rounded-3xl border-2 border-slate-100 shadow-sm">
            <div className="mb-3"><p className="text-xs font-semibold text-primary">화면 예시</p><h3 className="mt-1 text-base">교정 전후를 비교해요</h3></div>
            <div className="rounded-xl bg-red-50 p-3"><p className="text-xs font-semibold text-red-600">내 표현</p><p className="mt-1 text-sm leading-5">I explained him the delay.</p></div>
            <div className="mt-2 rounded-xl bg-green-50 p-3"><p className="text-xs font-semibold text-green-700">추천 표현</p><p className="mt-1 text-sm leading-5">I explained the delay to him.</p></div>
            <div className="mt-2 rounded-xl bg-blue-50 p-3"><p className="text-xs font-semibold text-primary">문법 설명</p><p className="mt-1 text-xs leading-5 text-slate-700">explain 뒤에는 내용 다음에 <b>to + 사람</b>을 사용해요.</p></div>
            <div className="mt-3 grid grid-cols-2 gap-2"><button type="button" onClick={() => void speak('I explained the delay to him.')} className="flex min-h-14 items-center justify-center gap-2 rounded-xl border-2 border-primary/30 px-3 text-base font-semibold text-primary"><Volume2 size={20}/>듣기</button><button type="button" onClick={() => onPracticeWithAI?.({ id: 'review-example', queueId: 0, reviewItemId: 0, original: 'I explained him the delay.', correction: 'I explained the delay to him.', correctedText: 'I explained the delay to him.', explanation: 'explain 뒤에는 내용 뒤에 to + 사람을 사용합니다.', itemType: 'GRAMMAR_CORRECTION' }, 'grammar')} className="flex min-h-14 items-center justify-center gap-2 rounded-xl bg-primary px-3 text-base font-semibold text-white"><Bot size={20}/>AI 대화 연습</button></div>
          </Card>}
        </div>
      )}
      {visible.map(item => <Card key={item.queueId} className="p-5 rounded-3xl border-2 border-slate-100 shadow-sm"><div className="flex justify-between gap-3"><span className="text-xs px-2 py-1 bg-blue-50 text-primary rounded-lg">{item.itemType.replaceAll('_',' ')}</span><span className="text-xs text-gray-500">복습 항목</span></div><div className="mt-4 p-4 bg-red-50 rounded-2xl"><p className="text-xs font-semibold text-red-600">내 표현</p><p className="text-base mt-1">{item.originalText}</p></div><div className="mt-3 p-4 bg-green-50 rounded-2xl"><p className="text-xs font-semibold text-green-700">추천 표현</p><p className="text-base mt-1">{item.correctedText}</p></div><div className="mt-3 rounded-2xl bg-blue-50 p-4"><p className="text-xs font-semibold text-primary">설명</p><p className="text-sm leading-6 text-gray-700 mt-1">{item.explanation}</p></div><div className="flex items-center justify-between text-xs text-gray-500 mt-3"><span>점수 {item.score}</span><span>시도 {item.attempts}회</span><span>{item.difficulty}</span></div><div className="grid grid-cols-2 gap-3 mt-4"><Button className="min-h-12 rounded-xl" variant="outline" onClick={() => speak(item.correctedText || item.originalText)}><Volume2 size={18} className="mr-2"/>듣기</Button><Button className="min-h-12 rounded-xl" onClick={() => onPracticeWithAI?.({ ...item, id: item.reviewItemId, original: item.originalText, correction: item.correctedText }, activeTab)}><Bot size={18} className="mr-2"/>AI 연습</Button></div></Card>)}
      </>}
    </main>
  </div>;
}
