'use client';

import { money } from '@/lib/format';
import type { DashboardView } from '@/hooks/useDashboard';

type Props = Pick<DashboardView,
  'performance' | 'taxLots' | 'dailyStats' | 'exportCsv'
>;

export default function InsightsPanel(vm: Props) {
  // Guard against a missing or malformed analytics payload instead of crashing the page.
  const p = vm.performance && typeof vm.performance.totalReturn === 'number' ? vm.performance : null;
  const fixed = (value: number | undefined, digits: number, suffix = '') =>
    typeof value === 'number' && Number.isFinite(value) ? `${value.toFixed(digits)}${suffix}` : '—';
  const metrics = [
    { label: 'Total return', value: fixed(p?.totalReturn, 2, '%') },
    { label: 'Max drawdown', value: fixed(p?.maxDrawdown, 2, '%') },
    { label: 'Win rate', value: fixed(p?.winRate, 1, '%') },
    { label: 'Profit factor', value: fixed(p?.profitFactor, 2) },
    { label: 'Sharpe', value: fixed(p?.sharpe, 2) },
    { label: 'Avg win / loss', value: p ? `${money(p.avgWin)} / ${money(p.avgLoss)}` : '—' },
  ];

  return (
    <div className="space-y-4">
      <div className="panel p-5">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-sm font-semibold tracking-tight text-ink">Performance</h2>
          <div className="flex gap-1.5">
            {(['fills', 'equity', 'daily'] as const).map((type) => (
              <button key={type} onClick={() => void vm.exportCsv(type)}
                className="rounded-lg border border-border px-2 py-1 text-[11px] font-semibold text-muted hover:text-ink">
                CSV {type}
              </button>
            ))}
          </div>
        </div>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {metrics.map((item) => (
            <div key={item.label} className="rounded-xl bg-panel2/60 p-3">
              <div className="text-xs text-muted">{item.label}</div>
              <div className="num mt-1 text-lg font-semibold">{item.value}</div>
            </div>
          ))}
        </div>
      </div>

      <div className="grid gap-4">
        <div className="panel p-5">
          <h2 className="mb-3 text-sm font-semibold tracking-tight text-ink">Daily P&L calendar</h2>
          <div className="flex flex-wrap gap-1.5">
            {vm.dailyStats.length ? vm.dailyStats.slice(0, 30).map((day) => (
              <div key={day.date}
                title={`${day.date}: ${money(day.pnl)} · ${day.trades} trades`}
                className={`h-7 w-7 rounded-md border ${day.pnl > 0 ? 'border-up/40 bg-up/20' : day.pnl < 0 ? 'border-down/40 bg-down/20' : 'border-border bg-panel2/60'}`}
              />
            )) : <p className="text-xs text-muted">No daily results yet.</p>}
          </div>
        </div>

      </div>

      <div className="panel p-5">
        <h2 className="mb-3 text-sm font-semibold tracking-tight text-ink">FIFO tax lots</h2>
        {vm.taxLots.length ? (
          <div className="max-h-56 space-y-1 overflow-auto">
            {vm.taxLots.map((lot, index) => (
              <div key={index} className="grid grid-cols-5 gap-2 px-2 py-1.5 text-xs">
                <span className="font-semibold">{lot.symbol}</span>
                <span className="num text-muted">{lot.quantity}</span>
                <span className="num text-muted">{money(lot.costBasis)}</span>
                <span className="num text-muted">{money(lot.proceeds)}</span>
                <span className={`num text-right ${lot.gain >= 0 ? 'text-up' : 'text-down'}`}>{money(lot.gain)}</span>
              </div>
            ))}
          </div>
        ) : <p className="text-xs text-muted">No closed lots yet.</p>}
      </div>
    </div>
  );
}
