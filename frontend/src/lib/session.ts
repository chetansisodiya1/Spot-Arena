import { jwtDecrypt } from 'jose';

/** Edge-safe session primitives (no Node `crypto`/`Buffer`), shared by middleware and server code. */

export const SESSION_COOKIE = 'sa_session';

export interface SessionPayload {
  userId: string;
  accessToken: string;
  expiresAt: number;
}

function decodeKey(raw: string | undefined): Uint8Array {
  if (raw) {
    try {
      // Accept both standard base64 (`openssl rand -base64 32`) and base64url.
      const normalized = raw.trim().replace(/-/g, '+').replace(/_/g, '/');
      const bytes = Uint8Array.from(atob(normalized), (c) => c.charCodeAt(0));
      if (bytes.length === 32) return bytes;
    } catch {
      /* invalid key */
    }
  }
  // A missing or malformed key must never fall back to a public key in production: anyone could
  // forge a session cookie. Return a random key instead, so no cookie verifies and nobody can sign
  // in until the key is fixed (the error below says why). `next build` runs with NODE_ENV=production
  // too, so this must not throw at import time.
  if (process.env.NODE_ENV === 'production') {
    if (process.env.NEXT_PHASE !== 'phase-production-build') {
      console.error('SESSION_ENCRYPTION_KEY is missing or not 32 bytes of base64; sign-in is disabled.');
    }
    return crypto.getRandomValues(new Uint8Array(32));
  }
  return new TextEncoder().encode('00000000000000000000000000000000');
}

export const SESSION_KEY = decodeKey(process.env.SESSION_ENCRYPTION_KEY);

/** Returns the session only if the cookie decrypts with our key and has not expired. */
export async function readSession(token: string | undefined): Promise<SessionPayload | null> {
  if (!token) return null;
  try {
    const { payload } = await jwtDecrypt(token, SESSION_KEY, { clockTolerance: 60 });
    const session = payload as unknown as SessionPayload;
    if (typeof session.expiresAt !== 'number' || session.expiresAt <= Date.now() || !session.userId) return null;
    return session;
  } catch {
    return null;
  }
}
