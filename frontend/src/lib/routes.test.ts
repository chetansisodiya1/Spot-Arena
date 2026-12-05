import { describe, expect, it } from 'vitest';
import { config } from '../middleware';
import { VIEWS, enabledViews, isEnabledView, navGroups, viewFromPath } from './routes';

describe('routes', () => {
  it('protects exactly the app sections in middleware', () => {
    expect([...config.matcher].sort()).toEqual(VIEWS.map((v) => `/${v}`).sort());
  });

  it('derives the section from the pathname', () => {
    expect(viewFromPath('/history')).toBe('history');
    expect(viewFromPath('/alerts')).toBe('alerts');
    expect(viewFromPath('/')).toBe('trade');
    expect(viewFromPath('/unknown')).toBe('trade');
  });

  it('hides social sections while social features are off', () => {
    expect(enabledViews(false)).not.toContain('friends');
    expect(enabledViews(false)).not.toContain('leaderboard');
    expect(enabledViews(false)).toContain('alerts');
    expect(isEnabledView('leaderboard', false)).toBe(false);
    expect(navGroups(false).map((g) => g.section)).not.toContain('Social');
  });

  it('serves every section while social features are on', () => {
    expect(enabledViews(true)).toEqual([...VIEWS]);
    expect(isEnabledView('friends', true)).toBe(true);
    expect(navGroups(true).find((g) => g.section === 'Social')?.items).toEqual(['friends', 'leaderboard']);
  });
});
