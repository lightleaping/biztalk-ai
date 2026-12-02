import React from 'react';

type State = { error: Error | null };

export class AppErrorBoundary extends React.Component<React.PropsWithChildren, State> {
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo) {
    console.error('앱 화면 렌더링 오류', error, info);
  }

  render() {
    if (!this.state.error) return this.props.children;
    return (
      <main className="min-h-dvh bg-slate-950 px-6 py-12 text-white flex items-center justify-center">
        <section className="w-full max-w-md rounded-3xl border border-white/10 bg-white/5 p-6 text-center shadow-2xl">
          <div className="mb-4 text-4xl" aria-hidden="true">🛠️</div>
          <h1 className="mb-2 text-xl font-semibold">화면을 불러오지 못했습니다</h1>
          <p className="mb-6 text-sm leading-6 text-slate-300">
            진행 내용은 서버에 저장됩니다. 화면을 다시 불러온 뒤 이어서 이용해 주세요.
          </p>
          <button
            className="w-full rounded-xl bg-blue-600 px-4 py-3 font-medium hover:bg-blue-500"
            onClick={() => window.location.reload()}
          >
            다시 불러오기
          </button>
          {import.meta.env.DEV && (
            <details className="mt-5 text-left text-xs text-slate-400">
              <summary>개발자 오류 정보</summary>
              <pre className="mt-2 whitespace-pre-wrap break-all">{this.state.error.message}</pre>
            </details>
          )}
        </section>
      </main>
    );
  }
}
