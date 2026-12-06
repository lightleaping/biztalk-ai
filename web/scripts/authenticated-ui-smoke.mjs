const stamp = Date.now();
const signup = await fetch('http://127.0.0.1:8080/api/v1/auth/signup', {
  method: 'POST', headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ email: `qa.ui.${stamp}@example.com`, password: 'QaBiztalk!2026', displayName: '로그인 QA' }),
}).then((response) => response.json());
if (!signup.accessToken || !signup.userId) throw new Error('QA 로그인 계정을 만들지 못했습니다.');

const pages = await fetch('http://127.0.0.1:9223/json/list').then((response) => response.json());
const page = pages.find((item) => item.type === 'page' && item.title?.includes('BizTalk'));
if (!page) throw new Error('실행 중인 BizTalk WebView를 찾지 못했습니다.');
const socket = new WebSocket(page.webSocketDebuggerUrl);
await new Promise((resolve, reject) => { socket.addEventListener('open', resolve, { once: true }); socket.addEventListener('error', reject, { once: true }); });
let sequence = 0;
const pending = new Map();
socket.addEventListener('message', ({ data }) => {
  const message = JSON.parse(data); if (!message.id || !pending.has(message.id)) return;
  const handler = pending.get(message.id); pending.delete(message.id);
  message.error ? handler.reject(new Error(message.error.message)) : handler.resolve(message.result);
});
const send = (method, params = {}) => new Promise((resolve, reject) => { const id = ++sequence; pending.set(id, { resolve, reject }); socket.send(JSON.stringify({ id, method, params })); });
const evaluate = async (expression) => (await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })).result.value;
const wait = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));
const waitFor = async (text, timeout = 15000) => { const start = Date.now(); while (Date.now() - start < timeout) { if (await evaluate(`document.body.innerText.includes(${JSON.stringify(text)})`)) return true; await wait(300); } return false; };
const click = (text) => evaluate(`(() => { const e=[...document.querySelectorAll('button,a')].find(x=>x.textContent?.trim().includes(${JSON.stringify(text)})); if(!e)return false;e.click();return true;})()`);
const clickExact = (text) => evaluate(`(() => { const e=[...document.querySelectorAll('button,a')].find(x=>x.textContent?.trim()===${JSON.stringify(text)}); if(!e)return false;e.click();return true;})()`);
const snapshot = async (label) => ({ label, ...(await evaluate(`(() => ({ text:document.body.innerText.slice(0,1600), overflow:document.documentElement.scrollWidth>document.documentElement.clientWidth, viewport:[innerWidth,innerHeight] }))()`)) });

await send('Runtime.enable'); await send('Page.enable');
const auditWidth = Number(process.env.AUDIT_WIDTH || 384);
const auditHeight = Number(process.env.AUDIT_HEIGHT || 779);
await send('Emulation.setDeviceMetricsOverride', { width: auditWidth, height: auditHeight, deviceScaleFactor: 1, mobile: true, screenWidth: auditWidth, screenHeight: auditHeight });
await evaluate(`(() => { localStorage.setItem('accessToken', ${JSON.stringify(signup.accessToken)}); localStorage.setItem('userId', ${JSON.stringify(String(signup.userId))}); localStorage.setItem('displayName','로그인 QA'); localStorage.setItem('biztalk_onboarding_complete','true'); return true; })()`);
await send('Page.reload', { ignoreCache: true });
if (!await waitFor('로그인 QA', 20000)) throw new Error('일반 사용자 홈이 준비되지 않았습니다.');
const results = [await snapshot('dashboard')];

await click('복습'); if (!await waitFor('내 복습 큐')) throw new Error('복습 화면 이동 실패'); results.push(await snapshot('review'));
await click('배지'); if (!await waitFor('성취 현황')) throw new Error('성취 화면 이동 실패'); results.push(await snapshot('achievements'));
await click('획득 배지'); if (!await waitFor('배지 조건과 내 진행 상태')) throw new Error('배지 도감 이동 실패'); await waitFor('첫걸음', 10000); results.push(await snapshot('badge-catalog'));
await click('연습'); if (!await waitFor('연습 방식 선택')) throw new Error('연습 화면 이동 실패');
const selectedModes = [];
for (const mode of ['즉석', '주제 선택', '스토리']) {
  await evaluate(`(() => { const e=[...document.querySelectorAll('[role=tab]')].find(x=>x.textContent?.trim().includes(${JSON.stringify(mode)})); if(!e)return false;e.click();return true; })()`); await wait(500);
  selectedModes.push({ mode, selected: await evaluate(`(() => { const e=[...document.querySelectorAll('[role=tab]')].find(x=>x.textContent?.includes(${JSON.stringify(mode)})); return e?.getAttribute('data-state')==='active' || e?.getAttribute('aria-selected')==='true'; })()`) });
}
results.push({ ...(await snapshot('scenario-modes')), selectedModes });
await click('프로필'); if (!await waitFor('내 소개')) throw new Error('프로필 화면 이동 실패'); await waitFor('James', 10000); results.push(await snapshot('profile'));
await click('도움말·사용법'); if (!await waitFor('BizTalk AI 도움말')) throw new Error('도움말 이동 실패'); results.push(await snapshot('help'));
await clickExact('프로필'); await waitFor('내 소개');
await clickExact('학습 기록'); if (!await waitFor('학습 기록')) throw new Error('학습 기록 이동 실패'); results.push(await snapshot('history'));
await clickExact('프로필'); await waitFor('내 소개');
await clickExact('캐릭터'); if (!await waitFor('캐릭터')) throw new Error('캐릭터 목록 이동 실패'); results.push(await snapshot('characters'));
await clickExact('홈'); await waitFor('로그인 QA');
await click('함께 성장하는 커뮤니티'); if (!await waitFor('커뮤니티')) throw new Error('커뮤니티 이동 실패'); results.push(await snapshot('community'));
await clickExact('홈'); await waitFor('로그인 QA');
await click('캐릭터와 대화'); if (!await waitFor('캐릭터와 대화')) throw new Error('캐릭터 대화 목록 이동 실패'); results.push(await snapshot('character-chat-list'));
console.log(JSON.stringify(results, null, 2));
if (results.some((item) => item.overflow)) throw new Error('일반 사용자 화면에서 가로 넘침이 발견됐습니다.');
if (selectedModes.some((item) => !item.selected)) throw new Error('연습 모드 선택 표시가 동작하지 않습니다.');
await send('Emulation.clearDeviceMetricsOverride');
socket.close();
