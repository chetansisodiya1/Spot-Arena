'use client';

import { useEffect, useRef, useState } from 'react';
import type { DashboardView } from '@/hooks/useDashboard';
import PortfolioPanel from './PortfolioPanel';
import OpenOrders from './OpenOrders';
import TradeHistory from './TradeHistory';

type Props = Pick<DashboardView,
  'portfolio' | 'openOrders' | 'history' | 'cancelOrder' | 'confirmReset' | 'setConfirmReset' | 'busy' | 'resetAccount' | 'sellHolding'
> & { onTrade: (symbol: string, side: 'buy' | 'sell') => void };

const TABS = ['holdings', 'orders', 'history'] as const;
type Tab = (typeof TABS)[number];
const LABELS: Record<Tab, string> = { holdings: 'Holdings', orders: 'Open orders', history: 'History' };

/** Your activity under the chart: what you own, orders waiting to fill, and past trades. */
export default function TradeActivity(vm: Props) {
  const [tab, setTab] = useState<Tab>('holdings');
  const counts: Record<Tab, number> = {
    holdings: vm.portfolio?.holdings.length ?? 0,
    orders: vm.openOrders.length,
    history: vm.history.length,
  };

  // After you trade, jump to where the result shows up (new waiting order → Open orders).
  const previous = useRef(counts);
  useEffect(() => {
    if (counts.orders > previous.current.orders) setTab('orders');
    else if (counts.history > previous.current.history) setTab('holdings');
    previous.current = counts;
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [counts.orders, counts.history]);

  return (
    <section aria-label="Your activity">
      <div className="no-scrollbar mb-3 flex gap-1 overflow-x-auto">
        {TABS.map((id) => (
          <button key={id} data-active={tab === id} onClick={() => setTab(id)} className="tab py-1.5">
            {LABELS[id]}
            {counts[id] > 0 && <span className="ml-1.5 opacity-60">{counts[id]}</span>}
          </button>
        ))}
      </div>
      <div key={tab} className="animate-fade-in">
        {tab === 'holdings' && (
          <PortfolioPanel
            portfolio={vm.portfolio}
            confirmReset={vm.confirmReset}
            setConfirmReset={vm.setConfirmReset}
            busy={vm.busy}
            onReset={() => void vm.resetAccount()}
            onSell={(holding) => void vm.sellHolding(holding)}
            onTrade={vm.onTrade}
          />
        )}
        {tab === 'orders' && <OpenOrders orders={vm.openOrders} onCancel={(id) => void vm.cancelOrder(id)} />}
        {tab === 'history' && <TradeHistory history={vm.history.slice(0, 20)} />}
      </div>
    </section>
  );
}
