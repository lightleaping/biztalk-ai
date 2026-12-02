const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const page = pages.find((item) => item.type === 'page' && item.url.startsWith('http://127.0.0.1:3000'));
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
const before = await evaluate(`document.body.innerText`);
const clicked = await evaluate(`(() => {
  const candidates = [...document.querySelectorAll('button')].filter((element) => element.textContent?.trim());
  const target = candidates.find((element) => element.textContent.includes("It's been quite busy")) || candidates.find((element) => element.textContent.includes('agenda'));
  if (!target) return false;
  target.click();
  return true;
})()`);
await new Promise((resolve) => setTimeout(resolve, 45000));
const after = await evaluate(`(() => ({ text: document.body.innerText, horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth }))()`);
console.log(JSON.stringify({ clicked, before: before.slice(0, 1000), after: { ...after, text: after.text.slice(0, 1800) } }, null, 2));
socket.close();
