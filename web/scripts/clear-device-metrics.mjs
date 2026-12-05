const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const page = pages.find((item) => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('실행 중인 BizTalk WebView를 찾지 못했습니다.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
  socket.addEventListener('open', resolve, { once: true });
  socket.addEventListener('error', reject, { once: true });
});
socket.send(JSON.stringify({ id: 1, method: 'Emulation.clearDeviceMetricsOverride' }));
await new Promise((resolve, reject) => {
  socket.addEventListener('message', ({ data }) => {
    const message = JSON.parse(data);
    if (message.id !== 1) return;
    message.error ? reject(new Error(message.error.message)) : resolve();
  });
});
socket.close();
console.log(JSON.stringify({ success: true, restored: 'physical-device-metrics' }));
