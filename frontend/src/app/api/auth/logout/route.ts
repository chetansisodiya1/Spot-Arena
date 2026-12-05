import { NextRequest, NextResponse } from 'next/server';
import { COOKIE_SESSION, requestOrigin } from '@/lib/auth';

export async function GET(request: NextRequest): Promise<NextResponse> {
  const response = NextResponse.redirect(new URL('/logout/callback', requestOrigin(request)));
  response.cookies.delete(COOKIE_SESSION);
  return response;
}
