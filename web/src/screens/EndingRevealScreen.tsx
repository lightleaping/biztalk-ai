import React from 'react';
import { Button } from '../components/ui/button';
import { Star, CheckCircle2, XCircle, ArrowRight, MessageCircle, Clock3, BarChart3, Share2 } from 'lucide-react';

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
}: EndingRevealScreenProps) {
  const [sharing, setSharing] = React.useState(false);
  const [shareMessage, setShareMessage] = React.useState('');
  const share = async () => {
    if (!onShare || sharing) return;
    setSharing(true);
    setShareMessage(await onShare());
    setSharing(false);
  };
  return (
    <div className="w-full h-full overflow-y-auto bg-gradient-to-b from-slate-50 to-blue-50/60 px-4 py-5 sm:px-6">
      <div className="mx-auto flex min-h-full max-w-xl items-center justify-center">
        <section className="w-full rounded-[28px] border border-white/80 bg-white/95 p-5 shadow-[0_12px_40px_rgba(15,23,42,0.08)] backdrop-blur sm:p-6">
          <div className="flex items-start gap-4">
            <div className="flex-shrink-0">
              {isSuccess ? (
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-50 text-emerald-600">
                  <CheckCircle2 size={26} />
                </div>
              ) : (
                <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-amber-50 text-amber-600">
                  <XCircle size={26} />
                </div>
              )}
            </div>
            <div className="min-w-0 flex-1">
              <div className="mb-1 flex flex-wrap items-center gap-2">
                <span className={`rounded-full px-2.5 py-1 text-[11px] font-medium ${isSuccess ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'}`}>
                  {isSuccess ? '연습 완료' : '다시 도전 가능'}
                </span>
                <div className="flex gap-0.5" aria-label={`별점 ${starRating}점`}>
                {[...Array(5)].map((_, i) => (
                  <Star
                    key={i}
                    size={14}
                    className={`${
                      i < starRating
                        ? 'fill-amber-400 text-amber-400'
                        : 'text-slate-200'
                    }`}
                  />
                ))}
                </div>
              </div>
              <h2 className="truncate text-lg text-slate-900 sm:text-xl">{endingTitle}</h2>
              <p className="mt-1 text-sm leading-relaxed text-slate-500">{endingDescription}</p>
            </div>
          </div>

          <div className="mt-4 grid grid-cols-3 gap-2">
            <div className="rounded-2xl bg-slate-50 px-3 py-2.5">
              <BarChart3 size={15} className="mb-1 text-primary" />
              <p className="text-[11px] text-slate-500">평균 점수</p>
              <p className="text-sm font-semibold text-slate-800">{Math.round(score ?? 0)}점</p>
            </div>
            <div className="rounded-2xl bg-slate-50 px-3 py-2.5">
              <MessageCircle size={15} className="mb-1 text-primary" />
              <p className="text-[11px] text-slate-500">대화</p>
              <p className="text-sm font-semibold text-slate-800">{interactionCount ?? 0}회</p>
            </div>
            <div className="rounded-2xl bg-slate-50 px-3 py-2.5">
              <Clock3 size={15} className="mb-1 text-primary" />
              <p className="text-[11px] text-slate-500">연습 시간</p>
              <p className="text-sm font-semibold text-slate-800">{Math.max(1, Math.ceil((playTime ?? 0) / 60))}분</p>
            </div>
          </div>

          {onShare && <Button variant="outline" onClick={() => void share()} disabled={sharing} className="mt-4 h-11 w-full rounded-2xl">
            <Share2 size={17} className="mr-2" />{sharing ? '공유 중...' : '이 연습 주제를 커뮤니티에 공유'}
          </Button>}
          {shareMessage && <p className="mt-2 text-center text-xs text-slate-600" role="status">{shareMessage}</p>}
          <Button onClick={onContinue} className={`${onShare ? 'mt-2' : 'mt-4'} h-12 w-full rounded-2xl bg-primary text-white hover:bg-primary/90`}>
            <span>결과 계속 보기</span>
            <ArrowRight size={18} className="ml-2" />
          </Button>
        </section>
      </div>
    </div>
  );
}
