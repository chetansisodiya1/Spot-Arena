import { describe, expect, it } from 'vitest';
import { marketStreamUrl } from './features';

describe('marketStreamUrl', () => {
  it('uses the web proxy when no stream URL is configured', () => {
    expect(marketStreamUrl('BTC', undefined)).toBe('/api/proxy/api/v1/market/stream/prices?symbol=BTC');
    expect(marketStreamUrl('BTC', '  ')).toBe('/api/proxy/api/v1/market/stream/prices?symbol=BTC');
  });

  it('goes straight to the API when configured, ignoring a trailing slash', () => {
    expect(marketStreamUrl('ETH', 'https://api.example.com/')).toBe(
      'https://api.example.com/api/v1/market/stream/prices?symbol=ETH',
    );
  });
});
