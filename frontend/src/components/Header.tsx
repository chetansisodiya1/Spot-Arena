'use client';

import Link from 'next/link';
import type { FeedStatus, PortfolioView, ProfileView, StreakView } from '@papermarket/shared';
import { money } from '@/lib/format';
import { timeAgo } from '@/lib/format';
import { useTheme } from '@/lib/theme';
import Avatar from './Avatar';
import { LogoMark, MoonIcon, SearchIcon, SunIcon } from './Icons';

interface HeaderProps {
  status: FeedStatus;
  section: string;
  portfolio: PortfolioView | null;
  profile: ProfileView | null;
  streak: StreakView | null;
  /** Quest rewards ready to claim (shows a dot on the streak pill). */
  claimable: number;
  onOpenPalette: () => void;
}

/** Top bar inside the canvas: where you are, your cash, search and account. */
export default function Header({ status, section, portfolio, profile, streak, claimable, onOpenPalette }: HeaderProps) {
  const [theme, setTheme] = useTheme();

  return (
    <header className="sticky top-0 z-30 -mx-4 mb-2 flex h-16 items-center justify-between gap-3 bg-surface/80 px-4 backdrop-blur-xl sm:-mx-6 sm:px-6 lg:-mx-10 lg:px-10">
      <div className="flex min-w-0 items-center gap-3">
        {/* Below lg the bottom tab bar's More button opens the menu, so the logo takes this spot. */}
        <Link prefetch={false} href="/trade" aria-label="PaperMarket home" className="lg:hidden"><LogoMark size={30} /></Link>
        <nav className="hidden items-center gap-2 text-[13.5px] sm:flex" aria-label="Breadcrumb">
          <span className="text-muted">PaperMarket</span>
          <span className="text-borderlight">/</span>
          <span className="font-medium text-ink">{section}</span>
        </nav>
      </div>

      <div className="flex shrink-0 items-center gap-1 sm:gap-1.5">
        <button
          onClick={onOpenPalette}
          className="mr-1 hidden h-9 w-48 items-center gap-2 rounded-full bg-panel px-3.5 text-[13px] text-faint shadow-pill transition hover:text-muted lg:flex"
        >
          <SearchIcon size={15} />
          <span className="flex-1 text-left">Search coins…</span>
          <kbd className="rounded-md bg-panel2 px-1.5 py-0.5 font-sans text-[10.5px] font-semibold text-muted">⌘K</kbd>
        </button>
        <button onClick={onOpenPalette} className="icon-btn lg:hidden" aria-label="Search">
          <SearchIcon />
        </button>

        <Link
          prefetch={false}
          href="/quests"
          title={streak ? `${streak.currentDays}-day streak · best ${streak.longestDays}` : 'Daily streak'}
          className="relative inline-flex h-9 items-center gap-1.5 rounded-full border border-white/10 bg-[#1f1f22] px-3 text-white shadow-pill transition hover:bg-[#2a2a2e]"
        >
          <span className="text-[17px] leading-none" aria-hidden>🔥</span>
          <span className="num text-sm font-bold">{streak?.currentDays ?? 0}</span>
          <span className="sr-only">day streak</span>
          {claimable > 0 && (
            <span className="absolute -right-0.5 -top-0.5 flex h-3 w-3 rounded-full bg-brand ring-2 ring-surface" title={`${claimable} quest reward${claimable === 1 ? '' : 's'} to claim`} />
          )}
        </Link>
        <Link
          prefetch={false}
          href="/portfolio"
          title={portfolio ? `Total value ${money(portfolio.totalEquity)}` : undefined}
          className="inline-flex h-9 items-center gap-2 rounded-full border border-white/10 bg-[#1f1f22] px-3 text-white shadow-pill transition hover:bg-[#2a2a2e]"
        >
          <span className="flex h-5 w-5 items-center justify-center rounded-full bg-up text-[11px] font-bold text-white" aria-hidden>$</span>
          <span className="num text-sm font-bold">{portfolio ? money(portfolio.cash) : '—'}</span>
          <span className="sr-only">cash</span>
          <span className={`h-1.5 w-1.5 shrink-0 rounded-full ${status.stale ? 'bg-down' : 'bg-up'}`} title={status.stale ? 'Prices delayed' : status.lastTickAt ? `Live · updated ${timeAgo(status.lastTickAt)}` : 'Live'} />
        </Link>

        <button
          onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
          className="icon-btn hidden sm:inline-flex"
          title={theme === 'dark' ? 'Light mode' : 'Dark mode'}
          aria-label="Toggle theme"
        >
          {theme === 'dark' ? <SunIcon size={17} /> : <MoonIcon size={17} />}
        </button>
        <Link prefetch={false} href="/profile" aria-label="Your profile" className="ml-0.5 rounded-full transition hover:opacity-80">
          <Avatar avatarUrl={profile?.avatarUrl} name={profile?.displayName || profile?.username || '?'} size={34} />
        </Link>
      </div>
    </header>
  );
}
