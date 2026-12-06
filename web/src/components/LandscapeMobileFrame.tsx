import React from 'react';
import { Capacitor } from '@capacitor/core';

interface LandscapeMobileFrameProps {
  children: React.ReactNode;
}

export function LandscapeMobileFrame({ children }: LandscapeMobileFrameProps) {
  const isNative = Capacitor.isNativePlatform();

  return (
    <div className={`flex items-center justify-center min-h-0 ${isNative ? 'h-full bg-white' : 'h-[100dvh] bg-gray-900 p-0 sm:p-4'}`}>
      <div
        className={`biztalk-landscape-frame relative w-full bg-white overflow-hidden ${isNative ? 'h-full max-w-none' : 'max-w-[851px] sm:rounded-[40px] shadow-2xl'}`}
        style={isNative ? undefined : { height: 'min(393px, 100dvh)' }}
      >
        {/* Status Bar - Landscape */}
        {!isNative && <div className="absolute top-0 left-0 right-0 h-8 bg-white/50 backdrop-blur-sm z-50 flex items-center justify-between px-6">
          <span className="text-xs">9:41</span>
          <div className="flex gap-1.5 items-center">
            <svg width="14" height="10" viewBox="0 0 17 12" fill="none">
              <rect opacity="0.35" x="0.5" y="0.5" width="15" height="11" rx="2.5" stroke="black"/>
              <path d="M17 4V8C17 8.55228 16.5523 9 16 9V3C16.5523 3 17 3.44772 17 4Z" fill="black"/>
              <rect x="2" y="2" width="12" height="8" rx="1.5" fill="black"/>
            </svg>
          </div>
        </div>}
        
        {/* Content */}
        <div className={`h-full overflow-y-auto overflow-x-hidden overscroll-contain ${isNative ? '' : 'pt-8'}`}>
          {children}
        </div>
      </div>
    </div>
  );
}
