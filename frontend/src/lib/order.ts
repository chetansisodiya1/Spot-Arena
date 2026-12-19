import type { OrderType, Side } from '@spotarena/shared';

/** Mirrors backend `TradingMath`: slippage grows linearly with notional and caps at 50 bps ($5,000). */
export const MAX_SLIPPAGE_BPS = 50;
/** Backend rejects quantities below 1e-12. */
export const MIN_ORDER_QUANTITY = 1e-12;
/** Headroom left on a "Max" buy so a live-price tick between preview and fill cannot overdraw cash. */
export const MAX_BUY_RESERVE_RATE = 0.001;

const SLIPPAGE_TYPES: ReadonlySet<OrderType> = new Set([
  'MARKET', 'STOP', 'TAKE_PROFIT', 'STOP_LOSS', 'TRAILING_STOP',
]);

export interface OrderPriceInput {
  type: OrderType;
  side: Side;
  /** Live mark price. */
  mark: number;
  limitPrice?: number;
  stopPrice?: number;
}

/** Price the estimate is based on: the limit for LIMIT orders, the trigger for STOP orders, else live. */
export function basePrice(input: OrderPriceInput): number {
  if (input.type === 'LIMIT') return Number(input.limitPrice) > 0 ? Number(input.limitPrice) : 0;
  if (input.type === 'STOP') return Number(input.stopPrice) > 0 ? Number(input.stopPrice) : 0;
  return Number.isFinite(input.mark) && input.mark > 0 ? input.mark : 0;
}

export function slippageBps(notionalUsd: number): number {
  if (!Number.isFinite(notionalUsd) || notionalUsd <= 0) return 0;
  return Math.min(MAX_SLIPPAGE_BPS, notionalUsd / 100);
}

export function usesSlippage(type: OrderType): boolean {
  return SLIPPAGE_TYPES.has(type);
}

/** Estimated fill price for a quantity, mirroring the backend's simulated execution price. */
export function fillPriceFor(input: OrderPriceInput, quantity: number): number {
  const base = basePrice(input);
  if (!(base > 0)) return 0;
  if (!usesSlippage(input.type) || !(quantity > 0)) return base;
  const rate = slippageBps(quantity * base) / 10_000;
  return input.side === 'buy' ? base * (1 + rate) : base * (1 - rate);
}

export function totalFor(input: OrderPriceInput, quantity: number): number {
  if (!(quantity > 0)) return 0;
  return quantity * fillPriceFor(input, quantity);
}

/** Floors to significant digits (not decimal places) so tiny quantities survive and large ones stay exact enough. */
export function floorQuantity(value: number, significantDigits = 12): number {
  if (!Number.isFinite(value) || value <= 0) return 0;
  const plain = plainNumber(value);
  const [integerPart, fractionPart = ''] = plain.split('.');
  const digits = `${integerPart}${fractionPart}`;
  const firstSignificant = digits.search(/[1-9]/);
  if (firstSignificant === -1) return 0;
  const cut = firstSignificant + significantDigits;
  if (cut >= digits.length) return value;
  const kept = digits.slice(0, cut);
  if (cut <= integerPart.length) {
    return Number(`${kept}${'0'.repeat(integerPart.length - cut)}`) || 0;
  }
  return Number(`${kept.slice(0, integerPart.length)}.${kept.slice(integerPart.length)}`) || 0;
}

function floorToDecimalPlaces(value: number, decimals: number): number {
  if (!Number.isFinite(value) || value <= 0) return 0;
  const [integerPart, fractionPart = ''] = plainNumber(value).split('.');
  if (fractionPart.length <= decimals) return value;
  if (decimals === 0) return Number(integerPart) || 0;
  return Number(`${integerPart}.${fractionPart.slice(0, decimals)}`) || 0;
}

/** Largest quantity whose estimated buy cost does not exceed `budget`. */
export function quantityForBuyBudget(budget: number, input: OrderPriceInput): number {
  const base = basePrice(input);
  if (!(budget > 0) || !(base > 0)) return 0;
  if (!usesSlippage(input.type)) return floorQuantity(budget / base);
  let lo = 0;
  let hi = budget;
  for (let i = 0; i < 80; i++) {
    const mid = (lo + hi) / 2;
    const cost = mid * (1 + slippageBps(mid) / 10_000);
    if (cost <= budget) lo = mid; else hi = mid;
  }
  return floorQuantity(lo / base);
}

/** Largest quantity whose estimated sell proceeds reach `target`. */
export function quantityForSellProceeds(target: number, input: OrderPriceInput): number {
  const base = basePrice(input);
  if (!(target > 0) || !(base > 0)) return 0;
  if (!usesSlippage(input.type)) return floorQuantity(target / base);
  let lo = 0;
  let hi = target / (1 - MAX_SLIPPAGE_BPS / 10_000);
  for (let i = 0; i < 80; i++) {
    const mid = (lo + hi) / 2;
    const proceeds = mid * (1 - slippageBps(mid) / 10_000);
    if (proceeds >= target) hi = mid; else lo = mid;
  }
  return floorQuantity(hi / base);
}

/** USD amounts shown in the ticket: whole cents normally, more precision for sub-dollar amounts. */
export function floorUsd(value: number): number {
  if (!Number.isFinite(value) || value <= 0) return 0;
  if (value >= 1) return floorToDecimalPlaces(value, 2);
  return floorQuantity(value, 8);
}

/** Formats a positive number without exponent notation (e.g. 1e-9 → "0.000000001"). */
export function plainNumber(value: number): string {
  if (!Number.isFinite(value) || value === 0) return '';
  const text = String(value);
  if (!/e/i.test(text)) return text;
  const [mantissa, exponentText] = text.toLowerCase().split('e');
  const exponent = Number(exponentText);
  const negative = mantissa.startsWith('-');
  const [integerPart, fractionPart = ''] = mantissa.replace('-', '').split('.');
  const digits = `${integerPart}${fractionPart}`;
  const point = integerPart.length + exponent;
  let out: string;
  if (point <= 0) out = `0.${'0'.repeat(-point)}${digits}`;
  else if (point >= digits.length) out = `${digits}${'0'.repeat(point - digits.length)}`;
  else out = `${digits.slice(0, point)}.${digits.slice(point)}`;
  return `${negative ? '-' : ''}${out}`.replace(/(\.\d*?)0+$/, '$1').replace(/\.$/, '');
}

export function formatQuantity(value: number): string {
  return plainNumber(value);
}

export function formatUsdInput(value: number): string {
  return plainNumber(floorUsd(value));
}
