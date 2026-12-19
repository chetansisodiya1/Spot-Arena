'use client';

import { memo, useEffect, useMemo, useRef, useState } from 'react';
import type { OrderType } from '@spotarena/shared';
import { money, priceDigits, qty } from '@/lib/format';
import {
  MAX_BUY_RESERVE_RATE,
  MIN_ORDER_QUANTITY,
  basePrice,
  fillPriceFor,
  floorQuantity,
  floorUsd,
  formatQuantity,
  formatUsdInput,
  quantityForBuyBudget,
  quantityForSellProceeds,
  totalFor,
  type OrderPriceInput,
} from '@/lib/order';
import type { DashboardView } from '@/hooks/useDashboard';
import { useTicker } from '@/store/prices';
import CoinIcon from './CoinIcon';
import { ArrowRight } from './Icons';

const ORDER_TYPES: { value: OrderType; label: string; hint: string }[] = [
  { value: 'MARKET', label: 'Market', hint: 'Fills right away at the live price.' },
  { value: 'LIMIT', label: 'Limit', hint: 'Fills only at your price or better.' },
  { value: 'STOP', label: 'Stop', hint: 'Becomes a market order when the price reaches your trigger.' },
];

type Unit = 'usd' | 'coin';
const UNIT_KEY = 'sa-amount-unit';

type Props = Pick<DashboardView,
  'selected' | 'side' | 'setSide' | 'orderType' | 'setOrderType' |
  'limitPrice' | 'setLimitPrice' | 'stopPrice' | 'setStopPrice' |
  'amount' | 'setAmount' | 'error' | 'setError' | 'busy' | 'holding' | 'portfolio' | 'submitOrder'
> & {
  /** Called after an order goes through (the phone layout closes its sheet). */
  onPlaced?: () => void;
};

function quantityForUsd(usd: number, input: OrderPriceInput): number {
  return input.side === 'buy'
    ? quantityForBuyBudget(usd, input)
    : quantityForSellProceeds(usd, input);
}

/** Spot order form: Buy or Sell, amount in dollars (default) or coins, validated as you type. */
function OrderTicket(vm: Props) {
  const ticker = useTicker(vm.selected);
  const livePrice = ticker?.price ?? 0;
  const buying = vm.side === 'buy';
  const [unit, setUnit] = useState<Unit>('usd');
  const [usdText, setUsdText] = useState('');
  /** In USD mode: whether the typed dollars or the resulting coin quantity is the source of truth. */
  const inputSource = useRef<'usd' | 'coin'>('usd');
  const symbolRef = useRef(vm.selected);

  useEffect(() => {
    try { if (localStorage.getItem(UNIT_KEY) === 'coin') setUnit('coin'); } catch { /* ignore */ }
  }, []);

  const priceInput = useMemo<OrderPriceInput>(() => ({
    type: vm.orderType,
    side: vm.side,
    mark: livePrice,
    limitPrice: Number(vm.limitPrice),
    stopPrice: Number(vm.stopPrice),
  }), [vm.orderType, vm.side, livePrice, vm.limitPrice, vm.stopPrice]);

  const quantity = Number(vm.amount) || 0;
  const base = basePrice(priceInput);
  const fillPrice = fillPriceFor(priceInput, quantity);
  const total = totalFor(priceInput, quantity);
  const cash = vm.portfolio?.cash ?? 0;
  const held = vm.holding?.quantity ?? 0;

  // Reset on coin switch; otherwise keep USD input, quantity or its USD preview in sync with price changes.
  useEffect(() => {
    if (symbolRef.current !== vm.selected) {
      symbolRef.current = vm.selected;
      inputSource.current = unit === 'usd' ? 'usd' : 'coin';
      setUsdText('');
      vm.setAmount('');
      vm.setError(null);
      return;
    }
    if (unit !== 'usd') return;
    if (inputSource.current === 'usd') {
      const usd = Number(usdText);
      vm.setAmount(usd > 0 ? formatQuantity(quantityForUsd(usd, priceInput)) : '');
    } else {
      const current = Number(vm.amount) || 0;
      setUsdText(current > 0 ? formatUsdInput(totalFor(priceInput, current)) : '');
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [vm.selected, priceInput, unit]);

  const problem = (() => {
    if (!ticker) return 'Waiting for price…';
    if (vm.orderType === 'LIMIT' && !(Number(vm.limitPrice) > 0)) return 'Enter a limit price';
    if (vm.orderType === 'STOP' && !(Number(vm.stopPrice) > 0)) return 'Enter a trigger price';
    if (quantity <= 0) return 'Enter an amount';
    if (!Number.isFinite(quantity) || quantity < MIN_ORDER_QUANTITY) return 'Amount is too small';
    if (!(fillPrice > 0)) return 'Enter an amount';
    if (buying && total > cash + 1e-9) return `Not enough cash · you have ${money(cash)}`;
    if (!buying && quantity > held + 1e-12) return held > 0 ? `You only have ${qty(held)} ${vm.selected}` : `You don't own any ${vm.selected}`;
    return null;
  })();

  function switchUnit(next: Unit): void {
    if (next === unit) return;
    vm.setError(null);
    setUnit(next);
    try { localStorage.setItem(UNIT_KEY, next); } catch { /* ignore */ }
    if (next === 'usd') {
      // Preserve the exact coin quantity; the dollar figure follows the live price.
      inputSource.current = 'coin';
      setUsdText(quantity > 0 ? formatUsdInput(total) : '');
    } else {
      inputSource.current = 'coin';
    }
  }

  function applyFraction(fraction: number): void {
    vm.setError(null);
    if (!(base > 0)) return;
    if (buying) {
      const reserve = 1 - MAX_BUY_RESERVE_RATE;
      const budget = floorUsd(cash * fraction * reserve);
      const amount = quantityForBuyBudget(budget, priceInput);
      if (unit === 'usd') {
        inputSource.current = 'usd';
        setUsdText(formatQuantity(budget));
        vm.setAmount(amount > 0 ? formatQuantity(amount) : '');
      } else {
        inputSource.current = 'coin';
        vm.setAmount(amount > 0 ? formatQuantity(amount) : '');
      }
    } else {
      if (!(held > 0)) return;
      const coins = fraction === 1 ? held : floorQuantity(held * fraction);
      if (!(coins > 0)) return;
      const proceeds = totalFor(priceInput, coins);
      inputSource.current = 'coin';
      vm.setAmount(formatQuantity(coins));
      if (unit === 'usd') setUsdText(formatUsdInput(proceeds));
    }
  }

  async function submit(): Promise<void> {
    if (problem) return;
    const ok = await vm.submitOrder();
    if (ok) {
      setUsdText('');
      inputSource.current = unit === 'usd' ? 'usd' : 'coin';
      vm.onPlaced?.();
    }
  }

  const sideButton = (value: 'buy' | 'sell', label: string, tone: string) => (
    <button
      onClick={() => { vm.setSide(value); vm.setError(null); }}
      aria-pressed={vm.side === value}
      className={`rounded-xl py-2.5 text-sm font-bold transition ${vm.side === value ? `${tone} text-white` : 'text-muted hover:text-ink'}`}
    >
      {label}
    </button>
  );

  return (
    <div className="panel self-start overflow-hidden xl:sticky xl:top-20">
      <div className="flex items-center justify-between px-6 pt-6">
        <div className="flex items-center gap-2.5">
          <CoinIcon symbol={vm.selected} size={24} />
          <h2 className="display text-[22px] text-ink">{vm.selected}</h2>
        </div>
        <span className="num text-sm font-semibold text-inksoft">{livePrice ? money(livePrice, priceDigits(livePrice)) : '—'}</span>
      </div>

      <div className="space-y-5 p-6">
        <div className="grid grid-cols-2 gap-1 rounded-2xl bg-panel2 p-1">
          {sideButton('buy', 'Buy', 'bg-up shadow-up')}
          {sideButton('sell', 'Sell', 'bg-down shadow-down')}
        </div>

        <div>
          <div className="flex gap-1">
            {ORDER_TYPES.map((type) => (
              <button
                key={type.value}
                data-active={vm.orderType === type.value}
                onClick={() => vm.setOrderType(type.value)}
                className="tab py-1 text-[13px]"
              >
                {type.label}
              </button>
            ))}
          </div>
          <p className="mt-2 text-xs text-faint">{ORDER_TYPES.find((t) => t.value === vm.orderType)?.hint}</p>
        </div>

        {vm.orderType === 'LIMIT' && (
          <PriceField label="Limit price" value={vm.limitPrice} onChange={vm.setLimitPrice} placeholder={livePrice ? livePrice.toFixed(priceDigits(livePrice)) : '0.00'} />
        )}
        {vm.orderType === 'STOP' && (
          <PriceField label="Trigger price" value={vm.stopPrice} onChange={vm.setStopPrice} placeholder={livePrice ? livePrice.toFixed(priceDigits(livePrice)) : '0.00'} />
        )}

        <div>
          <div className="mb-1.5 flex justify-between">
            <label htmlFor="order-amount" className="label mb-0">Amount</label>
            <span className="num text-xs text-faint">
              {buying ? `${money(cash)} cash` : `${qty(held)} ${vm.selected} owned`}
            </span>
          </div>
          <div className="relative">
            {unit === 'usd' && <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-lg font-semibold text-faint">$</span>}
            <input
              id="order-amount"
              className={`input num py-3.5 pr-20 text-lg font-semibold ${unit === 'usd' ? 'pl-8' : ''}`}
              value={unit === 'usd' ? usdText : vm.amount}
              onChange={(e) => {
                const value = e.target.value.replace(/[^0-9.]/g, '');
                vm.setError(null);
                if (unit === 'usd') {
                  inputSource.current = 'usd';
                  setUsdText(value);
                  const usd = Number(value);
                  vm.setAmount(usd > 0 ? formatQuantity(quantityForUsd(usd, priceInput)) : '');
                } else {
                  inputSource.current = 'coin';
                  vm.setAmount(value);
                }
              }}
              placeholder="0.00"
              inputMode="decimal"
              autoComplete="off"
            />
            <button
              type="button"
              onClick={() => switchUnit(unit === 'usd' ? 'coin' : 'usd')}
              title="Switch between dollars and coins"
              className="absolute right-2 top-1/2 -translate-y-1/2 rounded-lg bg-panel2 px-2.5 py-1.5 text-xs font-semibold text-inksoft transition hover:text-ink"
            >
              {unit === 'usd' ? 'USD' : vm.selected} ⇄
            </button>
          </div>
          <p className="num mt-1.5 h-4 text-xs text-faint">
            {quantity > 0 && base > 0
              ? unit === 'usd' ? `≈ ${qty(quantity)} ${vm.selected}` : `≈ ${money(total)}`
              : ''}
          </p>
          <div className="mt-1.5 grid grid-cols-4 gap-1.5">
            {[0.25, 0.5, 0.75, 1].map((fraction) => (
              <button key={fraction} onClick={() => applyFraction(fraction)}
                className="rounded-full border border-border py-1.5 text-xs font-semibold text-muted transition hover:border-ink hover:text-ink">
                {fraction === 1 ? 'Max' : `${fraction * 100}%`}
              </button>
            ))}
          </div>
        </div>

        <dl className="space-y-2.5 rounded-2xl bg-panel2 p-4 text-[13.5px]">
          <Row label={vm.orderType === 'MARKET' ? 'Price' : vm.orderType === 'LIMIT' ? 'Your limit' : 'Trigger'} value={base ? money(base, priceDigits(base)) : '—'} />
          {quantity > 0 && base > 0 && fillPrice > 0 && Math.abs(fillPrice - base) > 1e-12 && (
            <Row label={buying ? 'Est. buy price' : 'Est. sell price'} value={money(fillPrice, priceDigits(fillPrice))} />
          )}
          <Row label={buying ? 'You get' : 'You sell'} value={quantity > 0 ? `${qty(quantity)} ${vm.selected}` : '—'} />
          <div className="border-t border-dashed border-borderlight pt-2.5">
            <Row label={buying ? 'You pay' : 'You receive'} value={money(total)} strong />
          </div>
        </dl>

        {(vm.error || (problem && quantity > 0)) && (
          <p role="alert" className="animate-fade-in rounded-xl bg-down/10 px-3.5 py-2.5 text-xs font-medium text-down">{vm.error ?? problem}</p>
        )}

        <button
          onClick={() => void submit()}
          disabled={vm.busy || Boolean(problem)}
          className={`group flex w-full items-stretch overflow-hidden rounded-xl text-[15px] font-bold text-white transition hover:brightness-110 active:scale-[0.99] disabled:cursor-not-allowed disabled:opacity-40 ${buying ? 'bg-up shadow-up' : 'bg-down shadow-down'}`}
        >
          <span className="flex-1 py-3.5 text-center">
            {vm.busy ? 'Placing order…' : `${buying ? 'Buy' : 'Sell'} ${vm.selected}`}
          </span>
          <span className="flex items-center border-l border-dashed border-white/40 px-4 transition group-hover:translate-x-0.5">
            <ArrowRight size={17} />
          </span>
        </button>
        <p className="text-center text-[11px] text-faint">No trading fees · market fills can slip up to 0.5% · paper money only</p>
      </div>
    </div>
  );
}

function PriceField({ label, value, onChange, placeholder }: {
  label: string; value: string; onChange: (value: string) => void; placeholder: string;
}) {
  return (
    <div className="animate-fade-in">
      <label className="label">{label}</label>
      <div className="relative">
        <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-faint">$</span>
        <input className="input num pl-8" value={value} onChange={(e) => onChange(e.target.value.replace(/[^0-9.]/g, ''))} placeholder={placeholder} inputMode="decimal" />
      </div>
    </div>
  );
}

function Row({ label, value, strong }: { label: string; value: string; strong?: boolean }) {
  return (
    <div className="flex justify-between">
      <dt className={strong ? 'font-medium text-ink' : 'text-muted'}>{label}</dt>
      <dd className={`num ${strong ? 'font-semibold text-ink' : 'text-inksoft'}`}>{value}</dd>
    </div>
  );
}

export default memo(OrderTicket);
