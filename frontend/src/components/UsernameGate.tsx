'use client';

import { useState } from 'react';
import { parseAvatar, type ProfileView } from '@papermarket/shared';
import { suggestUsername, useUsernameCheck } from '@/hooks/useUsernameCheck';
import type { DashboardView } from '@/hooks/useDashboard';
import AvatarPicker from './AvatarPicker';
import { ArrowRight, CheckIcon, LogoMark } from './Icons';
import { SOCIAL_ENABLED } from '@/lib/features';

interface Props {
  profile: ProfileView;
  updateProfile: DashboardView['updateProfile'];
}

/** First login: pick a username (and an avatar) before using the app. */
export default function UsernameGate({ profile, updateProfile }: Props) {
  const [username, setUsername] = useState(() => suggestUsername(profile.username, profile.displayName));
  const [avatar, setAvatar] = useState<string | null>(parseAvatar(profile.avatarUrl) ? profile.avatarUrl : 'buddy:sky');
  const [displayName, setDisplayName] = useState(profile.displayName ?? '');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const status = useUsernameCheck(username);

  async function save(): Promise<void> {
    if (status.state !== 'ok') return;
    setSaving(true);
    setError(null);
    const result = await updateProfile({
      username: username.trim().toLowerCase(),
      ...(displayName.trim() && displayName.trim() !== profile.displayName ? { displayName: displayName.trim() } : {}),
      ...(parseAvatar(avatar) ? { avatarUrl: avatar } : {}),
    });
    setSaving(false);
    if (!result.ok) setError(result.message ?? 'Could not save your username.');
  }

  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center overflow-y-auto bg-frame p-4" role="dialog" aria-modal="true" aria-labelledby="welcome-title">
      <div className="relative my-auto w-full max-w-lg animate-scale-in overflow-hidden rounded-canvas bg-surface p-8 sm:p-10">
        <div className="pointer-events-none absolute inset-0 halftone" aria-hidden />
        <div className="relative">
          <LogoMark size={44} mood="excited" />
          <h1 id="welcome-title" className="display mt-6 text-[34px] text-ink">
            Welcome aboard.<br /><span className="text-faint">Pick your name.</span>
          </h1>
          <p className="mt-3 text-sm text-inksoft">{SOCIAL_ENABLED ? 'This is how other traders see you on the leaderboard.' : 'This is the name on your account.'} You can change it later.</p>

          <div className="mt-6">
            <AvatarPicker value={avatar} onChange={setAvatar} name={displayName || username} />
          </div>

          <form className="mt-6" onSubmit={(e) => { e.preventDefault(); void save(); }}>
            <label htmlFor="pick-name" className="label">Display name <span className="text-faint">(optional)</span></label>
            <input id="pick-name" value={displayName} onChange={(e) => setDisplayName(e.target.value)} maxLength={40} className="input mb-4" placeholder="How your name appears" />
            <label htmlFor="pick-username" className="label">Username</label>
            <div className="relative">
              <span className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-faint">@</span>
              <input
                id="pick-username"
                autoFocus
                value={username}
                onChange={(e) => { setUsername(e.target.value.toLowerCase().replace(/\s/g, '_')); setError(null); }}
                maxLength={20}
                autoComplete="off"
                spellCheck={false}
                className="input py-3 pl-8 pr-10 text-base"
              />
              <span className="absolute right-3.5 top-1/2 -translate-y-1/2">
                {status.state === 'ok' && <span className="text-up"><CheckIcon size={18} /></span>}
                {status.state === 'checking' && <span className="block h-4 w-4 animate-spin rounded-full border-2 border-border border-t-ink" />}
              </span>
            </div>
            <p className={`mt-1.5 h-4 text-xs ${status.state === 'invalid' || error ? 'text-down' : 'text-faint'}`}>
              {error ?? (status.state === 'invalid' ? status.reason : status.state === 'ok' ? 'Nice, it’s yours.' : 'Lowercase letters, numbers and _')}
            </p>
            <button type="submit" disabled={status.state !== 'ok' || saving} className="btn-brand mt-5 w-full py-3.5 text-[15px]">
              {saving ? 'Saving…' : <>Start trading <ArrowRight size={16} /></>}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
