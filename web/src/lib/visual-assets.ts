const characterPortraits: Record<string, string> = {
  'james chen': '/assets/characters/james-chen.png',
  'sarah johnson': '/assets/characters/sarah-johnson.png',
  'michael rodriguez': '/assets/characters/michael-rodriguez.png',
  'emily watson': '/assets/characters/emily-watson.png',
};

const generatedCharacterPortraits = Array.from(
  { length: 10 },
  (_, index) => `/assets/scenario-characters/character-${String(index + 1).padStart(2, '0')}.png`,
);

function stablePortraitIndex(value: string): number {
  let hash = 0;
  for (let index = 0; index < value.length; index += 1) hash = ((hash << 5) - hash + value.charCodeAt(index)) | 0;
  return Math.abs(hash) % generatedCharacterPortraits.length;
}

export function characterPortrait(name?: string, serverUrl?: string, stableKey?: string | number): string {
  const safeName = name?.trim() || 'BizTalk AI character';
  return serverUrl || characterPortraits[safeName.toLowerCase()] ||
    generatedCharacterPortraits[stablePortraitIndex(`${safeName}:${stableKey ?? ''}`)];
}

export function scenarioBackground(...parts: Array<string | undefined>): string {
  const context = parts.filter(Boolean).join(' ').toLowerCase();
  if (/airport|flight|travel|trip|hotel|reservation|booking|출장|공항|항공|비행|여행|예약/.test(context)) return '/assets/scenes/airport-lounge.png';
  if (/interview|recruit|candidate|hiring|resume|면접|채용|지원자|이력서/.test(context)) return '/assets/scenes/interview-room.png';
  if (/training|workshop|onboarding|mentor|coach|교육|워크숍|온보딩|멘토|코칭/.test(context)) return '/assets/scenes/training-room.png';
  if (/network|coffee|cafe|small talk|informal|네트워킹|카페|커피|스몰토크|가벼운 대화/.test(context)) return '/assets/scenes/business-cafe.png';
  if (/presentation|pitch|demo|briefing|발표|시연|보고/.test(context)) return '/assets/scenes/presentation.png';
  if (/remote|video|online|virtual|화상|원격/.test(context)) return '/assets/scenes/video-call.png';
  if (/client|customer|sales|negotiat|고객|영업|협상/.test(context)) return '/assets/scenes/client-lounge.png';
  return '/assets/scenes/meeting-room.png';
}
