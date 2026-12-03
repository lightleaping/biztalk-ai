import React, { useEffect, useRef, useState } from 'react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { Label } from '../components/ui/label';
import { Chrome, UserCircle } from 'lucide-react';
import { apiClient } from '../lib/api';

interface LoginScreenProps {
  onLogin: () => void;
  onSignUp: () => void;
  onForgotPassword: () => void;
}

export function LoginScreen({ onLogin, onSignUp, onForgotPassword }: LoginScreenProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const googleButtonRef = useRef<HTMLDivElement>(null);
  const googleClientId = (import.meta as any).env?.VITE_GOOGLE_CLIENT_ID?.trim();

  useEffect(() => {
    if (!googleClientId || !googleButtonRef.current) return;

    const initializeGoogle = () => {
      const google = (window as any).google;
      if (!google?.accounts?.id || !googleButtonRef.current) return;
      google.accounts.id.initialize({
        client_id: googleClientId,
        callback: async ({ credential }: { credential: string }) => {
          setIsLoading(true);
          setError('');
          const result = await apiClient.googleLogin(credential);
          setIsLoading(false);
          if (result.success && result.data?.accessToken) onLogin();
          else setError(result.error || result.data?.message || 'Google 로그인에 실패했습니다.');
        },
      });
      googleButtonRef.current.innerHTML = '';
      google.accounts.id.renderButton(googleButtonRef.current, {
        theme: 'outline', size: 'large', width: 345, text: 'signin_with', shape: 'rectangular',
      });
    };

    const existing = document.querySelector<HTMLScriptElement>('script[data-google-identity]');
    if (existing) {
      if ((window as any).google) initializeGoogle();
      else existing.addEventListener('load', initializeGoogle, { once: true });
      return;
    }
    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.defer = true;
    script.dataset.googleIdentity = 'true';
    script.onload = initializeGoogle;
    script.onerror = () => setError('Google 로그인 모듈을 불러오지 못했습니다. 인터넷 연결을 확인해주세요.');
    document.head.appendChild(script);
  }, [googleClientId, onLogin]);

  const handleLogin = async () => {
    if (!email.trim() || !password) {
      setError('이메일과 비밀번호를 입력해주세요.');
      return;
    }

    setIsLoading(true);
    setError('');
    const result = await apiClient.login(email.trim(), password);
    setIsLoading(false);

    if (result.success && result.data?.accessToken) {
      onLogin();
    } else {
      setError(result.error || result.data?.message || '로그인에 실패했습니다.');
    }
  };

  const handleGuestLogin = async () => {
    setIsLoading(true);
    setError('');
    const result = await apiClient.guestLogin();
    setIsLoading(false);

    if (result.success && result.data?.accessToken) {
      onLogin();
    } else {
      setError(result.error || result.data?.message || '게스트 로그인에 실패했습니다.');
    }
  };

  return (
    <div className="min-h-full flex flex-col bg-gradient-to-b from-blue-50 to-white overflow-y-auto">
      <div className="flex-1 flex flex-col justify-center px-5 py-5 sm:px-6 sm:py-8">
        {/* Logo/Title */}
        <div className="text-center mb-6 sm:mb-10">
          <div className="w-16 h-16 sm:w-20 sm:h-20 bg-primary rounded-2xl sm:rounded-3xl flex items-center justify-center mx-auto mb-3 sm:mb-4 shadow-lg">
            <span className="text-3xl sm:text-4xl">💼</span>
          </div>
          <h1>BizTalk AI</h1>
          <p className="text-gray-600 mt-2">다시 만나 반가워요. 로그인해 주세요.</p>
        </div>

        {/* Login Card */}
        <div className="bg-white rounded-3xl p-5 sm:p-6 shadow-lg mb-4 sm:mb-6">
          <div className="space-y-3 sm:space-y-4">
            <div>
              <Label htmlFor="email">이메일</Label>
              <Input
                id="email"
                type="email"
                placeholder="your.email@company.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1.5 h-11 sm:mt-2 sm:h-12 rounded-xl bg-gray-50 border-gray-200"
              />
            </div>
            <div>
              <Label htmlFor="password">비밀번호</Label>
              <Input
                id="password"
                type="password"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="mt-1.5 h-11 sm:mt-2 sm:h-12 rounded-xl bg-gray-50 border-gray-200"
              />
            </div>
            <button
              onClick={onForgotPassword}
              className="text-primary text-sm"
            >
              비밀번호를 잊으셨나요?
            </button>
          </div>

          <Button
            onClick={handleLogin}
            disabled={isLoading}
            className="w-full h-12 sm:h-14 rounded-xl bg-primary hover:bg-primary/90 mt-4 sm:mt-6"
          >
            {isLoading ? '로그인 중...' : '로그인'}
          </Button>
          {error && <p className="mt-3 text-sm text-red-600" role="alert">{error}</p>}
        </div>

        {/* Alternative login methods */}
        <div className="space-y-3">
          {googleClientId ? (
            <div ref={googleButtonRef} className="w-full min-h-11 flex justify-center" aria-label="Google 로그인" />
          ) : (
            <Button
              variant="outline"
              className="w-full h-12 sm:h-14 rounded-xl border-2 border-gray-200"
              onClick={() => setError('Google 로그인을 사용하려면 web/.env.local에 VITE_GOOGLE_CLIENT_ID를 설정해주세요.')}
            >
              <Chrome className="mr-2" size={20} />
              Google 로그인 연결하기
            </Button>
          )}
          <Button
            variant="outline"
            onClick={handleGuestLogin}
            disabled={isLoading}
            className="w-full h-12 sm:h-14 rounded-xl border-2 border-gray-200"
          >
            <UserCircle className="mr-2" size={20} />
            게스트로 시작
          </Button>
        </div>

        {/* Sign up link */}
        <div className="text-center mt-5 sm:mt-8 pb-2">
          <span className="text-gray-600">아직 계정이 없나요? </span>
          <button onClick={onSignUp} className="text-primary">
            회원가입
          </button>
        </div>
      </div>
    </div>
  );
}
