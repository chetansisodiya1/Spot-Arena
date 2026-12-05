'use client';

import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import dynamic from 'next/dynamic';
import { createPortal } from 'react-dom';
import { useDashboard } from '@/hooks/useDashboard';
import { useSessionRenewal } from '@/hooks/useSessionRenewal';
import { SYMBOLS, SYMBOL_NAMES, useMarketSymbols, usePriceStore } from '@/store/prices';
import { useWatchlist } from '@/store/watchlist';
import { applyTheme } from '@/lib/theme';
import { VIEW_LABEL, enabledViews, viewFromPath, type View } from '@/lib/routes';
import { ALERT_TABS, SOCIAL_TABS } from '@/lib/hub-tabs';
import Header from './Header';
import Sidebar from './Sidebar';
import TickerStrip from './TickerStrip';
import PriceChart from './PriceChart';
import OrderTicket from './OrderTicket';
import TradeActivity from './TradeActivity';
import Toasts from './Toast';
import CommandPalette, { openPalette, type PaletteItem } from './CommandPalette';
import PageHeading, { HeadingChip } from './PageHeading';
import { CloseIcon, LogoMark } from './Icons';
import MobileTabBar, { TAB_BAR_HEIGHT } from './MobileTabBar';
import CoinIcon from './CoinIcon';
import { money, priceDigits } from '@/lib/format';
import { useTicker } from '@/store/prices';

/** Below lg the sidebar becomes a bottom tab bar and the order form a bottom sheet. */
const isPhoneLayout = () => typeof window !== 'undefined' && window.matchMedia('(max-width: 1023.98px)').matches;

/** Each page's panel is its own chunk: opening Trade doesn't download Leaderboard, Profile, etc. */
function PanelSkeleton() {
  return <div className="panel h-72 animate-pulse" aria-busy="true" />;
}
const TradeHistory = dynamic(() => import('./TradeHistory'), { loading: PanelSkeleton });
const SocialHub = dynamic(() => import('./SocialHub'), { loading: PanelSkeleton });
const TopupPanel = dynamic(() => import('./TopupPanel'), { loading: PanelSkeleton });
const InsightsPanel = dynamic(() => import('./InsightsPanel'), { loading: PanelSkeleton });
const MarketsPanel = dynamic(() => import('./MarketsPanel'), { loading: PanelSkeleton });
const WatchlistPanel = dynamic(() => import('./WatchlistPanel'), { loading: PanelSkeleton });
const ConvertPanel = dynamic(() => import('./ConvertPanel'), { loading: PanelSkeleton });
const PortfolioOverview = dynamic(() => import('./PortfolioOverview'), { loading: PanelSkeleton });
const LeaderboardPanel = dynamic(() => import('./LeaderboardPanel'), { loading: PanelSkeleton });
const ProfilePanel = dynamic(() => import('./ProfilePanel'), { loading: PanelSkeleton });
const UsernameGate = dynamic(() => import('./UsernameGate'), { loading: PanelSkeleton });
const QuestsPanel = dynamic(() => import('./QuestsPanel'), { loading: PanelSkeleton });

/** Two-tone page headlines: statement in ink, payoff in grey. */
const HEADINGS: Record<Exclude<View, 'trade'>, { title: string; subtitle: string; lead: string }> = {
  markets: { title: 'Every market,', subtitle: 'streaming live.', lead: 'Hundreds of crypto pairs with live prices. Star the ones you care about to add them to your watchlist.' },
  watchlist: { title: 'Your watchlist,', subtitle: 'one tap from a trade.', lead: 'The coins you follow, with live prices and quick Buy and Sell.' },
  quests: { title: 'Daily quests,', subtitle: 'free cash every day.', lead: 'Finish small goals and claim paper cash. New quests every day at 00:00 UTC.' },
  convert: { title: 'Convert', subtitle: 'in one step.', lead: 'Swap any asset for another at the live market rate. Fee: 0.5%, never more than $3.' },
  portfolio: { title: 'Your portfolio,', subtitle: 'at a glance.', lead: 'What you own, what it’s worth now, and how you’re doing.' },
  history: { title: 'Every trade,', subtitle: 'on the record.', lead: 'A complete log of your buys and sells.' },
  insights: { title: 'How you trade,', subtitle: 'in numbers.', lead: 'Returns, drawdown and win rate from your trades.' },
  wallet: { title: 'Top up', subtitle: 'your paper balance.', lead: 'Buy more paper cash to keep trading: every $1 adds $100. Paper cash is for practice only and has no cash value.' },
  alerts: { title: 'Price alerts,', subtitle: 'and badges.', lead: 'Get notified when a coin crosses a price or moves by a percentage, and track the badges you’ve earned.' },
  friends: { title: 'Trade', subtitle: 'together.', lead: 'Friends, transfers, community activity and copy trading in one place.' },
  leaderboard: { title: 'Climb', subtitle: 'the board.', lead: 'Live rankings by profit, return, cash or how much of a coin people hold. Join to see where you stand.' },
  profile: { title: 'Your profile,', subtitle: 'your way.', lead: 'Your name, avatar and app preferences.' },
};

/** The app shell. Lives in the (app) layout so state and the live feed persist across route changes;
 *  the active section comes from the URL (/trade, /watchlist, …). */
export default function Dashboard({ children }: { children?: ReactNode }) {
  const vm = useDashboard();
  useSessionRenewal();
  const router = useRouter();
  const pathname = usePathname();
  const view = viewFromPath(pathname);
  const [menuOpen, setMenuOpen] = useState(false);
  /** Phone layout: the order form is a bottom sheet, open only while placing an order. */
  const [ticketOpen, setTicketOpen] = useState(false);
  const loadWatchlist = useWatchlist((s) => s.load);

  useEffect(() => { void loadWatchlist(); }, [loadWatchlist]);

  // Heavier data (analytics, social lists, payments) loads the first time a page needs it.
  const { ensureExtras } = vm;
  useEffect(() => {
    if (view === 'insights' || view === 'friends' || view === 'alerts' || view === 'wallet' || view === 'portfolio') void ensureExtras();
  }, [view, ensureExtras]);

  const navigate = useCallback((next: View) => router.push(`/${next}`), [router]);
  const { setSelected, setSide, refresh } = vm;

  const focusTicket = useCallback(() => {
    if (isPhoneLayout()) {
      setTicketOpen(true);
      return;
    }
    setTimeout(() => {
      document.getElementById('trade')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      document.getElementById('order-amount')?.focus({ preventScroll: true });
    }, 250);
  }, []);

  /** Open the order form for a coin, optionally preset to Buy or Sell. URL: /trade?symbol=SOL&side=sell */
  const openTrade = useCallback((symbol: string, side?: 'buy' | 'sell') => {
    setSelected(symbol);
    if (side) setSide(side);
    router.push(`/trade?symbol=${encodeURIComponent(symbol)}${side ? `&side=${side}` : ''}`);
    focusTicket();
  }, [router, setSelected, setSide, focusTicket]);

  const selectMarket = useCallback((symbol: string) => {
    setSelected(symbol);
    router.replace(`/trade?symbol=${encodeURIComponent(symbol)}`, { scroll: false });
  }, [router, setSelected]);

  useEffect(() => {
    if (view !== 'trade') return;
    const params = new URLSearchParams(window.location.search);
    const symbol = params.get('symbol')?.toUpperCase();
    const side = params.get('side');
    if (symbol && symbol !== vm.selected) setSelected(symbol);
    if (side === 'buy' || side === 'sell') setSide(side);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pathname, view]);

  // The sheet belongs to the Trade page; leaving it (or growing past the phone layout) closes it.
  useEffect(() => { if (view !== 'trade') setTicketOpen(false); }, [view]);
  useEffect(() => {
    if (!ticketOpen) return;
    const wide = window.matchMedia('(min-width: 1024px)');
    const onWide = () => { if (wide.matches) setTicketOpen(false); };
    const onKey = (event: KeyboardEvent) => { if (event.key === 'Escape') setTicketOpen(false); };
    wide.addEventListener('change', onWide);
    window.addEventListener('keydown', onKey);
    // Keep the page behind the sheet from scrolling.
    const { overflow } = document.body.style;
    document.body.style.overflow = 'hidden';
    return () => {
      wide.removeEventListener('change', onWide);
      window.removeEventListener('keydown', onKey);
      document.body.style.overflow = overflow;
    };
  }, [ticketOpen]);

  const marketSymbols = useMarketSymbols();
  const paletteItems = useMemo<PaletteItem[]>(() => {
    const { tickers } = usePriceStore.getState();
    const markets = marketSymbols.length ? marketSymbols : [...SYMBOLS];
    return [
      ...enabledViews().map((id) => ({ id: `nav-${id}`, label: VIEW_LABEL[id], group: 'Go to', run: () => navigate(id) })),
      ...markets.map((symbol) => ({
        id: `mkt-${symbol}`,
        label: `${symbol} · ${tickers[symbol]?.name ?? SYMBOL_NAMES[symbol] ?? symbol}`,
        group: 'Coins',
        run: () => openTrade(symbol),
      })),
      { id: 'act-theme', label: 'Toggle light / dark', group: 'Actions', run: () => applyTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark') },
      { id: 'act-refresh', label: 'Refresh balances', group: 'Actions', run: () => void refresh() },
    ];
  }, [marketSymbols, refresh, navigate, openTrade]);

  // Session ended (API returned 401): go through sign-in and come back to this page.
  useEffect(() => {
    if (vm.sessionError) window.location.assign(`/api/auth/login?next=${encodeURIComponent(`${pathname ?? '/trade'}${window.location.search}`)}`);
  }, [vm.sessionError, pathname]);

  if (vm.sessionError) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-frame">
        <div className="flex flex-col items-center gap-4 text-sm text-muted">
          <LogoMark size={48} />
          Signing you back in…
        </div>
      </main>
    );
  }

  if (!vm.profileReady) {
    return (
      <main className="flex min-h-screen items-center justify-center bg-frame" aria-busy="true">
        <LogoMark size={48} />
      </main>
    );
  }

  if (vm.profile?.needsUsername) {
    return <UsernameGate profile={vm.profile} updateProfile={vm.updateProfile} />;
  }

  const unread = vm.notifications.filter((n) => !n.read).length;
  const claimableQuests = vm.quests?.quests.filter((q) => q.completed && !q.claimed).length ?? 0;

  // Alerts is the only section under More with a badge.
  const moreBadge = unread;

  return (
    <div
      className="min-h-screen pb-[calc(var(--tabbar)+env(safe-area-inset-bottom))] lg:pb-0 lg:pl-[264px]"
      style={{ ['--tabbar' as string]: `${TAB_BAR_HEIGHT + (view === 'trade' ? 76 : 0)}px` }}
    >
      <Sidebar
        view={view}
        badges={{ alerts: unread, quests: claimableQuests }}
        profile={vm.profile}
        open={menuOpen}
        onClose={() => setMenuOpen(false)}
      />

      <div className="sm:p-3.5 lg:pl-0">
        <div className="min-h-[calc(100vh-28px)] overflow-x-clip bg-surface px-4 pb-10 sm:rounded-canvas sm:px-6 lg:px-10">
          <Header
            status={vm.status}
            section={VIEW_LABEL[view]}
            portfolio={vm.portfolio}
            profile={vm.profile}
            streak={vm.streak}
            claimable={claimableQuests}
            onOpenPalette={openPalette}
          />

          <main key={view} className="page mx-auto grid max-w-[1320px] animate-fade-in grid-cols-[minmax(0,1fr)] gap-6 pt-2 sm:gap-10">
            {view === 'trade' ? (
              <>
                <TickerStrip selected={vm.selected} setSelected={selectMarket} />
                <section id="trade" className="grid scroll-mt-20 grid-cols-[minmax(0,1fr)] items-start gap-4 xl:grid-cols-[minmax(0,1fr)_380px]">
                  <PriceChart selected={vm.selected} />
                  {/* One order form: inline from lg up; on phones it moves into the bottom sheet below. */}
                  <div className="hidden lg:block">
                    {!ticketOpen && <OrderTicket {...vm} onPlaced={() => setTicketOpen(false)} />}
                  </div>
                </section>
                {ticketOpen && (
                  <OrderSheet label={`${vm.side === 'buy' ? 'Buy' : 'Sell'} ${vm.selected}`} onClose={() => setTicketOpen(false)}>
                    <OrderTicket {...vm} onPlaced={() => setTicketOpen(false)} />
                  </OrderSheet>
                )}
                <TradeActivity {...vm} onTrade={openTrade} />
              </>
            ) : (
              <>
                <PageHeading
                  chip={<HeadingChip>{VIEW_LABEL[view]}</HeadingChip>}
                  title={HEADINGS[view].title}
                  subtitle={HEADINGS[view].subtitle}
                  lead={HEADINGS[view].lead}
                />
                <div>
                  {view === 'markets' && <MarketsPanel onOpen={openTrade} />}
                  {view === 'watchlist' && <WatchlistPanel onTrade={openTrade} />}
                  {view === 'convert' && <ConvertPanel portfolio={vm.portfolio} onConverted={async () => { await Promise.all([refresh(), vm.loadQuests()]); }} notify={vm.notify} />}
                  {view === 'quests' && <QuestsPanel {...vm} />}
                  {view === 'portfolio' && (
                    <PortfolioOverview
                      portfolio={vm.portfolio}
                      confirmReset={vm.confirmReset}
                      setConfirmReset={vm.setConfirmReset}
                      busy={vm.busy}
                      onReset={() => void vm.resetAccount()}
                      onSell={(holding) => void vm.sellHolding(holding)}
                      onTrade={openTrade}
                    />
                  )}
                  {view === 'history' && <TradeHistory history={vm.history} />}
                  {view === 'insights' && <InsightsPanel {...vm} />}
                  {view === 'wallet' && <TopupPanel {...vm} />}
                  {view === 'alerts' && <SocialHub {...vm} tabs={ALERT_TABS} />}
                  {view === 'friends' && <SocialHub {...vm} tabs={SOCIAL_TABS} />}
                  {view === 'leaderboard' && <LeaderboardPanel {...vm} />}
                  {view === 'profile' && <ProfilePanel {...vm} />}
                </div>
              </>
            )}

            <footer className="flex flex-wrap justify-between gap-2 border-t border-border pt-6 text-[12.5px] text-faint">
              <span>PaperMarket · simulated trading with paper money</span>
              <span>Live market prices</span>
            </footer>
          </main>
        </div>
      </div>

      {view === 'trade' && !ticketOpen && (
        <MobileTradeBar
          symbol={vm.selected}
          onBuy={() => { setSide('buy'); vm.setError(null); setTicketOpen(true); }}
          onSell={() => { setSide('sell'); vm.setError(null); setTicketOpen(true); }}
        />
      )}
      <MobileTabBar
        view={view}
        badges={{ quests: claimableQuests }}
        moreBadge={moreBadge}
        onMore={() => setMenuOpen(true)}
      />

      {children}
      <Toasts messages={vm.toasts} onDismiss={(id) => vm.setToasts((current) => current.filter((t) => t.id !== id))} />
      <CommandPalette items={paletteItems} />
    </div>
  );
}

/** Phone Trade page: live price plus Buy and Sell, pinned above the tab bar. */
function MobileTradeBar({ symbol, onBuy, onSell }: { symbol: string; onBuy: () => void; onSell: () => void }) {
  const ticker = useTicker(symbol);
  const up = (ticker?.change24h ?? 0) >= 0;
  return (
    <div
      className="fixed inset-x-0 z-30 border-t border-border bg-surface px-4 py-3 lg:hidden"
      style={{ bottom: `calc(${TAB_BAR_HEIGHT}px + env(safe-area-inset-bottom))` }}
    >
      <div className="mx-auto flex max-w-lg items-center gap-3">
        <div className="flex min-w-0 flex-1 items-center gap-2.5">
          <CoinIcon symbol={symbol} size={30} />
          <div className="min-w-0 leading-tight">
            <div className="text-sm font-bold text-ink">{symbol}</div>
            <div className="num truncate text-xs">
              <span className="text-inksoft">{ticker ? money(ticker.price, priceDigits(ticker.price)) : '—'}</span>
              {ticker && <span className={`ml-1.5 font-semibold ${up ? 'text-up' : 'text-down'}`}>{up ? '+' : ''}{ticker.change24h.toFixed(2)}%</span>}
            </div>
          </div>
        </div>
        <button onClick={onBuy} className="h-11 w-[84px] rounded-xl bg-up text-[15px] font-bold text-white shadow-up transition active:scale-95">Buy</button>
        <button onClick={onSell} className="h-11 w-[84px] rounded-xl bg-down text-[15px] font-bold text-white shadow-down transition active:scale-95">Sell</button>
      </div>
    </div>
  );
}

/**
 * Phone order form as a bottom sheet. Portaled to <body>: the page content animates with a
 * transform, which would otherwise trap position:fixed inside it (and under the tab bar).
 */
function OrderSheet({ label, onClose, children }: { label: string; onClose: () => void; children: ReactNode }) {
  return createPortal(
    <div className="fixed inset-0 z-50 lg:hidden">
      <div className="absolute inset-0 animate-fade-in bg-black/40 backdrop-blur-[2px]" onClick={onClose} aria-hidden />
      <div
        role="dialog"
        aria-modal="true"
        aria-label={label}
        className="absolute inset-x-0 bottom-0 max-h-[92dvh] animate-sheet-in overflow-y-auto overscroll-contain rounded-t-[28px] bg-panel pb-[env(safe-area-inset-bottom)] shadow-pop"
      >
        <div className="sticky top-0 z-10 flex justify-center bg-panel pb-1 pt-3">
          <span className="h-1.5 w-10 rounded-full bg-borderlight" aria-hidden />
          <button onClick={onClose} className="icon-btn absolute right-3 top-2" aria-label="Close order form">
            <CloseIcon size={18} />
          </button>
        </div>
        {/* The ticket is a card on desktop; inside the sheet the sheet itself is the card. */}
        <div className="[&>.panel]:rounded-none [&>.panel]:border-0 [&>.panel]:shadow-none">{children}</div>
      </div>
    </div>,
    document.body,
  );
}
