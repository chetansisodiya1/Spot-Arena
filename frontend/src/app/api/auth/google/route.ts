import { NextRequest, NextResponse } from 'next/server';
import { COOKIE_SESSION, cookieOptionsFor, requestOrigin, safeNext, seal } from '@/lib/auth';

const API_BASE = process.env.API_BASE_URL ?? 'http://localhost:8080';

interface GoogleLoginResponse {
  token?: string;
  expiresIn?: number;
  user?: { id?: string };
}

export async function POST(request: NextRequest): Promise<NextResponse> {
  let payload: { credential?: unknown; next?: unknown };
  try {
    payload = (await request.json()) as { credential?: unknown; next?: unknown };
  } catch {
    return NextResponse.json({ error: 'Invalid request body' }, { status: 400 });
  }

  if (typeof payload.credential !== 'string' || payload.credential.length === 0) {
    return NextResponse.json({ error: 'Missing Google credential' }, { status: 400 });
  }

  let upstream: Response;
  try {
    upstream = await fetch(`${API_BASE}/api/v1/auth/google`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ credential: payload.credential }),
      cache: 'no-store',
    });
  } catch (error) {
    console.error('Google sign-in API unreachable:', error instanceof Error ? error.message : error);
    return NextResponse.json({ error: 'Sign-in service unavailable' }, { status: 502 });
  }

  if (!upstream.ok) {
    const detail = await upstream.text();
    let message = 'Google sign-in failed';
    try {
      const parsed = JSON.parse(detail) as { message?: unknown };
      if (typeof parsed.message === 'string' && parsed.message.length > 0) {
        message = parsed.message;
      }
    } catch {
      /* non-JSON upstream error */
    }
    console.error('Google sign-in rejected:', upstream.status, detail.slice(0, 500));
    const status = upstream.status >= 400 && upstream.status < 500 ? upstream.status : 502;
    return NextResponse.json({ error: message }, { status });
  }

  const result = (await upstream.json()) as GoogleLoginResponse;
  if (!result.token || !result.user?.id) {
    return NextResponse.json({ error: 'Invalid sign-in response' }, { status: 502 });
  }

  const expiresIn = Number.isFinite(result.expiresIn) && (result.expiresIn ?? 0) > 0
    ? Number(result.expiresIn)
    : 3600;
  const sessionSeconds = Math.max(60, Math.floor(expiresIn) - 30);
  const origin = requestOrigin(request);
  const next = safeNext(payload.next, origin);
  const session = await seal(
    {
      userId: result.user.id,
      accessToken: result.token,
      expiresAt: Date.now() + sessionSeconds * 1000,
    },
    sessionSeconds,
  );

  const response = NextResponse.json({ ok: true, next });
  response.cookies.set(COOKIE_SESSION, session, {
    ...cookieOptionsFor(request),
    maxAge: sessionSeconds,
  });
  return response;
}
