import { NextRequest, NextResponse } from 'next/server';
import { SESSION_COOKIE, readSession } from './lib/session';

/** App sections require a *valid* session: the cookie must decrypt with our key and be unexpired.
 *  Anything else (missing, forged, expired) goes straight to sign-in and returns here after authentication. */
export async function middleware(request: NextRequest): Promise<NextResponse> {
  const token = request.cookies.get(SESSION_COOKIE)?.value;
  if (await readSession(token)) return NextResponse.next();

  const login = new URL('/api/auth/login', request.url);
  login.searchParams.set('next', `${request.nextUrl.pathname}${request.nextUrl.search}`);
  const response = NextResponse.redirect(login);
  if (token) response.cookies.delete(SESSION_COOKIE);
  return response;
}

// Must be a literal (Next.js analyzes it statically). Kept in sync with VIEWS by lib/routes.test.ts.
export const config = {
  matcher: ['/trade', '/markets', '/watchlist', '/convert', '/quests', '/portfolio', '/history', '/insights', '/wallet', '/alerts', '/friends', '/leaderboard', '/profile'],
};
