import { memo } from 'react';
import Link from 'next/link';
import { SYMBOLS, useMarketRows, usePriceStore } from '@/store/prices';
import { useWatchlist } from '@/store/watchlist';
import { ArrowRight } from './Icons';
import CoinIcon from './CoinIcon';
import { money, priceDigits } from '@/lib/format';

type Props = { selected: string; setSelected: (symbol: string) => void };

/** Markets as tear-off tickets. The selected market is the inverted (ink) ticket. */
function TickerStrip({ selected, setSelected }: Props) {
  // Your watchlist if you have one, otherwise the featured set; the full list lives on /markets.
  const favorites = useWatchlist((s) => s.symbols);
  const symbols = favorites.length ? favorites : SYMBOLS;
  const marketRows = useMarketRows(symbols);
  const total = usePriceStore((s) => s.order.length);
  return (
    <section id="markets" aria-label="Markets">
      <div className="mb-3 flex items-end justify-between">
        <h2 className="display text-[22px] text-ink sm:text-[26px]">{favorites.length ? 'Your watchlist' : 'Popular'}</h2>
        <Link prefetch={false} href="/markets" className="inline-flex items-center gap-1.5 text-sm font-semibold text-ink transition hover:opacity-70">
          All {total > 0 ? total : ''} markets <ArrowRight size={15} />
        </Link>
      </div>
      <div className="no-scrollbar -mx-4 flex gap-2.5 overflow-x-auto px-4 pb-1 sm:-mx-6 sm:px-6 lg:-mx-10 lg:px-10">
        {marketRows.map(({ symbol, ticker, previous }) => {
          const up = (ticker?.change24h ?? 0) >= 0;
          const flash = previous && ticker ? (ticker.price >= previous ? 'up' : 'down') : null;
          const active = selected === symbol;
          return (
            <button
              key={symbol}
              onClick={() => setSelected(symbol)}
              aria-pressed={active}
              className={`ticket relative flex h-[72px] w-[178px] shrink-0 items-stretch text-left transition-all duration-200 [--stub:58px] sm:h-[84px] sm:w-[236px] sm:[--stub:74px] ${
                active ? 'bg-ink text-panel' : 'bg-panel text-ink hover:-translate-y-0.5'
              } rounded-2xl`}
            >
              <div className="flex min-w-0 flex-1 flex-col justify-between py-3 pl-3.5 pr-2 sm:py-3.5 sm:pl-4 sm:pr-3">
                <div className="flex items-center gap-2">
                  <CoinIcon symbol={symbol} size={20} />
                  <span className="text-[13px] font-semibold">{symbol}</span>
                  <span className={`hidden truncate text-xs sm:inline ${active ? 'opacity-50' : 'text-faint'}`}>{ticker?.name ?? ''}</span>
                </div>
                <span
                  key={`${symbol}-${ticker?.ts ?? 0}`}
                  className={`num -mx-1 self-start rounded-md px-1 text-[15px] font-bold sm:text-[17px] tracking-[-0.02em] ${
                    flash === 'up' ? 'animate-flash-up' : flash === 'down' ? 'animate-flash-down' : ''
                  }`}
                >
                  {ticker ? money(ticker.price, priceDigits(ticker.price)) : <span className="skeleton inline-block h-4 w-20" />}
                </span>
              </div>
              <span className={`ticket-tear ${active ? 'border-panel/25' : 'border-borderlight'}`} />
              <div className="flex w-[58px] flex-col items-center justify-center sm:w-[74px]">
                <span className={`num text-[13px] font-bold sm:text-[15px] ${up ? 'text-up' : 'text-down'}`}>
                  {ticker ? `${up ? '+' : ''}${ticker.change24h.toFixed(1)}%` : '—'}
                </span>
                <span className={`mt-0.5 text-[10.5px] font-semibold uppercase tracking-[0.08em] ${active ? 'opacity-45' : 'text-faint'}`}>24h</span>
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
}

export default memo(TickerStrip);
