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
  const { resolve, reject } = pending.get(message.id);
  pending.delete(message.id);
  message.error ? reject(new Error(message.error.message)) : resolve(message.result);
});
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const id = ++sequence;
  pending.set(id, { resolve, reject });
  socket.send(JSON.stringify({ id, method, params }));
});

await send('Page.enable');
await send('Runtime.enable');
const sizes = [
  { name: 'minimum-mobile-portrait', width: 320, height: 568, mobile: true },
  { name: 'minimum-mobile-landscape', width: 568, height: 320, mobile: true },
  { name: 'mobile-portrait', width: 390, height: 844, mobile: true },
  { name: 'mobile-landscape', width: 844, height: 390, mobile: true },
  { name: 'tablet', width: 768, height: 1024, mobile: true },
  { name: 'desktop', width: 1365, height: 768, mobile: false },
];
const results = [];
for (const size of sizes) {
  await send('Emulation.setDeviceMetricsOverride', {
    width: size.width,
    height: size.height,
    deviceScaleFactor: 1,
    mobile: size.mobile,
    screenWidth: size.width,
    screenHeight: size.height,
  });
  await send('Page.reload', { ignoreCache: true });
  await new Promise((resolve) => setTimeout(resolve, 9000));
  const evaluated = await send('Runtime.evaluate', {
    expression: `(() => ({
      viewport: { width: innerWidth, height: innerHeight },
      document: { clientWidth: document.documentElement.clientWidth, scrollWidth: document.documentElement.scrollWidth, clientHeight: document.documentElement.clientHeight, scrollHeight: document.documentElement.scrollHeight },
      body: { clientWidth: document.body.clientWidth, scrollWidth: document.body.scrollWidth },
      horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
      visibleText: document.body.innerText.slice(0, 500)
    }))()`,
    returnByValue: true,
  });
  results.push({ name: size.name, ...evaluated.result.value });
}
console.log(JSON.stringify(results, null, 2));
const failures = results.filter((result) => result.horizontalOverflow || result.document.scrollWidth > result.viewport.width);
if (failures.length) throw new Error(`가로 넘침 발견: ${failures.map((item) => item.name).join(', ')}`);
await send('Emulation.clearDeviceMetricsOverride');
socket.close();
