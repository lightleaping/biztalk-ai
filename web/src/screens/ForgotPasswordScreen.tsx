import React, { useEffect, useState } from 'react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { ArrowLeft, Mail, CheckCircle2, Send } from 'lucide-react';
import { apiClient } from '../lib/api';

interface ForgotPasswordScreenProps {
  onBack: () => void;
  onResetComplete: () => void;
  initialToken?: string;
}

export function ForgotPasswordScreen({ onBack, onResetComplete, initialToken = '' }: ForgotPasswordScreenProps) {
  const [step, setStep] = useState<'email' | 'sent' | 'reset'>(initialToken ? 'reset' : 'email');
  const [email, setEmail] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [isValidatingToken, setIsValidatingToken] = useState(Boolean(initialToken));
  const [tokenError, setTokenError] = useState('');

  useEffect(() => {
    if (!initialToken) return;
    let active = true;
    void apiClient.validatePasswordResetToken(initialToken).then((result) => {
      if (!active) return;
      setIsValidatingToken(false);
      if (!result.success || !result.data?.success) {
        setTokenError(result.data?.message || result.error || '유효하지 않은 재설정 링크입니다.');
      }
    });
    return () => { active = false; };
  }, [initialToken]);

  const handleSendReset = async () => {
    if (!email) return;
    setIsLoading(true); setError('');
    const result = await apiClient.requestPasswordReset(email.trim());
    setIsLoading(false);
    if (result.success && result.data?.success) setStep('sent');
    else setError(result.error || result.data?.message || '비밀번호 재설정 메일을 보내지 못했습니다.');
  };

  const handleConfirmReset = async () => {
    if (password.length < 8) { setError('비밀번호는 8자 이상이어야 합니다.'); return; }
    if (password !== confirmPassword) { setError('비밀번호가 일치하지 않습니다.'); return; }
    setIsLoading(true); setError('');
    const result = await apiClient.confirmPasswordReset(initialToken, password);
    setIsLoading(false);
    if (result.success && result.data?.success) onResetComplete();
    else setError(result.error || result.data?.message || '비밀번호 변경에 실패했습니다.');
  };

  return (
    <div className="h-full w-full flex flex-col bg-background">
      {/* Header */}
      <div className="px-6 pt-6 pb-4 bg-white border-b border-gray-200">
        <div className="flex items-center gap-4">
          <button onClick={onBack} className="p-2 -ml-2">
            <ArrowLeft size={24} />
          </button>
          <h2>비밀번호 재설정</h2>
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto">
        {step === 'email' ? (
          // Email Input Step
          <div className="p-6 space-y-6">
            {/* Icon */}
            <div className="flex justify-center pt-8">
              <div className="w-20 h-20 bg-gradient-to-br from-blue-100 to-cyan-100 rounded-full flex items-center justify-center">
                <Mail size={36} className="text-primary" />
              </div>
            </div>

            {/* Title & Description */}
            <div className="text-center space-y-2">
              <h1>비밀번호를 잊으셨나요?</h1>
              <p className="text-gray-600">
                Enter your email address and we'll send you instructions to reset your password.
              </p>
            </div>

            {/* Email Input */}
            <div className="space-y-4 pt-4">
              <div className="space-y-2">
                <label htmlFor="email" className="text-gray-700">
                  Email Address
                </label>
                <Input
                  id="email"
                  type="email"
                  placeholder="your.email@example.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="h-14 rounded-xl bg-gray-50 border-gray-200"
                  autoComplete="email"
                />
              </div>

              <Button
                onClick={handleSendReset}
                disabled={!email || isLoading}
                className="w-full h-14 rounded-xl bg-primary hover:bg-primary/90"
              >
                {isLoading ? (
                  <div className="flex items-center justify-center gap-2">
                    <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                    <span>전송 중...</span>
                  </div>
                ) : (
                  <div className="flex items-center justify-center gap-2">
                    <Send size={20} />
                    <span>재설정 링크 보내기</span>
                  </div>
                )}
              </Button>
              {error && <p className="p-3 rounded-xl bg-red-50 text-sm text-red-700" role="alert">{error}</p>}
            </div>

            {/* Help Text */}
            <div className="pt-8 text-center">
              <p className="text-sm text-gray-500">
                Remember your password?{' '}
                <button
                  onClick={onBack}
                  className="text-primary hover:underline"
                >
                  Back to Login
                </button>
              </p>
            </div>
          </div>
        ) : step === 'sent' ? (
          // Success Step
          <div className="p-6 space-y-6">
            {/* Success Icon */}
            <div className="flex justify-center pt-8 animate-in zoom-in-95 duration-500">
              <div className="w-20 h-20 bg-gradient-to-br from-green-100 to-emerald-100 rounded-full flex items-center justify-center">
                <CheckCircle2 size={36} className="text-green-600" />
              </div>
            </div>

            {/* Title & Description */}
            <div className="text-center space-y-2 animate-in fade-in slide-in-from-bottom-4 duration-500">
              <h1>이메일을 확인하세요</h1>
              <p className="text-gray-600">
                We've sent password reset instructions to
              </p>
              <p className="text-primary">{email}</p>
            </div>

            {/* Instructions */}
            <div className="bg-blue-50 rounded-2xl p-6 space-y-3 border border-blue-100 animate-in fade-in duration-500" style={{ animationDelay: '0.2s' }}>
              <h4 className="text-gray-900">다음 단계</h4>
              <ol className="space-y-2 text-sm text-gray-700">
                <li className="flex gap-3">
                  <span className="flex-shrink-0 w-5 h-5 bg-primary text-white rounded-full flex items-center justify-center text-xs">1</span>
                  <span>받은편지함과 스팸함을 확인하세요</span>
                </li>
                <li className="flex gap-3">
                  <span className="flex-shrink-0 w-5 h-5 bg-primary text-white rounded-full flex items-center justify-center text-xs">2</span>
                  <span>이메일의 재설정 링크를 누르세요</span>
                </li>
                <li className="flex gap-3">
                  <span className="flex-shrink-0 w-5 h-5 bg-primary text-white rounded-full flex items-center justify-center text-xs">3</span>
                  <span>새 비밀번호를 설정하세요</span>
                </li>
              </ol>
            </div>

            {/* Actions */}
            <div className="space-y-3 pt-4 animate-in fade-in duration-500" style={{ animationDelay: '0.4s' }}>
              <Button
                onClick={onResetComplete}
                className="w-full h-14 rounded-xl bg-primary hover:bg-primary/90"
              >
                Back to Login
              </Button>

              <Button
                onClick={() => setStep('email')}
                variant="outline"
                className="w-full h-14 rounded-xl border-2 border-gray-200"
              >
                Resend Email
              </Button>
            </div>

            {/* Help */}
            <div className="pt-6 text-center animate-in fade-in duration-500" style={{ animationDelay: '0.6s' }}>
              <p className="text-sm text-gray-500">
                Didn't receive the email?
              </p>
              <p className="text-xs text-gray-400 mt-2">
                Check your spam folder or try resending
              </p>
            </div>
          </div>
        ) : isValidatingToken ? (
          <div className="p-6 flex-1 flex items-center justify-center" role="status">
            <div className="text-center space-y-3">
              <div className="mx-auto w-8 h-8 border-2 border-primary/30 border-t-primary rounded-full animate-spin" />
              <p className="text-gray-600">재설정 링크를 확인하고 있습니다...</p>
            </div>
          </div>
        ) : tokenError ? (
          <div className="p-6 space-y-6 text-center pt-16">
            <div className="mx-auto w-20 h-20 rounded-full bg-red-50 flex items-center justify-center">
              <Mail size={34} className="text-red-600" />
            </div>
            <div><h1>사용할 수 없는 링크입니다</h1><p className="text-gray-600 mt-2" role="alert">{tokenError}</p></div>
            <Button onClick={onResetComplete} className="w-full h-14 rounded-xl">로그인 화면으로</Button>
          </div>
        ) : (
          <div className="p-6 space-y-6">
            <div className="text-center pt-8"><h1>새 비밀번호 설정</h1><p className="text-gray-600 mt-2">8자 이상의 새 비밀번호를 입력하세요.</p></div>
            <div className="space-y-3">
              <Input type="password" value={password} onChange={e => setPassword(e.target.value)} placeholder="새 비밀번호" autoComplete="new-password" className="h-14 rounded-xl"/>
              <Input type="password" value={confirmPassword} onChange={e => setConfirmPassword(e.target.value)} placeholder="새 비밀번호 확인" autoComplete="new-password" className="h-14 rounded-xl"/>
              {error && <p className="p-3 rounded-xl bg-red-50 text-sm text-red-700" role="alert">{error}</p>}
              <Button onClick={() => void handleConfirmReset()} disabled={isLoading || password.length < 8 || !confirmPassword} className="w-full h-14 rounded-xl">{isLoading ? '변경 중...' : '비밀번호 변경'}</Button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
