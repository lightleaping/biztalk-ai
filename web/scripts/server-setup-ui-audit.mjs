const pages = await fetch('http://127.0.0.1:9223/json/list').then(response => response.json());
const page = pages.find(item => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('실행 중인 BizTalk 화면을 찾지 못했습니다.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', reject, { once: true }); });
let id = 0; const pending = new Map();
socket.addEventListener('message', ({ data }) => { const message = JSON.parse(data); const handler = pending.get(message.id); if (!handler) return; pending.delete(message.id); message.error ? handler.reject(new Error(message.error.message)) : handler.resolve(message.result); });
const send = (method, params = {}) => new Promise((resolve, reject) => { const requestId = ++id; pending.set(requestId, { resolve, reject }); socket.send(JSON.stringify({ id: requestId, method, params })); });
const evaluate = async expression => (await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })).result.value;
await evaluate(`localStorage.removeItem('accessToken'); localStorage.removeItem('userId'); localStorage.removeItem('displayName'); location.reload(); true`);
await new Promise(resolve => setTimeout(resolve, 1500));
const collapsedAudit = await evaluate(`(() => ({
  serverInputHidden: !document.querySelector('#server-url'),
  connectButtonHidden: ![...document.querySelectorAll('button')].some(button => button.textContent?.trim() === '연결'),
  setupButtonVisible: [...document.querySelectorAll('button')].some(button => button.textContent?.trim() === '서버 연결 설정'),
  horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth
}))()`);
if (!collapsedAudit.serverInputHidden || !collapsedAudit.connectButtonHidden || !collapsedAudit.setupButtonVisible || collapsedAudit.horizontalOverflow) {
  throw new Error(`서버 연결 기본 접힘 검증 실패: ${JSON.stringify(collapsedAudit)}`);
}
await evaluate(`([...document.querySelectorAll('button')].find(button => button.textContent?.trim() === '서버 연결 설정')?.click(), true)`);
await new Promise(resolve => setTimeout(resolve, 300));
const audit = await evaluate(`(() => ({ text: document.body.innerText, viewport: [innerWidth, innerHeight], horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth, serverInputVisible: Boolean(document.querySelector('#server-url')), connectButtonVisible: [...document.querySelectorAll('button')].some(button => button.textContent?.trim() === '연결') }))()`);
if (!audit.serverInputVisible || !audit.connectButtonVisible || audit.horizontalOverflow) throw new Error(`서버 연결 UI 검증 실패: ${JSON.stringify(audit)}`);
console.log(JSON.stringify({ success: true, collapsedAudit, expandedAudit: { ...audit, text: audit.text.slice(0, 1200) } }, null, 2));
socket.close();
