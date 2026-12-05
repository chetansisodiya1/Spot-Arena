'use client';

import { AVATAR_ACCESSORIES, AVATAR_COLORS, avatarToken, parseAvatar, type AvatarAccessory, type AvatarColor } from '@papermarket/shared';
import Avatar from './Avatar';
import { BUDDY_PALETTES } from './PixelBuddy';

const ACCESSORY_LABEL: Record<AvatarAccessory, string> = {
  none: 'None', cap: 'Cap', glasses: 'Glasses', crown: 'Crown', headphones: 'Headphones', party: 'Party hat', beanie: 'Beanie', bow: 'Bow',
};

interface Props {
  value: string | null;
  onChange: (token: string | null) => void;
  name: string;
  /** Extra non-buddy choices (sign-in photo, initials). */
  photo?: string | null;
  allowInitials?: boolean;
}

/** Pick a pixel-buddy colour and accessory (12 × 8 looks), or a photo / initials. */
export default function AvatarPicker({ value, onChange, name, photo, allowInitials }: Props) {
  const parsed = parseAvatar(value);
  const color: AvatarColor = parsed?.color ?? 'sky';
  const accessory: AvatarAccessory = parsed?.accessory ?? 'none';

  return (
    <div className="flex flex-col gap-4 sm:flex-row sm:items-start">
      <div className="flex shrink-0 flex-col items-center gap-2">
        <Avatar avatarUrl={value} name={name} size={88} />
        <span className="text-[11px] text-faint">Preview</span>
      </div>
      <div className="min-w-0 flex-1 space-y-3">
        <div>
          <span className="label">Colour</span>
          <div className="flex flex-wrap gap-1.5">
            {AVATAR_COLORS.map((c) => (
              <button key={c} type="button" onClick={() => onChange(avatarToken(c, accessory))} aria-label={`${c} colour`} aria-pressed={parsed?.color === c}
                style={{ background: BUDDY_PALETTES[c].main }}
                className={`h-7 w-7 rounded-full transition ${parsed?.color === c ? 'ring-2 ring-ink ring-offset-2 ring-offset-panel' : 'hover:scale-110'}`} />
            ))}
          </div>
        </div>
        <div>
          <span className="label">Accessory</span>
          <div className="flex flex-wrap gap-1.5">
            {AVATAR_ACCESSORIES.map((a) => (
              <button key={a} type="button" onClick={() => onChange(avatarToken(color, a))} aria-pressed={parsed !== null && accessory === a}
                className={`flex items-center gap-1.5 rounded-full border py-1 pl-1 pr-2.5 text-xs font-semibold transition ${parsed !== null && accessory === a ? 'border-ink bg-ink text-panel' : 'border-border text-inksoft hover:border-ink'}`}>
                <Avatar avatarUrl={avatarToken(color, a)} name={name} size={22} />
                {ACCESSORY_LABEL[a]}
              </button>
            ))}
          </div>
        </div>
        {(photo || allowInitials) && (
          <div className="flex flex-wrap gap-2">
            {photo && (
              <button type="button" onClick={() => onChange(photo)} aria-pressed={value === photo}
                className={`flex items-center gap-2 rounded-full border py-1 pl-1 pr-3 text-xs font-semibold transition ${value === photo ? 'border-ink' : 'border-border hover:border-ink'}`}>
                <Avatar avatarUrl={photo} name={name} size={22} /> Sign-in photo
              </button>
            )}
            {allowInitials && (
              <button type="button" onClick={() => onChange(null)} aria-pressed={value === null}
                className={`flex items-center gap-2 rounded-full border py-1 pl-1 pr-3 text-xs font-semibold transition ${value === null ? 'border-ink' : 'border-border hover:border-ink'}`}>
                <Avatar avatarUrl={null} name={name} size={22} /> Initials
              </button>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
