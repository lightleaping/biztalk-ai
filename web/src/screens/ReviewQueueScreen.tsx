import React, { useEffect, useMemo, useState } from 'react';
import { Bot, RefreshCw, Volume2 } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Navigation } from '../components/Navigation';
import { apiClient } from '../lib/api';
import type { ReviewQueueDetail } from '../lib/api';

interface Props { onNavigate: (screen: string) => void; onPracticeWithAI?: (item: any, type: string) => void; }

const tabFor = (type: string) => type.includes('PRONUNCIATION') ? 'pronunciation' : type.includes('VOCABULARY') || type.includes('PHRASE') || type.includes('EXPRESSION') ? 'vocabulary' : 'grammar';

export function ReviewQueueScreen({ onNavigate, onPracticeWithAI }: Props) {
  const [items, setItems] = useState<ReviewQueueDetail[]>([]);
  const [activeTab, setActiveTab] = useState('grammar');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [mistakesOnly, setMistakesOnly] = useState(false);

  const load = async () => {
    setLoading(true); setError('');
    const userId = Number(localStorage.getItem('userId') || '0');
    const result = await apiClient.getReviewQueueDetails(userId);
    if (result.success && result.data?.success) setItems(result.data.data || []);
    else setError(result.error || result.data?.error || '복습 항목을 불러오지 못했습니다.');
    setLoading(false);
  };
  useEffect(() => { void load(); }, []);

  const visible = useMemo(() => items.filter(item => tabFor(item.itemType) === activeTab && (!mistakesOnly || item.score < 80)), [items, activeTab, mistakesOnly]);
  const speak = (text: string) => {
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'en-US';
    utterance.rate = 0.9;
    window.speechSynthesis.speak(utterance);
  };

  return <div className="h-full min-h-0 flex flex-col bg-background">
    <header className="px-6 pt-6 pb-4 bg-white border-b shrink-0">
      <div className="flex items-center justify-between"><div><h2>내 복습 큐</h2><p className="text-xs text-gray-600 mt-1">실제 시나리오에서 발견된 표현을 다시 연습해요</p></div><button onClick={() => void load()} className="p-2" aria-label="새로고침"><RefreshCw size={18}/></button></div>
      <div className="grid grid-cols-3 gap-2 mt-4">{[['grammar','문법'],['vocabulary','어휘·표현'],['pronunciation','발음']].map(([key,label]) => <button key={key} onClick={() => setActiveTab(key)} className={`p-2 rounded-xl text-xs border-2 ${activeTab === key ? 'bg-primary text-white border-primary' : 'border-gray-200'}`}>{label}</button>)}</div>
      <button onClick={() => setMistakesOnly(value => !value)} className={`mt-3 px-3 py-2 rounded-lg text-xs ${mistakesOnly ? 'bg-red-500 text-white' : 'bg-gray-100'}`}>80점 미만만 보기</button>
    </header>
    <main className="flex-1 min-h-0 overflow-y-auto px-5 py-4 pb-24 space-y-3">
      {loading && <p className="text-center py-12 text-gray-500">복습 항목을 불러오는 중...</p>}
      {error && <p className="p-3 bg-red-50 text-red-700 rounded-xl text-sm" role="alert">{error}</p>}
      {!loading && !error && visible.length === 0 && <Card className="p-8 text-center"><p>현재 복습할 {activeTab === 'grammar' ? '문법' : activeTab === 'vocabulary' ? '어휘·표현' : '발음'} 항목이 없습니다.</p><p className="text-sm text-gray-500 mt-2">시나리오를 완료하면 개선할 표현이 자동으로 추가됩니다.</p></Card>}
      {visible.map(item => <Card key={item.queueId} className="p-5 rounded-2xl"><div className="flex justify-between gap-3"><span className="text-xs px-2 py-1 bg-gray-100 rounded">{item.itemType.replaceAll('_',' ')}</span><span className="text-xs text-gray-500">서버 복습 항목</span></div><div className="mt-3 p-3 bg-red-50 rounded-xl"><p className="text-xs text-gray-500">내 표현</p><p className="text-sm mt-1">{item.originalText}</p></div><div className="mt-2 p-3 bg-green-50 rounded-xl"><p className="text-xs text-gray-500">추천 표현</p><p className="text-sm mt-1">{item.correctedText}</p></div><p className="text-sm text-gray-700 mt-3">💡 {item.explanation}</p><div className="flex items-center justify-between text-xs text-gray-500 mt-3"><span>점수 {item.score}</span><span>시도 {item.attempts}회</span><span>{item.difficulty}</span></div><div className="grid grid-cols-2 gap-2 mt-4"><Button variant="outline" onClick={() => speak(item.correctedText || item.originalText)}><Volume2 size={16} className="mr-1"/> 듣기</Button><Button onClick={() => onPracticeWithAI?.({ ...item, id: item.reviewItemId, original: item.originalText, correction: item.correctedText }, activeTab)}><Bot size={16} className="mr-1"/> AI 연습</Button></div></Card>)}
    </main>
    <Navigation currentScreen="review" onNavigate={onNavigate}/>
  </div>;
}
