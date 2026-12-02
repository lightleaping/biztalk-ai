import React, { useEffect, useMemo, useState } from 'react';
import { Card } from '../components/ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/ui/tabs';
import { ArrowLeft, Loader2, Trophy } from 'lucide-react';
import { apiClient, type GameScenarioEnding } from '../lib/api';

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

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setError('로그인 정보가 없습니다.'); setLoading(false); return; }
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

  const list = (items: GameScenarioEnding[], tone: string) => <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
    {items.map((e) => <Card key={e.id} className={`p-5 rounded-2xl border-2 ${tone}`}><div className="flex gap-4"><div className="w-12 h-12 shrink-0 rounded-full bg-white shadow flex items-center justify-center text-2xl">🏆</div><div className="min-w-0"><h4>{e.endingTitle}</h4><p className="text-sm text-gray-600 mt-1">{e.endingDescription}</p><div className="flex flex-wrap gap-2 mt-3 text-xs"><span className="px-2 py-1 bg-white rounded">점수 {e.finalScore}</span><span className="px-2 py-1 bg-white rounded">{e.scenarioId}</span></div></div></div></Card>)}
    {!items.length && <p className="col-span-full py-12 text-center text-gray-500">이 유형의 엔딩을 아직 발견하지 못했습니다.</p>}
  </div>;

  return <div className="h-full min-h-0 flex flex-col bg-background">
    <header className="px-4 sm:px-6 pt-5 pb-4 bg-white border-b"><div className="flex items-center gap-3 mb-4"><button onClick={onBack} className="p-2 -ml-2" aria-label="뒤로"><ArrowLeft size={24}/></button><h2>엔딩 도감</h2></div><div className="flex items-center justify-between p-4 bg-gradient-to-r from-primary to-accent rounded-2xl text-white"><div className="flex gap-3 items-center"><Trophy/><div><p className="text-sm opacity-90">발견한 엔딩</p><p className="text-2xl">{endings.length}</p></div></div><span className="text-4xl">📖</span></div></header>
    {loading ? <div className="flex-1 flex items-center justify-center"><Loader2 className="animate-spin"/></div> : error && !endings.length ? <div className="flex-1 flex items-center justify-center p-6 text-red-600">{error}</div> : <Tabs value={tab} onValueChange={setTab} className="flex-1 min-h-0 flex flex-col"><TabsList className="grid grid-cols-3 mx-4 sm:mx-6 mt-4"><TabsTrigger value="positive">긍정 ({groups.positive.length})</TabsTrigger><TabsTrigger value="neutral">중립 ({groups.neutral.length})</TabsTrigger><TabsTrigger value="negative">아쉬움 ({groups.negative.length})</TabsTrigger></TabsList><TabsContent value="positive" className="flex-1 overflow-y-auto px-4 sm:px-6 py-4">{list(groups.positive, 'border-green-200 bg-green-50')}</TabsContent><TabsContent value="neutral" className="flex-1 overflow-y-auto px-4 sm:px-6 py-4">{list(groups.neutral, 'border-amber-200 bg-amber-50')}</TabsContent><TabsContent value="negative" className="flex-1 overflow-y-auto px-4 sm:px-6 py-4">{list(groups.negative, 'border-red-200 bg-red-50')}</TabsContent></Tabs>}
  </div>;
}
