import React, { useState, useEffect } from 'react';
import { Button } from '../components/ui/button';
import { Trophy, Star, Zap, Award, Crown, Home } from 'lucide-react';

interface Badge {
  id: string;
  name: string;
  description: string;
  icon: 'trophy' | 'star' | 'zap' | 'award' | 'crown';
  rarity: 'common' | 'rare' | 'epic' | 'legendary';
  isNew: boolean;
}

interface BadgeRewardScreenProps {
  onContinue: () => void;
  earnedBadges: Badge[];
  showContinueToNextStage?: boolean;
  nextStageNumber?: number;
}

const iconMap = {
  trophy: Trophy,
  star: Star,
  zap: Zap,
  award: Award,
  crown: Crown
};

const rarityColors = {
  common: {
    bg: 'bg-gray-100',
    border: 'border-gray-300',
    text: 'text-gray-700'
  },
  rare: {
    bg: 'bg-blue-100',
    border: 'border-blue-300',
    text: 'text-blue-700'
  },
  epic: {
    bg: 'bg-purple-100',
    border: 'border-purple-300',
    text: 'text-purple-700'
  },
  legendary: {
    bg: 'bg-yellow-100',
    border: 'border-yellow-400',
    text: 'text-yellow-700'
  }
};

export function BadgeRewardScreen({ 
  onContinue, 
  earnedBadges, 
  showContinueToNextStage = false,
  nextStageNumber = 1
}: BadgeRewardScreenProps) {
  const [revealedCount, setRevealedCount] = useState(0);

  useEffect(() => {
    if (revealedCount < earnedBadges.length) {
      const timer = setTimeout(() => {
        setRevealedCount(prev => prev + 1);
      }, 300 + revealedCount * 200);
      
      return () => clearTimeout(timer);
    }
  }, [revealedCount, earnedBadges.length]);

  return (
    <div className="w-full h-full bg-background flex flex-col">
      {/* Header */}
      <div className="px-6 py-4 bg-white border-b border-gray-200">
        <h2 className="text-center">획득한 배지</h2>
        <p className="text-sm text-gray-600 text-center mt-1">
          새 배지 {earnedBadges.length}개를 획득했습니다
        </p>
      </div>

      {/* Badges Grid */}
      <div className="flex-1 overflow-y-auto px-6 py-6">
        <div className="grid grid-cols-4 gap-3 max-w-5xl mx-auto">
          {earnedBadges.map((badge, index) => {
            const Icon = iconMap[badge.icon];
            const colors = rarityColors[badge.rarity];
            const isRevealed = index < revealedCount;

            return (
              <div
                key={badge.id}
                className={`relative transition-all duration-300 ${
                  isRevealed ? 'opacity-100 scale-100' : 'opacity-0 scale-75'
                }`}
              >
                {/* New Badge Indicator */}
                {badge.isNew && isRevealed && (
                  <div className="absolute -top-1 -right-1 z-10 bg-destructive text-white px-1.5 py-0.5 rounded-full text-xs">
                    신규
                  </div>
                )}

                {/* Badge Card */}
                <div className={`bg-white rounded-xl border-2 ${colors.border} p-3 hover:scale-105 transition-transform`}>
                  {/* Badge Icon */}
                  <div className={`w-12 h-12 mx-auto mb-2 rounded-full ${colors.bg} flex items-center justify-center`}>
                    <Icon size={24} className={colors.text} />
                  </div>

                  {/* Rarity Label */}
                  <div className="mb-1.5">
                    <span className={`text-xs uppercase ${colors.text}`}>{badge.rarity}</span>
                  </div>

                  {/* Badge Info */}
                  <h4 className="text-sm text-center mb-1">{badge.name}</h4>
                  <p className="text-xs text-gray-600 text-center line-clamp-2">{badge.description}</p>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Bottom Action */}
      <div className="px-6 py-4 bg-white border-t border-gray-200">
        <Button
          onClick={onContinue}
          disabled={revealedCount < earnedBadges.length}
          className="w-full h-12 bg-primary hover:bg-primary/90 disabled:bg-gray-300 text-white rounded-xl flex items-center justify-center gap-2 disabled:cursor-not-allowed"
        >
          <Home size={18} />
          <span>
            {revealedCount < earnedBadges.length 
              ? '배지 공개 중...' 
              : showContinueToNextStage
              ? `${nextStageNumber}단계 계속하기`
              : '홈으로 돌아가기'}
          </span>
        </Button>
      </div>
    </div>
  );
}
