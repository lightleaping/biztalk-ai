import React, { useEffect, useState } from 'react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Progress } from '../components/ui/progress';
import { Play, Award, ArrowRight, Users, Share2, LockKeyhole } from 'lucide-react';
import { apiClient } from '../lib/api';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';

interface DashboardScreenProps {
  onNavigate: (screen: string) => void;
  onStartScenario: (mode?: 'instant' | 'fixed' | 'game') => void;
  onResumeScenario: (session: any) => void;
  guestMode?: boolean;
}

export function DashboardScreen({ onNavigate, onStartScenario, onResumeScenario, guestMode = false }: DashboardScreenProps) {
  const [overview, setOverview] = useState<any>(null);
  const [recentHistory, setRecentHistory] = useState<any[]>([]);
  const [reviewQueue, setReviewQueue] = useState<any[]>([]);
  const displayName = overview?.user?.displayName || localStorage.getItem('displayName') || '사용자';
  const profilePhoto = overview?.user?.avatarUrl || localStorage.getItem('biztalk_profile_photo') || '/assets/profile-avatars/avatar-01.jpg';
  const activeGame = recentHistory.find(session => session.scenarioType === 'game' && !session.isCompleted);
  const latestGame = activeGame || recentHistory.find(session => session.scenarioType === 'game');
  const gameProgress = latestGame?.totalStages ? Math.min(100, Math.round(((latestGame.currentStage || 0) / latestGame.totalStages) * 100)) : 0;

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) return;
    void Promise.all([
      apiClient.getDashboardOverview(userId),
      apiClient.getUserSessions(userId),
      apiClient.getReviewQueue(userId),
    ]).then(([dashboard, sessions, reviews]) => {
      if (dashboard.data) setOverview(dashboard.data);
      if (sessions.data) setRecentHistory(sessions.data);
      const items = reviews.data?.items || reviews.data?.reviewItems || reviews.data || [];
      if (Array.isArray(items)) setReviewQueue(items.slice(0, 3));
    });
  }, []);

  return (
    <div className="h-full flex flex-col bg-slate-50">
      {/* Header */}
      <div className="px-6 pt-6 pb-4 bg-white shadow-sm shrink-0">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-sm text-gray-600">다시 만나 반가워요</p>
            <h2 className="mt-1">{displayName}</h2>
          </div>
          <button
            onClick={() => onNavigate('profile')}
            className="w-12 h-12 overflow-hidden rounded-full border-2 border-white bg-slate-100 shadow-lg ring-2 ring-primary/20 transition-transform hover:scale-105"
            aria-label="내 프로필 열기"
            title="내 프로필"
          >
            <ImageWithFallback
              src={profilePhoto}
              alt={`${displayName} 프로필 사진`}
              className="h-full w-full object-cover"
            />
          </button>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto px-6 py-4 pb-24">
        {guestMode && <div className="mb-4 rounded-2xl border border-blue-100 bg-blue-50 p-4 text-sm leading-6 text-slate-700" role="note"><p className="font-semibold text-primary">게스트 체험 모드</p><p className="mt-1">즉석 시나리오만 이용할 수 있으며 학습 기록은 체험용입니다. 로그인하면 주제 선택·스토리·복습·배지·커뮤니티·캐릭터 관계 기능을 모두 이용할 수 있어요.</p></div>}
        {/* Instant Scenario */}
        <Card className="p-6 mb-2 bg-gradient-to-br from-primary to-accent text-white rounded-3xl shadow-lg">
          <div className="flex items-start justify-between mb-4">
            <div>
              <h3 className="text-white mb-2">즉석 시나리오</h3>
              <p className="text-sm text-white/90">원하는 업무 상황으로 영어 대화를 연습해요</p>
            </div>
            <Play size={32} className="text-white" />
          </div>
          <Button
            onClick={() => onStartScenario('instant')}
            className="w-full h-14 bg-white text-primary hover:bg-white/90 rounded-xl"
          >
            연습 시작
          </Button>
          
          {recentHistory.length > 0 && (
            <div className="mt-4 pt-4 border-t border-white/20">
              <p className="text-xs text-white/80 mb-2">최근 학습</p>
              <div className="space-y-2">
                {recentHistory.slice(0, 3).map((item, i) => (
                  <button
                    key={i}
                    onClick={() => item.isCompleted ? onNavigate('history') : onResumeScenario(item)}
                    disabled={guestMode && item.isCompleted}
                    className="w-full flex items-center justify-between text-left p-2 rounded-lg hover:bg-white/10 transition-colors disabled:cursor-default disabled:hover:bg-transparent"
                  >
                    <div className="flex-1">
                      <p className="text-sm text-white">{item.topic || item.scenario?.title || `세션 #${item.id}`}</p>
                      <p className="text-xs text-white/70">{item.date || item.createdAt || item.status}</p>
                      {guestMode && item.isCompleted && <p className="mt-1 text-xs font-medium text-white/85">로그인 후 기록 보기</p>}
                    </div>
                    {guestMode && item.isCompleted ? <LockKeyhole size={15} className="text-white/70" aria-label="로그인 필요" /> : <ArrowRight size={16} className="text-white/70" />}
                  </button>
                ))}
              </div>
            </div>
          )}
        </Card>
        {recentHistory.length === 0 && (
          <div className="mb-4 rounded-2xl border border-slate-200 bg-white px-4 py-3 text-center">
            <p className="text-sm font-semibold text-slate-800">아직 학습 기록이 없습니다</p>
            <p className="mt-1 text-xs leading-5 text-slate-600">위의 연습 시작 버튼으로 첫 시나리오를 시작해 보세요.</p>
          </div>
        )}

        {/* Game Mode */}
        <Card className="p-6 mb-4 rounded-3xl border-2 border-gray-100 shadow-sm">
          <div className="flex items-start gap-4">
            <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-orange-400 to-pink-500 flex items-center justify-center text-3xl shadow-lg">
              🎮
            </div>
            <div className="flex-1">
              <h3 className="mb-1">스토리 모드</h3>
              <p className="text-sm text-gray-600 mb-3">{latestGame?.title || '아직 시작한 스토리가 없습니다'}</p>
              <Progress value={gameProgress} className="h-2 mb-3" />
              <p className="text-xs text-gray-500">{gameProgress}% 완료</p>
            </div>
          </div>
          <Button
            onClick={() => activeGame ? onResumeScenario(activeGame) : onStartScenario('game')}
            className="w-full h-12 rounded-xl bg-gradient-to-r from-orange-500 to-pink-500 hover:from-orange-600 hover:to-pink-600 text-white mt-4"
          >
            {activeGame ? '이야기 계속하기' : '게임 시나리오 시작'}
          </Button>
        </Card>

        {/* Community Board */}
        <Card className="p-6 mb-4 rounded-3xl border-2 border-gray-100 bg-gradient-to-br from-teal-50 to-blue-50 shadow-sm">
          <div className="flex items-start gap-4 mb-4">
            <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-accent to-primary flex items-center justify-center shadow-lg">
              <Share2 size={32} className="text-white" />
            </div>
            <div className="flex-1">
              <h3 className="mb-1">함께 성장하는 커뮤니티</h3>
              <p className="text-sm text-gray-600">실전 표현과 학습 경험을 공유하고 동료의 피드백으로 성장해요</p>
            </div>
          </div>
          <Button
            onClick={() => onNavigate('community-board')}
            className="w-full h-12 rounded-xl bg-gradient-to-r from-accent to-primary hover:from-accent/90 hover:to-primary/90 text-white"
          >
            커뮤니티 참여하기
          </Button>
        </Card>

        {/* Chat with Characters */}
        <Card className="p-6 mb-4 rounded-3xl border-2 border-gray-100 bg-gradient-to-br from-purple-50 to-pink-50 shadow-sm">
          <div className="flex items-start gap-4 mb-4">
            <div className="w-16 h-16 rounded-2xl bg-gradient-to-br from-purple-500 to-pink-500 flex items-center justify-center shadow-lg">
              <Users size={32} className="text-white" />
            </div>
            <div className="flex-1">
              <h3 className="mb-1">캐릭터와 대화</h3>
              <p className="text-sm text-gray-600">캐릭터의 역할과 성격에 맞춘 영어 대화를 연습해요</p>
            </div>
          </div>
          <Button
            onClick={() => onNavigate('chat-with-characters')}
            className="w-full h-12 rounded-xl bg-gradient-to-r from-purple-500 to-pink-500 hover:from-purple-600 hover:to-pink-600 text-white"
          >
            대화 시작
          </Button>
        </Card>

        {/* Review Queue */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 shadow-sm">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2">
              <Award size={24} className="text-accent" />
              <h3>복습 목록</h3>
            </div>
            <span className="text-sm text-primary">{overview?.stats?.pendingReviews ?? reviewQueue.length}개</span>
          </div>
          <div className="space-y-2 mb-4">
            {reviewQueue.map((item, i) => (
              <div key={i} className="p-3 bg-gray-50 rounded-xl">
                <p className="text-sm mb-1">{item.phrase || item.userResponse || item.content || '복습 항목'}</p>
                <p className="text-xs text-gray-500">{item.context || item.feedback || item.type || '학습 피드백'}</p>
              </div>
            ))}
          </div>
          <Button
            onClick={() => onNavigate('review')}
            variant="outline"
            className="w-full h-12 rounded-xl border-2 border-primary text-primary hover:bg-blue-50"
          >
            복습하러 가기
          </Button>
        </Card>
      </div>

    </div>
  );
}
