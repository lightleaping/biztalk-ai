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

const auth = await request('/api/v1/auth/guest', {
  method: 'POST',
  body: { deviceInfo: `scenario-modes-e2e-${Date.now()}` },
});
assert(auth.success && auth.userId && auth.accessToken, '게스트 인증에 실패했습니다.');
const userId = Number(auth.userId);
const token = auth.accessToken;

const modes = [
  {
    mode: 'fixed',
    path: '/api/personalized/scenarios/fixed',
    body: { userId, topic: '해외 파트너와 분기별 성과 검토 회의', difficulty: 'intermediate', duration: 10 },
  },
  {
    mode: 'game',
    path: '/api/personalized/scenarios/game-stages',
    body: { userId, completedStages: 0, currentProgress: 0, stageCount: 5 },
  },
];

const results = [];
for (const mode of modes) {
  const generated = await request(mode.path, { token, method: 'POST', body: mode.body });
  const sessionId = generated.sessionId;
  const scenario = generated.scenario;
  assert(generated.success && sessionId, `${mode.mode} 세션이 생성되지 않았습니다.`);
  assert(Array.isArray(scenario?.stages) && scenario.stages.length === 5, `${mode.mode}가 정확히 5단계가 아닙니다.`);

  const history = [];
  const stageResults = [];
  for (const [index, stage] of scenario.stages.entries()) {
    const rawChoice = stage.choices?.[index % Math.max(1, stage.choices?.length || 1)];
    const answer = typeof rawChoice === 'string'
      ? rawChoice
      : rawChoice?.text || 'I understand the concern. Could we confirm the priority and agree on the next action?';
    const message = String(stage.message || '');
    history.push({ role: 'assistant', content: message });
    const interaction = await request(`/api/scenario-sessions/${sessionId}/interact`, {
      token,
      method: 'POST',
      body: {
        stageId: String(stage.id),
        stageNumber: index + 1,
        characterMessage: message,
        userResponse: answer,
        inputMethod: 'choice',
        interactionTime: 2,
        conversationHistory: history,
      },
    });
    assert(interaction.success, `${mode.mode} ${index + 1}단계 진행 실패`);
    stageResults.push({ stage: index + 1, score: interaction.feedback?.overallScore });
    history.push({ role: 'user', content: answer });
  }

  const completed = await request(`/api/scenario-sessions/${sessionId}/complete`, { token, method: 'POST' });
  assert(completed.success && completed.session?.interactions === 5, `${mode.mode} 완료 저장 실패`);
  results.push({
    mode: mode.mode,
    sessionId,
    title: scenario.title,
    stages: stageResults,
    averageScore: completed.session.averageScore,
  });
}

const userHistory = await request(`/api/scenario-sessions/user/${userId}/history`, { token });
for (const result of results) {
  assert(userHistory.history?.some((item) => item.sessionId === result.sessionId), `${result.mode} 완료 세션이 이력에 없습니다.`);
}

console.log(JSON.stringify({ success: true, userId, results, completedHistoryCount: userHistory.history.length }, null, 2));
