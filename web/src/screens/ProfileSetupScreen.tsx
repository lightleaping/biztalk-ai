import React, { useState } from 'react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { Label } from '../components/ui/label';
import { Progress } from '../components/ui/progress';
import { ChevronLeft, ChevronRight, Mic, MessageSquare, Volume2 } from 'lucide-react';
import { apiClient } from '../lib/api';

interface ProfileSetupScreenProps {
  onComplete: () => void;
}

const levelOptions = ['A1 - Beginner', 'A2 - Elementary', 'B1 - Intermediate', 'B2 - Upper Intermediate', 'C1 - Advanced', 'C2 - Proficient'];
const roleOptions = ['Software Engineer', 'Product Manager', 'Sales', 'Marketing', 'Customer Support', 'Executive', 'Other'];
const interestOptions = ['Meetings', 'Presentations', 'Negotiations', 'Email Writing', 'Phone Calls', 'Networking', 'Code Review'];
const avatarOptions = [1, 2, 3, 4].map((number) => `/assets/profile-avatars/avatar-0${number}.jpg`);

export function ProfileSetupScreen({ onComplete }: ProfileSetupScreenProps) {
  const [step, setStep] = useState(1);
  const [name, setName] = useState('');
  const [role, setRole] = useState('');
  const [goal, setGoal] = useState('');
  const [level, setLevel] = useState('');
  const [interests, setInterests] = useState<string[]>([]);
  const [voiceEnabled, setVoiceEnabled] = useState(true);
  const [avatar, setAvatar] = useState(avatarOptions[0]);
  const [characterOutput, setCharacterOutput] = useState<'text' | 'voice'>('text');
  const [userInput, setUserInput] = useState<'choice' | 'text' | 'voice'>('choice');
  const [bio, setBio] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const progress = (step / 5) * 100;
  const canContinue = step === 1 ? Boolean(name.trim() && role && goal.trim()) : step === 2 ? Boolean(level) : step === 3 ? interests.length > 0 : true;

  const finishSetup = async () => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setError('로그인 정보가 없습니다. 다시 로그인해 주세요.'); return; }
    setSaving(true); setError('');
    const levelNumber = Math.max(1, levelOptions.findIndex((item) => item === level) + 1);
    try {
      const result = await apiClient.savePersonalizedProfile({
        userId,
        level: levelNumber,
        bio,
        preferredDifficulty: level.split(' - ')[1]?.toLowerCase() || 'intermediate',
        businessRole: role,
        learningGoals: [goal],
        interests,
        learningStyle: userInput === 'voice' ? 'auditory' : userInput === 'text' ? 'visual' : 'mixed',
        characterPreferences: { outputMode: characterOutput === 'voice' ? 1 : 0, voiceEnabled: voiceEnabled ? 1 : 0 },
        scenarioPreferences: { inputMode: userInput === 'voice' ? 2 : userInput === 'text' ? 1 : 0 },
        nativeLanguage: 'ko'
      });
      if (!result.data) throw new Error(result.error || '프로필 저장에 실패했습니다.');
      const accountResult = await apiClient.updateMyProfile({ displayName: name.trim(), avatarUrl: avatar, bio });
      if (!accountResult.data) throw new Error(accountResult.error || '계정 프로필 저장에 실패했습니다.');
      localStorage.setItem('displayName', name.trim());
      localStorage.setItem('businessRole', role);
      localStorage.setItem('biztalk_user_bio', bio);
      localStorage.setItem('biztalk_avatar', avatar);
      localStorage.setItem('biztalk_profile_photo', avatar);
      localStorage.setItem('biztalk_settings', JSON.stringify({ characterOutput, userInput, ttsEnabled: voiceEnabled }));
      onComplete();
    } catch (e) { setError(e instanceof Error ? e.message : '프로필 저장에 실패했습니다.'); }
    finally { setSaving(false); }
  };

  const toggleInterest = (interest: string) => {
    setInterests(prev =>
      prev.includes(interest)
        ? prev.filter(i => i !== interest)
        : [...prev, interest]
    );
  };

  const renderStep = () => {
    switch (step) {
      case 1:
        return (
          <div className="space-y-4">
            <h2>기본 정보를 알려주세요</h2>
            <p className="text-gray-600">맞춤 학습에 사용할 정보입니다</p>
            <div className="space-y-4 mt-6">
              <div>
                <Label>이름</Label>
                <Input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Alex Johnson"
                  className="mt-2 h-12 rounded-xl bg-gray-50"
                />
              </div>
              <div>
                <Label>직무</Label>
                <div className="grid grid-cols-2 gap-2 mt-2">
                  {roleOptions.map((r) => (
                    <button
                      key={r}
                      onClick={() => setRole(r)}
                      className={`p-3 rounded-xl border-2 transition-all ${
                        role === r
                          ? 'border-primary bg-blue-50 text-primary'
                          : 'border-gray-200 text-gray-700'
                      }`}
                    >
                      {r}
                    </button>
                  ))}
                </div>
              </div>
              <div>
                <Label>학습 목표</Label>
                <Input
                  value={goal}
                  onChange={(e) => setGoal(e.target.value)}
                  placeholder="예: 영어 발표 능력 향상"
                  className="mt-2 h-12 rounded-xl bg-gray-50"
                />
              </div>
            </div>
          </div>
        );
      case 2:
        return (
          <div className="space-y-4">
            <h2>현재 영어 수준은 어떤가요?</h2>
            <p className="text-gray-600">현재 수준을 선택하세요</p>
            <div className="space-y-2 mt-6">
              {levelOptions.map((l) => (
                <button
                  key={l}
                  onClick={() => setLevel(l)}
                  className={`w-full p-4 rounded-xl border-2 transition-all text-left ${
                    level === l
                      ? 'border-primary bg-blue-50 text-primary'
                      : 'border-gray-200 text-gray-700'
                  }`}
                >
                  {l}
                </button>
              ))}
            </div>
          </div>
        );
      case 3:
        return (
          <div className="space-y-4">
            <h2>어떤 상황을 연습하고 싶나요?</h2>
            <p className="text-gray-600">여러 항목을 선택할 수 있습니다</p>
            <div className="grid grid-cols-2 gap-2 mt-6">
              {interestOptions.map((interest) => (
                <button
                  key={interest}
                  onClick={() => toggleInterest(interest)}
                  className={`p-3 rounded-xl border-2 transition-all ${
                    interests.includes(interest)
                      ? 'border-primary bg-blue-50 text-primary'
                      : 'border-gray-200 text-gray-700'
                  }`}
                >
                  {interest}
                </button>
              ))}
            </div>
          </div>
        );
      case 4:
        return (
          <div className="space-y-4">
            <h2>대화 방식 설정</h2>
            <p className="text-gray-600">원하는 입출력 방식을 선택하세요</p>
            <div className="space-y-6 mt-6">
              <div>
                <Label className="mb-3 block">캐릭터 응답 방식</Label>
                <div className="grid grid-cols-2 gap-3">
                  <button
                    onClick={() => setCharacterOutput('text')}
                    className={`p-4 rounded-xl border-2 transition-all ${
                      characterOutput === 'text'
                        ? 'border-primary bg-blue-50'
                        : 'border-gray-200'
                    }`}
                  >
                    <MessageSquare size={24} className={`mx-auto mb-2 ${characterOutput === 'text' ? 'text-primary' : 'text-gray-400'}`} />
                    <p className="text-sm">텍스트</p>
                    <p className="text-xs text-gray-500 mt-1">화면에서 응답을 읽어요</p>
                  </button>
                  <button
                    onClick={() => setCharacterOutput('voice')}
                    className={`p-4 rounded-xl border-2 transition-all ${
                      characterOutput === 'voice'
                        ? 'border-primary bg-blue-50'
                        : 'border-gray-200'
                    }`}
                  >
                    <Volume2 size={24} className={`mx-auto mb-2 ${characterOutput === 'voice' ? 'text-primary' : 'text-gray-400'}`} />
                    <p className="text-sm">음성 듣기(TTS)</p>
                    <p className="text-xs text-gray-500 mt-1">캐릭터의 영어 응답을 들어요</p>
                  </button>
                </div>
              </div>

              <div>
                <Label className="mb-3 block">내 응답 방식</Label>
                <div className="grid grid-cols-3 gap-2">
                  <button
                    onClick={() => setUserInput('choice')}
                    className={`p-3 rounded-xl border-2 transition-all ${
                      userInput === 'choice'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-sm">선택지</p>
                  </button>
                  <button
                    onClick={() => setUserInput('text')}
                    className={`p-3 rounded-xl border-2 transition-all ${
                      userInput === 'text'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-sm">직접 입력</p>
                  </button>
                  <button
                    onClick={() => setUserInput('voice')}
                    className={`p-3 rounded-xl border-2 transition-all ${
                      userInput === 'voice'
                        ? 'border-primary bg-blue-50 text-primary'
                        : 'border-gray-200 text-gray-700'
                    }`}
                  >
                    <p className="text-sm">음성 입력(STT)</p>
                  </button>
                </div>
                <p className="text-xs text-gray-500 mt-2">
                  💡 You can change these settings anytime during scenarios
                </p>
              </div>
            </div>
          </div>
        );
      case 5:
        return (
          <div className="space-y-4">
            <h2>마지막 설정</h2>
            <p className="text-gray-600">프로필을 완성하세요</p>
            <div className="space-y-6 mt-6">
              <div>
                <Label>아바타 선택</Label>
                <div className="grid grid-cols-4 gap-3 mt-2">
                  {avatarOptions.map((av) => (
                    <button
                      key={av}
                      onClick={() => setAvatar(av)}
                      className={`aspect-square overflow-hidden rounded-2xl border-2 flex items-center justify-center transition-all ${
                        avatar === av
                          ? 'border-primary bg-blue-50 scale-110'
                          : 'border-gray-200'
                      }`}
                    >
                      <img src={av} alt="프로필 사진 예시" className="h-full w-full object-cover" />
                    </button>
                  ))}
                </div>
              </div>
              <div>
                <Label>자기소개(선택)</Label>
                <textarea
                  value={bio}
                  onChange={(event) => setBio(event.target.value)}
                  placeholder="간단한 자기소개를 입력하세요"
                  className="w-full mt-2 p-3 rounded-xl bg-gray-50 border border-gray-200 min-h-[100px]"
                />
              </div>
            </div>
          </div>
        );
    }
  };

  return (
    <div className="h-full flex flex-col bg-white">
      {/* Progress bar */}
      <div className="px-6 pt-6 pb-4">
        <div className="flex items-center justify-between mb-2">
          <span className="text-sm text-gray-600">Step {step} of 5</span>
          <span className="text-sm text-gray-600">{Math.round(progress)}%</span>
        </div>
        <Progress value={progress} className="h-2" />
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto px-6 pb-6">
        {renderStep()}
      </div>

      {/* Navigation buttons */}
      <div className="px-6 pb-6 pt-4 bg-white border-t border-gray-100">
        <div className="flex gap-3">
          {step > 1 && (
            <Button
              onClick={() => setStep(step - 1)}
              variant="outline"
              className="w-20 h-14 rounded-xl"
            >
              <ChevronLeft size={20} />
            </Button>
          )}
          <Button
            onClick={() => step < 5 ? (canContinue && setStep(step + 1)) : void finishSetup()}
            disabled={!canContinue || saving}
            className="flex-1 h-14 rounded-xl bg-primary hover:bg-primary/90"
          >
            {step === 5 ? (saving ? 'Saving...' : 'Complete Setup') : 'Next'}
            <ChevronRight className="ml-2" size={20} />
          </Button>
        </div>
        {error && <p className="mt-3 text-sm text-red-600 text-center">{error}</p>}
      </div>
    </div>
  );
}
