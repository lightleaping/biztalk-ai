import { Capacitor, registerPlugin } from '@capacitor/core';

interface OrientationPlugin {
  landscape(): Promise<void>;
  portrait(): Promise<void>;
}

const NativeOrientation = registerPlugin<OrientationPlugin>('BizTalkOrientation');

export async function setScenarioOrientation(landscape: boolean) {
  if (!Capacitor.isNativePlatform()) return;
  try {
    if (landscape) await NativeOrientation.landscape();
    else await NativeOrientation.portrait();
  } catch {
    // 방향 제어를 지원하지 않는 환경에서도 화면 자체는 계속 사용할 수 있어야 한다.
  }
}
