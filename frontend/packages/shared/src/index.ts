export type Side = 'buy' | 'sell';
export type Direction = 'LONG' | 'SHORT';
export type MarketType = 'SPOT' | 'MARGIN' | 'PERP';
export type OrderType =
  | 'MARKET' | 'LIMIT' | 'STOP' | 'STOP_LIMIT' | 'TAKE_PROFIT'
  | 'STOP_LOSS' | 'TRAILING_STOP' | 'OCO';
export type OrderStatus = 'PENDING' | 'OPEN' | 'FILLED' | 'CANCELLED' | 'REJECTED' | 'TRIGGERED';
export type FeedSource = 'binance' | 'coinbase' | 'rest';

export interface Ticker {
  symbol: string;
  name: string;
  /** Coin logo (exchange CDN). Sent in snapshots, omitted from streamed price updates. */
  iconUrl?: string;
  price: number;
  change24h: number;
  high24h: number;
  low24h: number;
  volume24h: number;
  bid: number;
  ask: number;
  ts: number;
  source: FeedSource;
}

export interface FeedStatus {
  source: FeedSource;
  stale: boolean;
  lastTickAt: number | null;
}

export interface DepthLevel {
  price: number;
  quantity: number;
}

export interface DepthView {
  symbol: string;
  bids: DepthLevel[];
  asks: DepthLevel[];
  ts: number;
}

export interface TradeView {
  id: number;
  symbol: string;
  price: number;
  quantity: number;
  maker: boolean;
  ts: number;
}

export interface Candle {
  time: number;
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface CreateOrderDto {
  symbol: string;
  side: Side;
  quantity: number;
  idempotencyKey: string;
  type?: OrderType;
  direction?: Direction;
  leverage?: number;
  limitPrice?: number;
  stopPrice?: number;
  takeProfitPrice?: number;
  stopLossPrice?: number;
  trailPercent?: number;
  strategyTagId?: string;
  marketType?: MarketType;
}

export interface StrategyTagView {
  id: string;
  name: string;
  color: string;
}

export interface DcaPlanView {
  id: string;
  symbol: string;
  fiatAmount: number;
  interval: 'DAILY' | 'WEEKLY' | 'MONTHLY';
  nextRunAt: string;
  status: 'ACTIVE' | 'PAUSED' | 'CANCELLED';
  tagId: string | null;
}

export interface DcaRunView {
  id: string;
  planId: string;
  executedAt: string;
  symbol: string;
  status: string;
  quantity: number | null;
  price: number | null;
  error: string | null;
}

export interface TagStatsView {
  id: string;
  name: string;
  color: string;
  trades: number;
  wins: number;
  realizedPnl: number;
  unrealizedPnl: number;
}

export interface FillReceipt {
  orderId: string;
  status: OrderStatus;
  orderType: OrderType;
  fillPrice: number;
  notional: number;
  fee: number;
  newCash: number;
  newPosition: PositionView | null;
  realizedPnl: number;
}

export interface OpenOrderView {
  id: string;
  symbol: string;
  side: Side;
  type: OrderType;
  quantity: number;
  price: number | null;
  stopPrice: number | null;
  takeProfitPrice: number | null;
  stopLossPrice: number | null;
  trailPercent: number | null;
  status: OrderStatus;
  createdAt: string;
}

export interface PositionView {
  id: string;
  symbol: string;
  /** Needed to close the exact position (spot vs margin/perp books are separate). */
  marketType: MarketType;
  quantity: number;
  averageEntry: number;
  marketPrice: number;
  marketValue: number;
  unrealizedPnl: number;
  direction: Direction;
  leverage: number;
  liquidationPrice: number | null;
  takeProfitPrice: number | null;
  stopLossPrice: number | null;
}

/** Everything the dashboard polls, in one response: GET /api/v1/account. */
export interface AccountView {
  portfolio: PortfolioView;
  history: PagedView<FillView>;
  openOrders: OpenOrderView[];
}

export interface PortfolioView {
  cash: number;
  holdings: PositionView[];
  totalEquity: number;
  unrealizedPnl: number;
  realizedPnl: number;
}

export interface FillView {
  id: string;
  symbol: string;
  side: Side;
  quantity: number;
  price: number;
  notional: number;
  fee: number;
  realizedPnl: number;
  createdAt: string;
}

export interface UserView {
  id: string;
  email: string;
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  /** True until the user picks their own username (first-login onboarding). */
  needsUsername: boolean;
}

/** Usernames: 3–20 chars, lowercase letters, digits and underscores. */
export const USERNAME_PATTERN = /^[a-z0-9_]{3,20}$/;
export const RESERVED_USERNAMES = ['admin', 'administrator', 'papermarket', 'support', 'help', 'root', 'system', 'me', 'profile', 'settings', 'api', 'null', 'undefined'];

/** Built-in avatars: the PaperMarket pixel buddy, `buddy:<colour>` or `buddy:<colour>:<accessory>`. */
export const AVATAR_COLORS = ['sky', 'grape', 'lime', 'sunset', 'rose', 'mint', 'gold', 'ink', 'ocean', 'berry', 'forest', 'sand'] as const;
export const AVATAR_ACCESSORIES = ['none', 'cap', 'glasses', 'crown', 'headphones', 'party', 'beanie', 'bow'] as const;
export type AvatarColor = (typeof AVATAR_COLORS)[number];
export type AvatarAccessory = (typeof AVATAR_ACCESSORIES)[number];
/** Kept for older callers: the plain colour presets. */
export const AVATAR_PRESETS = AVATAR_COLORS;
export type AvatarPreset = AvatarColor;

export const AVATAR_TOKEN_PATTERN = new RegExp(`^buddy:(${AVATAR_COLORS.join('|')})(?::(${AVATAR_ACCESSORIES.join('|')}))?$`);

export function avatarToken(color: AvatarColor, accessory: AvatarAccessory = 'none'): string {
  return accessory === 'none' ? `buddy:${color}` : `buddy:${color}:${accessory}`;
}

/** Parses a `buddy:` token; returns null for photos, initials or unknown values. */
export function parseAvatar(token: string | null | undefined): { color: AvatarColor; accessory: AvatarAccessory } | null {
  const match = token ? AVATAR_TOKEN_PATTERN.exec(token) : null;
  return match ? { color: match[1] as AvatarColor, accessory: (match[2] as AvatarAccessory) ?? 'none' } : null;
}

export interface ProfileView {
  id: string;
  email: string;
  username: string;
  displayName: string | null;
  /** `buddy:<preset>`, an external image URL (from sign-in), or null for initials. */
  avatarUrl: string | null;
  bio: string | null;
  country: string | null;
  profileVisibility: 'public' | 'private';
  needsUsername: boolean;
  joinedAt: string;
}

export interface TraderStatsView {
  equity: number | null;
  returnPct: number | null;
  rank: number | null;
  trades: number;
  winRate: number | null;
}

export interface TraderProfileView {
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  bio: string | null;
  country: string | null;
  joinedAt: string;
  isMe: boolean;
  stats: TraderStatsView;
}

export type ErrorCode =
  | 'VALIDATION_ERROR'
  | 'UNAUTHENTICATED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'CONFLICT'
  | 'INSUFFICIENT_FUNDS'
  | 'INSUFFICIENT_HOLDINGS'
  | 'INVALID_ORDER_STATE'
  | 'IDEMPOTENCY_CONFLICT'
  | 'RATE_LIMITED'
  | 'UPSTREAM_UNAVAILABLE'
  | 'INTERNAL_ERROR';

export interface ApiError {
  code: ErrorCode | string;
  message: string;
  requestId?: string;
  details?: unknown;
}

export interface PagedView<T> {
  items: T[];
  limit: number;
  offset: number;
  hasMore: boolean;
}

/** Featured markets: always-on order book/trade/candle streams and the Coinbase fallback set.
 *  Every other Binance USDT pair is listed too (see MarketService.loadUniverse). */
export const COINS = [
  { symbol: 'BTCUSDT', display: 'BTC', name: 'Bitcoin', coinGeckoId: 'bitcoin', decimals: 8 },
  { symbol: 'ETHUSDT', display: 'ETH', name: 'Ethereum', coinGeckoId: 'ethereum', decimals: 8 },
  { symbol: 'SOLUSDT', display: 'SOL', name: 'Solana', coinGeckoId: 'solana', decimals: 8 },
  { symbol: 'BNBUSDT', display: 'BNB', name: 'BNB', coinGeckoId: 'binancecoin', decimals: 8 },
  { symbol: 'XRPUSDT', display: 'XRP', name: 'XRP', coinGeckoId: 'ripple', decimals: 6 },
  { symbol: 'DOGEUSDT', display: 'DOGE', name: 'Dogecoin', coinGeckoId: 'dogecoin', decimals: 8 },
  { symbol: 'ADAUSDT', display: 'ADA', name: 'Cardano', coinGeckoId: 'cardano', decimals: 6 },
  { symbol: 'AVAXUSDT', display: 'AVAX', name: 'Avalanche', coinGeckoId: 'avalanche-2', decimals: 8 },
] as const;

/* ── Daily quests ─────────────────────────────────────────── */

export type QuestMetric = 'login' | 'trades' | 'coins' | 'volume' | 'converts' | 'completed';

export interface QuestDefinition {
  id: string;
  title: string;
  description: string;
  metric: QuestMetric;
  target: number;
  /** Paper USD value of the coin paid out when claimed. */
  reward: number;
}

/** Resets every day at 00:00 UTC. Each reward is a random popular coin worth `reward` paper USD. */
export const DAILY_QUESTS: QuestDefinition[] = [
  { id: 'checkin', title: 'Daily check-in', description: 'Open PaperMarket today', metric: 'login', target: 1, reward: 0.5 },
  { id: 'first_trade', title: 'First trade', description: 'Buy or sell any coin', metric: 'trades', target: 1, reward: 0.5 },
  { id: 'five_trades', title: 'Active trader', description: 'Make 5 trades today', metric: 'trades', target: 5, reward: 1 },
  { id: 'explorer', title: 'Explorer', description: 'Trade 3 different coins', metric: 'coins', target: 3, reward: 0.75 },
  { id: 'big_mover', title: 'Big mover', description: 'Trade $250 in total today', metric: 'volume', target: 250, reward: 1 },
  { id: 'swap', title: 'Swap it', description: 'Convert one coin to another', metric: 'converts', target: 1, reward: 0.5 },
  { id: 'master', title: 'Quest master', description: 'Finish every other quest today', metric: 'completed', target: 6, reward: 2 },
];

/** Quest rewards are paid in one of these, picked at random from those with a live price. */
export const QUEST_REWARD_COINS = ['BTC', 'ETH', 'SOL', 'BNB', 'XRP', 'DOGE', 'ADA', 'AVAX', 'LINK', 'SUI'] as const;

export interface QuestView extends QuestDefinition {
  progress: number;
  completed: boolean;
  claimed: boolean;
  /** What was paid out, once claimed (null for claims from before coin rewards). */
  rewardSymbol: string | null;
  rewardQuantity: number | null;
}

/** POST /quests/:id/claim: the refreshed board plus what was just paid out. */
export interface QuestClaimView extends QuestBoardView {
  paid: { symbol: string; quantity: number; valueUsd: number };
}

export interface QuestBoardView {
  /** UTC day, YYYY-MM-DD. */
  day: string;
  /** When today's quests reset (ISO time). */
  resetsAt: string;
  quests: QuestView[];
  /** Rewards still waiting to be claimed today. */
  unclaimed: number;
  earnedToday: number;
}

/* ── Live leaderboard ─────────────────────────────────────── */

export type LeaderboardSort = 'profit' | 'return' | 'cash' | 'holding';

export interface LiveLeaderboardEntry {
  rank: number;
  userId: string;
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  cash: number;
  equity: number;
  /** Equity minus everything put in (starting cash, top-ups, quest rewards, transfers). */
  profit: number;
  returnPct: number;
  /** Only for `sort=holding`: how much of the coin they hold, and its value. */
  holdingQty?: number;
  holdingValue?: number;
  isMe: boolean;
}

export interface LiveLeaderboardView {
  sort: LeaderboardSort;
  symbol: string | null;
  updatedAt: string;
  entries: LiveLeaderboardEntry[];
  /** The viewer's own row when they're ranked but outside the returned page. */
  me: LiveLeaderboardEntry | null;
}

/** Trading is fee-free. */
export const TRADE_FEE_RATE = 0;
/** Converting one coin to another costs 0.5% of the value, capped at $3. */
export const CONVERT_FEE_RATE = 0.005;
export const CONVERT_FEE_CAP_USD = 3;

export function convertFeeUsd(valueUsd: number): number {
  return Math.min(Math.max(0, valueUsd) * CONVERT_FEE_RATE, CONVERT_FEE_CAP_USD);
}

export interface ConvertQuote {
  from: string;
  to: string;
  /** Amount of `from` being converted. */
  amount: number;
  /** Units of `to` per 1 `from`, at the live market rate. */
  rate: number;
  valueUsd: number;
  feeUsd: number;
  /** Units of `to` received after the fee. */
  receive: number;
  quotedAt: number;
}

export interface ConvertReceipt extends ConvertQuote {
  newFromBalance: number;
  newToBalance: number;
}

/** Maintenance margin rate used for liquidation prices (server and client previews share it). */
export const MAINTENANCE_RATE = 0.005;

/** Liquidation price for a leveraged position. Mirrors the server's Decimal implementation. */
export function estimateLiquidationPrice(entry: number, leverage: number, direction: Direction): number | null {
  if (!(leverage > 1) || !(entry > 0)) return null;
  const base = 1 / leverage;
  return direction === 'SHORT' ? entry * (1 + base - MAINTENANCE_RATE) : entry * (1 - base + MAINTENANCE_RATE);
}

/** Paper balance every new (or reset) account starts with, in USDC. */
export const STARTING_CASH = 100;

export interface StreakView {
  currentDays: number;
  longestDays: number;
  lastActivityDate: string | null;
  freezesRemaining: number;
  totalActiveDays: number;
  points: number;
  todayActive: boolean;
  rewards: { id: string; daysRequired: number; description: string; claimed: boolean }[];
}

export interface StakingPositionView {
  id: string;
  symbol: string;
  amount: number;
  apr: number;
  accrued: number;
  status: string;
  startedAt: string;
}

export interface GridBotView {
  id: string;
  symbol: string;
  lowerPrice: number;
  upperPrice: number;
  gridCount: number;
  amountPerGrid: number;
  status: string;
  realizedPnl: number;
}

export interface LeaderboardEntryView {
  rank: number;
  userId: string;
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  equity: number;
  pnlPct: number;
  isMe?: boolean;
}

export interface FriendView {
  id: string;
  userId: string;
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED';
  direction: 'incoming' | 'outgoing';
}

export interface TransferView {
  id: string;
  symbol: string;
  quantity: number;
  fee: number;
  note: string | null;
  createdAt: string;
  counterparty: string;
  direction: 'sent' | 'received';
}

/** Paper cash bought with real money: $1 paid = $100 of paper cash. */
export const CASH_PER_USD = 100;
/** Per-purchase limits, in real US dollars (whole dollars). */
export const TOPUP_MIN_USD = 1;
export const TOPUP_MAX_USD = 100;

/** Paper cash for a real-dollar amount, or null if the amount isn't allowed. */
export function paperCashFor(usd: number): number | null {
  if (!Number.isInteger(usd) || usd < TOPUP_MIN_USD || usd > TOPUP_MAX_USD) return null;
  return usd * CASH_PER_USD;
}

export interface PaymentConfigView {
  /** `dodo`: real checkout. `mock`: development only, no charge. `none`: buying is unavailable. */
  gateway: 'dodo' | 'mock' | 'none';
  /** True while Dodo runs in test mode (test cards, no real charge). */
  testMode: boolean;
  cashPerUsd: number;
  minUsd: number;
  maxUsd: number;
}

export interface CheckoutView {
  order: PaymentOrderView;
  /** Hosted checkout to redirect to; null for the mock gateway. */
  checkoutUrl: string | null;
}

export interface PaymentOrderView {
  id: string;
  gateway: string;
  status: 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED' | 'EXPIRED';
  fiatAmount: number;
  fiatCurrency: string;
  symbol: string;
  cryptoQuantity: number;
  priceAtPurchase: number;
  checkoutUrl: string | null;
  createdAt: string;
  paidAt: string | null;
}

export interface AlertView {
  id: string;
  symbol: string;
  condition: 'ABOVE' | 'BELOW' | 'PCT_CHANGE';
  targetValue: number;
  status: string;
  createdAt: string;
  triggeredAt: string | null;
}

export interface NotificationView {
  id: string;
  type: string;
  title: string;
  body: string | null;
  read: boolean;
  createdAt: string;
}

export interface ActivityView {
  id: string;
  userId: string;
  username: string;
  type: string;
  data: Record<string, unknown>;
  createdAt: string;
}

export interface CopyRelationshipView {
  id: string;
  leaderId: string;
  leaderName: string;
  allocation: number;
  status: string;
}

export interface BadgeView {
  id: string;
  code: string;
  name: string;
  description: string;
  icon: string;
  earnedAt: string | null;
}

export interface PerformanceView {
  totalReturn: number;
  maxDrawdown: number;
  winRate: number;
  profitFactor: number;
  sharpe: number;
  avgWin: number;
  avgLoss: number;
  trades: number;
  exposurePct: number;
}

export interface TaxLotView {
  symbol: string;
  quantity: number;
  costBasis: number;
  proceeds: number;
  gain: number;
  acquiredAt: string;
  soldAt: string | null;
}

export interface FundingEventView {
  id: string;
  symbol: string;
  side: string;
  rate: number;
  amount: number;
  executedAt: string;
}
