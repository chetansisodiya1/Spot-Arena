import { describe, expect, it } from 'vitest';
import { safeNext, seal, unseal } from './auth';

describe('session helpers', () => {
  it('only accepts same-origin post-login destinations', () => {
    expect(safeNext('/#insights', 'http://localhost:3000')).toBe('/#insights');
    expect(safeNext('https://evil.test/', 'http://localhost:3000')).toBe('/');
    expect(safeNext('//evil.test', 'http://localhost:3000')).toBe('/');
    expect(safeNext(undefined, 'http://localhost:3000')).toBe('/');
  });

  it('seals and unseals session data', async () => {
    const token = await seal({ userId: 'user-1', accessToken: 'token-1' }, 60);
    const payload = await unseal<{ userId: string; accessToken: string }>(token);
    expect(payload?.userId).toBe('user-1');
    expect(payload?.accessToken).toBe('token-1');
  });

  it('rejects invalid sealed values', async () => {
    expect(await unseal('not-a-token')).toBeNull();
  });
});
