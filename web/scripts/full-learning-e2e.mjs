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
  body: { deviceInfo: `full-learning-e2e-${Date.now()}` },
});
assert(auth.success && auth.userId && auth.accessToken, '게스트 인증 응답이 불완전합니다.');
const userId = Number(auth.userId);
const token = auth.accessToken;

const generated = await request('/api/personalized/scenarios/instant', {
  token,
  method: 'POST',
  body: {
    userId,
    topic: '해외 고객과 프로젝트 일정 지연 및 대안을 협의하기',
    difficulty: 'intermediate',
    duration: 10,
  },
});
const sessionId = generated.sessionId;
const scenario = generated.scenario;
assert(generated.success && sessionId, '즉석 시나리오 세션이 생성되지 않았습니다.');
assert(Array.isArray(scenario?.stages) && scenario.stages.length >= 5, '5단계 시나리오가 생성되지 않았습니다.');

const interactionResults = [];
const conversationHistory = [];
const calibrationResponses = [
  'I understand the impact on your launch. We take responsibility and can deliver the critical scope by Friday, followed by the remaining items on Tuesday. Would that protect your priorities?',
  'Yesterday delay because team no work good.',
  'That is your problem. Accept the delay and stop asking for updates.',
  'Could we confirm which deliverables are most time-sensitive so we can agree on a realistic recovery plan?',
  'Thank you for being candid. I will send a written recovery plan with owners, milestones, and daily updates, and I would value your feedback on it.',
];
for (const [index, stage] of scenario.stages.entries()) {
  const rawChoice = stage.choices?.[0];
  const generatedChoice = typeof rawChoice === 'string' ? rawChoice : rawChoice?.text;
  const userResponse = calibrationResponses[index] || generatedChoice || 'I understand your concern. Let me propose a practical next step.';
  const characterMessage = String(stage.message || '');
  conversationHistory.push({ role: 'assistant', content: characterMessage });
  const result = await request(`/api/scenario-sessions/${sessionId}/interact`, {
    token,
    method: 'POST',
    body: {
      stageId: String(stage.id),
      stageNumber: index + 1,
      characterMessage,
      userResponse,
      inputMethod: 'choice',
      interactionTime: 3,
      conversationHistory,
    },
  });
  assert(result.success, `${index + 1}단계 상호작용이 실패했습니다.`);
  assert(Number.isFinite(Number(result.feedback?.overallScore)), `${index + 1}단계 점수가 없습니다.`);
  interactionResults.push({
    stage: index + 1,
    score: Number(result.feedback.overallScore),
    likability: Number(result.feedback.characterReactions?.likability),
  });
  conversationHistory.push({ role: 'user', content: userResponse });
  const reply = result.feedback?.characterReactions?.feedback;
  if (reply) conversationHistory.push({ role: 'assistant', content: String(reply) });
}

const completed = await request(`/api/scenario-sessions/${sessionId}/complete`, { token, method: 'POST' });
assert(completed.success && completed.session?.interactions === scenario.stages.length, '세션 완료 결과가 저장된 단계 수와 다릅니다.');
const scoreSpread = Math.max(...interactionResults.map((item) => item.score)) - Math.min(...interactionResults.map((item) => item.score));
assert(scoreSpread >= 10, `좋은 답변과 부적절한 답변의 점수 차이가 부족합니다(${scoreSpread}점).`);
assert(new Set(interactionResults.map((item) => item.likability)).size > 1, '호감도가 발화에 따라 누적되지 않았습니다.');

const [history, badges, reviewQueue, dashboard] = await Promise.all([
  request(`/api/scenario-sessions/user/${userId}/history`, { token }),
  request(`/api/badges/user/${userId}`, { token }),
  request(`/api/review/queue/${userId}`, { token }),
  request(`/api/dashboard/overview/${userId}`, { token }),
]);
const details = await request(`/api/scenario-sessions/${sessionId}/details`, { token });
assert(details.success && details.session?.sessionId === sessionId, '실제 완료 세션 상세를 불러오지 못했습니다.');
assert(details.interactions?.length === scenario.stages.length, '대화 스크립트의 실제 상호작용 수가 다릅니다.');
assert(details.interactions.every((item) => item.characterMessage && item.userResponse && Number.isFinite(Number(item.score))), '대화 스크립트에 실제 대사·응답·점수가 누락됐습니다.');
const historyItems = history.history || [];
assert(historyItems.some((item) => item.sessionId === sessionId), '완료 세션이 사용자 이력에 없습니다.');
const reviewQueueItems = Array.isArray(reviewQueue.data) ? reviewQueue.data : (reviewQueue.items || reviewQueue.queue || []);
assert(reviewQueueItems.length > 0, '문법 오류·부적절한 답변이 복습 큐에 연결되지 않았습니다.');
assert(dashboard.stats?.completedSessions === 1, '대시보드 완료 세션 수가 실제 이력과 다릅니다.');
assert(dashboard.recentActivity?.some((item) => item.sessionId === sessionId), '대시보드 최근 활동에 실제 세션이 없습니다.');
assert(Math.abs(Number(dashboard.stats?.averageScore) - Number(completed.session.averageScore)) < 0.01, '대시보드 평균 점수가 실제 완료 점수와 다릅니다.');

const reviewDetails = await request(`/api/review/queue/${userId}/details`, { token });
const reviewItems = reviewDetails.data || [];
assert(reviewDetails.success && reviewItems.length > 0, '복습 상세 항목을 불러오지 못했습니다.');
const reviewSession = await request('/api/review/session/start', { token, method: 'POST', body: { userId, sessionType: 'grammar' } });
assert(reviewSession.success && reviewSession.data?.id, '복습 세션을 시작하지 못했습니다.');
const reviewAnswer = await request('/api/review/session/submit', { token, method: 'POST', body: {
  sessionId: reviewSession.data.id,
  reviewItemId: reviewItems[0].reviewItemId,
  userAnswer: reviewItems[0].correctedText,
} });
assert(reviewAnswer.success && reviewAnswer.data?.isCorrect === true, '추천 표현을 제출한 복습 답안이 정답 처리되지 않았습니다.');
const reviewCompleted = await request('/api/review/session/complete', { token, method: 'POST', body: { sessionId: reviewSession.data.id } });
assert(reviewCompleted.success && reviewCompleted.data?.isCompleted === true && reviewCompleted.data?.completedItems === 1, '복습 세션 완료가 저장되지 않았습니다.');

const shared = await request('/api/community/scenarios/share', {
  token,
  method: 'POST',
  body: { userId, sessionId, note: '일정 지연을 투명하게 설명하고 실행 가능한 대안을 제시하는 연습입니다.' },
});
assert(shared.sourceSessionId === sessionId && shared.alreadyShared === false, '완료 시나리오 공유가 생성되지 않았습니다.');
const sharedAgain = await request('/api/community/scenarios/share', {
  token,
  method: 'POST',
  body: { userId, sessionId, note: '중복 공유 확인' },
});
assert(sharedAgain.id === shared.id && sharedAgain.alreadyShared === true, '동일 시나리오의 중복 공유가 차단되지 않았습니다.');

console.log(JSON.stringify({
  success: true,
  userId,
  scenario: { title: scenario.title, stages: scenario.stages.length, provider: generated.provider || 'openai' },
  interactions: interactionResults,
  completion: {
    sessionId,
    averageScore: completed.session.averageScore,
    totalScore: completed.session.totalScore,
    interactions: completed.session.interactions,
  },
  persistence: {
    historyCount: historyItems.length,
    badgeCount: badges.badges?.length || 0,
    reviewQueueCount: reviewQueueItems.length,
    communityPostId: shared.id,
    duplicateSharePrevented: sharedAgain.alreadyShared === true,
    scriptInteractions: details.interactions.length,
    dashboardCompletedSessions: dashboard.stats.completedSessions,
    dashboardAverageScore: dashboard.stats.averageScore,
    dashboardRecentSessionMatched: dashboard.recentActivity.some((item) => item.sessionId === sessionId),
    reviewSessionCompleted: reviewCompleted.data.isCompleted,
    reviewCorrectAnswers: reviewCompleted.data.correctAnswers,
  },
}, null, 2));
