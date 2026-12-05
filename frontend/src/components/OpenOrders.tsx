import type { OpenOrderView } from '@papermarket/shared';
import { money, priceDigits, qty } from '@/lib/format';
import CoinIcon from './CoinIcon';

interface Props {
  orders: OpenOrderView[];
  onCancel: (id: string) => void;
}

export default function OpenOrders({ orders, onCancel }: Props) {
  if (!orders.length) {
    return (
      <div className="panel py-12 text-center">
        <p className="text-sm font-medium text-ink">No open orders</p>
        <p className="mt-1 text-xs text-faint">Limit, stop and trailing orders wait here until they trigger.</p>
      </div>
    );
  }

  return (
    <div className="panel overflow-hidden">
      <div className="panel-title">
        <h2>Open orders</h2>
        <span className="chip num">{orders.length}</span>
      </div>
      <div className="divide-y divide-border/70">
        {orders.map((order) => (
          <div key={order.id} className="flex items-center justify-between px-6 py-3.5">
            <div className="flex items-center gap-2.5">
              <CoinIcon symbol={order.symbol} size={24} />
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold">{order.symbol}</span>
                  <span className="rounded-md bg-panel2 px-1.5 py-0.5 text-[10px] font-semibold text-inksoft">{order.type.replace('_', ' ')}</span>
                  <span className={`text-[10px] font-bold uppercase ${order.side === 'buy' ? 'text-up' : 'text-down'}`}>
                    {order.side}
                  </span>
                </div>
                <div className="num mt-1 text-[11px] text-muted">
                  {qty(order.quantity)} @ {money(order.price ?? order.stopPrice ?? 0, priceDigits(order.price ?? order.stopPrice ?? 0))}
                </div>
              </div>
            </div>
            <button onClick={() => onCancel(order.id)}
              className="rounded-lg border border-border px-2.5 py-1 text-[11px] font-semibold text-muted transition hover:border-down/50 hover:text-down">
              Cancel
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
