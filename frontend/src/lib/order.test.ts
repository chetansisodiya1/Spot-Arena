import { describe, expect, it } from 'vitest';
import {
  MAX_BUY_RESERVE_RATE,
  basePrice,
  fillPriceFor,
  floorQuantity,
  floorUsd,
  formatQuantity,
  formatUsdInput,
  plainNumber,
  quantityForBuyBudget,
  quantityForSellProceeds,
  slippageBps,
  totalFor,
  type OrderPriceInput,
} from './order';

const buyMarket = (mark: number): OrderPriceInput => ({ type: 'MARKET', side: 'buy', mark });
const sellMarket = (mark: number): OrderPriceInput => ({ type: 'MARKET', side: 'sell', mark });

describe('order estimates', () => {
  it('mirrors backend slippage and caps at 50 bps', () => {
    expect(slippageBps(1_000)).toBeCloseTo(10, 12);
    expect(slippageBps(5_000)).toBe(50);
    expect(slippageBps(100_000)).toBe(50);
    expect(fillPriceFor(buyMarket(1_000), 1)).toBeCloseTo(1_001, 10);
    expect(fillPriceFor(buyMarket(1_000), 10)).toBeCloseTo(1_005, 10);
    expect(fillPriceFor(sellMarket(1_000), 10)).toBeCloseTo(995, 10);
  });

  it('does not apply slippage to limit orders', () => {
    const limit: OrderPriceInput = { type: 'LIMIT', side: 'buy', mark: 1_000, limitPrice: 900 };
    expect(basePrice(limit)).toBe(900);
    expect(fillPriceFor(limit, 100)).toBe(900);
  });

  it('estimates stop orders from the trigger with slippage', () => {
    const stop: OrderPriceInput = { type: 'STOP', side: 'sell', mark: 1_000, stopPrice: 900 };
    expect(basePrice(stop)).toBe(900);
    expect(fillPriceFor(stop, 10)).toBeCloseTo(895.5, 8);
  });

  it('finds a buy quantity that costs no more than the budget', () => {
    const input = buyMarket(47_253.08);
    const budget = 10_000 * (1 - MAX_BUY_RESERVE_RATE);
    const qty = quantityForBuyBudget(budget, input);
    expect(qty).toBeGreaterThan(0);
    expect(totalFor(input, qty)).toBeLessThanOrEqual(budget);
    expect(totalFor(input, qty)).toBeGreaterThan(budget - 0.01);
  });

  it('keeps a max buy affordable at the old failing mark', () => {
    const input = buyMarket(47_253.08);
    const oldCash = 11_495.00859992893;
    const qty = quantityForBuyBudget(oldCash, input);
    expect(totalFor(input, qty)).toBeLessThanOrEqual(oldCash);
  });

  it('spends the full budget on sub-dollar coins', () => {
    const input = buyMarket(0.1);
    const qty = quantityForBuyBudget(100, input);
    expect(qty).toBeGreaterThan(990);
    expect(totalFor(input, qty)).toBeLessThanOrEqual(100);
    expect(totalFor(input, qty)).toBeGreaterThan(99.99);
  });

  it('finds a sell quantity that reaches the requested proceeds', () => {
    const input = sellMarket(1_000);
    const qty = quantityForSellProceeds(990, input);
    expect(qty).toBeGreaterThan(0);
    expect(totalFor(input, qty)).toBeLessThanOrEqual(990);
    expect(totalFor(input, qty)).toBeGreaterThan(989.999);
  });

  it('keeps tiny quantities (no 8-decimal truncation to zero)', () => {
    const qty = quantityForBuyBudget(0.0001, buyMarket(47_253.08));
    expect(qty).toBeGreaterThan(0);
    expect(qty).toBeLessThan(1e-8);
    expect(formatQuantity(qty)).not.toContain('e');
    expect(plainNumber(2.116e-9)).toBe('0.000000002116');
  });
});

describe('flooring and formatting helpers', () => {
  it('floors instead of rounding up', () => {
    expect(floorQuantity(0.12345678999)).toBeLessThanOrEqual(0.12345678999);
    expect(floorUsd(0.29)).toBe(0.29);
    expect(floorUsd(11495.0086)).toBe(11495);
    expect(floorUsd(0.0001)).toBe(0.0001);
  });

  it('formats inputs without scientific notation', () => {
    expect(formatUsdInput(11495.0086)).toBe('11495');
    expect(formatUsdInput(0.005)).toBe('0.005');
    expect(plainNumber(188)).toBe('188');
    expect(plainNumber(0)).toBe('');
  });
});
