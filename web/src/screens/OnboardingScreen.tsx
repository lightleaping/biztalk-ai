import React, { useState } from 'react';
import { ChevronRight, MessageSquare, Users, Target, Sparkles } from 'lucide-react';
import { Button } from '../components/ui/button';

interface OnboardingScreenProps {
  onComplete: () => void;
}

const slides = [
  {
    icon: MessageSquare,
    gradient: 'from-blue-500 to-cyan-500',
    title: '자신 있게 비즈니스 영어로 말해 보세요',
    description: 'AI 대화를 통해 실무 커뮤니케이션을 익힐 수 있어요',
  },
  {
    icon: Users,
    gradient: 'from-teal-500 to-emerald-500',
    title: 'AI와 실제 업무 상황을 연습하세요',
    description: '직무와 업종에 맞는 현실적인 업무 시나리오를 경험해요',
  },
  {
    icon: Target,
    gradient: 'from-purple-500 to-pink-500',
    title: '나에게 맞춘 학습 경로',
    description: 'AI가 실력에 맞춰 난이도를 조정하고 성장을 기록해요',
  },
  {
    icon: Sparkles,
    gradient: 'from-orange-500 to-red-500',
    title: '배지와 성취를 모아 보세요',
    description: '즉시 피드백과 게임형 학습으로 꾸준히 동기를 유지해요',
  },
];

export function OnboardingScreen({ onComplete }: OnboardingScreenProps) {
  const [currentSlide, setCurrentSlide] = useState(0);

  const handleNext = () => {
    if (currentSlide < slides.length - 1) {
      setCurrentSlide(currentSlide + 1);
    } else {
      onComplete();
    }
  };

  const handleSkip = () => {
    onComplete();
  };

  const slide = slides[currentSlide];
  const Icon = slide.icon;

  return (
    <div className="h-full min-h-0 flex flex-col bg-white overflow-y-auto overflow-x-hidden">
      {/* Skip button */}
      <div className="onboarding-skip px-5 pt-[max(1.25rem,env(safe-area-inset-top))] flex justify-end shrink-0">
        <button
          onClick={handleSkip}
          className="min-h-11 rounded-xl px-4 py-2 text-base font-medium text-gray-600"
        >
          건너뛰기
        </button>
      </div>

      {/* Content */}
      <div className="onboarding-content flex-1 min-h-0 flex flex-col justify-between px-6 pt-4 pb-[max(5rem,env(safe-area-inset-bottom))] max-w-md w-full mx-auto">
        <div className="flex-1 min-h-0 flex flex-col items-center justify-center py-6">
          {/* Icon with gradient background */}
          <div className={`onboarding-icon w-32 h-32 rounded-full bg-gradient-to-br ${slide.gradient} flex items-center justify-center mb-14 shadow-lg`}>
            <Icon size={64} className="text-white" strokeWidth={1.5} />
          </div>

          {/* Title and description */}
          <h1 className="onboarding-title text-3xl font-semibold leading-tight text-center mb-4">{slide.title}</h1>
          <p className="onboarding-description text-lg leading-7 text-center text-gray-600 max-w-sm">
            {slide.description}
          </p>
        </div>

        <div className="shrink-0">
          {/* Pagination dots */}
          <div className="onboarding-pagination flex justify-center gap-2 mb-8">
          {slides.map((_, index) => (
            <div
              key={index}
              className={`h-2 rounded-full transition-all ${
                index === currentSlide
                  ? 'w-8 bg-primary'
                  : 'w-2 bg-gray-300'
              }`}
            />
          ))}
          </div>

          {/* CTA Button */}
          <Button
            onClick={handleNext}
            className="onboarding-next w-full h-14 rounded-2xl bg-primary hover:bg-primary/90 text-lg font-semibold"
          >
            {currentSlide === slides.length - 1 ? '연습 시작' : '다음'}
            <ChevronRight className="ml-2" size={22} />
          </Button>
        </div>
      </div>
    </div>
  );
}
