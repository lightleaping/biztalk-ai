import { Capacitor } from '@capacitor/core';

// API 설정 관리
export interface ApiConfig {
  baseUrl: string;
  timeout: {
    connect: number;
    read: number;
  };
}

// 환경 모드 타입
export type EnvironmentMode = 'local' | 'remote' | 'auto';

// 서버 설정
export interface ServerConfig {
  name: string;
  url: string;
  mode: EnvironmentMode;
}

// 기본 설정
const DEFAULT_CONFIG: ApiConfig = {
  baseUrl: 'http://localhost:8080',
  timeout: {
    connect: 15000,
    read: 60000
  }
};

// 환경별 서버 설정 가져오기/저장하기
function getServerConfig(mode: EnvironmentMode): string | null {
  try {
    return localStorage.getItem(`api_server_${mode}`);
  } catch {
    return null;
  }
}

function saveServerConfig(mode: EnvironmentMode, url: string): void {
  try {
    localStorage.setItem(`api_server_${mode}`, url);
    console.log(`💾 ${mode} 서버 주소 저장됨: ${url}`);
  } catch (error) {
    console.error('❌ 서버 설정 저장 실패:', error);
  }
}

// 현재 환경 모드 가져오기/저장하기
function getEnvironmentMode(): EnvironmentMode {
  try {
    const mode = localStorage.getItem('environment_mode');
    return (mode === 'local' || mode === 'remote' || mode === 'auto') ? mode : 'auto';
  } catch {
    return 'auto';
  }
}

function setEnvironmentMode(mode: EnvironmentMode): void {
  try {
    localStorage.setItem('environment_mode', mode);
    console.log(`🌐 환경 모드 설정: ${mode}`);
  } catch (error) {
    console.error('❌ 환경 모드 저장 실패:', error);
  }
}

// 하위 호환성을 위한 IP 가져오기/저장하기 함수
function getSavedIP(): string | null {
  const mode = getEnvironmentMode();
  const url = getServerConfig(mode);
  if (url) {
    // URL에서 IP만 추출
    const match = url.match(/(?:http:\/\/)?([\d.]+)/);
    return match ? match[1] : url;
  }
  return null;
}

function saveIP(ip: string): void {
  const mode = getEnvironmentMode();
  saveServerConfig(mode, `http://${ip}:8080`);
}

// 동적 IP 후보 목록을 생성하는 함수
function generateCandidateIPs(): string[] {
  const ips: string[] = [];
  
  // 1. 저장된 IP 우선 (이미 연결이 성공한 IP)
  const savedIP = getSavedIP();
  if (savedIP) {
    ips.push(savedIP);
  }
  
  // 2. 일반적인 공유기 및 게이트웨이 IP
  ips.push(...[
    '192.168.0.1',
    '192.168.1.1',
    '192.168.0.100',
    '192.168.1.100',
    '10.0.0.1',
  ]);
  
  // 3. 192.168.0.x 범위 (일반적인 홈 네트워크)
  for (let i = 100; i <= 120; i++) {
    ips.push(`192.168.0.${i}`);
  }
  
  // 4. 192.168.1.x 범위
  for (let i = 100; i <= 120; i++) {
    ips.push(`192.168.1.${i}`);
  }
  
  // 5. 10.x.x.x 범위 (기업 네트워크)
  ips.push(...[
    '10.168.202.67',
    '10.138.65.51',
    '10.0.0.10',
    '10.0.0.100',
  ]);
  
  // 6. 172.16.x.x 범위 (기업 네트워크)
  ips.push(...[
    '172.16.116.244',
    '172.16.0.1',
    '172.16.0.10',
    '172.16.0.100',
  ]);
  
  return ips;
}

// 초기화 시 한 번만 생성
const CANDIDATE_IPS = generateCandidateIPs();

// 환경별 설정
const ENVIRONMENT_CONFIGS: Record<string, Partial<ApiConfig>> = {
  'android': {
    baseUrl: 'http://192.168.219.107:8080' // 기본값 (동적으로 감지됨)
  },
  'ios': {
    baseUrl: 'http://localhost:8080'
  },
  'web': {
    baseUrl: 'http://localhost:8080'
  }
};

// ✅ 동적으로 감지된 IP 사용
let currentConfig: ApiConfig = { 
  baseUrl: DEFAULT_CONFIG.baseUrl,
  timeout: {
    connect: 15000,
    read: 60000
  }
};

// 환경 자동 감지 (로컬 네트워크 검사)
async function detectEnvironment(): Promise<EnvironmentMode> {
  console.log('🔍 환경 자동 감지 중...');
  
  // 1. 로컬 서버 시도
  const localUrl = getServerConfig('local');
  if (localUrl) {
    try {
      const response = await fetch(`${localUrl}/health`, {
        method: 'GET',
        signal: AbortSignal.timeout(2000)
      });
      
      if (response.ok) {
        console.log('✅ 로컬 네트워크 감지됨');
        return 'local';
      }
    } catch (error) {
      console.log('❌ 로컬 서버 연결 실패');
    }
  }
  
  // 2. 로컬 네트워크 범위 스캔
  for (let i = 100; i <= 105; i++) {
    const testIP = `192.168.0.${i}`;
    try {
      const response = await fetch(`http://${testIP}:8080/health`, {
        method: 'GET',
        signal: AbortSignal.timeout(1000)
      });
      
      if (response.ok) {
        console.log(`✅ 로컬 네트워크 감지: ${testIP}`);
        saveServerConfig('local', `http://${testIP}:8080`);
        return 'local';
      }
    } catch (error) {
      // 계속 진행
    }
  }
  
  // 3. 원격 서버 시도
  const remoteUrl = getServerConfig('remote');
  if (remoteUrl) {
    console.log('🌐 원격 서버 확인 중...');
    return 'remote';
  }
  
  console.log('⚠️ 환경을 감지하지 못함. 기본 설정 사용');
  return 'local'; // 기본값
}

// IP 자동 감지 함수 (캐싱 포함)
async function detectAvailableIP(): Promise<string | null> {
  console.log('🔍 API 서버 IP 자동 감지 중...');
  
  const environmentMode = getEnvironmentMode();
  
  // 자동 모드인 경우 환경 감지
  if (environmentMode === 'auto') {
    const detectedEnv = await detectEnvironment();
    
    if (detectedEnv === 'local') {
      const localUrl = getServerConfig('local');
      if (localUrl) {
        const match = localUrl.match(/(?:http:\/\/)?([\d.]+)/);
        if (match) {
          console.log(`✅ 로컬 서버 사용: ${match[1]}`);
          return match[1];
        }
        return localUrl.replace('http://', '').replace(':8080', '');
      }
    } else if (detectedEnv === 'remote') {
      const remoteUrl = getServerConfig('remote');
      if (remoteUrl) {
        const match = remoteUrl.match(/(?:http:\/\/)?([\w.-]+)/);
        if (match) {
          console.log(`✅ 원격 서버 사용: ${match[1]}`);
          return match[1];
        }
        return remoteUrl.replace('http://', '').replace(':8080', '');
      }
    }
  }
  
  // 1. 저장된 서버 URL 시도
  const serverUrl = getServerConfig(environmentMode);
  if (serverUrl) {
    console.log(`💾 저장된 서버 테스트 중: ${serverUrl}`);
    try {
      const response = await fetch(`${serverUrl}/health`, {
        method: 'GET',
        signal: AbortSignal.timeout(2000)
      });
      
      if (response.ok) {
        console.log(`✅ 저장된 서버 사용 가능: ${serverUrl}`);
        const match = serverUrl.match(/(?:http:\/\/)?([\w.-]+)/);
        return match ? match[1] : serverUrl.replace('http://', '').replace(':8080', '');
      }
    } catch (error) {
      console.log(`❌ 저장된 서버 연결 실패: ${serverUrl}`);
    }
  }
  
  // 2. 후보 IP 목록 순회
  for (const ip of CANDIDATE_IPS) {
    if (serverUrl && serverUrl.includes(ip)) continue;
    
    const testUrl = `http://${ip}:8080/health`;
    try {
      console.log(`🔄 테스트 중: ${ip}`);
      const response = await fetch(testUrl, {
        method: 'GET',
        signal: AbortSignal.timeout(3000) // 3초 타임아웃
      });
      
      if (response.ok) {
        console.log(`✅ 사용 가능한 IP 발견: ${ip}`);
        saveIP(ip); // 성공한 IP 저장
        return ip;
      }
    } catch (error) {
      console.log(`❌ 연결 실패: ${ip}`);
    }
  }
  
  console.warn('⚠️ 사용 가능한 IP를 찾지 못함. 기본값 사용');
  return null;
}

// 설정 초기화 함수 (동적 IP 감지 포함)
export async function initializeApiConfig(): Promise<void> {
  try {
    const configuredUrl = (import.meta as any).env?.VITE_API_BASE_URL?.trim();
    const browserHost = typeof window !== 'undefined' ? window.location.hostname : '';
    const isNativeAndroid = Capacitor.isNativePlatform() && Capacitor.getPlatform() === 'android';
    // 명시한 주소는 물리 기기의 ADB reverse, 에뮬레이터의 10.0.2.2,
    // 운영 HTTPS 주소를 구분할 수 있도록 그대로 존중한다.
    // 주소를 생략한 Android 개발 빌드만 에뮬레이터 호스트 별칭을 사용한다.
    if (isNativeAndroid) {
      const savedRemoteUrl = getServerConfig('remote');
      currentConfig.baseUrl = configuredUrl || savedRemoteUrl || 'http://10.0.2.2:8080';
      if (savedRemoteUrl && !configuredUrl) setEnvironmentMode('remote');
      else saveServerConfig('local', currentConfig.baseUrl);
      console.log(`✅ API 설정: ${currentConfig.baseUrl} (Android 네이티브)`);
      return;
    }

    // 로컬 Web 개발에서는 과거 LAN IP를 탐색하지 않고 명시적인 로컬 API를 사용한다.
    if (configuredUrl || browserHost === 'localhost' || browserHost === '127.0.0.1') {
      currentConfig.baseUrl = configuredUrl || DEFAULT_CONFIG.baseUrl;
      saveServerConfig('local', currentConfig.baseUrl);
      console.log(`✅ API 설정: ${currentConfig.baseUrl} (로컬 Web)`);
      return;
    }

    // IP 자동 감지 시도
    const detectedIP = await detectAvailableIP();
    const environmentMode = getEnvironmentMode();
    
    if (detectedIP) {
      // IP가 도메인인 경우 (원격 서버)
      const fullUrl = detectedIP.includes('.') && !detectedIP.match(/^\d+\.\d+\.\d+\.\d+$/)
        ? `http://${detectedIP}:8080`
        : `http://${detectedIP}:8080`;
      
      currentConfig.baseUrl = fullUrl;
      console.log(`✅ API 설정: ${currentConfig.baseUrl} (환경: ${environmentMode}, 자동 감지됨)`);
    } else {
      // 감지 실패 시 현재 환경의 기본값 사용
      const fallbackUrl = getServerConfig(environmentMode);
      if (fallbackUrl) {
        currentConfig.baseUrl = fallbackUrl;
        console.log(`⚠️ API 설정: ${currentConfig.baseUrl} (환경: ${environmentMode}, 저장된 설정)`);
      } else {
        console.log(`⚠️ API 설정: ${currentConfig.baseUrl} (기본값 사용)`);
      }
    }
  } catch (error) {
    console.error('❌ API 설정 초기화 실패:', error);
    console.log(`⚠️ API 설정: ${currentConfig.baseUrl} (폴백)`);
  }
}

// 설정 가져오기
export function getApiConfig(): ApiConfig {
  return currentConfig;
}

// 설정 업데이트 (런타임에 IP 변경 가능)
export function updateApiConfig(updates: Partial<ApiConfig>): void {
  currentConfig = { ...currentConfig, ...updates };
  console.log(`🔄 API 설정 업데이트:`, currentConfig);
}

// IP 주소만 업데이트하는 편의 함수
export function updateApiBaseUrl(baseUrl: string): void {
  updateApiConfig({ baseUrl });
  
  // 현재 환경 모드에 맞게 저장
  const mode = getEnvironmentMode();
  saveServerConfig(mode, baseUrl);
  console.log(`💾 ${mode} 서버 주소가 업데이트되고 저장됨: ${baseUrl}`);
}

// 환경 모드 설정 및 가져오기 (외부 노출)
export function setEnvironmentModeAndReconnect(mode: EnvironmentMode): void {
  setEnvironmentMode(mode);
  const serverUrl = getServerConfig(mode);
  if (serverUrl) {
    updateApiBaseUrl(serverUrl);
  }
}

export function getEnvironmentModeFromConfig(): EnvironmentMode {
  return getEnvironmentMode();
}

// 환경별 서버 설정 가져오기/설정하기 (외부 노출)
export function getServerConfigPublic(mode: EnvironmentMode): string | null {
  return getServerConfig(mode);
}

export function setServerConfigPublic(mode: EnvironmentMode, url: string): void {
  saveServerConfig(mode, url);
  const currentMode = getEnvironmentMode();
  if (currentMode === mode) {
    updateApiBaseUrl(url);
  }
}
