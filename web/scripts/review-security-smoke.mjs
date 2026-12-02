const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';
async function raw(path, { token, method = 'GET', body } = {}) {
  const response = await fetch(`${baseUrl}${path}`, { method, headers: { ...(token ? { authorization: `Bearer ${token}` } : {}), ...(body ? { 'content-type': 'application/json' } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) });
  const text = await response.text();
  return { status: response.status, data: text ? JSON.parse(text) : null };
}
const guest = async label => {
  const result = await raw('/api/v1/auth/guest', { method: 'POST', body: { deviceInfo: `${label}-${Date.now()}` } });
  if (result.status !== 200) throw new Error(`게스트 인증 실패: ${result.status}`);
  return { userId: Number(result.data.userId), token: result.data.accessToken };
};
const owner = await guest('review-owner');
const attacker = await guest('review-other');
const started = await raw('/api/review/session/start', { token: owner.token, method: 'POST', body: { userId: owner.userId, sessionType: 'grammar' } });
if (started.status !== 200 || !started.data?.data?.id) throw new Error(`복습 세션 생성 실패: ${JSON.stringify(started)}`);
const sessionId = started.data.data.id;
const blocked = await raw('/api/review/session/complete', { token: attacker.token, method: 'POST', body: { sessionId } });
if (blocked.status !== 403) throw new Error(`교차 사용자 복습 완료가 차단되지 않음: ${blocked.status}`);
const completed = await raw('/api/review/session/complete', { token: owner.token, method: 'POST', body: { sessionId } });
if (completed.status !== 200 || completed.data?.data?.isCompleted !== true) throw new Error('소유자의 복습 세션 완료 실패');
console.log(JSON.stringify({ success: true, ownerUserId: owner.userId, otherUserId: attacker.userId, sessionId, crossUserComplete: 'blocked-403', ownerComplete: true }, null, 2));
