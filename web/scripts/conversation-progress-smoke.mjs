const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const webUrl = process.env.BIZTALK_WEB_URL || 'http://127.0.0.1:3000';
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
const waitUntil = async (predicate, timeout = 60000, interval = 500) => {
  const started = Date.now();
  while (Date.now() - started < timeout) {
    if (await predicate()) return true;
    await wait(interval);
  }
  return false;
};
if (!await waitUntil(() => evaluate(`Boolean(document.querySelector('[data-testid="scenario-choice"]'))`), 30000)) {
  throw new Error('30초 안에 선택지가 열리지 않았습니다.');
}

const settingsSync = await evaluate(`(async () => {
  const settingsButton = [...document.querySelectorAll('button')].find((button) => button.getAttribute('aria-label')?.includes('대화 설정'));
  let voiceSetting = [...document.querySelectorAll('button')].find((button) => button.textContent?.includes('음성 듣기(TTS)'));
  if (!voiceSetting) settingsButton?.click();
  await new Promise((resolve) => setTimeout(resolve, 100));
  voiceSetting = [...document.querySelectorAll('button')].find((button) => button.textContent?.includes('음성 듣기(TTS)'));
  voiceSetting?.click();
  await new Promise((resolve) => setTimeout(resolve, 100));
  const saved = JSON.parse(localStorage.getItem('biztalk_settings') || '{}');
  const topVoice = [...document.querySelectorAll('button')].some((button) => button.getAttribute('aria-label') === '캐릭터 음성 끄기');
  const modal = [...document.querySelectorAll('h3')].find((heading) => heading.textContent?.includes('대화 설정'))?.closest('.bg-white');
  const close = modal?.querySelector('.border-b button');
  close?.click();
  return { dialogOpened: Boolean(voiceSetting), savedVoice: saved.characterOutput === 'voice' && saved.ttsEnabled === true, topVoice };
})()`);
if (!settingsSync.dialogOpened || !settingsSync.savedVoice || !settingsSync.topVoice) {
  throw new Error(`설정과 아이콘 동기화 실패: ${JSON.stringify(settingsSync)}`);
}
const before = await evaluate(`document.body.innerText`);
const clicked = await evaluate(`(() => {
  const target = document.querySelector('[data-testid="scenario-choice"]');
  if (!target) return false;
  target.click();
  return true;
})()`);
await wait(300);
if (!await waitUntil(() => evaluate(`(() => {
  const text = document.body.innerText;
  return Boolean(document.querySelector('[data-testid="scenario-choice"]')) && text !== ${JSON.stringify(before)} && !text.includes('답변을 반영하고 다음 장면을 준비하고 있어요');
})()`), 90000)) {
  throw new Error('선택 후 90초 안에 다음 장면으로 이동하지 못했습니다.');
}
const after = await evaluate(`(() => ({ text: document.body.innerText, horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth }))()`);
console.log(JSON.stringify({ settingsSync, clicked, before: before.slice(0, 1000), after: { ...after, text: after.text.slice(0, 1800) } }, null, 2));
if (!clicked) throw new Error('대화 선택지를 찾거나 누르지 못했습니다.');
if (after.text === before) throw new Error('선택 후 대화 상태가 변경되지 않았습니다.');
if (after.horizontalOverflow) throw new Error('선택 후 대화 화면에 가로 넘침이 발생했습니다.');
socket.close();
