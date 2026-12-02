const base = process.env.BIZTALK_API_URL || 'http://127.0.0.1:8080';
const auth = await fetch(`${base}/api/v1/auth/guest`, { method: 'POST', headers: { 'content-type': 'application/json' }, body: '{}' }).then((response) => response.json());
if (!auth.success) throw new Error('게스트 인증 실패');
const response = await fetch(`${base}/api/personalized/scenarios/game-stages`, {
  method: 'POST',
  headers: { 'content-type': 'application/json', authorization: `Bearer ${auth.accessToken}` },
  body: JSON.stringify({ userId: auth.userId, completedStages: 0, currentProgress: 0, stageCount: 5 }),
});
const generated = await response.json();
if (!response.ok || !generated.success) throw new Error(JSON.stringify(generated));
const scenario = generated.scenario;
const koreanUiFields = [scenario.title, scenario.description, ...scenario.stages.flatMap((stage) => [stage.title, stage.description])];
if (!koreanUiFields.every((value) => /[가-힣]/.test(String(value)))) throw new Error(`한국어 UI 필드 검증 실패: ${JSON.stringify(koreanUiFields)}`);
const learningByStage = scenario.stages.map((stage) => ({
  message: String(stage.message || ''),
  choices: (stage.choices || []).map((choice) => String(typeof choice === 'string' ? choice : (choice.text || choice.label || ''))).filter(Boolean),
}));
const invalidLearning = learningByStage.filter((stage) => !/[A-Za-z]/.test(stage.message) || stage.choices.length < 2 || !stage.choices.every((choice) => /[A-Za-z]/.test(choice)));
if (invalidLearning.length) throw new Error(`영어 학습 대사/선택지 검증 실패: ${JSON.stringify(invalidLearning)}`);
console.log(JSON.stringify({ success: true, title: scenario.title, stages: scenario.stages.length, koreanUi: true, englishLearningContent: true }, null, 2));
