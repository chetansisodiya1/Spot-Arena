'use client';

import { useEffect, useState } from 'react';
import { STARTING_CASH, type PortfolioView, type PositionView } from '@papermarket/shared';
import { money, priceDigits, qty, signed } from '@/lib/format';
import CoinIcon from './CoinIcon';

interface Props {
  portfolio: PortfolioView | null;
  confirmReset: boolean;
  setConfirmReset: (value: boolean) => void;
  busy: boolean;
  onReset: () => void;
  onSell?: (holding: PositionView) => void;
  onTrade?: (symbol: string, side: 'buy' | 'sell') => void;
}

/** The coins you own, with live value and profit/loss. */
export default function PortfolioPanel({ portfolio, confirmReset, setConfirmReset, busy, onReset, onSell, onTrade }: Props) {
  const holdings = portfolio?.holdings ?? [];
  return (
    <div className="panel overflow-hidden">
      <div className="panel-title">
        <h2>Holdings</h2>
        <span className="chip num">{holdings.length}</span>
      </div>
      <div className="p-2">
        {holdings.length ? (
          <div className="divide-y divide-border">
            {holdings.map((holding) => (
              <HoldingRow key={holding.id} holding={holding} busy={busy} onSell={onSell} onTrade={onTrade} />
            ))}
          </div>
        ) : (
          <div className="py-12 text-center">
            <p className="text-sm font-medium text-ink">You don&apos;t own any coins yet</p>
            <p className="mt-1 text-xs text-faint">Buy something and it shows up here with live profit and loss.</p>
          </div>
        )}

        <div className="mx-3 mt-2 flex justify-between border-t border-border pt-3.5 text-sm">
          <span className="text-muted">Realized profit/loss</span>
          <span className={`num font-semibold ${(portfolio?.realizedPnl ?? 0) >= 0 ? 'text-up' : 'text-down'}`}>
            {portfolio ? signed(portfolio.realizedPnl) : '—'}
          </span>
        </div>

        {confirmReset ? (
          <div className="m-3 flex gap-2">
            <button onClick={onReset} disabled={busy} className="btn-sell flex-1 py-2 text-xs">Reset to {money(STARTING_CASH, 0)}</button>
            <button onClick={() => setConfirmReset(false)} className="btn-ghost flex-1 py-2 text-xs">Cancel</button>
          </div>
        ) : (
          <button onClick={() => setConfirmReset(true)} className="mx-3 mb-2 mt-3 text-xs font-medium text-faint transition hover:text-down">
            Start over with {money(STARTING_CASH, 0)}
          </button>
        )}
      </div>
    </div>
  );
}

function HoldingRow({ holding, busy, onSell, onTrade }: {
  holding: PositionView; busy: boolean; onSell?: (holding: PositionView) => void; onTrade?: (symbol: string, side: 'buy' | 'sell') => void;
}) {
  const [confirming, setConfirming] = useState(false);
  useEffect(() => {
    if (!confirming) return;
    const id = setTimeout(() => setConfirming(false), 4000);
    return () => clearTimeout(id);
  }, [confirming]);
  const legacy = holding.marketType !== 'SPOT' || holding.direction !== 'LONG';
  const pnlPct = holding.averageEntry > 0 ? ((holding.marketPrice - holding.averageEntry) / holding.averageEntry) * 100 * (holding.direction === 'SHORT' ? -1 : 1) : 0;

  return (
    <div className="flex items-center justify-between gap-2 rounded-xl px-2 py-3.5 transition-colors hover:bg-panel2/60 sm:gap-4 sm:px-3">
      <button onClick={() => onTrade?.(holding.symbol, 'buy')} className="flex min-w-0 items-center gap-3 text-left">
        <CoinIcon symbol={holding.symbol} size={34} />
        <div className="min-w-0">
          <div className="flex items-center gap-1.5">
            <span className="text-sm font-semibold text-ink">{holding.symbol}</span>
            {legacy && <span className="rounded-md bg-panel2 px-1.5 py-0.5 text-[10px] font-medium text-muted">{holding.leverage}× margin</span>}
          </div>
          <div className="num truncate text-xs text-muted">
            {qty(holding.quantity)} · avg {money(holding.averageEntry, priceDigits(holding.averageEntry))}
          </div>
        </div>
      </button>
      <div className="flex shrink-0 items-center gap-2 sm:gap-4">
        <div className="text-right">
          <div className="num text-sm font-semibold text-ink">{money(holding.marketValue)}</div>
          <div className={`num text-xs font-semibold ${holding.unrealizedPnl >= 0 ? 'text-up' : 'text-down'}`}>
            {signed(holding.unrealizedPnl)} ({pnlPct >= 0 ? '+' : ''}{pnlPct.toFixed(2)}%)
          </div>
        </div>
        {onSell && (
          <button
            disabled={busy}
            onClick={() => {
              if (!confirming) { setConfirming(true); return; }
              setConfirming(false);
              onSell(holding);
            }}
            className={`min-w-[64px] rounded-full px-3 py-2 text-xs font-semibold sm:min-w-[84px] sm:py-1.5 transition disabled:opacity-40 ${
              confirming ? 'bg-down text-white' : 'border border-border text-ink hover:border-down hover:text-down'
            }`}
          >
            {confirming ? 'Sell all?' : 'Sell'}
          </button>
        )}
      </div>
    </div>
  );
}
