import { NextRequest, NextResponse } from 'next/server';
import { COOKIE_SESSION, cookieOptionsFor, requestOrigin, safeNext, seal } from '@/lib/auth';
import { readSession } from '@/lib/session';
import { HOME_ROUTE } from '@/lib/routes';

const API_BASE = process.env.API_BASE_URL ?? 'http://localhost:8080';
const GOOGLE_CLIENT_ID = process.env.GOOGLE_CLIENT_ID ?? process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID ?? '';

export async function GET(request: NextRequest): Promise<NextResponse> {
  const origin = requestOrigin(request);

  // Already signed in with time to spare: skip the sign-in round-trip.
  // `renew=1` (renewal before expiry) always goes through sign-in for a fresh token.
  if (request.nextUrl.searchParams.get('renew') !== '1') {
    const current = await readSession(request.cookies.get(COOKIE_SESSION)?.value);
    if (current && current.expiresAt - Date.now() > 2 * 60_000) {
      const next = safeNext(request.nextUrl.searchParams.get('next'), origin);
      return NextResponse.redirect(new URL(next === '/' ? HOME_ROUTE : next, origin));
    }
  }

  if (GOOGLE_CLIENT_ID) {
    const target = new URL('/login', origin);
    const next = request.nextUrl.searchParams.get('next');
    if (next) target.searchParams.set('next', next);
    if (request.nextUrl.searchParams.get('renew') === '1') target.searchParams.set('renew', '1');
    return NextResponse.redirect(target);
  }

  // Local dev shortcut (pairs with the API's DEV_AUTH_BYPASS). Never in production: a missing
  // client id there is a misconfiguration, not a reason to mint sessions.
  if (process.env.NODE_ENV === 'production') {
    console.error('GOOGLE_CLIENT_ID is not set; sign-in is disabled.');
    return NextResponse.redirect(new URL('/?authError=not_configured', origin));
  }

  try {
    const response = await fetch(`${API_BASE}/api/v1/users/me`, { cache: 'no-store' });
    if (!response.ok) throw new Error(`Dev session failed: ${response.status}`);
    const user = (await response.json()) as { id: string };
    const session = await seal(
      { userId: user.id, accessToken: 'dev-bypass', expiresAt: Date.now() + 30 * 60_000 },
      30 * 60,
    );
    const next = safeNext(request.nextUrl.searchParams.get('next'), origin);
    const redirect = NextResponse.redirect(new URL(next === '/' ? HOME_ROUTE : next, origin));
    redirect.cookies.set(COOKIE_SESSION, session, cookieOptionsFor(request));
    return redirect;
  } catch (error) {
    console.error('Dev sign-in failed:', error instanceof Error ? error.message : error);
    return NextResponse.redirect(new URL('/?authError=api_unavailable', origin));
  }
}
