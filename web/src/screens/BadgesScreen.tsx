import React, { useEffect, useMemo, useState } from 'react';
import { ArrowLeft, Award, CheckCircle2, Loader2, Lock, Star } from 'lucide-react';
import { Card } from '../components/ui/card';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '../components/ui/dialog';
import { apiClient, type Badge, type GameScenarioEnding } from '../lib/api';

interface Props { onNavigate: (screen: string) => void; catalogOpen?: boolean; onCatalogOpenChange?: (open: boolean) => void; }
const colors: Record<string, string> = { COMMON:'from-slate-400 to-slate-600', UNCOMMON:'from-green-400 to-emerald-600', RARE:'from-blue-400 to-indigo-600', EPIC:'from-purple-500 to-fuchsia-600', LEGENDARY:'from-amber-400 to-orange-600' };
const categoryLabels: Record<string, string> = { ACHIEVEMENT:'성과', SKILL:'기술', SOCIAL:'관계', SPECIAL:'특별', MILESTONE:'학습 기록' };
const rarityLabels: Record<string, string> = { COMMON:'일반', UNCOMMON:'고급', RARE:'희귀', EPIC:'영웅', LEGENDARY:'전설' };
const badgeKorean: Record<string, [string, string]> = {
  'First Steps':['첫걸음','첫 시나리오를 완료했어요.'], 'Grammar Master':['문법 마스터','문법 점수 90점 이상을 5회 달성했어요.'],
  'Politeness Expert':['정중함 전문가','정중함 점수 85점 이상을 10회 달성했어요.'], 'Perfect Score':['완벽한 점수','시나리오에서 100점을 달성했어요.'],
  'Streak Master':['꾸준한 학습자','7일 연속으로 학습했어요.'], 'Character Friend':['캐릭터의 친구','캐릭터 호감도 80% 이상을 달성했어요.'],
  'Social Butterfly':['관계의 달인','캐릭터 호감도 90% 이상을 달성했어요.'], 'Key Phrase Master':['핵심 표현 마스터','한 시나리오에서 핵심 표현 5개를 사용했어요.'],
  'Voice Champion':['음성 연습 챔피언','음성 입력을 10회 사용했어요.'], 'Daily Learner':['매일 학습자','7일 연속으로 시나리오를 완료했어요.'],
  'Scenario Master':['시나리오 마스터','시나리오를 50회 완료했어요.'], 'Review Champion':['복습 챔피언','복습 항목을 100개 완료했어요.'],
  'Ending Collector':['엔딩 수집가','서로 다른 엔딩 10개를 발견했어요.']
};
const badgeName = (badge: Badge) => badgeKorean[badge.name]?.[0] || badge.name;
const badgeDescription = (badge: Badge) => badgeKorean[badge.name]?.[1] || badge.description;

function criteriaLabel(raw?: string) {
  if (!raw) return '앱에서 관련 활동을 완료하면 획득할 수 있습니다.';
  try {
    const value = JSON.parse(raw); const count = Number(value.count || value.sessions || 1); const threshold = Number(value.score || value.likability || value.threshold || 0);
    const labels: Record<string, string> = { scenario_completion:`시나리오 ${count}회 완료`, completion:`시나리오 ${count}회 완료`, likability_achievement:`캐릭터 호감도 ${threshold}% 달성`, likability:`캐릭터 호감도 ${threshold}% 달성`, key_phrase_usage:`한 시나리오에서 핵심 표현 ${count}개 사용`, voice_input_usage:`음성 입력 ${count}회 사용`, score_achievement:`시나리오 점수 ${threshold}점 달성`, perfect_score:`시나리오 점수 ${threshold || 100}점 달성`, streak_achievement:`${Number(value.streak || count)}일 연속 학습`, review_completion:`복습 ${count}회 완료`, ending_unlock:`엔딩 ${count}개 발견`, grammar_score:`문법 ${threshold}점 이상 ${count}회 달성` };
    return labels[String(value.type)] || '관련 학습 활동을 완료하면 획득할 수 있습니다.';
  } catch { return '관련 학습 활동을 완료하면 획득할 수 있습니다.'; }
}

export function BadgesScreen({ onNavigate, catalogOpen, onCatalogOpenChange }: Props) {
  const [badges, setBadges] = useState<Badge[]>([]); const [endings, setEndings] = useState<GameScenarioEnding[]>([]); const [selected, setSelected] = useState<Badge | null>(null); const [loading, setLoading] = useState(true); const [error, setError] = useState(''); const [internalCatalogOpen, setInternalCatalogOpen] = useState(false);
  const showCatalog = catalogOpen ?? internalCatalogOpen;
  const setShowCatalog = (open: boolean) => { setInternalCatalogOpen(open); onCatalogOpenChange?.(open); };
  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setLoading(false); return; }
    void Promise.all([apiClient.getBadgeCatalog(userId), apiClient.getUserEndings(userId)])
      .then(([b, e]) => {
        setBadges((b.data?.badges || []).map((badge) => ({ ...badge, name: badgeName(badge), description: badgeDescription(badge) })));
        setEndings(e.data?.endings || []);
        if (b.error && e.error) setError('성취 기록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.');
      })
      .catch(() => setError('성취 기록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.'))
      .finally(() => setLoading(false));
  }, []);
  const earnedCount = badges.filter(b => b.earned).length;
  const groups = useMemo(() => Object.entries(badges.reduce<Record<string, Badge[]>>((a,b) => { (a[b.category] ||= []).push(b); return a; }, {})), [badges]);
  const badgeDialog = <Dialog open={Boolean(selected)} onOpenChange={open => !open && setSelected(null)}><DialogContent className="max-w-sm rounded-3xl"><DialogHeader><DialogTitle className="flex items-center gap-2">{selected?.earned ? <CheckCircle2 className="text-green-600"/> : <Lock className="text-gray-500"/>}{selected?.name}</DialogTitle><DialogDescription>{selected?.description}</DialogDescription></DialogHeader>{selected && <div className="space-y-3 text-base"><div className="rounded-2xl bg-blue-50 p-4"><p className="mb-1 text-sm font-semibold text-primary">획득 조건</p><p className="leading-6">{criteriaLabel(selected.criteria)}</p></div><div className="grid grid-cols-2 gap-2"><div className="rounded-2xl bg-amber-50 p-3"><p className="text-sm text-gray-500">보상</p><p className="font-semibold">{selected.points} 포인트</p></div><div className="rounded-2xl bg-slate-50 p-3"><p className="text-sm text-gray-500">등급</p><p className="font-semibold">{rarityLabels[selected.rarity]}</p></div></div><div className={`rounded-2xl p-3 ${selected.earned ? 'bg-green-50 text-green-800' : 'bg-gray-100 text-gray-700'}`}>{selected.earned ? '획득 완료' : '아직 획득하지 못했습니다.'}</div></div>}</DialogContent></Dialog>;
  if (showCatalog) return <div className="flex h-full min-h-0 flex-col bg-slate-50"><header className="app-page-header"><div className="flex items-center gap-3"><button onClick={() => setShowCatalog(false)} className="app-icon-button -ml-2 text-slate-700" aria-label="성취 현황으로 돌아가기"><ArrowLeft size={22}/></button><div><h2 className="app-page-title">획득 배지</h2><p className="app-page-subtitle">배지 조건과 내 진행 상태를 확인해요.</p></div></div></header><main className="min-h-0 flex-1 overflow-y-auto px-5 py-4 pb-28">{loading ? <div className="flex py-12 justify-center"><Loader2 className="animate-spin text-primary"/></div> : groups.length === 0 ? <Card className="rounded-3xl border-slate-100 p-5 text-center"><Award className="mx-auto text-primary"/><p className="mt-3 font-semibold">아직 획득한 배지가 없습니다</p><p className="mt-2 text-sm leading-5 text-slate-600">시나리오 연습과 복습을 완료하면 배지가 여기에 표시됩니다.</p></Card> : groups.map(([category,items]) => <section key={category} className="mb-5"><h3 className="mb-3 text-lg font-semibold">{categoryLabels[category] || category}</h3><div className="grid grid-cols-2 gap-3">{items.map(badge => <button key={badge.id} onClick={() => setSelected(badge)} className="min-w-0 text-left"><Card className={`h-full rounded-2xl border p-4 shadow-sm ${badge.earned ? 'border-blue-100 bg-white' : 'border-slate-200 bg-white'}`}><div className="flex items-start gap-3"><div className={`relative flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br ${badge.earned ? colors[badge.rarity] || colors.COMMON : 'from-slate-300 to-slate-400'}`}><Award className="text-white" size={23}/>{!badge.earned && <Lock size={12} className="absolute -bottom-1 -right-1 rounded-full bg-white p-0.5 text-slate-500"/>}</div><div className="min-w-0"><h4 className="text-base font-semibold leading-5">{badge.name}</h4><p className="mt-1 text-sm text-slate-500">{badge.earned ? '획득 완료' : '미획득'}</p></div></div><p className="mt-3 line-clamp-2 text-sm leading-5 text-slate-600">{badge.description}</p></Card></button>)}</div></section>)}</main>{badgeDialog}</div>;
  return <div className="flex h-full min-h-0 flex-col bg-slate-50"><header className="app-page-header"><h2 className="app-page-title">성취 현황</h2><p className="app-page-subtitle">학습으로 쌓은 엔딩과 배지를 확인해요.</p></header><main className="min-h-0 flex-1 overflow-y-auto px-5 py-4 pb-32"><div className="mb-4 grid grid-cols-2 gap-3"><button onClick={() => onNavigate('endings')} className="rounded-3xl bg-gradient-to-br from-amber-400 to-orange-500 p-4 text-left text-white shadow-sm"><Star size={24}/><p className="mt-3 text-base font-semibold">발견한 엔딩</p><p className="mt-1 text-2xl font-bold">{endings.length}개</p><span className="mt-2 block text-sm text-white/90">엔딩 도감 보기</span></button><button onClick={() => setShowCatalog(true)} className="rounded-3xl bg-gradient-to-br from-primary to-accent p-4 text-left text-white shadow-sm"><Award size={24}/><p className="mt-3 text-base font-semibold">획득 배지</p><p className="mt-1 text-2xl font-bold">{earnedCount}개</p><span className="mt-2 block text-sm text-white/90">전체 배지 보기</span></button></div><Card className="rounded-3xl border-0 bg-white p-5 shadow-sm"><p className="text-sm font-semibold text-primary">나의 성취</p><h3 className="mt-2 text-lg font-semibold">{earnedCount || endings.length ? '학습 기록이 차곡차곡 쌓이고 있어요' : '첫 성취를 시작해 보세요'}</h3><p className="mt-2 text-base leading-6 text-slate-600">{earnedCount ? `배지 ${earnedCount}개를 획득했습니다. 다음 조건도 확인해 보세요.` : '시나리오를 완료하면 점수·복습·호감도 활동이 기록됩니다.'}</p><div className="mt-4 grid grid-cols-2 gap-3"><div className="rounded-2xl bg-amber-50 p-3"><p className="text-sm text-slate-600">스토리 발견</p><p className="mt-1 text-lg font-semibold text-amber-700">{endings.length}개</p></div><div className="rounded-2xl bg-blue-50 p-3"><p className="text-sm text-slate-600">배지 획득</p><p className="mt-1 text-lg font-semibold text-primary">{earnedCount}개</p></div></div><button onClick={() => onNavigate('scenarios')} className="mt-4 min-h-14 w-full rounded-2xl bg-primary px-4 text-base font-semibold text-white">다음 연습 시작하기</button></Card></main>{badgeDialog}</div>;
}
