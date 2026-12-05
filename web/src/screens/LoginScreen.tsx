import React, { useEffect, useRef, useState } from 'react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { Label } from '../components/ui/label';
import { Chrome, UserCircle, Settings2, Link2 } from 'lucide-react';
import { apiClient } from '../lib/api';
import { getApiConfig, getServerConfigPublic, setEnvironmentModeAndReconnect, setServerConfigPublic } from '../lib/api-config';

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
  const [showServerSetup, setShowServerSetup] = useState(false);
  const [serverUrl, setServerUrl] = useState(() => getServerConfigPublic('remote') || getApiConfig().baseUrl || '');
  const [serverStatus, setServerStatus] = useState('');
  const [checkingServer, setCheckingServer] = useState(false);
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
      const availableWidth = Math.max(240, Math.floor(googleButtonRef.current.clientWidth));
      google.accounts.id.renderButton(googleButtonRef.current, {
        theme: 'outline', size: 'large', width: availableWidth, text: 'signin_with', shape: 'pill',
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

  const saveAndCheckServer = async () => {
    const normalized = serverUrl.trim().replace(/\/+$/, '');
    if (!/^https:\/\/[a-z0-9.-]+(?::\d+)?$/i.test(normalized) && !/^http:\/\/(localhost|10\.0\.2\.2|127\.0\.0\.1)(?::\d+)?$/i.test(normalized)) {
      setServerStatus('HTTPS 터널 주소를 확인해 주세요. 예: https://example.trycloudflare.com');
      return;
    }
    setCheckingServer(true);
    setServerStatus('서버 연결을 확인하고 있어요.');
    try {
      const controller = new AbortController();
      const timeout = window.setTimeout(() => controller.abort(), 12000);
      const response = await fetch(`${normalized}/health`, { signal: controller.signal });
      window.clearTimeout(timeout);
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      setEnvironmentModeAndReconnect('remote');
      setServerConfigPublic('remote', normalized);
      setServerStatus('서버 연결 완료');
    } catch {
      setServerStatus('서버에 연결하지 못했습니다. PC의 백엔드와 HTTPS 터널이 실행 중인지 확인해 주세요.');
    } finally {
      setCheckingServer(false);
    }
  };

  return (
    <div className="h-full min-h-0 flex flex-col bg-gradient-to-b from-blue-50 to-white overflow-y-auto">
      <main className="login-page-main min-h-full w-full max-w-md mx-auto px-4 py-6 pb-[max(1.5rem,env(safe-area-inset-bottom))] sm:px-6 flex flex-col justify-start">
        {/* Logo/Title */}
        <div className="login-page-hero text-center mb-3">
          <div className="w-12 h-12 bg-primary rounded-2xl flex items-center justify-center mx-auto mb-2 shadow-md">
            <span className="text-xl" aria-hidden="true">💼</span>
          </div>
          <h1 className="text-2xl font-bold leading-tight tracking-tight">BizTalk AI</h1>
          <p className="text-sm leading-5 text-gray-600 mt-1">다시 만나 반가워요. 로그인해 주세요.</p>
        </div>

        {/* Login Card */}
        <section className="login-page-card mb-3 bg-transparent p-0 shadow-none" aria-label="이메일 로그인">
          <div className="space-y-2">
            <div>
              <Label htmlFor="email">이메일</Label>
              <Input
                id="email"
                type="email"
                placeholder="your.email@company.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="mt-1 h-11 rounded-xl bg-gray-50 border-gray-300 text-base"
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
                className="mt-1 h-11 rounded-xl bg-gray-50 border-gray-300 text-base"
              />
            </div>
            <button
              onClick={onForgotPassword}
              className="block ml-auto min-h-8 py-1 text-primary text-sm font-medium"
            >
              비밀번호를 잊으셨나요?
            </button>
          </div>

          <Button
            onClick={handleLogin}
            disabled={isLoading}
            className="w-full h-11 rounded-xl bg-primary hover:bg-primary/90 mt-2 text-base font-semibold"
          >
            {isLoading ? '로그인 중...' : '로그인'}
          </Button>
          {error && <p className="mt-3 rounded-xl border border-red-200 bg-red-50 p-3 text-base leading-6 text-red-800" role="alert">{error}</p>}
        </section>

        {/* Alternative login methods */}
        <section className="login-page-alternatives space-y-2" aria-label="다른 로그인 방법">
          {googleClientId ? (
            <div className="h-11 w-full overflow-hidden rounded-full bg-white">
              <div ref={googleButtonRef} className="flex h-11 w-full items-center justify-center [&>div]:!w-full [&_iframe]:!w-full" aria-label="Google 로그인" />
            </div>
          ) : (
            <Button
              variant="outline"
              className="w-full h-11 rounded-full border border-gray-300 bg-white text-base font-semibold"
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
            className="w-full h-11 rounded-full border border-gray-300 bg-white text-base font-semibold"
          >
            <UserCircle className="mr-2" size={20} />
            게스트로 시작
          </Button>
          <p className="login-page-guest-note rounded-2xl bg-blue-50 px-4 py-3 text-center text-xs leading-5 text-slate-600"><b className="text-primary">게스트는 즉석 시나리오 체험만 가능해요.</b><br/>기록 저장, 복습, 배지, 스토리, 커뮤니티와 캐릭터 관계 기능은 로그인 후 이용할 수 있습니다.</p>
        </section>

        {/* Sign up link */}
        <div className="login-page-signup flex min-h-10 flex-wrap items-center justify-center gap-x-1 text-center mt-2 px-2 text-sm leading-5">
          <span className="text-gray-600">아직 계정이 없나요?</span>
          <button onClick={onSignUp} className="min-h-9 px-1 py-1.5 text-primary font-semibold">
            회원가입
          </button>
        </div>
        <section className="login-page-server mt-5 border-t border-slate-200 pt-4" aria-label="서버 연결 설정">
          <button type="button" onClick={() => setShowServerSetup(value => !value)} className="mx-auto flex min-h-10 items-center justify-center gap-2 rounded-full border border-slate-200 bg-white px-5 text-xs font-semibold text-slate-500 shadow-sm"><Settings2 size={15}/>{showServerSetup ? '서버 연결 설정 닫기' : '서버 연결 설정'}</button>
          {showServerSetup && <div className="mt-3 rounded-2xl border border-slate-200 bg-white p-3 shadow-sm"><Label htmlFor="server-url" className="text-xs">전달받은 HTTPS 서버 주소</Label><div className="mt-1 flex gap-2"><Input id="server-url" type="url" value={serverUrl} onChange={event => setServerUrl(event.target.value)} placeholder="https://example.trycloudflare.com" className="h-10 min-w-0 flex-1 rounded-xl text-sm"/><Button type="button" onClick={() => void saveAndCheckServer()} disabled={checkingServer} className="h-10 shrink-0 rounded-xl px-3 text-sm"><Link2 size={15} className="mr-1"/>{checkingServer ? '확인 중' : '연결'}</Button></div>{serverStatus && <p className={`mt-2 text-xs leading-5 ${serverStatus === '서버 연결 완료' ? 'text-emerald-700' : 'text-slate-600'}`} role="status">{serverStatus}</p>}</div>}
        </section>
      </main>
    </div>
  );
}
