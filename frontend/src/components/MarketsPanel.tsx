'use client';

import { memo, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import type { Ticker } from '@papermarket/shared';
import { compact, money, priceDigits } from '@/lib/format';
import { useMarketSymbols, usePriceStore } from '@/store/prices';
import { useWatchlist } from '@/store/watchlist';
import CoinIcon from './CoinIcon';
import { SearchIcon, StarIcon } from './Icons';

type SortKey = 'volume' | 'change' | 'price' | 'name';
type Filter = 'all' | 'watchlist' | 'gainers' | 'losers';

const FILTERS: { id: Filter; label: string }[] = [
  { id: 'all', label: 'All' },
  { id: 'watchlist', label: 'Watchlist' },
  { id: 'gainers', label: 'Top gainers' },
  { id: 'losers', label: 'Top losers' },
];

/** Re-sort at most this often while prices move, so rows don't jump under the cursor. */
const RESORT_MS = 15_000;

interface Props {
  onOpen: (symbol: string, side?: 'buy' | 'sell') => void;
}

export default function MarketsPanel({ onOpen }: Props) {
  const symbols = useMarketSymbols();
  const favorites = useWatchlist((s) => s.symbols);
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<Filter>('all');
  const [sort, setSort] = useState<{ key: SortKey; dir: 1 | -1 }>({ key: 'volume', dir: -1 });
  const [epoch, setEpoch] = useState(0);

  useEffect(() => {
    const id = setInterval(() => setEpoch((n) => n + 1), RESORT_MS);
    return () => clearInterval(id);
  }, []);

  // Order is computed from a store snapshot only when inputs change (or every RESORT_MS),
  // never on every tick; each row then subscribes to its own ticker.
  const rows = useMemo(() => {
    const { tickers } = usePriceStore.getState();
    const q = query.trim().toUpperCase();
    let list = symbols.filter((symbol) => {
      if (filter === 'watchlist' && !favorites.includes(symbol)) return false;
      if (!q) return true;
      const name = tickers[symbol]?.name?.toUpperCase() ?? '';
      return symbol.includes(q) || name.includes(q);
    });
    const value = (symbol: string): number | string => {
      const t = tickers[symbol];
      if (sort.key === 'name') return symbol;
      if (sort.key === 'price') return t?.price ?? 0;
      if (sort.key === 'change') return t?.change24h ?? 0;
      return t?.volume24h ?? 0;
    };
    if (filter === 'gainers' || filter === 'losers') {
      list = [...list].sort((a, b) => (tickers[b]?.change24h ?? 0) - (tickers[a]?.change24h ?? 0));
      if (filter === 'losers') list.reverse();
      return list.slice(0, 50);
    }
    return [...list].sort((a, b) => {
      const av = value(a);
      const bv = value(b);
      return (typeof av === 'string' ? av.localeCompare(bv as string) : av - (bv as number)) * sort.dir;
    });
    // `epoch` intentionally triggers a periodic re-sort.
  }, [symbols, favorites, query, filter, sort, epoch]);

  function sortBy(key: SortKey): void {
    setSort((current) => (current.key === key ? { key, dir: (current.dir * -1) as 1 | -1 } : { key, dir: key === 'name' ? 1 : -1 }));
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
        <div className="no-scrollbar flex gap-1 overflow-x-auto">
          {FILTERS.map((item) => (
            <button key={item.id} data-active={filter === item.id} onClick={() => setFilter(item.id)} className="tab py-1.5">
              {item.label}
              {item.id === 'watchlist' && favorites.length > 0 && <span className="ml-1.5 opacity-60">{favorites.length}</span>}
            </button>
          ))}
        </div>
        <label className="relative block w-full md:w-80">
          <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-faint"><SearchIcon size={15} /></span>
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={`Search ${symbols.length || ''} markets…`}
            className="input rounded-full pl-10"
            aria-label="Search markets"
          />
        </label>
      </div>

      <div className="panel overflow-hidden">
        <div className="grid grid-cols-[28px_minmax(0,1.6fr)_minmax(0,1fr)_minmax(0,0.8fr)] items-center gap-3 border-b border-border px-4 py-3 sm:grid-cols-[28px_32px_minmax(0,1.6fr)_minmax(0,1fr)_minmax(0,0.8fr)_minmax(0,1fr)_120px] sm:px-6">
          <span />
          <span className="th hidden px-0 py-0 sm:block">#</span>
          <SortHeader label="Market" active={sort.key === 'name'} dir={sort.dir} onClick={() => sortBy('name')} />
          <SortHeader label="Price" active={sort.key === 'price'} dir={sort.dir} onClick={() => sortBy('price')} align="right" />
          <SortHeader label="24h" active={sort.key === 'change'} dir={sort.dir} onClick={() => sortBy('change')} align="right" />
          <span className="hidden sm:block"><SortHeader label="Volume" active={sort.key === 'volume'} dir={sort.dir} onClick={() => sortBy('volume')} align="right" /></span>
          <span className="hidden sm:block" />
        </div>

        {rows.length ? (
          <div role="list">
            {rows.map((symbol, index) => (
              <MarketRow key={symbol} symbol={symbol} rank={index + 1} favorite={favorites.includes(symbol)} onOpen={onOpen} />
            ))}
          </div>
        ) : (
          <div className="py-16 text-center">
            <p className="text-sm font-medium text-ink">
              {symbols.length === 0 ? 'Loading markets…' : filter === 'watchlist' && !favorites.length ? 'Your watchlist is empty' : 'No markets match'}
            </p>
            <p className="mt-1 text-xs text-faint">
              {filter === 'watchlist' && !favorites.length ? 'Tap the star on any market to watch it.' : 'Try another name or symbol.'}
            </p>
          </div>
        )}
      </div>
    </div>
  );
}

function SortHeader({ label, active, dir, onClick, align = 'left' }: {
  label: string; active: boolean; dir: 1 | -1; onClick: () => void; align?: 'left' | 'right';
}) {
  return (
    <button
      onClick={onClick}
      className={`flex items-center gap-1 text-[10.5px] font-semibold uppercase tracking-[0.08em] transition hover:text-ink ${
        active ? 'text-ink' : 'text-faint'
      } ${align === 'right' ? 'justify-end text-right' : ''}`}
    >
      {label}
      <span className={`text-[9px] ${active ? 'opacity-100' : 'opacity-0'}`}>{dir === 1 ? '▲' : '▼'}</span>
    </button>
  );
}

/**
 * Subscribes to one market's ticker, but only while `active` (row on screen). Off-screen rows keep
 * their last value and do no work; they catch up immediately when scrolled into view.
 */
function useVisibleTicker(symbol: string, active: boolean): Ticker | undefined {
  const last = useRef<Ticker | undefined>(undefined);
  return usePriceStore(
    useCallback((s: { tickers: Record<string, Ticker> }) => {
      if (active || last.current === undefined) last.current = s.tickers[symbol];
      return last.current;
    }, [symbol, active]),
  );
}

function useInView<T extends Element>(): [React.RefObject<T | null>, boolean] {
  const ref = useRef<T | null>(null);
  const [inView, setInView] = useState(false);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const observer = new IntersectionObserver(([entry]) => setInView(entry.isIntersecting), { rootMargin: '200px 0px' });
    observer.observe(el);
    return () => observer.disconnect();
  }, []);
  return [ref, inView];
}

const FLASH_UP = [{ backgroundColor: 'rgb(var(--up) / 0.18)' }, { backgroundColor: 'transparent' }];
const FLASH_DOWN = [{ backgroundColor: 'rgb(var(--down) / 0.18)' }, { backgroundColor: 'transparent' }];

/** One market row. Re-renders only when its own price changes while visible. */
const MarketRow = memo(function MarketRow({ symbol, rank, favorite, onOpen }: {
  symbol: string; rank: number; favorite: boolean; onOpen: Props['onOpen'];
}) {
  const [rowRef, inView] = useInView<HTMLDivElement>();
  const ticker = useVisibleTicker(symbol, inView);
  const toggle = useWatchlist((s) => s.toggle);
  const priceRef = useRef<HTMLSpanElement>(null);
  const previous = useRef<number | undefined>(undefined);

  // Flash via the Web Animations API: no remount, no extra React render.
  useEffect(() => {
    const price = ticker?.price;
    if (price !== undefined && previous.current !== undefined && price !== previous.current && inView) {
      priceRef.current?.animate(price > previous.current ? FLASH_UP : FLASH_DOWN, { duration: 800, easing: 'ease-out' });
    }
    previous.current = price;
  }, [ticker?.price, inView]);
  const up = (ticker?.change24h ?? 0) >= 0;

  return (
    <div
      ref={rowRef}
      role="listitem"
      onClick={() => onOpen(symbol)}
      className="grid cursor-pointer grid-cols-[28px_minmax(0,1.6fr)_minmax(0,1fr)_minmax(0,0.8fr)] items-center gap-3 border-b border-border/70 px-4 py-3 transition-colors last:border-b-0 hover:bg-panel2/70 sm:grid-cols-[28px_32px_minmax(0,1.6fr)_minmax(0,1fr)_minmax(0,0.8fr)_minmax(0,1fr)_120px] sm:px-6 [contain-intrinsic-size:auto_60px] [content-visibility:auto]"
    >
      <button
        onClick={(event) => { event.stopPropagation(); void toggle(symbol); }}
        aria-label={favorite ? `Remove ${symbol} from watchlist` : `Add ${symbol} to watchlist`}
        aria-pressed={favorite}
        className={`flex h-7 w-7 items-center justify-center rounded-lg transition hover:bg-panel2 ${favorite ? 'text-gold' : 'text-faint/60 hover:text-ink'}`}
      >
        <StarIcon size={15} filled={favorite} />
      </button>
      <span className="num hidden text-xs text-faint sm:block">{rank}</span>
      <div className="flex min-w-0 items-center gap-3">
        <CoinIcon symbol={symbol} size={30} />
        <div className="min-w-0">
          <div className="text-sm font-semibold text-ink">{symbol}</div>
          <div className="truncate text-xs text-faint">{ticker?.name ?? symbol}</div>
        </div>
      </div>
      <span ref={priceRef} className="num justify-self-end rounded-md px-1 text-right text-sm font-medium text-ink">
        {ticker ? money(ticker.price, priceDigits(ticker.price)) : '—'}
      </span>
      <span className={`num justify-self-end rounded-full px-2 py-0.5 text-right text-xs font-semibold ${up ? 'bg-up/10 text-up' : 'bg-down/10 text-down'}`}>
        {ticker ? `${up ? '+' : ''}${ticker.change24h.toFixed(2)}%` : '—'}
      </span>
      <span className="num hidden text-right text-sm text-inksoft sm:block">{ticker ? `$${compact(ticker.volume24h)}` : '—'}</span>
      <span className="hidden justify-end gap-1 sm:flex">
        <button onClick={(event) => { event.stopPropagation(); onOpen(symbol, 'buy'); }} className="rounded-full bg-up/10 px-3 py-1 text-xs font-bold text-up transition hover:bg-up hover:text-white">Buy</button>
        <button onClick={(event) => { event.stopPropagation(); onOpen(symbol, 'sell'); }} className="rounded-full bg-down/10 px-3 py-1 text-xs font-bold text-down transition hover:bg-down hover:text-white">Sell</button>
      </span>
    </div>
  );
});
