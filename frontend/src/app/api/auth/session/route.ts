import { NextRequest, NextResponse } from 'next/server';
import { COOKIE_SESSION, unseal } from '@/lib/auth';

interface Session {
  userId: string;
  accessToken: string;
  expiresAt: number;
}

/** Session status for the client: lets the app renew quietly before the access token expires. */
export async function GET(request: NextRequest): Promise<NextResponse> {
  const session = await unseal<Session>(request.cookies.get(COOKIE_SESSION)?.value);
  if (!session || session.expiresAt < Date.now()) {
    return NextResponse.json({ authenticated: false }, { status: 401 });
  }
  return NextResponse.json(
    { authenticated: true, userId: session.userId, expiresAt: session.expiresAt },
    { headers: { 'Cache-Control': 'no-store' } },
  );
}
