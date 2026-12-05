import { memo } from 'react';
import { usePriceStore } from '@/store/prices';
import { compact, priceDigits, qty } from '@/lib/format';

interface Props {
  symbol: string;
}

const NO_TRADES: never[] = [];

const LEVELS = 10;
const price = (value: number) => value.toFixed(priceDigits(value));
/** Order sizes for meme coins run into the billions; keep the column narrow. */
const size = (value: number) => (value >= 100_000 ? compact(value) : qty(value));

/** Order book ladder + trade tape. Rendered inside the chart card, so no panel chrome of its own. */
/** Mounted only while the Order book tab is open, so depth/trade traffic costs nothing otherwise. */
function MarketMicrostructure({ symbol }: Props) {
  const depth = usePriceStore((s) => s.depth[symbol]);
  const trades = usePriceStore((s) => s.trades[symbol] ?? NO_TRADES);
  const bids = depth?.bids.slice(0, LEVELS) ?? [];
  const asks = depth?.asks.slice(0, LEVELS) ?? [];
  const maxDepth = Math.max(1, ...bids.map((l) => l.quantity), ...asks.map((l) => l.quantity));
  const spread = bids[0] && asks[0] ? asks[0].price - bids[0].price : null;

  return (
    <div className="grid min-h-[415px] font-mono text-[12.5px] animate-fade-in [contain:layout_paint] md:grid-cols-[minmax(0,3fr)_minmax(0,2fr)] md:divide-x md:divide-border">
      <div className="p-5">
        <div className="mb-3 flex items-baseline justify-between">
          <span className="eyebrow">Depth · {symbol}</span>
          {spread !== null && <span className="num text-[11px] text-faint">Spread {price(spread)}</span>}
        </div>
        <div className="mb-1.5 grid grid-cols-2 gap-4 font-sans text-[11px] text-faint">
          <div className="flex justify-end sm:justify-between"><span className="hidden sm:inline">Size</span><span>Bid</span></div>
          <div className="flex justify-between"><span>Ask</span><span className="hidden sm:inline">Size</span></div>
        </div>
        <div className="space-y-px">
          {Array.from({ length: LEVELS }).map((_, index) => {
            const bid = bids[index];
            const ask = asks[index];
            return (
              <div key={index} className="grid grid-cols-2 gap-4">
                <div className="relative flex justify-end overflow-hidden rounded px-1.5 py-1 sm:justify-between">
                  <span className="absolute inset-0 origin-right bg-up/10 transition-transform duration-300 will-change-transform" style={{ transform: `scaleX(${bid ? bid.quantity / maxDepth : 0})` }} />
                  <span className="num relative hidden text-muted sm:inline">{bid ? size(bid.quantity) : ''}</span>
                  <span className="num relative font-medium text-up">{bid ? price(bid.price) : '—'}</span>
                </div>
                <div className="relative flex justify-between overflow-hidden rounded px-1.5 py-1">
                  <span className="absolute inset-0 origin-left bg-down/10 transition-transform duration-300 will-change-transform" style={{ transform: `scaleX(${ask ? ask.quantity / maxDepth : 0})` }} />
                  <span className="num relative font-medium text-down">{ask ? price(ask.price) : '—'}</span>
                  <span className="num relative hidden text-muted sm:inline">{ask ? size(ask.quantity) : ''}</span>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      <div className="border-t border-border p-5 md:border-t-0">
        <div className="eyebrow mb-3">Recent trades</div>
        <div className="mb-1.5 grid grid-cols-3 font-sans text-[11px] text-faint">
          <span>Price</span><span className="text-right">Size</span><span className="text-right">Time</span>
        </div>
        <div className="space-y-px">
          {trades.slice(0, LEVELS).map((trade) => (
            <div key={trade.id} className="grid animate-fade-in grid-cols-3 py-1">
              <span className={`num font-medium ${trade.maker ? 'text-up' : 'text-down'}`}>{price(trade.price)}</span>
              <span className="num text-right text-muted">{size(trade.quantity)}</span>
              <span className="num text-right text-faint">{new Date(trade.ts).toLocaleTimeString([], { hour12: false })}</span>
            </div>
          ))}
          {!trades.length && <p className="py-10 text-center text-xs text-faint">Waiting for trades…</p>}
        </div>
      </div>
    </div>
  );
}

export default memo(MarketMicrostructure);
