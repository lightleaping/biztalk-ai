const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const webUrl = process.env.BIZTALK_WEB_URL || 'http://127.0.0.1:3000';
const page = pages.find((item) => item.type === 'page' && item.url.startsWith(webUrl));
if (!page) throw new Error('BizTalk 브라우저 탭을 찾지 못했습니다.');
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
const result = await send('Runtime.evaluate', {
  expression: `(() => {
    const describe = (element) => {
      const rect = element.getBoundingClientRect();
      const style = getComputedStyle(element);
      return {
        tag: element.tagName,
        text: (element.innerText || element.getAttribute('placeholder') || element.getAttribute('aria-label') || '').trim().slice(0, 180),
        disabled: Boolean(element.disabled),
        visible: style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0,
        inViewport: rect.bottom > 0 && rect.top < innerHeight && rect.right > 0 && rect.left < innerWidth,
        rect: { left: Math.round(rect.left), top: Math.round(rect.top), right: Math.round(rect.right), bottom: Math.round(rect.bottom), width: Math.round(rect.width), height: Math.round(rect.height) },
      };
    };
    const controls = [...document.querySelectorAll('button,input,textarea,[role="button"]')].map(describe);
    const scrollContainers = [...document.querySelectorAll('*')].filter((element) => {
      const style = getComputedStyle(element);
      return ['auto','scroll'].includes(style.overflowY) && element.scrollHeight > element.clientHeight + 1;
    }).map((element) => ({
      tag: element.tagName,
      className: String(element.className).slice(0, 180),
      clientHeight: element.clientHeight,
      scrollHeight: element.scrollHeight,
      scrollTop: element.scrollTop,
    }));
    return {
      viewport: { width: innerWidth, height: innerHeight },
      bodyText: document.body.innerText.slice(0, 2400),
      controls,
      scrollContainers,
      horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
      speechCapabilities: {
        recognition: Boolean(window.SpeechRecognition || window.webkitSpeechRecognition),
        synthesis: 'speechSynthesis' in window,
        mediaDevices: Boolean(navigator.mediaDevices?.getUserMedia),
        secureContext: window.isSecureContext,
      },
    };
  })()`,
  returnByValue: true,
});
console.log(JSON.stringify(result.result.value, null, 2));
socket.close();
