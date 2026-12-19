'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import type {
  AccountView,
  QuestClaimView,
  ActivityView,
  AlertView,
  BadgeView,
  CopyRelationshipView,
  DepthView,
  Direction,
  LeaderboardEntryView,
  StreakView,
  TaxLotView,
  TransferView,
  FeedStatus,
  FillReceipt,
  FriendView,
  NotificationView,
  FillView,
  OpenOrderView,
  OrderType,
  PerformanceView,
  PortfolioView,
  PositionView,
  ProfileView,
  QuestBoardView,
  Ticker,
  TradeView,
} from '@spotarena/shared';
import { usePriceStore, type StreamBatch } from '@/store/prices';
import type { ToastMessage } from '@/components/Toast';
import { money, priceDigits, qty } from '@/lib/format';
import { STARTING_CASH } from '@spotarena/shared';
import { SOCIAL_ENABLED, marketStreamUrl } from '@/lib/features';

/** Social endpoints 404 while the feature is off; skip the request and report "not ok". */
function socialFetch(path: string): Promise<Response> {
  return SOCIAL_ENABLED ? apiFetch(path) : Promise.resolve(new Response(null, { status: 404 }));
}

export { SYMBOLS } from '@/store/prices';

/** fetch with the anti-CSRF header the web proxy requires on writes. */
export const apiFetch: typeof globalThis.fetch = (input, init = {}) =>
  globalThis.fetch(input, {
    ...init,
    headers: { 'X-Requested-With': 'XMLHttpRequest', ...(init.headers ?? {}) },
  });

export function useDashboard() {
  const [portfolio, setPortfolio] = useState<PortfolioView | null>(null);
  const [history, setHistory] = useState<FillView[]>([]);
  const [openOrders, setOpenOrders] = useState<OpenOrderView[]>([]);
  const [streak, setStreak] = useState<StreakView | null>(null);
  const [leaderboard, setLeaderboard] = useState<LeaderboardEntryView[]>([]);
  const [equityHistory, setEquityHistory] = useState<{ capturedAt: string; equity: number }[]>([]);
  const [friends, setFriends] = useState<FriendView[]>([]);
  const [transfers, setTransfers] = useState<TransferView[]>([]);
  const [performance, setPerformance] = useState<PerformanceView | null>(null);
  const [taxLots, setTaxLots] = useState<TaxLotView[]>([]);
  const [dailyStats, setDailyStats] = useState<{ date: string; pnl: number; trades: number }[]>([]);
  const [alerts, setAlerts] = useState<AlertView[]>([]);
  const [notifications, setNotifications] = useState<NotificationView[]>([]);
  const [activity, setActivity] = useState<ActivityView[]>([]);
  const [copyRelationships, setCopyRelationships] = useState<CopyRelationshipView[]>([]);
  const [badges, setBadges] = useState<BadgeView[]>([]);
  const [selected, setSelected] = useState('BTC');
  /** Spot only: you buy coins with cash and sell coins back to cash. */
  const [side, setSide] = useState<'buy' | 'sell'>('buy');
  const [profile, setProfile] = useState<ProfileView | null>(null);
  /** True once the first profile request finished (ok or not), so the shell knows whether to show onboarding. */
  const [profileReady, setProfileReady] = useState(false);
  const [quests, setQuests] = useState<QuestBoardView | null>(null);
  const [advanced, setAdvanced] = useState(false);
  const [orderType, setOrderType] = useState<OrderType>('MARKET');
  const [limitPrice, setLimitPrice] = useState('');
  const [stopPrice, setStopPrice] = useState('');
  const [amount, setAmount] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sessionError, setSessionError] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const [confirmReset, setConfirmReset] = useState(false);

  // The app shell subscribes to feed status only. Prices, depth and trades are read by the
  // components that display them (order ticket, chart, ticker strip, order book), so stream
  // traffic never re-renders the whole app.
  const status = usePriceStore((s) => s.status);
  const applyBatch = usePriceStore((s) => s.applyBatch);
  const setStatus = usePriceStore((s) => s.setStatus);
  const setAll = usePriceStore((s) => s.setAll);

  const notify = useCallback((kind: ToastMessage['kind'], title: string, detail?: string) => {
    const id = Date.now() + Math.random();
    setToasts((current) => [...current, { id, kind, title, detail }]);
    setTimeout(() => setToasts((current) => current.filter((t) => t.id !== id)), 4500);
  }, []);

  const refresh = useCallback(async () => {
    const response = await apiFetch('/api/proxy/api/v1/account');
    if (response.status === 401) {
      setSessionError(true);
      return;
    }
    if (!response.ok) return;
    const account = (await response.json()) as AccountView;
    setPortfolio(account.portfolio);
    setHistory(account.history.items ?? []);
    setOpenOrders(account.openOrders);
  }, []);

  const loadProfile = useCallback(async () => {
    try {
      const response = await apiFetch('/api/proxy/api/v1/users/profile');
      if (response.status === 401) setSessionError(true);
      else if (response.ok) setProfile(await response.json());
    } catch {
      /* the app still works without a profile */
    } finally {
      setProfileReady(true);
    }
  }, []);

  const loadQuests = useCallback(async () => {
    try {
      const response = await apiFetch('/api/proxy/api/v1/quests');
      if (response.ok) setQuests(await response.json());
    } catch {
      /* quests are optional */
    }
  }, []);

  /** Needed on every page (header streak, sidebar badges, friend buttons). */
  const loadCore = useCallback(async () => {
    const [streakResponse, friendsResponse, notificationsResponse] = await Promise.all([
      apiFetch('/api/proxy/api/v1/streak'),
      socialFetch('/api/proxy/api/v1/social/friends'),
      apiFetch('/api/proxy/api/v1/engagement/notifications'),
    ]);
    if (streakResponse.ok) setStreak(await streakResponse.json());
    if (friendsResponse.ok) setFriends(await friendsResponse.json());
    if (notificationsResponse.ok) {
      const body = await notificationsResponse.json() as { items?: NotificationView[] } | NotificationView[];
      setNotifications(Array.isArray(body) ? body : (body.items ?? []));
    }
  }, []);

  /** Only needed by Insights, Friends, Wallet and Portfolio; loaded the first time one is opened. */
  const extrasLoaded = useRef(false);
  const loadExtras = useCallback(async () => {
    extrasLoaded.current = true;
    const [leaderboardResponse, equityResponse, transfersResponse, performanceResponse, taxLotsResponse, dailyResponse, alertsResponse, activityResponse, copyResponse, badgesResponse] = await Promise.all([
      socialFetch('/api/proxy/api/v1/leaderboard'),
      apiFetch('/api/proxy/api/v1/analytics/equity'),
      socialFetch('/api/proxy/api/v1/social/transfers'),
      apiFetch('/api/proxy/api/v1/analytics/performance'),
      apiFetch('/api/proxy/api/v1/analytics/tax-lots'),
      apiFetch('/api/proxy/api/v1/analytics/daily'),
      apiFetch('/api/proxy/api/v1/engagement/alerts'),
      socialFetch('/api/proxy/api/v1/engagement/activity'),
      socialFetch('/api/proxy/api/v1/engagement/copy'),
      apiFetch('/api/proxy/api/v1/engagement/badges'),
    ]);
    if (leaderboardResponse.ok) setLeaderboard(await leaderboardResponse.json());
    if (equityResponse.ok) setEquityHistory(await equityResponse.json());
    if (transfersResponse.ok) setTransfers(await transfersResponse.json());
    if (performanceResponse.ok) setPerformance(await performanceResponse.json());
    if (taxLotsResponse.ok) setTaxLots(await taxLotsResponse.json());
    if (dailyResponse.ok) setDailyStats(await dailyResponse.json());
    if (alertsResponse.ok) setAlerts(await alertsResponse.json());
    if (activityResponse.ok) setActivity(await activityResponse.json());
    if (copyResponse.ok) setCopyRelationships(await copyResponse.json());
    if (badgesResponse.ok) setBadges(await badgesResponse.json());
  }, []);

  /** Load extras once (no-op afterwards); `force` refreshes them, e.g. after a social action. */
  const ensureExtras = useCallback(async (force = false) => {
    if (force || !extrasLoaded.current) await loadExtras();
  }, [loadExtras]);

  /** Everything (used after social/wallet actions that change many lists). */
  const loadInsights = useCallback(async () => {
    await Promise.all([loadCore(), extrasLoaded.current ? loadExtras() : Promise.resolve()]);
  }, [loadCore, loadExtras]);

  useEffect(() => {
    void refresh();
    void loadProfile();
    void loadQuests();
    void loadCore();
    apiFetch('/api/proxy/api/v1/market/tickers')
      .then((r) => (r.ok ? r.json() : []))
      .then((rows: Ticker[]) => rows.length && setAll(rows))
      .catch(() => undefined);
  }, [refresh, loadProfile, loadQuests, loadCore, setAll]);

  // Live market stream. The server batches prices for every market (1×/s) and sends depth/trades
  // only for `symbol` (the market on screen), so switching coins reconnects with the new focus.
  // Events are buffered and applied at most once per FLUSH_MS on an animation frame.
  useEffect(() => {
    const FLUSH_MS = 200;
    let batch: StreamBatch = { ticks: {}, depth: {}, trades: [] };
    let pending = false;
    let lastFlush = 0;
    let frame = 0;
    let timer: ReturnType<typeof setTimeout> | undefined;
    const flush = () => {
      pending = false;
      lastFlush = Date.now();
      const current = batch;
      batch = { ticks: {}, depth: {}, trades: [] };
      applyBatch(current);
    };
    const schedule = () => {
      if (pending) return;
      pending = true;
      const wait = Math.max(0, FLUSH_MS - (Date.now() - lastFlush));
      timer = setTimeout(() => { frame = requestAnimationFrame(flush); }, wait);
    };
    const parse = <T,>(event: MessageEvent<string>): T | null => {
      try { return JSON.parse(event.data) as T; } catch { return null; }
    };

    const source = new EventSource(marketStreamUrl(selected));
    const onTickers = (event: MessageEvent<string>) => {
      const rows = parse<Ticker[]>(event);
      if (!rows?.length) return;
      for (const ticker of rows) batch.ticks[ticker.symbol] = ticker;
      schedule();
    };
    const onStatus = (event: MessageEvent<string>) => {
      const next = parse<FeedStatus>(event);
      if (next) setStatus(next);
    };
    const onDepth = (event: MessageEvent<string>) => {
      const depth = parse<DepthView>(event);
      if (depth) { batch.depth[depth.symbol] = depth; schedule(); }
    };
    const onTrades = (event: MessageEvent<string>) => {
      const trades = parse<TradeView[]>(event);
      if (!trades?.length) return;
      batch.trades.push(...trades);
      if (batch.trades.length > 200) batch.trades.splice(0, batch.trades.length - 200);
      schedule();
    };
    source.addEventListener('tickers', onTickers as EventListener);
    source.addEventListener('status', onStatus as EventListener);
    source.addEventListener('depth', onDepth as EventListener);
    source.addEventListener('trades', onTrades as EventListener);
    return () => {
      clearTimeout(timer);
      cancelAnimationFrame(frame);
      source.removeEventListener('tickers', onTickers as EventListener);
      source.removeEventListener('status', onStatus as EventListener);
      source.removeEventListener('depth', onDepth as EventListener);
      source.removeEventListener('trades', onTrades as EventListener);
      source.close();
    };
  }, [selected, applyBatch, setStatus]);

  // Account data is one request, polled every 30s only while the tab is visible (each is a billed
  // request on the web host), and refresh immediately when the user comes back.
  // Order actions still refresh right away.
  useEffect(() => {
    const POLL_MS = 30_000;
    const id = setInterval(() => {
      if (document.visibilityState === 'visible') void refresh();
    }, POLL_MS);
    const onVisible = () => { if (document.visibilityState === 'visible') void refresh(); };
    document.addEventListener('visibilitychange', onVisible);
    return () => { clearInterval(id); document.removeEventListener('visibilitychange', onVisible); };
  }, [refresh]);

  useEffect(() => {
    void apiFetch('/api/proxy/api/v1/streak/checkin', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ activityType: 'LOGIN' }),
    })
      .then(async (response) => {
        if (response.ok) await loadInsights();
      })
      .catch(() => undefined);
  }, [loadInsights]);

  const holding = portfolio?.holdings.find(
    (h) => h.symbol === selected && h.direction === 'LONG' && h.marketType === 'SPOT',
  );

  /** Places a spot order (or closes a legacy margin position when `position` is given). */
  async function placeOrder(input: {
    symbol: string;
    side: 'buy' | 'sell';
    quantity: number;
    type?: OrderType;
    limitPrice?: number;
    stopPrice?: number;
    position?: PositionView;
  }): Promise<boolean> {
    const { symbol, side: orderSide, quantity, type = 'MARKET', position } = input;
    if (!Number.isFinite(quantity) || quantity <= 0) {
      setError('Enter an amount greater than zero.');
      return false;
    }
    setBusy(true);
    setError(null);
    try {
      const response = await apiFetch('/api/proxy/api/v1/orders', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          symbol,
          side: orderSide,
          quantity,
          direction: position?.direction ?? 'LONG',
          leverage: position?.leverage ?? 1,
          marketType: position?.marketType ?? 'SPOT',
          type,
          ...(type === 'LIMIT' && input.limitPrice ? { limitPrice: input.limitPrice } : {}),
          ...(type === 'STOP' && input.stopPrice ? { stopPrice: input.stopPrice } : {}),
          idempotencyKey: crypto.randomUUID(),
        }),
      });
      const text = await response.text();
      let receipt: (FillReceipt & { message?: string | string[] }) | null = null;
      try { receipt = JSON.parse(text) as FillReceipt & { message?: string | string[] }; } catch { /* handled below */ }
      if (!response.ok || !receipt) {
        const message = Array.isArray(receipt?.message) ? receipt.message[0] : receipt?.message;
        throw new Error(message ?? 'Order failed');
      }
      await Promise.all([
        refresh(),
        loadQuests(),
        apiFetch('/api/proxy/api/v1/streak/checkin', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ activityType: 'TRADE' }),
        }),
      ]);
      void loadCore(); // the trade may extend the streak
      const verb = orderSide === 'buy' ? 'Bought' : 'Sold';
      if (receipt.status === 'OPEN') {
        notify('info', `${type === 'LIMIT' ? 'Limit' : 'Stop'} order placed`, `${orderSide === 'buy' ? 'Buy' : 'Sell'} ${quantity} ${symbol} waits for your price.`);
      } else {
        notify('success', `${verb} ${symbol}`, `${quantity} ${symbol} at ${money(receipt.fillPrice, priceDigits(receipt.fillPrice))}`);
      }
      return true;
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'Order failed';
      setError(message);
      notify('error', 'Order not placed', message);
      return false;
    } finally {
      setBusy(false);
    }
  }

  /** Places the order from the ticket. Resolves true when it went through. */
  async function submitOrder(): Promise<boolean> {
    const ok = await placeOrder({
      symbol: selected,
      side,
      quantity: Number(amount),
      type: orderType,
      limitPrice: limitPrice ? Number(limitPrice) : undefined,
      stopPrice: stopPrice ? Number(stopPrice) : undefined,
    });
    if (ok) setAmount('');
    return ok;
  }

  /** Sells an entire holding at market (one-tap from the holdings list). */
  /** Claims a finished quest; the reward (a random coin) lands in the portfolio immediately. */
  async function claimQuest(id: string): Promise<boolean> {
    const response = await apiFetch(`/api/proxy/api/v1/quests/${encodeURIComponent(id)}/claim`, { method: 'POST' });
    const body = (await response.json().catch(() => ({}))) as QuestClaimView & { message?: string };
    if (!response.ok) {
      notify('error', 'Could not claim', body.message ?? 'Please try again.');
      return false;
    }
    setQuests(body);
    const quest = body.quests.find((q) => q.id === id);
    notify('success', `+${qty(body.paid.quantity)} ${body.paid.symbol} added`, `${quest?.title ?? 'Quest'} · worth ${money(body.paid.valueUsd)}`);
    await refresh();
    return true;
  }

  async function sellHolding(holding: PositionView): Promise<void> {
    const side = holding.direction === 'SHORT' ? 'buy' : 'sell';
    await placeOrder({ symbol: holding.symbol, side, quantity: holding.quantity, position: holding });
  }

  async function cancelOrder(id: string): Promise<void> {
    const response = await apiFetch(`/api/proxy/api/v1/orders/${id}`, { method: 'DELETE' });
    if (!response.ok) {
      const body = (await response.json().catch(() => ({}))) as { message?: string };
      notify('error', 'Could not cancel order', body.message ?? 'Please try again.');
      await refresh();
      return;
    }
    await refresh();
    notify('info', 'Order cancelled', 'Funds are available again.');
  }

  async function resetAccount(): Promise<void> {
    setBusy(true);
    try {
      const response = await apiFetch('/api/proxy/api/v1/reset', { method: 'POST' });
      if (!response.ok) {
        const body = (await response.json().catch(() => ({}))) as { message?: string | string[] };
        const message = Array.isArray(body.message) ? body.message[0] : body.message;
        notify('error', 'Could not reset account', message ?? 'Please try again.');
        return;
      }
      await refresh();
      setConfirmReset(false);
      notify('info', 'Account reset', `Balance restored to ${money(STARTING_CASH, 0)}.`);
    } catch (failure) {
      notify('error', 'Could not reset account', failure instanceof Error ? failure.message : 'Please try again.');
    } finally {
      setBusy(false);
    }
  }

  async function updateProfile(patch: Partial<Pick<ProfileView, 'username' | 'displayName' | 'bio' | 'avatarUrl' | 'country' | 'profileVisibility'>>): Promise<{ ok: boolean; message?: string }> {
    const response = await apiFetch('/api/proxy/api/v1/users/profile', {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(patch),
    });
    const body = (await response.json().catch(() => ({}))) as ProfileView & { message?: string | string[] };
    if (!response.ok) {
      const message = Array.isArray(body.message) ? body.message[0] : body.message;
      return { ok: false, message: message ?? 'Could not save your profile.' };
    }
    setProfile(body);
    if (patch.profileVisibility) void loadInsights();
    return { ok: true };
  }

  async function addFriend(identifier: string): Promise<void> {
    const response = await apiFetch('/api/proxy/api/v1/social/friends', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ identifier }),
    });
    if (response.ok) {
      await loadInsights();
      notify('success', 'Friend request sent', identifier);
    } else {
      const body = await response.json();
      notify('error', 'Could not add friend', body.message);
    }
  }

  async function setFriendStatus(id: string, status: 'ACCEPTED' | 'DECLINED'): Promise<void> {
    const response = await apiFetch(`/api/proxy/api/v1/social/friends/${id}/status`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status }),
    });
    if (response.ok) {
      await loadInsights();
      notify('success', status === 'ACCEPTED' ? 'Friend added' : 'Request declined');
    }
  }

  async function removeFriend(id: string): Promise<void> {
    const response = await apiFetch(`/api/proxy/api/v1/social/friends/${id}`, { method: 'DELETE' });
    if (response.ok) await loadInsights();
  }

  async function sendTransfer(to: string, symbol: string, quantity: number, note?: string): Promise<void> {
    const response = await apiFetch('/api/proxy/api/v1/social/transfers', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ to, symbol, quantity, ...(note ? { note } : {}) }),
    });
    if (response.ok) {
      await Promise.all([loadInsights(), refresh(), apiFetch('/api/proxy/api/v1/streak/checkin', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ activityType: 'TRANSFER' }),
      })]);
      notify('success', 'Transfer sent', `${quantity} ${symbol} → ${to}`);
    } else {
      const body = await response.json();
      notify('error', 'Transfer failed', body.message);
    }
  }

  async function exportCsv(type: 'fills' | 'equity' | 'daily'): Promise<void> {
    const response = await apiFetch(`/api/proxy/api/v1/analytics/export/${type}`);
    if (!response.ok) return;
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `spotarena-${type}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  async function createAlert(symbol: string, condition: string, targetValue: number): Promise<void> {
    const response = await apiFetch('/api/proxy/api/v1/engagement/alerts', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ symbol, condition, targetValue }),
    });
    if (response.ok) { await loadInsights(); notify('success', 'Price alert created', `${symbol} ${condition} ${targetValue}`); }
  }

  async function cancelAlert(id: string): Promise<void> {
    await apiFetch(`/api/proxy/api/v1/engagement/alerts/${id}`, { method: 'DELETE' });
    await loadInsights();
  }

  async function followTrader(leaderId: string, allocation: number): Promise<void> {
    const response = await apiFetch('/api/proxy/api/v1/engagement/copy', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ leaderId, allocation }),
    });
    if (response.ok) { await loadInsights(); notify('success', 'Copy trading started', `Allocated $${allocation}`); }
    else { const body = await response.json(); notify('error', 'Copy failed', body.message); }
  }

  async function stopCopy(id: string): Promise<void> {
    await apiFetch(`/api/proxy/api/v1/engagement/copy/${id}`, { method: 'DELETE' });
    await loadInsights();
  }

  return {
    profile, profileReady, loadProfile, updateProfile,
    quests, loadQuests, claimQuest, ensureExtras,
    streak, leaderboard, equityHistory, friends, transfers,
    alerts, notifications, activity, copyRelationships, badges,
    createAlert, cancelAlert, followTrader, stopCopy,
    performance, taxLots, dailyStats, exportCsv, loadInsights,
    addFriend, setFriendStatus, removeFriend, sendTransfer,
    portfolio, history, openOrders, selected, setSelected,
    side, setSide, advanced, setAdvanced, orderType, setOrderType,
    limitPrice, setLimitPrice, stopPrice, setStopPrice,
    amount, setAmount, busy, error, setError, sessionError,
    toasts, setToasts, confirmReset, setConfirmReset, status,
    holding, placeOrder, submitOrder, sellHolding, cancelOrder,
    resetAccount, refresh, notify,
  };

}

export type DashboardView = ReturnType<typeof useDashboard>;
