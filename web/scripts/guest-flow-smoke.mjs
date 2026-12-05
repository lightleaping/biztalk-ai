const webUrl = process.env.BIZTALK_WEB_URL || 'http://127.0.0.1:3000';
const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const page = pages.find((item) => item.type === 'page' && (item.url.startsWith(webUrl) || item.title?.includes('BizTalk')));
if (!page) throw new Error('실행 중인 BizTalk 페이지를 찾지 못했습니다.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
  socket.addEventListener('open', resolve, { once: true });
  socket.addEventListener('error', reject, { once: true });
});
let sequence = 0;
const pending = new Map();
socket.addEventListener('message', ({ data }) => {
  const message = JSON.parse(data);
  if (!message.id || !pending.has(message.id)) return;
  const handler = pending.get(message.id);
  pending.delete(message.id);
  message.error ? handler.reject(new Error(message.error.message)) : handler.resolve(message.result);
});
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++sequence;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});
const evaluate = async (expression) => (await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })).result.value;
const wait = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));
const waitUntil = async (predicate, timeout = 120000, interval = 2000) => {
  const started = Date.now();
  while (Date.now() - started < timeout) {
    if (await predicate()) return true;
    await wait(interval);
  }
  return false;
};
const snapshot = async (label) => ({ label, ...(await evaluate(`(() => ({
  text: document.body.innerText.slice(0, 1200),
  viewport: [innerWidth, innerHeight],
  documentWidth: [document.documentElement.clientWidth, document.documentElement.scrollWidth],
  horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
  accessToken: Boolean(localStorage.getItem('accessToken')),
  userId: localStorage.getItem('userId')
}))()`)) });
const clickText = (text) => evaluate(`(() => {
  const target = [...document.querySelectorAll('button,a')].find((element) => element.textContent?.trim().includes(${JSON.stringify(text)}));
  if (!target) return false;
  target.click();
  return true;
})()`);

await send('Page.enable');
await send('Runtime.enable');
await evaluate(`(() => { localStorage.clear(); sessionStorage.clear(); return true; })()`);
await send('Page.reload', { ignoreCache: true });
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('건너뛰기')`), 30000, 500)) {
  throw new Error('온보딩 화면이 30초 안에 준비되지 않았습니다.');
}
const results = [await snapshot('onboarding')];
results.push({ label: 'skip-clicked', clicked: await clickText('건너뛰기') });
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('게스트로 시작')`), 15000, 500)) {
  throw new Error('로그인 화면이 15초 안에 준비되지 않았습니다.');
}
results.push(await snapshot('login'));
results.push({ label: 'guest-clicked', clicked: await clickText('게스트로 시작') });
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('연습 시작') && document.body.innerText.includes('커뮤니티 참여하기')`), 30000, 500)) {
  throw new Error('게스트 대시보드가 30초 안에 준비되지 않았습니다.');
}
results.push(await snapshot('dashboard'));
results.push({ label: 'practice-clicked', clicked: await clickText('연습 시작') });
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('연습 방식 선택')`), 15000, 500)) {
  throw new Error('연습 방식 선택 화면이 15초 안에 준비되지 않았습니다.');
}
results.push(await snapshot('scenario-selection'));
results.push({ label: 'topic-entered', entered: await evaluate(`(() => {
  const input = document.querySelector('#instant-topic');
  if (!input) return false;
  const setter = Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype, 'value').set;
  setter.call(input, '해외 고객과 프로젝트 일정 지연 협의');
  input.dispatchEvent(new Event('input', { bubbles: true }));
  return true;
})()`) });
results.push({ label: 'conversation-start-clicked', clicked: await clickText('대화 시작') });
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('선택 전에 확인하세요')`), 15000, 500)) {
  throw new Error('시나리오 준비 화면으로 이동하지 못했습니다.');
}
results.push(await snapshot('scenario-preparation'));
if (!await waitUntil(() => evaluate(`document.body.innerText.includes('시나리오 준비 완료')`), 180000, 1000)) {
  results.push(await snapshot('scenario-preparation-timeout'));
  throw new Error('180초 안에 시나리오 준비가 완료되지 않았습니다.');
}
results.push({ label: 'prepared-scenario-start-clicked', clicked: await clickText('시나리오 시작') });
const conversationReady = await waitUntil(() => evaluate(`(() => {
  const text = document.body.innerText;
  return !text.includes('시나리오 생성 중...') && (text.includes('호감도') || text.includes('선택지') || text.includes('직접 입력'));
})()`), 30000, 500);
if (!conversationReady) {
  results.push(await snapshot('conversation-timeout'));
  console.log(JSON.stringify(results, null, 2));
  throw new Error('120초 안에 실제 대화 화면으로 진입하지 못했습니다.');
}
results.push(await snapshot('instant-conversation'));
console.log(JSON.stringify(results, null, 2));
const failures = results.filter((item) => item.horizontalOverflow === true);
if (failures.length) throw new Error(`가로 넘침 발견: ${failures.map((item) => item.label).join(', ')}`);
const requiredActions = results.filter((item) => Object.hasOwn(item, 'clicked') || Object.hasOwn(item, 'entered'));
const failedActions = requiredActions.filter((item) => item.clicked === false || item.entered === false);
if (failedActions.length) throw new Error(`필수 동작 실패: ${failedActions.map((item) => item.label).join(', ')}`);
await send('Emulation.clearDeviceMetricsOverride');
socket.close();
