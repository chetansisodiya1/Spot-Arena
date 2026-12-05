'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { DAILY_QUESTS, QUEST_REWARD_COINS, type QuestView, type StreakView } from '@papermarket/shared';
import { money, qty } from '@/lib/format';
import type { DashboardView } from '@/hooks/useDashboard';
import { CheckIcon } from './Icons';
import { SOCIAL_ENABLED } from '@/lib/features';

type Props = Pick<DashboardView, 'quests' | 'claimQuest' | 'streak'>;

const ICONS: Record<string, string> = {
  checkin: '👋', first_trade: '🚀', five_trades: '⚡', explorer: '🧭', big_mover: '💪', swap: '🔄', master: '🏆',
};
const ACTION: Record<string, { href: string; label: string }> = {
  first_trade: { href: '/trade', label: 'Trade' },
  five_trades: { href: '/trade', label: 'Trade' },
  explorer: { href: '/markets', label: 'Pick coins' },
  big_mover: { href: '/trade', label: 'Trade' },
  swap: { href: '/convert', label: 'Convert' },
};
const MAX_DAILY = DAILY_QUESTS.reduce((sum, q) => sum + q.reward, 0);

function useCountdown(target: string | undefined): string {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 30_000);
    return () => clearInterval(id);
  }, []);
  if (!target) return '';
  const left = Math.max(0, new Date(target).getTime() - now);
  const h = Math.floor(left / 3_600_000);
  const m = Math.floor((left % 3_600_000) / 60_000);
  return `${h}h ${m}m`;
}

/** Daily quests: finish small goals, claim a random coin. Resets at 00:00 UTC. */
export default function QuestsPanel({ quests, claimQuest, streak }: Props) {
  const resetsIn = useCountdown(quests?.resetsAt);
  const [claiming, setClaiming] = useState<string | null>(null);

  if (!quests) return <div className="panel h-72 animate-pulse" />;

  const claimable = quests.quests.filter((q) => q.completed && !q.claimed);
  const done = quests.quests.filter((q) => q.completed).length;

  async function claim(id: string): Promise<void> {
    setClaiming(id);
    await claimQuest(id);
    setClaiming(null);
  }
  async function claimAll(): Promise<void> {
    for (const quest of claimable) {
      setClaiming(quest.id);
      // Sequential on purpose: each claim re-checks progress on the server.
      // eslint-disable-next-line no-await-in-loop
      await claimQuest(quest.id);
    }
    setClaiming(null);
  }

  return (
    <div className="space-y-4">
      <div className="grid gap-3 md:grid-cols-3">
        <div className="panel p-6 md:col-span-2">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <p className="text-xs text-faint">Earned today</p>
              <p className="display mt-1 text-[34px] text-ink">{money(quests.earnedToday)} <span className="text-lg font-semibold text-faint">/ {money(MAX_DAILY)}</span></p>
              <p className="mt-1 text-xs text-faint">{done} of {quests.quests.length} done · new quests in {resetsIn}</p>
            </div>
            {claimable.length > 0 && (
              <button onClick={() => void claimAll()} disabled={claiming !== null} className="btn-brand px-5">
                Claim all · +{money(quests.unclaimed)}
              </button>
            )}
          </div>
          <div className="mt-5 h-2 overflow-hidden rounded-full bg-panel2">
            <div className="h-full rounded-full bg-up transition-all duration-700" style={{ width: `${(quests.earnedToday / MAX_DAILY) * 100}%` }} />
          </div>
        </div>
        <StreakCard streak={streak} />
      </div>

      <ul className="grid gap-3 md:grid-cols-2">
        {quests.quests.map((quest) => (
          <QuestCard key={quest.id} quest={quest} busy={claiming === quest.id} onClaim={() => void claim(quest.id)} />
        ))}
      </ul>
      <p className="text-center text-xs text-faint">
        Each reward is a random coin ({QUEST_REWARD_COINS.slice(0, 3).join(', ')} and more) at the live price.
        {SOCIAL_ENABLED ? ' Rewards don’t count as trading profit on the leaderboard.' : ' Rewards don’t count as trading profit.'}
      </p>
    </div>
  );
}

function QuestCard({ quest, busy, onClaim }: { quest: QuestView; busy: boolean; onClaim: () => void }) {
  const pct = Math.min(100, (quest.progress / quest.target) * 100);
  const isMoney = quest.metric === 'volume';
  const fmt = (n: number) => (isMoney ? money(n, 0) : String(n));
  const action = ACTION[quest.id];

  return (
    <li className={`panel flex items-center gap-4 p-5 transition ${quest.claimed ? 'opacity-60' : ''}`}>
      <span className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl text-2xl ${quest.completed ? 'bg-up/10' : 'bg-panel2'}`} aria-hidden>
        {ICONS[quest.id] ?? '⭐'}
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-2">
          <h3 className="truncate text-sm font-semibold text-ink">{quest.title}</h3>
          <span className="shrink-0 rounded-full bg-up/10 px-2 py-0.5 text-[11px] font-bold text-up" title="Paid in a random coin">+{money(quest.reward)} in crypto</span>
        </div>
        <p className="mt-0.5 text-xs text-muted">{quest.description}</p>
        <div className="mt-2.5 flex items-center gap-2">
          <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-panel2">
            <div className={`h-full rounded-full transition-all duration-700 ${quest.completed ? 'bg-up' : 'bg-ink'}`} style={{ width: `${pct}%` }} />
          </div>
          <span className="num shrink-0 text-[11px] font-semibold text-faint">{fmt(quest.progress)}/{fmt(quest.target)}</span>
        </div>
      </div>
      <div className="shrink-0">
        {quest.claimed ? (
          <span className="inline-flex flex-col items-end text-xs font-semibold text-up">
            <span className="inline-flex items-center gap-1"><CheckIcon size={14} /> Claimed</span>
            {quest.rewardSymbol && quest.rewardQuantity !== null && (
              <span className="num mt-0.5 text-[11px] font-medium text-faint">{qty(quest.rewardQuantity)} {quest.rewardSymbol}</span>
            )}
          </span>
        ) : quest.completed ? (
          <button onClick={onClaim} disabled={busy} className="btn-brand px-4 py-2 text-xs">{busy ? 'Claiming…' : 'Claim'}</button>
        ) : action ? (
          <Link prefetch={false} href={action.href} className="btn-ghost px-4 py-2 text-xs">{action.label}</Link>
        ) : null}
      </div>
    </li>
  );
}

function StreakCard({ streak }: { streak: StreakView | null }) {
  return (
    <div className="flex items-center justify-between rounded-card bg-[#1f1f22] p-6 text-white">
      <div>
        <p className="text-xs text-white/60">Daily streak</p>
        <p className="display text-[34px]">{streak?.currentDays ?? 0} <span className="text-base font-semibold text-white/50">days</span></p>
        <p className="text-xs text-white/50">Best: {streak?.longestDays ?? 0} days · come back tomorrow to keep it</p>
      </div>
      <span className="text-5xl" aria-hidden>🔥</span>
    </div>
  );
}
