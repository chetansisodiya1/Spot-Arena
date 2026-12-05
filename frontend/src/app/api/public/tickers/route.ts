import { NextResponse } from 'next/server';
import { fetchPublicMarkets } from '@/lib/market-public';

/** Unauthenticated, read-only market snapshot used by the landing page. */
export async function GET(): Promise<NextResponse> {
  const markets = await fetchPublicMarkets();
  return NextResponse.json(markets, {
    headers: { 'Cache-Control': 'public, max-age=5, stale-while-revalidate=30' },
  });
}
