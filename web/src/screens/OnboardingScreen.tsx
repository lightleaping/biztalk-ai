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
    <div className="h-full flex flex-col bg-white">
      {/* Skip button */}
      <div className="px-6 pt-4 flex justify-end">
        <button
          onClick={handleSkip}
          className="text-gray-500 px-4 py-2"
        >
          건너뛰기
        </button>
      </div>

      {/* Content */}
      <div className="flex-1 flex flex-col items-center justify-center px-8 pb-8">
        {/* Icon with gradient background */}
        <div className={`w-32 h-32 rounded-full bg-gradient-to-br ${slide.gradient} flex items-center justify-center mb-12 shadow-lg`}>
          <Icon size={64} className="text-white" strokeWidth={1.5} />
        </div>

        {/* Title and description */}
        <h1 className="text-center mb-4">{slide.title}</h1>
        <p className="text-center text-gray-600 mb-12">
          {slide.description}
        </p>

        {/* Pagination dots */}
        <div className="flex gap-2 mb-12">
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
          className="w-full h-14 rounded-xl bg-primary hover:bg-primary/90"
        >
          {currentSlide === slides.length - 1 ? '연습 시작' : '다음'}
          <ChevronRight className="ml-2" size={20} />
        </Button>
      </div>
    </div>
  );
}
