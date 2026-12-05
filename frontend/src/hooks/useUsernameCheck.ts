'use client';

import { useEffect, useState } from 'react';
import { RESERVED_USERNAMES, USERNAME_PATTERN } from '@papermarket/shared';

export type UsernameStatus =
  | { state: 'idle' }
  | { state: 'checking' }
  | { state: 'ok' }
  | { state: 'invalid'; reason: string };

/** Validates a username locally, then asks the server whether it's free (debounced). */
export function useUsernameCheck(raw: string, current?: string): UsernameStatus {
  const [status, setStatus] = useState<UsernameStatus>({ state: 'idle' });
  const username = raw.trim().toLowerCase();

  useEffect(() => {
    if (!username) { setStatus({ state: 'idle' }); return; }
    if (username === current) { setStatus({ state: 'ok' }); return; }
    if (!USERNAME_PATTERN.test(username)) {
      setStatus({ state: 'invalid', reason: 'Use 3–20 lowercase letters, numbers or underscores.' });
      return;
    }
    if (RESERVED_USERNAMES.includes(username)) { setStatus({ state: 'invalid', reason: 'That username is reserved.' }); return; }

    setStatus({ state: 'checking' });
    const controller = new AbortController();
    const timer = setTimeout(async () => {
      try {
        const response = await fetch(`/api/proxy/api/v1/users/username-available?username=${encodeURIComponent(username)}`, { signal: controller.signal });
        const body = (await response.json()) as { available: boolean; reason: string | null };
        setStatus(body.available ? { state: 'ok' } : { state: 'invalid', reason: body.reason ?? 'That username is taken.' });
      } catch {
        if (!controller.signal.aborted) setStatus({ state: 'idle' });
      }
    }, 350);
    return () => { clearTimeout(timer); controller.abort(); };
  }, [username, current]);

  return status;
}

/** A friendly starting suggestion from an auto-generated username or display name. */
export function suggestUsername(current: string, displayName?: string | null): string {
  const base = (displayName || current.replace(/-[a-z0-9]{6}$/, '') || 'trader')
    .toLowerCase()
    .normalize('NFKD')
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 16);
  return base.length >= 3 ? base : `${base}_trader`.slice(0, 20);
}
