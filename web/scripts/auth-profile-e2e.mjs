const baseUrl = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';

async function request(path, { token, method = 'GET', body, expectedStatus } = {}) {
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
  if (expectedStatus !== undefined) {
    if (response.status !== expectedStatus) throw new Error(`${method} ${path}: expected ${expectedStatus}, got ${response.status}`);
    return { status: response.status, data };
  }
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status}: ${text.slice(0, 300)}`);
  return data;
}

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

const nonce = Date.now();
const email = `codex.e2e.${nonce}@example.com`;
const password = `BizTalk!${nonce}Aa`;
const changedPassword = `Changed!${nonce}Bb`;

const signup = await request('/api/v1/auth/signup', {
  method: 'POST',
  body: { email, password, displayName: '통합 테스트 사용자' },
});
assert(signup.success && signup.accessToken && signup.userId, '일반 회원가입에 실패했습니다.');

const duplicate = await request('/api/v1/auth/signup', {
  method: 'POST',
  body: { email, password, displayName: '중복 사용자' },
  expectedStatus: 400,
});
assert(duplicate.data?.success === false, '중복 이메일 가입이 차단되지 않았습니다.');

const login = await request('/api/v1/auth/login', {
  method: 'POST',
  body: { email, password },
});
assert(login.success && login.userId === signup.userId, '일반 로그인 사용자 ID가 일치하지 않습니다.');
const token = login.accessToken;

const profile = await request('/api/v1/profile', { token });
assert(profile.email === email, '본인 프로필을 조회하지 못했습니다.');
const avatarUrl = '/assets/profile-avatars/avatar-03.jpg';
const updated = await request('/api/v1/profile', {
  token,
  method: 'PUT',
  body: { displayName: '수정된 테스트 사용자', avatarUrl, bio: '비즈니스 영어 협상 연습 중입니다.' },
});
assert(updated.displayName === '수정된 테스트 사용자' && updated.avatarUrl === avatarUrl, '프로필 변경이 저장되지 않았습니다.');

const invalidAvatar = await request('/api/v1/profile', {
  token,
  method: 'PUT',
  body: { avatarUrl: 'https://untrusted.example/avatar.jpg' },
  expectedStatus: 400,
});
assert(invalidAvatar.data?.message, '허용되지 않은 프로필 이미지 URL이 차단되지 않았습니다.');

const changed = await request('/api/v1/auth/password/change', {
  token,
  method: 'POST',
  body: { currentPassword: password, newPassword: changedPassword },
});
assert(changed.success, '로그인 상태 비밀번호 변경에 실패했습니다.');

const oldLogin = await request('/api/v1/auth/login', {
  method: 'POST',
  body: { email, password },
  expectedStatus: 400,
});
assert(oldLogin.data?.success === false, '이전 비밀번호 로그인이 차단되지 않았습니다.');
const newLogin = await request('/api/v1/auth/login', {
  method: 'POST',
  body: { email, password: changedPassword },
});
assert(newLogin.success && newLogin.userId === signup.userId, '변경한 비밀번호로 로그인하지 못했습니다.');

const persisted = await request('/api/v1/profile', { token: newLogin.accessToken });
assert(persisted.displayName === updated.displayName && persisted.bio === updated.bio, '재로그인 후 프로필이 복원되지 않았습니다.');

console.log(JSON.stringify({
  success: true,
  userId: signup.userId,
  checks: {
    signup: true,
    duplicateEmailBlocked: true,
    login: true,
    profilePersisted: true,
    invalidAvatarBlocked: true,
    passwordChanged: true,
    oldPasswordBlocked: true,
    newPasswordLogin: true,
  },
}, null, 2));
