import { SOCIAL_ENABLED } from './features';

/** App sections. Each one is a real URL: /trade, /watchlist, … (shared by server routes, middleware and the client shell). */
export const VIEWS = ['trade', 'markets', 'watchlist', 'convert', 'quests', 'portfolio', 'history', 'insights', 'wallet', 'alerts', 'friends', 'leaderboard', 'profile'] as const;
export type View = (typeof VIEWS)[number];

/** Sections that only exist while social features are switched on. */
export const SOCIAL_VIEWS: readonly View[] = ['friends', 'leaderboard'];

export const VIEW_LABEL: Record<View, string> = {
  trade: 'Trade',
  markets: 'Markets',
  watchlist: 'Watchlist',
  convert: 'Convert',
  quests: 'Daily quests',
  portfolio: 'Portfolio',
  history: 'History',
  insights: 'Insights',
  wallet: 'Wallet',
  alerts: 'Alerts',
  friends: 'Friends',
  leaderboard: 'Leaderboard',
  profile: 'Profile',
};

export function isViewEnabled(view: View, social = SOCIAL_ENABLED): boolean {
  return social || !SOCIAL_VIEWS.includes(view);
}

/** The sections this build serves. */
export function enabledViews(social = SOCIAL_ENABLED): View[] {
  return VIEWS.filter((view) => isViewEnabled(view, social));
}

/** Sidebar grouping (Profile lives on the account chip at the bottom of the sidebar). */
export function navGroups(social = SOCIAL_ENABLED): { section: string | null; items: View[] }[] {
  const groups = [
    { section: null, items: ['trade', 'markets', 'watchlist', 'convert', 'quests'] as View[] },
    { section: 'Account', items: ['portfolio', 'history', 'insights', 'wallet', 'alerts'] as View[] },
    { section: 'Social', items: ['friends', 'leaderboard'] as View[] },
  ];
  return groups
    .map((group) => ({ ...group, items: group.items.filter((view) => isViewEnabled(view, social)) }))
    .filter((group) => group.items.length > 0);
}

export const NAV_GROUPS = navGroups();

export const HOME_ROUTE = '/trade';

export function isView(value: unknown): value is View {
  return typeof value === 'string' && (VIEWS as readonly string[]).includes(value);
}

/** A known section that this build serves (disabled social sections 404). */
export function isEnabledView(value: unknown, social = SOCIAL_ENABLED): value is View {
  return isView(value) && isViewEnabled(value, social);
}

export function viewFromPath(pathname: string | null): View {
  const first = pathname?.split('/')[1];
  return isEnabledView(first) ? first : 'trade';
}
