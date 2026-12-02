import React from 'react';

interface MobileFrameProps {
  children: React.ReactNode;
}

export function MobileFrame({ children }: MobileFrameProps) {
  return (
    <div className="flex items-center justify-center h-[100dvh] min-h-0 bg-gray-900 p-0 sm:p-4">
      <div
        className="relative w-full max-w-[393px] bg-white sm:rounded-[40px] shadow-2xl overflow-hidden"
        style={{ height: 'min(851px, 100dvh)' }}
      >
        {/* Status Bar */}
        <div className="absolute top-0 left-0 right-0 h-11 bg-white z-50 flex items-center justify-between px-6">
          <span className="text-[15px]">9:41</span>
          <div className="flex gap-1.5 items-center">
            <svg width="17" height="12" viewBox="0 0 17 12" fill="none">
              <rect opacity="0.35" x="0.5" y="0.5" width="15" height="11" rx="2.5" stroke="black"/>
              <path d="M17 4V8C17 8.55228 16.5523 9 16 9V3C16.5523 3 17 3.44772 17 4Z" fill="black"/>
              <rect x="2" y="2" width="12" height="8" rx="1.5" fill="black"/>
            </svg>
          </div>
        </div>
        
        {/* Content */}
        <div className="h-full pt-11 overflow-y-auto overflow-x-hidden overscroll-contain">
          {children}
        </div>
      </div>
    </div>
  );
}
