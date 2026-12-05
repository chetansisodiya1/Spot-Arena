'use client';

import { useEffect, useRef, useState } from 'react';
import Link from 'next/link';

interface GoogleCredentialResponse {
  credential?: string;
}

interface GoogleIdentityServices {
  accounts: {
    id: {
      initialize(options: {
        client_id: string;
        callback: (response: GoogleCredentialResponse) => void;
        auto_select?: boolean;
      }): void;
      renderButton(parent: HTMLElement, options: Record<string, unknown>): void;
    };
  };
}

declare global {
  interface Window {
    google?: GoogleIdentityServices;
  }
}

const GOOGLE_SCRIPT = 'https://accounts.google.com/gsi/client';

function loadGoogleScript(): Promise<void> {
  if (window.google?.accounts?.id) return Promise.resolve();
  const existing = document.querySelector<HTMLScriptElement>(`script[src="${GOOGLE_SCRIPT}"]`);
  if (existing) {
    return new Promise((resolve, reject) => {
      existing.addEventListener('load', () => resolve());
      existing.addEventListener('error', () => reject(new Error('Google sign-in failed to load')));
    });
  }
  return new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = GOOGLE_SCRIPT;
    script.async = true;
    script.defer = true;
    script.onload = () => resolve();
    script.onerror = () => reject(new Error('Google sign-in failed to load'));
    document.head.appendChild(script);
  });
}

function GoogleGIcon(): React.ReactElement {
  return (
    <svg viewBox="0 0 48 48" className="h-6 w-6" aria-hidden="true">
      <path
        fill="#EA4335"
        d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
      />
      <path
        fill="#4285F4"
        d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
      />
      <path
        fill="#FBBC05"
        d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
      />
      <path
        fill="#34A853"
        d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
      />
    </svg>
  );
}

export default function LoginPage(): React.ReactElement {
  const gisButtonRef = useRef<HTMLDivElement>(null);
  const lastWidthRef = useRef(0);

  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const clientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID ?? '';

  useEffect(() => {
    if (!clientId) return;
    let cancelled = false;

    const handleCredential = async (response: GoogleCredentialResponse): Promise<void> => {
      if (!response.credential) {
        setError('Google did not return a credential.');
        return;
      }
      setLoading(true);
      setError(null);
      const next = new URLSearchParams(window.location.search).get('next') ?? '/';
      try {
        const result = await fetch('/api/auth/google', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ credential: response.credential, next }),
        });
        const body = (await result.json()) as { next?: string; error?: string };
        if (!result.ok) throw new Error(body.error ?? 'Sign-in failed');
        window.location.assign(body.next ?? next);
      } catch (failure) {
        setLoading(false);
        setError(failure instanceof Error ? failure.message : 'Sign-in failed');
      }
    };

    const renderButton = () => {
      const container = gisButtonRef.current;
      const googleId = window.google?.accounts?.id;
      if (!container || !googleId) return;
      const width = Math.min(400, Math.max(200, Math.floor(container.clientWidth)));
      if (width === lastWidthRef.current) return;
      lastWidthRef.current = width;
      container.replaceChildren();
      googleId.renderButton(container, {
        type: 'standard',
        theme: 'filled_black',
        size: 'large',
        text: 'continue_with',
        shape: 'pill',
        logo_alignment: 'left',
        width,
      });
    };

    loadGoogleScript()
      .then(() => {
        if (cancelled || !window.google) return;
        window.google.accounts.id.initialize({
          client_id: clientId,
          callback: handleCredential,
          auto_select: new URLSearchParams(window.location.search).get('renew') === '1',
        });
        renderButton();
      })
      .catch((failure: unknown) => {
        if (!cancelled) setError(failure instanceof Error ? failure.message : 'Google sign-in failed to load');
      });

    const observer = new ResizeObserver(() => renderButton());
    if (gisButtonRef.current) observer.observe(gisButtonRef.current);

    return () => {
      cancelled = true;
      observer.disconnect();
    };
  }, [clientId]);

  return (
    <main className="flex min-h-screen items-center justify-center bg-gradient-to-b from-surface/80 via-surface/60 to-surface/80 min-h-screen overflow-hidden">
      <div className="relative max-w-md w-full max-h-[80vh] overflow-hidden">
        {/* Abstract background elements */}
        <div className="absolute inset-0 overflow-hidden">
          <div className="absolute top-0 left-0 w-full h-1/2 bg-[var(--brand)] opacity-5 rotate-6 -translate-x-1/2 -translate-y-1/2 rounded-full blur-lg"></div>
          <div className="absolute bottom-0 right-0 w-full h-1/2 bg-[var(--down)] opacity-5 rotate-6 -translate-x-1/2 -translate-y-1/2 rounded-full blur-lg"></div>
        </div>

        {/* Login Card - compact, balanced, properly centered */}
        <div className="relative mx-auto w-full max-w-screen-sm">
          {/* Card bg with subtle styling */}
          <div className="bg-white/80 backdrop-blur-xl border2 border-border/50 rounded-2xl p-6 sm:p-8 shadow-2xl overflow-hidden">
            {/* Brand header - centered */}
            <div className="text-center mb-6">
              <p className="text-xs font-semibold uppercase tracking-[0.2em] text-[var(--brand)]">PaperMarket</p>
              <h1 className="mt-2 text-xl font-display font-semibold leading-tight tracking-tight">Sign in to trade</h1>
              <p className="mt-2 text-base text-[var(--muted)] leading-relaxed">
                Use your Google account to open a paper trading portfolio.
              </p>
            </div>

            {/* Google Login Area */}
            {clientId ? (
              <div className="space-y-3">
                <div className="group relative h-14 w-full overflow-hidden rounded-full">
                  {/* Custom visual matching the approved design */}
                  <div
                    aria-hidden="true"
                    className="pointer-events-none absolute inset-0 z-10 flex items-center justify-center rounded-full bg-rail text-sm font-semibold text-white transition-colors group-hover:bg-black"
                  >
                    <span className="absolute left-1 flex h-12 w-12 items-center justify-center rounded-full bg-white shadow-[0_2px_10px_rgba(0,0,0,0.18)]">
                      <GoogleGIcon />
                    </span>
                    Continue with Google
                  </div>

                  {/* Official Google button on top (transparent) so a real click opens Google's popup */}
                  <div
                    ref={gisButtonRef}
                    className="absolute inset-0 z-20 flex items-center justify-center opacity-0 [&>div]:!w-full [&>div>div]:!w-full [&_div[role=button]]:!h-14 [&_div[role=button]]:!w-full"
                  />
                </div>

                {loading && (
                  <p className="text-center text-sm text-[var(--muted)]">Signing you in...</p>
                )}
              </div>
            ) : (
              <div className="space-y-3">
                <p className="text-sm text-[var(--muted)]">
                  Google sign-in is not configured for this build.
                </p>
                <Link
                  href="/api/auth/login"
                  className="btn inline-flex bg-[var(--brand)] text-[var(--onaccent)]"
                >
                  Continue in dev mode
                </Link>
              </div>
            )}

            {error && <p className="mt-4 text-sm text-[var(--down)]" role="alert">{error}</p>}

            <p className="mt-6 text-center text-xs text-[var(--muted)]">
              <Link href="/" className="underline underline-offset-2">Back to home</Link>
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}
