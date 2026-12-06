const pages = await fetch('http://127.0.0.1:9223/json/list').then(response => response.json());
const page = pages.find(item => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('BizTalk WebView 없음');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', reject, { once: true }); });
socket.send(JSON.stringify({ id: 1, method: 'Runtime.evaluate', params: { expression: `(() => { const buttons = [...document.querySelectorAll('button')]; const button = buttons.find(item => item.getAttribute('aria-label')?.includes('이전')) || buttons[0]; if (!button) return { clicked: false, labels: [] }; const labels = buttons.map(item => item.getAttribute('aria-label') || item.textContent?.trim()).filter(Boolean); button.click(); return { clicked: true, labels }; })()`, returnByValue: true } }));
const result = await new Promise(resolve => socket.addEventListener('message', event => resolve(JSON.parse(event.data)), { once: true }));
console.log(JSON.stringify(result));
socket.close();
