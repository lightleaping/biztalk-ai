const characterPortraits: Record<string, string> = {
  'james chen': '/assets/characters/james-chen.png',
  'sarah johnson': '/assets/characters/sarah-johnson.png',
  'michael rodriguez': '/assets/characters/michael-rodriguez.png',
  'emily watson': '/assets/characters/emily-watson.png',
};

export function characterPortrait(name?: string, serverUrl?: string): string {
  const safeName = name?.trim() || 'BizTalk AI character';
  return serverUrl || characterPortraits[safeName.toLowerCase()] ||
    `https://api.dicebear.com/9.x/personas/svg?seed=${encodeURIComponent(safeName)}`;
}

export function scenarioBackground(...parts: Array<string | undefined>): string {
  const context = parts.filter(Boolean).join(' ').toLowerCase();
  if (/presentation|pitch|demo|briefing|발표|시연|보고/.test(context)) return '/assets/scenes/presentation.png';
  if (/remote|video|online|virtual|화상|원격/.test(context)) return '/assets/scenes/video-call.png';
  if (/client|customer|sales|negotiat|고객|영업|협상/.test(context)) return '/assets/scenes/client-lounge.png';
  return '/assets/scenes/meeting-room.png';
}
