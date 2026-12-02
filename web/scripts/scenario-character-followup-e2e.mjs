const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';
async function request(path, { token, method = 'GET', body } = {}) {
  const response = await fetch(`${baseUrl}${path}`, { method, headers: { ...(token ? { authorization: `Bearer ${token}` } : {}), ...(body ? { 'content-type': 'application/json' } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) });
  const text = await response.text();
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status}: ${text.slice(0, 400)}`);
  return text ? JSON.parse(text) : null;
}
const auth = await request('/api/v1/auth/guest', { method: 'POST', body: { deviceInfo: `scenario-followup-${Date.now()}` } });
const token = auth.accessToken; const userId = Number(auth.userId);
const charactersRaw = await request('/api/characters/active');
const characters = Array.isArray(charactersRaw) ? charactersRaw : (charactersRaw.data || []);
const character = characters.find(item => item.name === 'James Chen') || characters[0];
if (!character) throw new Error('검증할 서버 캐릭터가 없습니다.');
const result = await request('/api/personalized/characters/interact', { token, method: 'POST', body: {
  userId, characterName: character.name, characterRole: character.role,
  characterLikability: character.initialLikability, userMessage: 'Thank you for your clear feedback. I will revise the plan and share the evidence before our next meeting.',
  context: 'completed-scenario-reflection', inputMethod: 'text'
} });
if (!result.success || !result.interaction?.characterId) throw new Error('이름 기반 캐릭터 관계가 해석되지 않았습니다.');
const relationshipsRaw = await request(`/api/characters/relationships?userId=${userId}`, { token });
const relationships = Array.isArray(relationshipsRaw) ? relationshipsRaw : (relationshipsRaw.data || []);
const saved = relationships.find(item => Number(item.characterId) === Number(character.id));
if (!saved || saved.conversationCount !== 1 || Number(saved.likability) !== Number(result.interaction.newLikability)) throw new Error('후속 대화 관계가 서버에 저장되지 않았습니다.');
console.log(JSON.stringify({ success: true, userId, character: character.name, resolvedCharacterId: result.interaction.characterId, likabilityChange: result.interaction.likabilityChange, newLikability: result.interaction.newLikability, conversationCount: saved.conversationCount }, null, 2));
