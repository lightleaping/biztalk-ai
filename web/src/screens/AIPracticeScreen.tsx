import React, { useEffect, useState } from 'react';
import { ArrowLeft, Send, Sparkles } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { apiClient } from '../lib/api';

interface Props { onBack: () => void; practiceItem: any; practiceType: 'grammar' | 'vocabulary' | 'pronunciation'; }
interface Attempt { answer: string; correct: boolean; feedback: string; }

export function AIPracticeScreen({ onBack, practiceItem, practiceType }: Props) {
  const [sessionId, setSessionId] = useState<number | null>(null);
  const [inputText, setInputText] = useState('');
  const [attempts, setAttempts] = useState<Attempt[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const reviewItemId = Number(practiceItem?.reviewItemId || practiceItem?.id || 0);
  const original = String(practiceItem?.original || practiceItem?.originalText || '');
  const correction = String(practiceItem?.correction || practiceItem?.correctedText || '');

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId || !reviewItemId) { setError('복습 항목 또는 로그인 정보가 없습니다.'); setLoading(false); return; }
    void apiClient.startReviewSessionV2(userId, practiceType).then((result) => {
      const data = result.data as any;
      if (result.success && data?.id) setSessionId(Number(data.id));
      else setError(result.error || '복습 세션을 시작하지 못했습니다.');
      setLoading(false);
    }).catch(() => { setError('복습 세션을 시작하지 못했습니다.'); setLoading(false); });
  }, [practiceType, reviewItemId]);

  const submit = async () => {
    const answer = inputText.trim();
    if (!answer || !sessionId || submitting) return;
    setSubmitting(true); setError('');
    const result = await apiClient.submitReviewAnswerV2(sessionId, reviewItemId, answer);
    const data = result.data as any;
    if (result.success && data) {
      setAttempts((current) => [...current, { answer, correct: Boolean(data.isCorrect), feedback: String(data.feedback || (data.isCorrect ? '정답으로 처리되었습니다.' : '다시 확인해 보세요.')) }]);
      setInputText('');
    } else setError(result.error || '답안을 채점하지 못했습니다.');
    setSubmitting(false);
  };

  const finish = async () => {
    if (sessionId) await apiClient.completeReviewSessionV2(sessionId);
    onBack();
  };

  return <div className="h-full min-h-0 flex flex-col bg-background">
    <header className="px-6 pt-6 pb-4 bg-gradient-to-r from-purple-500 to-pink-500 text-white shrink-0">
      <div className="flex items-center gap-3"><button onClick={onBack} className="p-2 -ml-2"><ArrowLeft /></button><Sparkles size={20}/><div><h3 className="text-white">AI 복습</h3><p className="text-sm text-white/90">서버 채점 · {practiceType}</p></div></div>
    </header>
    <main className="flex-1 min-h-0 overflow-y-auto p-6 space-y-4">
      <Card className="p-5 rounded-2xl"><p className="text-xs text-gray-500">내 표현</p><p className="mt-1">{original || '저장된 원문 없음'}</p>{correction && <><p className="text-xs text-gray-500 mt-4">추천 표현</p><p className="mt-1 text-green-700">{correction}</p></>}</Card>
      {loading && <p className="text-sm text-gray-500 text-center">복습 세션을 시작하는 중입니다.</p>}
      {error && <p className="p-3 rounded-xl bg-red-50 text-red-700 text-sm" role="alert">{error}</p>}
      {attempts.map((attempt, index) => <div key={index} className="space-y-2"><div className="flex justify-end"><p className="max-w-[85%] p-3 rounded-2xl bg-primary text-white">{attempt.answer}</p></div><div className={`max-w-[85%] p-3 rounded-2xl ${attempt.correct ? 'bg-green-50 text-green-800' : 'bg-orange-50 text-orange-800'}`}><p className="text-xs mb-1">{attempt.correct ? '정답' : '보완 필요'}</p><p className="text-sm">{attempt.feedback}</p></div></div>)}
    </main>
    <footer className="p-4 bg-white border-t shrink-0">
      <div className="flex gap-2"><input value={inputText} onChange={(event) => setInputText(event.target.value)} onKeyDown={(event) => event.key === 'Enter' && void submit()} disabled={!sessionId || submitting} placeholder="답안을 입력하세요" className="flex-1 h-12 px-4 rounded-xl bg-gray-100 border"/><Button onClick={() => void submit()} disabled={!sessionId || !inputText.trim() || submitting} className="h-12 w-12 p-0"><Send size={19}/></Button></div>
      {attempts.length > 0 && <Button variant="outline" onClick={() => void finish()} className="w-full mt-3">복습 세션 완료</Button>}
    </footer>
  </div>;
}
