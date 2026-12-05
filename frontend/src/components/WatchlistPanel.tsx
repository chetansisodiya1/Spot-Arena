'use client';

import { memo, useEffect, useRef } from 'react';
import Link from 'next/link';
import { compact, money, priceDigits } from '@/lib/format';
import { useMarketSymbols, usePriceStore, useTicker } from '@/store/prices';
import { useWatchlist } from '@/store/watchlist';
import CoinIcon from './CoinIcon';
import Sparkline from './Sparkline';
import { ArrowRight, StarIcon } from './Icons';

interface Props {
  onTrade: (symbol: string, side: 'buy' | 'sell') => void;
}

const FLASH_UP = [{ backgroundColor: 'rgb(var(--up) / 0.18)' }, { backgroundColor: 'transparent' }];
const FLASH_DOWN = [{ backgroundColor: 'rgb(var(--down) / 0.18)' }, { backgroundColor: 'transparent' }];

/** Coins you follow, with live prices and one-tap Buy / Sell. */
export default function WatchlistPanel({ onTrade }: Props) {
  const symbols = useWatchlist((s) => s.symbols);
  const loaded = useWatchlist((s) => s.loaded);
  const toggle = useWatchlist((s) => s.toggle);
  const markets = useMarketSymbols();
  const suggestions = markets.filter((s) => !symbols.includes(s)).slice(0, 6);

  if (loaded && !symbols.length) {
    return (
      <div className="panel p-8 text-center sm:p-12">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-gold/15 text-gold"><StarIcon size={22} filled /></div>
        <h2 className="mt-5 text-lg font-semibold text-ink">Your watchlist is empty</h2>
        <p className="mx-auto mt-1 max-w-sm text-sm text-muted">Add coins you want to keep an eye on. Their live prices show up here with quick Buy and Sell buttons.</p>
        <div className="mt-6 flex flex-wrap justify-center gap-2">
          {suggestions.map((symbol) => (
            <button key={symbol} onClick={() => void toggle(symbol)} className="inline-flex items-center gap-2 rounded-full border border-border bg-panel py-1.5 pl-1.5 pr-3 text-sm font-semibold text-ink transition hover:border-ink">
              <CoinIcon symbol={symbol} size={22} /> + {symbol}
            </button>
          ))}
        </div>
        <Link prefetch={false} href="/markets" className="mt-6 inline-flex items-center gap-1.5 text-sm font-semibold text-ink hover:opacity-70">
          Browse all markets <ArrowRight size={15} />
        </Link>
      </div>
    );
  }

  return (
    <div className="panel overflow-hidden">
      <div className="panel-title">
        <h2>Watching {symbols.length || ''}</h2>
        <Link prefetch={false} href="/markets" className="inline-flex items-center gap-1.5 text-sm font-semibold text-ink hover:opacity-70">
          Add coins <ArrowRight size={15} />
        </Link>
      </div>
      <div className="divide-y divide-border">
        {symbols.map((symbol) => (
          <WatchRow key={symbol} symbol={symbol} onTrade={onTrade} onRemove={() => void toggle(symbol)} />
        ))}
        {!loaded && <div className="px-6 py-10 text-center text-sm text-faint">Loading your watchlist…</div>}
      </div>
    </div>
  );
}

const WatchRow = memo(function WatchRow({ symbol, onTrade, onRemove }: {
  symbol: string; onTrade: Props['onTrade']; onRemove: () => void;
}) {
  const ticker = useTicker(symbol);
  const points = usePriceStore((s) => s.history[symbol]);
  const priceRef = useRef<HTMLSpanElement>(null);
  const previous = useRef<number | undefined>(undefined);
  useEffect(() => {
    const price = ticker?.price;
    if (price !== undefined && previous.current !== undefined && price !== previous.current) {
      priceRef.current?.animate(price > previous.current ? FLASH_UP : FLASH_DOWN, { duration: 800, easing: 'ease-out' });
    }
    previous.current = price;
  }, [ticker?.price]);
  const up = (ticker?.change24h ?? 0) >= 0;

  return (
    <div className="grid grid-cols-[minmax(0,1fr)_auto] items-center gap-4 px-4 py-3.5 sm:grid-cols-[minmax(0,1.4fr)_96px_minmax(0,1fr)_auto] sm:px-6">
      <div className="flex min-w-0 items-center gap-3">
        <button onClick={onRemove} aria-label={`Remove ${symbol} from watchlist`} title="Remove from watchlist" className="text-gold transition hover:scale-110">
          <StarIcon size={16} filled />
        </button>
        <CoinIcon symbol={symbol} size={32} />
        <div className="min-w-0">
          <div className="text-sm font-semibold text-ink">{symbol}</div>
          <div className="truncate text-xs text-faint">{ticker?.name ?? symbol} · {ticker ? `$${compact(ticker.volume24h)} vol` : '—'}</div>
        </div>
      </div>
      <div className="hidden sm:block">
        {points && points.length > 2 && <Sparkline points={points} positive={up} width={96} height={28} fill={false} />}
      </div>
      <div className="hidden text-right sm:block">
        <span ref={priceRef} className="num block rounded-md px-1 text-sm font-semibold text-ink">{ticker ? money(ticker.price, priceDigits(ticker.price)) : '—'}</span>
        <span className={`num text-xs font-semibold ${up ? 'text-up' : 'text-down'}`}>{ticker ? `${up ? '+' : ''}${ticker.change24h.toFixed(2)}%` : ''}</span>
      </div>
      <div className="flex items-center gap-1.5">
        <button onClick={() => onTrade(symbol, 'buy')} className="rounded-full bg-up px-4 py-1.5 text-xs font-bold text-white transition hover:brightness-110">Buy</button>
        <button onClick={() => onTrade(symbol, 'sell')} className="rounded-full bg-down px-4 py-1.5 text-xs font-bold text-white transition hover:brightness-110">Sell</button>
      </div>
    </div>
  );
});
