import { SpeechRecognition } from '@capacitor-community/speech-recognition'
import type { PluginListenerHandle } from '@capacitor/core'

let isListening = false
let sessionVersion = 0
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

export async function startListening(onText: (text: string) => void, lang = 'en-US', onFinished?: () => void) {
  if (isListening) {
    console.log('⚠️ 이미 음성 인식 진행 중')
    return
  }

  const mySession = ++sessionVersion
  // start()가 반환되기 전에도 사용자가 즉시 중단할 수 있어야 한다.
  isListening = true

  try {
  const perm = await SpeechRecognition.checkPermissions()
  const permissionGranted = (status: any) =>
    status.speechRecognition === 'granted' &&
    (status.microphone == null || status.microphone === 'granted')

  if (!permissionGranted(perm)) {
    console.log('🔐 권한 요청 중...')
    const res = await SpeechRecognition.requestPermissions()
    if (!permissionGranted(res)) {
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
      // Android 음성 서비스 중에는 final result 이벤트를 보내지 않는 구현이 있다.
      // 사용자가 말하는 동안 최신 인식 결과를 입력창에 즉시 반영한다.
      onText(text)
    }
  })
  
  resultHandle = await SpeechRecognition.addListener('result', (e: any) => {
    const text = e?.matches?.[0]
    if (text) {
      console.log('✅ 최종 결과:', text)
      onText(text)
      // 최종 결과를 받으면 자동으로 중지 (비동기 실행)
      setTimeout(() => {
        stopListening()
          .then(() => onFinished?.())
          .catch(err => console.error('자동 중지 실패:', err))
      }, 100)
    }
  })

  console.log('🎤 음성 인식 시작:', lang)
  await SpeechRecognition.start({ language: lang, partialResults: true, popup: false })
  // start 중에 중단 요청이 들어온 경우, 늦게 시작된 네이티브 세션도 다시 정지한다.
  if (!isListening || mySession !== sessionVersion) {
    try { await SpeechRecognition.stop() } catch {}
  }
  } catch (error) {
    if (mySession === sessionVersion) isListening = false
    await removeRecognitionListeners()
    throw error
  }
}

export async function stopListening() {
  const hadActiveSession = isListening || partialHandle !== null || resultHandle !== null
  ++sessionVersion
  // UI가 기다리지 않고 바로 정지 상태로 바뀔 수 있게 먼저 갱신한다.
  isListening = false
  console.log('🛑 음성 인식 중지 중...')
  try {
    // 일부 Android 음성 서비스는 stop() 응답을 주지 않는다. UI를 영구 대기시키지 않는다.
    await Promise.race([
      SpeechRecognition.stop(),
      new Promise<void>((resolve) => setTimeout(resolve, 1500)),
    ])
  } catch (e) {
    if (hadActiveSession) console.error('❌ stop() 실패:', e)
  } finally {
    await removeRecognitionListeners()
    console.log('✅ 음성 인식 완전 중지 완료')
  }
}

async function removeRecognitionListeners() {
  const partial = partialHandle
  const result = resultHandle
  partialHandle = null
  resultHandle = null
  try { await partial?.remove() } catch {}
  try { await result?.remove() } catch {}
}

export async function toggleListening(onText: (text: string) => void, lang = 'en-US', onFinished?: () => void) {
  if (isListening) {
    await stopListening()
    return 'stopped'
  }
  await startListening(onText, lang, onFinished)
  return isListening ? 'listening' : 'stopped'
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

