'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { CONVERT_FEE_CAP_USD, CONVERT_FEE_RATE, convertFeeUsd, type ConvertReceipt, type PortfolioView } from '@spotarena/shared';
import { money, priceDigits, qty } from '@/lib/format';
import { floorUsd, plainNumber } from '@/lib/order';
import { useMarketSymbols, usePriceStore } from '@/store/prices';
import CoinIcon from './CoinIcon';
import { CloseIcon, SearchIcon } from './Icons';

const CASH = 'USDC';

interface Props {
  portfolio: PortfolioView | null;
  onConverted: () => Promise<void> | void;
  notify: (kind: 'success' | 'error' | 'info', title: string, detail?: string) => void;
}

/** Swap one asset for another at the live market rate (0.5% fee, capped at $3). */
export default function ConvertPanel({ portfolio, onConverted, notify }: Props) {
  const [from, setFrom] = useState(CASH);
  const [to, setTo] = useState('BTC');
  const [amountText, setAmountText] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fromPrice = usePriceStore((s) => (from === CASH ? 1 : s.tickers[from]?.price ?? 0));
  const toPrice = usePriceStore((s) => (to === CASH ? 1 : s.tickers[to]?.price ?? 0));

  const balances = useMemo(() => {
    const map: Record<string, number> = { [CASH]: portfolio?.cash ?? 0 };
    for (const h of portfolio?.holdings ?? []) {
      if (h.marketType === 'SPOT' && h.direction === 'LONG') map[h.symbol] = (map[h.symbol] ?? 0) + h.quantity;
    }
    return map;
  }, [portfolio]);
  const owned = Object.keys(balances).filter((symbol) => balances[symbol] > 0);

  const amount = Number(amountText) || 0;
  const valueUsd = amount * fromPrice;
  const feeUsd = convertFeeUsd(valueUsd);
  const receive = toPrice > 0 ? Math.max(0, valueUsd - feeUsd) / toPrice : 0;
  const rate = toPrice > 0 ? fromPrice / toPrice : 0;
  const capped = valueUsd * CONVERT_FEE_RATE > CONVERT_FEE_CAP_USD;
  const available = balances[from] ?? 0;

  const problem = (() => {
    if (from === to) return 'Pick two different assets';
    if (!fromPrice || !toPrice) return 'Waiting for prices…';
    if (amount <= 0) return 'Enter an amount';
    if (amount > available + 1e-12) return `You only have ${from === CASH ? money(available) : `${qty(available)} ${from}`}`;
    if (valueUsd <= feeUsd) return 'Amount is too small to cover the fee';
    return null;
  })();

  function flip(): void {
    setFrom(to);
    setTo(from);
    setAmountText('');
    setError(null);
  }

  async function convert(): Promise<void> {
    if (problem) return;
    setBusy(true);
    setError(null);
    try {
      const response = await fetch('/api/proxy/api/v1/convert', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-Requested-With': 'XMLHttpRequest' },
        body: JSON.stringify({ from, to, amount }),
      });
      const text = await response.text();
      let body: (ConvertReceipt & { message?: string | string[] }) | null = null;
      try { body = JSON.parse(text) as ConvertReceipt & { message?: string | string[] }; } catch { /* handled below */ }
      if (!response.ok || !body) throw new Error(Array.isArray(body?.message) ? body.message[0] : body?.message ?? 'Conversion failed');
      notify('success', `Converted ${from} → ${to}`, `Received ${to === CASH ? money(body.receive) : `${qty(body.receive)} ${to}`} · fee ${money(body.feeUsd)}`);
      setAmountText('');
      await onConverted();
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'Conversion failed';
      setError(message);
      notify('error', 'Conversion failed', message);
    } finally {
      setBusy(false);
    }
  }

  const label = (symbol: string) => (symbol === CASH ? 'Cash (USD)' : symbol);

  return (
    <div className="mx-auto grid w-full max-w-[560px] grid-cols-[minmax(0,1fr)] gap-4">
      <div className="panel p-4 sm:p-6">
        <div className="rounded-2xl bg-panel2 p-4">
          <div className="mb-2 flex items-center justify-between gap-2 text-xs text-muted">
            <span>From</span>
            <button onClick={() => setAmountText(available > 0 ? (from === CASH ? plainNumber(floorUsd(available)) : plainNumber(available)) : '')} className="num font-semibold hover:text-ink">
              Balance: {from === CASH ? money(available) : `${qty(available)} ${from}`} · Max
            </button>
          </div>
          <div className="flex items-center gap-3">
            <input
              aria-label="Amount to convert"
              value={amountText}
              onChange={(e) => { setAmountText(e.target.value.replace(/[^0-9.]/g, '')); setError(null); }}
              placeholder="0.00"
              inputMode="decimal"
              size={1}
              className="num w-0 min-w-0 flex-1 bg-transparent text-[26px] font-semibold text-ink outline-none placeholder:text-faint sm:text-3xl"
            />
            <AssetPicker value={from} onChange={(s) => { setFrom(s); setAmountText(''); }} options={owned.length ? owned : [CASH]} label={label} title="Convert from" />
          </div>
          <p className="num mt-1 h-4 text-xs text-faint">{amount > 0 && from !== CASH ? `≈ ${money(valueUsd)}` : ''}</p>
        </div>

        <div className="relative z-10 -my-3 flex justify-center">
          <button onClick={flip} aria-label="Swap direction" className="flex h-10 w-10 items-center justify-center rounded-full border-4 border-panel bg-ink text-panel transition hover:rotate-180">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden><path d="M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3" /></svg>
          </button>
        </div>

        <div className="rounded-2xl bg-panel2 p-4">
          <div className="mb-2 text-xs text-muted">To</div>
          <div className="flex items-center gap-3">
            <span className="num min-w-0 flex-1 truncate text-[26px] font-semibold text-ink sm:text-3xl">
              {receive > 0 ? (to === CASH ? receive.toFixed(2) : qty(receive)) : <span className="text-faint">0.00</span>}
            </span>
            <AssetPicker value={to} onChange={setTo} label={label} title="Convert to" includeCash allMarkets />
          </div>
          <p className="num mt-1 h-4 text-xs text-faint">{receive > 0 && to !== CASH ? `≈ ${money(receive * toPrice)}` : ''}</p>
        </div>

        <dl className="mt-5 space-y-2.5 text-[13.5px]">
          <div className="flex justify-between gap-3">
            <dt className="shrink-0 text-muted">Rate</dt>
            <dd className="num min-w-0 truncate text-right text-inksoft">{rate ? `1 ${from === CASH ? 'USD' : from} = ${to === CASH ? money(rate, priceDigits(rate)) : `${rate.toPrecision(6)} ${to}`}` : '—'}</dd>
          </div>
          <div className="flex justify-between gap-3">
            <dt className="text-muted">Fee <span className="text-faint">(0.5%, max ${CONVERT_FEE_CAP_USD})</span></dt>
            <dd className="num text-inksoft">{amount > 0 ? money(feeUsd) : '—'}{capped && amount > 0 && <span className="ml-1.5 rounded-md bg-up/10 px-1.5 py-0.5 text-[10px] font-semibold text-up">capped</span>}</dd>
          </div>
          <div className="flex justify-between border-t border-dashed border-borderlight pt-2.5">
            <dt className="font-medium text-ink">You receive</dt>
            <dd className="num font-semibold text-ink">{receive > 0 ? (to === CASH ? money(receive) : `${qty(receive)} ${to}`) : '—'}</dd>
          </div>
        </dl>

        {(error || (problem && amount > 0)) && (
          <p role="alert" className="mt-4 rounded-xl bg-down/10 px-3.5 py-2.5 text-xs font-medium text-down">{error ?? problem}</p>
        )}

        <button onClick={() => void convert()} disabled={busy || Boolean(problem)} className="btn-primary mt-5 w-full py-3.5 text-[15px]">
          {busy ? 'Converting…' : problem && amount <= 0 ? 'Enter an amount' : `Convert ${label(from)} to ${label(to)}`}
        </button>
        <p className="mt-3 text-center text-[11px] text-faint">Converted instantly at the live market rate.</p>
      </div>
    </div>
  );
}

function AssetPicker({ value, onChange, options, label, title, includeCash, allMarkets }: {
  value: string;
  onChange: (symbol: string) => void;
  options?: string[];
  label: (symbol: string) => string;
  title: string;
  includeCash?: boolean;
  allMarkets?: boolean;
}) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [phone, setPhone] = useState(false);
  const markets = useMarketSymbols();
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const media = window.matchMedia('(max-width: 639.98px)');
    const update = () => setPhone(media.matches);
    update();
    media.addEventListener('change', update);
    return () => media.removeEventListener('change', update);
  }, []);

  useEffect(() => {
    if (!open) return;
    // The phone sheet is portaled outside `ref`; its backdrop handles outside taps instead.
    const onDown = (event: MouseEvent) => { if (!phone && !ref.current?.contains(event.target as Node)) setOpen(false); };
    const onKey = (event: KeyboardEvent) => { if (event.key === 'Escape') setOpen(false); };
    document.addEventListener('mousedown', onDown);
    document.addEventListener('keydown', onKey);
    const { overflow } = document.body.style;
    if (phone) document.body.style.overflow = 'hidden';
    return () => {
      document.removeEventListener('mousedown', onDown);
      document.removeEventListener('keydown', onKey);
      document.body.style.overflow = overflow;
    };
  }, [open, phone]);

  const list = useMemo(() => {
    const base = allMarkets ? [...(includeCash ? [CASH] : []), ...markets] : options ?? [];
    const q = query.trim().toUpperCase();
    const { tickers } = usePriceStore.getState();
    const filtered = q ? base.filter((s) => s.includes(q) || (tickers[s]?.name ?? '').toUpperCase().includes(q) || (s === CASH && 'CASH USD'.includes(q))) : base;
    return filtered.slice(0, 80);
  }, [allMarkets, includeCash, markets, options, query]);

  const close = () => { setOpen(false); setQuery(''); };
  const pick = (symbol: string) => { onChange(symbol); close(); };
  const search = (
    <div className="flex items-center gap-2 border-b border-border px-3">
      <SearchIcon size={14} className="text-faint" />
      <input autoFocus={!phone} value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search" className="h-11 w-full bg-transparent text-base text-ink outline-none placeholder:text-faint focus-visible:outline-none sm:text-sm" />
    </div>
  );
  const items = (
    <>
      {list.map((symbol) => (
        <li key={symbol}>
          <button
            onClick={() => pick(symbol)}
            className={`flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2.5 text-left text-sm transition hover:bg-panel2 sm:py-2 ${symbol === value ? 'bg-panel2 font-semibold' : ''}`}
          >
            {symbol === CASH ? <span className="flex h-6 w-6 items-center justify-center rounded-full bg-up text-xs font-bold text-white">$</span> : <CoinIcon symbol={symbol} size={24} />}
            <span className="text-ink">{label(symbol)}</span>
            <span className="truncate text-xs text-faint">{symbol === CASH ? 'US dollars' : usePriceStore.getState().tickers[symbol]?.name}</span>
          </button>
        </li>
      ))}
      {!list.length && <li className="px-3 py-6 text-center text-xs text-faint">No matches</li>}
    </>
  );

  return (
    <div ref={ref} className="relative shrink-0">
      <button onClick={() => setOpen((o) => !o)} aria-label={title} className="inline-flex items-center gap-2 whitespace-nowrap rounded-full bg-panel py-1.5 pl-1.5 pr-3 text-sm font-semibold text-ink shadow-pill transition hover:bg-panel/80">
        {value === CASH ? <span className="flex h-6 w-6 items-center justify-center rounded-full bg-up text-xs font-bold text-white">$</span> : <CoinIcon symbol={value} size={24} />}
        {label(value)}
        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" aria-hidden><path d="m6 9 6 6 6-6" /></svg>
      </button>
      {open && !phone && (
        <div className="absolute right-0 top-12 z-30 w-72 animate-scale-in overflow-hidden rounded-2xl border border-border bg-panel shadow-pop">
          {search}
          <ul className="max-h-72 overflow-auto p-1.5">{items}</ul>
        </div>
      )}
      {/* Phones: a bottom sheet over the tab bar. Portaled because the page animates with a transform. */}
      {open && phone && createPortal(
        <div className="fixed inset-0 z-50">
          <div className="absolute inset-0 animate-fade-in bg-black/40" onClick={close} aria-hidden />
          <div role="dialog" aria-modal="true" aria-label={title} className="absolute inset-x-0 bottom-0 flex max-h-[80dvh] animate-sheet-in flex-col overflow-hidden rounded-t-[28px] bg-panel pb-[env(safe-area-inset-bottom)] shadow-pop">
            <div className="flex items-center justify-between px-5 pb-2 pt-4">
              <h2 className="text-[15px] font-semibold text-ink">{title}</h2>
              <button onClick={close} className="icon-btn -mr-2" aria-label="Close"><CloseIcon size={18} /></button>
            </div>
            {search}
            <ul className="flex-1 overflow-y-auto overscroll-contain p-2">{items}</ul>
          </div>
        </div>,
        document.body,
      )}
    </div>
  );
}
