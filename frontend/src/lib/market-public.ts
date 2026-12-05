import type { Ticker } from '@papermarket/shared';

const API_BASE = process.env.API_BASE_URL ?? 'http://localhost:8080';

/** What signed-out pages get: the most-traded markets (no data-source field) and the total count. */
export interface PublicMarkets {
  count: number;
  tickers: Ticker[];
}

const SHOWN = 32;

/** Public market snapshot for signed-out pages. Never throws: an unreachable API yields an empty list. */
export async function fetchPublicMarkets(timeoutMs = 1500): Promise<PublicMarkets> {
  try {
    const response = await fetch(`${API_BASE}/api/v1/market/tickers`, {
      signal: AbortSignal.timeout(timeoutMs),
      next: { revalidate: 5 },
    });
    if (!response.ok) return { count: 0, tickers: [] };
    const rows = (await response.json()) as Ticker[];
    if (!Array.isArray(rows)) return { count: 0, tickers: [] };
    const top = [...rows]
      .sort((a, b) => b.volume24h - a.volume24h)
      .slice(0, SHOWN)
      .map(({ source: _source, ...rest }) => rest as Ticker);
    return { count: rows.length, tickers: top };
  } catch {
    return { count: 0, tickers: [] };
  }
}
