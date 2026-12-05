'use client';

import type { ComponentType } from 'react';
import Link from 'next/link';
import type { View } from '@/lib/routes';
import { ChartIcon, GlobeIcon, MenuIcon, PieIcon, QuestIcon } from './Icons';

/** The four sections people use most on a phone; everything else lives under More. */
export const MOBILE_TABS: { view: View; label: string; Icon: ComponentType<{ size?: number }> }[] = [
  { view: 'trade', label: 'Trade', Icon: ChartIcon },
  { view: 'markets', label: 'Markets', Icon: GlobeIcon },
  { view: 'portfolio', label: 'Portfolio', Icon: PieIcon },
  { view: 'quests', label: 'Quests', Icon: QuestIcon },
];

/** Height of the bar above the safe area. The page and the trade bar sit on top of it. */
export const TAB_BAR_HEIGHT = 64;

interface Props {
  view: View;
  badges?: Partial<Record<View, number>>;
  /** Total badge count for sections under More (e.g. unread alerts). */
  moreBadge?: number;
  onMore: () => void;
}

/** Bottom navigation for phones and tablets (hidden from lg up, where the sidebar shows). */
export default function MobileTabBar({ view, badges, moreBadge, onMore }: Props) {
  const inMore = !MOBILE_TABS.some((tab) => tab.view === view);
  const item = 'relative flex flex-1 flex-col items-center justify-center gap-1 text-[11px] font-semibold transition active:scale-95';

  return (
    <nav
      aria-label="Main"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-border bg-surface pb-[env(safe-area-inset-bottom)] lg:hidden"
    >
      <div className="mx-auto flex max-w-lg px-2" style={{ height: TAB_BAR_HEIGHT }}>
        {MOBILE_TABS.map(({ view: id, label, Icon }) => {
          const active = view === id;
          return (
            <Link
              prefetch={false}
              key={id}
              href={`/${id}`}
              aria-current={active ? 'page' : undefined}
              className={`${item} ${active ? 'text-ink' : 'text-faint'}`}
            >
              <span className={`flex h-8 w-14 items-center justify-center rounded-full transition ${active ? 'bg-ink text-panel' : ''}`}>
                <Icon size={19} />
              </span>
              {label}
              {!!badges?.[id] && <Dot count={badges[id]!} />}
            </Link>
          );
        })}
        <button type="button" onClick={onMore} className={`${item} ${inMore ? 'text-ink' : 'text-faint'}`}>
          <span className={`flex h-8 w-14 items-center justify-center rounded-full transition ${inMore ? 'bg-ink text-panel' : ''}`}>
            <MenuIcon size={19} />
          </span>
          More
          {!!moreBadge && <Dot count={moreBadge} />}
        </button>
      </div>
    </nav>
  );
}

function Dot({ count }: { count: number }) {
  return (
    <span className="absolute left-1/2 top-1.5 ml-3 min-w-[18px] rounded-full bg-brand px-1 text-center text-[10px] font-bold leading-[18px] text-white ring-2 ring-surface">
      {count > 9 ? '9+' : count}
    </span>
  );
}
