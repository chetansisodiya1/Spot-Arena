'use client';

import { useEffect, useMemo, useState } from 'react';
import { STARTING_CASH, parseAvatar, type ProfileView, type TraderProfileView } from '@papermarket/shared';
import { money } from '@/lib/format';
import { applyTheme, toggleCompact, useTheme } from '@/lib/theme';
import { useUsernameCheck } from '@/hooks/useUsernameCheck';
import type { DashboardView } from '@/hooks/useDashboard';
import Avatar from './Avatar';
import AvatarPicker from './AvatarPicker';
import { CheckIcon } from './Icons';
import { SOCIAL_ENABLED } from '@/lib/features';

type Props = Pick<DashboardView, 'profile' | 'updateProfile' | 'notify' | 'resetAccount' | 'busy'>;

/** Country options from the browser's own region names (no big bundled list). */
function useCountries(): { code: string; name: string }[] {
  return useMemo(() => {
    if (typeof Intl === 'undefined' || !('DisplayNames' in Intl)) return [];
    const names = new Intl.DisplayNames(['en'], { type: 'region' });
    const list: { code: string; name: string }[] = [];
    for (let a = 65; a <= 90; a++) {
      for (let b = 65; b <= 90; b++) {
        const code = String.fromCharCode(a, b);
        try {
          const name = names.of(code);
          if (name && name !== code && !/unknown/i.test(name)) list.push({ code, name });
        } catch { /* not a region */ }
      }
    }
    return list.sort((x, y) => x.name.localeCompare(y.name));
  }, []);
}

const flag = (code: string | null) =>
  code ? String.fromCodePoint(...[...code.toUpperCase()].map((c) => 0x1f1e6 + c.charCodeAt(0) - 65)) : '';

export default function ProfilePanel({ profile, updateProfile, notify, resetAccount, busy }: Props) {
  const countries = useCountries();
  const [theme] = useTheme();
  const [form, setForm] = useState({ displayName: '', username: '', bio: '', country: '', avatarUrl: null as string | null });
  const [saving, setSaving] = useState(false);
  const [stats, setStats] = useState<TraderProfileView['stats'] | null>(null);
  const [unit, setUnit] = useState<'usd' | 'coin'>('usd');
  const [confirmReset, setConfirmReset] = useState(false);
  const status = useUsernameCheck(form.username, profile?.username);

  useEffect(() => {
    if (!profile) return;
    setForm({ displayName: profile.displayName ?? '', username: profile.username, bio: profile.bio ?? '', country: profile.country ?? '', avatarUrl: profile.avatarUrl });
    fetch(`/api/proxy/api/v1/traders/${encodeURIComponent(profile.username)}`)
      .then((r) => (r.ok ? r.json() : null))
      .then((body: TraderProfileView | null) => setStats(body?.stats ?? null))
      .catch(() => undefined);
  }, [profile]);
  useEffect(() => {
    try { setUnit(localStorage.getItem('pm-amount-unit') === 'coin' ? 'coin' : 'usd'); } catch { /* ignore */ }
  }, []);

  if (!profile) return <div className="panel h-64 animate-pulse" />;

  const dirty =
    form.displayName !== (profile.displayName ?? '') || form.username !== profile.username || form.bio !== (profile.bio ?? '') ||
    form.country !== (profile.country ?? '') || form.avatarUrl !== profile.avatarUrl;
  const canSave = dirty && status.state !== 'invalid' && status.state !== 'checking' && !saving;

  async function save(): Promise<void> {
    if (!profile || !canSave) return;
    setSaving(true);
    const patch: Parameters<typeof updateProfile>[0] = {};
    if (form.displayName !== (profile.displayName ?? '')) patch.displayName = form.displayName.trim();
    if (form.username !== profile.username) patch.username = form.username.trim().toLowerCase();
    if (form.bio !== (profile.bio ?? '')) patch.bio = form.bio;
    if (form.country !== (profile.country ?? '')) patch.country = form.country || null;
    if (form.avatarUrl !== profile.avatarUrl && (form.avatarUrl === null || parseAvatar(form.avatarUrl))) patch.avatarUrl = form.avatarUrl;
    const result = await updateProfile(patch);
    setSaving(false);
    notify(result.ok ? 'success' : 'error', result.ok ? 'Profile saved' : 'Could not save', result.message);
  }

  async function setVisibility(visible: boolean): Promise<void> {
    const result = await updateProfile({ profileVisibility: visible ? 'public' : 'private' });
    notify(result.ok ? 'success' : 'error', result.ok ? (visible ? 'You’re on the leaderboard' : 'Hidden from the leaderboard') : 'Could not update', result.message);
  }

  function setAmountUnit(next: 'usd' | 'coin'): void {
    setUnit(next);
    try { localStorage.setItem('pm-amount-unit', next); } catch { /* ignore */ }
  }

  const name = form.displayName || form.username;
  const isPublic = profile.profileVisibility === 'public';
  const photo = profile.avatarUrl && !parseAvatar(profile.avatarUrl) ? profile.avatarUrl : null;

  return (
    <div className="grid items-start gap-4 lg:grid-cols-[340px_minmax(0,1fr)]">
      {/* identity card */}
      <aside className="panel overflow-hidden lg:sticky lg:top-20">
        <div className="relative h-24 bg-ink"><div className="absolute inset-0 halftone opacity-60" /></div>
        <div className="relative -mt-12 px-6 pb-6">
          <Avatar avatarUrl={form.avatarUrl} name={name} size={88} className="ring-4 ring-panel" />
          <h2 className="mt-3 text-xl font-bold tracking-[-0.02em] text-ink">{name} {flag(form.country || null)}</h2>
          <p className="text-sm text-muted">@{form.username}</p>
          {form.bio && <p className="mt-3 text-sm leading-relaxed text-inksoft">{form.bio}</p>}
          <div className="mt-4 flex flex-wrap gap-2 text-xs">
            {SOCIAL_ENABLED && <span className={`chip ${isPublic ? 'text-up' : ''}`}>{isPublic ? 'On the leaderboard' : 'Private'}</span>}
            <span className="chip">Joined {new Date(profile.joinedAt).toLocaleDateString(undefined, { month: 'short', year: 'numeric' })}</span>
          </div>
          <dl className="mt-5 grid grid-cols-2 gap-3 border-t border-border pt-5">
            <Stat label="Return" value={stats?.returnPct != null ? (Math.abs(stats.returnPct) < 0.005 ? '0.00%' : `${stats.returnPct > 0 ? '+' : ''}${stats.returnPct.toFixed(2)}%`) : '—'} tone={stats?.returnPct != null ? (stats.returnPct >= 0 ? 'up' : 'down') : undefined} />
            {SOCIAL_ENABLED
              ? <Stat label="Rank" value={stats?.rank ? `#${stats.rank}` : '—'} />
              : <Stat label="Equity" value={stats?.equity != null ? money(stats.equity) : '—'} />}
            <Stat label="Trades" value={String(stats?.trades ?? 0)} />
            <Stat label="Win rate" value={stats?.winRate != null ? `${stats.winRate.toFixed(0)}%` : '—'} />
          </dl>
        </div>
      </aside>

      <div className="space-y-4">
        <section className="panel p-6">
          <h2 className="text-[15px] font-semibold text-ink">Profile</h2>
          <div className="mt-5">
            <AvatarPicker value={form.avatarUrl} onChange={(token) => setForm({ ...form, avatarUrl: token })} name={name} photo={photo} allowInitials />
          </div>

          <div className="mt-5 grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="displayName" className="label">Display name</label>
              <input id="displayName" className="input" maxLength={40} value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} placeholder="How your name appears" />
            </div>
            <div>
              <label htmlFor="username" className="label">Username</label>
              <div className="relative">
                <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-faint">@</span>
                <input id="username" className="input pl-8 pr-9" maxLength={20} spellCheck={false} value={form.username}
                  onChange={(e) => setForm({ ...form, username: e.target.value.toLowerCase().replace(/\s/g, '_') })} />
                <span className="absolute right-3 top-1/2 -translate-y-1/2">
                  {status.state === 'ok' && form.username !== profile.username && <span className="text-up"><CheckIcon size={16} /></span>}
                  {status.state === 'checking' && <span className="block h-3.5 w-3.5 animate-spin rounded-full border-2 border-border border-t-ink" />}
                </span>
              </div>
              {status.state === 'invalid' && <p className="mt-1.5 text-xs text-down">{status.reason}</p>}
            </div>
            <div className="sm:col-span-2">
              <label htmlFor="bio" className="label">Bio <span className="text-faint">({form.bio.length}/200)</span></label>
              <textarea id="bio" className="input min-h-[84px] resize-y" maxLength={200} value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} placeholder="Your trading style, in a sentence." />
            </div>
            <div>
              <label htmlFor="country" className="label">Country</label>
              <select id="country" className="input" value={form.country} onChange={(e) => setForm({ ...form, country: e.target.value })}>
                <option value="">Not shown</option>
                {countries.map((c) => <option key={c.code} value={c.code}>{flag(c.code)} {c.name}</option>)}
              </select>
            </div>
          </div>

          <div className="mt-6 flex items-center justify-end gap-3">
            {dirty && <button onClick={() => profile && setForm({ displayName: profile.displayName ?? '', username: profile.username, bio: profile.bio ?? '', country: profile.country ?? '', avatarUrl: profile.avatarUrl })} className="text-sm font-medium text-muted hover:text-ink">Discard</button>}
            <button onClick={() => void save()} disabled={!canSave} className="btn-primary px-6">{saving ? 'Saving…' : 'Save changes'}</button>
          </div>
        </section>

        <section className="panel divide-y divide-border">
          {SOCIAL_ENABLED && (
            <Setting title="Show me on the leaderboard" description="Other traders can see your name, avatar and return. Your balances stay private.">
              <Switch checked={isPublic} onChange={(v) => void setVisibility(v)} label="Show me on the leaderboard" />
            </Setting>
          )}
          <Setting title="Theme" description="Light or dark interface.">
            <div className="segment grid-cols-2">
              <button data-active={theme === 'light'} onClick={() => applyTheme('light')} className="px-4">Light</button>
              <button data-active={theme === 'dark'} onClick={() => applyTheme('dark')} className="px-4">Dark</button>
            </div>
          </Setting>
          <Setting title="Enter amounts in" description="What the order form starts with. You can always switch per order.">
            <div className="segment grid-cols-2">
              <button data-active={unit === 'usd'} onClick={() => setAmountUnit('usd')} className="px-4">Dollars</button>
              <button data-active={unit === 'coin'} onClick={() => setAmountUnit('coin')} className="px-4">Coins</button>
            </div>
          </Setting>
          <Setting title="Compact layout" description="Tighter spacing to fit more on screen.">
            <button onClick={toggleCompact} className="btn-ghost px-4 py-2 text-xs">Toggle</button>
          </Setting>
        </section>

        <section className="panel divide-y divide-border">
          <Setting title="Email" description="From your sign-in account.">
            <span className="text-sm text-inksoft">{profile.email}</span>
          </Setting>
          <Setting title="Start over" description={`Sell everything and reset your paper account to ${money(STARTING_CASH, 0)}.`}>
            {confirmReset ? (
              <div className="flex gap-2">
                <button onClick={() => { setConfirmReset(false); void resetAccount(); }} disabled={busy} className="btn-sell px-4 py-2 text-xs">Reset account</button>
                <button onClick={() => setConfirmReset(false)} className="btn-ghost px-4 py-2 text-xs">Cancel</button>
              </div>
            ) : (
              <button onClick={() => setConfirmReset(true)} className="btn-ghost px-4 py-2 text-xs hover:text-down">Reset…</button>
            )}
          </Setting>
          <Setting title="Sign out" description="You can sign back in any time.">
            <a href="/api/auth/logout" className="btn-ghost px-4 py-2 text-xs">Sign out</a>
          </Setting>
        </section>
      </div>
    </div>
  );
}

function Stat({ label, value, tone }: { label: string; value: string; tone?: 'up' | 'down' }) {
  return (
    <div>
      <dt className="text-xs text-faint">{label}</dt>
      <dd className={`num mt-0.5 text-base font-semibold ${tone === 'up' ? 'text-up' : tone === 'down' ? 'text-down' : 'text-ink'}`}>{value}</dd>
    </div>
  );
}

function Setting({ title, description, children }: { title: string; description: string; children: React.ReactNode }) {
  return (
    <div className="flex flex-col gap-3 p-6 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h3 className="text-sm font-semibold text-ink">{title}</h3>
        <p className="mt-0.5 text-xs text-muted">{description}</p>
      </div>
      <div className="shrink-0">{children}</div>
    </div>
  );
}

function Switch({ checked, onChange, label }: { checked: boolean; onChange: (value: boolean) => void; label: string }) {
  return (
    <button role="switch" aria-checked={checked} aria-label={label} onClick={() => onChange(!checked)}
      className={`relative h-7 w-12 rounded-full transition ${checked ? 'bg-up' : 'bg-borderlight'}`}>
      <span className={`absolute top-1 h-5 w-5 rounded-full bg-white shadow transition-all ${checked ? 'left-6' : 'left-1'}`} />
    </button>
  );
}
