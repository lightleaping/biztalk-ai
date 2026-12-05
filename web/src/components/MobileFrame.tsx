import React from 'react';
import { Capacitor } from '@capacitor/core';

interface MobileFrameProps {
  children: React.ReactNode;
}

export function MobileFrame({ children }: MobileFrameProps) {
  const isNative = Capacitor.isNativePlatform();

  return (
    <div className={`flex items-center justify-center min-h-0 ${isNative ? 'h-full bg-white' : 'h-[100dvh] bg-gray-900 p-0 sm:p-4'}`}>
      <div
        className={`relative w-full bg-white overflow-hidden ${isNative ? 'h-full max-w-none' : 'max-w-[393px] sm:rounded-[40px] shadow-2xl'}`}
        style={isNative ? undefined : { height: 'min(851px, 100dvh)' }}
      >
        {/* Status Bar */}
        {!isNative && <div className="absolute top-0 left-0 right-0 h-11 bg-white z-50 flex items-center justify-between px-6">
          <span className="text-[15px]">9:41</span>
          <div className="flex gap-1.5 items-center">
            <svg width="17" height="12" viewBox="0 0 17 12" fill="none">
              <rect opacity="0.35" x="0.5" y="0.5" width="15" height="11" rx="2.5" stroke="black"/>
              <path d="M17 4V8C17 8.55228 16.5523 9 16 9V3C16.5523 3 17 3.44772 17 4Z" fill="black"/>
              <rect x="2" y="2" width="12" height="8" rx="1.5" fill="black"/>
            </svg>
          </div>
        </div>}
        
        {/* Content */}
        <div className={`h-full overflow-x-hidden overscroll-contain ${isNative ? 'overflow-hidden' : 'overflow-y-auto pt-11'}`}>
          {children}
        </div>
      </div>
    </div>
  );
}
