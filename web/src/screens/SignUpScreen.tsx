import React, { useState, useRef } from 'react';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { ArrowLeft, Eye, EyeOff, Upload, Camera, Check, Mail, User, Lock } from 'lucide-react';
import { ImageWithFallback } from '../components/figma/ImageWithFallback';
import { apiClient } from '../lib/api';

interface SignUpScreenProps {
  onBack: () => void;
  onSignUpComplete: () => void;
}

export function SignUpScreen({ onBack, onSignUpComplete }: SignUpScreenProps) {
  const [step, setStep] = useState<'credentials' | 'photo'>('credentials');
  
  // Credentials
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [serverError, setServerError] = useState('');
  
  // Profile Photo
  const [profilePhoto, setProfilePhoto] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);

  // Validation
  const [errors, setErrors] = useState<{
    username?: string;
    email?: string;
    password?: string;
    confirmPassword?: string;
  }>({});

  const validateCredentials = () => {
    const newErrors: typeof errors = {};

    if (!username.trim()) {
      newErrors.username = 'Username is required';
    } else if (username.length < 3) {
      newErrors.username = 'Username must be at least 3 characters';
    }

    if (!email.trim()) {
      newErrors.email = 'Email is required';
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      newErrors.email = 'Please enter a valid email';
    }

    if (!password) {
      newErrors.password = 'Password is required';
    } else if (password.length < 8) {
      newErrors.password = 'Password must be at least 8 characters';
    }

    if (password !== confirmPassword) {
      newErrors.confirmPassword = 'Passwords do not match';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleContinue = () => {
    if (validateCredentials()) {
      setStep('photo');
    }
  };

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      const reader = new FileReader();
      reader.onloadend = () => {
        setProfilePhoto(reader.result as string);
      };
      reader.readAsDataURL(file);
    }
  };

  const handleRemovePhoto = () => {
    setProfilePhoto(null);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleComplete = async () => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    setServerError('');
    const result = await apiClient.signup(email.trim(), password, username.trim());
    setIsSubmitting(false);

    if (result.success && result.data?.success) {
      localStorage.setItem('displayName', username.trim());
      if (profilePhoto) {
        localStorage.setItem('biztalk_profile_photo', profilePhoto);
        await apiClient.updateMyProfile({ avatarUrl: profilePhoto });
      }
      onSignUpComplete();
    } else {
      setServerError(result.error || result.data?.message || '회원가입에 실패했습니다.');
    }
  };

  return (
    <div className="h-full w-full flex flex-col bg-background">
      {/* Header */}
      <div className="px-6 pt-6 pb-4 bg-white border-b border-gray-200">
        <div className="flex items-center gap-4">
          <button 
            onClick={step === 'credentials' ? onBack : () => setStep('credentials')} 
            className="p-2 -ml-2"
          >
            <ArrowLeft size={24} />
          </button>
          <div className="flex-1">
            <h2>계정 만들기</h2>
            <p className="text-sm text-gray-500">Step {step === 'credentials' ? '1' : '2'} of 2</p>
          </div>
        </div>
      </div>

      {/* Progress Indicator */}
      <div className="px-6 py-3 bg-white border-b border-gray-200">
        <div className="flex gap-2">
          <div className={`flex-1 h-1 rounded-full transition-all ${
            step === 'credentials' ? 'bg-primary' : 'bg-primary'
          }`} />
          <div className={`flex-1 h-1 rounded-full transition-all ${
            step === 'photo' ? 'bg-primary' : 'bg-gray-200'
          }`} />
        </div>
      </div>

      {/* Content */}
      <div className="flex-1 overflow-y-auto">
        {step === 'credentials' ? (
          // Step 1: Credentials
          <div className="p-6 space-y-6">
            {/* Icon */}
            <div className="flex justify-center pt-4">
              <div className="w-20 h-20 bg-gradient-to-br from-blue-100 to-cyan-100 rounded-full flex items-center justify-center">
                <User size={36} className="text-primary" />
              </div>
            </div>

            {/* Title */}
            <div className="text-center">
              <h1>BizTalk AI에 오신 것을 환영합니다</h1>
              <p className="text-gray-600 mt-2">
                Create your account to start learning
              </p>
            </div>

            {/* Form */}
            <div className="space-y-4 pt-2">
              {/* Username */}
              <div className="space-y-2">
                <label htmlFor="username" className="text-gray-700">
                  Username
                </label>
                <div className="relative">
                  <Input
                    id="username"
                    type="text"
                    placeholder="사용자 이름을 입력하세요"
                    value={username}
                    onChange={(e) => {
                      setUsername(e.target.value);
                      if (errors.username) {
                        setErrors({ ...errors, username: undefined });
                      }
                    }}
                    className={`h-14 rounded-xl bg-gray-50 border-gray-200 pl-12 ${
                      errors.username ? 'border-red-500' : ''
                    }`}
                    autoComplete="username"
                  />
                  <User size={20} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                </div>
                {errors.username && (
                  <p className="text-sm text-red-500">{errors.username}</p>
                )}
              </div>

              {/* Email */}
              <div className="space-y-2">
                <label htmlFor="email" className="text-gray-700">
                  Email
                </label>
                <div className="relative">
                  <Input
                    id="email"
                    type="email"
                    placeholder="your.email@example.com"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      if (errors.email) {
                        setErrors({ ...errors, email: undefined });
                      }
                    }}
                    className={`h-14 rounded-xl bg-gray-50 border-gray-200 pl-12 ${
                      errors.email ? 'border-red-500' : ''
                    }`}
                    autoComplete="email"
                  />
                  <Mail size={20} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                </div>
                {errors.email && (
                  <p className="text-sm text-red-500">{errors.email}</p>
                )}
              </div>

              {/* Password */}
              <div className="space-y-2">
                <label htmlFor="password" className="text-gray-700">
                  Password
                </label>
                <div className="relative">
                  <Input
                    id="password"
                    type={showPassword ? 'text' : 'password'}
                    placeholder="안전한 비밀번호를 입력하세요"
                    value={password}
                    onChange={(e) => {
                      setPassword(e.target.value);
                      if (errors.password) {
                        setErrors({ ...errors, password: undefined });
                      }
                    }}
                    className={`h-14 rounded-xl bg-gray-50 border-gray-200 pl-12 pr-12 ${
                      errors.password ? 'border-red-500' : ''
                    }`}
                    autoComplete="new-password"
                  />
                  <Lock size={20} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    {showPassword ? <EyeOff size={20} /> : <Eye size={20} />}
                  </button>
                </div>
                {errors.password && (
                  <p className="text-sm text-red-500">{errors.password}</p>
                )}
                <p className="text-xs text-gray-500">
                  Must be at least 8 characters
                </p>
              </div>

              {/* Confirm Password */}
              <div className="space-y-2">
                <label htmlFor="confirmPassword" className="text-gray-700">
                  Confirm Password
                </label>
                <div className="relative">
                  <Input
                    id="confirmPassword"
                    type={showConfirmPassword ? 'text' : 'password'}
                    placeholder="비밀번호를 다시 입력하세요"
                    value={confirmPassword}
                    onChange={(e) => {
                      setConfirmPassword(e.target.value);
                      if (errors.confirmPassword) {
                        setErrors({ ...errors, confirmPassword: undefined });
                      }
                    }}
                    className={`h-14 rounded-xl bg-gray-50 border-gray-200 pl-12 pr-12 ${
                      errors.confirmPassword ? 'border-red-500' : ''
                    }`}
                    autoComplete="new-password"
                  />
                  <Lock size={20} className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" />
                  <button
                    type="button"
                    onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
                  >
                    {showConfirmPassword ? <EyeOff size={20} /> : <Eye size={20} />}
                  </button>
                </div>
                {errors.confirmPassword && (
                  <p className="text-sm text-red-500">{errors.confirmPassword}</p>
                )}
              </div>
            </div>

            {/* Terms */}
            <div className="pt-2">
              <p className="text-xs text-gray-500 text-center">
                By creating an account, you agree to our{' '}
                <button className="text-primary hover:underline">서비스 이용약관</button>
                {' '}and{' '}
                <button className="text-primary hover:underline">개인정보 처리방침</button>
              </p>
            </div>

            {/* Continue Button */}
            <Button
              onClick={handleContinue}
              className="w-full h-14 rounded-xl bg-primary hover:bg-primary/90"
            >
              계속
            </Button>

            {/* Login Link */}
            <div className="text-center">
              <p className="text-sm text-gray-600">
                Already have an account?{' '}
                <button onClick={onBack} className="text-primary hover:underline">
                  Log in
                </button>
              </p>
            </div>
          </div>
        ) : (
          // Step 2: Profile Photo
          <div className="p-6 space-y-6">
            {/* Icon */}
            <div className="flex justify-center pt-4">
              <div className="w-20 h-20 bg-gradient-to-br from-purple-100 to-pink-100 rounded-full flex items-center justify-center">
                <Camera size={36} className="text-purple-600" />
              </div>
            </div>

            {/* Title */}
            <div className="text-center">
              <h1>프로필 사진 추가</h1>
              <p className="text-gray-600 mt-2">
                Help others recognize you (optional)
              </p>
            </div>

            {/* Photo Upload Area */}
            <div className="flex justify-center pt-4">
              <div className="relative">
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  onChange={handlePhotoUpload}
                  className="hidden"
                  id="photo-upload"
                />
                
                {profilePhoto ? (
                  // Uploaded Photo Preview
                  <div className="relative group">
                    <div className="w-40 h-40 rounded-full overflow-hidden border-4 border-white shadow-xl">
                      <ImageWithFallback
                        src={profilePhoto}
                        alt="Profile"
                        className="w-full h-full object-cover"
                      />
                    </div>
                    <div className="absolute inset-0 bg-black/50 rounded-full opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
                      <button
                        onClick={handleRemovePhoto}
                        className="px-4 py-2 bg-white/90 rounded-lg text-sm hover:bg-white"
                      >
                        Remove
                      </button>
                    </div>
                    <div className="absolute bottom-2 right-2 w-10 h-10 bg-green-500 rounded-full flex items-center justify-center shadow-lg border-4 border-white">
                      <Check size={20} className="text-white" />
                    </div>
                  </div>
                ) : (
                  // Upload Placeholder
                  <label
                    htmlFor="photo-upload"
                    className="w-40 h-40 rounded-full bg-gradient-to-br from-gray-100 to-gray-200 flex flex-col items-center justify-center cursor-pointer hover:from-gray-200 hover:to-gray-300 transition-all border-4 border-dashed border-gray-300 hover:border-primary"
                  >
                    <Upload size={32} className="text-gray-400 mb-2" />
                    <span className="text-sm text-gray-500">사진 업로드</span>
                  </label>
                )}
              </div>
            </div>

            {/* Upload Button (Alternative) */}
            {!profilePhoto && (
              <div className="flex justify-center">
                <Button
                  onClick={() => fileInputRef.current?.click()}
                  variant="outline"
                  className="rounded-xl border-2 border-gray-200 px-8"
                >
                  <Camera size={20} className="mr-2" />
                  Choose from Gallery
                </Button>
              </div>
            )}

            {/* Info */}
            <div className="bg-blue-50 rounded-2xl p-4 border border-blue-100">
              <p className="text-sm text-gray-700">
                <strong>안내:</strong> 얼굴이 잘 보이는 선명한 사진을 사용하세요.
                This helps create a more personalized learning experience.
              </p>
            </div>

            {/* Action Buttons */}
            <div className="space-y-3 pt-4">
              {serverError && <p className="text-sm text-red-600" role="alert">{serverError}</p>}
              <Button
                onClick={handleComplete}
                disabled={isSubmitting}
                className="w-full h-14 rounded-xl bg-primary hover:bg-primary/90"
              >
                {isSubmitting ? '계정 생성 중...' : (profilePhoto ? '계속' : '나중에 하기')}
              </Button>
              
              {profilePhoto && (
                <Button
                  onClick={handleComplete}
                  disabled={isSubmitting}
                  variant="ghost"
                  className="w-full h-12 rounded-xl"
                >
                  Skip
                </Button>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
