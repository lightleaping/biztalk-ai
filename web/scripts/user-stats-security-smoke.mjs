const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';

async function call(path, { token, method = 'GET', body, expected = 200 } = {}) {
  const response = await fetch(`${baseUrl}${path}`, {
    method,
    headers: { ...(token ? { authorization: `Bearer ${token}` } : {}), ...(body ? { 'content-type': 'application/json' } : {}) },
    ...(body ? { body: JSON.stringify(body) } : {}),
  });
  const text = await response.text();
  if (response.status !== expected) throw new Error(`${path}: expected ${expected}, got ${response.status}: ${text.slice(0, 300)}`);
  return text ? JSON.parse(text) : null;
}

const auth = await call('/api/v1/auth/guest', { method: 'POST', body: { deviceInfo: `stats-security-${Date.now()}` } });
if (!auth.userId || !auth.accessToken) throw new Error('게스트 인증 실패');
const userId = Number(auth.userId);
const token = auth.accessToken;
const stats = await call(`/api/user/${userId}/stats`, { token });
for (const key of ['totalSessions', 'completedSessions', 'averageScore', 'badges', 'currentStreak', 'longestStreak', 'level', 'points']) {
  if (!Object.hasOwn(stats, key)) throw new Error(`통계 필드 누락: ${key}`);
}
const anotherUserId = userId === 58 ? 57 : 58;
await call(`/api/user/${anotherUserId}/stats`, { token, expected: 403 });
await call(`/api/dashboard/overview/${anotherUserId}`, { token, expected: 403 });
await call(`/api/scenario-sessions/user/${anotherUserId}/history`, { token, expected: 403 });

console.log(JSON.stringify({ success: true, userId, ownStats: stats, crossUserAccess: 'blocked-403' }, null, 2));
