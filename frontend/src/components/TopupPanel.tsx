'use client';

import { useCallback, useEffect, useState } from 'react';
import { paperCashFor, type CheckoutView, type PaymentConfigView, type PaymentOrderView } from '@papermarket/shared';
import { money } from '@/lib/format';
import { apiFetch, type DashboardView } from '@/hooks/useDashboard';
import { ArrowRight } from './Icons';

type Props = Pick<DashboardView, 'refresh' | 'notify'>;

const PRESETS = [1, 5, 10, 25, 50, 100];
const usd = (value: number) => money(value, 0);

/** Buy paper cash with real money through Dodo Payments: $1 = $100 of paper cash. */
export default function TopupPanel({ refresh, notify }: Props) {
  const [config, setConfig] = useState<PaymentConfigView | null>(null);
  const [orders, setOrders] = useState<PaymentOrderView[]>([]);
  const [amount, setAmount] = useState('10');
  const [busy, setBusy] = useState(false);
  const [confirming, setConfirming] = useState<string | null>(null);

  const loadOrders = useCallback(async () => {
    const response = await apiFetch('/api/proxy/api/v1/payments/orders');
    if (!response.ok) return;
    const body = (await response.json()) as { items?: PaymentOrderView[] } | PaymentOrderView[];
    setOrders(Array.isArray(body) ? body : (body.items ?? []));
  }, []);

  useEffect(() => {
    void apiFetch('/api/proxy/api/v1/payments/config').then(async (r) => { if (r.ok) setConfig(await r.json()); });
    void loadOrders();
  }, [loadOrders]);

  const credited = useCallback(async (order: PaymentOrderView) => {
    notify('success', `Added ${usd(order.cryptoQuantity)} paper cash`, `Thanks! Your ${usd(order.fiatAmount)} payment went through.`);
    await Promise.all([refresh(), loadOrders()]);
  }, [notify, refresh, loadOrders]);

  // Back from checkout (/wallet?order=…): the webhook usually lands within seconds; ask until it has.
  useEffect(() => {
    const orderId = new URLSearchParams(window.location.search).get('order');
    if (!orderId) return;
    window.history.replaceState(null, '', window.location.pathname);
    setConfirming(orderId);
    let cancelled = false;
    void (async () => {
      for (let attempt = 0; attempt < 12 && !cancelled; attempt++) {
        const response = await apiFetch(`/api/proxy/api/v1/payments/orders/${encodeURIComponent(orderId)}/sync`, { method: 'POST' });
        if (response.ok) {
          const order = (await response.json()) as PaymentOrderView;
          if (order.status === 'PAID') { await credited(order); break; }
          if (order.status === 'FAILED') { notify('error', 'Payment didn’t go through', 'You weren’t charged. Try again anytime.'); await loadOrders(); break; }
        }
        await new Promise((resolve) => setTimeout(resolve, 2500));
      }
      if (!cancelled) { setConfirming(null); void loadOrders(); }
    })();
    return () => { cancelled = true; };
  }, [credited, notify, loadOrders]);

  const dollars = Number(amount);
  const cash = paperCashFor(dollars);
  const available = config && config.gateway !== 'none';

  async function buy(): Promise<void> {
    if (cash === null || busy) return;
    setBusy(true);
    try {
      const response = await apiFetch('/api/proxy/api/v1/payments/checkout', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ usd: dollars, idempotencyKey: crypto.randomUUID() }),
      });
      const body = (await response.json()) as CheckoutView & { message?: string | string[] };
      if (!response.ok) throw new Error(Array.isArray(body.message) ? body.message[0] : body.message ?? 'Could not start checkout');
      if (body.checkoutUrl) {
        window.location.assign(body.checkoutUrl);
        return; // leaving the page; keep the button busy
      }
      await loadOrders(); // mock gateway: the order shows below with a "Simulate payment" button
    } catch (error) {
      notify('error', 'Checkout failed', error instanceof Error ? error.message : 'Please try again.');
    }
    setBusy(false);
  }

  async function simulate(order: PaymentOrderView): Promise<void> {
    const response = await apiFetch(`/api/proxy/api/v1/payments/orders/${order.id}/mock-pay`, { method: 'POST' });
    if (response.ok) await credited((await response.json()) as PaymentOrderView);
  }

  return (
    <div className="grid grid-cols-[minmax(0,1fr)] items-start gap-4 lg:grid-cols-[minmax(0,400px)_minmax(0,1fr)]">
      <section className="panel p-4 sm:p-6">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-[15px] font-semibold text-ink">Buy paper cash</h2>
          {config && <GatewayChip config={config} />}
        </div>
        <p className="mt-1 text-sm text-muted">Every $1 you pay adds <span className="font-semibold text-ink">$100</span> of paper cash.</p>

        <div className="mt-5 grid grid-cols-3 gap-2">
          {PRESETS.map((preset) => (
            <button
              key={preset}
              onClick={() => setAmount(String(preset))}
              aria-pressed={dollars === preset}
              className={`rounded-2xl border px-2 py-3 text-center transition ${dollars === preset ? 'border-ink bg-ink text-panel' : 'border-border hover:border-ink/40'}`}
            >
              <div className="num text-[15px] font-bold">{usd(preset)}</div>
              <div className={`num text-[11px] ${dollars === preset ? 'opacity-70' : 'text-faint'}`}>{usd(preset * 100)}</div>
            </button>
          ))}
        </div>

        <label htmlFor="topup-amount" className="label mt-4">Or enter an amount ($1–$100)</label>
        <div className="relative">
          <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-faint">$</span>
          <input
            id="topup-amount"
            className="input num pl-8"
            value={amount}
            onChange={(e) => setAmount(e.target.value.replace(/[^0-9]/g, '').slice(0, 3))}
            inputMode="numeric"
            autoComplete="off"
          />
        </div>

        <dl className="mt-4 space-y-2.5 rounded-2xl bg-panel2 p-4 text-[13.5px]">
          <div className="flex justify-between"><dt className="text-muted">You pay</dt><dd className="num text-inksoft">{cash !== null ? `${usd(dollars)} USD` : '—'}</dd></div>
          <div className="flex justify-between border-t border-dashed border-borderlight pt-2.5">
            <dt className="font-medium text-ink">You get</dt>
            <dd className="num font-semibold text-up">{cash !== null ? `${usd(cash)} paper cash` : '—'}</dd>
          </div>
        </dl>
        {amount !== '' && cash === null && <p role="alert" className="mt-3 text-xs font-medium text-down">Choose a whole-dollar amount from $1 to $100.</p>}

        <button
          onClick={() => void buy()}
          disabled={!available || cash === null || busy || Boolean(confirming)}
          className="btn-primary mt-4 flex w-full items-center justify-center gap-2 py-3.5 text-[15px]"
        >
          {busy ? 'Opening checkout…' : !config ? 'Loading…' : !available ? 'Unavailable right now' : cash !== null ? <>Pay {usd(dollars)} <ArrowRight size={16} /></> : 'Enter an amount'}
        </button>
        <p className="mt-3 text-center text-[11px] leading-relaxed text-faint">
          Paper cash is for practice trading only. It has no cash value and can’t be withdrawn or exchanged for money.
          {config?.gateway === 'dodo' && ' Payments are processed securely by Dodo Payments.'}
        </p>
      </section>

      <section className="panel overflow-hidden">
        <div className="panel-title"><h2>Purchases</h2>{orders.length > 0 && <span className="chip num">{orders.length}</span>}</div>
        {confirming && (
          <p className="mx-4 mt-4 animate-pulse rounded-xl bg-panel2 px-4 py-3 text-sm text-inksoft">Confirming your payment…</p>
        )}
        {orders.length ? (
          <ul className="divide-y divide-border/70">
            {orders.map((order) => <OrderRow key={order.id} order={order} onSimulate={() => void simulate(order)} />)}
          </ul>
        ) : (
          <p className="px-6 py-10 text-center text-sm text-muted">No purchases yet.</p>
        )}
      </section>
    </div>
  );
}

function GatewayChip({ config }: { config: PaymentConfigView }) {
  if (config.gateway === 'dodo' && config.testMode) return <span className="chip">Test mode · no real charge</span>;
  if (config.gateway === 'mock') return <span className="chip">Simulated · development</span>;
  return null;
}

const STATUS: Record<PaymentOrderView['status'], { label: string; tone: string }> = {
  PAID: { label: 'Added', tone: 'bg-up/15 text-up' },
  PENDING: { label: 'Pending', tone: 'bg-panel2 text-muted' },
  FAILED: { label: 'Failed', tone: 'bg-down/15 text-down' },
  REFUNDED: { label: 'Refunded', tone: 'bg-panel2 text-muted' },
  EXPIRED: { label: 'Expired', tone: 'bg-panel2 text-muted' },
};

function OrderRow({ order, onSimulate }: { order: PaymentOrderView; onSimulate: () => void }) {
  const status = STATUS[order.status] ?? STATUS.PENDING;
  // Dodo checkout links are single-use and expire after 24 hours.
  const resumable = order.status === 'PENDING' && order.checkoutUrl && Date.now() - Date.parse(order.createdAt) < 23 * 3600_000;
  const legacy = order.symbol !== 'USDC';
  return (
    <li className="flex items-center gap-3 px-4 py-3 sm:px-6">
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-up text-sm font-bold text-white" aria-hidden>$</span>
      <div className="min-w-0 flex-1">
        <div className="num truncate text-sm font-semibold text-ink">
          {legacy ? `${usd(order.fiatAmount)} → ${order.symbol}` : `${usd(order.cryptoQuantity)} paper cash`}
        </div>
        <div className="truncate text-xs text-muted">
          {legacy ? 'Simulated top-up' : order.status === 'PAID' ? `Paid ${money(order.fiatAmount)}` : order.status === 'FAILED' ? `${money(order.fiatAmount)} · not charged` : money(order.fiatAmount)} · {new Date(order.createdAt).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' })}
        </div>
      </div>
      {order.status === 'PENDING' && order.gateway === 'MOCK' ? (
        <button onClick={onSimulate} className="rounded-full border border-border px-3 py-1.5 text-xs font-semibold text-ink transition hover:border-ink">Simulate payment</button>
      ) : resumable ? (
        <a href={order.checkoutUrl!} className="rounded-full border border-border px-3 py-1.5 text-xs font-semibold text-ink transition hover:border-ink">Finish paying</a>
      ) : (
        <span className={`rounded-md px-2 py-1 text-[11px] font-semibold ${status.tone}`}>{status.label}</span>
      )}
    </li>
  );
}
