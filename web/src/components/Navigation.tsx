import React from 'react';
import { Home, User, BookOpen, Award, RotateCcw } from 'lucide-react';
import { Capacitor } from '@capacitor/core';

interface NavigationProps {
  currentScreen: string;
  onNavigate: (screen: string) => void;
}

export function Navigation({ currentScreen, onNavigate }: NavigationProps) {
  const isNative = Capacitor.isNativePlatform();
  const navItems = [
    { id: 'dashboard', icon: Home, label: '홈' },
    { id: 'scenarios', icon: BookOpen, label: '연습' },
    { id: 'review', icon: RotateCcw, label: '복습' },
    { id: 'badges', icon: Award, label: '배지' },
    { id: 'profile', icon: User, label: '프로필' },
  ];

  return (
    <div className={`${isNative ? 'fixed' : 'absolute'} bottom-0 left-0 right-0 z-50 bg-white border-t border-gray-200 px-3 pb-[max(1.5rem,env(safe-area-inset-bottom))] pt-2 shadow-[0_-4px_16px_rgba(15,23,42,0.06)]`}>
      <div className="flex items-center justify-around">
        {navItems.map((item) => {
          const Icon = item.icon;
          const isActive = currentScreen === item.id;
          return (
            <button
              key={item.id}
              onClick={() => onNavigate(item.id)}
              className="flex flex-col items-center gap-1 py-2 px-3 rounded-xl transition-colors"
            >
              <Icon
                size={24}
                className={isActive ? 'text-primary' : 'text-gray-400'}
                strokeWidth={isActive ? 2.5 : 2}
              />
              <span className={`text-xs ${isActive ? 'text-primary' : 'text-gray-400'}`}>
                {item.label}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
