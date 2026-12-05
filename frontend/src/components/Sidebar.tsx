'use client';

import type { ComponentType } from 'react';
import Link from 'next/link';
import { NAV_GROUPS, VIEW_LABEL, type View } from '@/lib/routes';
import type { ProfileView } from '@papermarket/shared';
import {
  BellIcon, ChartIcon, ClockIcon, CloseIcon, ConvertIcon, GlobeIcon, QuestIcon, LogoMark, PieIcon,
  SparkIcon, StarIcon, TrophyIcon, UsersIcon, WalletIcon,
} from './Icons';
import Avatar from './Avatar';

const ICONS: Record<View, ComponentType<{ size?: number }>> = {
  trade: ChartIcon,
  markets: GlobeIcon,
  watchlist: (p) => <StarIcon {...p} />,
  convert: ConvertIcon,
  quests: QuestIcon,
  portfolio: PieIcon,
  history: ClockIcon,
  insights: SparkIcon,
  wallet: WalletIcon,
  alerts: BellIcon,
  friends: UsersIcon,
  leaderboard: TrophyIcon,
  profile: UsersIcon,
};

interface Props {
  view: View;
  /** Called after a nav link is followed (closes the mobile drawer). */
  onNavigate?: () => void;
  badges?: Partial<Record<View, number>>;
  profile?: ProfileView | null;
  /** Mobile drawer mode */
  open?: boolean;
  onClose?: () => void;
}

function Rail({ view, onNavigate, badges, onClose, profile }: Props) {
  return (
    <div className="flex h-full flex-col rounded-card bg-rail p-3 text-[#a0a0a6] ring-1 ring-white/[0.06]">
      <div className="flex items-center justify-between px-2 pb-6 pt-2">
        <div className="flex items-center gap-2.5">
          <LogoMark size={36} />
          <span className="font-display text-[19px] font-extrabold uppercase leading-none tracking-[-0.04em] text-white">
            PaperMarket
          </span>
        </div>
        {onClose && (
          <button onClick={onClose} className="rounded-lg p-1.5 text-white/60 hover:bg-white/10 hover:text-white" aria-label="Close menu">
            <CloseIcon size={18} />
          </button>
        )}
      </div>

      <nav className="no-scrollbar flex-1 overflow-y-auto">
        {NAV_GROUPS.map((group, index) => (
          <div key={group.section ?? index} className={index > 0 ? 'mt-5' : ''}>
            {group.section && <p className="mb-1.5 px-3 text-[10.5px] font-semibold uppercase tracking-[0.09em] text-[#5e5e64]">{group.section}</p>}
            <ul className="space-y-0.5">
              {group.items.map((id) => {
                const active = view === id;
                const Icon = ICONS[id];
                const label = VIEW_LABEL[id];
                return (
                  <li key={id}>
                    <Link
                      prefetch={false}
                      href={`/${id}`}
                      onClick={() => onNavigate?.()}
                      aria-current={active ? 'page' : undefined}
                      className={`flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium tracking-[-0.005em] transition ${
                        active ? 'bg-white font-semibold text-[#0b0b0c] shadow-[0_1px_0_rgba(0,0,0,0.2)]' : 'hover:bg-white/[0.06] hover:text-white'
                      }`}
                    >
                      <span className={active ? 'text-[rgb(var(--brand))]' : ''}><Icon size={17} /></span>
                      <span className="flex-1 text-left">{label}</span>
                      {!!badges?.[id] && (
                        <span className="rounded-full bg-[rgb(var(--brand))] px-1.5 text-[10px] font-bold leading-[18px] text-white">{badges[id]}</span>
                      )}
                    </Link>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </nav>

      <div className="space-y-3 pt-4">
        <Link
          prefetch={false}
          href="/profile"
          onClick={() => onNavigate?.()}
          aria-current={view === 'profile' ? 'page' : undefined}
          className={`flex items-center gap-3 rounded-xl p-2 transition ${view === 'profile' ? 'bg-white/10' : 'hover:bg-white/[0.06]'}`}
        >
          <Avatar avatarUrl={profile?.avatarUrl} name={profile?.displayName || profile?.username || '…'} size={36} />
          <span className="min-w-0 flex-1">
            <span className="block truncate text-sm font-semibold text-white">{profile?.displayName || profile?.username || 'Your profile'}</span>
            <span className="block truncate text-xs text-[#a0a0a6]">{profile ? `@${profile.username}` : ' '}</span>
          </span>
        </Link>
      </div>
    </div>
  );
}

export default function Sidebar(props: Props) {
  return (
    <>
      <aside className="fixed inset-y-3.5 left-3.5 z-40 hidden w-[236px] lg:block">
        <Rail {...props} onClose={undefined} />
      </aside>

      {props.open && (
        <div className="fixed inset-0 z-50 lg:hidden" role="dialog" aria-label="Menu">
          <div className="absolute inset-0 animate-fade-in bg-black/40 backdrop-blur-sm" onClick={props.onClose} />
          <aside className="absolute inset-y-3 left-3 w-[min(84vw,280px)] animate-drawer-in">
            <Rail
              {...props}
              onNavigate={() => { props.onNavigate?.(); props.onClose?.(); }}
            />
          </aside>
        </div>
      )}
    </>
  );
}
