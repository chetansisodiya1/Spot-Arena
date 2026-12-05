import { NextRequest, NextResponse } from 'next/server';
import { COOKIE_SESSION, unseal } from '@/lib/auth';

const API_BASE = process.env.API_BASE_URL ?? 'http://localhost:8080';

interface Session {
  accessToken: string;
  expiresAt: number;
}

async function handle(request: NextRequest, path: string[]): Promise<NextResponse> {
  if (request.method !== 'GET' && request.method !== 'HEAD') {
    if (request.headers.get('x-requested-with') !== 'XMLHttpRequest') {
      return NextResponse.json({ code: 'CSRF_REJECTED', message: 'Missing CSRF header' }, { status: 403 });
    }
  }

  const session = await unseal<Session>(request.cookies.get(COOKIE_SESSION)?.value);
  if (!session || session.expiresAt < Date.now()) {
    return NextResponse.json({ code: 'UNAUTHENTICATED', message: 'Sign in required' }, { status: 401 });
  }

  const target = `${API_BASE}/${path.join('/')}${request.nextUrl.search}`;
  const headers: Record<string, string> = {
    Authorization: `Bearer ${session.accessToken}`,
  };
  if (request.headers.get('content-type')) headers['Content-Type'] = request.headers.get('content-type')!;
  if (request.headers.get('accept')) headers['Accept'] = request.headers.get('accept')!;

  const upstream = await fetch(target, {
    method: request.method,
    headers,
    body: request.method === 'GET' || request.method === 'HEAD' ? undefined : await request.text(),
    cache: 'no-store',
  });

  const responseHeaders = new Headers();
  const contentType = upstream.headers.get('content-type');
  if (contentType) responseHeaders.set('content-type', contentType);
  const requestId = upstream.headers.get('x-request-id');
  if (requestId) responseHeaders.set('x-request-id', requestId);

  return new NextResponse(upstream.body, {
    status: upstream.status,
    headers: responseHeaders,
  });
}

export const GET = (request: NextRequest, context: { params: Promise<{ path: string[] }> }) =>
  context.params.then((params) => handle(request, params.path));
export const POST = (request: NextRequest, context: { params: Promise<{ path: string[] }> }) =>
  context.params.then((params) => handle(request, params.path));
// Every state-changing method goes through the same session + CSRF-header checks as POST.
export const PUT = (request: NextRequest, context: { params: Promise<{ path: string[] }> }) =>
  context.params.then((params) => handle(request, params.path));
export const PATCH = (request: NextRequest, context: { params: Promise<{ path: string[] }> }) =>
  context.params.then((params) => handle(request, params.path));
export const DELETE = (request: NextRequest, context: { params: Promise<{ path: string[] }> }) =>
  context.params.then((params) => handle(request, params.path));
