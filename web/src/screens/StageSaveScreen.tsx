import React from 'react';
import { Button } from '../components/ui/button';
import { Progress } from '../components/ui/progress';
import { CheckCircle2, XCircle, Star, Lock, Unlock, ArrowRight } from 'lucide-react';

interface StageSaveScreenProps {
  onContinueToCharacters: () => void;
  onRetry: () => void;
  currentStage: number;
  totalStages: number;
  likability: number;
  hasHiddenChoice: boolean;
  foundHiddenChoice?: boolean;
  isSuccess: boolean;
}

export function StageSaveScreen({ 
  onContinueToCharacters,
  onRetry,
  currentStage,
  totalStages,
  likability,
  hasHiddenChoice,
  foundHiddenChoice = false,
  isSuccess
}: StageSaveScreenProps) {
  const remainingStages = totalStages - currentStage;

  return (
    <div className="w-full h-full overflow-y-auto bg-background flex items-center justify-center p-4 sm:p-6">
      <div className="max-w-3xl w-full">
        <div className="bg-white rounded-3xl p-6 shadow-sm border border-gray-200">
          <div className="flex items-start gap-6">
            {/* Left: Status Icon */}
            <div className="flex flex-col items-center gap-2 flex-shrink-0">
              {isSuccess ? (
                <div className="w-16 h-16 rounded-full bg-green-100 flex items-center justify-center">
                  <CheckCircle2 size={32} className="text-green-600" />
                </div>
              ) : (
                <div className="w-16 h-16 rounded-full bg-red-100 flex items-center justify-center">
                  <XCircle size={32} className="text-red-600" />
                </div>
              )}
              <span className={`text-xs px-3 py-1 rounded-full ${
                isSuccess ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'
              }`}>
                {isSuccess ? '✓ 성공' : '✗ 다시 도전'}
              </span>
            </div>

            {/* Center: Stage Info & Stats */}
            <div className="flex-1 space-y-4">
              {/* Stage Title */}
              <div>
                <h2 className="mb-1">{currentStage}단계 완료</h2>
                <p className="text-sm text-gray-600">
                  {remainingStages > 0 
                    ? `엔딩까지 ${remainingStages}단계 남았습니다`
                    : '모든 단계를 완료했습니다!'}
                </p>
              </div>

              {/* Stage Progress Dots */}
              <div className="flex gap-1.5">
                {[...Array(totalStages)].map((_, i) => (
                  <div
                    key={i}
                    className={`flex-1 h-2 rounded-full transition-all ${
                      i < currentStage ? 'bg-primary' : 'bg-gray-200'
                    }`}
                  />
                ))}
              </div>

              {/* Stats Grid */}
              <div className="grid grid-cols-3 gap-3">
                {/* Likability */}
                <div className="bg-gray-50 rounded-xl p-3">
                  <p className="text-xs text-gray-500 mb-1">호감도</p>
                  <div className="flex items-center gap-2">
                    <Progress value={likability} className="h-1.5 flex-1" />
                    <span className="text-sm text-primary">{likability}%</span>
                  </div>
                </div>

                {/* Stage */}
                <div className="bg-gray-50 rounded-xl p-3">
                  <p className="text-xs text-gray-500 mb-1">단계</p>
                  <p className="text-sm">{currentStage} / {totalStages}</p>
                </div>

                {/* Hidden Choice */}
                {hasHiddenChoice && (
                  <div className={`rounded-xl p-3 ${
                    foundHiddenChoice ? 'bg-purple-50' : 'bg-gray-50'
                  }`}>
                    <div className="flex items-center gap-1 mb-1">
                      {foundHiddenChoice ? (
                        <Unlock size={12} className="text-purple-600" />
                      ) : (
                        <Lock size={12} className="text-gray-400" />
                      )}
                      <p className="text-xs text-gray-500">숨겨진 선택지</p>
                    </div>
                    {foundHiddenChoice ? (
                      <div className="flex items-center gap-1">
                        <Star size={12} className="text-yellow-500 fill-yellow-500" />
                        <span className="text-xs text-purple-600">발견!</span>
                      </div>
                    ) : (
                      <span className="text-xs text-gray-500">찾지 못함</span>
                    )}
                  </div>
                )}
              </div>
            </div>

            {/* Right: Actions */}
            <div className="flex flex-col gap-2 flex-shrink-0">
              <Button
                onClick={onContinueToCharacters}
                className="h-12 px-6 bg-primary hover:bg-primary/90 text-white rounded-xl flex items-center gap-2"
              >
                <span>계속</span>
                <ArrowRight size={18} />
              </Button>
              <Button
                onClick={onRetry}
                variant="outline"
                className="h-10 px-4 rounded-xl text-sm"
              >
                단계 다시 도전
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
