import { describe, expect, it } from 'vitest';
import { EncryptJWT } from 'jose';
import { seal } from './auth';
import { readSession } from './session';

describe('readSession', () => {
  it('accepts a valid, unexpired session sealed by the app', async () => {
    const token = await seal({ userId: 'u1', accessToken: 't', expiresAt: Date.now() + 60_000 }, 60);
    expect((await readSession(token))?.userId).toBe('u1');
  });

  it('rejects an expired session', async () => {
    const token = await seal({ userId: 'u1', accessToken: 't', expiresAt: Date.now() - 1_000 }, 60);
    expect(await readSession(token)).toBeNull();
  });

  it('rejects a cookie encrypted with a different key (forged)', async () => {
    const forged = await new EncryptJWT({ userId: 'evil', accessToken: 't', expiresAt: Date.now() + 60_000 })
      .setProtectedHeader({ alg: 'dir', enc: 'A256GCM' })
      .encrypt(new TextEncoder().encode('ffffffffffffffffffffffffffffffff'));
    expect(await readSession(forged)).toBeNull();
  });

  it('rejects missing or garbage cookies', async () => {
    expect(await readSession(undefined)).toBeNull();
    expect(await readSession('x')).toBeNull();
  });
});
