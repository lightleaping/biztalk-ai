import React, { useEffect, useState } from 'react';
import { Button } from '../components/ui/button';
import { Card } from '../components/ui/card';
import { ArrowLeft, Globe, Volume2, Mic, MessageSquare, Award, LogOut, ChevronRight } from 'lucide-react';
import { apiClient } from '../lib/api';

interface SettingsScreenProps {
  onBack: () => void;
  onLogout: () => void;
  onEditProfile: () => void;
  onChangePassword: () => void;
}

export function SettingsScreen({ onBack, onLogout, onEditProfile, onChangePassword }: SettingsScreenProps) {
  const stored = (() => { try { return JSON.parse(localStorage.getItem('biztalk_settings') || '{}'); } catch { return {}; } })();
  const [sttEnabled, setSttEnabled] = useState(stored.sttEnabled ?? true);
  const [ttsEnabled, setTtsEnabled] = useState(stored.ttsEnabled ?? true);
  const [subtitles, setSubtitles] = useState(stored.subtitles ?? true);
  const [difficulty, setDifficulty] = useState(stored.difficulty || 'Intermediate');
  const [characterOutput, setCharacterOutput] = useState<'text' | 'voice'>(stored.characterOutput || 'text');
  const [userInput, setUserInput] = useState<'choice' | 'text' | 'voice'>(stored.userInput || 'choice');
  const [legalNotice, setLegalNotice] = useState<'privacy' | 'terms' | null>(null);
  const [profileLoaded, setProfileLoaded] = useState(false);
  const [saveState, setSaveState] = useState<'idle' | 'saving' | 'saved' | 'error'>('idle');

  useEffect(() => {
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) { setProfileLoaded(true); return; }
    void apiClient.getPersonalizedProfile(userId).then((result) => {
      const profile = result.data?.profile;
      if (profile) {
        const outputMode = Number(profile.characterPreferences?.outputMode ?? 0);
        const inputMode = Number(profile.scenarioPreferences?.inputMode ?? 0);
        setCharacterOutput(outputMode === 1 ? 'voice' : 'text');
        setUserInput(inputMode === 2 ? 'voice' : inputMode === 1 ? 'text' : 'choice');
        const level = String(profile.preferredDifficulty || 'intermediate').toLowerCase();
        setDifficulty(level === 'beginner' ? 'Beginner' : level === 'advanced' ? 'Advanced' : 'Intermediate');
      }
    }).finally(() => setProfileLoaded(true));
  }, []);

  useEffect(() => {
    localStorage.setItem('biztalk_settings', JSON.stringify({ language: 'KR', sttEnabled, ttsEnabled, subtitles, difficulty, characterOutput, userInput }));
    if (!profileLoaded) return;
    const userId = Number(localStorage.getItem('userId') || '0');
    if (!userId) return;
    setSaveState('saving');
    const timer = window.setTimeout(() => {
      void apiClient.savePersonalizedProfile({
        userId,
        preferredDifficulty: difficulty.toLowerCase(),
        characterPreferences: { outputMode: characterOutput === 'voice' ? 1 : 0, voiceEnabled: ttsEnabled ? 1 : 0 },
        scenarioPreferences: { inputMode: userInput === 'voice' ? 2 : userInput === 'text' ? 1 : 0, sttEnabled: sttEnabled ? 1 : 0, subtitles: subtitles ? 1 : 0 },
      }).then((result) => setSaveState(result.success ? 'saved' : 'error'));
    }, 500);
    return () => window.clearTimeout(timer);
  }, [sttEnabled, ttsEnabled, subtitles, difficulty, characterOutput, userInput, profileLoaded]);

  const Toggle = ({ enabled, onChange }: { enabled: boolean; onChange: () => void }) => (
    <button
      onClick={onChange}
      className={`w-12 h-7 rounded-full transition-colors relative ${
        enabled ? 'bg-primary' : 'bg-gray-300'
      }`}
    >
      <div
        className={`absolute top-1 w-5 h-5 bg-white rounded-full transition-transform ${
          enabled ? 'right-1' : 'left-1'
        }`}
      />
    </button>
  );

  return (
    <div className="h-full flex flex-col bg-slate-50">
      {/* Header */}
      <div className="app-page-header">
        <div className="flex items-center gap-4">
          <button onClick={onBack} className="app-icon-button -ml-2">
            <ArrowLeft size={22} />
          </button>
          <h2 className="app-page-title">설정</h2>
          <span className={`ml-auto text-xs ${saveState === 'error' ? 'text-red-600' : 'text-gray-500'}`} role="status">
            {saveState === 'saving' ? '저장 중…' : saveState === 'saved' ? '계정에 저장됨' : saveState === 'error' ? '저장 실패 · 다시 변경해 주세요' : ''}
          </span>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto px-6 py-6">
        {/* Language & Region */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center gap-3 mb-4">
            <Globe size={24} className="text-primary" />
            <h3>언어 및 지역</h3>
          </div>
          <div className="space-y-3">
            <div className="flex items-center justify-between p-4 bg-gray-50 rounded-xl">
              <span className="text-sm">앱 표시 언어</span>
              <span className="px-3 py-2 bg-white border-2 border-gray-200 rounded-lg text-sm">한국어</span>
            </div>
          </div>
        </Card>

        {/* Interaction Preferences */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center gap-3 mb-4">
            <MessageSquare size={24} className="text-primary" />
            <h3>대화 방식</h3>
          </div>
          <div className="space-y-4">
            <div className="p-4 bg-gray-50 rounded-xl">
              <label className="text-sm mb-3 block">캐릭터 응답 방식</label>
              <div className="grid grid-cols-2 gap-2">
                <button
                  onClick={() => setCharacterOutput('text')}
                  className={`min-h-12 px-3 rounded-xl text-base font-medium transition-all ${
                    characterOutput === 'text'
                      ? 'bg-primary text-white'
                      : 'bg-white text-gray-700 border-2 border-gray-200'
                  }`}
                >
                  텍스트만
                </button>
                <button
                  onClick={() => setCharacterOutput('voice')}
                  className={`min-h-12 px-3 rounded-xl text-base font-medium transition-all ${
                    characterOutput === 'voice'
                      ? 'bg-primary text-white'
                      : 'bg-white text-gray-700 border-2 border-gray-200'
                  }`}
                >
                  음성으로 듣기
                </button>
              </div>
            </div>
            <div className="p-4 bg-gray-50 rounded-xl">
              <label className="text-sm mb-3 block">내 응답 방식</label>
              <div className="grid grid-cols-3 gap-2">
                <button
                  onClick={() => setUserInput('choice')}
                  className={`min-h-12 px-2 rounded-xl text-base font-medium transition-all ${
                    userInput === 'choice'
                      ? 'bg-primary text-white'
                      : 'bg-white text-gray-700 border-2 border-gray-200'
                  }`}
                >
                  선택지
                </button>
                <button
                  onClick={() => setUserInput('text')}
                  className={`min-h-12 px-2 rounded-xl text-base font-medium transition-all ${
                    userInput === 'text'
                      ? 'bg-primary text-white'
                      : 'bg-white text-gray-700 border-2 border-gray-200'
                  }`}
                >
                  직접 입력
                </button>
                <button
                  onClick={() => setUserInput('voice')}
                  className={`min-h-12 px-2 rounded-xl text-base font-medium transition-all ${
                    userInput === 'voice'
                      ? 'bg-primary text-white'
                      : 'bg-white text-gray-700 border-2 border-gray-200'
                  }`}
                >
                  음성 입력
                </button>
              </div>
            </div>
          </div>
        </Card>

        {/* Audio Settings */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center gap-3 mb-4">
            <Volume2 size={24} className="text-primary" />
            <h3>음성 설정</h3>
          </div>
          <div className="space-y-3">
            <div className="flex items-center justify-between p-4 bg-gray-50 rounded-xl">
              <div className="flex items-center gap-3">
                <Mic size={20} className="text-gray-600" />
                <span className="text-sm">음성 입력(STT)</span>
              </div>
              <Toggle enabled={sttEnabled} onChange={() => setSttEnabled(!sttEnabled)} />
            </div>
            <div className="flex items-center justify-between p-4 bg-gray-50 rounded-xl">
              <div className="flex items-center gap-3">
                <Volume2 size={20} className="text-gray-600" />
                <span className="text-sm">음성 듣기(TTS)</span>
              </div>
              <Toggle enabled={ttsEnabled} onChange={() => setTtsEnabled(!ttsEnabled)} />
            </div>
            <div className="flex items-center justify-between p-4 bg-gray-50 rounded-xl">
              <div className="flex items-center gap-3">
                <MessageSquare size={20} className="text-gray-600" />
                <span className="text-sm">자막</span>
              </div>
              <Toggle enabled={subtitles} onChange={() => setSubtitles(!subtitles)} />
            </div>
          </div>
        </Card>

        {/* Learning Preferences */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <div className="flex items-center gap-3 mb-4">
            <Award size={24} className="text-primary" />
            <h3>학습 설정</h3>
          </div>
          <div className="space-y-3">
            <div className="p-4 bg-gray-50 rounded-xl">
              <div className="flex items-center justify-between mb-3">
                <span className="text-sm">난이도</span>
              </div>
              <div className="grid grid-cols-3 gap-2">
                {['Beginner', 'Intermediate', 'Advanced'].map((level) => (
                  <button
                    key={level}
                    onClick={() => setDifficulty(level)}
                    className={`min-h-12 px-3 rounded-xl text-base font-medium transition-all ${
                      difficulty === level
                        ? 'bg-primary text-white'
                        : 'bg-white text-gray-700 border-2 border-gray-200'
                    }`}
                  >
                    {{ Beginner: '초급', Intermediate: '중급', Advanced: '고급' }[level]}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </Card>

        {/* Account */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <h3 className="mb-4">계정</h3>
          <div className="space-y-2">
            <button onClick={onEditProfile} className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors">
              <span className="text-sm">프로필 수정</span>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button onClick={onChangePassword} className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors">
              <span className="text-sm">비밀번호 변경</span>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button onClick={() => setLegalNotice('privacy')} className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors">
              <span className="text-sm">개인정보 처리방침</span>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
            <button onClick={() => setLegalNotice('terms')} className="w-full flex items-center justify-between p-4 bg-gray-50 hover:bg-gray-100 rounded-xl transition-colors">
              <span className="text-sm">서비스 이용약관</span>
              <ChevronRight size={20} className="text-gray-400" />
            </button>
          </div>
        </Card>

        {/* About */}
        <Card className="p-6 rounded-3xl border-2 border-gray-100 mb-4">
          <h3 className="mb-3">앱 정보</h3>
          <div className="space-y-2 text-sm text-gray-600">
            <p>BizTalk AI v1.0.0</p>
            <p>© 2026 BizTalk AI. 모든 권리 보유.</p>
          </div>
        </Card>

        {/* Logout */}
        <Button
          onClick={onLogout}
          variant="outline"
          className="w-full h-14 rounded-xl border-2 border-red-200 text-red-600 hover:bg-red-50 mb-6"
        >
          <LogOut className="mr-2" size={20} />
          로그아웃
        </Button>
        {legalNotice && <Card className="p-5 mb-6 border-primary/30"><div className="flex justify-between gap-4"><div><h3>{legalNotice === 'privacy' ? '개인정보 처리 안내' : '서비스 이용 안내'}</h3><p className="text-sm text-gray-600 mt-2">{legalNotice === 'privacy' ? '계정·학습·대화 기록은 로그인한 사용자의 학습 기능 제공을 위해 처리됩니다. 운영 배포 전 최종 개인정보처리방침 URL을 이 화면에 연결해야 합니다.' : 'BizTalk AI는 비즈니스 영어 연습과 피드백을 위한 서비스입니다. AI 응답은 학습 보조 정보이며 중요한 업무 판단은 사용자가 검토해야 합니다.'}</p></div><button onClick={() => setLegalNotice(null)} className="text-gray-500" aria-label="닫기">✕</button></div></Card>}
      </div>
    </div>
  );
}
