import React from 'react';
import { Button } from '../components/ui/button';
import { Star, CheckCircle2, XCircle, ArrowRight, ArrowLeft, MessageCircle, Clock3, Share2, ChevronLeft, ChevronRight } from 'lucide-react';
import type { LearningReviewItem } from './ConversationScreen';

interface EndingRevealScreenProps {
  onContinue: () => void;
  isSuccess: boolean;
  endingTitle: string;
  endingDescription: string;
  starRating: number; // 1-5
  score?: number;
  interactionCount?: number;
  playTime?: number;
  onShare?: () => Promise<string>;
  onReflect?: () => void;
  learningReview?: LearningReviewItem[];
}

export function EndingRevealScreen({ 
  onContinue, 
  isSuccess, 
  endingTitle, 
  endingDescription,
  starRating,
  score,
  interactionCount,
  playTime,
  onShare,
  onReflect,
  learningReview = [],
}: EndingRevealScreenProps) {
  const [sharing, setSharing] = React.useState(false);
  const [shareMessage, setShareMessage] = React.useState('');
  const [showReview, setShowReview] = React.useState(false);
  const [reviewIndex, setReviewIndex] = React.useState(0);
  const sortedReview = React.useMemo(() => [...learningReview].sort((a, b) => a.stageNumber - b.stageNumber), [learningReview]);
  const currentReview = sortedReview[reviewIndex];
  const share = async () => {
    if (!onShare || sharing) return;
    setSharing(true);
    setShareMessage(await onShare());
    setSharing(false);
  };
  if (showReview && currentReview) {
    const label = currentReview.quality === 'best' ? '적합' : currentReview.quality === 'acceptable' ? '부분 적합' : '개선 필요';
    const color = currentReview.quality === 'best' ? 'bg-emerald-50 text-emerald-700' : currentReview.quality === 'acceptable' ? 'bg-amber-50 text-amber-700' : 'bg-rose-50 text-rose-700';
    return (
      <div className="flex h-full w-full flex-col bg-slate-50">
        <header className="app-page-header app-page-header--gradient ending-page-header shrink-0">
          <div className="mx-auto flex max-w-2xl items-center gap-3">
            <button type="button" className="app-icon-button" onClick={() => setShowReview(false)} aria-label="완료 화면으로 돌아가기"><ArrowLeft size={20} /></button>
            <div className="min-w-0 flex-1"><h2 className="app-page-title text-white">선택 결과 복기</h2><p className="app-page-subtitle">{reviewIndex + 1} / {sortedReview.length} · 선택의 근거와 더 좋은 표현을 확인해요.</p></div>
          </div>
        </header>
        <main className="ending-review-main mx-auto min-h-0 w-full max-w-2xl flex-1 overflow-y-auto px-5 py-4">
          <article className="ending-review-card rounded-3xl border border-slate-100 bg-white p-5 shadow-sm">
            <div className="ending-review-choice min-w-0">
              <div className="flex items-start justify-between gap-3"><p className="break-words text-sm font-semibold text-primary">{currentReview.stageNumber}단계 · {currentReview.stageTitle}</p><span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold ${color}`}>{label} · {currentReview.score}점</span></div>
              <p className="mt-4 whitespace-pre-wrap break-words rounded-2xl bg-slate-50 p-4 text-base font-medium leading-7 text-slate-900">“{currentReview.selectedText}”</p>
            </div>
            <div className="ending-review-feedback min-w-0">
              <p className="whitespace-pre-wrap break-words rounded-2xl bg-slate-50 p-4 text-sm leading-6 text-slate-700"><b>판정 근거</b><br />{currentReview.rationaleKo}</p>
              {currentReview.betterExpression && currentReview.betterExpression !== currentReview.selectedText && <div className="mt-3 rounded-2xl bg-blue-50 p-4"><p className="text-xs font-semibold text-primary">더 좋은 영어 표현</p><p className="mt-1 whitespace-pre-wrap break-words text-sm leading-6 text-slate-800">{currentReview.betterExpression}</p></div>}
            </div>
          </article>
        </main>
        <footer className="shrink-0 border-t border-slate-200 bg-white px-5 py-3 landscape:px-7">
          <div className="mx-auto grid max-w-2xl grid-cols-2 gap-3 landscape:max-w-none"><Button variant="outline" disabled={reviewIndex === 0} onClick={() => setReviewIndex(index => Math.max(0, index - 1))} className="h-12 rounded-2xl"><ChevronLeft size={18} className="mr-1" />이전 선택</Button><Button onClick={() => reviewIndex === sortedReview.length - 1 ? setShowReview(false) : setReviewIndex(index => index + 1)} className="h-12 rounded-2xl">{reviewIndex === sortedReview.length - 1 ? '완료 화면으로' : '다음 선택'}{reviewIndex < sortedReview.length - 1 && <ChevronRight size={18} className="ml-1" />}</Button></div>
        </footer>
      </div>
    );
  }
  return (
    <div className="flex h-full w-full flex-col bg-slate-50">
      <header className="app-page-header app-page-header--gradient ending-page-header shrink-0">
        <div className="mx-auto flex max-w-xl items-center gap-3">
            <div className="shrink-0">
              {isSuccess ? (
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-white/20 text-white backdrop-blur-sm">
                  <CheckCircle2 size={24} />
                </div>
              ) : (
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-white/20 text-white backdrop-blur-sm">
                  <XCircle size={24} />
                </div>
              )}
            </div>
            <div className="min-w-0 flex-1">
              <h2 className="app-page-title text-white">{isSuccess ? '연습 완료' : '연습 결과'}</h2>
              <p className="app-page-subtitle">선택 결과와 관계 변화를 차례로 확인해요.</p>
            </div>
        </div>
      </header>

      <main className="ending-result-main mx-auto min-h-0 w-full max-w-xl flex-1 overflow-y-auto px-5 py-5 pb-28">
        <div className="ending-result-layout">
          <section className="ending-result-summary rounded-3xl border border-slate-100 bg-white p-5 shadow-sm">
            <div className="flex items-start justify-between gap-4">
              <div className="min-w-0"><span className={`inline-flex rounded-full px-3 py-1 text-xs font-semibold ${isSuccess ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}`}>{isSuccess ? '완료' : '다시 도전 가능'}</span><h3 className="mt-3 break-words text-xl font-bold leading-8 text-slate-900">{endingTitle}</h3></div>
              <div className="shrink-0 text-right"><p className="text-sm text-slate-500">평균 점수</p><p className="mt-1 text-3xl font-bold text-primary">{Math.round(score ?? 0)}<span className="ml-0.5 text-base">점</span></p></div>
            </div>
            <p className="mt-3 whitespace-pre-wrap break-words text-base leading-7 text-slate-600">{endingDescription}</p>
            <div className="mt-4 flex items-center gap-1" aria-label={`별점 ${starRating}점`}>{[...Array(5)].map((_, i) => <Star key={i} size={20} fill={i < starRating ? '#fbbf24' : 'none'} stroke={i < starRating ? '#f59e0b' : '#cbd5e1'} />)}</div>
          </section>

          <div className="ending-result-side min-w-0">
          <div className="ending-result-stats mt-4 grid grid-cols-2 gap-3">
            <div className="rounded-3xl border border-slate-100 bg-white px-4 py-4 shadow-sm">
              <MessageCircle size={20} className="mx-auto mb-2 text-primary" />
              <p className="text-center text-sm text-slate-500">완료한 대화</p>
              <p className="mt-1 text-center text-xl font-bold text-slate-900">{interactionCount ?? 0}회</p>
            </div>
            <div className="rounded-3xl border border-slate-100 bg-white px-4 py-4 shadow-sm">
              <Clock3 size={20} className="mx-auto mb-2 text-primary" />
              <p className="text-center text-sm text-slate-500">연습 시간</p>
              <p className="mt-1 text-center text-xl font-bold text-slate-900">{Math.max(1, Math.ceil((playTime ?? 0) / 60))}분</p>
            </div>
          </div>

          {learningReview.length > 0 && (
            <section className="mt-3 rounded-3xl border border-slate-100 bg-white px-4 py-3 shadow-sm">
              <button type="button" onClick={() => setShowReview(true)} className="flex min-h-12 w-full items-center justify-between gap-4 text-left">
                <div><h3 className="text-lg font-bold text-slate-900">선택 결과 복기</h3><p className="mt-1 text-sm text-slate-500">{sortedReview.length}개 선택의 근거와 개선 표현 보기</p></div>
                <span className="rounded-full bg-blue-50 px-3 py-1.5 text-sm font-semibold text-primary">보기</span>
              </button>
            </section>
          )}

          {onShare && <Button variant="outline" onClick={() => void share()} disabled={sharing} className="mt-4 h-11 w-full rounded-2xl">
            <Share2 size={17} className="mr-2" />{sharing ? '공유 중...' : '이 연습 주제를 커뮤니티에 공유'}
          </Button>}
          {shareMessage && <p className="ending-share-message mt-2 text-center text-xs text-slate-600" role="status">{shareMessage}</p>}
          {onReflect && <Button variant="outline" onClick={onReflect} className="mt-2 h-11 w-full rounded-2xl border-primary/30 text-primary">
            <MessageCircle size={17} className="mr-2"/>AI 코치와 이 대화 복기
          </Button>}
          <Button onClick={onContinue} className={`${onShare ? 'mt-3' : 'mt-5'} h-14 w-full rounded-2xl bg-primary text-base font-semibold text-white shadow-md hover:bg-primary/90`}>
            <span>캐릭터 관계 확인</span>
            <ArrowRight size={18} className="ml-2" />
          </Button>
          </div>
        </div>
      </main>
    </div>
  );
}
