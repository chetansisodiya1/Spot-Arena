'use client';

import { useEffect, useMemo, useState } from 'react';
import type { LeaderboardSort, LiveLeaderboardEntry, LiveLeaderboardView, TraderProfileView } from '@papermarket/shared';
import { money, qty } from '@/lib/format';
import { useMarketSymbols } from '@/store/prices';
import type { DashboardView } from '@/hooks/useDashboard';
import Avatar from './Avatar';
import { CheckIcon, CloseIcon, TrophyIcon, UsersIcon } from './Icons';

const SORTS: { id: LeaderboardSort; label: string }[] = [
  { id: 'profit', label: 'Profit' },
  { id: 'return', label: 'Return %' },
  { id: 'cash', label: 'Cash' },
  { id: 'holding', label: 'Holdings' },
];
const REFRESH_MS = 10_000;

type Props = Pick<DashboardView, 'profile' | 'updateProfile' | 'streak' | 'notify' | 'friends' | 'addFriend'>;

const pct = (value: number) => (Math.abs(value) < 0.005 ? '0.00%' : `${value > 0 ? '+' : ''}${value.toFixed(2)}%`);
const signedMoney = (value: number) => (Math.abs(value) < 0.005 ? money(0) : `${value > 0 ? '+' : '−'}${money(Math.abs(value))}`);

/** Live leaderboard at current prices, sortable by profit, return, cash or how much of a coin people hold. */
export default function LeaderboardPanel({ profile, updateProfile, streak, notify, friends, addFriend }: Props) {
  const [sort, setSort] = useState<LeaderboardSort>('profit');
  const [symbol, setSymbol] = useState('BTC');
  const [board, setBoard] = useState<LiveLeaderboardView | null>(null);
  const [open, setOpen] = useState<string | null>(null);
  const markets = useMarketSymbols();

  useEffect(() => {
    let alive = true;
    const load = async () => {
      if (document.visibilityState !== 'visible') return;
      try {
        const query = sort === 'holding' ? `sort=holding&symbol=${encodeURIComponent(symbol)}` : `sort=${sort}`;
        const response = await fetch(`/api/proxy/api/v1/leaderboard/live?${query}`);
        if (alive && response.ok) setBoard(await response.json());
      } catch { /* keep last board */ }
    };
    setBoard(null);
    void load();
    const id = setInterval(load, REFRESH_MS);
    return () => { alive = false; clearInterval(id); };
  }, [sort, symbol, profile?.profileVisibility]);

  const friendStatus = useMemo(() => {
    const map = new Map<string, 'friends' | 'requested' | 'incoming'>();
    for (const f of friends) {
      if (f.status === 'ACCEPTED') map.set(f.userId, 'friends');
      else if (f.status === 'PENDING') map.set(f.userId, f.direction === 'outgoing' ? 'requested' : 'incoming');
    }
    return map;
  }, [friends]);

  const hidden = profile?.profileVisibility !== 'public';
  const rows = board?.entries ?? null;
  const me = board ? board.entries.find((r) => r.isMe) ?? board.me : null;

  async function join(): Promise<void> {
    const result = await updateProfile({ profileVisibility: 'public' });
    notify(result.ok ? 'success' : 'error', result.ok ? 'You’re on the leaderboard' : 'Could not join', result.message);
  }

  const value = (row: LiveLeaderboardEntry) => {
    if (sort === 'cash') return { main: money(row.cash), tone: '' };
    if (sort === 'holding') return { main: `${qty(row.holdingQty ?? 0)} ${board?.symbol ?? ''}`, tone: '' };
    const tone = (n: number, eps: number) => (Math.abs(n) < eps ? 'text-ink' : n > 0 ? 'text-up' : 'text-down');
    if (sort === 'return') return { main: pct(row.returnPct), tone: tone(row.returnPct, 0.005) };
    return { main: signedMoney(row.profit), tone: tone(row.profit, 0.005) };
  };
  const secondary = (row: LiveLeaderboardEntry) =>
    sort === 'holding' ? money(row.holdingValue ?? 0) : sort === 'profit' ? pct(row.returnPct) : sort === 'return' ? signedMoney(row.profit) : `Total ${money(row.equity)}`;

  return (
    <div className="space-y-5">
      <div className="grid gap-3 md:grid-cols-[minmax(0,1fr)_280px]">
        {hidden ? (
          <div className="flex flex-col justify-between gap-4 rounded-card bg-ink p-6 text-panel sm:flex-row sm:items-center">
            <div>
              <h2 className="text-lg font-semibold">You’re hidden from the leaderboard</h2>
              <p className="mt-1 text-sm opacity-70">Join to see your rank. Others see your name, avatar, profit and cash.</p>
            </div>
            <button onClick={() => void join()} className="btn-brand shrink-0 px-5">Join the leaderboard</button>
          </div>
        ) : (
          <div className="panel flex items-center gap-4 p-6">
            <Avatar avatarUrl={profile?.avatarUrl} name={profile?.displayName || profile?.username || ''} size={48} />
            <div className="min-w-0">
              <p className="text-xs text-faint">Your rank · by {SORTS.find((s) => s.id === sort)?.label.toLowerCase()}{sort === 'holding' ? ` (${symbol})` : ''}</p>
              <p className="display text-[28px] text-ink">{me ? `#${me.rank}` : board ? (sort === 'holding' ? `No ${symbol} yet` : 'Not ranked yet') : '…'}</p>
              {me && <p className={`num text-sm font-semibold ${value(me).tone || 'text-inksoft'}`}>{value(me).main}</p>}
            </div>
          </div>
        )}
        <div className="flex items-center justify-between rounded-card bg-[#1f1f22] p-6 text-white">
          <div>
            <p className="text-xs text-white/60">Daily streak</p>
            <p className="display text-[28px]">{streak?.currentDays ?? 0} <span className="text-base font-semibold text-white/50">days</span></p>
          </div>
          <span className="text-4xl" aria-hidden>🔥</span>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="no-scrollbar flex gap-1 overflow-x-auto">
          {SORTS.map((s) => (
            <button key={s.id} data-active={sort === s.id} onClick={() => setSort(s.id)} className="tab py-1.5">{s.label}</button>
          ))}
        </div>
        <div className="flex items-center gap-3">
          {sort === 'holding' && (
            <label className="flex items-center gap-2 text-sm text-muted">
              Most
              <select value={symbol} onChange={(e) => setSymbol(e.target.value)} className="input w-auto py-1.5 pr-8 font-semibold text-ink" aria-label="Coin">
                {(markets.length ? markets : ['BTC', 'ETH', 'SOL']).slice(0, 150).map((m) => <option key={m} value={m}>{m}</option>)}
              </select>
            </label>
          )}
          <span className="inline-flex items-center gap-1.5 text-xs text-faint">
            <span className="relative flex h-2 w-2"><span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-up opacity-60" /><span className="relative inline-flex h-2 w-2 rounded-full bg-up" /></span>
            Live
          </span>
        </div>
      </div>

      {rows === null ? (
        <div className="panel h-72 animate-pulse" />
      ) : rows.length === 0 ? (
        <div className="panel py-16 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-gold/15 text-gold"><TrophyIcon size={22} /></div>
          <p className="mt-4 text-sm font-semibold text-ink">{sort === 'holding' ? `Nobody on the board holds ${symbol} yet` : 'No one is ranked yet'}</p>
          <p className="mt-1 text-xs text-faint">{sort === 'holding' ? 'Buy some and you’ll be #1.' : 'Join the leaderboard and make a trade.'}</p>
        </div>
      ) : (
        <div className="panel overflow-hidden">
          <div className="grid grid-cols-[40px_minmax(0,1fr)_minmax(0,auto)] items-center gap-3 border-b border-border px-5 py-3 sm:grid-cols-[48px_minmax(0,1fr)_150px_120px_120px] sm:px-6">
            <span className="th p-0">#</span>
            <span className="th p-0">Trader</span>
            <span className="th p-0 text-right">{SORTS.find((s) => s.id === sort)?.label}</span>
            <span className="th hidden p-0 text-right sm:block">{sort === 'holding' ? 'Value' : sort === 'profit' ? 'Return' : sort === 'return' ? 'Profit' : 'Total'}</span>
            <span className="hidden sm:block" />
          </div>
          {rows.map((row) => {
            const v = value(row);
            const status = friendStatus.get(row.userId);
            return (
              <div key={row.userId}
                className={`grid grid-cols-[40px_minmax(0,1fr)_minmax(0,auto)] items-center gap-3 border-b border-border/70 px-5 py-3 last:border-b-0 sm:grid-cols-[48px_minmax(0,1fr)_150px_120px_120px] sm:px-6 ${row.isMe ? 'bg-brand/[0.05]' : ''}`}>
                <span className={row.rank <= 3 ? 'text-xl leading-none' : 'num text-sm font-bold text-muted'} aria-label={`Rank ${row.rank}`}>{row.rank <= 3 ? ['🥇', '🥈', '🥉'][row.rank - 1] : row.rank}</span>
                <button onClick={() => setOpen(row.username)} className="flex min-w-0 items-center gap-3 text-left">
                  <Avatar avatarUrl={row.avatarUrl} name={row.displayName || row.username} size={34} />
                  <span className="min-w-0">
                    <span className="block truncate text-sm font-semibold text-ink hover:underline">{row.displayName || row.username}{row.isMe && <span className="ml-1.5 text-xs font-medium text-brand">you</span>}</span>
                    <span className="block truncate text-xs text-faint">@{row.username}</span>
                  </span>
                </button>
                <span className={`num text-right text-sm font-semibold ${v.tone || 'text-ink'}`}>{v.main}</span>
                <span className="num hidden text-right text-sm text-inksoft sm:block">{secondary(row)}</span>
                <span className="hidden justify-end sm:flex">
                  {!row.isMe && <FriendButton status={status} onAdd={() => void addFriend(row.username)} />}
                </span>
              </div>
            );
          })}
        </div>
      )}
      {board && <p className="text-center text-xs text-faint">Profit = value now − money put in (starting cash, top-ups, quest rewards, transfers). Updates every 10 seconds.</p>}

      {open && (
        <TraderCard
          username={open}
          onClose={() => setOpen(null)}
          friendStatus={rows?.find((r) => r.username === open)?.userId ? friendStatus.get(rows!.find((r) => r.username === open)!.userId) : undefined}
          onAddFriend={() => void addFriend(open)}
        />
      )}
    </div>
  );
}

function FriendButton({ status, onAdd }: { status?: 'friends' | 'requested' | 'incoming'; onAdd: () => void }) {
  if (status === 'friends') return <span className="inline-flex items-center gap-1 text-xs font-semibold text-up"><CheckIcon size={14} /> Friends</span>;
  if (status === 'requested') return <span className="text-xs font-semibold text-faint">Requested</span>;
  if (status === 'incoming') return <span className="text-xs font-semibold text-brand">Wants to be friends</span>;
  return (
    <button onClick={onAdd} className="inline-flex items-center gap-1 rounded-full border border-border px-3 py-1 text-xs font-semibold text-ink transition hover:border-ink">
      <UsersIcon size={13} /> Add friend
    </button>
  );
}

/** Public profile card for a trader (opened from the leaderboard). */
export function TraderCard({ username, onClose, friendStatus, onAddFriend }: { username: string; onClose: () => void; friendStatus?: 'friends' | 'requested' | 'incoming'; onAddFriend?: () => void }) {
  const [trader, setTrader] = useState<TraderProfileView | null | 'missing'>(null);
  useEffect(() => {
    fetch(`/api/proxy/api/v1/traders/${encodeURIComponent(username)}`)
      .then((r) => (r.ok ? r.json() : 'missing'))
      .then(setTrader)
      .catch(() => setTrader('missing'));
    const onKey = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [username, onClose]);

  return (
    <div className="fixed inset-0 z-50 flex animate-fade-in items-center justify-center bg-black/40 p-4 backdrop-blur-sm" onClick={onClose} role="dialog" aria-modal="true">
      <div className="w-full max-w-sm animate-scale-in overflow-hidden rounded-card bg-panel shadow-pop" onClick={(e) => e.stopPropagation()}>
        <div className="relative h-20 bg-ink">
          <div className="absolute inset-0 halftone opacity-60" />
          <button onClick={onClose} aria-label="Close" className="absolute right-3 top-3 rounded-lg p-1.5 text-white/70 hover:bg-white/10 hover:text-white"><CloseIcon size={18} /></button>
        </div>
        {trader === null ? (
          <div className="h-56 animate-pulse" />
        ) : trader === 'missing' ? (
          <p className="p-8 text-center text-sm text-muted">This profile is private.</p>
        ) : (
          <div className="relative -mt-10 px-6 pb-6">
            <Avatar avatarUrl={trader.avatarUrl} name={trader.displayName || trader.username} size={72} className="ring-4 ring-panel" />
            <h3 className="mt-3 text-lg font-bold text-ink">{trader.displayName || trader.username}{trader.isMe && <span className="ml-2 text-xs font-medium text-faint">(you)</span>}</h3>
            <p className="text-sm text-muted">@{trader.username}</p>
            {trader.bio && <p className="mt-3 text-sm leading-relaxed text-inksoft">{trader.bio}</p>}
            <dl className="mt-5 grid grid-cols-2 gap-3 border-t border-border pt-5">
              <CardStat label="Return" value={trader.stats.returnPct != null ? pct(trader.stats.returnPct) : '—'} tone={trader.stats.returnPct != null ? (trader.stats.returnPct >= 0 ? 'up' : 'down') : undefined} />
              <CardStat label="Rank" value={trader.stats.rank ? `#${trader.stats.rank}` : '—'} />
              <CardStat label="Trades" value={String(trader.stats.trades)} />
              <CardStat label="Win rate" value={trader.stats.winRate != null ? `${trader.stats.winRate.toFixed(0)}%` : '—'} />
            </dl>
            <div className="mt-4 flex items-center justify-between">
              <p className="text-xs text-faint">Joined {new Date(trader.joinedAt).toLocaleDateString(undefined, { month: 'long', year: 'numeric' })}</p>
              {!trader.isMe && onAddFriend && <FriendButton status={friendStatus} onAdd={onAddFriend} />}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

function CardStat({ label, value, tone }: { label: string; value: string; tone?: 'up' | 'down' }) {
  return (
    <div>
      <dt className="text-xs text-faint">{label}</dt>
      <dd className={`num mt-0.5 font-semibold ${tone === 'up' ? 'text-up' : tone === 'down' ? 'text-down' : 'text-ink'}`}>{value}</dd>
    </div>
  );
}

