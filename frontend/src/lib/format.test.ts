import { describe, expect, it } from 'vitest';
import { priceDigits } from './format';

describe('priceDigits', () => {
  it('uses cents for large prices and significant digits for tiny ones', () => {
    expect(priceDigits(91234.5)).toBe(2);
    expect(priceDigits(187.4)).toBe(3);
    expect(priceDigits(0.6231)).toBe(4);
    expect(priceDigits(0.0000085)).toBe(9);
    expect((0.0000085).toFixed(priceDigits(0.0000085))).toBe('0.000008500');
  });
});
