'use client';

import { memo, useState } from 'react';
import { parseAvatar } from '@papermarket/shared';
import PixelBuddy, { BUDDY_PALETTES } from './PixelBuddy';

interface Props {
  avatarUrl: string | null | undefined;
  name: string;
  size?: number;
  className?: string;
}

/** User avatar: a pixel-buddy preset (`buddy:<colour>`), a sign-in photo, or initials. */
function Avatar({ avatarUrl, name, size = 36, className = '' }: Props) {
  const [broken, setBroken] = useState(false);
  const parsed = parseAvatar(avatarUrl);
  const preset = parsed ? BUDDY_PALETTES[parsed.color] : undefined;
  const style = { width: size, height: size };

  if (preset) {
    return (
      <span style={{ ...style, background: `${preset.light}55` }} className={`inline-flex shrink-0 items-center justify-center rounded-full ${className}`}>
        <PixelBuddy size={Math.round(size * 0.72)} palette={preset} accessory={parsed?.accessory} />
      </span>
    );
  }
  if (avatarUrl && !broken && /^https?:\/\//.test(avatarUrl)) {
    return (
      // eslint-disable-next-line @next/next/no-img-element
      <img src={avatarUrl} alt="" style={style} referrerPolicy="no-referrer" onError={() => setBroken(true)} className={`shrink-0 rounded-full object-cover ${className}`} />
    );
  }
  const initials = name.replace(/[^a-zA-Z0-9 ]/g, ' ').trim().split(/\s+/).map((part) => part[0]).join('').slice(0, 2).toUpperCase() || '?';
  return (
    <span style={{ ...style, fontSize: size * 0.38 }} className={`inline-flex shrink-0 items-center justify-center rounded-full bg-ink font-semibold text-panel ${className}`}>
      {initials}
    </span>
  );
}

export default memo(Avatar);
