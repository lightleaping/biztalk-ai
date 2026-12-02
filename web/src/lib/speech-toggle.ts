import { SpeechRecognition } from '@capacitor-community/speech-recognition'
import type { PluginListenerHandle } from '@capacitor/core'

let isListening = false
let isToggling = false
let partialHandle: PluginListenerHandle | null = null
let resultHandle: PluginListenerHandle | null = null
let pauseHandle: PluginListenerHandle | null = null

export function getListeningState() { 
  return isListening 
}

export async function bindAppLifecycle() {
  if (!pauseHandle) {
    try {
      const { App } = await import('@capacitor/app')
      pauseHandle = await App.addListener('pause', async () => {
        console.log('📱 앱 pause - 음성 인식 정리')
        if (isListening) await stopListening()
      })
      console.log('✅ 앱 라이프사이클 바인딩 완료')
    } catch (error) {
      console.log('App 플러그인 사용 불가:', error)
    }
  }
}

export async function unbindAppLifecycle() {
  await pauseHandle?.remove()
  pauseHandle = null
}

export async function startListening(onText: (text: string) => void, lang = 'en-US') {
  if (isListening) {
    console.log('⚠️ 이미 음성 인식 진행 중')
    return
  }

  const perm = await SpeechRecognition.checkPermissions()
  if (perm.speechRecognition !== 'granted') {
    console.log('🔐 권한 요청 중...')
    const res = await SpeechRecognition.requestPermissions()
    if (res.speechRecognition !== 'granted') {
      // Android에서 설정 열기
      try {
        const { App } = await import('@capacitor/app')
        await App.openUrl({ url: 'app-settings:' })
        throw new Error('마이크 권한이 필요합니다. 설정에서 권한을 허용해주세요.')
      } catch (error) {
        if (error instanceof Error && error.message.includes('설정')) {
          throw error
        }
        // App 플러그인이 없는 경우 기본 에러
        throw new Error('마이크 권한이 필요합니다.')
      }
    }
  }

  // 리스너 등록 (반드시 await)
  console.log('🎧 리스너 등록 중...')
  partialHandle = await SpeechRecognition.addListener('partialResults', (e: any) => {
    const text = e?.matches?.[0]
    if (text) {
      console.log('📝 부분 결과:', text)
    }
  })
  
  resultHandle = await SpeechRecognition.addListener('result', (e: any) => {
    const text = e?.matches?.[0]
    if (text) {
      console.log('✅ 최종 결과:', text)
      onText(text)
      // 최종 결과를 받으면 자동으로 중지 (비동기 실행)
      setTimeout(() => {
        stopListening().catch(err => console.error('자동 중지 실패:', err))
      }, 100)
    }
  })

  console.log('🎤 음성 인식 시작:', lang)
  await SpeechRecognition.start({ language: lang, partialResults: true, popup: false })
  isListening = true
}

export async function stopListening() {
  if (!isListening) {
    console.log('⚠️ 음성 인식이 실행 중이지 않음')
    return
  }
  
  console.log('🛑 음성 인식 중지 중...')
  try {
    await SpeechRecognition.stop()
  } catch (e) {
    console.error('❌ stop() 실패:', e)
  } finally {
    // 리스너 해제 (필수!)
    console.log('🧹 리스너 해제 중...')
    try { 
      await partialHandle?.remove() 
      console.log('  ✓ partialHandle removed')
    } catch {}
    try { 
      await resultHandle?.remove()
      console.log('  ✓ resultHandle removed')
    } catch {}
    
    partialHandle = null
    resultHandle = null
    isListening = false
    console.log('✅ 음성 인식 완전 중지 완료')
  }
}

export async function toggleListening(onText: (text: string) => void, lang = 'en-US') {
  if (isToggling) {
    console.log('⏳ 토글 진행 중, 대기...')
    return
  }
  
  isToggling = true
  try {
    if (isListening) {
      await stopListening()
      return 'stopped'
    } else {
      await startListening(onText, lang)
      return 'listening'
    }
  } finally {
    isToggling = false
  }
}

// 컨트롤러 객체 export
export const speechController = {
  toggle: toggleListening,
  start: startListening,
  stop: stopListening,
  getState: getListeningState
}

// 자동 초기화
bindAppLifecycle()

