import React, { useEffect } from 'react';
import { Sparkles } from 'lucide-react';

interface LogoIntroScreenProps {
  onComplete: () => void;
}

export function LogoIntroScreen({ onComplete }: LogoIntroScreenProps) {
  useEffect(() => {
    // Auto-advance after animation
    const timer = setTimeout(() => {
      onComplete();
    }, 3000);

    return () => clearTimeout(timer);
  }, [onComplete]);

  return (
    <div className="h-full w-full relative overflow-hidden bg-gradient-to-br from-primary via-accent to-primary animate-in fade-in duration-500">
      {/* Animated background patterns */}
      <div className="absolute inset-0 opacity-20">
        <div className="absolute top-10 left-10 w-32 h-32 bg-white rounded-full blur-3xl animate-pulse" />
        <div className="absolute bottom-20 right-10 w-40 h-40 bg-white rounded-full blur-3xl animate-pulse" style={{ animationDelay: '1s' }} />
        <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-48 h-48 bg-white rounded-full blur-3xl animate-pulse" style={{ animationDelay: '0.5s' }} />
      </div>

      {/* Logo and brand */}
      <div className="absolute inset-0 flex flex-col items-center justify-center gap-6 animate-in zoom-in-95 duration-700">
        {/* Icon */}
        <div className="relative">
          <div className="w-24 h-24 bg-white rounded-3xl flex items-center justify-center shadow-2xl animate-in zoom-in duration-500">
            <div className="text-5xl">💬</div>
          </div>
          <div className="absolute -top-2 -right-2 animate-bounce" style={{ animationDelay: '0.5s' }}>
            <Sparkles className="text-yellow-300 fill-yellow-300" size={20} />
          </div>
        </div>

        {/* Brand name */}
        <div className="flex flex-col items-center gap-2 animate-in slide-in-from-bottom-4 duration-700" style={{ animationDelay: '0.3s' }}>
          <h1 className="text-white text-4xl tracking-tight">BizTalk AI</h1>
          <p className="text-white/90 text-sm tracking-wide">실전 비즈니스 영어 학습</p>
        </div>

        {/* Loading indicator */}
        <div className="mt-8 flex gap-2 animate-in fade-in duration-500" style={{ animationDelay: '0.6s' }}>
          <div className="w-2 h-2 bg-white rounded-full animate-bounce" style={{ animationDelay: '0s' }} />
          <div className="w-2 h-2 bg-white rounded-full animate-bounce" style={{ animationDelay: '0.2s' }} />
          <div className="w-2 h-2 bg-white rounded-full animate-bounce" style={{ animationDelay: '0.4s' }} />
        </div>
      </div>

      {/* Tap to skip */}
      <div className="absolute bottom-8 left-0 right-0 flex justify-center animate-in fade-in duration-500" style={{ animationDelay: '1s' }}>
        <button
          onClick={onComplete}
          className="text-white/80 text-sm hover:text-white transition-colors"
        >
          Tap to skip
        </button>
      </div>
    </div>
  );
}
