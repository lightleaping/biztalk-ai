const page = await fetch('http://127.0.0.1:9223/json/new?http://127.0.0.1:3000/', { method: 'PUT' }).then((response) => response.json());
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
await send('Emulation.setDeviceMetricsOverride', { width: 320, height: 568, deviceScaleFactor: 1, mobile: true, screenWidth: 320, screenHeight: 568 });
await wait(5000);
const results = [await snapshot('onboarding')];
results.push({ label: 'skip-clicked', clicked: await clickText('건너뛰기') });
await wait(1200);
results.push(await snapshot('login'));
results.push({ label: 'guest-clicked', clicked: await clickText('게스트로 시작') });
await wait(5000);
results.push(await snapshot('dashboard'));
await send('Emulation.setDeviceMetricsOverride', { width: 568, height: 320, deviceScaleFactor: 1, mobile: true, screenWidth: 568, screenHeight: 320 });
await wait(1000);
results.push(await snapshot('dashboard-landscape'));
await send('Emulation.setDeviceMetricsOverride', { width: 320, height: 568, deviceScaleFactor: 1, mobile: true, screenWidth: 320, screenHeight: 568 });
results.push({ label: 'practice-clicked', clicked: await clickText('연습 시작') });
await wait(1200);
results.push(await snapshot('scenario-selection'));
results.push({ label: 'topic-entered', entered: await evaluate(`(() => {
  const input = document.querySelector('input[placeholder*="프로젝트 일정"]');
  if (!input) return false;
  const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
  setter.call(input, '해외 고객과 프로젝트 일정 지연 협의');
  input.dispatchEvent(new Event('input', { bubbles: true }));
  return true;
})()`) });
results.push({ label: 'conversation-start-clicked', clicked: await clickText('대화 시작') });
const conversationReady = await waitUntil(() => evaluate(`(() => {
  const text = document.body.innerText;
  return !text.includes('시나리오 생성 중...') && (text.includes('호감도') || text.includes('선택지') || text.includes('직접 입력'));
})()`));
if (!conversationReady) throw new Error('120초 안에 실제 대화 화면으로 진입하지 못했습니다.');
results.push(await snapshot('instant-conversation'));
console.log(JSON.stringify(results, null, 2));
const failures = results.filter((item) => item.horizontalOverflow === true);
if (failures.length) throw new Error(`가로 넘침 발견: ${failures.map((item) => item.label).join(', ')}`);
socket.close();
