import React, { useEffect, useState } from 'react';
import { ArrowLeft, Send, Sparkles } from 'lucide-react';
import { Button } from '../components/ui/button';
import { apiClient } from '../lib/api';

interface Props { onBack: () => void; practiceItem: any; practiceType: 'grammar' | 'vocabulary' | 'pronunciation'; }
interface Message { role: 'assistant' | 'user' | 'feedback'; content: string; }

export function AIPracticeScreen({ onBack, practiceItem, practiceType }: Props) {
  const [sessionId, setSessionId] = useState<number | null>(null);
  const [inputText, setInputText] = useState('');
  const [messages, setMessages] = useState<Message[]>([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const reviewItemId = Number(practiceItem?.reviewItemId || practiceItem?.id || 0);
  const isExample = practiceItem?.id === 'review-example' || practiceItem?.queueId === 0;
  const original = String(practiceItem?.original || practiceItem?.originalText || '');
  const correction = String(practiceItem?.correction || practiceItem?.correctedText || '');

  const requestCoach = async (userResponse: string, currentMessages: Message[]) => {
    const result = await apiClient.reviewChat({
      original, correction, practiceType, userResponse,
      history: currentMessages.filter(message => message.role !== 'feedback').map(message => ({ role: message.role, content: message.content })),
    });
    const data = result.data?.data || result.data;
    if (!result.success || !data?.nextQuestionEn) throw new Error(result.error || 'AI 코치의 응답을 받지 못했습니다.');
    const additions: Message[] = [];
    if (data.feedbackKo) additions.push({ role: 'feedback', content: String(data.feedbackKo) });
    if (data.suggestionEn) additions.push({ role: 'feedback', content: `더 자연스러운 표현: ${data.suggestionEn}` });
    additions.push({ role: 'assistant', content: String(data.nextQuestionEn) });
    return additions;
  };

  useEffect(() => {
    let active = true;
    const start = async () => {
      try {
        if (!isExample) {
          const userId = Number(localStorage.getItem('userId') || '0');
          if (!userId || !reviewItemId) throw new Error('복습 항목 또는 로그인 정보가 없습니다.');
          const session = await apiClient.startReviewSessionV2(userId, practiceType);
          const sessionData = session.data as any;
          if (!session.success || !sessionData?.id) throw new Error(session.error || '복습 세션을 시작하지 못했습니다.');
          if (active) setSessionId(Number(sessionData.id));
        }
        const opening = await requestCoach('', []);
        if (active) setMessages(opening);
      } catch (caught) {
        if (active) setError(caught instanceof Error ? caught.message : 'AI 복습을 시작하지 못했습니다.');
      } finally { if (active) setLoading(false); }
    };
    void start();
    return () => { active = false; };
  }, [practiceType, reviewItemId, isExample]);

  const submit = async () => {
    const answer = inputText.trim();
    if (!answer || submitting) return;
    setSubmitting(true); setError('');
    const withAnswer: Message[] = [...messages, { role: 'user', content: answer }];
    setMessages(withAnswer); setInputText('');
    try {
      const reply = await requestCoach(answer, withAnswer);
      setMessages(current => [...current, ...reply]);
      if (!isExample && sessionId) void apiClient.submitReviewAnswerV2(sessionId, reviewItemId, answer);
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : '답변을 처리하지 못했습니다.');
    } finally { setSubmitting(false); }
  };

  const finish = async () => {
    if (sessionId) await apiClient.completeReviewSessionV2(sessionId);
    onBack();
  };

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="app-page-header">
      <div className="flex items-center gap-3"><button onClick={onBack} className="app-icon-button -ml-2" aria-label="뒤로"><ArrowLeft size={22}/></button><div className="w-10 h-10 rounded-xl bg-gradient-to-br from-accent to-primary text-white flex items-center justify-center"><Sparkles size={20}/></div><div><h2 className="app-page-title">AI 대화 복습</h2><p className="app-page-subtitle">새로운 상황에서 표현을 사용해요</p></div></div>
    </header>
    <main className="flex-1 min-h-0 overflow-y-auto px-5 py-4 space-y-3">
      <div className="rounded-2xl bg-blue-50 px-4 py-3"><p className="text-xs font-semibold text-primary">이번 학습 목표</p><p className="mt-1 text-sm leading-5 text-slate-700">{correction || original}</p></div>
      {loading && <p className="py-8 text-center text-sm text-gray-500">AI 코치가 연습 상황을 만드는 중입니다.</p>}
      {messages.map((message, index) => <div key={index} className={message.role === 'user' ? 'flex justify-end' : 'flex justify-start'}><div className={`max-w-[86%] rounded-2xl px-4 py-3 text-base leading-6 ${message.role === 'user' ? 'bg-primary text-white' : message.role === 'feedback' ? 'border border-amber-200 bg-amber-50 text-amber-900' : 'border border-slate-200 bg-white text-slate-800 shadow-sm'}`}>{message.content}</div></div>)}
      {submitting && <p className="text-sm text-gray-500">AI 코치가 답변을 살펴보는 중입니다.</p>}
      {error && <p className="p-3 rounded-xl bg-red-50 text-red-700 text-sm" role="alert">{error}</p>}
    </main>
    <footer className="p-4 bg-white shadow-[0_-4px_16px_rgba(15,23,42,0.06)] shrink-0" style={{ marginBottom: '5.25rem' }}>
      <div className="flex gap-2"><input value={inputText} onChange={(event) => setInputText(event.target.value)} onKeyDown={(event) => event.key === 'Enter' && void submit()} disabled={loading || submitting || Boolean(error && messages.length === 0)} placeholder="영어로 답변하세요" className="flex-1 h-12 px-4 rounded-xl bg-gray-100 border"/><Button onClick={() => void submit()} disabled={loading || submitting || !inputText.trim()} className="h-12 w-12 p-0"><Send size={19}/></Button></div>
      {messages.some(message => message.role === 'user') && <Button variant="outline" onClick={() => void finish()} className="w-full h-11 mt-3 rounded-xl">복습 마치기</Button>}
    </footer>
  </div>;
}
