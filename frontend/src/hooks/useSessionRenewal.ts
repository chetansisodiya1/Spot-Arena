'use client';

import { useEffect } from 'react';

/** Renew this long before the access token expires. */
const RENEW_BEFORE_MS = 60_000;

/**
 * When the application token nears expiry we re-run the Google sign-in flow. Google can usually
 * complete it without another prompt for an existing account. Renewal waits while the tab is hidden
 * and runs as soon as the user returns.
 */
export function useSessionRenewal(): void {
  useEffect(() => {
    let timer: ReturnType<typeof setTimeout> | undefined;
    let expiresAt = 0;

    const renew = () => {
      const next = `${window.location.pathname}${window.location.search}`;
      window.location.assign(`/api/auth/login?renew=1&next=${encodeURIComponent(next)}`);
    };
    const schedule = () => {
      clearTimeout(timer);
      if (!expiresAt) return;
      const wait = expiresAt - RENEW_BEFORE_MS - Date.now();
      if (wait <= 0) {
        if (document.visibilityState === 'visible') renew();
        return;
      }
      timer = setTimeout(schedule, Math.min(wait, 60_000));
    };
    const load = async () => {
      try {
        const response = await fetch('/api/auth/session', { cache: 'no-store' });
        if (!response.ok) return;
        expiresAt = ((await response.json()) as { expiresAt?: number }).expiresAt ?? 0;
        schedule();
      } catch {
        /* offline: try again when visible */
      }
    };
    const onVisible = () => { if (document.visibilityState === 'visible') schedule(); };

    void load();
    document.addEventListener('visibilitychange', onVisible);
    return () => { clearTimeout(timer); document.removeEventListener('visibilitychange', onVisible); };
  }, []);
}
