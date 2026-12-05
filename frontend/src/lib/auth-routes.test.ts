import { afterEach, describe, expect, it, vi } from 'vitest';
import { NextRequest } from 'next/server';
import { GET as login } from '@/app/api/auth/login/route';
import { POST as google } from '@/app/api/auth/google/route';
import { middleware } from '@/middleware';
import { COOKIE_SESSION, seal } from './auth';

const ORIGIN = 'http://localhost:3000';

async function sessionCookie(msLeft: number): Promise<string> {
  return seal({ userId: 'u1', accessToken: 't', expiresAt: Date.now() + msLeft }, 3600);
}

function request(path: string, cookies: Record<string, string> = {}): NextRequest {
  const req = new NextRequest(new URL(path, ORIGIN));
  for (const [name, value] of Object.entries(cookies)) req.cookies.set(name, value);
  return req;
}

function postRequest(path: string, body: unknown): NextRequest {
  return new NextRequest(new URL(path, ORIGIN), {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify(body),
  });
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('sign-in routes', () => {
  it('skips sign-in when already signed in with time to spare', async () => {
    const res = await login(request('/api/auth/login?next=/watchlist', { [COOKIE_SESSION]: await sessionCookie(10 * 60_000) }));
    expect(res.status).toBe(307);
    expect(res.headers.get('location')).toBe(`${ORIGIN}/watchlist`);
  });

  it('sends a signed-in user from the landing default to /trade', async () => {
    const res = await login(request('/api/auth/login', { [COOKIE_SESSION]: await sessionCookie(10 * 60_000) }));
    expect(res.headers.get('location')).toBe(`${ORIGIN}/trade`);
  });

  it('never redirects off-site after sign-in', async () => {
    const res = await login(request('/api/auth/login?next=https://evil.test/', { [COOKIE_SESSION]: await sessionCookie(10 * 60_000) }));
    expect(res.headers.get('location')).toBe(`${ORIGIN}/trade`);
  });
});

describe('Google credential exchange', () => {
  it('exchanges a credential and stores the application session', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({
      token: 'app.jwt.token',
      expiresIn: 3600,
      user: { id: 'user-1' },
    }), { status: 200, headers: { 'content-type': 'application/json' } }));
    vi.stubGlobal('fetch', fetchMock);

    const res = await google(postRequest('/api/auth/google', {
      credential: 'google-id-token',
      next: '/watchlist',
    }));

    expect(res.status).toBe(200);
    await expect(res.json()).resolves.toEqual({ ok: true, next: '/watchlist' });
    expect(res.cookies.get(COOKIE_SESSION)?.value).toBeTruthy();
    expect(fetchMock).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/auth/google',
      expect.objectContaining({ method: 'POST' }),
    );
  });

  it('rejects an off-site next destination', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify({
      token: 'app.jwt.token',
      expiresIn: 3600,
      user: { id: 'user-1' },
    }), { status: 200, headers: { 'content-type': 'application/json' } })));

    const res = await google(postRequest('/api/auth/google', {
      credential: 'google-id-token',
      next: 'https://evil.test/',
    }));

    await expect(res.json()).resolves.toEqual({ ok: true, next: '/' });
  });

  it('rejects a request without a credential', async () => {
    const res = await google(postRequest('/api/auth/google', { credential: '' }));
    expect(res.status).toBe(400);
  });

  it('passes through a rejected Google credential', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(
      JSON.stringify({ message: 'Invalid Google credential' }),
      { status: 401, headers: { 'content-type': 'application/json' } },
    )));

    const res = await google(postRequest('/api/auth/google', { credential: 'bad-token' }));
    expect(res.status).toBe(401);
  });

  it('preserves the duplicate email conflict and message', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(
      JSON.stringify({
        code: 'CONFLICT',
        message: 'An account with this email already exists. Sign in with the same Google account.',
      }),
      { status: 409, headers: { 'content-type': 'application/json' } },
    )));

    const res = await google(postRequest('/api/auth/google', { credential: 'google-id-token' }));

    expect(res.status).toBe(409);
    await expect(res.json()).resolves.toEqual({
      error: 'An account with this email already exists. Sign in with the same Google account.',
    });
  });
});

describe('middleware gate', () => {
  it('sends signed-out visitors to sign-in and back to the page they wanted', async () => {
    const res = await middleware(request('/portfolio'));
    expect(res.headers.get('location')).toBe(`${ORIGIN}/api/auth/login?next=%2Fportfolio`);
  });

  it('rejects and clears a forged session cookie', async () => {
    const res = await middleware(request('/trade', { [COOKIE_SESSION]: 'forged' }));
    expect(res.headers.get('location')).toContain('/api/auth/login');
    expect(res.headers.get('set-cookie')).toContain(`${COOKIE_SESSION}=;`);
  });

  it('rejects an expired session', async () => {
    const res = await middleware(request('/trade', { [COOKIE_SESSION]: await sessionCookie(-1_000) }));
    expect(res.headers.get('location')).toContain('/api/auth/login');
  });

  it('lets a valid session through', async () => {
    const res = await middleware(request('/trade', { [COOKIE_SESSION]: await sessionCookie(10 * 60_000) }));
    expect(res.headers.get('location')).toBeNull();
  });
});
