'use client';

import { memo, useState } from 'react';
import { usePriceStore } from '@/store/prices';

interface CoinIconProps {
  symbol: string;
  size?: number;
}

/** Bundled icons for featured coins (work offline); everything else uses the exchange logo. */
const LOCAL = new Set(['BTC', 'ETH', 'SOL', 'BNB', 'XRP', 'DOGE', 'ADA', 'AVAX', 'USDC']);

const PALETTE = ['#f7931a', '#627eea', '#14b8a6', '#e84142', '#8b5cf6', '#0ea5e9', '#f59e0b', '#ec4899', '#22c55e', '#64748b'];

function colorFor(symbol: string): string {
  let hash = 0;
  for (let i = 0; i < symbol.length; i++) hash = (hash * 31 + symbol.charCodeAt(i)) >>> 0;
  return PALETTE[hash % PALETTE.length];
}

/** Coin logo with graceful fallbacks: bundled → exchange CDN → lettered disc. */
function CoinIconInner({ symbol, size = 28 }: CoinIconProps) {
  const remote = usePriceStore((s) => s.tickers[symbol]?.iconUrl);
  const sources = [LOCAL.has(symbol) ? `/icons/${symbol.toLowerCase()}.png` : null, remote].filter(Boolean) as string[];
  const [attempt, setAttempt] = useState(0);
  const src = sources[attempt];

  if (!src) {
    return (
      <span
        aria-label={symbol}
        className="inline-flex shrink-0 items-center justify-center rounded-full font-bold text-white"
        style={{ width: size, height: size, background: colorFor(symbol), fontSize: Math.max(8, size * 0.38) }}
      >
        {symbol.slice(0, 3)}
      </span>
    );
  }
  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={src}
      alt={symbol}
      width={size}
      height={size}
      loading="lazy"
      // The exchange CDN rejects requests carrying a foreign Referer (hotlink protection).
      referrerPolicy="no-referrer"
      decoding="async"
      className="shrink-0 rounded-full bg-panel2"
      onError={() => setAttempt((n) => n + 1)}
    />
  );
}

// Keyed by symbol so the fallback attempt resets when the coin changes.
function CoinIcon(props: CoinIconProps) {
  return <CoinIconInner key={props.symbol} {...props} />;
}

export default memo(CoinIcon);
