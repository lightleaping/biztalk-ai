const pages = await fetch('http://127.0.0.1:9223/json/list').then(response => response.json());
const page = pages.find(item => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('실행 중인 BizTalk 실기기 화면을 찾지 못했습니다.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', reject, { once: true }); });
let sequence = 0;
const pending = new Map();
socket.addEventListener('message', ({ data }) => {
  const message = JSON.parse(data);
  if (!message.id || !pending.has(message.id)) return;
  const handler = pending.get(message.id); pending.delete(message.id);
  message.error ? handler.reject(new Error(message.error.message)) : handler.resolve(message.result);
});
const send = (method, params = {}) => new Promise((resolve, reject) => { const id = ++sequence; pending.set(id, { resolve, reject }); socket.send(JSON.stringify({ id, method, params })); });
const evaluate = async expression => (await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })).result.value;
const wait = ms => new Promise(resolve => setTimeout(resolve, ms));
const waitUntil = async (predicate, timeout = 120000, interval = 500) => { const started = Date.now(); while (Date.now() - started < timeout) { if (await predicate()) return true; await wait(interval); } return false; };
const screenAudit = label => evaluate(`(() => {
  const choiceButtons = [...document.querySelectorAll('[data-testid="scenario-choice"]')];
  const textNodes = [...document.querySelectorAll('p,h1,h2,h3,h4,span,button')].filter(el => el.offsetParent !== null && el.textContent?.trim());
  return {
    label: ${JSON.stringify(label)},
    text: document.body.innerText.slice(0, 1600),
    viewport: [innerWidth, innerHeight],
    horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
    overflowingText: textNodes.filter(el => el.scrollWidth > el.clientWidth + 2 && getComputedStyle(el).overflowX !== 'auto').slice(0, 8).map(el => el.textContent.trim().slice(0, 100)),
    choices: choiceButtons.map(button => ({ text: button.innerText.trim(), width: [button.clientWidth, button.scrollWidth], rect: (() => { const r = button.getBoundingClientRect(); return [Math.round(r.top), Math.round(r.bottom)]; })() })),
    characterImage: document.querySelector('img[alt$="프로필 사진"]')?.getAttribute('src') || null,
  };
})()`);

const results = [];
let previousChoices = '';
let scenarioPortrait = null;
if (!await evaluate(`Boolean(document.querySelector('[data-testid="scenario-choice"]'))`)) {
  await evaluate(`(() => { const button = [...document.querySelectorAll('button')].find(item => item.textContent?.trim() === '연습 시작'); button?.click(); return Boolean(button); })()`);
  await waitUntil(() => evaluate(`document.body.innerText.includes('연습 방식 선택')`), 15000);
  await evaluate(`(() => { const topic = document.querySelector('#instant-topic'); if (!topic) return false; const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value').set; setter.call(topic, '해외 고객에게 프로젝트 일정 변경과 대안을 설명하는 상황'); topic.dispatchEvent(new Event('input', { bubbles: true })); return true; })()`);
  await evaluate(`(() => { const button = [...document.querySelectorAll('button')].find(item => item.textContent?.trim() === '대화 시작'); button?.click(); return Boolean(button); })()`);
  if (!await waitUntil(() => evaluate(`document.body.innerText.includes('선택 전에 확인하세요')`), 15000)) throw new Error('시나리오 준비 화면으로 이동하지 못했습니다.');
  if (!await waitUntil(() => evaluate(`[...document.querySelectorAll('button')].some(item => item.textContent?.trim() === '시나리오 시작')`), 240000)) throw new Error('시나리오 생성이 완료되지 않았습니다.');
  await evaluate(`(() => { const button = [...document.querySelectorAll('button')].find(item => item.textContent?.trim() === '시나리오 시작'); button?.click(); return Boolean(button); })()`);
}
for (let stage = 1; stage <= 5; stage += 1) {
  const ready = await waitUntil(() => evaluate(`(() => {
    const choices = [...document.querySelectorAll('[data-testid="scenario-choice"]')];
    return choices.length >= 3 && JSON.stringify(choices.map(button => button.innerText.trim())) !== ${JSON.stringify(previousChoices)};
  })()`), 120000);
  if (!ready) throw new Error(`${stage}단계 선택지 3개가 준비되지 않았습니다.`);
  const audit = await screenAudit(`stage-${stage}`);
  results.push(audit);
  if (!scenarioPortrait) scenarioPortrait = audit.characterImage;
  if (audit.horizontalOverflow || audit.overflowingText.length) throw new Error(`${stage}단계 문장 넘침: ${JSON.stringify(audit.overflowingText)}`);
  if (audit.choices.some(choice => choice.width[1] > choice.width[0] + 2)) throw new Error(`${stage}단계 선택지 내부 가로 잘림`);
  previousChoices = JSON.stringify(audit.choices.map(choice => choice.text));
  const clicked = await evaluate(`(() => { const button = document.querySelector('[data-testid="scenario-choice"]'); if (!button) return false; button.click(); return true; })()`);
  if (!clicked) throw new Error(`${stage}단계 선택지를 누르지 못했습니다.`);
  if (stage < 5) await waitUntil(() => evaluate(`document.body.innerText.includes('답변을 반영하고 다음 장면을 준비하고 있어요') || !document.querySelector('[data-testid="scenario-choice"]')`), 10000);
}

if (!await waitUntil(() => evaluate(`document.body.innerText.includes('선택 결과 복기')`), 120000)) throw new Error('완료 결과 화면으로 이동하지 못했습니다.');
results.push(await screenAudit('ending-result'));
if (process.env.BIZTALK_STOP_AT_ENDING === '1') {
  console.log(JSON.stringify({ success: true, stoppedAt: 'ending-result', results }, null, 2));
  socket.close();
  process.exit(0);
}
await evaluate(`([...document.querySelectorAll('button')].find(button => button.textContent?.includes('선택 결과 복기'))?.click(), true)`);
await wait(300);
const reviewAudit = await screenAudit('review-card-1');
results.push(reviewAudit);
if (!reviewAudit.text.includes('판정 근거')) throw new Error('복기 카드의 판정 근거가 표시되지 않았습니다.');
const nextClicked = await evaluate(`(() => { const button = [...document.querySelectorAll('button')].find(item => item.textContent?.trim() === '다음 선택'); if (!button || button.disabled) return false; button.click(); return true; })()`);
if (nextClicked) { await wait(200); results.push(await screenAudit('review-card-2')); }
await evaluate(`([...document.querySelectorAll('button')].find(button => button.getAttribute('aria-label') === '완료 화면으로 돌아가기')?.click(), true)`);
await evaluate(`([...document.querySelectorAll('button')].find(button => button.textContent?.includes('캐릭터 관계 확인'))?.click(), true)`);
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('이번 대화가 관계에 어떻게 반영됐는지 확인하세요.')`), 15000)) throw new Error('캐릭터 관계 화면으로 이동하지 못했습니다.');
const relationshipAudit = await screenAudit('character-relationship');
results.push(relationshipAudit);
if (!relationshipAudit.characterImage) throw new Error('캐릭터 관계 화면에 인물 사진이 없습니다.');
if (scenarioPortrait && relationshipAudit.characterImage !== scenarioPortrait) throw new Error(`시나리오와 관계 화면 사진이 다릅니다: ${scenarioPortrait} / ${relationshipAudit.characterImage}`);
if (results.some(item => item.horizontalOverflow || item.overflowingText.length)) throw new Error('완료 흐름 중 문장 또는 화면 넘침이 발견됐습니다.');
console.log(JSON.stringify({ success: true, scenarioPortrait, results }, null, 2));
socket.close();
