'use client';

import { Component, type ErrorInfo, type ReactNode } from 'react';

interface State {
  error: Error | null;
}

export default class ErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('PaperMarket crashed', error, info.componentStack);
  }

  render(): ReactNode {
    if (!this.state.error) return this.props.children;
    return (
      <main className="flex min-h-screen items-center justify-center p-4">
        <div className="panel max-w-md p-8 text-center">
          <h1 className="display text-3xl text-ink">Something broke.</h1>
          <p className="mt-3 text-sm text-inksoft">
            Your paper balance is safe. Reload to try again.
          </p>
          <pre className="mt-4 max-h-32 overflow-auto rounded-lg bg-surface p-3 text-left text-[11px] text-faint">
            {this.state.error.message}
          </pre>
          <button
            onClick={() => window.location.reload()}
            className="btn-brand mt-6 w-full py-3"
          >
            Reload PaperMarket
          </button>
        </div>
      </main>
    );
  }
}
