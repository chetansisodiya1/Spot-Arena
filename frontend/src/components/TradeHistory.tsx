import type { FillView } from '@papermarket/shared';
import { money, priceDigits, qty, signed } from '@/lib/format';
import CoinIcon from './CoinIcon';

export default function TradeHistory({ history }: { history: FillView[] }) {
  return (
    <section className="panel overflow-hidden">
      <div className="panel-title">
        <h2>Trade history</h2>
        <span className="chip num">{history.length} fills</span>
      </div>
      {history.length ? (
        <>
        {/* Phones: one row per fill instead of a seven-column table. */}
        <ul className="divide-y divide-border/70 sm:hidden">
          {history.map((fill) => (
            <li key={fill.id} className="flex items-center gap-3 px-4 py-3">
              <CoinIcon symbol={fill.symbol} size={30} />
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5 text-sm font-semibold text-ink">
                  <span className={fill.side === 'buy' ? 'text-up' : 'text-down'}>{fill.side === 'buy' ? 'Buy' : 'Sell'}</span>
                  {fill.symbol}
                </div>
                <div className="truncate text-xs text-muted">
                  {new Date(fill.createdAt).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' })}
                </div>
              </div>
              <div className="text-right">
                <div className="num text-sm font-semibold text-ink">{money(fill.quantity * fill.price)}</div>
                <div className="num text-xs text-muted">
                  {qty(fill.quantity)} @ {money(fill.price, priceDigits(fill.price))}
                </div>
                {fill.realizedPnl !== 0 && (
                  <div className={`num text-xs font-semibold ${fill.realizedPnl >= 0 ? 'text-up' : 'text-down'}`}>{signed(fill.realizedPnl)}</div>
                )}
              </div>
            </li>
          ))}
        </ul>
        <div className="hidden max-h-[320px] overflow-auto sm:block">
          <table className="w-full border-collapse">
            <thead className="sticky top-0 z-10 bg-panel/95 backdrop-blur">
              <tr>
                <th className="th">Time</th>
                <th className="th">Asset</th>
                <th className="th">Side</th>
                <th className="th text-right">Qty</th>
                <th className="th text-right">Fill price</th>
                <th className="th text-right">Fee</th>
                <th className="th text-right">Realized</th>
              </tr>
            </thead>
            <tbody>
              {history.map((fill) => (
                <tr key={fill.id} className="border-b border-border/70">
                  <td className="td text-xs text-muted">{new Date(fill.createdAt).toLocaleString()}</td>
                  <td className="td">
                    <div className="flex items-center gap-2">
                      <CoinIcon symbol={fill.symbol} size={20} />
                      <span className="font-semibold">{fill.symbol}</span>
                    </div>
                  </td>
                  <td className="td">
                    <span className={`rounded-md px-2 py-1 text-[11px] font-semibold uppercase ${fill.side === 'buy' ? 'bg-up/15 text-up' : 'bg-down/15 text-down'}`}>
                      {fill.side}
                    </span>
                  </td>
                  <td className="td num text-right">{qty(fill.quantity)}</td>
                  <td className="td num text-right">{money(fill.price, priceDigits(fill.price))}</td>
                  <td className="td num text-right text-muted">{money(fill.fee)}</td>
                  <td className={`td num text-right font-semibold ${fill.realizedPnl >= 0 ? 'text-up' : 'text-down'}`}>
                    {signed(fill.realizedPnl)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        </>
      ) : (
        <div className="p-8 text-center">
          <div className="text-2xl text-faint">⌁</div>
          <p className="mt-2 text-sm text-muted">Your fills will appear here.</p>
        </div>
      )}
    </section>
  );
}
