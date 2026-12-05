'use client';

import { useEffect, useRef, useState, type ReactNode } from 'react';
import type { Ticker } from '@spotarena/shared';
import { STARTING_CASH } from '@spotarena/shared';
import { money, priceDigits } from '@/lib/format';

const START = money(STARTING_CASH, 0);
import { useTheme } from '@/lib/theme';
import { usePriceStore } from '@/store/prices';
import CoinIcon from '../CoinIcon';
import Sparkline from '../Sparkline';
import {
  ArrowRight, BotIcon, BrandLockup, ChartIcon, CloseIcon, ConvertIcon, LayersIcon, LogoMark, MenuIcon, MoonIcon,
  BellIcon, QuestIcon, SparkIcon, StarIcon, SunIcon, TrophyIcon, UsersIcon,
} from '../Icons';
import { SOCIAL_ENABLED, publicStreamUrl } from '@/lib/features';

const SIGN_IN = '/api/auth/login';

const AUTH_ERRORS: Record<string, string> = {
  not_configured: 'Google sign-in is not configured for this deployment.',
  api_unavailable: 'The Spot Arena API is not reachable right now. Please try again in a moment.',
};

const NAV_LINKS = [
  { href: '#how', label: 'How it works' },
  { href: '#features', label: 'Features' },
  { href: '#markets', label: 'Markets' },
  { href: '#faq', label: 'FAQ' },
];

/* ── live data ─────────────────────────────────────────────── */

/**
 * Keeps the landing tickers live and a short per-symbol price trail for sparklines.
 * In production prices stream straight from the API (one long-lived connection, nothing billed per
 * request on the web host); without a stream URL it falls back to polling the web app's snapshot.
 */
function useLiveTickers(initial: Ticker[]) {
  const [tickers, setTickers] = useState(initial);
  // Share names/logos with CoinIcon (it reads them from the price store).
  useEffect(() => { if (tickers.length) usePriceStore.getState().setAll(tickers); }, [tickers]);
  const trail = useRef<Record<string, number[]>>(
    Object.fromEntries(initial.map((t) => [t.symbol, [t.price]])),
  );

  useEffect(() => {
    let alive = true;
    const remember = (row: Pick<Ticker, 'symbol' | 'price'>) => {
      const list = (trail.current[row.symbol] ??= []);
      if (list[list.length - 1] !== row.price) list.push(row.price);
      if (list.length > 40) list.shift();
    };
    async function poll(): Promise<void> {
      try {
        const response = await fetch('/api/public/tickers', { cache: 'no-store' });
        if (!response.ok) return;
        const rows = ((await response.json()) as { tickers?: Ticker[] }).tickers ?? [];
        if (!alive || !rows.length) return;
        rows.forEach(remember);
        setTickers(rows);
      } catch {
        /* keep last snapshot */
      }
    }

    const streamUrl = publicStreamUrl();
    if (streamUrl && initial.length) {
      const source = new EventSource(streamUrl);
      source.addEventListener('tickers', ((event: MessageEvent<string>) => {
        let rows: Ticker[];
        try { rows = JSON.parse(event.data) as Ticker[]; } catch { return; }
        if (!alive || !rows?.length) return;
        const changed = new Map(rows.map((row) => [row.symbol, row]));
        for (const row of rows) if (trail.current[row.symbol]) remember(row);
        setTickers((current) => {
          if (!current.some((t) => changed.has(t.symbol))) return current;
          return current.map((t) => {
            const row = changed.get(t.symbol);
            if (!row) return t;
            return { ...t, ...row, name: t.name, iconUrl: t.iconUrl };
          });
        });
      }) as EventListener);
      return () => { alive = false; source.close(); };
    }

    const id = setInterval(poll, 15_000);
    if (!initial.length) void poll();
    return () => { alive = false; clearInterval(id); };
  }, [initial.length]);

  return { tickers, trail: trail.current };
}

/** Fades sections in as they scroll into view. */
function Reveal({ children, className = '', delay = 0 }: { children: ReactNode; className?: string; delay?: number }) {
  const ref = useRef<HTMLDivElement>(null);
  const [shown, setShown] = useState(false);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const observer = new IntersectionObserver(([entry]) => {
      if (entry.isIntersecting) { setShown(true); observer.disconnect(); }
    }, { rootMargin: '0px 0px -10% 0px' });
    observer.observe(el);
    return () => observer.disconnect();
  }, []);
  return (
    <div
      ref={ref}
      style={{ transitionDelay: `${delay}ms` }}
      className={`transition-all duration-700 ease-[cubic-bezier(0.2,0.8,0.2,1)] ${shown ? 'translate-y-0 opacity-100' : 'translate-y-6 opacity-0'} ${className}`}
    >
      {children}
    </div>
  );
}

/* ── building blocks ───────────────────────────────────────── */

function SplitButton({ href, children, variant = 'brand', size = 'md' }: {
  href: string; children: ReactNode; variant?: 'brand' | 'ink'; size?: 'md' | 'lg';
}) {
  const tone = variant === 'brand' ? 'bg-brand text-white shadow-brand' : 'bg-ink text-panel';
  const pad = size === 'lg' ? 'px-6 py-4 text-base' : 'px-5 py-3 text-[15px]';
  return (
    <a href={href} className={`group inline-flex items-stretch overflow-hidden rounded-xl font-semibold transition hover:brightness-110 active:scale-[0.99] ${tone}`}>
      <span className={`flex items-center gap-2 ${pad}`}>{children}</span>
      <span className="flex items-center border-l border-dashed border-white/40 px-4 transition group-hover:translate-x-0.5">
        <ArrowRight size={17} />
      </span>
    </a>
  );
}

function SectionLabel({ index, children }: { index: string; children: ReactNode }) {
  return (
    <div className="mb-5 flex items-center gap-2.5">
      <span className="rounded-full bg-brand px-2 py-0.5 text-[11px] font-bold text-white">{index}</span>
      <span className="eyebrow text-inksoft">{children}</span>
    </div>
  );
}

function TickerTicket({ ticker, points }: { ticker: Ticker; points: number[] }) {
  const up = ticker.change24h >= 0;
  return (
    <div style={{ ['--stub' as string]: '78px' }} className="ticket relative flex h-[92px] w-[260px] shrink-0 items-stretch rounded-2xl bg-panel">
      <div className="flex min-w-0 flex-1 flex-col justify-between py-3.5 pl-4 pr-3">
        <div className="flex items-center gap-2">
          <CoinIcon symbol={ticker.symbol} size={20} />
          <span className="text-[13px] font-semibold text-ink">{ticker.symbol}</span>
          <span className="truncate text-xs text-faint">{ticker.name}</span>
        </div>
        <div className="flex items-end justify-between gap-2">
          <span className="num text-[17px] font-bold tracking-[-0.02em] text-ink">{money(ticker.price, priceDigits(ticker.price))}</span>
          {points.length > 2 && <Sparkline points={points} positive={up} width={52} height={20} fill={false} />}
        </div>
      </div>
      <span className="ticket-tear border-borderlight" />
      <div className="flex w-[78px] flex-col items-center justify-center">
        <span className={`num text-[15px] font-bold ${up ? 'text-up' : 'text-down'}`}>{up ? '+' : ''}{ticker.change24h.toFixed(1)}%</span>
        <span className="eyebrow mt-0.5">24h</span>
      </div>
    </div>
  );
}

/* ── page ──────────────────────────────────────────────────── */

export default function Landing({ initialTickers, marketCount, authError }: { initialTickers: Ticker[]; marketCount: number; authError: string | null }) {
  const { tickers, trail } = useLiveTickers(initialTickers);
  const [menuOpen, setMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const [dismissedError, setDismissedError] = useState(false);
  const [theme, setTheme] = useTheme();

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 12);
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const btc = tickers.find((t) => t.symbol === 'BTC') ?? tickers[0];
  // The API lists every market (~400); the marquee shows the most-traded few.
  const tape = [...tickers].sort((a, b) => b.volume24h - a.volume24h).slice(0, 16);
  const live = tickers.length > 0;

  return (
    <div className="min-h-screen bg-frame p-0 sm:p-3.5">
      <div className="relative overflow-hidden bg-surface sm:rounded-canvas">
        {/* ── nav ─────────────────────────────────────── */}
        <header className="sticky top-0 z-40 px-3 pt-3 sm:px-5 sm:pt-4">
          <nav
            className={`mx-auto flex h-14 max-w-[1180px] items-center justify-between rounded-2xl pl-3 pr-2 transition-all duration-300 ${
              scrolled ? 'bg-panel/85 shadow-pop backdrop-blur-xl' : 'bg-transparent'
            }`}
          >
            <a href="#top" className="flex items-center gap-2.5">
              <LogoMark size={32} />
              <span className="font-display text-[17px] font-extrabold uppercase tracking-[-0.04em] text-ink">Spot Arena</span>
            </a>
            <div className="hidden items-center gap-1 md:flex">
              {NAV_LINKS.map((link) => (
                <a key={link.href} href={link.href} className="rounded-full px-3.5 py-2 text-sm font-medium text-muted transition hover:bg-panel2 hover:text-ink">
                  {link.label}
                </a>
              ))}
            </div>
            <div className="flex items-center gap-1.5">
              <button
                onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
                className="icon-btn"
                aria-label="Toggle theme"
              >
                {theme === 'dark' ? <SunIcon size={17} /> : <MoonIcon size={17} />}
              </button>
              <a href={SIGN_IN} className="hidden rounded-xl px-3.5 py-2 text-sm font-semibold text-ink transition hover:bg-panel2 sm:inline-flex">
                Log in
              </a>
              <a href={SIGN_IN} className="hidden rounded-xl bg-ink px-4 py-2 text-sm font-semibold text-panel transition hover:opacity-90 sm:inline-flex">
                Start trading
              </a>
              <button onClick={() => setMenuOpen(true)} className="icon-btn md:hidden" aria-label="Open menu">
                <MenuIcon />
              </button>
            </div>
          </nav>
        </header>

        {menuOpen && (
          <div className="fixed inset-0 z-50 md:hidden" role="dialog" aria-label="Menu">
            <div className="absolute inset-0 animate-fade-in bg-black/40 backdrop-blur-sm" onClick={() => setMenuOpen(false)} />
            <div className="absolute inset-x-3 top-3 animate-scale-in rounded-card bg-rail p-4 text-white shadow-pop">
              <div className="mb-4 flex items-center justify-between">
                <div className="flex items-center gap-2.5">
                  <LogoMark size={32} />
                  <span className="font-display text-[17px] font-extrabold uppercase tracking-[-0.04em]">Spot Arena</span>
                </div>
                <button onClick={() => setMenuOpen(false)} className="rounded-lg p-2 text-white/60 hover:bg-white/10" aria-label="Close menu">
                  <CloseIcon />
                </button>
              </div>
              {NAV_LINKS.map((link) => (
                <a key={link.href} href={link.href} onClick={() => setMenuOpen(false)} className="block rounded-xl px-3 py-3 text-[15px] font-medium text-[#a0a0a6] hover:bg-white/[0.06] hover:text-white">
                  {link.label}
                </a>
              ))}
              <div className="mt-4 grid grid-cols-2 gap-2">
                <a href={SIGN_IN} className="rounded-xl bg-white/10 py-3 text-center text-sm font-semibold">Log in</a>
                <a href={SIGN_IN} className="rounded-xl bg-brand py-3 text-center text-sm font-semibold">Start trading</a>
              </div>
            </div>
          </div>
        )}

        <main id="top">
          {authError && !dismissedError && (
            <div role="alert" className="mx-4 mt-4 flex max-w-[1180px] items-center justify-between gap-3 rounded-2xl border border-down/20 bg-down/[0.06] px-4 py-3 text-sm text-down sm:mx-auto">
              <span>{AUTH_ERRORS[authError] ?? 'Sign-in failed. Please try again.'}</span>
              <button onClick={() => setDismissedError(true)} aria-label="Dismiss"><CloseIcon size={16} /></button>
            </div>
          )}

          {/* ── hero ───────────────────────────────────── */}
          <section className="relative px-5 pb-16 pt-14 sm:pt-20">
            <div className="pointer-events-none absolute right-0 top-0 h-[460px] w-[70%] halftone" aria-hidden />

            <div className="relative mx-auto max-w-[1180px] text-center">
              <div className="mb-8 flex animate-fade-in justify-center">
                <BrandLockup size={56} />
              </div>

              <div className="flex animate-fade-in justify-center">
                <span className="inline-flex items-center gap-2 rounded-full border border-border bg-panel py-1 pl-1 pr-1 text-[13px] font-medium text-inksoft shadow-pill">
                  <span className="flex items-center gap-1.5 rounded-full bg-panel2 px-2.5 py-1">
                    <span className="relative flex h-2 w-2">
                      {live && <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-up opacity-60" />}
                      <span className={`relative inline-flex h-2 w-2 rounded-full ${live ? 'bg-up' : 'bg-faint'}`} />
                    </span>
                    <span className="whitespace-nowrap">{live ? 'Live prices' : 'Live prices soon'}</span>
                  </span>
                  <span className="hidden px-1 sm:inline">Practice with a paper balance</span>
                  <span className="rounded-full bg-brand px-2.5 py-1 text-xs font-bold text-white">{START}</span>
                </span>
              </div>

              <h1 className="display mx-auto mt-8 max-w-[960px] animate-fade-in text-[44px] text-ink [animation-delay:80ms] sm:text-[68px] lg:text-[84px]">
                Trade crypto like it&apos;s real.{' '}
                <span className="text-faint">Risk absolutely nothing.</span>
              </h1>

              <p className="mx-auto mt-7 max-w-[620px] animate-fade-in text-[17px] leading-relaxed text-inksoft [animation-delay:160ms] sm:text-[19px]">
                Spot Arena streams live crypto prices into a simple, fast trading app: buy and sell hundreds of coins,
                watch the ones you like and convert in one tap, all with paper money. Learn before it costs you.
              </p>

              <div className="mt-9 flex animate-fade-in flex-col items-center justify-center gap-3 [animation-delay:240ms] sm:flex-row">
                <SplitButton href={SIGN_IN} size="lg"><ChartIcon size={18} /> Start trading free</SplitButton>
                <a href="#how" className="inline-flex items-center gap-2 rounded-xl border border-border bg-panel px-6 py-4 text-base font-semibold text-ink shadow-pill transition hover:bg-panel2">
                  See how it works
                </a>
              </div>
              <p className="mt-5 animate-fade-in text-sm text-muted [animation-delay:300ms]">
                No card. No deposit. Sign in and your paper account is ready.
              </p>
            </div>

            {/* product preview */}
            <Reveal className="relative mx-auto mt-16 max-w-[1080px]">
              <div className="rounded-[30px] bg-frame p-2 shadow-pop sm:p-3">
                <div className="flex overflow-hidden rounded-[24px] bg-surface">
                  <div className="hidden w-[64px] shrink-0 flex-col items-center gap-3 bg-rail py-4 sm:flex">
                    <LogoMark size={34} />
                    <div className="mt-3 space-y-2">
                      {[ChartIcon, LayersIcon, SparkIcon, BotIcon, UsersIcon].map((Icon, i) => (
                        <span key={i} className={`flex h-9 w-9 items-center justify-center rounded-xl ${i === 0 ? 'bg-white text-brand' : 'text-[#a0a0a6]'}`}>
                          <Icon size={16} />
                        </span>
                      ))}
                    </div>
                  </div>
                  <div className="min-w-0 flex-1 p-5 text-left sm:p-7">
                    <div className="flex flex-wrap items-end justify-between gap-6">
                      <div>
                        <div className="eyebrow">Example paper account</div>
                        <div className="display num mt-2 text-[34px] text-ink sm:text-[46px]">{money(STARTING_CASH)}</div>
                        <div className="display text-[22px] text-faint sm:text-[28px]">Ready on sign-in.</div>
                      </div>
                      {btc && (
                        <div className="rounded-2xl bg-panel p-4 shadow-pill">
                          <div className="flex items-center gap-2">
                            <CoinIcon symbol={btc.symbol} size={22} />
                            <span className="text-sm font-semibold text-ink">{btc.name}</span>
                            <span className="eyebrow">live</span>
                          </div>
                          <div className="mt-2 flex items-end gap-4">
                            <span className="num text-2xl font-bold tracking-[-0.03em] text-ink">{money(btc.price, priceDigits(btc.price))}</span>
                            <span className={`num pb-1 text-sm font-bold ${btc.change24h >= 0 ? 'text-up' : 'text-down'}`}>
                              {btc.change24h >= 0 ? '+' : ''}{btc.change24h.toFixed(2)}%
                            </span>
                          </div>
                        </div>
                      )}
                    </div>

                    <div className="mt-6 grid gap-3 md:grid-cols-[minmax(0,1fr)_260px]">
                      <div className="rounded-2xl bg-panel p-4">
                        <div className="flex items-center justify-between">
                          <div className="flex gap-1">
                            <span className="rounded-full bg-ink px-3 py-1 text-xs font-semibold text-panel">Chart</span>
                            <span className="rounded-full px-3 py-1 text-xs font-semibold text-muted">Order book</span>
                          </div>
                          <span className="text-xs font-semibold text-faint">1m</span>
                        </div>
                        <PreviewCandles seed={7} />
                      </div>
                      <div className="rounded-2xl bg-panel p-4">
                        <div className="grid grid-cols-2 gap-1 rounded-xl bg-panel2 p-1 text-center text-xs font-bold">
                          <span className="rounded-lg bg-up py-2 text-white">Buy</span>
                          <span className="py-2 text-muted">Sell</span>
                        </div>
                        <div className="mt-3 rounded-xl border border-border px-3 py-2.5">
                          <div className="text-[11px] text-faint">Amount</div>
                          <div className="num text-lg font-semibold text-ink">0.25 BTC</div>
                        </div>
                        <div className="mt-3 grid grid-cols-4 gap-1">
                          {['25%', '50%', '75%', 'Max'].map((label) => (
                            <span key={label} className="rounded-full border border-border py-1 text-center text-[11px] font-semibold text-muted">{label}</span>
                          ))}
                        </div>
                        <div className="mt-3 flex items-stretch overflow-hidden rounded-xl bg-up text-sm font-bold text-white">
                          <span className="flex-1 py-2.5 text-center">Buy BTC</span>
                          <span className="flex items-center border-l border-dashed border-white/40 px-3"><ArrowRight size={15} /></span>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </Reveal>
          </section>

          {/* ── live markets ───────────────────────────── */}
          <section id="markets" className="scroll-mt-24 py-14">
            <div className="mx-auto mb-6 flex max-w-[1180px] items-end justify-between px-5 xl:px-0">
              <div>
                <SectionLabel index="01">Live markets</SectionLabel>
                <h2 className="display text-[34px] text-ink sm:text-[44px]">
                  Real prices, <span className="text-faint">streamed live.</span>
                </h2>
              </div>
            </div>
            {live ? (
              <div className="group relative overflow-hidden">
                <div className="flex w-max animate-[marquee_45s_linear_infinite] gap-3 px-5 group-hover:[animation-play-state:paused]">
                  {[...tape, ...tape].map((ticker, i) => (
                    <TickerTicket key={`${ticker.symbol}-${i}`} ticker={ticker} points={trail[ticker.symbol] ?? []} />
                  ))}
                </div>
                <div className="pointer-events-none absolute inset-y-0 left-0 w-16 bg-gradient-to-r from-surface to-transparent" />
                <div className="pointer-events-none absolute inset-y-0 right-0 w-16 bg-gradient-to-l from-surface to-transparent" />
              </div>
            ) : (
              <div className="mx-auto max-w-[1180px] px-5">
                <div className="rounded-card border border-dashed border-borderlight p-8 text-center text-sm text-muted">
                  The market feed is warming up. Prices appear here as soon as it connects.
                </div>
              </div>
            )}

            <div className="mx-auto mt-10 grid max-w-[1180px] grid-cols-2 gap-3 px-5 lg:grid-cols-4 xl:px-0">
              {[
                { value: START, label: 'Paper balance', note: `Reset to a fresh ${START} any time` },
                { value: marketCount ? String(marketCount) : '400+', label: 'Live markets', note: 'Every major coin, streamed live' },
                { value: '$0', label: 'Trading fees', note: 'Buy and sell for free' },
                { value: '$3', label: 'Max convert fee', note: '0.5% per conversion, capped' },
              ].map((stat, i) => (
                <Reveal key={stat.label} delay={i * 70}>
                  <div className="panel flex min-h-[140px] flex-col justify-between p-5">
                    <div className="display text-[36px] leading-none text-ink sm:text-[44px]">{stat.value}</div>
                    <div>
                      <div className="text-[14px] font-semibold text-inksoft">{stat.label}</div>
                      <div className="mt-1 text-xs text-faint">{stat.note}</div>
                    </div>
                  </div>
                </Reveal>
              ))}
            </div>
          </section>

          {/* ── how it works ───────────────────────────── */}
          <section id="how" className="scroll-mt-24 px-5 py-16">
            <div className="mx-auto max-w-[1180px]">
              <SectionLabel index="02">How it works</SectionLabel>
              <h2 className="display max-w-3xl text-[34px] text-ink sm:text-[44px]">
                From sign-in to first fill <span className="text-faint">in under a minute.</span>
              </h2>
              <div className="mt-10 grid gap-3 md:grid-cols-3">
                {[
                  { n: '1', title: 'Sign in', body: 'One click with your account. No card, no KYC, no deposit.' },
                  { n: '2', title: `Get ${START}`, body: 'Your paper account is funded instantly, ready to trade.' },
                  { n: '3', title: 'Trade the live market', body: 'Orders fill at real market prices. No trading fees.' },
                ].map((step, i) => (
                  <Reveal key={step.n} delay={i * 90}>
                    <div className="panel relative h-full overflow-hidden p-6">
                      <span className="display absolute -right-2 -top-6 text-[120px] text-panel2">{step.n}</span>
                      <div className="relative">
                        <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-ink text-sm font-bold text-panel">{step.n}</span>
                        <h3 className="mt-8 text-xl font-bold tracking-[-0.02em] text-ink">{step.title}</h3>
                        <p className="mt-2 text-[15px] leading-relaxed text-muted">{step.body}</p>
                      </div>
                    </div>
                  </Reveal>
                ))}
              </div>
            </div>
          </section>

          {/* ── features ───────────────────────────────── */}
          <section id="features" className="scroll-mt-24 px-5 py-16">
            <div className="mx-auto max-w-[1180px]">
              <SectionLabel index="03">Everything on one desk</SectionLabel>
              <h2 className="display max-w-3xl text-[34px] text-ink sm:text-[44px]">
                A real trading desk. <span className="text-faint">Minus the real losses.</span>
              </h2>

              <div className="mt-10 grid gap-3 md:grid-cols-6">
                <Reveal className="md:col-span-4">
                  <div className="relative h-full overflow-hidden rounded-card bg-ink p-7 text-panel">
                    <div className="pointer-events-none absolute -right-10 -top-10 h-56 w-56 rounded-full bg-brand/40 blur-3xl" />
                    <div className="relative">
                      <ChartIcon size={22} />
                      <h3 className="mt-6 text-2xl font-bold tracking-[-0.03em]">Buy and sell, simply</h3>
                      <p className="mt-2 max-w-md text-[15px] leading-relaxed opacity-70">
                        Pick a coin, type an amount in dollars and tap Buy. Use limit and stop orders when you want to
                        set your own price. No trading fees, ever.
                      </p>
                      <div className="mt-6 flex flex-wrap gap-2">
                        {['Market', 'Limit', 'Stop', 'Amounts in $', 'No fees'].map((t) => (
                          <span key={t} className="rounded-full border border-panel/20 px-3 py-1 text-xs font-semibold">{t}</span>
                        ))}
                      </div>
                    </div>
                  </div>
                </Reveal>
                <FeatureCard className="md:col-span-2" icon={<StarIcon size={22} />} title="Watchlist" body="Star the coins you follow. Live prices with one-tap Buy and Sell, synced to your account." delay={60} />
                <FeatureCard className="md:col-span-2" icon={<ConvertIcon size={22} />} title="Instant convert" body="Swap one coin for another at the live rate. 0.5% fee, never more than $3." delay={0} />
                <FeatureCard className="md:col-span-2" icon={<SparkIcon size={22} />} title="Real analytics" body="Return, drawdown, win rate, a daily profit calendar and CSV exports." delay={60} />
                {SOCIAL_ENABLED ? (
                  <>
                    <FeatureCard className="md:col-span-2" icon={<TrophyIcon size={22} />} title="Leaderboard" body="Ranked by return, not by balance. Climb the board and build a daily streak." delay={120} />
                    <FeatureCard className="md:col-span-3" icon={<UsersIcon size={22} />} title="Trade with friends" body="Add friends, send paper crypto, set price alerts and copy the traders you trust." delay={0} />
                  </>
                ) : (
                  <>
                    <FeatureCard className="md:col-span-2" icon={<QuestIcon size={22} />} title="Daily quests" body="Finish small goals to win free BTC, ETH, SOL and more, and build a daily streak." delay={120} />
                    <FeatureCard className="md:col-span-3" icon={<BellIcon size={22} />} title="Price alerts" body="Get notified when a coin crosses your price or moves by a percentage." delay={0} />
                  </>
                )}
                <FeatureCard className="md:col-span-3" icon={<LayersIcon size={22} />} title="Make it yours" body={SOCIAL_ENABLED ? 'Pick a username and a pixel-buddy avatar, write a bio and choose who sees your profile.' : 'Pick a username and a pixel-buddy avatar and write a bio.'} delay={60} />
              </div>
            </div>
          </section>

          {/* ── ticket CTA ─────────────────────────────── */}
          <section className="px-5 py-16">
            <Reveal className="mx-auto max-w-[1080px]">
              <div style={{ ['--stub' as string]: '150px', ['--notch' as string]: '14px' }} className="ticket relative flex min-h-[300px] overflow-hidden rounded-[26px] bg-rail text-white">
                <div className="pointer-events-none absolute -left-20 bottom-0 h-72 w-72 rounded-full bg-brand/30 blur-3xl" />
                <div className="relative flex flex-1 flex-col justify-between p-7 sm:p-10">
                  <div>
                    <div className="eyebrow text-white/50">Spot Arena presents</div>
                    <h2 className="mt-4 font-display text-[40px] font-extrabold uppercase leading-[0.92] tracking-[-0.04em] sm:text-[64px]">
                      Your {START}<br />paper account
                    </h2>
                    <p className="mt-4 max-w-md text-[15px] text-white/60">Live markets, zero risk. Make your first trade in the next minute.</p>
                  </div>
                  <div className="mt-8">
                    <SplitButton href={SIGN_IN}>Claim your account</SplitButton>
                  </div>
                </div>
                <span className="ticket-tear border-white/25" />
                <div className="relative hidden w-[150px] flex-col items-center justify-between py-8 sm:flex">
                  <span className="font-display text-[34px] font-extrabold uppercase tracking-[-0.03em] [writing-mode:vertical-rl]">Admit one</span>
                  <span className="text-xs font-semibold tracking-[0.2em] text-white/50">NO. 01</span>
                  <Barcode />
                </div>
              </div>
            </Reveal>
          </section>

          {/* ── FAQ ────────────────────────────────────── */}
          <section id="faq" className="scroll-mt-24 px-5 py-16">
            <div className="mx-auto grid max-w-[1180px] gap-10 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.4fr)]">
              <div>
                <SectionLabel index="04">FAQ</SectionLabel>
                <h2 className="display text-[34px] text-ink sm:text-[44px]">
                  Questions, <span className="text-faint">answered.</span>
                </h2>
                <p className="mt-4 text-[15px] text-muted">Still curious? Sign in and poke around. Nothing you do costs a cent.</p>
              </div>
              <div className="space-y-2">
                {FAQ.map((item) => (
                  <details key={item.q} className="group panel overflow-hidden [&_summary::-webkit-details-marker]:hidden">
                    <summary className="flex cursor-pointer list-none items-center justify-between gap-4 px-6 py-5 text-[16px] font-semibold text-ink">
                      {item.q}
                      <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-panel2 text-muted transition group-open:rotate-45 group-open:bg-ink group-open:text-panel">
                        <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" aria-hidden><path d="M12 5v14M5 12h14" /></svg>
                      </span>
                    </summary>
                    <p className="-mt-1 px-6 pb-5 text-[15px] leading-relaxed text-muted">{item.a}</p>
                  </details>
                ))}
              </div>
            </div>
          </section>
        </main>

        {/* ── footer ─────────────────────────────────── */}
        <footer className="mx-3 mb-3 mt-10 rounded-card bg-rail px-6 py-10 text-[#a0a0a6] sm:mx-4 sm:mb-4 sm:px-10">
          <div className="mx-auto flex max-w-[1180px] flex-col gap-8 md:flex-row md:items-end md:justify-between">
            <div>
              <div className="flex items-center gap-2.5">
                <LogoMark size={36} mood="excited" />
                <span className="font-display text-[20px] font-extrabold uppercase tracking-[-0.04em] text-white">Spot Arena</span>
              </div>
              <p className="mt-4 max-w-sm text-sm">Live crypto prices. Paper money. Real practice. Simulated trading only: no real funds are ever involved.</p>
            </div>
            <div className="flex flex-wrap gap-x-6 gap-y-2 text-sm">
              {NAV_LINKS.map((link) => <a key={link.href} href={link.href} className="hover:text-white">{link.label}</a>)}
              <a href={SIGN_IN} className="font-semibold text-white hover:opacity-80">Log in</a>
            </div>
          </div>
          <div className="mx-auto mt-10 flex max-w-[1180px] flex-wrap justify-between gap-2 border-t border-white/10 pt-6 text-xs text-[#5e5e64]">
            <span>© {new Date().getFullYear()} Spot Arena</span>
            <span>Not investment advice. Charts by <a href="https://www.tradingview.com/" target="_blank" rel="noreferrer" className="underline-offset-2 hover:underline">TradingView Lightweight Charts™</a>.</span>
          </div>
        </footer>
      </div>
    </div>
  );
}

const FAQ = [
  { q: 'Is any real money involved?', a: 'No. Every balance, trade and payout on Spot Arena is simulated. You cannot deposit or withdraw real funds.' },
  { q: 'Where do the prices come from?', a: 'Prices stream live from major crypto exchanges, so your trades fill at real market prices.' },
  { q: 'Are there any fees?', a: 'Buying and selling is free. Converting one coin to another costs 0.5% of the amount, and never more than $3.' },
  { q: 'What happens if I blow up my account?', a: `Reset it. One click puts you back at a fresh ${START} so you can try a new approach.` },
  { q: 'Do I need to install anything?', a: 'No. Spot Arena runs in the browser and can be installed as an app on your phone or desktop if you like.' },
];

function FeatureCard({ icon, title, body, className = '', delay = 0 }: {
  icon: ReactNode; title: string; body: string; className?: string; delay?: number;
}) {
  return (
    <Reveal className={className} delay={delay}>
      <div className="panel h-full p-7 transition hover:-translate-y-0.5 hover:shadow-pop">
        <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-panel2 text-ink">{icon}</span>
        <h3 className="mt-6 text-xl font-bold tracking-[-0.02em] text-ink">{title}</h3>
        <p className="mt-2 text-[15px] leading-relaxed text-muted">{body}</p>
      </div>
    </Reveal>
  );
}

function Barcode() {
  const bars = [3, 1, 2, 1, 1, 3, 1, 2, 2, 1, 3, 1, 1, 2, 1, 3, 2, 1, 1, 2];
  return (
    <div className="flex h-10 items-stretch gap-[2px]" aria-hidden>
      {bars.map((w, i) => <span key={i} className="bg-white" style={{ width: w }} />)}
    </div>
  );
}

/** Decorative candle illustration for the product preview (deterministic, not market data). */
function PreviewCandles({ seed }: { seed: number }) {
  let s = (seed % 2147483646) + 1;
  const rnd = () => (s = (s * 16807) % 2147483647) / 2147483647;
  const candles: { o: number; c: number; h: number; l: number }[] = [];
  let price = 50;
  for (let i = 0; i < 46; i++) {
    const o = price;
    price = Math.max(10, price + (rnd() - 0.42) * 4);
    candles.push({ o, c: price, h: Math.max(o, price) + rnd() * 1.6, l: Math.min(o, price) - rnd() * 1.6 });
  }
  const W = 560, H = 170, step = W / candles.length;
  const lo = Math.min(...candles.map((k) => k.l));
  const hi = Math.max(...candles.map((k) => k.h));
  const y = (v: number) => H - 6 - ((v - lo) / (hi - lo || 1)) * (H - 12);
  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="mt-4 h-[170px] w-full" preserveAspectRatio="none" aria-hidden>
      {[0.25, 0.5, 0.75].map((f) => <line key={f} x1="0" x2={W} y1={H * f} y2={H * f} style={{ stroke: 'rgb(var(--border))' }} />)}
      {candles.map((k, i) => {
        const up = k.c >= k.o;
        const color = up ? 'rgb(var(--up))' : 'rgb(var(--down))';
        const x = i * step + step / 2;
        return (
          <g key={i}>
            <line x1={x} x2={x} y1={y(k.h)} y2={y(k.l)} style={{ stroke: color }} strokeWidth="1.2" />
            <rect x={x - step * 0.32} width={step * 0.64} y={y(Math.max(k.o, k.c))} height={Math.max(1.5, Math.abs(y(k.o) - y(k.c)))} rx="1" style={{ fill: color }} />
          </g>
        );
      })}
    </svg>
  );
}
