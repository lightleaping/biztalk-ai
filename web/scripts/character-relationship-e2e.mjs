const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';

async function request(path, { token, method = 'GET', body } = {}) {
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: {
      ...(body ? { 'content-type': 'application/json' } : {}),
      ...(token ? { authorization: `Bearer ${token}` } : {}),
    },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  const text = await response.text();
  let data;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status}: ${text.slice(0, 400)}`);
  return data;
}

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

const auth = await request('/api/v1/auth/guest', { method: 'POST', body: {} });
assert(auth.success && auth.userId && auth.accessToken, '게스트 인증 실패');
const userId = Number(auth.userId);
const token = auth.accessToken;

const activeResult = await request('/api/characters/active', { token });
const characters = Array.isArray(activeResult) ? activeResult : activeResult.data;
assert(Array.isArray(characters) && characters.length > 0, '대화 가능한 캐릭터가 없습니다.');
const character = characters[0];

async function interact(userMessage) {
  const result = await request('/api/personalized/characters/interact', {
    token,
    method: 'POST',
    body: {
      userId,
      characterId: Number(character.id),
      characterName: character.name,
      characterRole: character.role,
      characterLikability: Number(character.initialLikability || 50),
      userMessage,
      context: 'free-character-chat',
      inputMethod: 'text',
    },
  });
  assert(result.success && result.interaction?.characterResponse, '실제 캐릭터 응답이 없습니다.');
  return result.interaction;
}

const supportive = await interact('I appreciate your guidance. I prepared the client data and would value your feedback before I present it.');
const dismissive = await interact('Your advice is useless. Stop wasting my time and just approve it.');

const relationshipResult = await request(`/api/characters/relationships?userId=${userId}`, { token });
const relationships = Array.isArray(relationshipResult) ? relationshipResult : relationshipResult.data;
const relationship = relationships.find((item) => Number(item.characterId) === Number(character.id));
assert(relationship, '캐릭터 관계가 저장되지 않았습니다.');
assert(Number(relationship.conversationCount) === 2, '대화 횟수가 실제 상호작용 수와 다릅니다.');
assert(Number(supportive.likabilityChange) > 0, '존중하고 협력적인 대화가 호감도에 긍정 반영되지 않았습니다.');
assert(Number(dismissive.likabilityChange) < 0, '무례하고 공격적인 대화가 호감도에 부정 반영되지 않았습니다.');
assert(Number(relationship.likability) === Number(dismissive.newLikability), '최종 호감도가 관계 조회에 영속 저장되지 않았습니다.');

console.log(JSON.stringify({
  success: true,
  userId,
  character: { id: character.id, name: character.name, role: character.role },
  supportive: { likabilityChange: supportive.likabilityChange, newLikability: supportive.newLikability },
  dismissive: { likabilityChange: dismissive.likabilityChange, newLikability: dismissive.newLikability },
  persisted: { likability: relationship.likability, conversationCount: relationship.conversationCount, relationshipLevel: relationship.relationshipLevel },
}, null, 2));
