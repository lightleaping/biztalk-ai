const STORAGE_KEY = 'biztalk_character_likability';

type LikabilityMap = Record<string, number>;

function readAll(): LikabilityMap {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}') as LikabilityMap;
  } catch {
    return {};
  }
}

export function getCharacterLikability(characterId: string, fallback = 75): number {
  if (characterId === 'self') return 100;
  const value = readAll()[characterId];
  return typeof value === 'number' ? Math.max(0, Math.min(100, value)) : fallback;
}

export function saveCharacterLikability(characterId: string, value: number): number {
  if (characterId === 'self') return 100;
  const normalized = Math.max(0, Math.min(100, Math.round(value)));
  const values = readAll();
  values[characterId] = normalized;
  localStorage.setItem(STORAGE_KEY, JSON.stringify(values));
  window.dispatchEvent(new CustomEvent('biztalk:likability', { detail: { characterId, value: normalized } }));
  return normalized;
}

export function changeCharacterLikability(characterId: string, delta: number, fallback = 75): number {
  return saveCharacterLikability(characterId, getCharacterLikability(characterId, fallback) + delta);
}

export function estimateLikabilityDelta(message: string): number {
  const normalized = message.toLowerCase();
  const positive = ['thank', 'appreciate', 'agree', 'understand', 'please', 'support', 'help', 'sorry'];
  const negative = ['stupid', 'wrong', 'blame', 'whatever', 'shut up', 'hate', 'useless'];
  const score = positive.filter(word => normalized.includes(word)).length
    - negative.filter(word => normalized.includes(word)).length * 2;
  return Math.max(-5, Math.min(5, score === 0 ? 1 : score * 2));
}
