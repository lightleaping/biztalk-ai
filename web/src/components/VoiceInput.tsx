import React, { useState, useEffect, useRef } from 'react';
import { SpeechRecognition } from '@capacitor-community/speech-recognition';
import { Capacitor } from '@capacitor/core';

interface VoiceInputProps {
  onTextChange: (text: string) => void;
  placeholder?: string;
  disabled?: boolean;
  value?: string; // 추가: 현재 입력값
}

const VoiceInput: React.FC<VoiceInputProps> = ({ 
  onTextChange, 
  placeholder = "음성으로 입력하거나 직접 입력하세요",
  disabled = false,
  value = "" // 추가: 기본값
}) => {
  const [isListening, setIsListening] = useState(false);
  const [hasPermission, setHasPermission] = useState(false);
  const [isSupported, setIsSupported] = useState(false);
  const [isNativeAvailable, setIsNativeAvailable] = useState(false);
  const [inputValue, setInputValue] = useState(value); // 내부 상태 추가
  const [sttLang, setSttLang] = useState<'en-US' | 'ko-KR'>('en-US'); // STT 언어 토글
  
  // 리스너 참조 저장
  const [offPartial, setOffPartial] = useState<{ remove: () => void } | null>(null);
  const [offFinal, setOffFinal] = useState<{ remove: () => void } | null>(null);
  const listenersBoundRef = useRef(false);
  const webRecognitionRef = useRef<any>(null);

  // value prop이 변경되면 내부 상태도 업데이트
  useEffect(() => {
    setInputValue(value);
  }, [value]);

  useEffect(() => {
    // 지원 여부만 확인 (권한 체크 제거)
    const checkSupportOnly = async () => {
      try {
        if (Capacitor.isNativePlatform()) {
          const available = await SpeechRecognition.available();
          setIsSupported(available.available);
          setIsNativeAvailable(available.available);
        } else {
          setIsSupported('webkitSpeechRecognition' in window || 'SpeechRecognition' in window);
          setIsNativeAvailable(false);
        }
      } catch (error) {
        console.error('❌ 음성 인식 지원 확인 실패:', error);
        setIsSupported(false);
      }
    };
    
    checkSupportOnly();
    
    // 컴포넌트 언마운트 시 네이티브/웹 인식을 모두 정리한다.
    return () => {
      void import('../lib/speech-toggle').then(({ speechController }) => speechController.stop());
      try { webRecognitionRef.current?.abort(); } catch {}
      webRecognitionRef.current = null;
    };
  }, []);

  // 앱 설정에서 복귀 시 권한 재확인
  useEffect(() => {
    const handleAppStateChange = async ({ isActive }: any) => {
      if (isActive) {
        try {
          const perm = await SpeechRecognition.checkPermissions();
          if (perm.speechRecognition === 'granted' &&
              ((perm as any).microphone == null || (perm as any).microphone === 'granted')) {
            console.log('✅ 마이크 권한 허용됨 (설정 복귀)');
            setHasPermission(true);
          }
        } catch {}
      }
    };

    // App 플러그인이 사용 가능한 경우에만 리스너 등록
    if (Capacitor.isNativePlatform()) {
      import('@capacitor/app').then(({ App }) => {
        const sub = App.addListener('appStateChange', handleAppStateChange);
        return () => sub.remove();
      }).catch(() => {
        console.log('App 플러그인 사용 불가');
      });
    }
  }, []);


  // 텍스트 적용 함수
  const applyText = (text: string) => {
    console.log('📝 음성 결과 적용:', text);
    setInputValue(text);                              // 상태 갱신
    onTextChange(text);                               // 부모 컴포넌트에 전달
    
    // 실제 input 엘리먼트에도 직접 반영
    const el = document.getElementById('topic-input') as HTMLInputElement | null;
    if (el) {
      el.value = text;                                // 실제 input 반영
      el.dispatchEvent(new Event('input', { bubbles: true })); // 폼 검증/바인딩 트리거
    }
  };

  // Capacitor SpeechRecognition을 통한 음성 인식 (토글 방식)
  const toggleCapacitorSTT = async () => {
    console.log('🎤 Capacitor SpeechRecognition 토글');
    
    try {
      const { speechController } = await import('../lib/speech-toggle');
      const state = await speechController.toggle(
        (text) => {
          applyText(text);
        },
        sttLang,
        () => setIsListening(false)
      );
      setIsListening(state === 'listening');
    } catch (error) {
      console.error('❌ STT 토글 실패:', error);
      setIsListening(false);
      if (error instanceof Error) {
        alert(error.message);
      }
    }
  };

  // Web Speech API를 통한 음성 인식 (웹용)
  const startWebSTT = () => {
    console.log('🌐 Web Speech API 시작');
    
    if (!('webkitSpeechRecognition' in window) && !('SpeechRecognition' in window)) {
      console.log('❌ Web Speech API를 지원하지 않습니다.');
      return;
    }

    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    const recognition = new SpeechRecognition();
    webRecognitionRef.current = recognition;
    
    recognition.lang = 'en-US';
    recognition.continuous = false;
    recognition.interimResults = true;
    
    recognition.onstart = () => {
      console.log('🎤 Web Speech API 시작됨');
      setIsListening(true);
    };
    
    recognition.onresult = (event: any) => {
      let finalTranscript = '';
      let interimTranscript = '';
      
      for (let i = event.resultIndex; i < event.results.length; i++) {
        const transcript = event.results[i][0].transcript;
        if (event.results[i].isFinal) {
          finalTranscript += transcript;
        } else {
          interimTranscript += transcript;
        }
      }
      
      if (finalTranscript) {
        console.log('✅ Web Speech 최종 결과:', finalTranscript);
        applyText(finalTranscript);
        setIsListening(false);
      } else if (interimTranscript) {
        console.log('📝 Web Speech 부분 결과:', interimTranscript);
        applyText(interimTranscript);
      }
    };
    
    recognition.onerror = (event: any) => {
      console.error('❌ Web Speech API 오류:', event.error);
      setIsListening(false);
    };
    
    recognition.onend = () => {
      console.log('🔚 Web Speech API 종료');
      setIsListening(false);
      webRecognitionRef.current = null;
    };
    
    recognition.start();
  };

  const handleVoiceInput = async () => {
    if (disabled) return;
    
    if (isNativeAvailable) {
      await toggleCapacitorSTT();
    } else {
      if (isListening) {
        try { webRecognitionRef.current?.stop(); } catch {}
        setIsListening(false);
      } else {
        startWebSTT();
      }
    }
  };

  return (
    <div className="flex items-center gap-2">
      <input
        id="topic-input"
        type="text"
        value={inputValue}
        onChange={(e) => {
          setInputValue(e.target.value);
          onTextChange(e.target.value);
        }}
        placeholder={placeholder}
        disabled={disabled}
        className="flex-1 px-4 py-3 border border-gray-300 rounded-xl focus:outline-none focus:ring-2 focus:ring-primary focus:border-transparent"
      />
      
      {isSupported ? (
        <div className="flex items-center gap-2">
          <button
            onClick={handleVoiceInput}
            disabled={disabled}
            className={`p-3 rounded-xl transition-colors ${
              isListening 
                ? 'bg-red-500 text-white hover:bg-red-600' 
                : 'bg-primary text-white hover:bg-primary/90'
            } ${disabled ? 'opacity-50 cursor-not-allowed' : ''}`}
          >
            {isListening ? (
              <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zM8 7a1 1 0 012 0v4a1 1 0 11-2 0V7zm4 0a1 1 0 012 0v4a1 1 0 11-2 0V7z" clipRule="evenodd" />
              </svg>
            ) : (
              <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M7 4a3 3 0 016 0v4a3 3 0 11-6 0V4zm4 10.93A7.001 7.001 0 0017 8a1 1 0 10-2 0A5 5 0 015 8a1 1 0 00-2 0 7.001 7.001 0 006 6.93V17H6a1 1 0 100 2h8a1 1 0 100-2h-3v-2.07z" clipRule="evenodd" />
              </svg>
            )}
          </button>
          <select
            value={sttLang}
            onChange={(e) => setSttLang(e.target.value as 'en-US' | 'ko-KR')}
            className="px-3 py-2 border border-gray-300 rounded-xl"
          >
            <option value="en-US">EN</option>
            <option value="ko-KR">KO</option>
          </select>
        </div>
      ) : (
        <div className="text-sm text-gray-500 p-3">
          음성 인식 미지원
        </div>
      )}
    </div>
  );
};

export default VoiceInput;
