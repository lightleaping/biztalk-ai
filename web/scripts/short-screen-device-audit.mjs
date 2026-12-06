const pages = await fetch('http://127.0.0.1:9223/json/list').then(response => response.json());
const page = pages.find(item => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('실행 중인 BizTalk 화면을 찾지 못했습니다.');

const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
  socket.addEventListener('open', resolve, { once: true });
  socket.addEventListener('error', reject, { once: true });
});
let id = 0;
const pending = new Map();
socket.addEventListener('message', ({ data }) => {
  const message = JSON.parse(data);
  const handler = pending.get(message.id);
  if (!handler) return;
  pending.delete(message.id);
  message.error ? handler.reject(new Error(message.error.message)) : handler.resolve(message.result);
});
const send = (method, params = {}) => new Promise((resolve, reject) => {
  const requestId = ++id;
  pending.set(requestId, { resolve, reject });
  socket.send(JSON.stringify({ id: requestId, method, params }));
});
const evaluate = async expression => (await send('Runtime.evaluate', {
  expression,
  returnByValue: true,
  awaitPromise: true,
})).result.value;

await send('Emulation.setDeviceMetricsOverride', {
  width: 320,
  height: 568,
  deviceScaleFactor: 1,
  mobile: true,
  screenWidth: 320,
  screenHeight: 568,
});

await evaluate(`localStorage.setItem('biztalk_onboarding_complete', 'true'); localStorage.removeItem('accessToken'); localStorage.removeItem('userId'); localStorage.removeItem('displayName'); location.reload(); true`);
await new Promise(resolve => setTimeout(resolve, 1800));
const loginAudit = await evaluate(`(() => {
  const page = document.querySelector('.login-page-main')?.parentElement;
  const serverButton = document.querySelector('.login-page-server > button');
  if (page) page.scrollTop = page.scrollHeight;
  const buttonRect = serverButton?.getBoundingClientRect();
  return {
    viewport: [innerWidth, innerHeight],
    horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
    scrollable: Boolean(page && page.scrollHeight > page.clientHeight),
    scrollTop: page?.scrollTop || 0,
    serverButtonVisibleAtBottom: Boolean(buttonRect && buttonRect.top >= 0 && buttonRect.bottom <= innerHeight),
    serverButtonRect: buttonRect ? { top: buttonRect.top, bottom: buttonRect.bottom } : null,
  };
})()`);

await evaluate(`localStorage.removeItem('biztalk_onboarding_complete'); location.reload(); true`);
await new Promise(resolve => setTimeout(resolve, 5000));
const onboardingAudit = await evaluate(`(() => {
  const nextButton = [...document.querySelectorAll('button')].find(button => /다음|연습 시작/.test(button.textContent || ''));
  const scroller = nextButton?.closest('.h-full');
  const rect = nextButton?.getBoundingClientRect();
  return {
    horizontalOverflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
    scrollable: Boolean(scroller && scroller.scrollHeight > scroller.clientHeight + 1),
    scrollerHeight: scroller ? { client: scroller.clientHeight, scroll: scroller.scrollHeight } : null,
    nextButtonFound: Boolean(nextButton),
    nextButtonVisibleAtBottom: Boolean(rect && rect.top >= 0 && rect.bottom <= innerHeight),
    nextButtonRect: rect ? { top: rect.top, bottom: rect.bottom } : null,
  };
})()`);

const failures = [
  loginAudit.horizontalOverflow,
  !loginAudit.serverButtonVisibleAtBottom,
  onboardingAudit.horizontalOverflow,
  onboardingAudit.scrollable,
  !onboardingAudit.nextButtonFound,
  !onboardingAudit.nextButtonVisibleAtBottom,
];
console.log(JSON.stringify({ success: !failures.some(Boolean), loginAudit, onboardingAudit }, null, 2));
await send('Emulation.clearDeviceMetricsOverride');
socket.close();
if (failures.some(Boolean)) throw new Error('짧은 화면 UI 검증에 실패했습니다.');
