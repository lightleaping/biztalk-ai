import React, { useEffect, useMemo, useState } from 'react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { Textarea } from '../components/ui/textarea';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from '../components/ui/dialog';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { Settings, Award, BookOpen, TrendingUp, Calendar, Edit, MessageCircle, ChevronRight, CircleHelp } from 'lucide-react';
import { apiClient, type CharacterRecord, type UserStats } from '../lib/api';
import { characterPortrait } from '../lib/visual-assets';

interface ProfileScreenProps {
  onNavigate: (screen: string) => void;
  onSettings: () => void;
}

const bioExamples = [
  "I'm a software engineer looking to improve my business communication skills for international meetings.",
  "Aspiring team leader who wants to master presentation and negotiation techniques.",
  "Marketing professional seeking to enhance client communication and persuasion skills.",
  "Project manager aiming to develop clear and effective stakeholder communication.",
  "Business analyst working on improving technical explanation skills for non-technical audiences.",
];

const avatarExamples = [
  { seed: '수아', url: '/assets/profile-avatars/avatar-01.jpg' },
  { seed: '민준', url: '/assets/profile-avatars/avatar-02.jpg' },
  { seed: '지원', url: '/assets/profile-avatars/avatar-03.jpg' },
  { seed: '도윤', url: '/assets/profile-avatars/avatar-04.jpg' },
];

/* Removed: the former hard-coded “Who likes you” people were not user data. */
export function ProfileScreen({ onNavigate, onSettings }: ProfileScreenProps) {
  const [userBio, setUserBio] = useState(
    localStorage.getItem('biztalk_user_bio') || '비즈니스 영어 커뮤니케이션 역량을 키우고 있습니다.'
  );
  const [userStats, setUserStats] = useState<UserStats | null>(null);
  const [characters, setCharacters] = useState<CharacterRecord[]>([]);
  const displayName = localStorage.getItem('displayName') || '사용자';
  const role = localStorage.getItem('businessRole') || 'BizTalk 학습자';
  const [profilePhoto, setProfilePhoto] = useState(
    localStorage.getItem('biztalk_profile_photo') || avatarExamples[0].url
  );
  const [isChoosingAvatar, setIsChoosingAvatar] = useState(false);
  const completedSessions = userStats?.completedSessions ?? 0;
  const stats = useMemo(() => [
    { label: '완료/전체 세션', value: `${completedSessions}/${userStats?.totalSessions || 0}`, icon: BookOpen },
    { label: '평균 점수', value: completedSessions > 0 ? `${Math.round(userStats?.averageScore ?? 0)}점` : '—', icon: TrendingUp },
    { label: '배지', value: String(userStats?.badges || 0), icon: Award },
    { label: '연속 학습', value: `${userStats?.currentStreak || 0}일`, icon: Calendar },
  ], [userStats, completedSessions]);
  const [isEditingBio, setIsEditingBio] = useState(false);
  const [tempBio, setTempBio] = useState(userBio);
  const [showExamples, setShowExamples] = useState(false);

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (userId) void apiClient.getUserStats(userId).then((r) => r.data && setUserStats(r.data));
    void apiClient.getActiveCharacters().then((r) => Array.isArray(r.data) && setCharacters(r.data));
    void apiClient.getMyProfile().then((r) => {
      if (!r.data) return;
      if (r.data.avatarUrl) {
        setProfilePhoto(r.data.avatarUrl);
        localStorage.setItem('biztalk_profile_photo', r.data.avatarUrl);
      }
      if (r.data.bio) {
        setUserBio(r.data.bio);
        setTempBio(r.data.bio);
        localStorage.setItem('biztalk_user_bio', r.data.bio);
      }
    });
  }, []);

  const handleSaveBio = async () => {
    const result = await apiClient.updateMyProfile({ bio: tempBio });
    if (!result.data) return;
    setUserBio(tempBio);
    localStorage.setItem('biztalk_user_bio', tempBio);
    setIsEditingBio(false);
    setShowExamples(false);
  };

  const handleCancelEdit = () => {
    setTempBio(userBio);
    setIsEditingBio(false);
    setShowExamples(false);
  };

  const handleSelectExample = (example: string) => {
    setTempBio(example);
    setShowExamples(false);
  };

  const saveProfilePhoto = async (url: string) => {
    const result = await apiClient.updateMyProfile({ avatarUrl: url });
    if (!result.data) return;
    setProfilePhoto(url);
    localStorage.setItem('biztalk_profile_photo', url);
    setIsChoosingAvatar(false);
  };

  const handlePhotoUpload = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    if (!file || !file.type.startsWith('image/')) return;
    const reader = new FileReader();
    reader.onload = () => typeof reader.result === 'string' && void saveProfilePhoto(reader.result);
    reader.readAsDataURL(file);
  };

  return (
    <div className="h-full flex flex-col bg-slate-50">
      {/* Header with Profile Photo */}
      <div className="px-6 pt-6 pb-6 bg-gradient-to-br from-primary to-accent text-white">
        <div className="flex items-start justify-between mb-6">
          <div className="flex items-center gap-4">
            <button
              onClick={() => setIsChoosingAvatar(true)}
              className="group relative w-20 h-20 rounded-full bg-white/20 backdrop-blur-sm border-4 border-white/30 overflow-hidden"
              aria-label="프로필 사진 변경"
              title="프로필 사진 변경"
            >
              <ImageWithFallback
                src={profilePhoto}
                alt="내 프로필 사진"
                className="w-full h-full object-cover"
              />
              <span className="absolute inset-x-0 bottom-0 bg-black/60 py-1 text-[10px] text-white opacity-0 transition-opacity group-hover:opacity-100">변경</span>
            </button>
            <div>
              <h2 className="text-white mb-1">{displayName}</h2>
              <p className="text-sm text-white/90">{role}</p>
            </div>
          </div>
          <button onClick={onSettings} className="p-2 bg-white/20 rounded-xl backdrop-blur-sm">
            <Settings size={24} className="text-white" />
          </button>
        </div>

        <div className="grid grid-cols-4 gap-3">
          {stats.map((stat, i) => (
            <div key={i} className="text-center">
              <div className="w-12 h-12 mx-auto mb-2 bg-white/20 rounded-xl backdrop-blur-sm flex items-center justify-center">
                <stat.icon size={20} className="text-white" />
              </div>
              <p className="text-xl mb-0.5">{stat.value}</p>
              <p className="text-xs text-white/80">{stat.label}</p>
            </div>
          ))}
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto px-6 py-6 pb-24">
        {/* About Me Section */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center justify-between mb-4">
            <h3>내 소개</h3>
            <button
              onClick={() => setIsEditingBio(true)}
              className="flex items-center gap-2 text-sm text-primary"
            >
              <Edit size={16} />
              <span>수정</span>
            </button>
          </div>
          <div className="p-4 bg-gray-50 rounded-xl">
            <p className="text-sm text-gray-700 leading-relaxed">{userBio}</p>
          </div>
        </Card>

        {/* Server-provided characters */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center gap-2 mb-4">
            <MessageCircle size={24} className="text-primary" />
            <h3>대화 가능한 캐릭터</h3>
          </div>
          <p className="text-sm text-gray-600 mb-4">현재 서버에 등록된 캐릭터입니다.</p>
          <div className="grid grid-cols-3 gap-3">
            {characters.slice(0, 6).map((character) => (
              <button
                key={character.id}
                onClick={() => onNavigate('chat-with-characters')}
                className="group relative"
              >
                <div className="relative">
                  <div className="w-full aspect-square rounded-2xl overflow-hidden border-2 border-gray-200 group-hover:border-primary transition-all">
                    <ImageWithFallback
                      src={characterPortrait(character.name, character.avatarUrl)}
                      alt={character.name}
                      className="w-full h-full object-cover"
                    />
                  </div>
                </div>
                <p className="text-xs text-center mt-2">{character.name.split(' ')[0]}</p>
              </button>
            ))}
          </div>
          {characters.length === 0 && <p className="text-sm text-gray-500 text-center py-4">표시할 캐릭터가 없습니다.</p>}
        </Card>

        {/* Quick Links */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <h3 className="mb-4">바로가기</h3>
          <div className="space-y-2">
            <button
              onClick={() => onNavigate('help')}
              className="w-full flex items-center justify-between p-4 bg-blue-50 hover:bg-blue-100 rounded-xl transition-colors"
            >
              <div className="flex items-center gap-3">
                <CircleHelp size={24} className="text-primary" />
                <div className="text-left"><span className="block text-sm font-semibold">도움말·사용법</span><span className="block mt-0.5 text-xs text-slate-500">기능 차이와 추천 이용 순서</span></div>
              </div>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button
              onClick={() => onNavigate('characters')}
              className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors"
            >
              <div className="flex items-center gap-3">
                <span className="text-2xl">👥</span>
                <span className="text-sm">캐릭터</span>
              </div>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button
              onClick={() => onNavigate('badges')}
              className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors"
            >
              <div className="flex items-center gap-3">
                <span className="text-2xl">🏆</span>
                <span className="text-sm">엔딩과 배지</span>
              </div>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button
              onClick={() => onNavigate('history')}
              className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors"
            >
              <div className="flex items-center gap-3">
                <span className="text-2xl">📜</span>
                <span className="text-sm">학습 기록</span>
              </div>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
          </div>
        </Card>
      </div>

      {/* Edit Bio Dialog */}
      <Dialog open={isEditingBio} onOpenChange={(open) => !open && handleCancelEdit()}>
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle>내 소개 수정</DialogTitle>
            <DialogDescription>
              자기소개와 영어 학습 목표를 적어 주세요
            </DialogDescription>
          </DialogHeader>

          <div className="space-y-4">
            <Textarea
              value={tempBio}
              onChange={(e) => setTempBio(e.target.value)}
              placeholder="자기소개를 입력하세요"
              className="min-h-[120px] resize-none"
            />

            <div>
              <button
                onClick={() => setShowExamples(!showExamples)}
                className="text-sm text-primary hover:underline mb-2"
              >
                {showExamples ? '예시 숨기기' : '소개 예시 보기'}
              </button>

              {showExamples && (
                <div className="space-y-2 max-h-[200px] overflow-y-auto">
                  {bioExamples.map((example, index) => (
                    <button
                      key={index}
                      onClick={() => handleSelectExample(example)}
                      className="w-full text-left p-3 bg-gray-50 hover:bg-gray-100 rounded-lg transition-colors text-sm"
                    >
                      {example}
                    </button>
                  ))}
                </div>
              )}
            </div>

            <div className="flex gap-3">
              <Button
                onClick={handleCancelEdit}
                variant="outline"
                className="flex-1"
              >
                취소
              </Button>
              <Button
                onClick={handleSaveBio}
                className="flex-1"
              >
                저장
              </Button>
            </div>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog open={isChoosingAvatar} onOpenChange={setIsChoosingAvatar}>
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle>프로필 사진 선택</DialogTitle>
            <DialogDescription>기본 아바타를 선택하거나 내 사진을 올릴 수 있습니다.</DialogDescription>
          </DialogHeader>
          <div className="grid grid-cols-4 gap-3">
            {avatarExamples.map((avatar) => (
              <button
                key={avatar.seed}
                onClick={() => void saveProfilePhoto(avatar.url)}
                className={`aspect-square overflow-hidden rounded-2xl border-2 transition-all hover:scale-105 ${profilePhoto === avatar.url ? 'border-primary ring-2 ring-primary/20' : 'border-gray-200'}`}
                aria-label={`${avatar.seed} 아바타 선택`}
              >
                <ImageWithFallback src={avatar.url} alt={`${avatar.seed} 아바타`} className="h-full w-full object-cover" />
              </button>
            ))}
          </div>
          <label className="block cursor-pointer rounded-xl border-2 border-dashed border-gray-300 p-3 text-center text-sm text-gray-600 hover:border-primary hover:text-primary">
            내 사진 업로드
            <input type="file" accept="image/*" className="hidden" onChange={handlePhotoUpload} />
          </label>
          <Button variant="outline" onClick={() => setIsChoosingAvatar(false)}>취소</Button>
        </DialogContent>
      </Dialog>

    </div>
  );
}
