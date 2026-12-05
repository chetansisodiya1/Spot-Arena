'use client';

import type { PortfolioView, PositionView } from '@papermarket/shared';
import { money, signed } from '@/lib/format';
import { StatTile } from './PageHeading';
import CoinIcon from './CoinIcon';
import PortfolioPanel from './PortfolioPanel';

const COLORS = ['rgb(var(--ink))', '#f7931a', '#627eea', '#14b8a6', '#8b5cf6', '#ec4899', '#0ea5e9', '#f59e0b'];

interface Props {
  portfolio: PortfolioView | null;
  confirmReset: boolean;
  setConfirmReset: (value: boolean) => void;
  busy: boolean;
  onReset: () => void;
  onSell?: (holding: PositionView) => void;
  onTrade?: (symbol: string, side: 'buy' | 'sell') => void;
}

/** Whole-account view (exchange convention: Portfolio = balances, allocation and P&L). */
export default function PortfolioOverview(props: Props) {
  const { portfolio } = props;
  const invested = portfolio ? portfolio.totalEquity - portfolio.cash : 0;
  const pnl = portfolio?.unrealizedPnl ?? 0;

  // Allocation by market value; cash first.
  const slices = portfolio
    ? [
        { label: 'Cash', value: Math.max(0, portfolio.cash), symbol: null as string | null },
        ...portfolio.holdings
          .map((h) => ({ label: h.symbol, value: Math.max(0, h.marketValue / Math.max(1, h.leverage)), symbol: h.symbol }))
          .sort((a, b) => b.value - a.value),
      ].filter((s) => s.value > 0)
    : [];
  const total = slices.reduce((sum, s) => sum + s.value, 0) || 1;

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 gap-3 xl:grid-cols-4">
        <StatTile value={portfolio ? money(portfolio.totalEquity) : null} label="Total value" note="Cash + coins at market price" />
        <StatTile value={portfolio ? money(portfolio.cash) : null} label="Cash" note="Available to trade" />
        <StatTile value={portfolio ? money(invested) : null} label="In coins" note={portfolio ? `${portfolio.holdings.length} ${portfolio.holdings.length === 1 ? 'coin' : 'coins'}` : undefined} />
        <StatTile
          value={portfolio ? signed(pnl) : null}
          label="Profit / loss"
          tone={portfolio ? (pnl >= 0 ? 'up' : 'down') : undefined}
          note={portfolio ? `Realized ${signed(portfolio.realizedPnl)}` : undefined}
        />
      </div>

      {slices.length > 0 && (
        <div className="panel p-6">
          <div className="mb-4 flex items-baseline justify-between">
            <h2 className="text-[15px] font-semibold text-ink">Allocation</h2>
            <span className="text-xs text-faint">by value</span>
          </div>
          <div className="flex h-3 overflow-hidden rounded-full bg-panel2">
            {slices.map((slice, i) => (
              <span
                key={slice.label}
                title={`${slice.label} ${((slice.value / total) * 100).toFixed(1)}%`}
                style={{ width: `${(slice.value / total) * 100}%`, background: COLORS[i % COLORS.length] }}
                className="h-full transition-[width] duration-500 first:rounded-l-full last:rounded-r-full"
              />
            ))}
          </div>
          <ul className="mt-4 flex flex-wrap gap-x-6 gap-y-2">
            {slices.map((slice, i) => (
              <li key={slice.label} className="flex items-center gap-2 text-sm">
                {slice.symbol ? <CoinIcon symbol={slice.symbol} size={18} /> : <span className="h-2.5 w-2.5 rounded-full" style={{ background: COLORS[i % COLORS.length] }} />}
                <span className="font-medium text-ink">{slice.label}</span>
                <span className="num text-faint">{((slice.value / total) * 100).toFixed(1)}%</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <PortfolioPanel {...props} />
    </div>
  );
}
