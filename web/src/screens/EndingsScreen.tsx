import React, { useEffect, useMemo, useState } from 'react';
import { Card } from '../components/ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/ui/tabs';
import { ArrowLeft, Loader2, Trophy } from 'lucide-react';
import { apiClient, type GameScenarioEnding } from '../lib/api';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '../components/ui/dialog';

interface Props { onBack: () => void; }
const endingGroup = (value = '') => {
  const type = value.toLowerCase();
  if (type.includes('negative') || type.includes('bad') || type.includes('failure')) return 'negative';
  if (type.includes('neutral')) return 'neutral';
  return 'positive';
};

export function EndingsScreen({ onBack }: Props) {
  const [tab, setTab] = useState('positive');
  const [endings, setEndings] = useState<GameScenarioEnding[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selected, setSelected] = useState<GameScenarioEnding | null>(null);

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    const displayName = (localStorage.getItem('displayName') || '').trim().toLowerCase();
    if (!userId || displayName === 'guest' || displayName === '게스트') { setLoading(false); return; }
    void apiClient.getUserEndings(userId).then((r) => {
      setEndings(r.data?.endings || []);
      if (r.error) setError(r.error);
    }).catch(() => setError('엔딩 기록을 불러오지 못했습니다.')).finally(() => setLoading(false));
  }, []);

  const groups = useMemo(() => ({
    positive: endings.filter((e) => endingGroup(e.endingType) === 'positive'),
    neutral: endings.filter((e) => endingGroup(e.endingType) === 'neutral'),
    negative: endings.filter((e) => endingGroup(e.endingType) === 'negative'),
  }), [endings]);

  const list = (items: GameScenarioEnding[], tone: string) => <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
    {items.map((e) => <button key={e.id} type="button" onClick={() => setSelected(e)} className="text-left rounded-3xl focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-primary/30" aria-label={`${e.endingTitle} 엔딩 상세 보기`}><Card className={`h-full p-5 rounded-3xl border-2 ${tone}`}><div className="flex gap-4"><div className="w-14 h-14 shrink-0 rounded-2xl bg-white shadow flex items-center justify-center text-2xl">🏆</div><div className="min-w-0"><h4 className="text-lg font-semibold leading-6">{e.endingTitle}</h4><p className="text-base leading-6 text-gray-700 mt-2 line-clamp-4">{e.endingDescription}</p><div className="flex flex-wrap gap-2 mt-4 text-sm"><span className="px-3 py-1.5 bg-white rounded-xl">점수 {e.finalScore}</span><span className="px-3 py-1.5 bg-white rounded-xl">상세 보기</span></div></div></div></Card></button>)}
    {!items.length && <p className="col-span-full py-12 text-center text-base leading-6 text-gray-500">이 유형의 엔딩을 아직 발견하지 못했습니다.</p>}
  </div>;

  return <div className="h-full min-h-0 flex flex-col bg-slate-50">
    <header className="app-page-header"><div className="flex items-center gap-3"><button onClick={onBack} className="app-icon-button -ml-2 text-slate-700" aria-label="뒤로"><ArrowLeft size={22}/></button><div><h2 className="app-page-title">엔딩 도감</h2><p className="app-page-subtitle">내 선택으로 발견한 이야기의 결말이에요</p></div></div><div className="mt-4 flex items-center justify-between p-4 bg-gradient-to-br from-amber-400 to-orange-500 rounded-2xl text-white shadow-sm"><div className="flex gap-3 items-center"><Trophy size={22}/><div><p className="text-sm text-white/90">발견한 엔딩</p><p className="text-2xl font-semibold">{endings.length}</p></div></div><span className="text-3xl">📖</span></div></header>
    {loading ? <div className="flex-1 flex items-center justify-center"><Loader2 className="animate-spin"/></div> : error && !endings.length ? <div className="flex-1 flex items-center justify-center p-6 text-sm text-red-600">{error}</div> : <Tabs value={tab} onValueChange={setTab} className="flex-1 min-h-0 flex flex-col"><TabsList className="grid h-auto grid-cols-3 gap-2 mx-6 mt-4 rounded-2xl bg-white p-1.5 border-2 border-slate-100"><TabsTrigger className="min-h-11 rounded-xl text-sm font-semibold" value="positive">긍정 ({groups.positive.length})</TabsTrigger><TabsTrigger className="min-h-11 rounded-xl text-sm font-semibold" value="neutral">중립 ({groups.neutral.length})</TabsTrigger><TabsTrigger className="min-h-11 rounded-xl text-sm font-semibold" value="negative">아쉬움 ({groups.negative.length})</TabsTrigger></TabsList><TabsContent value="positive" className="flex-1 overflow-y-auto px-6 py-4 pb-28">{list(groups.positive, 'border-green-200 bg-green-50')}</TabsContent><TabsContent value="neutral" className="flex-1 overflow-y-auto px-6 py-4 pb-28">{list(groups.neutral, 'border-amber-200 bg-amber-50')}</TabsContent><TabsContent value="negative" className="flex-1 overflow-y-auto px-6 py-4 pb-28">{list(groups.negative, 'border-red-200 bg-red-50')}</TabsContent></Tabs>}
    <Dialog open={Boolean(selected)} onOpenChange={(open) => !open && setSelected(null)}><DialogContent className="max-w-sm rounded-3xl border-2 border-orange-100"><DialogHeader><div className="mb-2 flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-amber-400 to-orange-500 text-white"><Trophy/></div><DialogTitle>{selected?.endingTitle}</DialogTitle><DialogDescription>발견한 스토리 엔딩의 상세 기록입니다.</DialogDescription></DialogHeader>{selected && <div className="space-y-3"><div className="rounded-2xl bg-orange-50 p-4"><p className="text-sm leading-6 text-gray-700">{selected.endingDescription}</p></div><div className="grid grid-cols-2 gap-2"><div className="rounded-2xl bg-amber-50 p-3"><p className="text-xs text-gray-500">최종 점수</p><p className="font-semibold text-orange-700">{selected.finalScore}점</p></div><div className="rounded-2xl bg-orange-50 p-3"><p className="text-xs text-gray-500">엔딩 유형</p><p className="font-semibold text-orange-700">{endingGroup(selected.endingType) === 'positive' ? '긍정' : endingGroup(selected.endingType) === 'neutral' ? '중립' : '아쉬움'}</p></div></div><p className="text-xs text-gray-500">닫으면 현재 탭과 목록 위치로 돌아갑니다.</p></div>}</DialogContent></Dialog>
  </div>;
}
