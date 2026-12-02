import { Capacitor } from '@capacitor/core';
import { TextToSpeech } from '@capacitor-community/text-to-speech';

let speaking = false;

export async function stopSpeaking() {
  if (Capacitor.isNativePlatform()) {
    try { await TextToSpeech.stop(); } catch { /* already stopped */ }
  } else if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  }
  speaking = false;
}

export async function speakText(text: string, lang = 'en-US') {
  const value = text.trim();
  if (!value) return;
  await stopSpeaking();
  speaking = true;

  if (Capacitor.isNativePlatform()) {
    await TextToSpeech.speak({ text: value, lang, rate: 0.92, pitch: 1, volume: 1 });
    speaking = false;
    return;
  }

  if (!('speechSynthesis' in window)) throw new Error('이 브라우저는 음성 듣기를 지원하지 않습니다.');
  await new Promise<void>((resolve, reject) => {
    const utterance = new SpeechSynthesisUtterance(value);
    utterance.lang = lang;
    utterance.rate = 0.92;
    utterance.pitch = 1;
    utterance.onend = () => { speaking = false; resolve(); };
    utterance.onerror = () => { speaking = false; reject(new Error('음성 재생에 실패했습니다.')); };
    window.speechSynthesis.speak(utterance);
  });
}

export function isSpeaking() { return speaking; }
