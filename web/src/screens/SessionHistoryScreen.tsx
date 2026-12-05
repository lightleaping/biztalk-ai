import React, { useEffect, useMemo, useState } from 'react';
import { ArrowLeft, Bot, FileText, Play, Share2, Users } from 'lucide-react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { apiClient } from '../lib/api';

interface Props { onBack:()=>void; onViewScript:(id:string)=>void; onReplay:(id:string)=>void; onShare:(id:string)=>void; onReflect:(session:any)=>void; onViewCommunity:()=>void; }

export function SessionHistoryScreen({ onBack, onViewScript, onReplay, onShare, onReflect, onViewCommunity }: Props) {
  const [sessions,setSessions]=useState<any[]>([]); const [loading,setLoading]=useState(true); const [error,setError]=useState('');
  useEffect(()=>{ const id=Number(localStorage.getItem('userId')||'0'); const name=(localStorage.getItem('displayName')||'').trim().toLowerCase(); if(!id||name==='guest'||name==='게스트'){setLoading(false);return;} void apiClient.getUserSessions(id).then(result=>{if(result.data)setSessions(result.data);else setError(result.error||'기록을 불러오지 못했습니다.');setLoading(false);});},[]);
  const completed=sessions.filter(s=>s.isCompleted||s.status==='completed');
  const average=useMemo(()=>completed.length?Math.round(completed.reduce((sum,s)=>sum+Number(s.finalScore??s.score??0),0)/completed.length):0,[completed]);

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="app-page-header"><div className="flex items-center gap-3"><button onClick={onBack} className="app-icon-button -ml-2" aria-label="뒤로"><ArrowLeft size={22}/></button><div className="min-w-0 flex-1"><h2 className="app-page-title">학습 기록</h2><p className="app-page-subtitle">완료한 시나리오와 대화를 확인해요</p></div><button className="app-icon-button" onClick={onViewCommunity} aria-label="커뮤니티"><Users size={20}/></button></div></header>
    <main className="app-page-content space-y-4">
      <Card className="p-5 rounded-3xl border-0 bg-gradient-to-br from-primary to-accent text-white shadow-lg"><p className="text-sm text-white/85">나의 학습 현황</p><div className="mt-4 grid grid-cols-3 divide-x divide-white/20 text-center"><div><p className="text-2xl font-semibold">{sessions.length}</p><p className="mt-1 text-xs text-white/80">전체</p></div><div><p className="text-2xl font-semibold">{completed.length}</p><p className="mt-1 text-xs text-white/80">완료</p></div><div><p className="text-2xl font-semibold">{completed.length?average:'—'}</p><p className="mt-1 text-xs text-white/80">평균 점수</p></div></div></Card>
      {loading&&<p className="text-center py-12">기록을 불러오는 중...</p>}
      {error&&<Card className="p-5 rounded-3xl border-red-100 bg-red-50 text-red-700">{error}</Card>}
      {!loading&&!error&&!sessions.length&&<Card className="p-8 rounded-3xl border-2 border-slate-100 text-center shadow-sm"><div className="mx-auto mb-4 flex h-16 w-16 items-center justify-center rounded-2xl bg-blue-50 text-primary"><FileText size={30}/></div><h3 className="text-xl">아직 학습 기록이 없습니다</h3><p className="mt-2 text-sm leading-6 text-slate-600">첫 시나리오를 완료하면 점수, 대화 내용, 다시 연습과 공유 기능이 여기에 표시됩니다.</p></Card>}
      {sessions.map(s=><Card key={s.id} className="p-5 rounded-3xl border-2 border-slate-100 shadow-sm"><div className="flex justify-between gap-3"><div><h3 className="text-lg font-semibold leading-7">{s.scenarioTitle||`시나리오 #${s.scenarioId}`}</h3><p className="text-sm text-gray-500 mt-1">{new Date(s.createdAt).toLocaleString('ko-KR')} · {s.mode}</p></div><span className={`text-sm h-fit px-3 py-1.5 rounded-full ${s.isCompleted||s.status==='completed'?'bg-green-100 text-green-700':'bg-amber-100 text-amber-700'}`}>{s.status}</span></div>{s.scenarioDescription&&<p className="text-base leading-7 text-gray-600 mt-3">{s.scenarioDescription}</p>}<div className="mt-4 flex gap-3 rounded-2xl bg-slate-50 p-4 text-base"><span>점수 <b>{Math.round(s.finalScore??s.score??0)}</b></span><span>{s.duration?`${Math.ceil(s.duration/60)}분`:'진행 중'}</span></div>{(s.isCompleted||s.status==='completed')&&<Button className="mt-4 min-h-14 w-full rounded-2xl bg-blue-50 text-base font-semibold text-primary hover:bg-blue-100" variant="ghost" onClick={()=>onReflect(s)}><Bot size={20} className="mr-2"/>AI 코치와 대화 복기</Button>}<div className="grid grid-cols-3 gap-2 mt-3"><Button className="min-h-12 rounded-xl text-base" variant="outline" onClick={()=>onReplay(s.id)}><Play size={18} className="mr-1"/>다시</Button><Button className="min-h-12 rounded-xl text-base" variant="outline" onClick={()=>onShare(s.id)}><Share2 size={18} className="mr-1"/>공유</Button><Button className="min-h-12 rounded-xl text-base" variant="outline" onClick={()=>onViewScript(s.id)}><FileText size={18} className="mr-1"/>대화</Button></div></Card>)}
    </main>
  </div>;
}
