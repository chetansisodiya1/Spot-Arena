/**
 * Social features (leaderboard, friends and transfers, copy trading, activity feed).
 * Off unless NEXT_PUBLIC_SOCIAL_ENABLED=true at build time; must match the API's SOCIAL_ENABLED.
 */
export const SOCIAL_ENABLED = process.env.NEXT_PUBLIC_SOCIAL_ENABLED === 'true';

/**
 * Where the browser opens the live price stream. The stream is public market data, so in production
 * it should go straight to the API (e.g. https://api.example.com): proxying a never-ending SSE
 * connection through a serverless host keeps a function running for as long as the tab is open.
 * Unset, it goes through the web app's proxy (fine for local dev and self-hosted Node).
 */
export function marketStreamUrl(symbol: string, base = process.env.NEXT_PUBLIC_MARKET_STREAM_URL): string {
  const path = `/api/v1/market/stream/prices?symbol=${encodeURIComponent(symbol)}`;
  const root = base?.trim().replace(/\/+$/, '');
  return root ? `${root}${path}` : `/api/proxy${path}`;
}

/** The public all-markets price stream (no symbol focus), or null when it isn't served straight from the API. */
export function publicStreamUrl(base = process.env.NEXT_PUBLIC_MARKET_STREAM_URL): string | null {
  const root = base?.trim().replace(/\/+$/, '');
  return root ? `${root}/api/v1/market/stream/prices` : null;
}
