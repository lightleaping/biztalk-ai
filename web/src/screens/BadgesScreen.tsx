import React, { useEffect, useMemo, useState } from 'react';
import { Award, Loader2, Star } from 'lucide-react';
import { Card } from '../components/ui/card';
import { Navigation } from '../components/Navigation';
import { apiClient, type Badge, type GameScenarioEnding } from '../lib/api';

interface Props { onNavigate: (screen: string) => void; }
const colors: Record<string, string> = { COMMON:'from-slate-400 to-slate-600', UNCOMMON:'from-green-400 to-emerald-600', RARE:'from-blue-400 to-indigo-600', EPIC:'from-purple-500 to-fuchsia-600', LEGENDARY:'from-amber-400 to-orange-600' };

export function BadgesScreen({ onNavigate }: Props) {
  const [badges, setBadges] = useState<Badge[]>([]);
  const [endings, setEndings] = useState<GameScenarioEnding[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setError('로그인 정보가 없습니다.'); setLoading(false); return; }
    void Promise.all([apiClient.getUserBadges(userId), apiClient.getUserEndings(userId)]).then(([b, e]) => {
      setBadges(b.data?.badges || []); setEndings(e.data?.endings || []);
      if (b.error && e.error) setError('성취 기록을 불러오지 못했습니다.');
    }).catch(() => setError('성취 기록을 불러오지 못했습니다.')).finally(() => setLoading(false));
  }, []);
  const groups = useMemo(() => Object.entries(badges.reduce<Record<string, Badge[]>>((a, b) => { (a[b.category] ||= []).push(b); return a; }, {})), [badges]);
  return <div className="h-full min-h-0 flex flex-col bg-background">
    <header className="px-4 sm:px-6 pt-5 pb-4 bg-white border-b"><h2 className="mb-4">엔딩 & 배지</h2><div className="grid grid-cols-2 gap-3"><button onClick={() => onNavigate('endings')} className="p-4 text-left bg-gradient-to-br from-amber-400 to-orange-500 rounded-2xl text-white"><Star/><p className="text-sm mt-2 opacity-90">발견한 엔딩</p><p className="text-xl">{endings.length}</p></button><div className="p-4 bg-gradient-to-br from-primary to-accent rounded-2xl text-white"><Award/><p className="text-sm mt-2 opacity-90">획득 배지</p><p className="text-xl">{badges.length}</p></div></div></header>
    <main className="flex-1 min-h-0 overflow-y-auto px-4 sm:px-6 py-5 pb-24">{loading ? <div className="h-full flex items-center justify-center"><Loader2 className="animate-spin"/></div> : error && !badges.length ? <p className="py-12 text-center text-red-600">{error}</p> : !badges.length ? <Card className="p-8 text-center"><Award className="mx-auto mb-3 text-gray-400" size={40}/><h3>아직 획득한 배지가 없습니다</h3><p className="text-sm text-gray-500 mt-2">시나리오와 복습을 완료하면 실제 활동 기록에 따라 배지가 지급됩니다.</p></Card> : groups.map(([category, items]) => <section key={category} className="mb-7"><h3 className="mb-3">{category}</h3><div className="grid grid-cols-2 sm:grid-cols-3 gap-3">{items.map((b) => <Card key={b.id} className="p-4 rounded-2xl text-center"><div className={`w-16 h-16 mx-auto rounded-full bg-gradient-to-br ${colors[b.rarity] || colors.COMMON} flex items-center justify-center shadow`}><Award className="text-white" size={30}/></div><h4 className="mt-3 text-sm">{b.name}</h4><p className="text-xs text-gray-500 mt-1">{b.description}</p><div className="flex justify-center gap-2 mt-3 text-[11px]"><span className="px-2 py-1 bg-gray-100 rounded">{b.rarity}</span><span className="px-2 py-1 bg-amber-50 text-amber-700 rounded">+{b.points}</span></div>{b.earnedAt && <p className="text-[10px] text-gray-400 mt-2">{new Date(b.earnedAt).toLocaleDateString('ko-KR')}</p>}</Card>)}</div></section>)}</main>
    <Navigation currentScreen="badges" onNavigate={onNavigate}/>
  </div>;
}
