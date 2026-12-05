import type { NextRequest } from 'next/server';
import { SESSION_KEY } from './session';
import { EncryptJWT, jwtDecrypt, type JWTPayload } from 'jose';

const KEY = SESSION_KEY;

export interface Session {
  userId: string;
  accessToken: string;
  expiresAt: number;
}

export function requestOrigin(request: NextRequest): string {
  const host =
    request.headers.get('x-forwarded-host') ?? request.headers.get('host') ?? 'localhost:3000';
  const proto =
    request.headers.get('x-forwarded-proto') ??
    (host.startsWith('localhost') || host.startsWith('127.') ? 'http' : 'https');
  return `${proto}://${host}`;
}

/** Only same-origin relative paths are safe post-login destinations. */
export function safeNext(value: unknown, origin = 'http://localhost:3000'): string {
  if (typeof value !== 'string' || !value.startsWith('/') || value.startsWith('//')) return '/';
  try {
    const resolved = new URL(value, origin);
    return resolved.origin === new URL(origin).origin ? `${resolved.pathname}${resolved.search}${resolved.hash}` : '/';
  } catch {
    return '/';
  }
}

export async function seal<T extends object>(payload: T, ttlSeconds: number): Promise<string> {
  return new EncryptJWT({ ...payload } as JWTPayload)
    .setProtectedHeader({ alg: 'dir', enc: 'A256GCM' })
    .setIssuedAt()
    .setExpirationTime(`${ttlSeconds}s`)
    .encrypt(KEY);
}

export async function unseal<T>(token: string | undefined): Promise<T | null> {
  if (!token) return null;
  try {
    const { payload } = await jwtDecrypt(token, KEY, { clockTolerance: 60 });
    return payload as T;
  } catch {
    return null;
  }
}

export const COOKIE_SESSION = 'pm_session';

export function cookieOptionsFor(request?: NextRequest) {
  const isHttps = request
    ? requestOrigin(request).startsWith('https://')
    : process.env.NODE_ENV === 'production' && process.env.COOKIE_SECURE !== 'false';
  return {
    httpOnly: true,
    secure: isHttps,
    sameSite: 'lax' as const,
    path: '/',
  };
}

// Backwards-compatible default; prefer cookieOptionsFor(request) in route handlers.
export const cookieOptions = cookieOptionsFor();
